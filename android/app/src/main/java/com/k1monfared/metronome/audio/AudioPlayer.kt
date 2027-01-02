package com.k1monfared.metronome.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.audiofx.LoudnessEnhancer
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.k1monfared.metronome.Limits
import com.k1monfared.metronome.Player
import com.k1monfared.metronome.Preset
import com.k1monfared.metronome.withBpm
import com.k1monfared.metronome.BeatEvent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Plays the metronome on the phone. A thread streams audio to an [AudioTrack] and places each click by
 * counting frames ([BeatClock]), so the tempo does not depend on timers or on the screen being on.
 * A click is heard some time after it is written, so the vibration, the lights and the beat shown on screen
 * for it are cued for the moment the track reports that frame reaches the speaker ([CueTiming]).
 * Beeps can be boosted past the phone's own volume with the Loudness setting ([Loudness]).
 * While playing, a foreground service keeps the app alive with the screen off.
 */
class AudioPlayer(context: Context) : Player {
    private val app = context.applicationContext
    private val _playing = MutableStateFlow(false)
    override val playing: StateFlow<Boolean> = _playing
    private val _beat = MutableStateFlow(-1)
    override val beat: StateFlow<Int> = _beat

    private val _events = MutableSharedFlow<BeatEvent>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val beatEvents: SharedFlow<BeatEvent> = _events

    private val _live = MutableStateFlow(Preset.default())
    override val live: StateFlow<Preset> = _live

    @Volatile private var preset: Preset = Preset.default()
    @Volatile private var running = false
    private val pendingShiftFrames = java.util.concurrent.atomic.AtomicInteger(0)
    private var thread: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** Each start gets a new number, so a cue left over from an earlier run never fires in a later one. */
    @Volatile private var generation = 0

    /** Vibration has to be asked for on the main thread on some phones, so every cue runs there. Own handler, so stop can drop them all. */
    private val cues = Handler(Looper.getMainLooper())

    /** The phone's own output rate, so the track can take the low latency path without resampling. */
    private val sampleRate: Int by lazy {
        AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it in 8000..192000 } ?: FALLBACK_RATE
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            app.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Synchronized
    override fun start(preset: Preset) {
        if (running) return
        this.preset = preset
        _live.value = preset
        running = true
        generation++
        _playing.value = true
        ContextCompat.startForegroundService(app, Intent(app, PlaybackService::class.java))
        wakeLock = app.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "metronome:playing")
            .also { it.acquire(MAX_PLAY_MS) }
        thread = Thread(::loop, "metronome-audio").also { it.priority = Thread.MAX_PRIORITY; it.start() }
    }

    override fun update(preset: Preset) {
        _live.value = preset
        if (running) this.preset = preset
    }

    override fun nudgeTempo(delta: Int) {
        val next = _live.value.let { it.withBpm(it.bpm + delta) }
        _live.value = next
        if (running) preset = next
    }

    override fun shiftBeat(ms: Int) {
        if (running) pendingShiftFrames.addAndGet(ms * sampleRate / 1000)
    }

    @Synchronized
    override fun stop() {
        if (!running) return
        running = false
        thread?.join(500)
        thread = null
        cues.removeCallbacksAndMessages(null)
        _playing.value = false
        _beat.value = -1
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        // The service watches [playing] and turns its notification into a stopped one with a Start button.
    }

    private fun loop() {
        val sr = sampleRate
        val run = generation
        val chunk = ShortArray(CHUNK_FRAMES)
        val minBytes = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBytes, CHUNK_FRAMES * 2 * 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        val booster = boosterFor(track.audioSessionId)
        var boostShown = -1
        val clock = BeatClock(sr)
        val renderer = ClickRenderer()
        // The four tones, each as an accent and as a normal beat, built once.
        val clicks = Array(2) { kind -> Array(ClickSynth.TONE_COUNT) { tone -> ClickSynth.click(tone, kind == 0, sr) } }
        val stamp = AudioTimestamp()
        // Frames written to the track so far, to find when a frame in the next chunk is heard.
        var written = 0L
        try {
            track.play()
            while (running) {
                val p = preset
                val boost = beepBoost
                if (boost != boostShown) {
                    setBoost(booster, boost)
                    boostShown = boost
                }
                val shift = pendingShiftFrames.getAndSet(0)
                if (shift != 0) clock.shift(shift.toDouble())
                val hits = mutableListOf<ClickRenderer.Hit>()
                clock.advance(CHUNK_FRAMES, p.bpm, p.beats) { offset, beat ->
                    val state = p.pattern.getOrElse(beat) { Limits.BEAT_SECONDARY }
                    val accent = state == Limits.BEAT_PRIMARY
                    val sound = p.phone
                    if (state != Limits.BEAT_OFF && sound.beeps) {
                        val tone = if (accent) sound.primaryTone else sound.secondaryTone
                        hits.add(ClickRenderer.Hit(offset, clicks[if (accent) 0 else 1][tone]))
                    }
                    val delay = heardInMs(track, stamp, written + offset, sr)
                    val buzz = state != Limits.BEAT_OFF && sound.vibrates
                    val strength = sound.vibration
                    cues.postDelayed({ cue(run, beat, state, accent, buzz, strength) }, delay)
                }
                renderer.render(chunk, hits)
                track.write(chunk, 0, chunk.size)
                written += chunk.size
            }
        } finally {
            try { track.stop() } catch (e: IllegalStateException) { /* never started */ }
            try { booster?.release() } catch (e: RuntimeException) { /* already gone */ }
            track.release()
        }
    }

    /**
     * Milliseconds until [frame] is heard. The track's timestamp says which frame reached the speaker when;
     * until it has one, shortly after starting, the play head is used, which leaves out the speaker's own delay.
     */
    private fun heardInMs(track: AudioTrack, stamp: AudioTimestamp, frame: Long, sr: Int): Long {
        val now = System.nanoTime()
        return if (track.getTimestamp(stamp)) {
            CueTiming.delayMs(frame, stamp.framePosition, stamp.nanoTime, now, sr)
        } else {
            CueTiming.delayMs(frame, track.playbackHeadPosition.toLong() and 0xffffffffL, now, now, sr)
        }
    }

    /** Runs on the main thread when the beat is heard: shows it, lights up and vibrates. */
    private fun cue(run: Int, beat: Int, state: Int, accent: Boolean, buzz: Boolean, strength: Int) {
        if (!running || run != generation) return
        _beat.value = beat
        if (state == Limits.BEAT_OFF) return
        _events.tryEmit(BeatEvent(beat, accent))
        if (buzz) buzz(accent, strength)
    }

    /** The loudness effect on the track, or null when this phone has none. It starts off, at the phone's volume. */
    private fun boosterFor(session: Int): LoudnessEnhancer? = try {
        LoudnessEnhancer(session)
    } catch (e: Exception) {
        Log.w(TAG, "no loudness effect", e)
        null
    }

    private fun setBoost(booster: LoudnessEnhancer?, percent: Int) {
        val b = booster ?: return
        try {
            val mb = Loudness.gainMillibels(percent)
            b.setTargetGain(mb)
            b.enabled = mb > 0
        } catch (e: Exception) {
            Log.w(TAG, "loudness boost failed", e)
        }
    }

    /** Builds the pulse for a beat. */
    private fun effect(v: Vibrator, accent: Boolean, percent: Int): VibrationEffect {
        val amp = (255 * percent / 100 * (if (accent) 3 else 2) / 3).coerceIn(MIN_AMPLITUDE, 255)
        val ms = if (accent) 80L else 50L
        return if (v.hasAmplitudeControl()) VibrationEffect.createOneShot(ms, amp)
        else VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /**
     * Pulses are long enough for a phone motor to spin up and are tagged as alarm vibration, because untagged
     * ones are dropped when the ringer is silent or touch feedback is off. Called from a cue on the main thread,
     * some phones ignore it from a background thread. A failure is logged, never thrown.
     */
    private fun buzz(accent: Boolean, percent: Int) {
        val v = vibrator ?: return
        try {
            vibrateWith(v, effect(v, accent, percent))
        } catch (e: Exception) {
            Log.w(TAG, "vibrate failed", e)
        }
    }

    override fun previewTone(tone: Int, accent: Boolean) {
        val samples = ClickSynth.click(tone, accent, sampleRate)
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            // The preview is as loud as the metronome will be.
            val booster = boosterFor(track.audioSessionId)
            setBoost(booster, beepBoost)
            track.play()
            // Release once it has played, the click is under 200 ms.
            main.postDelayed({
                try { booster?.release() } catch (e: RuntimeException) { /* already gone */ }
                track.release()
            }, 400)
        } catch (e: Exception) {
            Log.w(TAG, "preview failed", e)
        }
    }

    override fun testVibration(strength: Int): String {
        val v = vibrator ?: return "This phone has no vibration service."
        if (!v.hasVibrator()) return "This phone reports no vibration motor."
        return try {
            vibrateWith(v, effect(v, true, strength))
            "Vibrated once with the ${settings.vibrationMethod.label} method. Felt nothing? Open Vibration help."
        } catch (e: Exception) {
            Log.w(TAG, "test vibrate failed", e)
            "Vibration was refused: ${e.javaClass.simpleName}."
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private val settings = com.k1monfared.metronome.AppSettings(app)

    /** The Loudness setting, read once and then kept up to date, so the audio thread never reads preferences. */
    @Volatile private var beepBoost: Int = settings.beepBoost
    @Suppress("unused") private val stopWatchingBoost = settings.observeBeepBoost { beepBoost = it }

    /** The label for a buzz, from the app's own vibration method setting. Plain sends none. */
    private fun attributes(): AudioAttributes? = settings.vibrationMethod.usage?.let {
        AudioAttributes.Builder().setUsage(it).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    }

    private fun vibrateWith(v: Vibrator, effect: VibrationEffect) {
        val a = attributes()
        @Suppress("DEPRECATION")
        if (a != null) v.vibrate(effect, a) else v.vibrate(effect)
    }

    private companion object {
        const val FALLBACK_RATE = 48000
        const val CHUNK_FRAMES = 512
        const val TAG = "metronome"
        const val MIN_AMPLITUDE = 90
        const val MAX_PLAY_MS = 6L * 60 * 60 * 1000
    }
}
