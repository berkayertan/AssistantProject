import java.util.Properties

plugins {
    alias(libs.plugins.careerassistant.android.application.asProvider())
    alias(libs.plugins.careerassistant.android.application.compose)
    alias(libs.plugins.careerassistant.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.careerassistant.app"

    defaultConfig {
        applicationId = "com.careerassistant.app"
        versionCode = 1
        versionName = "0.1.0"

        // Swaps in HiltTestApplication so UI tests can replace modules (e.g. an in-memory database).
        testInstrumentationRunner = "com.careerassistant.app.HiltTestRunner"
    }

    // Release signing, never committed. Read from, in order: Gradle properties
    // (careerAssistant.keystore.*), environment variables (CAREER_ASSISTANT_KEYSTORE_* in CI),
    // or keystore.properties in the project root (see scripts/create-release-keystore.sh).
    // Without any of them the release APK is unsigned.
    val keystoreFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use(::load) }
    fun signingValue(property: String, env: String, fileKey: String): String? =
        providers.gradleProperty(property).orNull
            ?: providers.environmentVariable(env).orNull
            ?: keystoreProps.getProperty(fileKey)
    val storePath = signingValue("careerAssistant.keystore.path", "CAREER_ASSISTANT_KEYSTORE_PATH", "storeFile")
    if (storePath != null) {
        signingConfigs {
            create("release") {
                storeFile = rootProject.file(storePath)
                storePassword = signingValue("careerAssistant.keystore.password", "CAREER_ASSISTANT_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("careerAssistant.key.alias", "CAREER_ASSISTANT_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("careerAssistant.key.password", "CAREER_ASSISTANT_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            // R8: shrinks, optimises and obfuscates code, then removes unused resources.
            isMinifyEnabled = true
            isShrinkResources = true
            // Signed only when a release keystore is configured (never committed); see README.
            signingConfigs.findByName("release")?.let { signingConfig = it }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    androidResources {
        // English is the source locale (see res/resources.properties); Turkish is in values-tr.
        localeFilters += listOf("en", "tr")
        // Lists the languages in the system's per-app language settings (Android 13+).
        generateLocaleConfig = true
    }

    packaging {
        resources {
            // Lookup tables of BouncyCastle's post-quantum algorithms (~3.5 MB compressed). It comes
            // in through PdfBox, which only needs classic ciphers for encrypted PDFs.
            excludes += "org/bouncycastle/pqc/**/*.properties"
        }
    }
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.core.network)

    implementation(projects.feature.applications)
    implementation(projects.feature.coverletter)
    implementation(projects.feature.cv)
    implementation(projects.feature.dashboard)
    implementation(projects.feature.interview)
    implementation(projects.feature.jobmatching)
    implementation(projects.feature.profile)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3.navigationSuite)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    // Installs the bundled baseline profile on devices without Play Store profile delivery.
    implementation(libs.androidx.profileinstaller)
    "baselineProfile"(projects.baselineprofile)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)

    androidTestImplementation(projects.core.database)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.room.runtime)
    androidTestImplementation(libs.androidx.datastore.preferences)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
