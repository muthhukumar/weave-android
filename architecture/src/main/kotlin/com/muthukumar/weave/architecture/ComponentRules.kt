package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/**
 * The shape every public Weave component must have (SPEC "Architecture tests"). Each violation is one
 * line: where, what is wrong, and `Fix:` what to do.
 */
object ComponentRules {
    /** The component modules: Core first, then the opt-in tiers (SPEC "Component Tiers"). */
    val MODULES: List<String> = listOf("components", "components-extended", "components-data")

    /**
     * A tier may use Core and itself, never another tier: `components-extended` and `components-data`
     * both depend only on `:components`. [tiers] maps a tier module to its public composables;
     * [sources] gives a module's main source text.
     */
    fun tierViolations(core: Set<String>, tiers: Map<String, Set<String>>, sources: (String) -> String): List<String> {
        val out = mutableListOf<String>()
        val coreText = sources(MODULES.first())
        for ((module, names) in tiers) {
            for (name in names) {
                if (Regex("""\b$name\s*[({]""").containsMatchIn(coreText)) {
                    out += "components (Core) calls $name from $module. Fix: Core must not use an opt-in tier; build it from Core parts"
                }
            }
            for ((other, otherText) in tiers.keys.filter { it != module }.map { it to sources(it) }) {
                for (name in names) {
                    if (Regex("""\b$name\s*[({]""").containsMatchIn(otherText)) {
                        out += "$other calls $name from $module. Fix: tiers depend only on Core; use a Core component or a private helper"
                    }
                }
            }
        }
        return out
    }

    /** dp literals other than 0.dp: components take sizes and spacing from `Weave.space`/`Weave.size`. */
    private val DP_LITERAL = Regex("""(?<![\w.])(\d+(?:\.\d+)?f?)\.dp\b""")

    /**
     * Public composables that emit UI. Composables returning a value (`rememberXState(): XState`) are
     * state holders, not components, so they are left out.
     */
    fun publicComposables(scope: KoScope): List<KoFunctionDeclaration> =
        scope.functions(false, false).filter {
            it.isTopLevel && it.hasPublicOrDefaultModifier &&
                it.hasAnnotationWithName("Composable") && !it.hasAnnotationWithName("Preview") &&
                !it.hasAnnotationWithName("WeaveInternalApi") &&
                (it.returnType == null || it.returnType?.name == "Unit")
        }

    /**
     * @param scope main sources of every module in [MODULES].
     * @param testSources text of those modules' screenshot tests.
     * @param catalogSources text of the catalog app's sources.
     */
    fun violations(scope: KoScope, testSources: String, catalogSources: String): List<String> {
        val out = mutableListOf<String>()
        for (f in publicComposables(scope)) {
            val name = f.name
            val at = "${f.containingFile.path.substringAfter("/src/")}: $name"
            fun add(what: String, fix: String) { out += "$at: $what. Fix: $fix" }

            if (!name.startsWith("Weave")) add("public component is not named Weave*", "rename it to Weave$name")
            if (!f.hasAnnotationWithName("WeaveComponent")) {
                add("missing @WeaveComponent", "annotate it @WeaveComponent(WeaveCategory.<Category>, since = \"<next version>\")")
            }
            if (!f.hasKDoc) add("missing KDoc", "add a KDoc saying what it is for and when to use it")
            if (f.kDoc?.text?.contains("TODO") == true) add("KDoc still has a TODO", "write the KDoc and every @param")

            val firstOptional = f.parameters.firstOrNull { it.defaultValue != null }
            val mod = f.parameters.firstOrNull { it.name == "modifier" }
            when {
                mod == null -> add("no modifier parameter", "add `modifier: Modifier = Modifier` as the first optional parameter")
                mod.type.name != "Modifier" || mod.defaultValue != "Modifier" ->
                    add("modifier parameter is not `modifier: Modifier = Modifier`", "declare it exactly as `modifier: Modifier = Modifier`")
                firstOptional?.name != "modifier" ->
                    add("modifier is not the first optional parameter", "move `modifier: Modifier = Modifier` before `${firstOptional?.name}`")
            }

            val call = Regex("""\b$name\s*[({]""")
            val hasPreview = f.containingFile.functions(false, false).any { p ->
                p.hasAnnotationWithName("Preview") && call.containsMatchIn(p.text)
            }
            if (!hasPreview) add("no @Preview", "add a private @Preview function in the same file that shows $name")
            if (!call.containsMatchIn(testSources)) {
                add("no screenshot test", "add a screenshot test in its module's src/test that renders $name with weaveSnapshot { }")
            }
            if (!Regex("""\b$name\b""").containsMatchIn(catalogSources)) {
                add("no catalog entry", "add $name to the catalog app's component list")
            }
        }
        for (file in scope.files) {
            val rel = file.path.substringAfter("/src/")
            file.text.lines().forEachIndexed { i, line ->
                if (line.trimStart().startsWith("//") || line.trimStart().startsWith("*")) return@forEachIndexed
                DP_LITERAL.findAll(line).filter { it.groupValues[1].trimEnd('f').toDouble() != 0.0 }.forEach {
                    out += "$rel:${i + 1}: dp literal `${it.value}` in a component. Fix: use `Weave.space.*` or `Weave.size.*` " +
                        "(add a token if none fits)"
                }
                if ("MaterialTheme." in line) {
                    out += "$rel:${i + 1}: reads MaterialTheme. Fix: read `Weave.colors`/`Weave.type`/`Weave.shapes` instead"
                }
            }
        }
        return out
    }

    /**
     * Raw Compose calls a component may not make: every ground, border, shadow and tap goes through Layer 0
     * (`WeaveSurface`, `Modifier.weaveInteractive`, SPEC "Layer 0"). Drawing (`Canvas`, `drawBehind`…) and
     * continuous gestures (`pointerInput`, `draggable`) stay allowed.
     */
    val LAYER_ZERO_FORBIDDEN: Map<String, String> = mapOf(
        "androidx.compose.foundation.clickable" to "WeaveSurface(action = WeaveAction.Click(…), indication = …)",
        "androidx.compose.foundation.combinedClickable" to "WeaveSurface(action = WeaveAction.Click(…, onLongClick = …), indication = …)",
        "androidx.compose.foundation.selection.toggleable" to "WeaveSurface(action = WeaveAction.Toggle(…), indication = …)",
        "androidx.compose.foundation.selection.triStateToggleable" to "WeaveSurface(action = WeaveAction.Toggle(…), indication = …)",
        "androidx.compose.foundation.selection.selectable" to "WeaveSurface(action = WeaveAction.Select(…), indication = …)",
        "androidx.compose.foundation.border" to "WeaveSurface(border = …) (one border, replacing the resting one)",
        "androidx.compose.foundation.background" to "WeaveSurface(ground = …, shape = …)",
        "androidx.compose.foundation.indication" to "WeaveSurface(indication = …)",
        "androidx.compose.material3.ripple" to "WeaveIndication.TonalRipple or PressScale",
        "androidx.compose.material.ripple" to "WeaveIndication.TonalRipple or PressScale",
        "androidx.compose.ui.draw.shadow" to "WeaveSurface(lift = WeaveLift.Raised or Overlay)",
    )

    /** One line per raw Layer 0 call (by import or fully qualified name) in [scope], each with its `Fix:`. */
    fun layerZeroViolations(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = file.path.substringAfter("/src/")
            file.text.lines().forEachIndexed { i, raw ->
                val line = raw.trim()
                if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) return@forEachIndexed
                for ((name, fix) in LAYER_ZERO_FORBIDDEN) {
                    val hit = if (line.startsWith("import ")) {
                        Regex("""^import\s+${Regex.escape(name)}(\.\w+)*(\s+as\s+\w+)?$""").matches(line)
                    } else {
                        Regex("""${Regex.escape(name)}\s*[({]""").containsMatchIn(line)
                    }
                    if (hit) out += "$rel:${i + 1}: uses `$name` directly. Fix: use $fix"
                }
            }
        }
        return out
    }
}
