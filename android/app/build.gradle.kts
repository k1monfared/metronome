import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// One version for the phone app and the watch add-on, read from version.properties.
val appVersion = Properties().apply { file("../version.properties").inputStream().use { load(it) } }

// The file name of the APK, so a release has metronome-release.apk and not app-release.apk.
base.archivesName.set("metronome")

android {
    namespace = "com.k1monfared.metronome"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    // F-Droid rejects the extra signing block that Android Gradle adds to list dependencies for Google Play.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    defaultConfig {
        applicationId = "com.k1monfared.metronome"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")
    }

    // The release key comes from the k1pp key scheme, as environment variables set by release.sh. Without them
    // a release build is simply unsigned, so nothing about signing is stored in the repo.
    val keystore = System.getenv("K1_KEYSTORE")
    if (keystore != null) {
        signingConfigs {
            create("k1") {
                storeFile = file(keystore)
                storePassword = System.getenv("K1_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("K1_KEY_ALIAS")
                keyPassword = System.getenv("K1_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystore != null) signingConfig = signingConfigs.getByName("k1")
        }
    }
    // The shared About and Support sections, synced from the k1pp kit into the repo.
    sourceSets.getByName("main").kotlin.directories.add("../../k1pp/android/compose")

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // The phone app has no Garmin code. The watch add-on has it, see ../addon.
    api(project(":link"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.coroutines.test)
}
