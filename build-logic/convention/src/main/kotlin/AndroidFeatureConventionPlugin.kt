import com.careerassistant.buildlogic.library
import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature module: presentation layer only (screens, ViewModels, navigation).
 * Features depend on the domain layer and the design system, never on each other.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply {
            apply(libs.pluginId("careerassistant-android-library"))
            apply(libs.pluginId("careerassistant-android-library-compose"))
            apply(libs.pluginId("careerassistant-hilt"))
            apply(libs.pluginId("kotlin-serialization"))
        }

        dependencies {
            add("implementation", project(":core:common"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:ui"))

            add("implementation", libs.library("androidx-hilt-lifecycle-viewmodel-compose"))
            add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.library("androidx-navigation-compose"))
            add("implementation", libs.library("kotlinx-serialization-json"))

            add("testImplementation", project(":core:testing"))
            add("testImplementation", libs.library("mockk"))
            add("testImplementation", libs.library("turbine"))

            add("androidTestImplementation", libs.library("androidx-compose-ui-test-junit4"))
            add("androidTestImplementation", libs.library("androidx-test-ext-junit"))
            add("debugImplementation", libs.library("androidx-compose-ui-test-manifest"))
        }
    }
}
