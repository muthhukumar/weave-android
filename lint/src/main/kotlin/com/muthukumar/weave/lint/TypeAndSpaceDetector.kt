package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.UQualifiedReferenceExpression
import org.jetbrains.uast.getParentOfType
import org.jetbrains.uast.skipParenthesizedExprDown

/**
 * Hard-coded type (`TextStyle(…)`, `fontSize =`, `lineHeight =`, `letterSpacing =`) and dp literals off
 * the spacing scale in padding/spacing calls.
 */
class TypeAndSpaceDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> =
        listOf(UCallExpression::class.java, UQualifiedReferenceExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitCallExpression(node: UCallExpression) {
            val method = node.resolve() ?: return
            if (method.isConstructor && method.containingClass?.qualifiedName == TEXT_STYLE) {
                context.report(
                    TYPE_ISSUE, node, context.getLocation(node),
                    "`TextStyle(…)` hard-codes type. Use a role from the theme: `Weave.type.<role>` " +
                        "(display, title, headline, body, label, caption …).",
                )
                return
            }
            if (!packageOf(method).inPackage("androidx.compose")) return
            for ((arg, param) in context.evaluator.computeArgumentMapping(node, method)) {
                if (param.name !in TYPE_PARAMS) continue
                context.report(
                    TYPE_ISSUE, arg, context.getLocation(arg),
                    "`${param.name} =` hard-codes type. Pass a whole role instead: `style = Weave.type.<role>`.",
                )
            }
        }

        override fun visitQualifiedReferenceExpression(node: UQualifiedReferenceExpression) {
            if (node.resolvedName != "getDp" && node.selector.asSourceString() != "dp") return
            val literal = node.receiver.skipParenthesizedExprDown() as? ULiteralExpression ?: return
            val value = (literal.value as? Number)?.toFloat() ?: return
            if (SCALE.containsKey(value)) return
            val call = node.getParentOfType(UCallExpression::class.java, true) ?: return
            if (!isSpacingCall(call)) return
            val nearest = SCALE.keys.minBy { kotlin.math.abs(it - value) }
            context.report(
                SPACE_ISSUE, node, context.getLocation(node),
                "`${node.asSourceString()}` is not on the Weave spacing scale (0, 2, 4, 8, 12, 16, 20, 24, 32, 40, 56, 72). " +
                    "Use a semantic value (`Weave.space.screenGutter`, `sectionGap`, `rowGap`, `sheetInset`) " +
                    "or the nearest step `Weave.space.${SCALE.getValue(nearest)}` (${fmt(nearest)}dp).",
            )
        }
    }

    private fun isSpacingCall(call: UCallExpression): Boolean {
        val name = call.methodName ?: call.methodIdentifier?.name ?: return false
        if (name in SPACING_CALLS) return true
        // Spacer(Modifier.height(10.dp)): sizes inside a Spacer are spacing too.
        if (name in SIZE_CALLS) {
            val outer = call.getParentOfType(UCallExpression::class.java, true)
            return outer?.methodName == "Spacer"
        }
        return false
    }

    private fun fmt(f: Float) = if (f % 1f == 0f) f.toInt().toString() else f.toString()

    companion object {
        private const val TEXT_STYLE = "androidx.compose.ui.text.TextStyle"
        private val TYPE_PARAMS = setOf("fontSize", "lineHeight", "letterSpacing")
        private val SPACING_CALLS = setOf("padding", "absolutePadding", "PaddingValues", "spacedBy", "paddingFromBaseline")
        private val SIZE_CALLS = setOf("height", "width", "size", "requiredHeight", "requiredWidth", "requiredSize")

        /** dp value → `Weave.space` property. Must match WeaveSpace.Scale in foundation. */
        private val SCALE = linkedMapOf(
            0f to "space0", 2f to "space05", 4f to "space1", 8f to "space2", 12f to "space3", 16f to "space4",
            20f to "space5", 24f to "space6", 32f to "space8", 40f to "space10", 56f to "space14", 72f to "space18",
        )

        @JvmField
        val TYPE_ISSUE = weaveIssue(
            id = "WeaveHardcodedType",
            brief = "Hard-coded text style or font size",
            explanation = "Type comes from the theme's roles (`Weave.type.*`) so it scales with the user's font " +
                "size and matches across screens.",
            detector = TypeAndSpaceDetector::class.java,
        )

        @JvmField
        val SPACE_ISSUE = weaveIssue(
            id = "WeaveOffScaleDp",
            brief = "Spacing value off the Weave scale",
            explanation = "Padding and gaps use the shared 4dp scale or a semantic spacing token, so layouts line up " +
                "across screens and apps.",
            detector = TypeAndSpaceDetector::class.java,
            severity = Severity.WARNING,
        )
    }
}
