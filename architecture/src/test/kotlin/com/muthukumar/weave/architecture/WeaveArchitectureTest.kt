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

    @Test fun `component tiers depend only on Core`() {
        val core = ComponentRules.publicComposables(Konsist.scopeFromDirectory("components/src/main")).map { it.name }.toSet()
        val tiers = ComponentRules.MODULES.drop(1).associateWith { m ->
            ComponentRules.publicComposables(Konsist.scopeFromDirectory("$m/src/main")).map { it.name }.toSet()
        }
        assertNone(ComponentRules.tierViolations(core, tiers) { m -> text("$m/src/main") })
    }

    @Test fun `motion registry and motion code agree`() {
        val scope = Konsist.scopeFromDirectories(listOf("foundation/src/main") + ComponentRules.MODULES.map { "$it/src/main" })
        val entries = MotionRules.parse(File(root, "tokens/motion.json").readText())
        val apis = MotionRules.apis(scope)
        assertTrue("found no @WeaveMotionApi declarations; is the scope right?", apis.size >= 10)
        assertNone(MotionRules.violations(entries, apis, MotionRules.unannotated(scope)))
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

    @Test fun `motion rules check names, statuses and annotations`() {
        val entries = MotionRules.parse(
            """{"motions": [
                {"name": "enter", "status": "named-in-spec", "approvedOn": null},
                {"name": "pulse", "status": "proposed", "approvedOn": null},
                {"name": "ambientLoop", "status": "proposed", "approvedOn": null},
                {"name": "exit", "status": "approved", "approvedOn": null},
                {"name": "snappy", "status": "named-in-spec", "approvedOn": "2026-12-11"}
            ]}""",
        )
        val scope = Konsist.scopeFromDirectory("$fixtures/motion")
        val v = MotionRules.violations(entries, MotionRules.apis(scope), MotionRules.unannotated(scope))
        fun has(s: String) = assertTrue("missing \"$s\" in\n${v.joinToString("\n")}", v.any { s in it })
        has("\"pulse\" is proposed, so it cannot be public API")
        has("@WeaveMotionApi(\"ghost\") is not in tokens/motion.json")
        has("unlabelled: public motion API without @WeaveMotionApi")
        has("\"exit\" is approved without an approvedOn date")
        has("\"snappy\" has approvedOn but status named-in-spec")
        has("\"exit\" (approved) has no public @WeaveMotionApi(\"exit\") code")
        assertTrue(v.joinToString("\n"), v.none { "ambientLoop" in it })
        assertEquals(7, v.size) // the six above + "snappy" has no code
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
