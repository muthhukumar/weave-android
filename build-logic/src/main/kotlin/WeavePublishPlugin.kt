import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create

/**
 * Publishes an Android library module as com.muthukumar.weave:weave-<path> to GitHub Packages.
 * Artifact id comes from the project path: :themes:tide -> weave-theme-tide, :components -> weave-components.
 * Credentials: env GITHUB_ACTOR + GITHUB_TOKEN (CI) or gradle properties gpr.user + gpr.key (local).
 */
class WeavePublishPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("maven-publish")
        group = property("weave.group") as String
        version = property("weave.version") as String

        extensions.configure<LibraryExtension> {
            publishing { singleVariant("release") { withSourcesJar() } }
        }
        val artifact = "weave-" + path.removePrefix(":").replace("themes:", "theme-").replace(":", "-")
        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components.getByName("release"))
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
