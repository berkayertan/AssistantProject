plugins {
    alias(libs.plugins.careerassistant.jvm.library)
}

dependencies {
    api(projects.core.common)
    implementation(libs.javax.inject)

    testImplementation(projects.core.testing)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
}
