package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/**
 * The shape every public Weave component must have (SPEC "Architecture tests"). Each violation is one
 * line: where, what is wrong, and `Fix:` what to do.
 */
object ComponentRules {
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
                (it.returnType == null || it.returnType?.name == "Unit")
        }

    /**
     * @param scope main sources of `components`.
     * @param testSources text of the components' screenshot tests.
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
                add("no screenshot test", "add a screenshot test in components/src/test that renders $name with weaveSnapshot { }")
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
}
