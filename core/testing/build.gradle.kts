plugins {
    alias(libs.plugins.careerassistant.jvm.library)
}

dependencies {
    // In-memory fakes of the domain repositories, shared by domain, data and feature tests.
    api(projects.core.domain)

    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
