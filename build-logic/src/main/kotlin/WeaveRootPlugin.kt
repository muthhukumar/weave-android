import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import weave.gen.GeneratorException
import weave.gen.WeaveGenerators

/** `weave.root`: applied to Weave's root project. Registers the `newComponent` and `newTheme` generators. */
class WeaveRootPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        val version = providers.gradleProperty("weave.version")
        tasks.register("newComponent", NewComponentTask::class.java) {
            group = "weave"
            description = "Creates a component: ./gradlew newComponent --name=Button --category=Actions [--tier=core|extended|data]"
            root.set(layout.projectDirectory)
            this.version.set(version.map { it.removeSuffix("-SNAPSHOT") })
        }
        tasks.register("newTheme", NewThemeTask::class.java) {
            group = "weave"
            description = "Creates an app theme: ./gradlew newTheme --name=atlas"
            root.set(layout.projectDirectory)
        }
        tasks.register("approveMotion", ApproveMotionTask::class.java) {
            group = "weave"
            description = "The user approves a motion they reviewed in the catalog: ./gradlew approveMotion --name=enter"
            registry.set(layout.projectDirectory.file("tokens/motion.json"))
        }
        Unit
    }
}

abstract class NewComponentTask : DefaultTask() {
    @get:Internal abstract val root: DirectoryProperty
    @get:Input abstract val version: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "name", description = "Component name in PascalCase, without Weave (Button → WeaveButton).")
    abstract val componentName: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "category", description = "One of WeaveCategory: Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation.")
    abstract val category: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "tier", description = "core (default, :components), extended (:components-extended) or data (:components-data).")
    abstract val tier: Property<String>

    init { outputs.upToDateWhen { false } }

    @TaskAction
    fun run() {
        val dir = root.get().asFile
        val changed = try {
            WeaveGenerators.newComponent(dir, componentName.orNull, category.orNull, version.get(), tier.orNull)
        } catch (e: GeneratorException) {
            throw GradleException(e.message!!)
        }
        val component = "Weave" + componentName.get().removePrefix("Weave")
        val module = WeaveGenerators.TIERS[tier.orNull?.lowercase() ?: "core"]
        logger.lifecycle(
            """
            |Created $component:
            |${changed.joinToString("\n") { "  $it" }}
            |Next:
            |  1. Write the component and its KDoc (replace every TODO), using only Weave.* tokens and Weave.motion.
            |  2. Add screenshot tests for its states in ${component}Test.kt.
            |  3. ./gradlew :$module:recordRoborazziDebug weaveDocs :$module:weaveAbiUpdate
            |  4. ./gradlew weaveCheck   (must pass; it tells you what to fix)
            """.trimMargin(),
        )
    }
}

abstract class NewThemeTask : DefaultTask() {
    @get:Internal abstract val root: DirectoryProperty

    @get:Input @get:Optional
    @get:Option(option = "name", description = "The app's name in lower case, e.g. atlas.")
    abstract val themeName: Property<String>

    init { outputs.upToDateWhen { false } }

    @TaskAction
    fun run() {
        val changed = try {
            WeaveGenerators.newTheme(root.get().asFile, themeName.orNull)
        } catch (e: GeneratorException) {
            throw GradleException(e.message!!)
        }
        val n = themeName.get()
        logger.lifecycle(
            """
            |Created the $n theme:
            |${changed.joinToString("\n") { "  $it" }}
            |Next:
            |  1. Edit tokens/$n.tokens.json (colours per mode, type, shapes, motion). The build validates it and says what to fix.
            |  2. Custom fonts: put .ttf files in themes/$n/src/main/res/font/ and reference them in "fonts".
            |  3. ./gradlew :components:recordRoborazziDebug :themes:$n:weaveAbiUpdate
            |  4. ./gradlew weaveCheck
            """.trimMargin(),
        )
    }
}

/** Marks one motion approved (today's date) in tokens/motion.json. Only the user runs this. */
abstract class ApproveMotionTask : DefaultTask() {
    @get:Internal abstract val registry: org.gradle.api.file.RegularFileProperty

    @get:Input @get:Optional
    @get:Option(option = "name", description = "The motion's name in tokens/motion.json, e.g. enter.")
    abstract val motionName: Property<String>

    init { outputs.upToDateWhen { false } }

    @TaskAction
    fun run() {
        val name = motionName.orNull ?: throw GradleException("Missing --name.\nFix: ./gradlew approveMotion --name=<motion from the catalog's Motion screen>")
        val file = registry.get().asFile
        val updated = try {
            weave.motion.MotionGate.approve(file.readText(), name, java.time.LocalDate.now().toString())
        } catch (e: IllegalArgumentException) {
            throw GradleException(e.message!!)
        }
        file.writeText(updated)
        logger.lifecycle("Approved $name in tokens/motion.json.")
    }
}
