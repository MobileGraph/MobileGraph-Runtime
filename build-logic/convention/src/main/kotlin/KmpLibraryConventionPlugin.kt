import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Convention plugin for MobileGraph Runtime KMP library modules.
 *
 * Applies:
 * - Kotlin Multiplatform plugin
 * - Android Kotlin Multiplatform Library plugin (AGP 9+)
 * - Kotlin Serialization plugin
 *
 * Configures:
 * - Android target (compileSdk 36, minSdk 24, namespace)
 * - iOS targets (iosArm64, iosSimulatorArm64)
 */
class KmpLibraryConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("org.jetbrains.kotlin.multiplatform")
                apply("com.android.kotlin.multiplatform.library")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            val moduleName = path
                .removePrefix(":")
                .replace(":", ".")
                .removePrefix("runtime.")

            extensions.configure<KotlinMultiplatformExtension> {
                (this as? ExtensionAware)?.extensions?.configure(KotlinMultiplatformAndroidLibraryTarget::class.java) {
                    namespace = "io.mobilegraph.runtime.$moduleName"
                    compileSdk = 36
                    minSdk = 24
                }

                iosArm64()
                iosSimulatorArm64()
            }
        }
    }
}
