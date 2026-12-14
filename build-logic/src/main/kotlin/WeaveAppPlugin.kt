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
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import weave.app.WeaveAppCheck
import weave.gen.WeaveIndex

/**
 * `com.muthukumar.weave.app`: apply in every app module that uses Weave.
 * - Registers `weaveAppCheck` (no Weave rule disabled in lint.xml, a baseline or a Gradle file; no app code
 *   in a `com.muthukumar.weave` package) and runs it before every build and lint run.
 * - Forces lint's `abortOnError`, so Weave errors always fail `lint`/`check`.
 * - In the Weave repo itself, the catalog also gets `weaveCatalogIndex`: its keyword search index is generated
 *   from the components' `@WeaveComponent` annotations, so the search cannot drift from the docs.
 */
class WeaveAppPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        val repoRoot = rootProject.layout.projectDirectory
        val inWeaveRepo = rootProject.name == "weave"
        val check = tasks.register("weaveAppCheck", WeaveAppCheckTask::class.java) {
            group = "verification"
            description = "Fails if lint.xml, a lint baseline or a Gradle file disables a Weave lint rule."
            rootDir.set(repoRoot)
            weaveRepo.set(inWeaveRepo)
            sources.from(
                repoRoot.asFileTree.matching {
                    include("**/*.xml", "**/*.gradle.kts", "**/*.gradle", "**/*.kt")
                    exclude("**/build/**", "**/.gradle/**", "**/.git/**", "**/.idea/**", "**/node_modules/**", "**/.kotlin/**")
                },
            )
            marker.set(layout.buildDirectory.file("weave/weaveAppCheck.ok"))
        }
        tasks.matching { it.name == "preBuild" || it.name == "check" || it.name.startsWith("lint") }
            .configureEach { if (name != "weaveAppCheck") dependsOn(check) }

        val index = if (inWeaveRepo) {
            tasks.register("weaveCatalogIndex", CatalogIndexTask::class.java) {
                group = "weave"
                description = "Writes the catalog's keyword search index from each component's @WeaveComponent keywords."
                sources.from(
                    WeaveIndex.MODULES.map { module ->
                        rootProject.fileTree(rootProject.layout.projectDirectory.dir("$module/src/main")) { include("**/*.kt") }
                    },
                )
                root.set(repoRoot)
            }
        } else {
            null
        }

        pluginManager.withPlugin("com.android.application") {
            extensions.getByType(ApplicationAndroidComponentsExtension::class.java).finalizeDsl { android ->
                android.lint.abortOnError = true
            }
            if (index != null) {
                extensions.getByType(ApplicationAndroidComponentsExtension::class.java).onVariants { variant ->
                    variant.sources.kotlin?.addGeneratedSourceDirectory(index, CatalogIndexTask::outputDir)
                }
            }
        }
    }
}

/**
 * Writes the catalog's search index (component name → its `@WeaveComponent`/`@WeaveTemplate` keywords) as Kotlin
 * source in the catalog's build directory. A generated source, so the annotations stay the only source of truth.
 */
abstract class CatalogIndexTask : DefaultTask() {
    @get:Internal abstract val root: DirectoryProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val dir = outputDir.get().asFile.apply { mkdirs() }
        val root = root.get().asFile
        dir.resolve("ComponentIndex.kt").writeText(WeaveIndex.source(root))
        logger.lifecycle("Wrote ${dir.resolve("ComponentIndex.kt").relativeTo(root).invariantSeparatorsPath}")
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
        val violations = sources.files.sortedBy { it.invariantSeparatorsPath }.flatMap { WeaveAppCheck.scanFile(it, weaveRepo.get()) }
        if (violations.isNotEmpty()) throw GradleException(WeaveAppCheck.message(violations, root))
        marker.get().asFile.writeText("ok\n")
    }
}
