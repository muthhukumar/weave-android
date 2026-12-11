package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiTypes
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UBlockExpression
import org.jetbrains.uast.UClass
import org.jetbrains.uast.UDoWhileExpression
import org.jetbrains.uast.UExpression
import org.jetbrains.uast.UForEachExpression
import org.jetbrains.uast.UForExpression
import org.jetbrains.uast.UReturnExpression
import org.jetbrains.uast.USwitchExpression
import org.jetbrains.uast.UWhileExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UIfExpression
import org.jetbrains.uast.ULambdaExpression
import org.jetbrains.uast.UMethod
import org.jetbrains.uast.UQualifiedReferenceExpression
import org.jetbrains.uast.USwitchClauseExpression
import org.jetbrains.uast.skipParenthesizedExprDown
import org.jetbrains.uast.visitor.AbstractUastVisitor

/**
 * "Nothing appears instantly" (SPEC › Motion):
 * - UI shown conditionally (`if`/`when` branch, `?.let`, a loop, after an early `return`) outside an
 *   animated container;
 * - a colour/size/alpha/text/icon picked by `if`/`when` and passed straight to UI;
 * - lazy list items without a `key` or without `Modifier.animateWeaveItem`.
 */
class AppearanceDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> =
        listOf(UCallExpression::class.java, UIfExpression::class.java, USwitchExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        /** One report per branch, loop or early return, at its first UI call. */
        private val reported = mutableSetOf<UElement>()

        override fun visitCallExpression(node: UCallExpression) {
            val method = node.resolve() ?: return
            if (isLazyItems(method)) {
                checkListItem(context, node, method)
                return
            }
            if (!isUiComposable(method)) return
            val (cause, kind) = instantCause(node) ?: return
            if (!reported.add(cause)) return
            val name = method.sourceName
            val message = when (kind) {
                Kind.Branch -> "`$name` appears and disappears instantly when this condition changes. Nothing may pop in: wrap it in " +
                    "`AnimatedVisibility(visible = …, enter = Weave.motion.expand(), exit = Weave.motion.collapse())`, or when " +
                    "switching between contents, use `AnimatedContent(state, transitionSpec = { Weave.motion.fadeThrough() })` " +
                    "and branch inside its content."
                Kind.Loop -> "`$name` is emitted by a loop, so items pop in and out when the list changes. Use " +
                    "`WeaveForEach(items, key = { it.id }) { … }` in a Column/Row, or a lazy list with `key` and " +
                    "`Modifier.animateWeaveItem(this, Weave.motion)`."
                Kind.EarlyReturn -> "`$name` shows only after an early `return` above, so it pops in when that condition " +
                    "changes. Don't return early from UI: use `AnimatedContent(state, transitionSpec = { Weave.motion.fadeThrough() }) " +
                    "{ s -> when (s) { … } }` for the alternatives."
            }
            context.report(INSTANT_ISSUE, node, context.getLocation(node), message)
        }

        override fun visitIfExpression(node: UIfExpression) = checkInstantChange(context, node)
        override fun visitSwitchExpression(node: USwitchExpression) = checkInstantChange(context, node)
    }

    private enum class Kind { Branch, Loop, EarlyReturn }

    /**
     * A value picked by `if`/`when` and passed straight into UI or a modifier changes instantly
     * (colour, size, alpha, text, icon). Values computed into a local first are not tracked.
     */
    private fun checkInstantChange(context: JavaContext, expr: UExpression) {
        val type = expr.getExpressionType()?.canonicalText ?: return
        val src = expr.asSourceString()
        val kind = when (val k = CHANGE_TYPES[type] ?: return) {
            "float" -> if (".dp" in src || "Weave.space" in src || "Weave.size" in src) "dp" else k
            "color" -> if (type == "long" && "olor" !in src) "content" else k
            else -> k
        }
        var child: UElement = expr
        var parent = expr.uastParent
        while (parent != null && parent !is UMethod && parent !is UClass) {
            if (parent is ULambdaExpression) return // the value feeds a lambda, not a parameter
            if (parent is UCallExpression) {
                val method = parent.resolve() ?: return
                val name = method.sourceName
                if (name in ANIMATED || ANIMATE_CALLS.any { name.matches(it) }) return
                if (parent.valueArguments.none { it == child }) return
                val isModifier = method.parameterList.parameters.firstOrNull()?.type?.canonicalText == "androidx.compose.ui.Modifier"
                if (!isUiComposable(method) && !isModifier) return
                if (insideAnimatedContent(parent)) return
                val rawParam = parameterName(parent, method, child)
                // The component animates this parameter itself (@WeaveAnimated): no second animation needed.
                if (rawParam != null && method.parameterList.parameters.any { it.name == rawParam && it.hasAnnotation(WEAVE_ANIMATED) }) return
                val param = rawParam?.lowercase().orEmpty()
                val k = when {
                    "color" in param || "tint" in param -> "color"
                    "alpha" in param || "scale" in param || "rotation" in param -> "float"
                    listOf("size", "width", "height", "padding", "offset", "elevation", "radius").any { it in param } -> "dp"
                    else -> kind
                }
                val fix = when (k) {
                    "color" -> "animate it: `val c by animateColorAsState(<this if/when>, Weave.motion.color())` and pass `c`"
                    "dp" -> "animate it: `val d by animateDpAsState(<this if/when>, Weave.motion.gentle())` and pass `d`"
                    "float" -> "animate it: `val f by animateFloatAsState(<this if/when>, Weave.motion.snappy())` and pass `f`"
                    else -> "swap it with motion: `AnimatedContent(<state>, transitionSpec = { Weave.motion.fadeThrough() }) { s -> … }` " +
                        "(numbers: `Weave.motion.numberRoll(targetState > initialState)`)"
                }
                context.report(
                    CHANGE_ISSUE, expr, context.getLocation(expr),
                    "This condition switches the value given to `$name` instantly. Nothing may " +
                        "change without motion: $fix.",
                )
                return
            }
            child = parent
            parent = parent.uastParent
        }
    }

    /** The parameter [arg] is passed to: its name if named, else by position (synthetic `$` params skipped). */
    private fun parameterName(call: UCallExpression, method: PsiMethod, arg: UElement): String? {
        val kt = call.sourcePsi as? org.jetbrains.kotlin.psi.KtCallElement ?: return null
        val index = call.valueArguments.indexOf(arg)
        val ktArg = kt.valueArguments.getOrNull(index) ?: return null
        ktArg.getArgumentName()?.asName?.identifier?.let { return it }
        return method.parameterList.parameters.map { it.name }.filter { !it.startsWith("$") }.getOrNull(index)
    }

    private fun insideAnimatedContent(element: UElement): Boolean {
        var p = element.uastParent
        while (p != null && p !is UMethod) {
            if (p is ULambdaExpression) {
                val owner = p.uastParent as? UCallExpression
                if ((owner?.methodName ?: owner?.methodIdentifier?.name) in ANIMATED || feedsAnimatedParameter(p)) return true
            }
            p = p.uastParent
        }
        return false
    }

    /**
     * [lambda] is passed to a content parameter marked `@WeaveAnimated`: the component swaps that content
     * with motion itself (e.g. `WeaveSheetPages`' page), so branching inside it is animated.
     */
    private fun feedsAnimatedParameter(lambda: ULambdaExpression): Boolean {
        val owner = lambda.uastParent as? UCallExpression ?: return false
        val method = owner.resolve() ?: return false
        return method.parameterList.parameters.withIndex().any { (i, param) ->
            param.hasAnnotation(WEAVE_ANIMATED) && owner.getArgumentForParameter(i)?.let { it == lambda || it.sourcePsi == lambda.sourcePsi } == true
        }
    }

    private fun isUiComposable(method: PsiMethod): Boolean {
        val name = method.sourceName
        if (name.firstOrNull()?.isUpperCase() != true || name in NOT_UI) return false
        if (method.returnType != PsiTypes.voidType() && method.returnType?.canonicalText != "kotlin.Unit") return false
        return method.hasAnnotation(COMPOSABLE)
    }

    /**
     * Why [call] can appear without motion: the innermost `if`/`when` branch, `?.let` lambda or loop around
     * it, or an early `return` before it. Null when an animated container or a lazy-list item (animated by
     * the list rule) sits in between, or when nothing makes it conditional.
     */
    private fun instantCause(call: UCallExpression): Pair<UElement, Kind>? {
        var cause: Pair<UElement, Kind>? = null
        var earlyReturn: UElement? = null
        var child: UElement = call
        var parent = call.uastParent
        while (parent != null && parent !is UMethod && parent !is UClass) {
            when (parent) {
                is ULambdaExpression -> {
                    val owner = parent.uastParent as? UCallExpression
                    val ownerName = owner?.methodName ?: owner?.methodIdentifier?.name
                    // Anything inside an animated container's or a lazy item's content animates.
                    if (ownerName in ANIMATED || ownerName in LAZY_ITEMS || feedsAnimatedParameter(parent)) return null
                    if (cause == null && ownerName in LOOP_FUNCTIONS) cause = parent to Kind.Loop
                    if (cause == null && ownerName in SCOPE_FUNCTIONS &&
                        (owner?.uastParent as? UQualifiedReferenceExpression)?.asSourceString()?.contains("?.") == true
                    ) {
                        cause = parent to Kind.Branch
                    }
                }
                is UIfExpression -> if (cause == null && (child == parent.thenExpression || child == parent.elseExpression) &&
                    !holdsForTransition(parent.condition.asSourceString())
                ) {
                    cause = child to Kind.Branch
                }
                is USwitchClauseExpression -> if (cause == null && !holdsForTransition(parent.caseValues.joinToString(" ") { it.asSourceString() })) {
                    cause = parent to Kind.Branch
                }
                is UForEachExpression, is UForExpression, is UWhileExpression, is UDoWhileExpression ->
                    if (cause == null && child != (parent as? UForEachExpression)?.iteratedValue) cause = parent to Kind.Loop
                is UBlockExpression -> if (earlyReturn == null) {
                    val before = parent.expressions.takeWhile { it != child }
                    earlyReturn = before.firstOrNull { containsOwnReturn(it) }
                }
            }
            child = parent
            parent = parent.uastParent
        }
        return cause ?: earlyReturn?.let { it to Kind.EarlyReturn }
    }

    /**
     * `if (state.currentState || state.targetState) Popup { AnimatedVisibility(state) { … } }`: the branch only
     * keeps a window composed while a `MutableTransitionState` enters or exits, so it never cuts.
     */
    private fun holdsForTransition(condition: String): Boolean =
        condition.filterNot { it.isWhitespace() }.let { ".currentState" in it && ".targetState" in it }

    /** A `return` from the enclosing function inside [statement] (not one inside a lambda). */
    private fun containsOwnReturn(statement: UExpression): Boolean {
        var found = false
        statement.accept(object : AbstractUastVisitor() {
            override fun visitLambdaExpression(node: ULambdaExpression): Boolean = true // skip lambdas
            override fun visitReturnExpression(node: UReturnExpression): Boolean {
                found = true
                return false
            }
        })
        return found
    }

    private fun isLazyItems(method: PsiMethod): Boolean =
        method.sourceName in LAZY_ITEMS &&
            packageOf(method).let { it == "androidx.compose.foundation.lazy" || it == "androidx.compose.foundation.lazy.grid" }

    private fun checkListItem(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        val name = method.sourceName
        val mapping = context.evaluator.computeArgumentMapping(node, method)
        if (name != "item" && mapping.values.none { it.name == "key" }) {
            context.report(
                LIST_ISSUE, node, context.getLocation(node),
                "`$name(…)` without `key`: list items cannot animate in, out or move. Pass a stable id, e.g. `key = { it.id }`.",
            )
        }
        val content = mapping.entries.firstOrNull { it.value.name == "content" || it.value.name == "itemContent" }
            ?.key?.skipParenthesizedExprDown() as? ULambdaExpression ?: return
        var animated = false
        content.accept(object : AbstractUastVisitor() {
            override fun visitCallExpression(node: UCallExpression): Boolean {
                if (node.methodName == "animateWeaveItem") animated = true
                return false
            }
        })
        if (!animated) {
            context.report(
                LIST_ISSUE, node, context.getLocation(node),
                "`$name { }` content does not use `Modifier.animateWeaveItem(this, Weave.motion)`, so rows pop in and out. " +
                    "Add it to the row's root modifier.",
            )
        }
    }

    companion object {
        private const val COMPOSABLE = "androidx.compose.runtime.Composable"

        /** Containers whose content lambda animates its appearance. */
        private const val WEAVE_ANIMATED = "com.muthukumar.weave.WeaveAnimated"

        private val ANIMATED = setOf("AnimatedVisibility", "AnimatedContent", "Crossfade", "AnimatedPane")

        private val LAZY_ITEMS = setOf("item", "items", "itemsIndexed")

        private val SCOPE_FUNCTIONS = setOf("let", "run", "also", "apply")

        private val LOOP_FUNCTIONS = setOf("forEach", "forEachIndexed", "repeat", "map", "mapIndexed", "onEach")

        /** Calls that animate their value argument. */
        private val ANIMATE_CALLS = listOf(Regex("animate[A-Za-z]*AsState"), Regex("updateTransition"), Regex("animateTo"))

        /** Expression type → what kind of value it is. Color and Dp are value classes, seen as long/float. */
        private val CHANGE_TYPES = mapOf(
            "androidx.compose.ui.graphics.Color" to "color", "long" to "color",
            "androidx.compose.ui.unit.Dp" to "dp",
            "float" to "float", "java.lang.Float" to "float",
            "java.lang.String" to "content", "androidx.compose.ui.graphics.vector.ImageVector" to "content",
            "androidx.compose.ui.graphics.painter.Painter" to "content", "androidx.compose.ui.text.AnnotatedString" to "content",
        )

        /** Capitalised composables that show nothing. */
        private val NOT_UI = setOf(
            "LaunchedEffect", "DisposableEffect", "SideEffect", "CompositionLocalProvider",
            "ReusableContent", "ReusableContentHost", "BackHandler", "PredictiveBackHandler",
        ) + ANIMATED

        @JvmField
        val INSTANT_ISSUE = weaveIssue(
            id = "WeaveInstantAppearance",
            brief = "UI that appears or disappears without motion",
            explanation = "Nothing in a Weave app appears instantly. UI shown under a condition (`if`, `when`, `?.let`) " +
                "must sit inside `AnimatedVisibility` or `AnimatedContent` with a `Weave.motion` transition.",
            detector = AppearanceDetector::class.java,
        )

        @JvmField
        val CHANGE_ISSUE = weaveIssue(
            id = "WeaveInstantChange",
            brief = "Visible value that changes without motion",
            explanation = "Nothing in a Weave app changes instantly. A colour, size, alpha, text or icon chosen by `if`/`when` " +
                "and passed to UI must go through `animate*AsState` with a `Weave.motion` spec, or `AnimatedContent`.",
            detector = AppearanceDetector::class.java,
        )

        @JvmField
        val LIST_ISSUE = weaveIssue(
            id = "WeaveListItemMotion",
            brief = "Lazy list items that pop in and out",
            explanation = "Lazy list items need a stable `key` and `Modifier.animateWeaveItem(this, Weave.motion)` so " +
                "inserts, removals and moves animate.",
            detector = AppearanceDetector::class.java,
        )
    }
}
