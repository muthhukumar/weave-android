package com.muthukumar.weave.testing

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp

/** The five things a Weave screen must never do, as named in every [assertWeaveA11y] message. */
private const val RULE_ROLE_OR_LABEL = "clickable without a role or label"
private const val RULE_IMAGE_DESCRIPTION = "image without a description that is not hidden"
private const val RULE_TOUCH_TARGET = "touch target smaller than 48dp"
private const val RULE_TEXT_CLIPPED = "text clipped at the current font scale"
private const val RULE_FOCUS_ORDER = "duplicate focus order"

/**
 * Mirrors `Weave.size.touchMin`: tokens are only readable inside a theme, and this check runs on the semantics tree.
 * `SnapshotHarnessTest.theTouchTargetRuleMatchesTheThemeToken` fails if the token ever stops being 48dp.
 */
private val TOUCH_MIN = 48.dp

/** Bounds are pixels and come back rounded down; half a pixel is rounding, not a design choice. */
private const val PIXEL_SLACK = 0.5f

/**
 * Fails when the composed UI breaks one of Weave's five accessibility rules. Every rule is checked on every window —
 * dialogs and popups included, they are separate roots — and every problem is reported in one error, so a screen is
 * fixed in one pass instead of one failure at a time. Each line names the node (test tag, text or description), the
 * rule and a `Fix:`.
 *
 * The rules:
 * 1. **A tap action needs a role and a label.** Every node that answers a tap (a button, a checkbox, a switch, a
 *    radio, a tab, a list row) must say what it is and what it does; disabled controls too, which a screen reader
 *    still announces. Use `WeaveAction` for the gesture and pass a text, or `contentDescription` for an icon.
 * 2. **An image must be described or hidden.** A node that announces itself as an image needs a description unless it
 *    is deliberately hidden from accessibility.
 * 3. **Every touch target is at least 48dp.** A tap target smaller than `Weave.size.touchMin` is hard to hit; pad it
 *    with `Modifier.weaveInteractive` or a `WeaveSurface`, never by drawing a bigger visual.
 * 4. **Text is never cut off.** A multi-line text that does not fit its height loses words at large font scales;
 *    let it grow, or ellipsize the last line on purpose (one-line labels).
 * 5. **No two nodes share a focus order.** Two nodes with the same non-zero `traversalIndex` inside one traversal
 *    group make the screen reader order undefined.
 *
 * ```
 * compose.setWeaveContent { WeaveButton("Save", onClick = {}) }
 * compose.assertWeaveA11y()
 * ```
 */
public fun ComposeContentTestRule.assertWeaveA11y() {
    waitForIdle()
    val problems = mutableListOf<String>()
    val roots = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isAttached }
    if (roots.isEmpty()) {
        throw AssertionError(
            "assertWeaveA11y found no composed content to check, so it would pass silently. " +
                "Fix: call setWeaveContent { … } (or setContent { … }) before it.",
        )
    }
    for (root in roots) checkNode(root, problems, hidden = false)
    for (root in roots) checkFocusOrder(root, problems)
    if (problems.isNotEmpty()) {
        throw AssertionError(
            buildString {
                append("assertWeaveA11y found ${problems.size} accessibility problem")
                append(if (problems.size == 1) ":" else "s:")
                for (problem in problems) append("\n  - ").append(problem)
            },
        )
    }
}

/** Every rule except focus order, walked down one root: a node's problems are reported before its children's. */
private fun checkNode(node: SemanticsNode, problems: MutableList<String>, hidden: Boolean) {
    val config = node.config
    val hiddenHere = hidden || config.getOrNull(SemanticsProperties.InvisibleToUser) != null
    if (!hiddenHere) {
        val onClick = config.getOrNull(SemanticsActions.OnClick)
        // A text field answers a tap to place the cursor; it is labelled by its field semantics, not by a role.
        val textField = config.getOrNull(SemanticsProperties.EditableText) != null || config.getOrNull(SemanticsActions.SetText) != null
        if (onClick != null && !textField) {
            if (config.getOrNull(SemanticsProperties.Role) == null) {
                problems += problem(
                    RULE_ROLE_OR_LABEL, node, "it takes a tap but names no role.",
                    "get the tap from WeaveAction (role Button, Checkbox, RadioButton or Tab) or pass a role, never Modifier.clickable without one.",
                )
            }
            if (label(node).isEmpty()) {
                problems += problem(
                    RULE_ROLE_OR_LABEL, node, "it takes a tap but has no text and no content description.",
                    "give it a label: its text, or contentDescription for an icon-only control. A disabled control still needs one.",
                )
            }
            checkTouchTarget(node, problems)
        }
        if (config.getOrNull(SemanticsProperties.Role) == Role.Image) {
            val described = config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.isNotBlank() } == true
            if (!described) {
                problems += problem(
                    RULE_IMAGE_DESCRIPTION, node, "it is an image with no content description.",
                    "describe what it shows, or hide it from accessibility (Modifier.weaveHidden / invisibleToUser) when it is decorative.",
                )
            }
        }
        checkText(node, problems)
    }
    for (child in node.children) checkNode(child, problems, hiddenHere)
}

/** Rule 3: the node's own layout size, not the area it is clipped to, in the density it was measured at. */
private fun checkTouchTarget(node: SemanticsNode, problems: MutableList<String>) {
    val size = node.size
    if (size.width <= 0 || size.height <= 0) return // not laid out on screen (a list item off the viewport)
    val min = TOUCH_MIN.value * node.layoutInfo.density.density
    if (size.width < min - PIXEL_SLACK || size.height < min - PIXEL_SLACK) {
        problems += problem(
            RULE_TOUCH_TARGET, node,
            "it is ${round(size.width / node.layoutInfo.density.density)}×${round(size.height / node.layoutInfo.density.density)}dp, under the 48dp target.",
            "make the tap target at least 48dp with Modifier.weaveInteractive or a sizeIn(minWidth, minHeight), and keep the visual smaller inside it.",
        )
    }
}

/** Rule 4: a text that overflowed its height without an ellipsis lost words; one-line labels may ellipsize. */
private fun checkText(node: SemanticsNode, problems: MutableList<String>) {
    val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return
    val layouts = mutableListOf<TextLayoutResult>()
    action(layouts)
    val layout = layouts.lastOrNull() ?: return
    val clipped = layout.didOverflowHeight && !layout.isLineEllipsized((layout.lineCount - 1).coerceAtLeast(0))
    if (clipped) {
        problems += problem(
            RULE_TEXT_CLIPPED, node,
            "it needs ${layout.lineCount} line(s) but was given ${round(layout.size.height / node.layoutInfo.density.density)}dp.",
            "let the text grow (no fixed height, no maxLines it cannot fit), or set overflow = TextOverflow.Ellipsis and maxLines so the last line ends in an ellipsis.",
        )
    }
}

/** Rule 5: two non-zero traversal indexes in one traversal group; a nested group is its own namespace. */
private fun checkFocusOrder(group: SemanticsNode, problems: MutableList<String>) {
    val seen = mutableMapOf<Float, SemanticsNode>()
    fun collect(node: SemanticsNode) {
        for (child in node.children) {
            if (child.config.getOrNull(SemanticsProperties.IsTraversalGroup) == true) {
                checkFocusOrder(child, problems)
                continue
            }
            val index = child.config.getOrNull(SemanticsProperties.TraversalIndex)
            if (index != null && index != 0f) {
                val first = seen.putIfAbsent(index, child)
                if (first != null) {
                    problems += problem(
                        RULE_FOCUS_ORDER, child,
                        "it shares traversalIndex ${index.toInt()} with ${describe(first)} in the same traversal group.",
                        "give each node its own traversalIndex, or leave one at 0 and let the layout order do the work.",
                    )
                }
            }
            collect(child)
        }
    }
    collect(group)
}

/**
 * The node's own text, or failing that its descendants' — the words a screen reader would read for it in the merged
 * tree. Empty when the node says nothing at all.
 */
private fun label(node: SemanticsNode): String {
    val words = mutableListOf<String>()
    fun collect(n: SemanticsNode) {
        val config = n.config
        config.getOrNull(SemanticsProperties.Text)?.forEach { if (it.text.isNotBlank()) words += it.text }
        config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { if (it.isNotBlank()) words += it }
        config.getOrNull(SemanticsProperties.EditableText)?.let { if (it.text.isNotBlank()) words += it.text }
        for (child in n.children) collect(child)
    }
    collect(node)
    return words.joinToString(" ").trim()
}

/** How a reader finds the node: its test tag, its text or its description. Never a bare pointer. */
private fun describe(node: SemanticsNode): String {
    val config = node.config
    val tag = config.getOrNull(SemanticsProperties.TestTag)?.takeIf { it.isNotBlank() }
    val text = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.takeIf { it.isNotBlank() }
        ?: label(node).takeIf { it.isNotBlank() }
    val description = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    val parts = buildList {
        if (tag != null) add("tag \"$tag\"")
        if (text != null) add("text \"${text.take(48)}\"")
        if (description != null) add("description \"$description\"")
    }
    if (parts.isEmpty()) {
        val bounds = node.boundsInRoot
        return "node at ${bounds.left.toInt()},${bounds.top.toInt()}"
    }
    return parts.joinToString(", ")
}

private fun problem(rule: String, node: SemanticsNode, detail: String, fix: String): String =
    "$rule — node ${describe(node)}: $detail Fix: $fix"

private fun round(value: Float): Int = kotlin.math.round(value).toInt()
