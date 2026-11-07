plugins {
    alias(libs.plugins.careerassistant.android.library.asProvider())
    alias(libs.plugins.careerassistant.android.room)
    alias(libs.plugins.careerassistant.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.turbine)
}
