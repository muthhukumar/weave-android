import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.ScopedArtifacts
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import org.jetbrains.kotlin.abi.tools.AbiFilters
import org.jetbrains.kotlin.abi.tools.AbiTools
import java.io.File
import javax.inject.Inject

/**
 * Public API tracking for Weave libraries. The release classes are dumped with Kotlin's ABI tools to
 * `api/<module>.api`:
 * - `weaveAbiCheck` (part of `check`, so of `weaveCheck`) fails when the API differs from the dump;
 * - `weaveAbiUpdate` rewrites the dump. Commit it with the change, so API changes are visible in review.
 *
 * (Kotlin's built-in `abiValidation` does not yet see AGP 9 built-in-Kotlin compilations.)
 */
object WeaveAbi {
    fun apply(project: Project, kotlinVersion: String) = with(project) {
        val tools = configurations.create("weaveAbiTools") {
            isCanBeConsumed = false
            isCanBeResolved = true
        }
        dependencies.add(tools.name, "org.jetbrains.kotlin:abi-tools:$kotlinVersion")
        val reference = layout.projectDirectory.file("api/$name.api")

        fun register(taskName: String, update: Boolean) = tasks.register(taskName, WeaveAbiTask::class.java) {
            group = "verification"
            description = if (update) "Writes the public API dump api/${project.name}.api." else "Fails if the public API differs from api/${project.name}.api."
            toolClasspath.from(tools)
            referenceFile.set(reference)
            this.update.set(update)
            module.set(project.name)
            dumpFile.set(layout.buildDirectory.file("weave/abi/${project.name}.api"))
            if (update) outputs.upToDateWhen { false }
        }
        val check = register("weaveAbiCheck", update = false)
        val update = register("weaveAbiUpdate", update = true)
        tasks.named("check").configure { dependsOn(check) }

        extensions.getByType(LibraryAndroidComponentsExtension::class.java).let { ext ->
            ext.onVariants(ext.selector().withName("release")) { variant ->
            for (task in listOf(check, update)) {
                variant.artifacts.forScope(ScopedArtifacts.Scope.PROJECT).use(task)
                    .toGet(ScopedArtifact.CLASSES, WeaveAbiTask::classJars, WeaveAbiTask::classDirs)
            }
            }
        }
    }
}

abstract class WeaveAbiTask : DefaultTask() {
    @get:InputFiles @get:Classpath abstract val classJars: ListProperty<RegularFile>
    @get:InputFiles @get:Classpath abstract val classDirs: ListProperty<Directory>
    @get:Classpath abstract val toolClasspath: ConfigurableFileCollection
    @get:Input abstract val update: Property<Boolean>
    @get:Input abstract val module: Property<String>

    /** The committed dump; read by the check, written by the update (so not a task input/output). */
    @get:Internal abstract val referenceFile: RegularFileProperty

    @get:OutputFile abstract val dumpFile: RegularFileProperty

    @get:Inject abstract val workers: WorkerExecutor

    @TaskAction
    fun run() {
        val classes = classDirs.get().flatMap { d -> d.asFile.walkTopDown().filter { it.isFile && it.extension == "class" }.toList() }
        workers.classLoaderIsolation { classpath.from(toolClasspath) }.submit(AbiDumpAction::class.java) {
            classFiles.from(classes)
            output.set(dumpFile)
        }
        workers.await()
        val dump = dumpFile.get().asFile.readText()
        val ref = referenceFile.get().asFile
        val module = module.get()
        if (update.get()) {
            ref.parentFile.mkdirs()
            ref.writeText(dump)
            logger.lifecycle("Wrote $module/api/$module.api")
            return
        }
        if (!ref.exists()) {
            throw GradleException("$module has no public API dump.\nFix: run `./gradlew :$module:weaveAbiUpdate` and commit api/$module.api.")
        }
        if (ref.readText() != dump) {
            val old = ref.readLines().toSet()
            val new = dump.lines().toSet()
            val diff = (old - new).map { "  - $it" } + (new - old).map { "  + $it" }
            throw GradleException(
                "The public API of $module changed:\n${diff.take(40).joinToString("\n")}" +
                    (if (diff.size > 40) "\n  … ${diff.size - 40} more" else "") +
                    "\nFix: if the change is intended, run `./gradlew :$module:weaveAbiUpdate` and commit api/$module.api " +
                    "(say why in the commit). If not, restore the API.",
            )
        }
    }
}

interface AbiDumpParameters : WorkParameters {
    val classFiles: ConfigurableFileCollection
    val output: RegularFileProperty
}

/** Runs in an isolated classloader holding org.jetbrains.kotlin:abi-tools. */
abstract class AbiDumpAction : WorkAction<AbiDumpParameters> {
    override fun execute() {
        val tools = AbiTools.getInstance(javaClass.classLoader)
        val out = StringBuilder()
        val files: List<File> = parameters.classFiles.files.sortedBy { it.invariantSeparatorsPath }
        tools.printJvmDump(out, files, AbiFilters(emptySet(), emptySet(), emptySet(), emptySet()))
        parameters.output.get().asFile.writeText(out.toString())
    }
}
