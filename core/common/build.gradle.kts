plugins {
    alias(libs.plugins.careerassistant.jvm.library)
    alias(libs.plugins.careerassistant.hilt)
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.turbine)
}
