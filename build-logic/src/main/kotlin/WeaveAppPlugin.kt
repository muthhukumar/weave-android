import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import weave.app.WeaveAppCheck

/**
 * `com.muthukumar.weave.app`: apply in every app module that uses Weave.
 * - Registers `weaveAppCheck` (no Weave rule disabled in lint.xml, a baseline or a Gradle file; no app code
 *   in a `com.muthukumar.weave` package) and runs it before every build and lint run.
 * - Forces lint's `abortOnError`, so Weave errors always fail `lint`/`check`.
 */
class WeaveAppPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val root = rootProject.layout.projectDirectory
        val check = tasks.register("weaveAppCheck", WeaveAppCheckTask::class.java) {
            group = "verification"
            description = "Fails if lint.xml, a lint baseline or a Gradle file disables a Weave lint rule."
            rootDir.set(root)
            weaveRepo.set(rootProject.name == "weave")
            sources.from(
                root.asFileTree.matching {
                    include("**/*.xml", "**/*.gradle.kts", "**/*.gradle", "**/*.kt")
                    exclude("**/build/**", "**/.gradle/**", "**/.git/**", "**/.idea/**", "**/node_modules/**", "**/.kotlin/**")
                },
            )
            marker.set(layout.buildDirectory.file("weave/weaveAppCheck.ok"))
        }
        tasks.matching { it.name == "preBuild" || it.name == "check" || it.name.startsWith("lint") }
            .configureEach { if (name != "weaveAppCheck") dependsOn(check) }

        pluginManager.withPlugin("com.android.application") {
            extensions.getByType(ApplicationAndroidComponentsExtension::class.java).finalizeDsl { android ->
                android.lint.abortOnError = true
            }
        }
    }
}

abstract class WeaveAppCheckTask : DefaultTask() {
    @get:Internal
    abstract val rootDir: DirectoryProperty

    /** The Weave repo itself (its catalog applies this plugin); Weave packages are expected there. */
    @get:org.gradle.api.tasks.Input
    abstract val weaveRepo: org.gradle.api.provider.Property<Boolean>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun run() {
        val root = rootDir.get().asFile
        val violations = sources.files.sorted().flatMap { WeaveAppCheck.scanFile(it, weaveRepo.get()) }
        if (violations.isNotEmpty()) throw GradleException(WeaveAppCheck.message(violations, root))
        marker.get().asFile.writeText("ok\n")
    }
}
