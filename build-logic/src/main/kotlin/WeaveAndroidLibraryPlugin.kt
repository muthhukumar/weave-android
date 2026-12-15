import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * Every Weave Android library module: Compose on, explicit API, the shared SDK levels, lint strict,
 * Robolectric-ready unit tests. Modules only declare their namespace and dependencies.
 */
class WeaveAndroidLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        val libs = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")
        fun v(name: String) = libs.findVersion(name).get().requiredVersion

        extensions.configure<LibraryExtension> {
            compileSdk {
                version = release(v("compileSdk").toInt()) { minorApiLevel = v("compileSdkMinor").toInt() }
            }
            defaultConfig {
                minSdk = v("minSdk").toInt()
                consumerProguardFiles("consumer-rules.pro")
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            buildFeatures { compose = true }
            testOptions { unitTests.isIncludeAndroidResources = true }
            lint {
                abortOnError = true
                warningsAsErrors = true
                checkDependencies = false
                // "A newer version is available" checks read the network: they would fail the build the day
                // a release ships. Weave upgrades its toolchain deliberately (SPEC's versions table) instead.
                disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
            }
        }
        // Robolectric's Android 36 sandbox needs Java 21; the build itself stays on 17.
        val toolchains = extensions.getByType(JavaToolchainService::class.java)
        tasks.withType(Test::class.java).configureEach {
            javaLauncher.set(toolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
        }
        // Weave's promises to the apps that use it. An app's own theme module is nobody's library.
        if (rootProject.pluginManager.hasPlugin("weave.root")) {
            WeaveAbi.apply(this, v("kotlin"))
            WeaveStability.apply(this)
        }
        extensions.configure<KotlinAndroidProjectExtension> {
            explicitApi()
            compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        }
    }
}
