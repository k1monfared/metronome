package com.k1monfared.metronome

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import android.view.WindowManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.k1monfared.metronome.ui.App
import com.k1monfared.metronome.ui.MetronomeTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val link by lazy { AddonWatchLink(applicationContext) }

    private val vm: MainViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(
                FilePresetStore(File(filesDir, "presets.json")),
                link,
                (application as MetronomeApplication).player,
                PrefsSelectionStore(applicationContext),
                (application as MetronomeApplication).flashStore,
                watchAddonInstalled = { isWatchAddonInstalled(applicationContext) },
            ) as T
        }
    }

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* playing works either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The notification that keeps the metronome alive with the screen off needs this on Android 13 and later.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val app = application as MetronomeApplication
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(app.screenStore.settings, app.player.playing) { s, playing -> s to playing }
                    .collect { (s, playing) ->
                        screen = s
                        screenPlaying = playing
                        applyScreen()
                    }
            }
        }
        setContent { MetronomeTheme { App(vm) } }
    }

    private var linkStarted = false

    // Keeping the screen on and dimming it. The screen dims only after the phone's own screen timeout has
    // passed with no touch, as the phone would have turned it off then, and a touch brings it back at once.
    private val screenHandler = Handler(Looper.getMainLooper())
    private var screen = ScreenSettings()
    private var screenPlaying = false
    private var lastTouch = SystemClock.uptimeMillis()
    private var dimmed = false
    private val recheckScreen = Runnable { applyScreen() }

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastTouch = SystemClock.uptimeMillis()
        if (dimmed || screen.dim) applyScreen()
    }

    /** The phone's own screen timeout, read each time as it can be changed while the app is open. */
    private fun phoneScreenTimeoutMs(): Long = screenTimeoutMs(
        try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        } catch (e: Exception) {
            null
        },
    )

    private fun applyScreen() {
        screenHandler.removeCallbacks(recheckScreen)
        val awake = screen.awake(screenPlaying)
        if (awake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val timeout = phoneScreenTimeoutMs()
        val now = SystemClock.uptimeMillis()
        val dim = shouldDim(screen, screenPlaying, now - lastTouch, timeout)
        if (dim != dimmed) {
            window.attributes = window.attributes.also {
                it.screenBrightness = if (dim) DIM_BRIGHTNESS else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            dimmed = dim
        }
        // Look again when the timeout runs out, unless it already has or the phone never turns its screen off.
        if (awake && screen.dim && !dim && timeout < NEVER_MS) screenHandler.postAtTime(recheckScreen, lastTouch + timeout)
    }

    override fun onResume() {
        super.onResume()
        // Coming back to the app counts as using it, so it starts at full brightness.
        lastTouch = SystemClock.uptimeMillis()
        applyScreen()
        // The user may have just installed or removed the watch add-on. The Garmin link only runs when it is there.
        vm.refreshWatchAvailable()
        if (vm.watchAvailable.value && !linkStarted) {
            linkStarted = true
            link.start(this)
        }
    }

    override fun onPause() {
        screenHandler.removeCallbacks(recheckScreen)
        super.onPause()
    }

    private companion object {
        const val DIM_BRIGHTNESS = 0.02f

        // Phones store "never" as a huge timeout, anything over a day is taken as never.
        const val NEVER_MS = 24L * 60 * 60 * 1000
    }

    override fun onDestroy() {
        // A rotation recreates the activity but keeps the view model, so only stop for real exits.
        // The phone metronome keeps playing in its service, the link is only needed on screen.
        if (isFinishing) link.stop()
        super.onDestroy()
    }
}
