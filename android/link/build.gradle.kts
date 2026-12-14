plugins {
    alias(libs.plugins.android.library)
}

// The part the phone app and the watch add-on share: what a watch link is, and the text that travels
// between the two apps. It holds no Garmin code.
android {
    namespace = "com.k1monfared.metronome.link"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.coroutines.core)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
