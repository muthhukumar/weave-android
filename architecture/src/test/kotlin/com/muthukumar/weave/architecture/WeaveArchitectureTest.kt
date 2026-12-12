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
        val scope = Konsist.scopeFromDirectories(ComponentRules.MODULES.map { "$it/src/main" })
        val tests = ComponentRules.MODULES.joinToString("\n") { text("$it/src/test") }
        assertNone(ComponentRules.violations(scope, tests, text("catalog/src/main")))
    }

    @Test fun `components draw grounds, borders and taps only through Layer 0`() {
        val scope = Konsist.scopeFromDirectories(ComponentRules.MODULES.map { "$it/src/main" })
        assertNone(ComponentRules.layerZeroViolations(scope))
    }

    @Test fun `drawing allocates nothing per frame`() {
        val scope = Konsist.scopeFromDirectories((listOf("foundation") + ComponentRules.MODULES).map { "$it/src/main" })
        assertNone(ComponentRules.drawAllocationViolations(scope))
    }

    @Test fun `a drag never queues its position behind the animation that ends it`() {
        val scope = Konsist.scopeFromDirectories((listOf("foundation") + ComponentRules.MODULES).map { "$it/src/main" })
        assertNone(ComponentRules.dragRaceViolations(scope))
    }

    @Test fun `no source file has an unused import`() {
        val dirs = listOf(
            "foundation", "components", "components-extended", "components-data", "testing", "lint", "catalog",
            "architecture", "themes/northstar", "themes/tide", "themes/quill",
        ).flatMap { m -> listOf("$m/src/main", "$m/src/test") }.filter { File(root, it).exists() }
        val scope = Konsist.scopeFromDirectories(dirs)
            .slice { "/src/test/resources/" !in it.path && "/build/" !in it.path }
        assertNone(ComponentRules.unusedImports(scope))
    }

    @Test fun `component tiers depend only on Core`() {
        val core = ComponentRules.publicComposables(Konsist.scopeFromDirectory("components/src/main")).map { it.name }.toSet()
        val tiers = ComponentRules.MODULES.drop(1).associateWith { m ->
            ComponentRules.publicComposables(Konsist.scopeFromDirectory("$m/src/main")).map { it.name }.toSet()
        }
        assertNone(ComponentRules.tierViolations(core, tiers) { m -> text("$m/src/main") })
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

/** docs/components.md and .json are generated; stale docs fail weaveCheck. */
class DocsTest {
    private val root = File(System.getProperty("weave.root") ?: "..")

    @Test fun `component docs are up to date`() {
        val (md, json) = DocsGenerator.generate(root)
        val fix = "Fix: run `./gradlew weaveDocs` and commit docs/components.md and docs/components.json."
        assertEquals("docs/components.md is stale. $fix", md, File(root, "docs/components.md").takeIf { it.exists() }?.readText())
        assertEquals("docs/components.json is stale. $fix", json, File(root, "docs/components.json").takeIf { it.exists() }?.readText())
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
    }
}
