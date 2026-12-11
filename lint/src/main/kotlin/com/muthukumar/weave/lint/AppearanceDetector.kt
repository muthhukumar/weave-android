package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiTypes
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UClass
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
 * - UI shown conditionally (`if`/`when` branch, `?.let`) outside an animated container;
 * - lazy list items without a `key` or without `Modifier.animateWeaveItem`.
 */
class AppearanceDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UCallExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        /** One report per conditional branch, at its first UI call. */
        private val reported = mutableSetOf<UElement>()

        override fun visitCallExpression(node: UCallExpression) {
            val method = node.resolve() ?: return
            if (isLazyItems(method)) {
                checkListItem(context, node, method)
                return
            }
            if (!isUiComposable(method)) return
            val branch = unanimatedBranch(node) ?: return
            if (!reported.add(branch)) return
            val name = method.sourceName
            context.report(
                INSTANT_ISSUE, node, context.getLocation(node),
                "`$name` appears and disappears instantly when this condition changes. Nothing may pop in: wrap it in " +
                    "`AnimatedVisibility(visible = …, enter = Weave.motion.expand(), exit = Weave.motion.collapse())`, or when " +
                    "switching between contents, use `AnimatedContent(state, transitionSpec = { Weave.motion.fadeThrough() })` " +
                    "and branch inside its content.",
            )
        }
    }

    private fun isUiComposable(method: PsiMethod): Boolean {
        val name = method.sourceName
        if (name.firstOrNull()?.isUpperCase() != true || name in NOT_UI) return false
        if (method.returnType != PsiTypes.voidType() && method.returnType?.canonicalText != "kotlin.Unit") return false
        return method.hasAnnotation(COMPOSABLE)
    }

    /**
     * The `if`/`when` branch or `?.let` lambda that makes [call] conditional, unless an animated container
     * or a lazy-list item (animated by the list rule) sits in between. Null when not conditional.
     */
    private fun unanimatedBranch(call: UCallExpression): UElement? {
        var branch: UElement? = null // innermost conditional around the call
        var child: UElement = call
        var parent = call.uastParent
        while (parent != null && parent !is UMethod && parent !is UClass) {
            when (parent) {
                is ULambdaExpression -> {
                    val owner = parent.uastParent as? UCallExpression
                    val ownerName = owner?.methodName ?: owner?.methodIdentifier?.name
                    // Anything inside an animated container's or a lazy item's content animates.
                    if (ownerName in ANIMATED || ownerName in LAZY_ITEMS) return null
                    if (branch == null && ownerName in SCOPE_FUNCTIONS &&
                        (owner?.uastParent as? UQualifiedReferenceExpression)?.asSourceString()?.contains("?.") == true
                    ) {
                        branch = parent
                    }
                }
                is UIfExpression -> if (branch == null && (child == parent.thenExpression || child == parent.elseExpression)) branch = child
                is USwitchClauseExpression -> if (branch == null) branch = parent
            }
            child = parent
            parent = parent.uastParent
        }
        return branch
    }

    private fun isLazyItems(method: PsiMethod): Boolean =
        method.sourceName in LAZY_ITEMS && packageOf(method) == "androidx.compose.foundation.lazy"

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
        private val ANIMATED = setOf("AnimatedVisibility", "AnimatedContent", "Crossfade", "AnimatedPane")

        private val LAZY_ITEMS = setOf("item", "items", "itemsIndexed")

        private val SCOPE_FUNCTIONS = setOf("let", "run", "also", "apply")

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
        val LIST_ISSUE = weaveIssue(
            id = "WeaveListItemMotion",
            brief = "Lazy list items that pop in and out",
            explanation = "Lazy list items need a stable `key` and `Modifier.animateWeaveItem(this, Weave.motion)` so " +
                "inserts, removals and moves animate.",
            detector = AppearanceDetector::class.java,
        )
    }
}
