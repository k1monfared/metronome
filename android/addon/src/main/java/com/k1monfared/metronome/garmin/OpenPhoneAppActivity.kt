package com.k1monfared.metronome.garmin

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import com.k1monfared.metronome.AddonProtocol

/** The add-on has no screen. Tapping its icon opens the phone app, or says that the phone app is missing. */
class OpenPhoneAppActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = packageManager.getLaunchIntentForPackage(PHONE_APP)
        if (intent != null) startActivity(intent)
        else Toast.makeText(this, "This is the watch add-on for the Metronome app. Install Metronome to use it.", Toast.LENGTH_LONG).show()
        finish()
    }

    private companion object {
        const val PHONE_APP = "com.k1monfared.metronome"
    }
}
