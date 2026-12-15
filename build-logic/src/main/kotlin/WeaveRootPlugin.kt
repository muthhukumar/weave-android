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
            description = "Creates a component: ./gradlew newComponent --name=Button --category=Actions [--tier=core|extended|data|templates]"
            root.set(layout.projectDirectory)
            this.version.set(version.map { it.removeSuffix("-SNAPSHOT") })
        }
        tasks.register("newTheme", NewThemeTask::class.java) {
            group = "weave"
            description = "Creates a theme in an app: ./gradlew newTheme --name=atlas --app=../atlas"
            root.set(layout.projectDirectory)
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
    @get:Option(option = "category", description = "A WeaveCategory (Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation, Content, Media, Charts); with --tier=templates, a WeaveTemplateKind (Shell, Collection, Detail, Form, Settings, Search, Entry, Status, Conversation, Feed, Dashboard, Calendar, Board, Session, Utility).")
    abstract val category: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "tier", description = "core (default, :components), extended (:components-extended), data (:components-data) or templates (:templates, a screen template).")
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
            |  1. Write ${if (tier.orNull?.trim()?.lowercase() == WeaveGenerators.TEMPLATES) "the screen and its KDoc (replace every TODO), from Weave components and tokens" else "the component and its KDoc (replace every TODO), using only Weave.* tokens and Weave.motion"}.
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

    @get:Input @get:Optional
    @get:Option(option = "app", description = "The app's Gradle root, the folder with settings.gradle.kts, e.g. ../atlas.")
    abstract val app: Property<String>

    init { outputs.upToDateWhen { false } }

    @TaskAction
    fun run() {
        val changed = try {
            WeaveGenerators.newTheme(root.get().asFile, themeName.orNull, app.orNull?.let { root.get().asFile.resolve(it).normalize() })
        } catch (e: GeneratorException) {
            throw GradleException(e.message!!)
        }
        val n = themeName.get()
        logger.lifecycle(
            """
            |Created the $n theme in ${app.get()}:
            |${changed.joinToString("\n") { "  $it" }}
            |Next:
            |  1. Edit tokens/$n.tokens.json (colours per mode, type, shapes, motion). The build validates it and says what to fix.
            |  2. Custom fonts: put .ttf files in themes/$n/src/main/res/font/ and reference them in "fonts".
            |  3. In the app module: implementation(project(":themes:$n")), and wrap the app in ${n.replaceFirstChar { it.uppercase() }}Theme { }.
            |  4. Build the app.
            """.trimMargin(),
        )
    }
}
