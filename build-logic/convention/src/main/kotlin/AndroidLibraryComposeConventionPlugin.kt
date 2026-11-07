import com.android.build.api.dsl.LibraryExtension
import com.careerassistant.buildlogic.configureAndroidCompose
import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))
        extensions.configure<LibraryExtension> { configureAndroidCompose(this) }
    }
}
