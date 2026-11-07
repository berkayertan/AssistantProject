import com.android.build.api.dsl.LibraryExtension
import com.careerassistant.buildlogic.configureKotlinAndroid
import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.library
import com.careerassistant.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            // Namespaces mirror the module path: :core:designsystem -> com.careerassistant.core.designsystem
            namespace = "com.careerassistant" + path.replace(':', '.')
        }

        dependencies {
            add("testImplementation", libs.library("junit"))
            add("testImplementation", libs.library("kotlinx-coroutines-test"))
        }
    }
}
