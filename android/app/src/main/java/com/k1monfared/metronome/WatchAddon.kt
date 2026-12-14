package com.k1monfared.metronome

import android.content.Context
import android.content.pm.PackageManager

/** The package name of the watch add-on, the small second app that holds the link to Garmin watches. */
const val WATCH_ADDON_PACKAGE = AddonProtocol.PACKAGE

/** The tabs of the app, in the order they show. */
enum class AppTab(val label: String) {
    METRONOME("Metronome"),
    WATCH("Watch"),
    PRESETS("Presets"),
    SETTINGS("Settings"),
}

/** The Watch tab only shows when the watch features are available, so a phone only app has three tabs. */
fun tabsFor(watchAvailable: Boolean): List<AppTab> = AppTab.entries.filter { watchAvailable || it != AppTab.WATCH }

/** Whether the watch add-on is installed. The watch features show only then. */
fun isWatchAddonInstalled(context: Context): Boolean = try {
    context.packageManager.getPackageInfo(WATCH_ADDON_PACKAGE, 0)
    true
} catch (_: PackageManager.NameNotFoundException) {
    false
}
