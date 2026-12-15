import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import weave.tokens.KotlinGenerator
import weave.tokens.TokenException
import weave.tokens.TokenParser

/**
 * A Weave theme module (`themes/<name>`), in Weave or in an app (`newTheme` makes one). Validates `tokens/<name>.tokens.json` and generates the theme's
 * Kotlin API into build/ on every build. A token mistake fails the build with a message naming the fix.
 */
class WeaveThemePlugin : Plugin<Project> {
    companion object {
        /**
         * Validates tokens/<tokens>.tokens.json and generates its Kotlin into [project]'s build/ as part of
         * every variant. Theme modules use it for their theme; foundation uses it for the neutral preview theme.
         */
        fun generateTokens(project: Project, tokens: String, packageName: String) = with(project) {
            val generate = tasks.register("generateWeaveTokens", GenerateWeaveTokens::class.java) {
                group = "weave"
                description = "Validates tokens/$tokens.tokens.json and generates its Kotlin."
                tokenFile.set(rootProject.layout.projectDirectory.file("tokens/$tokens.tokens.json"))
                this.packageName.set(packageName)
                outputDir.set(layout.buildDirectory.dir("generated/weave/kotlin"))
            }
            extensions.getByType(LibraryAndroidComponentsExtension::class.java).onVariants { variant ->
                variant.sources.kotlin?.addGeneratedSourceDirectory(generate, GenerateWeaveTokens::outputDir)
            }
        }
    }

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("weave.android.library")
        generateTokens(this, tokens = name, packageName = "com.muthukumar.weave.theme.$name")
    }
}

@CacheableTask
abstract class GenerateWeaveTokens : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tokenFile: RegularFileProperty

    @get:Input
    abstract val packageName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val file = tokenFile.get().asFile
        val rel = "tokens/${file.name}"
        val model = try {
            TokenParser(rel).parse(file.readText())
        } catch (e: TokenException) {
            throw GradleException(
                "Weave tokens are invalid (${e.errors.size} problem${if (e.errors.size == 1) "" else "s"}):\n\n" +
                    e.errors.joinToString("\n\n") + "\n",
            )
        }
        val out = outputDir.get().asFile
        out.deleteRecursively()
        val dir = out.resolve(packageName.get().replace('.', '/'))
        dir.mkdirs()
        val app = model.name.replaceFirstChar { it.uppercase() }
        dir.resolve("${app}Theme.kt").writeText(KotlinGenerator(model, packageName.get(), rel).generate())
    }
}
