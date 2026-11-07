import androidx.room.gradle.RoomExtension
import com.careerassistant.buildlogic.libs
import com.careerassistant.buildlogic.library
import com.careerassistant.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Room with KSP. Schemas are exported to `schemas/` and must be committed: they are the
 * baseline for writing and testing migrations.
 */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("room"))
        pluginManager.apply(libs.pluginId("ksp"))

        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        dependencies {
            add("implementation", libs.library("room-runtime"))
            add("implementation", libs.library("room-ktx"))
            add("ksp", libs.library("room-compiler"))
            add("androidTestImplementation", libs.library("room-testing"))
        }
    }
}
