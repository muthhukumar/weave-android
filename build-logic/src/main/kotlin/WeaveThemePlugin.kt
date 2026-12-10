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
 * A Weave theme module (`themes/<name>`). Validates `tokens/<name>.tokens.json` and generates the theme's
 * Kotlin API into build/ on every build. A token mistake fails the build with a message naming the fix.
 */
class WeaveThemePlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("weave.android.library")
        val themeName = name
        val generate = tasks.register("generateWeaveTokens", GenerateWeaveTokens::class.java) {
            group = "weave"
            description = "Validates tokens/$themeName.tokens.json and generates the $themeName theme's Kotlin."
            tokenFile.set(rootProject.layout.projectDirectory.file("tokens/$themeName.tokens.json"))
            packageName.set("com.muthukumar.weave.theme.$themeName")
            outputDir.set(layout.buildDirectory.dir("generated/weave/kotlin"))
        }
        extensions.getByType(LibraryAndroidComponentsExtension::class.java).onVariants { variant ->
            variant.sources.kotlin?.addGeneratedSourceDirectory(generate, GenerateWeaveTokens::outputDir)
        }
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
