package com.k1monfared.metronome

import android.content.Context
import android.content.pm.PackageManager

/** The package name of the watch add-on, the small second app that holds the link to Garmin watches. */
const val WATCH_ADDON_PACKAGE = "com.k1monfared.metronome.garmin"

/** The tabs of the app, in the order they show. */
enum class AppTab(val label: String) {
    METRONOME("Metronome"),
    WATCH("Watch"),
    PRESETS("Presets"),
    SETTINGS("Settings"),
}

/** The Watch tab only shows when the watch features are available, so a phone only app has three tabs. */
fun tabsFor(watchAvailable: Boolean): List<AppTab> = AppTab.entries.filter { watchAvailable || it != AppTab.WATCH }

/**
 * Whether the watch features show. True when the add-on is installed, or when this build was made with
 * `-Pwatch=true` for development, which keeps the built in watch link visible until the add-on exists.
 */
fun isWatchAddonInstalled(context: Context, builtInForDevelopment: Boolean = BuildConfig.WATCH_BUILT_IN): Boolean {
    if (builtInForDevelopment) return true
    return try {
        context.packageManager.getPackageInfo(WATCH_ADDON_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
