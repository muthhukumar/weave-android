package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.USimpleNameReferenceExpression
import org.jetbrains.uast.skipParenthesizedExprDown

/**
 * Motion guardrails: raw animation specs and easings (`tween`, `spring`, `CubicBezierEasing`,
 * `FastOutSlowInEasing` …), millisecond literals in animation calls, and animation APIs called with
 * Compose's hidden default spec instead of a `Weave.motion` one.
 */
class MotionDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> =
        listOf(UCallExpression::class.java, USimpleNameReferenceExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitCallExpression(node: UCallExpression) {
            val method = node.resolve() ?: return
            val pkg = packageOf(method)
            if (method.isConstructor) {
                if (method.containingClass?.qualifiedName == "$ANIMATION_CORE.CubicBezierEasing") {
                    raw(context, node, "`CubicBezierEasing(…)`", "Easings are theme tokens; use a `Weave.motion` spec, which already carries the right one.")
                } else if (pkg.inPackage(ANIMATION)) {
                    millisLiterals(context, node, method)
                }
                return
            }
            val name = method.sourceName
            if (pkg == ANIMATION_CORE && name in RAW_SPECS) {
                raw(context, node, "`$name(…)`", RAW_SPECS.getValue(name))
                return
            }
            if (pkg.inPackage(ANIMATION)) millisLiterals(context, node, method)
            defaults(context, node, method, pkg)
        }

        override fun visitSimpleNameReferenceExpression(node: USimpleNameReferenceExpression) {
            val id = node.identifier
            if (!(id.endsWith("Easing") || id.startsWith("Ease"))) return
            if (node.uastParent is UCallExpression) return // the name inside `CubicBezierEasing(…)`; reported as a call
            val target = node.resolve() ?: return
            if (packageOf(target) != ANIMATION_CORE) return
            raw(context, node, "`$id`", "Easings are theme tokens; use a `Weave.motion` spec, which already carries the right one.")
        }
    }

    private fun raw(context: JavaContext, node: UElement, what: String, fix: String) {
        context.report(RAW_ISSUE, node, context.getLocation(node), "$what is a raw animation spec. $fix")
    }

    /** `StartOffset(300)` and similar: a literal passed to an animation parameter named `…Millis`. */
    private fun millisLiterals(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        for ((arg, param) in context.evaluator.computeArgumentMapping(node, method)) {
            if (!param.name.endsWith("Millis")) continue
            if (arg.skipParenthesizedExprDown() !is ULiteralExpression) continue
            context.report(
                RAW_ISSUE, arg, context.getLocation(arg),
                "`${param.name} = ${arg.asSourceString()}` is a millisecond literal. Durations are theme tokens; " +
                    "use a `Weave.motion` spec instead.",
            )
        }
    }

    /** Animation APIs whose spec parameter was left to Compose's default. */
    private fun defaults(context: JavaContext, node: UCallExpression, method: PsiMethod, pkg: String) {
        val name = method.sourceName
        if (pkg.inPackage("androidx.compose.foundation.lazy") && (name == "animateItem" || name == "animateItemPlacement")) {
            context.report(
                DEFAULT_ISSUE, node, context.getLocation(node),
                "`Modifier.$name()` uses Compose's own list motion. For a list whose items are added, removed or " +
                    "reordered on screen, use `Modifier.animateWeaveItem(this, Weave.motion)`; a plain scrolling list needs neither.",
            )
            return
        }
        if (name == "NavHost" && pkg == "androidx.navigation.compose") {
            val passed = passedParameters(context, node, method)
            val missing = listOf("enterTransition", "exitTransition").filter { it !in passed }
            if (missing.isNotEmpty()) {
                context.report(
                    DEFAULT_ISSUE, node, context.getLocation(node),
                    "`NavHost(…)` without ${missing.joinToString(" and ") { "`$it`" }} uses Compose Navigation's default fade. " +
                        "Read `val motion = Weave.motion` first, then pass " +
                        "`enterTransition = { motion.screenPush(forward = true).targetContentEnter }`, " +
                        "`exitTransition = { motion.screenPush(forward = true).initialContentExit }`, and the pop transitions " +
                        "with `forward = false`. Or navigate with `WeaveScreens`, which does this.",
                )
            }
            return
        }
        if (name == "NavDisplay" && pkg == "androidx.navigation3.ui") {
            val passed = passedParameters(context, node, method)
            val missing = NAV_DISPLAY.filterKeys { it !in passed }
            if (missing.isNotEmpty()) {
                context.report(
                    DEFAULT_ISSUE, node, context.getLocation(node),
                    "`NavDisplay(…)` without ${missing.keys.joinToString(" and ") { "`$it`" }} uses Navigation 3's default motion. " +
                        "Read `val motion = Weave.motion` first, then pass " +
                        "${missing.entries.joinToString(", ") { "`${it.key} = { motion.screenPush(forward = ${it.value}) }`" }}. " +
                        "Or navigate with `WeaveScreens`, which does this.",
                )
            }
            return
        }
        if (!pkg.inPackage(ANIMATION)) return
        val required: Map<String, String> = when {
            name == "AnimatedVisibility" || name == "animateEnterExit" ->
                mapOf("enter" to "Weave.motion.expandCollapse().enter", "exit" to "Weave.motion.expandCollapse().exit")
            name == "AnimatedContent" -> mapOf("transitionSpec" to "{ Weave.motion.fadeThrough() }")
            name == "Crossfade" -> mapOf("animationSpec" to "Weave.motion.color()")
            name == "animateContentSize" -> mapOf("animationSpec" to "Weave.motion.gentle()")
            name == "animateTo" && method.containingClass?.name == "Animatable" ->
                mapOf("animationSpec" to "Weave.motion.gentle()")
            AS_STATE.matches(name) -> mapOf("animationSpec" to "Weave.motion.snappy()")
            name.startsWith("animate") && isTransitionExtension(method) ->
                mapOf("transitionSpec" to "{ Weave.motion.snappy() }")
            else -> return
        }
        val passed = passedParameters(context, node, method)
        val missing = required.filterKeys { it in method.parameterList.parameters.map { p -> p.name } && it !in passed }
        if (missing.isEmpty()) return
        val call = if (node.methodName == "AnimatedVisibility" || node.methodName == "animateEnterExit") name else "$name(…)"
        context.report(
            DEFAULT_ISSUE, node, context.getLocation(node),
            "`$call` without ${missing.keys.joinToString(" and ") { "`$it`" }} uses Compose's hidden default motion. " +
                "Pass ${missing.entries.joinToString(", ") { "`${it.key} = ${it.value}`" }} (or another `Weave.motion` spec).",
        )
    }

    private fun isTransitionExtension(method: PsiMethod): Boolean {
        val first = method.parameterList.parameters.firstOrNull() ?: return false
        return first.type.canonicalText.substringBefore('<') == "$ANIMATION_CORE.Transition"
    }

    companion object {
        /** Navigation 3's transitions → whether each goes forward. */
        private val NAV_DISPLAY = mapOf("transitionSpec" to true, "popTransitionSpec" to false, "predictivePopTransitionSpec" to false)

        private val AS_STATE = Regex("animate[A-Za-z]*AsState")

        private const val LOOPS = "Loops come from `Weave.motion` too: `rememberInfiniteTransition().animateFloat(0f, 1f, " +
            "Weave.motion.spin())`, or `pulse()`, `shimmer()`, `ambientLoop()`."

        private const val CHOREOGRAPHY = "Custom choreography is not allowed in apps. Use a `Weave.motion` transition " +
            "(`screenPush`, `tabSwitch`, `modalSheet`, `dialog`, `popover`, `sharedAxis`, `crossDissolve`, `fadeThrough`, `expandCollapse`, `numberRoll`); Weave's motion " +
            "vocabulary is closed, so a new motion is a change to Weave itself."

        private val RAW_SPECS = mapOf(
            "tween" to "Use an effects spec: `Weave.motion.enter()` (opacity of arriving and leaving things) or `color()` " +
                "(colour cross-fades); for movement or size use `snappy()` or `gentle()`.",
            "spring" to "Use a spatial spec: `Weave.motion.snappy()` (small controls) or `gentle()` (larger layout); for " +
                "opacity or colour use `enter()` or `color()`.",
            "snap" to "Reduce motion is handled by Weave; use any `Weave.motion` spec and it snaps when it should.",
            "keyframes" to CHOREOGRAPHY,
            "keyframesWithSpline" to CHOREOGRAPHY,
            "repeatable" to LOOPS,
            "infiniteRepeatable" to LOOPS,
        )

        @JvmField
        val RAW_ISSUE = weaveIssue(
            id = "WeaveRawMotion",
            brief = "Raw animation spec, easing or duration",
            explanation = "Durations, easings and springs are theme tokens. Every animation uses a `Weave.motion` " +
                "spec so motion is consistent, themeable and respects reduce motion.",
            detector = MotionDetector::class.java,
        )

        @JvmField
        val DEFAULT_ISSUE = weaveIssue(
            id = "WeaveDefaultMotion",
            brief = "Animation API using Compose's default motion",
            explanation = "`AnimatedVisibility`, `AnimatedContent`, `Crossfade`, `animate*AsState`, `animateContentSize`, " +
                "`Animatable.animateTo` and `Transition.animate*` fall back to Compose's own specs when none is " +
                "passed. Pass a `Weave.motion` spec or transition so motion follows the theme and reduce motion.",
            detector = MotionDetector::class.java,
        )
    }
}
