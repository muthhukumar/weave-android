package com.muthukumar.weave.lint

import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UCallExpression

/**
 * Lazy list and grid `items` need a stable `key` (SPEC › Guardrails): without one, scroll position and
 * item state attach to positions, so they jump when the data changes. Scrolling itself stays plain and
 * native; this rule asks for no item animation.
 */
class ListKeyDetector : Detector(), SourceCodeScanner {
    override fun getApplicableMethodNames(): List<String> = listOf("items", "itemsIndexed")

    override fun visitMethodCall(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        val pkg = packageOf(method)
        if (pkg != "androidx.compose.foundation.lazy" && pkg != "androidx.compose.foundation.lazy.grid") return
        if (context.evaluator.computeArgumentMapping(node, method).values.any { it.name == "key" }) return
        context.report(
            ISSUE, node, context.getLocation(node),
            "`${method.name}(…)` without `key`: scroll position and item state follow positions, not items. " +
                "Pass a stable id, e.g. `key = { it.id }`.",
        )
    }

    companion object {
        @JvmField
        val ISSUE = weaveIssue(
            id = "WeaveListItemMotion",
            brief = "Lazy list items without a stable key",
            explanation = "Lazy list and grid `items` need a stable `key` so scroll position and item state stay with " +
                "the right item when the data changes. Scrolling stays plain and native.",
            detector = ListKeyDetector::class.java,
        )
    }
}
