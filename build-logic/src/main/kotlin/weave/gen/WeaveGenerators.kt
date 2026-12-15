package weave.gen

import java.io.File

class GeneratorException(message: String) : Exception(message)

/**
 * `./gradlew newComponent` and `./gradlew newTheme`: create every file a component or theme needs, so
 * the architecture tests' requirements (KDoc, @WeaveComponent, modifier, @Preview, screenshot test,
 * catalog demo and entry; theme module, settings, catalog and test matrix) are met from the start.
 * Files that list things carry `// weave:<marker>` lines (`# weave:<marker>` in TOML); generated lines go
 * just above the marker.
 */
object WeaveGenerators {
    /** `--tier` → module: Core, one of the opt-in tiers, or the templates tier (SPEC "Component Tiers"). */
    val TIERS: Map<String, String> = linkedMapOf(
        "core" to "components",
        "extended" to "components-extended",
        "data" to "components-data",
        "templates" to "templates",
    )

    /** `core`, `extended` and `data` make a component; `templates` makes a screen template instead. */
    const val TEMPLATES = "templates"

    private const val PACKAGE_DIR = "kotlin/com/muthukumar/weave/components"
    private const val TEMPLATE_PACKAGE_DIR = "kotlin/com/muthukumar/weave/templates"
    private const val CATALOG = "catalog/src/main/kotlin/com/muthukumar/weave/catalog"
    private const val CATALOG_ENTRIES = "$CATALOG/CatalogEntries.kt"
    private const val TEMPLATE_ENTRIES = "$CATALOG/TemplateEntries.kt"
    private const val CATALOG_DEMOS = "$CATALOG/demos"
    private const val CATALOG_RECIPES = "$CATALOG/recipes"
    private const val CATALOG_TESTS = "catalog/src/test/kotlin/com/muthukumar/weave/catalog"
    private const val CATALOG_APP = "$CATALOG/CatalogApp.kt"
    private const val TEMPLATE_DOCS = "docs/patterns/templates"

    fun categories(root: File): List<String> {
        val text = File(root, "foundation/src/main/kotlin/com/muthukumar/weave/WeaveComponent.kt").readText()
        return Regex("""enum class WeaveCategory\s*\{([^}]*)\}""").find(text)?.groupValues?.get(1)
            ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    /** The shapes a screen template can have; `--category` names one for `--tier=templates`. */
    fun templateKinds(root: File): List<String> {
        val text = File(root, "foundation/src/main/kotlin/com/muthukumar/weave/WeaveComponent.kt").readText()
        return Regex("""enum class WeaveTemplateKind\s*\{([^}]*)\}""").find(text)?.groupValues?.get(1)
            ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    /** @return the paths created or changed, relative to [root]. */
    fun newComponent(root: File, rawName: String?, rawCategory: String?, version: String, rawTier: String? = null): List<String> {
        val base = rawName?.trim()?.removePrefix("Weave")
        if (base.isNullOrEmpty() || !Regex("^[A-Z][A-Za-z0-9]*$").matches(base)) {
            throw GeneratorException("--name must be PascalCase, e.g. --name=Button (\"Weave\" is added). Got: ${rawName ?: "nothing"}.")
        }
        val tier = rawTier?.trim()?.lowercase() ?: "core"
        val module = TIERS[tier]
            ?: throw GeneratorException("--tier must be one of ${TIERS.keys.joinToString()} (default core). Got: $rawTier.")
        val templates = tier == TEMPLATES
        val cats = if (templates) templateKinds(root) else categories(root)
        val what = if (templates) "--category for --tier=templates must be a WeaveTemplateKind" else "--category must be one of WeaveCategory"
        val category = cats.firstOrNull { it.equals(rawCategory?.trim(), ignoreCase = true) }
            ?: throw GeneratorException("$what: ${cats.joinToString()}. Got: ${rawCategory ?: "nothing"}.")
        val name = "Weave$base"
        val packageDir = if (templates) TEMPLATE_PACKAGE_DIR else PACKAGE_DIR
        val main = File(root, "$module/src/main/$packageDir/$name.kt")
        val test = File(root, "$module/src/test/$packageDir/${name}Test.kt")
        val recipe = File(root, if (templates) "$CATALOG_RECIPES/${name}Recipe.kt" else "$CATALOG_DEMOS/${name}Demo.kt")
        val recipeTest = File(
            root,
            if (templates) "$CATALOG_TESTS/recipes/${name}RecipeTest.kt" else "$CATALOG_TESTS/demos/${name}DemoTest.kt",
        )
        // A template also gets its page under docs/patterns/templates (C2's ST file set); a component has none.
        val docsPage = File(root, "$TEMPLATE_DOCS/$name.md").takeIf { templates }
        for (f in listOf(main, test, recipe, recipeTest) + listOfNotNull(docsPage)) {
            if (f.exists()) throw GeneratorException("${f.relativeTo(root).invariantSeparatorsPath} already exists. Pick another name or edit that file.")
        }
        // Check every marker before writing anything, so a failure leaves no half-made component.
        val registry = File(root, if (templates) TEMPLATE_ENTRIES else CATALOG_ENTRIES)
        requireMarker(registry, if (templates) "weave:template-imports" else "weave:catalog-imports")
        requireMarker(registry, if (templates) "weave:template-entries" else "weave:catalog-entries")

        main.parentFile.mkdirs()
        main.writeText(if (templates) templateSource(name, category, version) else componentSource(name, category, version))
        test.parentFile.mkdirs()
        test.writeText(if (templates) templateTest(name) else componentTest(name))
        recipe.parentFile.mkdirs()
        recipe.writeText(if (templates) recipeSource(name) else demoSource(name))
        recipeTest.parentFile.mkdirs()
        recipeTest.writeText(if (templates) recipeTest(name) else demoTest(name))
        if (docsPage != null) {
            docsPage.parentFile.mkdirs()
            docsPage.writeText(templatePage(name, category, version))
        }
        if (templates) {
            insertAbove(registry, "weave:template-imports", "import com.muthukumar.weave.catalog.recipes.${name}Recipe")
            insertAbove(registry, "weave:template-entries", "TemplateEntry(\"$name\", WeaveTemplateKind.$category) { ${name}Recipe() },")
        } else {
            insertAbove(registry, "weave:catalog-imports", "import com.muthukumar.weave.catalog.demos.${name}Demo")
            insertAbove(registry, "weave:catalog-entries", "CatalogEntry(\"$name\", WeaveCategory.$category) { ${name}Demo() },")
        }
        return (listOf(main, test, recipe, recipeTest, registry) + listOfNotNull(docsPage)).map { it.relativeTo(root).invariantSeparatorsPath }
    }

    /**
     * Creates a theme of an app's own in [app], the app's Gradle root: Weave itself publishes only Northstar.
     * @return the paths created or changed, relative to [app].
     */
    fun newTheme(root: File, rawName: String?, app: File?): List<String> {
        val name = rawName?.trim()
        if (name.isNullOrEmpty() || !Regex("^[a-z][a-z0-9]*$").matches(name)) {
            throw GeneratorException("--name must be the app name in lower case, e.g. --name=atlas. Got: ${rawName ?: "nothing"}.")
        }
        val settings = app?.resolve("settings.gradle.kts")
        if (settings == null || !settings.isFile) {
            throw GeneratorException("--app must be the app's Gradle root, the folder with settings.gradle.kts, e.g. --app=../atlas. Got: ${app ?: "nothing"}.")
        }
        if (app.canonicalFile == root.canonicalFile) {
            throw GeneratorException("--app is Weave itself. A theme lives in the app that uses it; Weave publishes only Northstar.")
        }
        val tokens = app.resolve("tokens/$name.tokens.json")
        val module = app.resolve("themes/$name")
        if (tokens.exists() || module.exists()) throw GeneratorException("Theme \"$name\" already exists (tokens/$name.tokens.json or themes/$name).")

        val display = name.replaceFirstChar { it.uppercase() }
        val template = root.resolve("tokens/template.tokens.json").readText()
        val comment = Regex("\"[$]comment\"\\s*:\\s*\"[^\"]*\"")
        val withComment = comment.find(template)?.let {
            template.replaceRange(it.range, "\"${'$'}comment\": \"$display's theme. Started from Weave's template; edit the values, the build says what to fix.\"")
        } ?: template
        tokens.parentFile.mkdirs()
        tokens.writeText(
            withComment
                .replaceFirst("\"name\": \"template\"", "\"name\": \"$name\"")
                .replaceFirst("\"displayName\": \"Template\"", "\"displayName\": \"$display\""),
        )
        module.mkdirs()
        val build = module.resolve("build.gradle.kts")
        build.writeText(
            """
            |// Generated from tokens/$name.tokens.json on every build: edit the JSON, never the Kotlin.
            |plugins {
            |    alias(libs.plugins.weave.theme)
            |}
            |
            |android { namespace = "com.muthukumar.weave.theme.$name" }
            |
            |dependencies {
            |    api(libs.weave.foundation)
            |}
            |""".trimMargin(),
        )
        val rules = module.resolve("consumer-rules.pro").apply { writeText("") }
        settings.writeText(settings.readText().trimEnd('\n') + "\ninclude(\":themes:$name\")\n")
        return listOf(tokens, build, rules, settings).map { it.relativeTo(app).invariantSeparatorsPath }
    }

    /** Where a module's test sources live in its own package: `components` is shared by the three component tiers. */
    private fun packageDir(module: String): String = if (module == TEMPLATES) TEMPLATE_PACKAGE_DIR else PACKAGE_DIR

    private fun requireMarker(file: File, marker: String) {
        if (!file.exists() || file.readLines().none { isMarker(it, marker) }) {
            throw GeneratorException("${file.invariantSeparatorsPath} has no `// $marker` line. Fix: restore that marker line (generated lines go above it).")
        }
    }

    private fun isMarker(line: String, marker: String): Boolean = "// $marker" in line || line.trimStart().startsWith("# $marker")

    /** Inserts [line] above the marker line, with the marker's indentation. */
    internal fun insertAbove(file: File, marker: String, line: String) {
        val lines = file.readLines()
        val i = lines.indexOfFirst { isMarker(it, marker) }
        require(i >= 0) { "${file.invariantSeparatorsPath}: marker $marker missing" }
        val indent = lines[i].takeWhile { it == ' ' }
        file.writeText((lines.subList(0, i) + (indent + line) + lines.subList(i, lines.size)).joinToString("\n") + "\n")
    }

    private fun templatePage(name: String, kind: String, version: String) = """
        |# $name
        |
        |TODO: what screen this is, and when to use it instead of composing the screen from components.
        |
        |Kind: $kind · Since $version.
        |
        |## Slots
        |
        |- `text` — TODO: what the app passes here, and how the slot looks when it is empty.
        |
        |## Recipe
        |
        |[`${name}Recipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/${name}Recipe.kt) shows the screen with sample data.
        |
        |## States
        |
        |TODO: loading, empty, error and content; what the screen does at phone and tablet widths, and at font scale 2.0.
        |""".trimMargin()

    private fun componentSource(name: String, category: String, version: String) = """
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

    private fun templateSource(name: String, kind: String, version: String) = """
        |package com.muthukumar.weave.templates
        |
        |import androidx.compose.foundation.layout.Box
        |import androidx.compose.foundation.text.BasicText
        |import androidx.compose.runtime.Composable
        |import androidx.compose.ui.Modifier
        |import androidx.compose.ui.tooling.preview.Preview
        |import com.muthukumar.weave.Weave
        |import com.muthukumar.weave.WeavePreview
        |import com.muthukumar.weave.WeaveTemplate
        |import com.muthukumar.weave.WeaveTemplateKind
        |
        |/**
        | * TODO: which screen $name is and which slots an app fills, in one or two sentences.
        | *
        | * @param text TODO: describe each slot and callback.
        | * @param modifier applied to the outer layout.
        | */
        |@WeaveTemplate(WeaveTemplateKind.$kind, since = "$version")
        |@Composable
        |public fun $name(text: String, modifier: Modifier = Modifier) {
        |    // Build only from Weave.* components and tokens; lint and the architecture tests enforce it.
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

    private fun componentTest(name: String) = """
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

    private fun templateTest(name: String) = """
        |package com.muthukumar.weave.templates
        |
        |import androidx.compose.ui.test.junit4.createComposeRule
        |import com.muthukumar.weave.testing.weaveSnapshot
        |import com.muthukumar.weave.testing.weaveVariants
        |import org.junit.Rule
        |import org.junit.Test
        |import org.junit.runner.RunWith
        |import org.robolectric.RobolectricTestRunner
        |
        |/** Screenshots of $name in every theme, mode and font scale, plus its loading, empty and error states. */
        |@RunWith(RobolectricTestRunner::class)
        |class ${name}Test {
        |    @get:Rule val compose = createComposeRule()
        |
        |    @Test
        |    fun default() = compose.weaveSnapshot("$name", weaveVariants(TestThemes.all)) { $name("$name") }
        |}
        |""".trimMargin()

    private fun demoSource(name: String) = """
        |package com.muthukumar.weave.catalog.demos
        |
        |import androidx.compose.runtime.Composable
        |import com.muthukumar.weave.catalog.DemoColumn
        |import com.muthukumar.weave.catalog.DemoSection
        |import com.muthukumar.weave.components.$name
        |
        |/**
        | * $name in every variant, size and state: one `DemoSection` per axis, short sentence-case copy.
        | */
        |@Composable
        |internal fun ${name}Demo() {
        |    DemoColumn {
        |        DemoSection("Variants") {
        |            $name("$name")
        |        }
        |    }
        |}
        |""".trimMargin()

    private fun recipeSource(name: String) = """
        |package com.muthukumar.weave.catalog.recipes
        |
        |import androidx.compose.runtime.Composable
        |import com.muthukumar.weave.templates.$name
        |
        |/**
        | * $name with fake data, as an app fills it in: copy this file and replace the sample data.
        | */
        |@Composable
        |internal fun ${name}Recipe() {
        |    $name("$name")
        |}
        |""".trimMargin()

    private fun demoTest(name: String) = """
        |package com.muthukumar.weave.catalog.demos
        |
        |import androidx.compose.ui.test.junit4.createComposeRule
        |import com.muthukumar.weave.catalog.TestThemes
        |import com.muthukumar.weave.testing.weaveRenderCheck
        |import org.junit.Rule
        |import org.junit.Test
        |import org.junit.runner.RunWith
        |import org.robolectric.RobolectricTestRunner
        |
        |/** ${name}Demo renders in every theme and mode with no accessibility errors. */
        |@RunWith(RobolectricTestRunner::class)
        |class ${name}DemoTest {
        |    @get:Rule val compose = createComposeRule()
        |
        |    @Test
        |    fun renders() = compose.weaveRenderCheck(TestThemes.all) { ${name}Demo() }
        |}
        |""".trimMargin()

    private fun recipeTest(name: String) = """
        |package com.muthukumar.weave.catalog.recipes
        |
        |import androidx.compose.ui.test.junit4.createComposeRule
        |import com.muthukumar.weave.catalog.TestThemes
        |import com.muthukumar.weave.testing.weaveRenderCheck
        |import org.junit.Rule
        |import org.junit.Test
        |import org.junit.runner.RunWith
        |import org.robolectric.RobolectricTestRunner
        |
        |/** ${name}Recipe renders in every theme and mode with no accessibility errors. */
        |@RunWith(RobolectricTestRunner::class)
        |class ${name}RecipeTest {
        |    @get:Rule val compose = createComposeRule()
        |
        |    @Test
        |    fun renders() = compose.weaveRenderCheck(TestThemes.all) { ${name}Recipe() }
        |}
        |""".trimMargin()
}
