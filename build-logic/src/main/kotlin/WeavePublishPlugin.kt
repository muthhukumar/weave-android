import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create

/**
 * Publishes a Weave module to GitHub Packages as com.muthukumar.weave:weave-<path>.
 * - Android library: artifact id from the project path (:themes:tide -> weave-theme-tide).
 * - `version-catalog` project: artifact weave-catalog (the toolchain + Weave versions apps import).
 * Credentials: env GITHUB_ACTOR + GITHUB_TOKEN (CI) or gradle properties gpr.user + gpr.key (local).
 */
class WeavePublishPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("maven-publish")
        group = property("weave.group") as String
        version = property("weave.version") as String

        pluginManager.withPlugin("com.android.library") {
            extensions.configure<LibraryExtension> {
                publishing { singleVariant("release") { withSourcesJar() } }
            }
        }
        // Release gate: every motion with code must be approved by the user before anything is published.
        val motionFile = rootProject.layout.projectDirectory.file("tokens/motion.json")
        val gate = tasks.register("weaveMotionGate") {
            group = "publishing"
            description = "Fails unless every motion with code in tokens/motion.json is approved."
            inputs.file(motionFile)
            doLast {
                val problems = weave.motion.MotionGate.problems(motionFile.asFile.readText())
                if (problems.isNotEmpty()) throw org.gradle.api.GradleException(weave.motion.MotionGate.message(problems))
            }
        }
        tasks.matching { it.name.startsWith("publish") }.configureEach { dependsOn(gate) }

        afterEvaluate {
            val catalog = pluginManager.hasPlugin("version-catalog")
            val artifact = if (catalog) "weave-catalog" else "weave-" + path.removePrefix(":").replace("themes:", "theme-").replace(":", "-")
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components.getByName(if (catalog) "versionCatalog" else "release"))
                        artifactId = artifact
                    }
                }
                repositories {
                    maven {
                        name = "GitHubPackages"
                        url = uri("https://maven.pkg.github.com/muthhukumar/weave-android")
                        credentials {
                            username = System.getenv("GITHUB_ACTOR") ?: findProperty("gpr.user") as String?
                            password = System.getenv("GITHUB_TOKEN") ?: findProperty("gpr.key") as String?
                        }
                    }
                }
            }
        }
    }
}
