plugins {
    alias(libs.plugins.careerassistant.android.library.asProvider())
    alias(libs.plugins.careerassistant.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        // Only the proxy URL is configurable here. API keys never live in the app.
        val aiProxyBaseUrl = providers.gradleProperty("careerAssistant.aiProxyBaseUrl")
            .getOrElse("http://10.0.2.2:8787/")
        buildConfigField("String", "AI_PROXY_BASE_URL", "\"$aiProxyBaseUrl\"")
        // "demo" runs the built-in simulated provider; "proxy" sends requests to the URL above.
        val aiMode = providers.gradleProperty("careerAssistant.aiMode").getOrElse("demo")
        buildConfigField("String", "AI_MODE", "\"$aiMode\"")
    }
}

dependencies {
    implementation(projects.core.common)

    api(libs.retrofit.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit.kotlinx.serialization)

    testImplementation(projects.core.testing)
    testImplementation(libs.okhttp.mockwebserver)
}
