plugins {
    alias(libs.plugins.careerassistant.android.library.asProvider())
    alias(libs.plugins.careerassistant.android.library.compose)
}

/**
 * UI shared by several features that knows about domain models: labels for domain
 * enums, and the forms and cards for experience, education and skills. The design
 * system stays domain-agnostic; this module bridges the two.
 */
dependencies {
    api(projects.core.designsystem)
    api(projects.core.domain)
    implementation(libs.androidx.activity.compose)
}
