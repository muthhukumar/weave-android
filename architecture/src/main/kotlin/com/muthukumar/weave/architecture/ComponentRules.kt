package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/** A path as text with `/` separators on every OS: Konsist paths use `\` on Windows. */
internal val String.invariantSeparatorsPath: String get() = replace('\\', '/')

/**
 * The shape every public Weave component must have (SPEC "Architecture tests"). Each violation is one
 * line: where, what is wrong, and `Fix:` what to do.
 */
object ComponentRules {
    /** The component modules: Core first, then the opt-in tiers (SPEC "Component Tiers"). */
    val MODULES: List<String> = listOf("components", "components-extended", "components-data")

    /** Screen templates: published screens built from every tier. Nothing in Weave depends on it. */
    const val TEMPLATES: String = "templates"

    /** Every module that holds public UI, templates included. */
    val ALL_MODULES: List<String> = MODULES + TEMPLATES

    /** [path] from its `/src/` down, with `/` separators: how a violation names its file, on every OS. */
    internal fun srcRelative(path: String): String = path.invariantSeparatorsPath.substringAfter("/src/")

    /**
     * Which modules each tier may use, one way only (F-MODULE / A8): Core uses nothing, an opt-in tier uses Core,
     * `components-data` may also use `components-extended`, and templates may use all three. Nothing may use
     * templates — a template is the top of the stack.
     */
    val ALLOWED_DEPENDENCIES: Map<String, Set<String>> = mapOf(
        "components" to emptySet(),
        "components-extended" to setOf("components"),
        "components-data" to setOf("components", "components-extended"),
        TEMPLATES to setOf("components", "components-extended", "components-data"),
    )

    /**
     * A tier may use the tiers [ALLOWED_DEPENDENCIES] lets it, and only those. [names] maps a module to its
     * public composables; [sources] gives a module's main source text.
     */
    fun tierViolations(names: Map<String, Set<String>>, sources: (String) -> String): List<String> {
        val out = mutableListOf<String>()
        for ((module, allowed) in ALLOWED_DEPENDENCIES) {
            val text = sources(module)
            for ((other, otherNames) in names) {
                if (other == module || other in allowed) continue
                for (name in otherNames) {
                    if (!Regex("""\b$name\s*[({]""").containsMatchIn(text)) continue
                    val fix = when {
                        other == TEMPLATES ->
                            "nothing may depend on templates; move the shared piece down into a component"
                        module == "components" ->
                            "Core must not use an opt-in tier; build it from Core parts"
                        module == "components-extended" && other == "components-data" ->
                            "components-extended must not use components-data (the dependency is one way: data may use extended)"
                        else -> "tiers depend only on Core; use a Core component or a private helper"
                    }
                    out += "$module calls $name from $other. Fix: $fix"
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
            val at = "${srcRelative(f.containingFile.path)}: $name"
            fun add(what: String, fix: String) { out += "$at: $what. Fix: $fix" }

            if (!name.startsWith("Weave")) add("public component is not named Weave*", "rename it to Weave$name")
            if (!f.hasAnnotationWithName("WeaveComponent") && !f.hasAnnotationWithName("WeaveTemplate")) {
                add(
                    "missing @WeaveComponent",
                    "annotate it @WeaveComponent(WeaveCategory.<Category>, since = \"<next version>\") " +
                        "(or @WeaveTemplate(WeaveTemplateKind.<Kind>, …) for a screen template)",
                )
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
        out += alphaLiteralViolations(scope)
        for (file in scope.files) {
            val rel = srcRelative(file.path)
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
            val rel = srcRelative(file.path)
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

    /** Blocks that run on every frame they are visible in. `drawWithCache` itself does not: its body runs once per size. */
    private val DRAW_BLOCK = Regex("""\b(Canvas\s*\(|drawBehind\s*\{|drawWithContent\s*\{|onDrawBehind\s*\{|onDrawWithContent\s*\{)""")

    /** What may not be made in them, as a call or through the companion (`Brush.linearGradient`). */
    private val DRAW_ALLOCATION = Regex("""(?<!\w)(Path\s*\(|Paint\s*\(|Brush\.\w+|TextMeasurer\s*\(|rememberTextMeasurer\s*\()""")

    /**
     * One line per `Path()`, `Paint()`, `Brush.*` or `TextMeasurer` made inside a draw block, each with its `Fix:`.
     * Made there, it is made again on every frame of an animation, and the garbage collector pauses the animation
     * to clean up.
     */
    fun drawAllocationViolations(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            val code = blankCommentsAndStrings(file.text)
            val reported = mutableSetOf<Int>()
            for (block in DRAW_BLOCK.findAll(code)) {
                val body = drawBody(code, block) ?: continue
                for (hit in DRAW_ALLOCATION.findAll(code.substring(body))) {
                    val at = body.first + hit.range.first
                    if (!reported.add(at)) continue
                    val line = code.substring(0, at).count { it == '\n' } + 1
                    val what = hit.value.removeSuffix("(").trim()
                    out += "$rel:$line: makes `$what` while drawing, on every frame. Fix: make it in `Modifier.drawWithCache { … }` " +
                        "outside `onDrawBehind`, or `remember` one and `rewind()` it"
                }
            }
        }
        return out
    }

    /**
     * An `alpha = …` assignment, or an `alpha(…)` call: the alpha of a layer, a copy of a colour, `Modifier.alpha`.
     * A value computed from state (`alpha = cover.value`) is fine; a literal is not.
     */
    private val ALPHA = Regex("""(?<![\w])alpha\s*(=\s*|\()""")

    /** A float literal in alpha position: `0.4f`, `1f`, `.5f`. */
    private val ALPHA_LITERAL = Regex("""(?<![\w.])(\d*\.\d+|\d+)(f?)""")

    /**
     * One line per literal alpha in an `alpha = …` assignment and an `alpha(…)` call (`Modifier.alpha`,
     * `graphicsLayer { alpha = … }`, `color.copy(alpha = …)`), each with its `Fix:`. `0f` and `1f` on their own are
     * allowed (fully transparent, fully opaque); any other literal freezes a theme value into the component.
     */
    fun alphaLiteralViolations(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            val code = blankCommentsAndStrings(file.text)
            for (hit in ALPHA.findAll(code)) {
                val text = code.substring(hit.range.first, alphaExpressionEnd(code, hit.range.last + 1))
                    .replace(Regex("""\s+"""), " ").trim()
                val literal = ALPHA_LITERAL.findAll(text)
                    .filter { it.groupValues[2].isNotEmpty() || it.groupValues[1].contains('.') }
                    .map { it.value }
                    .firstOrNull { it.trimEnd('f').toDoubleOrNull() !in setOf(0.0, 1.0) } ?: continue
                val line = code.substring(0, hit.range.first).count { it == '\n' } + 1
                out += "${rel}:$line: `$text` sets a literal alpha (`$literal`). Fix: read a token instead — " +
                    "`Weave.opacity.hover`, `pressed`, `dragged`, `dimmed`, `track`, `tileGround`, `skeletonHighlightLight/Dark`, `thinkingMin`"
            }
        }
        return out
    }

    /** Where an alpha expression ends: the closing bracket, comma or line end; a line that ends on an operator runs on. */
    private fun alphaExpressionEnd(code: String, from: Int): Int {
        var depth = 0
        var i = from
        while (i < code.length) {
            when (code[i]) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> if (depth == 0) return i else depth--
                ',' -> if (depth == 0) return i
                '\n' -> {
                    val sofar = code.substring(from, i).trimEnd()
                    if (sofar.isNotEmpty() && sofar.last() !in "=+-*/%?:.") return i
                }
            }
            i++
        }
        return code.length
    }

    /** Where a drag's steps arrive, one callback per pointer move. */
    private val DRAG_HANDLER = Regex("""\b(rememberDraggable2?D?State|draggable(?:2D)?|detect\w*DragGestures\w*)\s*(?=[({])""")
    private val LAUNCH = Regex("""\blaunch\s*(?=[({])""")
    private val SNAP_TO = Regex("""\.\s*snapTo\s*\(""")

    /**
     * One line per `launch { x.snapTo(…) }` inside a drag handler, each with its `Fix:`. A plain `launch` is queued: the
     * last step of a fast drag can run after the finger has lifted, cancel the animation that finishes the gesture and
     * leave the element frozen half-way.
     */
    fun dragRaceViolations(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            val code = blankCommentsAndStrings(file.text)
            val reported = mutableSetOf<Int>()
            for (drag in DRAG_HANDLER.findAll(code)) {
                val handler = callRange(code, drag.range.last + 1) ?: continue
                for (hit in LAUNCH.findAll(code.substring(handler))) {
                    val at = handler.first + hit.range.first
                    val call = callRange(code, handler.first + hit.range.last + 1) ?: continue
                    val body = code.substring(call)
                    if ("UNDISPATCHED" in body.substringBefore('{') || !SNAP_TO.containsMatchIn(body) || !reported.add(at)) continue
                    val line = code.substring(0, at).count { it == '\n' } + 1
                    out += "$rel:$line: queues `snapTo` from a drag with a plain `launch`, so a late step can cancel the animation after the " +
                        "finger lifts. Fix: `launch(start = CoroutineStart.UNDISPATCHED) { … }`, or keep the position in plain state"
                }
            }
        }
        return out
    }

    private val SUBCOMPOSE = Regex("""\b(BoxWithConstraints|SubcomposeLayout)\s*(?=[({])""")

    /** Files that may subcompose: they fill a page or a window, where no parent asks for their intrinsic size. */
    internal val SUBCOMPOSE_ALLOWED: Set<String> = setOf(
        "WeaveDrawer.kt",
        "WeaveFullScreenSheet.kt",
        "WeaveSheet.kt",
        "WeaveSnackbar.kt",
        "WeaveTopBar.kt",
        // Not a container: its own layout modifier answers the intrinsic sizes before BoxWithConstraints is asked
        // (WeaveParentSizesTest).
        "WeaveHighlightedText.kt",
    )

    /**
     * One line per `BoxWithConstraints` or `SubcomposeLayout` in a component that isn't a page or window container,
     * each with its `Fix:`. They can't answer a parent that asks for an intrinsic size (`height(IntrinsicSize.Min)`):
     * the app crashes.
     */
    fun subcomposeViolations(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            if (rel.substringAfterLast('/') in SUBCOMPOSE_ALLOWED) continue
            val code = blankCommentsAndStrings(file.text)
            for (hit in SUBCOMPOSE.findAll(code)) {
                val line = code.substring(0, hit.range.first).count { it == '\n' } + 1
                out += "$rel:$line: `${hit.groupValues[1]}` crashes in a parent that asks for an intrinsic size. " +
                    "Fix: use `Layout` with a `MeasurePolicy` that reads the constraints and answers the intrinsic sizes"
            }
        }
        return out
    }

    /** A call's arguments and trailing lambda: from the bracket at or after [from] to the end of the last one. */
    private fun callRange(code: String, from: Int): IntRange? {
        fun next(i: Int) = (i until code.length).firstOrNull { !code[it].isWhitespace() }
        val start = next(from) ?: return null
        if (code[start] == '{') return start..(matching(code, start, '{', '}') ?: return null)
        val close = matching(code, start, '(', ')') ?: return null
        val lambda = next(close + 1)?.takeIf { code[it] == '{' } ?: return start..close
        return start..(matching(code, lambda, '{', '}') ?: return null)
    }

    /** The braces of the draw block starting at [block]; for `Canvas(…) { }` the lambda after its arguments. */
    private fun drawBody(code: String, block: MatchResult): IntRange? {
        var open = block.range.last
        if (code[open] == '(') {
            val close = matching(code, open, '(', ')') ?: return null
            open = (close + 1 until code.length).firstOrNull { !code[it].isWhitespace() } ?: return null
            if (code[open] != '{') return null
        }
        return open..(matching(code, open, '{', '}') ?: return null)
    }

    private fun matching(code: String, from: Int, open: Char, close: Char): Int? {
        var depth = 0
        for (i in from until code.length) {
            if (code[i] == open) depth++
            if (code[i] == close && --depth == 0) return i
        }
        return null
    }

    /** [text] with comments and string contents replaced by spaces, so positions and line numbers stay the same. */
    private fun blankCommentsAndStrings(text: String): String =
        Regex("""/\*.*?\*/|//[^\n]*|\"{3}.*?\"{3}|"(?:\\.|[^"\\\n])*"""", RegexOption.DOT_MATCHES_ALL)
            .replace(text) { m -> m.value.map { if (it == '\n') '\n' else ' ' }.joinToString("") }

    /** Operators used through syntax (`by`, `+`, `[]`, destructuring), not by name. */
    private val OPERATORS = setOf(
        "getValue", "setValue", "provideDelegate", "plus", "minus", "times", "div", "rem", "unaryMinus", "unaryPlus",
        "not", "inc", "dec", "contains", "get", "set", "invoke", "compareTo", "rangeTo", "rangeUntil", "iterator",
        "next", "hasNext", "plusAssign", "minusAssign", "equals",
    ) + (1..9).map { "component$it" }

    private val INFIX = setOf("to", "until", "downTo", "step", "and", "or", "xor", "shl", "shr", "ushr", "zip", "into")

    /**
     * One line per import the file never uses, judged on the code with comments removed (KDoc links `[name]`
     * still count). An occurrence is not a use when it is a named argument (`key = …` inside a call), a
     * declaration (`val key`, `key: Int`), or a `Weave.` theme accessor (`Weave.size.iconSm`). Operator imports
     * count when the file uses the syntax (`by` for delegates).
     */
    fun unusedImports(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            val lines = file.text.lines()
            val body = lines.filterNot { it.trimStart().startsWith("import ") || it.trimStart().startsWith("package ") }
                .joinToString("\n")
            val code = body.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
                .replace(Regex("""(?<![:"])//.*"""), "")
            lines.forEachIndexed { i, raw ->
                val m = Regex("""^\s*import\s+([\w.`]+?)(?:\s+as\s+(\w+))?\s*;?\s*$""").matchEntire(raw) ?: return@forEachIndexed
                val path = m.groupValues[1]
                val name = m.groupValues[2].ifEmpty { path.substringAfterLast('.') }.trim('`')
                if (!isUsed(name, code, body)) out += "$rel:${i + 1}: unused import `$path`. Fix: delete the line"
            }
        }
        return out
    }

    /** A package-qualified type in code: `com.example.Thing` or `androidx.compose.ui.unit.Dp`. */
    private val FULLY_QUALIFIED_TYPE = Regex("""(?<![\w.])(?:[a-z][\w]*\.){2,}[A-Z][\w]*""")

    /**
     * One line per package-qualified name written in code in [scope], each with its `Fix:`. KDoc links, comments,
     * strings, package lines and import lines are not reported: import the type instead of writing its package.
     */
    fun fullyQualifiedNames(scope: KoScope): List<String> {
        val out = mutableListOf<String>()
        for (file in scope.files) {
            val rel = srcRelative(file.path)
            val raw = file.text.lines()
            val code = blankCommentsAndStrings(file.text).lines()
            for (i in code.indices) {
                val line = raw[i].trimStart()
                if (line.startsWith("package ") || line.startsWith("import ")) continue
                for (hit in FULLY_QUALIFIED_TYPE.findAll(code[i])) {
                    out += "$rel:${i + 1}: uses fully qualified name `${hit.value}`. Fix: import it and use the short name"
                }
            }
        }
        return out
    }

    private fun isUsed(name: String, code: String, body: String): Boolean {
        val q = Regex.escape(name)
        if (name in OPERATORS) return name !in setOf("getValue", "setValue", "provideDelegate") || Regex("""\bby\b""").containsMatchIn(code)
        if (Regex("""\[$q(\.\w+)*]""").containsMatchIn(body)) return true
        if (name in INFIX) return Regex("""\s$q\s""").containsMatchIn(code)
        if (name.first().isUpperCase()) return Regex("""(?<![\w$])$q(?![\w$])""").containsMatchIn(code)
        return Regex("""(?<![\w$])$q(?![\w$])""").findAll(code).any { hit ->
            val before = code.substring(0, hit.range.first)
            val after = code.substring(hit.range.last + 1)
            val lineBefore = before.substringAfterLast('\n')
            when {
                before.endsWith("Weave.") -> false
                Regex("""(val|var|fun|class|object)\s+$""").containsMatchIn(lineBefore) -> false
                Regex("""^\s*:(?!:)""").containsMatchIn(after) -> false
                Regex("""^\s*=(?!=)""").containsMatchIn(after) ->
                    // An assignment statement (`contentDescription = …` in `semantics { }`) is a use; a named argument is not.
                    before.endsWith(".") || Regex("""(^|[{;])\s*$""").containsMatchIn(lineBefore)
                else -> true
            }
        }
    }

    private val topLevelClass = Regex("""^(?:@\S+ )*(?:(?:public|internal|private|data|sealed|abstract|open|enum|annotation|value|fun) )*(?:class|interface|object) (\w+)""", RegexOption.MULTILINE)
    private val topLevelFunction = Regex("""^(?:@\S+ )*(?:(?:public|internal|private|inline|suspend|operator|infix|const) )*(?:fun|val|var) """, RegexOption.MULTILINE)

    /**
     * Full class names that more than one module declares, private ones too. [sources] are module, file name and text.
     * A file with top-level functions or values is itself a class, "<File>Kt".
     */
    fun duplicateClasses(sources: List<Triple<String, String, String>>): List<String> =
        sources.flatMap { (module, file, text) ->
            val pkg = Regex("""^package (\S+)""", RegexOption.MULTILINE).find(text)?.groupValues?.get(1).orEmpty()
            val names = topLevelClass.findAll(text).map { it.groupValues[1] }.toList() +
                if (topLevelFunction.containsMatchIn(text)) listOf(file.removeSuffix(".kt") + "Kt") else emptyList()
            names.map { "$pkg.$it" to module }
        }.groupBy({ it.first }, { it.second }).filterValues { it.distinct().size > 1 }
            .map { (name, modules) -> "$name is declared in ${modules.distinct().joinToString(" and ")}. Fix: rename one; a minified app can't hold both" }
}
