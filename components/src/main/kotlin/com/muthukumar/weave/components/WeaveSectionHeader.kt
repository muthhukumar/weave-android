package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHeading

/**
 * The heading above a group or section, with an optional action on the right: capitals in the overline
 * style, or as written in the label style when the theme says so (`style.headerCase`).
 *
 * Give it a [count] to say how many things it holds ("Recent 12"), and [collapsed] with [onCollapsedChange] to let it
 * close and open its section: a chevron then turns, the whole row is one button, and a reader says "Expanded" or
 * "Collapsed" after the title. Keep the caller's state in `rememberSaveable`, so a closed section stays closed when
 * the screen is rebuilt.
 *
 * ```
 * var closed by rememberSaveable { mutableStateOf(false) }
 * WeaveSectionHeader("Today", collapsed = closed, onCollapsedChange = { closed = it }, count = tasks.size)
 * ```
 *
 * @param text the heading.
 * @param modifier applied to the header.
 * @param actionText an optional action label ("See all"), shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param leading a slot before the heading: a project's colour dot, a small icon.
 * @param trailing a slot at the end, before any action: a count ("12"), a short note. Text in it is small and quiet.
 * @param color the heading's colour when it carries a meaning (overdue in `danger`); the secondary text colour by default.
 * @param onClick makes the whole heading tappable: it opens what it names (an area, a project). Not used while the header
 *   collapses its section: the tap does that.
 * @param collapsed null (the default) is a plain heading with no chevron; true or false shows the chevron turned for a
 *   closed or an open section. A closed section's title stops after one line.
 * @param onCollapsedChange called with the state the header asks for when tapped; null (with [collapsed] set) shows the
 *   chevron and says the state without taking a tap.
 * @param count how many things the section holds, shown after the title in `textTertiary` and formatted by
 *   [WeaveFormat] ("1,234"). It rolls when it changes and is never cut: a long title gives way to it, and while it is
 *   shown the title stays on one line and ends in an ellipsis.
 * @param topSpace space above the heading; pass `Weave.space.space0` when it is the first thing on a page.
 */
@WeaveComponent(
    WeaveCategory.Layout,
    since = "0.1.0",
    keywords = ["section", "header", "heading", "group heading", "collapsible section", "count"],
)
@WeaveChanged(
    "0.2.0",
    "Adds a count that rolls and a collapse that the whole row toggles with a turning chevron, and marks the " +
        "heading for screen readers",
)
@WeaveChanged("0.5.0", "Adds topSpace, so a header that comes first on a page can drop the space above it.")
@Composable
public fun WeaveSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    color: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    collapsed: Boolean? = null,
    onCollapsedChange: ((Boolean) -> Unit)? = null,
    count: Int? = null,
    topSpace: Dp = Weave.space.space5,
) {
    val collapse = if (collapsed != null && onCollapsedChange != null) {
        WeaveAction.Expand(expanded = !collapsed, onExpandedChange = { expanded -> onCollapsedChange(!expanded) })
    } else {
        null
    }
    val tap: WeaveAction? = collapse ?: onClick?.let { WeaveAction.Click(it) }
    val heading: @Composable (Modifier, Boolean) -> Unit = { m, isHeading ->
        SectionHeaderRow(m, text, actionText, onAction, leading, trailing, color, count, collapsed, isHeading, topSpace)
    }
    if (tap != null) {
        WeaveSurface(
            tap,
            WeaveIndication.TonalRipple,
            // The node that takes the tap is the heading: a merged node does not keep a child's heading, and a reader
            // must be able to jump to it.
            modifier.weaveHeading(),
            shape = Weave.shapes.container,
        ) {
            // A section that closes is a control of its own, so its whole row is a finger tall. A heading that merely
            // links somewhere keeps the height it has always had: the pictures of every app would move otherwise.
            heading(if (collapse != null) Modifier.heightIn(min = Weave.size.touchMin) else Modifier, false)
        }
    } else {
        // A section that can't be opened still says that it is closed.
        val state = if (collapsed == null) Modifier else Modifier.semantics(mergeDescendants = true) { stateDescription = if (collapsed) "Collapsed" else "Expanded" }
        heading(modifier.then(state), true)
    }
}

/** The room a [WeaveSectionHeader] takes around its row, shared with skeletons that stand in for one. */
@Immutable
public data class WeaveSectionHeaderMetrics(
    /** Start inset from the header's leading edge to its content. */
    val start: Dp,
    /** End inset from the header's trailing edge to its content. */
    val end: Dp,
    /** Space above the header row. */
    val top: Dp,
    /** Space below the header row. */
    val bottom: Dp,
)

/**
 * The metrics of a [WeaveSectionHeader] with [topSpace]: read them to draw a skeleton that starts where the real
 * header will, instead of copying its paddings by hand.
 */
@Composable
public fun rememberWeaveSectionHeaderMetrics(topSpace: Dp = Weave.space.space5): WeaveSectionHeaderMetrics {
    val space = Weave.space
    return remember(topSpace, space) {
        WeaveSectionHeaderMetrics(
            start = space.space4,
            end = space.space2,
            top = topSpace,
            bottom = space.space2,
        )
    }
}

@Composable
private fun SectionHeaderRow(
    modifier: Modifier,
    text: String,
    actionText: String?,
    onAction: (() -> Unit)?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    color: Color,
    count: Int?,
    collapsed: Boolean?,
    heading: Boolean,
    topSpace: Dp,
) {
    val collapsible = collapsed != null
    val metrics = rememberWeaveSectionHeaderMetrics(topSpace)
    Row(
        modifier.fillMaxWidth().padding(start = metrics.start, end = metrics.end, top = metrics.top, bottom = metrics.bottom),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveVisible(leading, Modifier.padding(end = Weave.space.space2)) { it() }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            val motion = Weave.motion
            AnimatedContent(
                Weave.style.uppercaseHeaders,
                // With a count beside it the title takes only the room it needs and gives the rest away; on its own it
                // keeps the whole cell, as it always has.
                Modifier.weight(1f, fill = count == null),
                transitionSpec = { motion.fadeThrough() },
                label = "weave-section-header",
            ) { upper ->
                WeaveText(
                    if (upper) text.uppercase() else text,
                    modifier = if (heading) Modifier.weaveHeading() else Modifier,
                    style = if (upper) Weave.type.overline else Weave.type.label,
                    color = color.takeOrElse { Weave.colors.textSecondary },
                    // A header that says more (a count, a chevron) keeps to one line, so the count is never pushed off.
                    maxLines = if (count == null && !collapsible) Int.MAX_VALUE else 1,
                )
            }
            SectionCount(count)
        }
        // With the row's own end inset this ends where a row's value below it does.
        WeaveVisible(trailing, Modifier.padding(horizontal = Weave.space.space2)) { slot ->
            WeaveSurface(contentColor = Weave.colors.textTertiary, textStyle = Weave.type.caption) { slot() }
        }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (label, click) -> SectionAction(label, click) }
        if (collapsed != null) SectionChevron(collapsed)
    }
}

/**
 * The count after the title, in `textTertiary`: it opens and closes its width when it comes and goes (a row is short,
 * a count arriving must not squeeze the title in one frame), and its digits roll when the number changes.
 */
@Composable
private fun SectionCount(count: Int?) {
    val last = remember { LastCount() }
    if (count != null) last.value = count
    val motion = Weave.motion
    AnimatedVisibility(
        visible = count != null,
        enter = expandHorizontally(motion.snappy()) + fadeIn(motion.enter()),
        exit = shrinkHorizontally(motion.snappy()) + fadeOut(motion.enter()),
        label = "weave-section-count",
    ) {
        last.value?.let { SectionCountText(it) }
    }
}

/** The count the header last showed, so it is still drawn while it closes. */
private class LastCount {
    var value: Int? = null
}

@Composable
private fun SectionCountText(count: Int) {
    val text = WeaveFormat.number(count.toDouble())
    // One word for a screen reader ("1,234"), not a digit at a time: the rolling digits are only the picture.
    Row(Modifier.padding(start = Weave.space.space2).clearAndSetSemantics { this[SemanticsProperties.Text] = listOf(AnnotatedString(text)) }) {
        // A number reads left to right in every language, so it is not mirrored with the words around it.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            WeaveRollingNumber(text, style = Weave.type.caption, color = Weave.colors.textTertiary)
        }
    }
}

/**
 * The chevron of a section that opens and closes: it points right while the section is closed and turns down as it
 * opens, on the snappy spring, in the reading direction (left in a right-to-left language).
 */
@Composable
private fun SectionChevron(collapsed: Boolean) {
    val motion = Weave.motion
    val turn = remember { Animatable(if (collapsed) 0f else 1f) }
    LaunchedEffect(collapsed) { turn.animateTo(if (collapsed) 0f else 1f, motion.snappy()) }
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    WeaveIcon(
        Weave.icons.chevronDown,
        contentDescription = null,
        modifier = Modifier
            .padding(start = Weave.space.space2, end = Weave.space.space2)
            // The end inset of the row plus this one is the room a row's own chevron keeps, so the two line up.
            .graphicsLayer {
                val closed = 1f - turn.value
                rotationZ = if (mirrored) closed * 90f else closed * -90f
            },
        tint = Weave.colors.textTertiary,
        size = Weave.size.iconSm,
    )
}

/**
 * The header's action: a small text button, without the room a [WeaveButton] keeps around itself, so a header with an
 * action is as tall as one without. Its label ends where a row's value below it does.
 */
@Composable
private fun SectionAction(text: String, onClick: () -> Unit) {
    WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, shape = Weave.shapes.button, contentColor = Weave.colors.accentText) {
        WeaveText(text, Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space1), style = Weave.type.caption, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveSectionHeaderPreview() {
    WeavePreview { WeaveSectionHeader("Recent", actionText = "See all", onAction = {}) }
}

@Preview
@Composable
private fun WeaveSectionHeaderCollapsiblePreview() {
    WeavePreview {
        WeaveSectionHeader("Today", collapsed = false, onCollapsedChange = {}, count = 12)
        WeaveSectionHeader("Last week", collapsed = true, onCollapsedChange = {}, count = 1_234, trailing = { WeaveText("₹12,400") })
    }
}
