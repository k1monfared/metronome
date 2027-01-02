package com.k1monfared.metronome.audio

import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * When a written audio frame is heard. The audio thread writes each chunk well before the speaker plays it,
 * by the track's buffer plus the phone's output latency (often 50 to 300 ms, more over Bluetooth). Vibration,
 * lights and the beat dots are held back by that much so they land with the beep instead of ahead of it.
 * Pure, so the arithmetic can be unit tested.
 */
object CueTiming {
    /**
     * Milliseconds from [nowNanos] until [frame] is heard, given that [refFrame] was heard at [refNanos]
     * (an AudioTrack timestamp, or the play head and the current time when the track has none yet).
     * Never negative: a frame already heard is cued at once.
     */
    fun delayMs(frame: Long, refFrame: Long, refNanos: Long, nowNanos: Long, sampleRate: Int): Long {
        val heardAt = refNanos + (frame - refFrame) * 1_000_000_000L / sampleRate
        return maxOf(0L, (heardAt - nowNanos) / 1_000_000L)
    }
}

/** The loudness boost for the phone beeps. */
object Loudness {
    /**
     * The gain for a loudness of [percent] of the phone's volume, in millibels (hundredths of a decibel),
     * as Android's LoudnessEnhancer takes it. 100 percent is 0, 200 percent doubles the amplitude, +6 dB.
     */
    fun gainMillibels(percent: Int): Int = if (percent <= 100) 0 else (2000 * log10(percent / 100.0)).roundToInt()
}
