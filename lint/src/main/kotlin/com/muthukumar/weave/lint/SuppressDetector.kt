package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import org.jetbrains.uast.UAnnotation
import org.jetbrains.uast.UElement
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.visitor.AbstractUastVisitor

/** `@Suppress` / `@SuppressLint` / `@SuppressWarnings` naming a Weave issue. */
class SuppressDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UAnnotation::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitAnnotation(node: UAnnotation) {
            if (node.qualifiedName !in ANNOTATIONS) return
            val ids = mutableListOf<String>()
            for (attr in node.attributeValues) {
                attr.expression.accept(object : AbstractUastVisitor() {
                    override fun visitLiteralExpression(node: ULiteralExpression): Boolean {
                        (node.value as? String)?.let { v -> WeaveIssueRegistry.IDS.firstOrNull { it.equals(v, true) }?.let(ids::add) }
                        return false
                    }
                })
            }
            if (ids.isEmpty()) return
            context.report(
                ISSUE, node, context.getLocation(node),
                "${ids.joinToString { "`$it`" }} cannot be suppressed. Remove the suppression and fix the code as the " +
                    "${if (ids.size == 1) "issue's" else "issues'"} message says.",
            )
        }
    }

    companion object {
        private val ANNOTATIONS = setOf(
            "kotlin.Suppress", "android.annotation.SuppressLint", "androidx.annotation.SuppressLint",
            "java.lang.SuppressWarnings",
        )

        @JvmField
        val ISSUE = weaveIssue(
            id = "WeaveSuppressedCheck",
            brief = "Suppression of a Weave check",
            explanation = "Weave checks are the design system's rules; suppressing one hides a real inconsistency. " +
                "Every Weave issue is non-suppressible, and naming one in a suppression is itself an error.",
            detector = SuppressDetector::class.java,
        )
    }
}
