package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UQualifiedReferenceExpression
import org.jetbrains.uast.UResolvable
import org.jetbrains.uast.getParentOfType

/** `Color(0xFF…)`, `Color(r, g, b)` and `Color.Red` in app code. */
class RawColorDetector : Detector(), SourceCodeScanner {
    override fun getApplicableMethodNames(): List<String> = listOf("Color")
    override fun getApplicableConstructorTypes(): List<String> = listOf(COLOR)
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UQualifiedReferenceExpression::class.java)

    override fun visitMethodCall(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        if (packageOf(method) == GRAPHICS) report(context, node, "`Color(…)`")
    }

    override fun visitConstructor(context: JavaContext, node: UCallExpression, constructor: PsiMethod) =
        report(context, node, "`Color(…)`")

    // `Color.Red` is a getter on Color's companion with a mangled (value-class) name, which does not
    // resolve reliably; match on the receiver class instead.
    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitQualifiedReferenceExpression(node: UQualifiedReferenceExpression) {
            val name = node.selector.asSourceString()
            if (name !in NAMED) return
            val receiver = (node.receiver as? UResolvable)?.resolve() as? PsiClass ?: return
            if (receiver.qualifiedName != COLOR && receiver.qualifiedName != "$COLOR.Companion") return
            if (name == "Black" && isPathMask(node)) return
            report(context, node, "`Color.$name`")
        }
    }

    /**
     * `addPath(…, fill = SolidColor(Color.Black))` in an `ImageVector`: the colour is only the mask an icon's tint is
     * painted through, so there is no role to use instead.
     */
    private fun isPathMask(node: UElement): Boolean {
        val brush = node.getParentOfType(UCallExpression::class.java) ?: return false
        if (brush.methodIdentifier?.name != "SolidColor") return false
        return brush.getParentOfType(UCallExpression::class.java)?.methodIdentifier?.name in PATH_CALLS
    }

    private fun report(context: JavaContext, node: UElement, what: String) {
        context.report(
            ISSUE, node, context.getLocation(node),
            "$what is a raw colour. Use a theme role instead: `Weave.colors.<role>` " +
                "(text, textSecondary, accent, surface, border, danger, success, palette[i] …).",
        )
    }

    companion object {
        private const val GRAPHICS = "androidx.compose.ui.graphics"
        private const val COLOR = "$GRAPHICS.Color"

        private val PATH_CALLS = setOf("addPath", "path")

        // Transparent and Unspecified are not colours of any theme, so they stay allowed.
        private val NAMED = setOf("Black", "DarkGray", "Gray", "LightGray", "White", "Red", "Green", "Blue", "Yellow", "Cyan", "Magenta")

        @JvmField
        val ISSUE = weaveIssue(
            id = "WeaveRawColor",
            brief = "Raw colour instead of a Weave colour role",
            explanation = "Colours come only from the theme (`Weave.colors.*`), so every app and every mode " +
                "(light, dark, Tide's foam…) stays consistent and passes the contrast checks. " +
                "`Color.Transparent` and `Color.Unspecified` are allowed, and so is `Color.Black` as the mask of an " +
                "`ImageVector` path, which the icon's tint replaces.",
            detector = RawColorDetector::class.java,
        )
    }
}
