package com.muthukumar.weave.testing

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import kotlin.math.roundToInt

/**
 * Everything on screen as text, for looking at a layout without writing a search for each part: one line per node
 * that says or does something, with its place in pixels, how its text is laid out (lines, and whether it is cut with
 * an ellipsis), and what Android's accessibility service is told about it.
 *
 * ```
 * println(compose.weaveProbe())
 * ```
 *
 * Use it to look, then write the assertion you need. A button's words are on a child node, so the line marked "taps"
 * usually has no text of its own.
 */
public fun ComposeContentTestRule.weaveProbe(): String = buildString {
    onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false).forEach { root ->
        describe(root, 0)
    }
}.trimEnd()

/**
 * Reads [read] after each of the next [count] frames, for checking a motion frame by frame. Set
 * `mainClock.autoAdvance = false` before the content; change the state just before this call.
 *
 * ```
 * compose.mainClock.autoAdvance = false
 * open = true
 * val heights = compose.weaveFrames(40) { onNodeWithTag("row").fetchSemanticsNode().size.height }
 * assertTrue("it moves: $heights", heights.distinct().size > 4)
 * ```
 */
public fun <T> ComposeContentTestRule.weaveFrames(count: Int, read: ComposeContentTestRule.() -> T): List<T> {
    require(!mainClock.autoAdvance) { "weaveFrames needs the clock to stand still. Fix: set mainClock.autoAdvance = false before setWeaveContent." }
    Snapshot.sendApplyNotifications()
    return List(count) {
        mainClock.advanceTimeByFrame()
        read()
    }
}

private fun StringBuilder.describe(node: SemanticsNode, depth: Int) {
    val config = node.config
    val text = config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
        ?: config.getOrNull(SemanticsProperties.EditableText)?.text
    val parts = listOfNotNull(
        text?.let { "\"$it\"" + layoutOf(node) },
        config.getOrNull(SemanticsProperties.ContentDescription)?.let { "description=$it" },
        config.getOrNull(SemanticsProperties.TestTag)?.let { "tag=$it" },
        config.getOrNull(SemanticsProperties.Role)?.let { "role=$it" },
        "taps".takeIf { config.getOrNull(SemanticsActions.OnClick) != null },
        config.getOrNull(SemanticsProperties.StateDescription)?.let { "state=$it" },
        config.getOrNull(SemanticsProperties.ToggleableState)?.let { "toggle=$it" },
        config.getOrNull(SemanticsProperties.Selected)?.let { "selected=$it" },
        "focused".takeIf { config.getOrNull(SemanticsProperties.Focused) == true },
        "disabled".takeIf { config.getOrNull(SemanticsProperties.Disabled) != null },
        "heading".takeIf { config.getOrNull(SemanticsProperties.Heading) != null },
        config.getOrNull(SemanticsProperties.LiveRegion)?.let { "live=$it" },
    )
    if (parts.isNotEmpty()) {
        val b = node.boundsInRoot
        val place = "x ${b.left.roundToInt()}..${b.right.roundToInt()} y ${b.top.roundToInt()}..${b.bottom.roundToInt()}"
        appendLine("  ".repeat(depth) + parts.joinToString(" ") + "  [$place]" + androidSays(node))
    }
    node.children.forEach { describe(it, if (parts.isEmpty()) depth else depth + 1) }
}

private fun layoutOf(node: SemanticsNode): String {
    val results = mutableListOf<TextLayoutResult>()
    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
    val layout = results.firstOrNull() ?: return ""
    val cut = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
    return " ${layout.lineCount} ${if (layout.lineCount == 1) "line" else "lines"}${if (cut) ", CUT" else ""}"
}

@SuppressLint("VisibleForTests") // this module is only used by tests
private fun androidSays(node: SemanticsNode): String {
    val root: RootForTest = node.root ?: return ""
    val info = (root as? ViewRootForTest)?.view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(node.id) ?: return ""
    val says = listOfNotNull(
        "NOT OFFERED".takeIf { !info.isVisibleToUser }, // hidden, see-through or outside the screen: TalkBack skips it
        info.text?.let { "text=$it" },
        info.contentDescription?.let { "description=$it" },
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) info.stateDescription else null)?.let { "state=$it" },
        "clickable".takeIf { info.isClickable },
        "checked=${info.isChecked}".takeIf { info.isCheckable },
        "disabled".takeIf { !info.isEnabled },
    )
    return if (says.isEmpty()) "" else "  Android: " + says.joinToString(" ")
}
