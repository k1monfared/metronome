package com.k1monfared.metronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import k1pp.K1AboutSection
import k1pp.K1SupportSection
import com.k1monfared.metronome.AppSettings
import com.k1monfared.metronome.BuildConfig
import com.k1monfared.metronome.FlashSettings
import com.k1monfared.metronome.KeepOn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.k1monfared.metronome.MainViewModel
import com.k1monfared.metronome.R
import com.k1monfared.metronome.VibrationMethod

/** The app's name and version, vibration tests and help, the colors and mode of the lights, and settings files. */
@Composable
fun SettingsScreen(vm: MainViewModel, flash: FlashSettings, backup: BackupActions, modifier: Modifier = Modifier) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        K1AboutSection(stringResource(R.string.app_name), BuildConfig.VERSION_NAME, "metronome")
        Section("Vibration") {
            val context = LocalContext.current
            val app = remember { AppSettings(context) }
            var method by remember { mutableStateOf(app.vibrationMethod) }
            DisposableEffect(app) { onDispose(app.observe { method = it }) }
            Text("How the phone is asked to vibrate", style = MaterialTheme.typography.labelLarge)
            Choice(VibrationMethod.entries.map { it.label }, method.ordinal) { app.vibrationMethod = VibrationMethod.entries[it] }
            Text(method.about, style = MaterialTheme.typography.bodySmall)
            Text(
                "Phones differ in which of these they let through. Press Test vibration after each choice and keep the one you feel.",
                style = MaterialTheme.typography.bodySmall,
            )
            var help by remember { mutableStateOf(false) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.testVibration() }) { Text("Test vibration") }
                OutlinedButton(onClick = { help = true }) { Text("Vibration help") }
            }
            if (help) VibrationHelpDialog(vm) { help = false }
        }
        Section("Screen") {
            val app = LocalContext.current.applicationContext as com.k1monfared.metronome.MetronomeApplication
            val screen by app.screenStore.settings.collectAsStateWithLifecycle()
            Text("Keep the screen on", style = MaterialTheme.typography.labelLarge)
            Choice(KeepOn.entries.map { it.label }, screen.keepOn.ordinal) { i -> app.screenStore.update { it.copy(keepOn = KeepOn.entries[i]) } }
            Text("Never leaves it to the phone's own screen timeout.", style = MaterialTheme.typography.bodySmall)
            Text("While it is kept on", style = MaterialTheme.typography.labelLarge)
            Choice(listOf("Normal brightness", "Dimmed"), if (screen.dim) 1 else 0) { i -> app.screenStore.update { it.copy(dim = i == 1) } }
        }
        FlashSection(vm, flash)
        Section("Backup") {
            Text(
                "Save the lights and vibration settings to a file, or load them from one. Presets are exported on the Presets tab.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = backup.exportSettings) { Text("Export settings") }
                OutlinedButton(onClick = backup.importSettings) { Text("Import settings") }
            }
        }
        WatchAddonSection(vm)
        K1SupportSection(stringResource(R.string.app_name))
    }
}

/** The newest release's add-on file, so the button downloads it directly. */
private const val ADDON_URL = "https://github.com/k1monfared/metronome/releases/latest/download/metronome-watch-addon-release.apk"

/** The page that lists the watch app file for each Garmin model. */
private const val WATCH_APP_URL = "https://k1monfared.com/metronome/"

/** Tells people with a Garmin watch what to download and how, and that the Watch tab is there once they have. */
@Composable
private fun WatchAddonSection(vm: MainViewModel) {
    val available by vm.watchAvailable.collectAsStateWithLifecycle()
    val context = LocalContext.current
    fun open(url: String) {
        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
    }
    Section("Garmin watch") {
        if (available) {
            Text("The watch add-on is installed. The Watch tab controls your watch.", style = MaterialTheme.typography.bodySmall)
        } else {
            Text(
                "Have a Garmin watch? Two free downloads let this app send presets to the watch and start it.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "1. The add-on, a small app for this phone. Tap Get the add-on, open the downloaded file, " +
                    "and allow installs from your browser if Android asks. Come back here and the Watch tab appears. " +
                    "It is separate because Garmin's code in it is not free software.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = { open(ADDON_URL) }) { Text("Get the add-on") }
            Text(
                "2. The watch app, one file for your watch model. Pick your model on the page, " +
                    "then copy the file to the GARMIN/Apps folder on the watch. " +
                    "The Garmin Connect app must be installed on this phone with your watch paired.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = { open(WATCH_APP_URL) }) { Text("Get the watch app") }
        }
    }
}
