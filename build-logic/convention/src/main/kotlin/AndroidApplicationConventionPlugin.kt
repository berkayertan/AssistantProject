import com.android.build.api.dsl.ApplicationExtension
import com.careerassistant.buildlogic.configureKotlinAndroid
import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.pluginId
import com.careerassistant.buildlogic.versionInt
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = libs.versionInt("targetSdk")
        }
    }
}
