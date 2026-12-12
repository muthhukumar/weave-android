package com.muthukumar.weave.lint

import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UResolvable
import org.jetbrains.uast.toUElement

/**
 * `WeaveSegmented` holds two to four options: with more, the labels are cut as soon as the text grows. Reports option
 * lists whose size is written in the code: a `listOf(…)`, a `val` holding one, or either of them `.map`ped. Lists known
 * only at run time are left alone.
 */
class SegmentedOptionsDetector : Detector(), SourceCodeScanner {
    override fun getApplicableMethodNames(): List<String> = listOf("WeaveSegmented")

    override fun visitMethodCall(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        if (!packageOf(method).inPackage("com.muthukumar.weave")) return
        val args = (node.sourcePsi as? KtCallExpression)?.valueArguments ?: return
        val options = args.firstOrNull { it.getArgumentName()?.asName?.identifier == "options" }
            ?: args.firstOrNull()?.takeIf { !it.isNamed() }
            ?: return
        val count = staticSize(options.getArgumentExpression()) ?: return
        if (count <= MAX) return
        context.report(
            ISSUE, node, context.getLocation(node),
            "`WeaveSegmented` with $count options: more than $MAX labels are cut off at large font sizes. " +
                "Fix: use `WeaveChipRow(singleChoice = true)` with a `WeaveChip` per option, or `WeaveTabs` when each option shows its own page.",
        )
    }

    /** How many items [e] has when the code says so; null when only running it would tell. */
    private fun staticSize(e: KtExpression?, depth: Int = 0): Int? = when {
        e == null || depth > MAX_DEPTH -> null
        e is KtParenthesizedExpression -> staticSize(e.expression, depth + 1)
        e is KtCallExpression ->
            e.valueArguments.takeIf { args -> e.calleeExpression?.text == "listOf" && args.none { it.getSpreadElement() != null } }?.size
        e is KtDotQualifiedExpression ->
            if ((e.selectorExpression as? KtCallExpression)?.calleeExpression?.text == "map") {
                staticSize(e.receiverExpression, depth + 1)
            } else {
                staticSize(e.selectorExpression, depth + 1) // kotlin.collections.listOf(…), Options.sizes
            }
        e is KtNameReferenceExpression -> {
            val source = (e.toUElement() as? UResolvable)?.resolve()?.toUElement()?.sourcePsi
            (source as? KtProperty)?.takeIf { !it.isVar }?.let { staticSize(it.initializer, depth + 1) }
        }
        else -> null
    }

    companion object {
        private const val MAX = 4
        private const val MAX_DEPTH = 5

        @JvmField
        val ISSUE = weaveIssue(
            id = "WeaveSegmentedOptions",
            brief = "Segmented control with more than four options",
            explanation = "`WeaveSegmented` shares its width between two to four options. With more, the labels are cut " +
                "off, first at large font sizes. Use a single-choice `WeaveChipRow`, which scrolls, or `WeaveTabs`.",
            detector = SegmentedOptionsDetector::class.java,
        )
    }
}
