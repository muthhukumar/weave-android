import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import weave.stability.StabilityReport

/**
 * Compose stability for Weave libraries:
 * - every variant compiles with `gradle/compose-stability.conf`, the list of outside types Weave treats as stable;
 * - the debug compilation writes the Compose compiler's reports to `build/weave/compose-reports`;
 * - `weaveStabilityCheck` (part of `check`, so of `weaveCheck`) fails when a composable cannot be skipped or
 *   takes a parameter that is not stable: it would recompose on every frame its caller does.
 */
object WeaveStability {
    private const val PLUGIN = "plugin:androidx.compose.compiler.plugins.kotlin"

    fun apply(project: Project): Unit = with(project) {
        extensions.getByType(ComposeCompilerGradlePluginExtension::class.java)
            .stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("gradle/compose-stability.conf"))

        val reports = layout.buildDirectory.dir("weave/compose-reports")
        val compile = tasks.withType(KotlinCompile::class.java).matching { it.name == "compileDebugKotlin" }
        compile.configureEach {
            val dir = reports.get().asFile
            outputs.dir(dir).withPropertyName("weaveComposeReports")
            // An incremental compilation reports only the files it compiled; the check needs all of them. Set as the
            // task starts, because the Kotlin plugin sets it again after this block.
            doFirst { (this as KotlinCompile).incremental = false }
            compilerOptions.freeCompilerArgs.addAll(
                "-P", "$PLUGIN:reportsDestination=${dir.invariantSeparatorsPath}",
                "-P", "$PLUGIN:metricsDestination=${dir.invariantSeparatorsPath}",
            )
        }
        val check = tasks.register("weaveStabilityCheck", WeaveStabilityTask::class.java) {
            group = "verification"
            description = "Fails if a composable of ${project.name} cannot be skipped or takes an unstable parameter."
            dependsOn(compile)
            module.set(project.name)
            reportsDir.set(reports)
            sources.from(fileTree("src/main/kotlin") { include("**/*.kt") })
            result.set(layout.buildDirectory.file("weave/stability.txt"))
        }
        tasks.named("check").configure { dependsOn(check) }
    }
}

@CacheableTask
abstract class WeaveStabilityTask : DefaultTask() {
    @get:Input abstract val module: Property<String>
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) abstract val reportsDir: DirectoryProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection
    @get:OutputFile abstract val result: RegularFileProperty

    @TaskAction
    fun run() {
        val report = reportsDir.get().asFile.listFiles { f -> f.name.endsWith("-composables.txt") }.orEmpty()
            .sortedBy { it.name }.joinToString("\n") { it.readText() }
        val texts = sources.files.sortedBy { it.invariantSeparatorsPath }.map { it.readText() }
        val violations = StabilityReport.missing(module.get(), report, texts) + StabilityReport.violations(module.get(), report, texts)
        if (violations.isNotEmpty()) throw GradleException("Compose stability:\n" + violations.joinToString("\n") { "  - $it" })
        result.get().asFile.writeText("${StabilityReport.parse(report).size} composables, all skippable with stable parameters\n")
    }
}
