package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The real Weave sources must pass every rule. Run by `./gradlew weaveCheck`. */
class WeaveArchitectureTest {
    private val root = File(System.getProperty("weave.root") ?: "..")

    private fun text(dir: String): String =
        File(root, dir).takeIf { it.exists() }?.walkTopDown()?.filter { it.isFile && it.extension == "kt" }
            ?.joinToString("\n") { it.readText() } ?: ""

    private fun assertNone(violations: List<String>) =
        assertTrue("\n" + violations.joinToString("\n"), violations.isEmpty())

    @Test fun `every public component has the Weave shape`() {
        val scope = Konsist.scopeFromDirectories(ComponentRules.ALL_MODULES.map { "$it/src/main" })
        val tests = ComponentRules.ALL_MODULES.joinToString("\n") { text("$it/src/test") }
        assertNone(ComponentRules.violations(scope, tests, text("catalog/src/main")))
    }

    @Test fun `components draw grounds, borders and taps only through Layer 0`() {
        val scope = Konsist.scopeFromDirectories(ComponentRules.ALL_MODULES.map { "$it/src/main" })
        assertNone(ComponentRules.layerZeroViolations(scope))
    }

    @Test fun `drawing allocates nothing per frame`() {
        val scope = Konsist.scopeFromDirectories((listOf("foundation") + ComponentRules.ALL_MODULES).map { "$it/src/main" })
        assertNone(ComponentRules.drawAllocationViolations(scope))
    }

    @Test fun `a drag never queues its position behind the animation that ends it`() {
        val scope = Konsist.scopeFromDirectories((listOf("foundation") + ComponentRules.ALL_MODULES).map { "$it/src/main" })
        assertNone(ComponentRules.dragRaceViolations(scope))
    }

    @Test fun `a component can be asked for its intrinsic size`() {
        val scope = Konsist.scopeFromDirectories(ComponentRules.ALL_MODULES.map { "$it/src/main" })
        assertNone(ComponentRules.subcomposeViolations(scope))
    }

    /** An interaction source forgets a focus that came before anyone listened: the ring of a field focused at the start was missing. */
    @Test fun `focus is heard from the focus and not from an interaction source`() {
        val users = (listOf("foundation") + ComponentRules.ALL_MODULES).flatMap { m ->
            File(root, "$m/src/main").walkTopDown().filter { it.extension == "kt" && "collectIsFocusedAsState" in it.readText() }
        }
        assertNone(users.map { "${it.name}: collectIsFocusedAsState. Fix: var focused by remember { mutableStateOf(false) } with Modifier.onFocusChanged { focused = it.isFocused }" })
    }

    @Test fun `no source file has an unused import`() {
        val dirs = (listOf("foundation", "testing", "lint", "catalog", "architecture") + ComponentRules.ALL_MODULES +
            listOf("themes/northstar")).flatMap { m -> listOf("$m/src/main", "$m/src/test") }
            .filter { File(root, it).exists() }
        val scope = Konsist.scopeFromDirectories(dirs)
            .slice {
                val path = it.path.invariantSeparatorsPath
                "/src/test/resources/" !in path && "/build/" !in path
            }
        assertNone(ComponentRules.unusedImports(scope))
    }

    @Test fun `source files use imports instead of fully qualified names`() {
        val dirs = (listOf("foundation", "testing", "lint", "catalog", "architecture") + ComponentRules.ALL_MODULES +
            listOf("themes/northstar")).map { "$it/src/main" }.filter { File(root, it).exists() }
        val scope = Konsist.scopeFromDirectories(dirs).slice {
            "/build/" !in it.path.invariantSeparatorsPath
        }
        assertNone(ComponentRules.fullyQualifiedNames(scope))
    }

    /** Debug builds accept two modules with the same class; a minified app that uses both doesn't build. */
    @Test fun `no two modules declare the same class`() {
        val sources = (listOf("foundation", "testing") + ComponentRules.ALL_MODULES).flatMap { m ->
            File(root, "$m/src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.map { Triple(m, it.name, it.readText()) }
        }
        assertNone(ComponentRules.duplicateClasses(sources))
    }

    @Test fun `component tiers depend only in one direction and nothing uses templates`() {
        val names = ComponentRules.ALL_MODULES.associateWith { m ->
            ComponentRules.publicComposables(Konsist.scopeFromDirectory("$m/src/main")).map { it.name }.toSet()
        }
        assertNone(ComponentRules.tierViolations(names) { m -> text("$m/src/main") })
    }

}

/** Each rule catches what it should, on fixture files that are never compiled. */
class RuleFixturesTest {
    private val fixtures = "architecture/src/test/resources/fixtures"

    @Test fun `component rules report each broken rule with a fix`() {
        val scope = Konsist.scopeFromDirectory("$fixtures/components")
        val v = ComponentRules.violations(scope, testSources = "WeaveThing(\"x\")", catalogSources = "WeaveThing")
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("Thing: public component is not named Weave*")
        has("Thing: missing @WeaveComponent")
        has("Thing: missing KDoc")
        has("Thing: modifier is not the first optional parameter. Fix: move `modifier: Modifier = Modifier` before `enabled`")
        has("Thing: no @Preview")
        has("Thing: no screenshot test")
        has("Thing: no catalog entry")
        has("WeaveNoModifier: no modifier parameter")
        has("WeaveNoModifier: KDoc still has a TODO")
        has("dp literal `12.dp`")
        has("reads MaterialTheme")
        assertTrue(v.joinToString("\n"), v.none { "Good.kt" in it })
        assertTrue(v.all { "Fix:" in it })
    }

    @Test fun `unused import rule ignores named arguments and member chains but accepts real uses`() {
        val v = ComponentRules.unusedImports(Konsist.scopeFromDirectory("$fixtures/imports"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("Unused.kt:3: unused import `androidx.compose.runtime.key`. Fix: delete the line") // only `key = 1`
        has("Unused.kt:4: unused import `androidx.compose.foundation.layout.size`") // only `Weave.size.iconSm`
        has("Unused.kt:5: unused import `androidx.compose.ui.graphics.Color`")
        has("Unused.kt:6: unused import `androidx.compose.foundation.layout.width`") // alias never used
        assertEquals(v.joinToString("\n"), 4, v.size)
        assertTrue(v.joinToString("\n"), v.none { "Used.kt" in it })
    }

    @Test fun `fully qualified name rule ignores KDoc, strings, package and imports but reports code`() {
        val v = ComponentRules.fullyQualifiedNames(Konsist.scopeFromDirectory("$fixtures/fqn"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("Fqn.kt:12: uses fully qualified name `java.time.Instant`")
        has("Fqn.kt:13: uses fully qualified name `com.example.Thing`")
        assertEquals(v.joinToString("\n"), 2, v.size)
    }

    @Test fun `layer 0 rule reports each raw ground, border and tap call with a fix`() {
        val v = ComponentRules.layerZeroViolations(Konsist.scopeFromDirectory("$fixtures/components"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("RawLayerZero.kt:3: uses `androidx.compose.foundation.clickable` directly. Fix: use WeaveSurface(action = WeaveAction.Click")
        has("uses `androidx.compose.foundation.combinedClickable`")
        has("uses `androidx.compose.foundation.selection.toggleable`")
        has("uses `androidx.compose.foundation.selection.selectable`")
        has("uses `androidx.compose.foundation.border`")
        has("uses `androidx.compose.foundation.background`")
        has("uses `androidx.compose.material3.ripple`")
        has("uses `androidx.compose.ui.draw.shadow`")
        has("RawLayerZero.kt:15: uses `androidx.compose.foundation.background` directly") // fully qualified call
        assertTrue(v.joinToString("\n"), v.none { "Good.kt" in it || "Bad.kt" in it })
        // Drawing and continuous gestures are allowed; comments are skipped.
        assertTrue(v.joinToString("\n"), v.none { "drawBehind" in it || "pointerInput" in it || ":17:" in it })
        assertTrue(v.all { "Fix:" in it })
    }

    @Test fun `violation paths start after src with forward slashes, even for a Windows path`() {
        assertEquals(
            "main/kotlin/com/muthukumar/weave/components/Bad.kt",
            ComponentRules.srcRelative("""C:\work\weave\components\src\main\kotlin\com\muthukumar\weave\components\Bad.kt"""),
        )
        assertEquals(
            "main/kotlin/com/muthukumar/weave/components/Bad.kt",
            ComponentRules.srcRelative("/work/weave/components/src/main/kotlin/com/muthukumar/weave/components/Bad.kt"),
        )
    }

}

/** Fixture test of the tier direction rules: one forbidden direction per module, and the allowed ones. */
class TierDirectionRuleTest {
    private val fixtures = "architecture/src/test/resources/fixtures/tiers"
    private val root = File(System.getProperty("weave.root") ?: "..")

    private fun text(module: String): String =
        File(root, "$fixtures/$module").walkTopDown().filter { it.isFile && it.extension == "kt" }.joinToString("\n") { it.readText() }

    @Test fun `each forbidden tier direction is reported with its fix, and allowed ones are not`() {
        val names = ComponentRules.ALL_MODULES.associateWith { m ->
            ComponentRules.publicComposables(Konsist.scopeFromDirectory("$fixtures/$m")).map { it.name }.toSet()
        }
        val v = ComponentRules.tierViolations(names) { text(it) }
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        // F-MODULE, one fixture per forbidden direction: core ↛ extended / data / templates,
        // extended ↛ data / templates, data ↛ templates.
        has("components calls WeaveExtSlider from components-extended. Fix: Core must not use an opt-in tier")
        has("components calls WeaveDataChart from components-data. Fix: Core must not use an opt-in tier")
        has("components calls WeaveListScreen from templates. Fix: nothing may depend on templates")
        has("components-extended calls WeaveDataChart from components-data. Fix: components-extended must not use components-data")
        has("components-extended calls WeaveListScreen from templates. Fix: nothing may depend on templates")
        has("components-data calls WeaveListScreen from templates. Fix: nothing may depend on templates")
        // The allowed directions stay silent: data → extended, and templates → every tier.
        assertTrue(v.joinToString("\n"), v.none { "components-data calls WeaveExtSlider" in it })
        assertTrue(v.joinToString("\n"), v.none { "templates calls" in it })
        assertEquals(v.joinToString("\n"), 6, v.size)
        assertTrue(v.all { "Fix:" in it })
    }
}

/** The rule against one class name in two modules, on sources written here. */
class DuplicateClassRuleTest {
    @Test fun `a private class and a file with functions are found in two modules, and nothing else is`() {
        val v = ComponentRules.duplicateClasses(
            listOf(
                Triple("core", "Row.kt", "package a\nprivate class Dot(x: Int)\nclass Row {\n    class Inner\n}"),
                Triple("extra", "Note.kt", "package a\n@Stable private class Dot\nclass Note {\n    class Inner\n}"),
                Triple("core", "Helpers.kt", "package a\ninternal fun one() = 1"),
                Triple("extra", "Helpers.kt", "package a\n@Composable\nprivate fun two() {}"),
                Triple("other", "Dot.kt", "package b\nclass Dot"),
            ),
        )
        assertEquals(v.joinToString("\n"), 2, v.size)
        assertTrue(v[0], "a.Dot is declared in core and extra. Fix:" in v[0])
        assertTrue(v[1], "a.HelpersKt is declared in core and extra. Fix:" in v[1])
    }
}

/** Fixture test of the draw-phase rule. */
class DrawAllocationRuleTest {
    @Test fun `draw allocation rule reports each object made per frame and accepts cached ones`() {
        val v = ComponentRules.drawAllocationViolations(Konsist.scopeFromDirectory("architecture/src/test/resources/fixtures/components"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("DrawAllocations.kt:5: makes `Path` while drawing")
        has("DrawAllocations.kt:9: makes `Brush.linearGradient` while drawing")
        has("DrawAllocations.kt:11: makes `Paint` while drawing")
        has("DrawAllocations.kt:18: makes `TextMeasurer` while drawing")
        has("DrawAllocations.kt:19: makes `Path` while drawing") // fully qualified
        // Comments, strings, the drawWithCache body and remembered objects are fine.
        assertEquals(v.joinToString("\n"), 5, v.size)
        assertTrue(v.all { "Fix: make it in `Modifier.drawWithCache" in it })
    }
}

/** Fixture test of the alpha rule: a literal alpha is reported in every form, state and 0/1 are not. */
class AlphaLiteralRuleTest {
    @Test fun `alpha rule reports each literal form and accepts state, 0f, 1f, comments and strings`() {
        val v = ComponentRules.alphaLiteralViolations(
            Konsist.scopeFromDirectory("architecture/src/test/resources/fixtures/alpha"),
        )
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("Alpha.kt:9: `alpha = 0.5f`") // graphicsLayer { alpha = … }
        has("Alpha.kt:11: `alpha = 0.25f`") // color.copy(alpha = …)
        has("Alpha.kt:13: `alpha(0.3f`") // Modifier.alpha(…)
        has("Alpha.kt:15: `alpha = 1f - 0.4f * x`") // inside an expression: 0.4f is still a literal alpha
        has("Alpha.kt:17: `alpha( 0.4f`") // a multi-line call
        assertEquals(v.joinToString("\n"), 5, v.size)
        assertTrue(v.joinToString("\n"), v.all { "Fix:" in it && "Weave.opacity" in it })
        // A comment, a string, a state-driven value and 0f / 1f on their own are fine.
        assertTrue(v.joinToString("\n"), v.none { ":21:" in it || ":22:" in it || ":24:" in it || ":26:" in it || ":28:" in it })
    }
}

/** Fixture test of the drag rule. */
class DragRaceRuleTest {
    @Test fun `drag rule reports a queued snapTo and accepts an immediate one`() {
        val v = ComponentRules.dragRaceViolations(Konsist.scopeFromDirectory("architecture/src/test/resources/fixtures/drag"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("DragRace.kt:5: queues `snapTo`") // rememberDraggableState { }
        has("DragRace.kt:8: queues `snapTo`") // inside draggable( … ), over several lines
        has("DragRace.kt:15: queues `snapTo`") // detectHorizontalDragGestures { }
        // UNDISPATCHED, a plain state, snapTo outside a drag and comments are fine.
        assertEquals(v.joinToString("\n"), 3, v.size)
        assertTrue(v.all { "Fix: `launch(start = CoroutineStart.UNDISPATCHED)" in it })
    }
}

/** Fixture test of the subcomposition rule. */
class SubcomposeRuleTest {
    @Test fun `subcompose rule reports each call in a leaf and accepts a container`() {
        val v = ComponentRules.subcomposeViolations(Konsist.scopeFromDirectory("architecture/src/test/resources/fixtures/subcompose"))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("Subcompose.kt:5: `BoxWithConstraints`")
        has("Subcompose.kt:6: `SubcomposeLayout`")
        has("Subcompose.kt:7: `BoxWithConstraints`")
        // A comment, a plain Layout and WeaveSheet.kt (a container) are fine.
        assertEquals(v.joinToString("\n"), 3, v.size)
        assertTrue(v.all { "Fix: use `Layout`" in it })
    }
}

/** docs/components.md, docs/components.json and docs/index.md are generated; stale docs fail weaveCheck. */
class DocsTest {
    private val root = File(System.getProperty("weave.root") ?: "..")

    @Test fun `docs are up to date`() {
        val docs = DocsGenerator.generate(root)
        val fix = "Fix: run `./gradlew weaveDocs` and commit docs/components.md, docs/components.json and docs/index.md."
        assertEquals("docs/components.md is stale. $fix", docs.markdown, File(root, "docs/components.md").takeIf { it.exists() }?.readText())
        assertEquals("docs/components.json is stale. $fix", docs.json, File(root, "docs/components.json").takeIf { it.exists() }?.readText())
        assertEquals("docs/index.md is stale. $fix", docs.index, File(root, "docs/index.md").takeIf { it.exists() }?.readText())
    }

    @Test fun `docs list each component with its parameters and preview example`() {
        val comps = DocsGenerator.components(Konsist.scopeFromDirectory("architecture/src/test/resources/fixtures/components"))
        val md = DocsGenerator.markdown(comps, listOf("Text", "Display"))
        assertTrue(md, md.contains("## Display\n\n### "))
        assertTrue(md, md.contains("Has everything but a proper modifier. TODO: finish."))
        assertTrue(md, md.contains("### WeaveThing\n\nA labelled thing. Use it to show a short label.\n"))
        assertTrue(md, md.contains("| `label` | `String` | — | the text shown. |"))
        assertTrue(md, md.contains("| `modifier` | `Modifier` | `Modifier` |"))
        assertTrue(md, md.contains("```kotlin\nWeaveThing(\"x\")\n```"))
        assertTrue(md, !md.contains("## Text"))
        assertTrue(DocsGenerator.json(comps).contains("\"name\": \"WeaveThing\""))
        assertTrue(DocsGenerator.json(comps).contains("\"keywords\": []"))
    }

    @Test fun `a Windows module path is shown from the module down, with forward slashes`() {
        assertEquals(
            "components-extended/src/main/kotlin/com/muthukumar/weave/components/WeaveSlider.kt",
            DocsGenerator.modulePath("""C:\work\weave\components-extended\src\main\kotlin\com\muthukumar\weave\components\WeaveSlider.kt"""),
        )
        assertEquals(
            "components-data/src/main/kotlin/com/muthukumar/weave/components/WeaveChart.kt",
            DocsGenerator.modulePath("""C:\work\weave\components-data\src\main\kotlin\com\muthukumar\weave\components\WeaveChart.kt"""),
        )
        assertEquals(
            "components/src/main/kotlin/com/muthukumar/weave/components/WeaveText.kt",
            DocsGenerator.modulePath("""C:\work\weave\components\src\main\kotlin\com\muthukumar\weave\components\WeaveText.kt"""),
        )
        assertEquals(
            "templates/src/main/kotlin/com/muthukumar/weave/templates/WeaveListScreen.kt",
            DocsGenerator.modulePath("""C:\work\weave\templates\src\main\kotlin\com\muthukumar\weave\templates\WeaveListScreen.kt"""),
        )
        // A Unix path is shown exactly as before.
        assertEquals(
            "components/src/main/kotlin/com/muthukumar/weave/components/WeaveText.kt",
            DocsGenerator.modulePath("/work/weave/components/src/main/kotlin/com/muthukumar/weave/components/WeaveText.kt"),
        )
    }
}

/** docs/index.md is "I need … → use …", from keywords, with the KDoc's first sentence until Wave 1 adds them. */
class DocsIndexTest {
    private val fixtures = "architecture/src/test/resources/fixtures/docs"

    @Test fun `the index finds items by keyword, template kind and flow`() {
        val comps = DocsGenerator.components(Konsist.scopeFromDirectory(fixtures))
        val index = DocsGenerator.index(
            comps,
            listOf("Actions", "Text"),
            listOf("Collection"),
            listOf(DocsGenerator.Flow("F1 Records CRUD")),
        )
        assertTrue(index, index.startsWith("# Weave index"))
        assertTrue(index, index.contains("| save, primary action | [`WeaveFancyButton`](components.md#weavefancybutton) |"))
        assertTrue(index, index.contains("## Templates"))
        assertTrue(index, index.contains("### Collection"))
        assertTrue(index, index.contains("| inbox, task list | [`WeaveListScreen`](patterns/templates/WeaveListScreen.md) |"))
        assertTrue(index, index.contains("**F1 Records CRUD**"))
    }

    @Test fun `a component without keywords is found by the first sentence of its KDoc`() {
        val comps = DocsGenerator.components(Konsist.scopeFromDirectory(fixtures)).filter { it.name == "WeavePlain" }
        val index = DocsGenerator.index(comps, listOf("Text"), emptyList(), emptyList())
        assertTrue(index, index.contains("| A plain label for tests | [`WeavePlain`](components.md#weaveplain) |"))
    }

    @Test fun `keywords are read from the annotation, and templates are documented under their kind`() {
        val comps = DocsGenerator.components(Konsist.scopeFromDirectory(fixtures))
        val button = comps.first { it.name == "WeaveFancyButton" }
        assertEquals(listOf("save", "primary action"), button.keywords)
        assertEquals("Actions", button.category)
        assertEquals(null, button.kind)
        val screen = comps.first { it.name == "WeaveListScreen" }
        assertEquals("Collection", screen.kind)
        assertEquals("Templates", screen.category)
        val md = DocsGenerator.markdown(comps, listOf("Actions", "Text"), listOf("Collection"))
        assertTrue(md, md.contains("## Templates · Collection"))
        assertTrue(md, md.contains("### WeaveListScreen"))
        assertTrue(DocsGenerator.json(comps).contains("\"kind\": \"Collection\""))
    }

    @Test fun `flows are read from the registry text in order, and an empty registry gives none`() {
        val registry = """
            |package com.muthukumar.weave.catalog
            |
            |internal val flowEntries: List<FlowEntry> = listOf(
            |    FlowEntry("F1 Records CRUD") { RecordsCrudFlow() },
            |    FlowEntry("F2 Entry") { EntryFlow() },
            |    // weave:flow-entries (a flow package adds entries above this line)
            |)
        """.trimMargin()
        assertEquals(
            listOf(DocsGenerator.Flow("F1 Records CRUD"), DocsGenerator.Flow("F2 Entry")),
            DocsGenerator.flows(registry),
        )
        assertEquals(emptyList<DocsGenerator.Flow>(), DocsGenerator.flows("package com.muthukumar.weave.catalog\n// weave:flow-entries\n"))
    }

    @Test fun `overloads of one component appear once in the index`() {
        fun overload(name: String, since: String) = DocsGenerator.Component(
            name = name,
            category = "Display",
            since = since,
            summary = "A component with overloads.",
            params = emptyList(),
            example = "",
            file = "components/src/main/kotlin/com/muthukumar/weave/components/" + name + ".kt",
            keywords = listOf("dot", "pager"),
        )
        val comps = listOf(
            overload("WeavePageDots", "0.5.0"),
            overload("WeavePageDots", "0.5.0"),
            overload("WeaveSwipeActions", "0.5.0"),
            overload("WeaveSwipeActions", "0.5.0"),
        )
        val index = DocsGenerator.index(comps, listOf("Display"), emptyList(), emptyList())
        assertEquals(1, Regex("""\[`WeavePageDots`]""").findAll(index).count())
        assertEquals(1, Regex("""\[`WeaveSwipeActions`]""").findAll(index).count())
        val real = DocsGenerator.generate(File(System.getProperty("weave.root") ?: "..")).index
        for (name in listOf("WeavePageDots", "WeaveSwipeActions", "WeaveText", "WeaveAmountText")) {
            assertEquals("$name has one index line", 1, Regex("""\[`$name`]""").findAll(real).count())
        }
    }

    @Test fun `the fallback text keeps e-g-a sentence together and shows KDoc links as plain names`() {
        val pair = DocsGenerator.Component(
            name = "WeavePair",
            category = "Actions",
            since = "0.2.0",
            summary = "Like [WeaveButton] and [com.muthukumar.weave.WeaveSelection], plus a `[code]` and a [link](https://example.com) " +
                "inside one pill ground (e.g. copy and share). Use it for two actions.",
            params = emptyList(),
            example = "",
            file = "components/src/main/kotlin/com/muthukumar/weave/components/WeavePair.kt",
        )
        assertEquals(
            "Like WeaveButton and WeaveSelection, plus a `[code]` and a [link](https://example.com) inside one pill ground (e.g. copy and share)",
            pair.findAs,
        )
    }
}
