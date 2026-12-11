package weave.gen

import java.io.File

class GeneratorException(message: String) : Exception(message)

/**
 * `./gradlew newComponent` and `./gradlew newTheme`: create every file a component or theme needs, so
 * the architecture tests' requirements (KDoc, @WeaveComponent, modifier, @Preview, screenshot test,
 * catalog entry; theme module, settings, catalog and test matrix) are met from the start.
 * Files that list things carry `// weave:<marker>` lines (`# weave:<marker>` in TOML); generated lines go
 * just above the marker.
 */
object WeaveGenerators {
    /** `--tier` → module: Core, or one of the opt-in tiers (SPEC "Component Tiers"). */
    val TIERS: Map<String, String> = linkedMapOf("core" to "components", "extended" to "components-extended", "data" to "components-data")
    private const val PACKAGE_DIR = "kotlin/com/muthukumar/weave/components"
    private const val CATALOG_ENTRIES = "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt"
    private const val CATALOG_APP = "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogApp.kt"

    fun categories(root: File): List<String> {
        val text = File(root, "foundation/src/main/kotlin/com/muthukumar/weave/WeaveComponent.kt").readText()
        return Regex("""enum class WeaveCategory\s*\{([^}]*)\}""").find(text)?.groupValues?.get(1)
            ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    /** @return the paths created or changed, relative to [root]. */
    fun newComponent(root: File, rawName: String?, rawCategory: String?, version: String, rawTier: String? = null): List<String> {
        val base = rawName?.trim()?.removePrefix("Weave")
        if (base.isNullOrEmpty() || !Regex("^[A-Z][A-Za-z0-9]*$").matches(base)) {
            throw GeneratorException("--name must be PascalCase, e.g. --name=Button (\"Weave\" is added). Got: ${rawName ?: "nothing"}.")
        }
        val cats = categories(root)
        val category = cats.firstOrNull { it.equals(rawCategory?.trim(), ignoreCase = true) }
            ?: throw GeneratorException("--category must be one of ${cats.joinToString()}. Got: ${rawCategory ?: "nothing"}.")
        val module = TIERS[rawTier?.trim()?.lowercase() ?: "core"]
            ?: throw GeneratorException("--tier must be one of ${TIERS.keys.joinToString()} (default core). Got: $rawTier.")
        val name = "Weave$base"
        val main = File(root, "$module/src/main/$PACKAGE_DIR/$name.kt")
        val test = File(root, "$module/src/test/$PACKAGE_DIR/${name}Test.kt")
        for (f in listOf(main, test)) {
            if (f.exists()) throw GeneratorException("${f.relativeTo(root)} already exists. Pick another name or edit that file.")
        }
        val catalog = File(root, CATALOG_ENTRIES)
        // Check every marker before writing anything, so a failure leaves no half-made component.
        requireMarker(catalog, "weave:catalog-imports")
        requireMarker(catalog, "weave:catalog-entries")

        main.parentFile.mkdirs()
        main.writeText(componentTemplate(name, category, version))
        test.parentFile.mkdirs()
        test.writeText(componentTestTemplate(name))
        insertAbove(catalog, "weave:catalog-imports", "import com.muthukumar.weave.components.$name")
        insertAbove(catalog, "weave:catalog-entries", "CatalogEntry(\"$name\", WeaveCategory.$category) { $name(\"$name\") },")
        return listOf(main, test, catalog).map { it.relativeTo(root).path }
    }

    /** @return the paths created or changed, relative to [root]. */
    fun newTheme(root: File, rawName: String?): List<String> {
        val name = rawName?.trim()
        if (name.isNullOrEmpty() || !Regex("^[a-z][a-z0-9]*$").matches(name)) {
            throw GeneratorException("--name must be the app name in lower case, e.g. --name=atlas. Got: ${rawName ?: "nothing"}.")
        }
        val app = name.replaceFirstChar { it.uppercase() }
        val tokens = File(root, "tokens/$name.tokens.json")
        val module = File(root, "themes/$name")
        if (tokens.exists() || module.exists()) throw GeneratorException("Theme \"$name\" already exists (tokens/$name.tokens.json or themes/$name).")
        val settings = File(root, "settings.gradle.kts")
        val catalogBuild = File(root, "catalog/build.gradle.kts")
        // Every component module screenshots every theme.
        val componentBuilds = TIERS.values.map { File(root, "$it/build.gradle.kts") }.filter { it.exists() }
        val testThemeFiles = TIERS.values.map { File(root, "$it/src/test/$PACKAGE_DIR/TestThemes.kt") }.filter { it.exists() }
        val catalogApp = File(root, CATALOG_APP)
        val toml = File(root, "gradle/libs.versions.toml")
        requireMarker(settings, "weave:themes")
        requireMarker(catalogApp, "weave:catalog-theme-imports")
        requireMarker(catalogApp, "weave:catalog-theme-list")
        requireMarker(toml, "weave:toml-themes")
        requireMarker(catalogBuild, "weave:catalog-themes")
        if (componentBuilds.isEmpty()) throw GeneratorException("No component module found (components/build.gradle.kts).")
        componentBuilds.forEach { requireMarker(it, "weave:test-themes") }
        testThemeFiles.forEach {
            requireMarker(it, "weave:theme-imports")
            requireMarker(it, "weave:themes")
        }

        val template = File(root, "tokens/template.tokens.json").readText()
        val comment = Regex("\"[$]comment\"\\s*:\\s*\"[^\"]*\"")
        val withComment = comment.find(template)?.let {
            template.replaceRange(it.range, "\"${'$'}comment\": \"$app's theme. Started from template.tokens.json; edit the values, then run ./gradlew weaveCheck.\"")
        } ?: template
        tokens.writeText(
            withComment
                .replaceFirst("\"name\": \"template\"", "\"name\": \"$name\"")
                .replaceFirst("\"displayName\": \"Template\"", "\"displayName\": \"$app\""),
        )
        module.mkdirs()
        File(module, "build.gradle.kts").writeText(
            """
            |plugins {
            |    id("weave.theme")
            |    id("weave.publish")
            |}
            |
            |android { namespace = "com.muthukumar.weave.theme.$name" }
            |
            |dependencies {
            |    api(project(":foundation"))
            |}
            |""".trimMargin(),
        )
        File(module, "consumer-rules.pro").writeText("")
        insertAbove(settings, "weave:themes", "include(\":themes:$name\")")
        insertAbove(catalogBuild, "weave:catalog-themes", "implementation(project(\":themes:$name\"))")
        componentBuilds.forEach { insertAbove(it, "weave:test-themes", "testImplementation(project(\":themes:$name\"))") }
        testThemeFiles.forEach {
            insertAbove(it, "weave:theme-imports", "import com.muthukumar.weave.theme.$name.${app}Theme")
            insertAbove(it, "weave:themes", "${app}Theme.definition,")
        }
        insertAbove(catalogApp, "weave:catalog-theme-imports", "import com.muthukumar.weave.theme.$name.${app}Theme")
        insertAbove(catalogApp, "weave:catalog-theme-list", "${app}Theme.definition,")
        insertAbove(toml, "weave:toml-themes", "weave-theme-$name = { group = \"com.muthukumar.weave\", name = \"weave-theme-$name\", version.ref = \"weave\" }")
        return (listOf(tokens, File(module, "build.gradle.kts"), File(module, "consumer-rules.pro"), settings, catalogBuild) + componentBuilds + testThemeFiles + listOf(catalogApp, toml))
            .map { it.relativeTo(root).path }
    }

    private fun requireMarker(file: File, marker: String) {
        if (!file.exists() || file.readLines().none { isMarker(it, marker) }) {
            throw GeneratorException("${file.path} has no `// $marker` line. Fix: restore that marker line (generated lines go above it).")
        }
    }

    private fun isMarker(line: String, marker: String): Boolean = "// $marker" in line || line.trimStart().startsWith("# $marker")

    /** Inserts [line] above the marker line, with the marker's indentation. */
    internal fun insertAbove(file: File, marker: String, line: String) {
        val lines = file.readLines()
        val i = lines.indexOfFirst { isMarker(it, marker) }
        require(i >= 0) { "${file.path}: marker $marker missing" }
        val indent = lines[i].takeWhile { it == ' ' }
        file.writeText((lines.subList(0, i) + (indent + line) + lines.subList(i, lines.size)).joinToString("\n") + "\n")
    }

    private fun componentTemplate(name: String, category: String, version: String) = """
        |package com.muthukumar.weave.components
        |
        |import androidx.compose.foundation.layout.Box
        |import androidx.compose.foundation.text.BasicText
        |import androidx.compose.runtime.Composable
        |import androidx.compose.ui.Modifier
        |import androidx.compose.ui.tooling.preview.Preview
        |import com.muthukumar.weave.Weave
        |import com.muthukumar.weave.WeaveCategory
        |import com.muthukumar.weave.WeaveComponent
        |import com.muthukumar.weave.WeavePreview
        |
        |/**
        | * TODO: what $name is for and when to use it, in one or two sentences.
        | *
        | * @param text TODO: describe each parameter.
        | * @param modifier applied to the outer layout.
        | */
        |@WeaveComponent(WeaveCategory.$category, since = "$version")
        |@Composable
        |public fun $name(text: String, modifier: Modifier = Modifier) {
        |    // Build only from Weave.* tokens and Weave.motion; lint and the architecture tests enforce it.
        |    Box(modifier) {
        |        BasicText(text, style = Weave.type.body.copy(color = Weave.colors.text))
        |    }
        |}
        |
        |@Preview
        |@Composable
        |private fun ${name}Preview() {
        |    WeavePreview { $name("$name") }
        |}
        |""".trimMargin()

    private fun componentTestTemplate(name: String) = """
        |package com.muthukumar.weave.components
        |
        |import androidx.compose.ui.test.junit4.createComposeRule
        |import com.muthukumar.weave.testing.weaveSnapshot
        |import com.muthukumar.weave.testing.weaveVariants
        |import org.junit.Rule
        |import org.junit.Test
        |import org.junit.runner.RunWith
        |import org.robolectric.RobolectricTestRunner
        |
        |/** Screenshots of $name in every theme, mode and font scale. Add a test per meaningful state. */
        |@RunWith(RobolectricTestRunner::class)
        |class ${name}Test {
        |    @get:Rule val compose = createComposeRule()
        |
        |    @Test
        |    fun default() = compose.weaveSnapshot("$name", weaveVariants(TestThemes.all)) { $name("$name") }
        |}
        |""".trimMargin()
}
