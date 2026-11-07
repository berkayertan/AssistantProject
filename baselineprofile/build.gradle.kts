plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

/**
 * Generates the app's Baseline Profile (ahead-of-time compiled startup and navigation code)
 * and measures startup. Run on a device or emulator with Android 13+:
 *   ./gradlew :app:generateReleaseBaselineProfile
 *   ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
 */
android {
    namespace = "com.careerassistant.baselineprofile"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = 28
        targetSdk = libs.versions.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // Use the connected device/emulator rather than a Gradle-managed one.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
