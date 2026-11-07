import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.library
import com.careerassistant.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Adds Hilt (KSP-based) to an Android module, or plain Dagger/Hilt-core to a JVM module. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        dependencies {
            add("ksp", libs.library("hilt-compiler"))
        }

        pluginManager.withPlugin(libs.pluginId("kotlin-jvm")) {
            dependencies { add("implementation", libs.library("hilt-core")) }
        }

        listOf("android-application", "android-library").forEach { androidPlugin ->
            pluginManager.withPlugin(libs.pluginId(androidPlugin)) {
                pluginManager.apply(libs.pluginId("hilt"))
                dependencies { add("implementation", libs.library("hilt-android")) }
            }
        }
    }
}
