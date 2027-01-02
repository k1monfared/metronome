package com.k1monfared.metronome

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** When the phone keeps its screen on. */
enum class KeepOn(val label: String) {
    NEVER("Never"),
    PLAYING("Only when playing"),
    ALWAYS("Always"),
}

/**
 * Keeping the screen on, and whether it is dimmed while kept on. Never means whatever the phone does. Dimming waits
 * until the phone has not been touched for its own screen timeout, see [shouldDim].
 */
data class ScreenSettings(val keepOn: KeepOn = KeepOn.NEVER, val dim: Boolean = false) {
    fun awake(playing: Boolean) = keepOn == KeepOn.ALWAYS || (keepOn == KeepOn.PLAYING && playing)
}

/**
 * Whether to dim the screen now. Only while it is kept on with Dimmed chosen, and only once nobody has touched
 * the phone for [timeoutMs], the time after which the phone would have turned the screen off by itself.
 */
fun shouldDim(s: ScreenSettings, playing: Boolean, idleMs: Long, timeoutMs: Long): Boolean =
    s.awake(playing) && s.dim && idleMs >= timeoutMs

/**
 * The phone's screen timeout in milliseconds from its Settings value, [DEFAULT_SCREEN_TIMEOUT_MS] when it cannot
 * be read. A phone set to never turn the screen off stores a very large number, so the screen is then never dimmed.
 */
fun screenTimeoutMs(raw: Int?): Long = if (raw == null || raw <= 0) DEFAULT_SCREEN_TIMEOUT_MS else raw.toLong()

/** Android's own default screen timeout, for phones that do not report theirs. */
const val DEFAULT_SCREEN_TIMEOUT_MS = 30_000L

/** The screen settings, kept in preferences when [prefs] is given, in memory otherwise. */
class ScreenStore(private val prefs: SharedPreferences? = null) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<ScreenSettings> = _settings

    fun update(change: (ScreenSettings) -> ScreenSettings) {
        val next = change(_settings.value)
        _settings.value = next
        prefs?.edit()?.putInt("keepOn", next.keepOn.ordinal)?.putBoolean("dim", next.dim)?.apply()
    }

    private fun load(): ScreenSettings {
        val p = prefs ?: return ScreenSettings()
        return ScreenSettings(KeepOn.entries.getOrElse(p.getInt("keepOn", 0)) { KeepOn.NEVER }, p.getBoolean("dim", false))
    }
}
