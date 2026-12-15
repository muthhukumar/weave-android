package weave.gen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import weave.tokens.TokenParser
import java.io.File

class WeaveGeneratorsTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var root: File

    private fun copy(path: String) {
        val dst = File(root, path).apply { parentFile.mkdirs() }
        File("../$path").copyTo(dst)
    }

    /** A copy of the real files the generators read and edit. */
    @Before fun setUp() {
        root = tmp.root
        listOf(
            "foundation/src/main/kotlin/com/muthukumar/weave/WeaveComponent.kt",
            "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt",
            "catalog/src/main/kotlin/com/muthukumar/weave/catalog/TemplateEntries.kt",
            "catalog/src/main/kotlin/com/muthukumar/weave/catalog/FlowEntries.kt",
            "components/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "components-extended/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "components-data/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "templates/src/test/kotlin/com/muthukumar/weave/templates/TestThemes.kt",
            "catalog/src/test/kotlin/com/muthukumar/weave/catalog/TestThemes.kt",
            "components-extended/build.gradle.kts",
            "components-data/build.gradle.kts",
            "templates/build.gradle.kts",
            "tokens/template.tokens.json",
            "settings.gradle.kts",
            "catalog/build.gradle.kts",
            "components/build.gradle.kts",
            "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogApp.kt",
            "gradle/libs.versions.toml",
        ).forEach(::copy)
    }

    private fun read(path: String) = File(root, path).readText()

    @Test fun `newComponent creates the component, its demo and a catalog entry`() {
        val changed = WeaveGenerators.newComponent(root, "Badge", "display", "0.1.0")
        assertEquals(5, changed.size)
        val main = read("components/src/main/kotlin/com/muthukumar/weave/components/WeaveBadge.kt")
        assertTrue(main.contains("@WeaveComponent(WeaveCategory.Display, since = \"0.1.0\")"))
        assertTrue(main.contains("public fun WeaveBadge(text: String, modifier: Modifier = Modifier)"))
        assertTrue(main.contains("@Preview"))
        assertTrue(read("components/src/test/kotlin/com/muthukumar/weave/components/WeaveBadgeTest.kt").contains("weaveSnapshot(\"WeaveBadge\""))
        val demo = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/WeaveBadgeDemo.kt")
        assertTrue(demo.contains("internal fun WeaveBadgeDemo()"))
        assertTrue(demo.contains("DemoColumn {"))
        assertTrue(demo.contains("DemoSection(\"Variants\")"))
        val demoTest = read("catalog/src/test/kotlin/com/muthukumar/weave/catalog/demos/WeaveBadgeDemoTest.kt")
        assertTrue(demoTest.contains("compose.weaveRenderCheck(TestThemes.all) { WeaveBadgeDemo() }"))
        val catalog = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt")
        assertTrue(catalog.contains("import com.muthukumar.weave.catalog.demos.WeaveBadgeDemo\n// weave:catalog-imports"))
        assertTrue(catalog.contains("    CatalogEntry(\"WeaveBadge\", WeaveCategory.Display) { WeaveBadgeDemo() },\n    // weave:catalog-entries"))
    }

    @Test fun `newComponent puts an opt-in component in its tier module`() {
        WeaveGenerators.newComponent(root, "Gauge", "Display", "0.1.0", "data")
        assertTrue(File(root, "components-data/src/main/kotlin/com/muthukumar/weave/components/WeaveGauge.kt").exists())
        assertTrue(File(root, "components-data/src/test/kotlin/com/muthukumar/weave/components/WeaveGaugeTest.kt").exists())
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Dial", "Display", "0.1.0", "charts") }
    }

    @Test fun `a templates component is a screen with a recipe, not a demo`() {
        val changed = WeaveGenerators.newComponent(root, "ListScreen", "Collection", "0.2.0", "templates")
        assertTrue(changed.contains("templates/src/main/kotlin/com/muthukumar/weave/templates/WeaveListScreen.kt"))
        val main = read("templates/src/main/kotlin/com/muthukumar/weave/templates/WeaveListScreen.kt")
        assertTrue(main.contains("package com.muthukumar.weave.templates"))
        assertTrue(main.contains("@WeaveTemplate(WeaveTemplateKind.Collection, since = \"0.2.0\")"))
        assertTrue(main.contains("TODO"))
        assertTrue(main.contains("@Preview"))
        assertTrue(read("templates/src/test/kotlin/com/muthukumar/weave/templates/WeaveListScreenTest.kt").contains("weaveSnapshot(\"WeaveListScreen\""))
        val recipe = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveListScreenRecipe.kt")
        assertTrue(recipe.contains("package com.muthukumar.weave.catalog.recipes"))
        assertTrue(recipe.contains("internal fun WeaveListScreenRecipe()"))
        assertTrue(read("catalog/src/test/kotlin/com/muthukumar/weave/catalog/recipes/WeaveListScreenRecipeTest.kt")
            .contains("compose.weaveRenderCheck(TestThemes.all) { WeaveListScreenRecipe() }"))
        val registry = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/TemplateEntries.kt")
        assertTrue(registry.contains("import com.muthukumar.weave.catalog.recipes.WeaveListScreenRecipe\n// weave:template-imports"))
        assertTrue(registry.contains("    TemplateEntry(\"WeaveListScreen\", WeaveTemplateKind.Collection) { WeaveListScreenRecipe() },\n    // weave:template-entries"))
        assertFalse(File(root, "catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/WeaveListScreenDemo.kt").exists())
        // C2's ST file set includes the template's docs page, and docs/index.md links to it.
        assertTrue(changed.contains("docs/patterns/templates/WeaveListScreen.md"))
        val page = read("docs/patterns/templates/WeaveListScreen.md")
        assertTrue(page, page.startsWith("# WeaveListScreen"))
        assertTrue(page, page.contains("TODO"))
        assertTrue(page, page.contains("Kind: Collection"))
        assertTrue(page, page.contains("## Slots"))
        assertTrue(page, page.contains("[`WeaveListScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveListScreenRecipe.kt)"))
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "ListScreen", "Collection", "0.2.0", "templates") }
    }

    @Test fun `a templates component accepts only a template kind`() {
        // C4.11 of the program: --category names a WeaveTemplateKind when the tier is templates.
        val e = assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Probe", "Content", "0.2.0", "templates") }
        assertTrue(e.message!!, e.message!!.contains("WeaveTemplateKind"))
        assertTrue(e.message!!, e.message!!.contains("Collection"))
        assertFalse(File(root, "templates/src/main/kotlin/com/muthukumar/weave/templates/WeaveProbe.kt").exists())
    }

    @Test fun `newComponent rejects bad input and existing components`() {
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "badge", "Display", "0.1.0") }
        val e = assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Badge", "Widgets", "0.1.0") }
        assertTrue(e.message!!.contains("Actions"))
        WeaveGenerators.newComponent(root, "WeaveBadge", "Display", "0.1.0")
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Badge", "Display", "0.1.0") }
    }

    @Test fun `a missing marker fails before anything is written`() {
        val catalog = File(root, "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt")
        catalog.writeText(catalog.readText().replace("// weave:catalog-entries", ""))
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Badge", "Display", "0.1.0") }
        assertFalse(File(root, "components/src/main/kotlin/com/muthukumar/weave/components/WeaveBadge.kt").exists())
    }

    @Test fun `newTheme creates a theme module in the app and leaves Weave alone`() {
        val app = File(root, "atlas").apply { mkdirs() }
        File(app, "settings.gradle.kts").writeText("rootProject.name = \"Atlas\"\ninclude(\":app\")")
        val before = read("settings.gradle.kts")
        val changed = WeaveGenerators.newTheme(root, "atlas", app)
        assertEquals(
            listOf("tokens/atlas.tokens.json", "themes/atlas/build.gradle.kts", "themes/atlas/consumer-rules.pro", "settings.gradle.kts"),
            changed,
        )
        val tokens = read("atlas/tokens/atlas.tokens.json")
        assertTrue(tokens.contains("\"displayName\": \"Atlas\""))
        assertTrue(tokens.contains("Atlas's theme"))
        assertEquals("atlas", TokenParser("tokens/atlas.tokens.json").parse(tokens).name)
        assertTrue(read("atlas/themes/atlas/build.gradle.kts").contains("alias(libs.plugins.weave.theme)"))
        assertEquals("rootProject.name = \"Atlas\"\ninclude(\":app\")\ninclude(\":themes:atlas\")\n", read("atlas/settings.gradle.kts"))
        assertEquals("Weave's own settings stay as they are", before, read("settings.gradle.kts"))
        assertThrows("twice", GeneratorException::class.java) { WeaveGenerators.newTheme(root, "atlas", app) }
        assertThrows("a bad name", GeneratorException::class.java) { WeaveGenerators.newTheme(root, "Atlas2!", app) }
        assertThrows("no app", GeneratorException::class.java) { WeaveGenerators.newTheme(root, "canvas", null) }
        assertThrows("not a Gradle root", GeneratorException::class.java) { WeaveGenerators.newTheme(root, "canvas", File(root, "nowhere")) }
        assertThrows("Weave itself", GeneratorException::class.java) { WeaveGenerators.newTheme(root, "canvas", root) }
    }
}
