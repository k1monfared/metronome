import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// The watch add-on: a small second app that holds the Garmin Connect IQ library, which is not free software, so
// that the phone app itself has none. Its only screen is a launcher that opens the phone app.
val appVersion = Properties().apply { file("../version.properties").inputStream().use { load(it) } }

// The file name of the APK, so a release has metronome-release.apk and not app-release.apk.
base.archivesName.set("metronome-watch-addon")

android {
    namespace = "com.k1monfared.metronome.garmin"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    // F-Droid rejects the extra signing block that Android Gradle adds to list dependencies for Google Play.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    defaultConfig {
        applicationId = "com.k1monfared.metronome.garmin"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")
    }

    // The release key (the same as the phone app, so the two can trust each other) comes from the k1pp key scheme, as environment variables set by release.sh. Without them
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
        debug {
            // ./gradlew :addon:assembleDebug -Ptethered=true talks to the Connect IQ simulator over ADB
            // instead of Garmin Connect Mobile (see android/README.md). Off by default.
            buildConfigField("boolean", "TETHERED", (findProperty("tethered") == "true").toString())
        }
        release {
            buildConfigField("boolean", "TETHERED", "false")
            isMinifyEnabled = false
            if (keystore != null) signingConfig = signingConfigs.getByName("k1")
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":link"))
    implementation(libs.connectiq)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    testImplementation(libs.junit)
}
