package weave.gen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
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
            "components/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "components-extended/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "components-data/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt",
            "components-extended/build.gradle.kts",
            "components-data/build.gradle.kts",
            "tokens/template.tokens.json",
            "settings.gradle.kts",
            "catalog/build.gradle.kts",
            "components/build.gradle.kts",
            "catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogApp.kt",
            "gradle/libs.versions.toml",
        ).forEach(::copy)
    }

    private fun read(path: String) = File(root, path).readText()

    @Test fun `newComponent creates the component, its test and a catalog entry`() {
        val changed = WeaveGenerators.newComponent(root, "Badge", "display", "0.1.0")
        assertEquals(3, changed.size)
        val main = read("components/src/main/kotlin/com/muthukumar/weave/components/WeaveBadge.kt")
        assertTrue(main.contains("@WeaveComponent(WeaveCategory.Display, since = \"0.1.0\")"))
        assertTrue(main.contains("public fun WeaveBadge(text: String, modifier: Modifier = Modifier)"))
        assertTrue(main.contains("@Preview"))
        assertTrue(read("components/src/test/kotlin/com/muthukumar/weave/components/WeaveBadgeTest.kt").contains("weaveSnapshot(\"WeaveBadge\""))
        val catalog = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt")
        assertTrue(catalog.contains("import com.muthukumar.weave.components.WeaveBadge\n// weave:catalog-imports"))
        assertTrue(catalog.contains("    CatalogEntry(\"WeaveBadge\", WeaveCategory.Display) { WeaveBadge(\"WeaveBadge\") },\n    // weave:catalog-entries"))
    }

    @Test fun `newComponent puts an opt-in component in its tier module`() {
        WeaveGenerators.newComponent(root, "Gauge", "Display", "0.1.0", "data")
        assertTrue(File(root, "components-data/src/main/kotlin/com/muthukumar/weave/components/WeaveGauge.kt").exists())
        assertTrue(File(root, "components-data/src/test/kotlin/com/muthukumar/weave/components/WeaveGaugeTest.kt").exists())
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newComponent(root, "Dial", "Display", "0.1.0", "charts") }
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

    @Test fun `newTheme creates tokens and module and wires it everywhere`() {
        WeaveGenerators.newTheme(root, "atlas")
        val tokens = read("tokens/atlas.tokens.json")
        assertTrue(tokens.contains("\"name\": \"atlas\""))
        assertTrue(tokens.contains("\"displayName\": \"Atlas\""))
        assertTrue(tokens.contains("Atlas's theme"))
        assertTrue(read("themes/atlas/build.gradle.kts").contains("com.muthukumar.weave.theme.atlas"))
        assertTrue(read("settings.gradle.kts").contains("include(\":themes:atlas\")\n// weave:themes"))
        assertTrue(read("catalog/build.gradle.kts").contains("implementation(project(\":themes:atlas\"))"))
        assertTrue(read("components/build.gradle.kts").contains("testImplementation(project(\":themes:atlas\"))"))
        for (module in listOf("components", "components-extended", "components-data")) {
            assertTrue(read("$module/build.gradle.kts").contains("testImplementation(project(\":themes:atlas\"))"))
            val themes = read("$module/src/test/kotlin/com/muthukumar/weave/components/TestThemes.kt")
            assertTrue(themes.contains("import com.muthukumar.weave.theme.atlas.AtlasTheme"))
            assertTrue(themes.contains("        AtlasTheme.definition,\n        // weave:themes"))
        }
        val app = read("catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogApp.kt")
        assertTrue(app.contains("import com.muthukumar.weave.theme.atlas.AtlasTheme\n// weave:catalog-theme-imports"))
        assertTrue(app.contains("    AtlasTheme.definition,\n    // weave:catalog-theme-list"))
        assertTrue(read("gradle/libs.versions.toml").contains(
            "weave-theme-atlas = { group = \"com.muthukumar.weave\", name = \"weave-theme-atlas\", version.ref = \"weave\" }\n# weave:toml-themes",
        ))
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newTheme(root, "atlas") }
        assertThrows(GeneratorException::class.java) { WeaveGenerators.newTheme(root, "Atlas2!") }
    }
}
