package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.LocalWeaveTextStyle
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTextStartLine
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveItemShape
import kotlin.math.roundToInt

/**
 * One row of a list or settings screen: optional leading icon or avatar, a title and subtitle, and a
 * trailing value, chevron or control. A tap fades a tonal wash across the row (no scale) in its own shape:
 * square inside a [WeaveGroup], whose outer corners clip it; rounded on its own. Inside a group rows sit on the
 * group's surface.
 *
 * The row is one of three kinds, and has one gesture of its own. A plain row clicks ([onClick], [onLongClick]); a
 * choice row takes it from [selected] ("Must"/"Should") and reads as a radio button; a selection-mode row takes it
 * from a non-null [checked], which wins over the other two: the whole row becomes one checkbox and a tap anywhere on
 * it toggles, through [onClick] — there is no second callback, the caller flips its own state:
 *
 * ```
 * val selection = rememberWeaveSelectionState<Long>()
 * WeaveListRow(
 *     title = "Invoice 204",
 *     checked = if (selection.active) selection.isSelected(204L) else null,
 *     onClick = { if (selection.active) selection.toggle(204L) },
 *     onLongClick = { selection.enter(); selection.select(204L) },
 * )
 * ```
 *
 * Use it for every line of a list. Don't use it for a card the person reads — use [WeaveCard] for that.
 *
 * @param title the main text.
 * @param modifier applied to the row.
 * @param subtitle a second line in the callout style; two-line rows are at least 64dp tall.
 * @param value a trailing value ("On", "3 items", an amount) in the secondary colour. It gets the
 *   room the title doesn't need, and at least half: only beside a long title does a long value end in an ellipsis.
 * @param chevron true shows a trailing chevron: the row opens another screen.
 * @param leading an optional leading slot (a [WeaveIcon], [WeaveIconTile] or [WeaveAvatar]); in selection mode it
 *   sits after the checkbox.
 * @param trailing an optional trailing slot (a [WeaveSwitch], [WeaveBadge], [WeaveProgressRing]). A control with a
 *   tap of its own keeps it; a long press on it never reaches the row.
 * @param onClick makes the row tappable; in selection mode it is the toggle.
 * @param enabled false greys the title, the subtitle and the checkbox and ignores taps.
 * @param control an optional control for this setting on a line of its own, as wide as the row's content (a slider).
 *   The row spaces it: do not pad it.
 * @param quiet true writes the title in the secondary colour: a value that isn't set yet ("Add deadline").
 * @param selected makes the row one choice of several: true shows a check at the end, false is a choice not taken,
 *   null (the default) is an ordinary row.
 * @param onLongClick adds a long press (and a secondary, right click on a pointer) that opens something for this row:
 *   a menu, a dragged copy. It plays the long-press haptic once and never also clicks. A row with only this and no
 *   [onClick] still works by long press, and a screen reader offers the gesture from its actions menu.
 * @param checked selection mode: null (the default) is a row outside it. True or false slides the checkbox in at the
 *   start and makes the whole row one checkbox — tapping anywhere toggles through [onClick], the checkbox itself
 *   takes no tap and is not a second thing for a screen reader to stop on — and a long press does nothing more.
 * @param emphasis true marks the row unread: a dot in the accent colour at the end of the title line, ending at the
 *   content's end edge with `space2` before it, before the value/trailing slot, and the title in `bodyStrong`,
 *   announced as "Unread". Reading it fades the dot out while the title keeps its room, so the title does not jump or
 *   reflow and the row keeps its height.
 * @param subtitleMaxLines how many lines the subtitle may take, 1 or 2 (the default: two lines, as rows have today).
 * @param meta an optional third line under the subtitle in the caption style: emit meta chips directly and they wrap
 *   onto as many lines as they need. It arrives and leaves with the theme's motion.
 * @param a11yActions extra actions for the screen reader's menu, for something only a gesture can do here (a swipe,
 *   a drag); they are added to the row's own node.
 * @param highlight the search text; its matches in the title and the subtitle are marked as in
 *   [WeaveHighlightedText]. Null or blank changes nothing.
 */
@WeaveComponent(
    WeaveCategory.Layout,
    since = "0.1.0",
    keywords = ["list row", "settings row", "menu row", "selection mode", "unread", "metadata", "long press"],
)
@WeaveChanged(
    "0.2.0",
    "Adds a long press, selection mode with a checkbox that slides in, an unread dot and a strong title, a meta " +
        "line, a subtitle line limit and forwarded accessibility actions",
)
@WeaveChanged(
    "0.5.0",
    "Adds highlight, marking the matches of the search text in the title and the subtitle as in WeaveHighlightedText",
)
@Composable
public fun WeaveListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    control: (@Composable () -> Unit)? = null,
    quiet: Boolean = false,
    selected: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    checked: Boolean? = null,
    emphasis: Boolean = false,
    subtitleMaxLines: Int = 2,
    meta: (@Composable () -> Unit)? = null,
    a11yActions: List<WeaveA11yAction> = emptyList(),
    highlight: String? = null,
) {
    val colors = Weave.colors
    val titleColor = when {
        !enabled -> colors.textDisabled
        quiet -> colors.textSecondary
        else -> colors.text
    }
    // One meaning per gesture: Layer 0 owns it, plays the hold's haptic itself, and a long press never also clicks.
    val action: WeaveAction? = when {
        // Selection mode wins: the row is one checkbox, whatever it was before.
        checked != null && onClick != null -> WeaveAction.Toggle(checked, { onClick() }, Role.Checkbox)
        selected != null && onClick != null -> WeaveAction.Select(selected, onClick, Role.RadioButton)
        onClick != null || (onLongClick != null && checked == null) -> WeaveAction.Click(onClick = onClick ?: {}, onLongClick = onLongClick.takeIf { checked == null })
        else -> null
    }
    val shape = weaveItemShape()
    val twoLine = subtitle != null && Weave.size.rowTwoLine > Weave.size.rowHeight
    val minRowHeight = if (twoLine) Weave.size.rowTwoLine else Weave.size.rowHeight
    val rowModifier = modifier.fillMaxWidth().heightIn(min = minRowHeight).weaveA11yActions(a11yActions)
    val row: @Composable BoxScope.() -> Unit = {
        val inset = Weave.space.space2
        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4)) {
            if (emphasis) UnreadWord()
            SelectionRow(
                // With a control below, the title keeps the place it has in every other row; the control's own touch
                // area brings the space between them.
                minHeight = if (control == null) Dp(0f) else Weave.size.rowHeight - inset,
                selection = {
                    // The checkbox opens the room it needs itself, gap included, so nothing jumps when selection mode
                    // starts. A row outside selection mode has no slot at all.
                    SelectionSlot(checked, enabled)
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                ) {
                    val text = Modifier.padding(top = inset, bottom = if (control == null) inset else Dp(0f))
                    WeaveVisible(leading, text) { it() }
                    TextAndValue(Modifier.weight(1f)) {
                        Column(text.weaveTextStart()) {
                            val titleStyle = if (emphasis) Weave.type.bodyStrong else Weave.type.body
                            // A row that has never been unread draws no dot and keeps nothing to animate.
                            val dot = rememberUnreadDot(emphasis)
                            TitleWithUnreadDot(dot, titleStyle) {
                                RowText(
                                    text = title,
                                    highlight = highlight,
                                    style = titleStyle,
                                    color = titleColor,
                                    maxLines = 2,
                                )
                            }
                            WeaveVisible(subtitle, Modifier.padding(top = Weave.space.space05)) {
                                RowText(
                                    text = it,
                                    highlight = highlight,
                                    style = Weave.type.callout,
                                    color = if (enabled) colors.textSecondary else colors.textDisabled,
                                    maxLines = subtitleMaxLines.coerceIn(1, 2),
                                )
                            }
                            MetaLine(meta)
                        }
                        WeaveVisible(value) {
                            WeaveText(it, style = Weave.type.callout, color = colors.textSecondary, maxLines = 1)
                        }
                    }
                    // A switch is already as tall as a finger: the text's inset on top of it would make its row taller
                    // than the rows around it.
                    WeaveVisible(trailing, Modifier.padding(vertical = Weave.space.space1)) { it() }
                    WeaveVisible(Weave.icons.chevron.takeIf { chevron }) { WeaveIcon(it, contentDescription = null, tint = colors.textTertiary, size = Weave.size.iconSm) }
                    WeaveVisible(Weave.icons.check.takeIf { selected == true }) { WeaveIcon(it, contentDescription = null, tint = colors.accentText) }
                }
            }
            // As much room under the control as the title has above it, so it never touches the next row.
            WeaveVisible(control, Modifier.padding(bottom = Weave.space.space3)) { it() }
        }
    }
    if (action != null) {
        WeaveSurface(
            action,
            if (onClick != null) WeaveIndication.TonalRipple else WeaveIndication.NoRipple,
            rowModifier,
            enabled = enabled,
            shape = shape,
            contentColor = colors.text,
            contentAlignment = Alignment.CenterStart,
            content = row,
        )
    } else {
        val unread = if (emphasis) Modifier.semantics(mergeDescendants = true) {} else Modifier
        WeaveSurface(rowModifier.then(unread), shape = shape, contentColor = colors.text, contentAlignment = Alignment.CenterStart, content = row)
    }
}

/**
 * The row's title or subtitle: plain [WeaveText] with no highlight work when there is no search text, or
 * [WeaveHighlightedText] in the row's own style, colour and line limit when there is.
 */
@Composable
private fun RowText(text: String, highlight: String?, style: TextStyle, color: Color, maxLines: Int) {
    if (highlight.isNullOrBlank()) {
        WeaveText(text, style = style, color = color, maxLines = maxLines)
    } else {
        HighlightedText(text = text, query = highlight, style = style, color = color, maxLines = maxLines, markedColor = color)
    }
}

/**
 * Lays out the row's leading selection slot and its content, and reports the content's text start through this layout
 * directly: the slot's width is measured on every frame of its opening, so the line includes it immediately instead
 * of waiting for a placement pass to shift the content.
 */
@Composable
private fun SelectionRow(
    minHeight: Dp,
    selection: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(
        content = {
            selection()
            content()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
    ) { measurables, constraints ->
        val selectionPlaceable = if (measurables.size > 1) {
            measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        } else {
            null
        }
        val selectionWidth = selectionPlaceable?.width ?: 0
        val contentWidth = (constraints.maxWidth - selectionWidth).coerceAtLeast(0)
        val contentPlaceable = measurables.last().measure(
            constraints.copy(minWidth = contentWidth, maxWidth = contentWidth, minHeight = 0),
        )
        val height = maxOf(selectionPlaceable?.height ?: 0, contentPlaceable.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        val contentLine = contentPlaceable[WeaveTextStartLine]
        val contentStart = if (layoutDirection == LayoutDirection.Rtl) 0 else selectionWidth
        val lines = if (contentLine != AlignmentLine.Unspecified) {
            mapOf<AlignmentLine, Int>(WeaveTextStartLine to contentStart + contentLine)
        } else {
            emptyMap()
        }
        val selectionY = selectionPlaceable?.let { Alignment.CenterVertically.align(it.height, height) } ?: 0
        val contentY = Alignment.CenterVertically.align(contentPlaceable.height, height)
        layout(constraints.maxWidth, height, lines) {
            selectionPlaceable?.placeRelative(0, selectionY)
            contentPlaceable.placeRelative(selectionWidth, contentY)
        }
    }
}

/**
 * The checkbox of selection mode at the start of the row, with the gap that follows it. It opens from nothing — the
 * title gliding right as it does — and closes the same way, keeping the tick it had while it leaves; a row composed
 * already in selection mode (scrolled into view) shows it at once.
 *
 * It takes no tap of its own: the row is the checkbox, so there is one node to stop on, not two.
 */
@Composable
private fun SelectionSlot(checked: Boolean?, enabled: Boolean) {
    val slot = remember { SelectionSlotMotion(checked) }
    if (checked != null) slot.checked = checked
    // Never in selection mode: no checkbox, no gap, no animation.
    if (checked == null && slot.checked == null) return
    val motion = Weave.motion
    // Movement opens the width; the fade is an effect and takes its own spec, so reduce motion still shows the change.
    LaunchedEffect(checked != null, motion) { slot.width.animateTo(if (checked != null) 1f else 0f, motion.snappy()) }
    LaunchedEffect(checked != null, motion) { slot.fade.animateTo(if (checked != null) 1f else 0f, motion.color()) }
    val gap = Weave.space.space3
    Layout(
        content = { SelectionBox(checked = slot.checked == true, enabled = enabled) },
        modifier = Modifier.graphicsLayer {
            alpha = slot.fade.value
            // The box is wiped in from the start as the room opens, never drawn outside its own width.
            clip = true
        },
    ) { measurables, constraints ->
        val box = measurables.first().measure(constraints)
        val open = box.width + gap.roundToPx()
        layout((open * slot.width.value).roundToInt(), box.height) { box.placeRelative(0, 0) }
    }
}

/**
 * Provides [WeaveTextStartLine] at the start edge of this layout: its left edge in a left-to-right layout, its right
 * edge in a right-to-left one. A group reads the line to align its divider with the row's text.
 */
internal fun Modifier.weaveTextStart(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val line = if (layoutDirection == LayoutDirection.Rtl) placeable.width else 0
    layout(placeable.width, placeable.height, mapOf(WeaveTextStartLine to line)) {
        placeable.place(0, 0)
    }
}

/** What a [SelectionSlot] keeps between compositions: the width and fade it animates, and the tick it last showed. */
private class SelectionSlotMotion(checked: Boolean?) {
    val width = Animatable(if (checked != null) 1f else 0f)
    val fade = Animatable(if (checked != null) 1f else 0f)
    var checked: Boolean? = checked
}

/** The checkbox itself: the same 20dp box [WeaveCheckbox] draws, without a tap or a node of its own. */
@Composable
private fun SelectionBox(checked: Boolean, enabled: Boolean) {
    val colors = Weave.colors
    val on = if (enabled) colors.accent else colors.textDisabled
    WeaveSurface(
        Modifier.size(Weave.size.iconMd),
        shape = Weave.shapes.indicator,
        ground = if (checked) on else Color.Transparent,
        border = if (checked) on else colors.borderStrong,
        borderWidth = Weave.space.space05,
        contentAlignment = Alignment.Center,
    ) {
        WeaveIcon(Weave.icons.check, contentDescription = null, tint = if (checked) colors.onAccent else Color.Transparent, size = Weave.size.iconSm)
    }
}

/**
 * "Unread", said before the title and taking no room: the dot is only visible meaning, so the words travel with it.
 * A zero-size node with one text in it merges into the row's own node ahead of what the row reads.
 */
@Composable
private fun UnreadWord() {
    Box(Modifier.clearAndSetSemantics { this[SemanticsProperties.Text] = listOf(AnnotatedString(UNREAD)) })
}

/** What the dot and the screen reader call a row that has not been read. */
private const val UNREAD = "Unread"

/**
 * How far the unread dot is on, 0 to 1, or null while the row has never been unread (nothing to draw, nothing to
 * animate). A row composed already unread starts at 1, so it does not fade in when it scrolls into view.
 */
@Composable
private fun rememberUnreadDot(unread: Boolean): UnreadDotMotion? {
    val dot = remember { UnreadDotMotion(if (unread) 1f else 0f) }
    if (!dot.everUnread && !unread) return null
    dot.everUnread = true
    val motion = Weave.motion
    LaunchedEffect(unread, motion) { dot.fade.animateTo(if (unread) 1f else 0f, motion.color()) }
    LaunchedEffect(unread, motion) { dot.width.animateTo(if (unread) 1f else 0f, motion.snappy()) }
    return dot
}

/** The unread dot's width and fade, kept across compositions; [everUnread] keeps a read row from paying for it at all. */
@Stable
private class UnreadDotMotion(fraction: Float) {
    val fade = Animatable(fraction)
    val width = Animatable(fraction)
    var everUnread: Boolean = fraction > 0f
}

/**
 * Places the title at the row's start with its natural width (wrapping inside the room left for the dot), and the
 * unread dot at the content's end edge. The title starts where it always did, so opening or closing the dot never moves it.
 */
@Composable
private fun TitleWithUnreadDot(dot: UnreadDotMotion?, style: TextStyle, title: @Composable () -> Unit) {
    val density = LocalDensity.current
    // Reserve the dot plus only the space2 before it for the title's whole life, so fading the dot out never rewraps
    // the title or changes the row's height.
    val reserved = if (dot != null) {
        with(density) {
            (Weave.space.space1 + Weave.space.space05).roundToPx() + Weave.space.space2.roundToPx()
        }
    } else 0
    Layout(
        content = {
            title()
            if (dot != null) UnreadDotSlot(dot, style)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val bounded = constraints.hasBoundedWidth
        val dotPlaceable = measurables.getOrNull(1)?.measure(Constraints())
        val room = if (bounded) (constraints.maxWidth - reserved).coerceAtLeast(0) else Constraints.Infinity
        val titlePlaceable = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = room))
        val width = if (bounded) constraints.maxWidth else titlePlaceable.width + reserved
        val height = maxOf(titlePlaceable.height, dotPlaceable?.height ?: 0, constraints.minHeight)
        layout(width, height) {
            titlePlaceable.placeRelative(0, 0)
            dotPlaceable?.placeRelative(width - dotPlaceable.width, 0)
        }
    }
}

/**
 * The unread dot at the end of the title's first line, its right edge on the content's end edge. It fades out with
 * the theme's motion and takes only the height of the title's first line, so the row's height never changes; its
 * [Weave.space.space2] before the dot keeps it clear of the title.
 */
@Composable
private fun UnreadDotSlot(dot: UnreadDotMotion, style: TextStyle) {
    val dotColor = Weave.colors.accent
    val diameter = Weave.space.space1 + Weave.space.space05
    val around = Weave.space.space2
    val density = LocalDensity.current
    val lineHeight = if (style.lineHeight.isSp) with(density) { style.lineHeight.toDp() } else diameter
    Layout(
        content = {
            Box(
                Modifier
                    .size(diameter)
                    .graphicsLayer { alpha = dot.fade.value.coerceIn(0f, 1f) }
                    .drawBehind { drawCircle(dotColor, radius = size.minDimension / 2f, center = center) },
            )
        },
    ) { measurables, constraints ->
        val dotPx = diameter.roundToPx()
        val aroundPx = around.roundToPx()
        val placeable = measurables.single().measure(Constraints.fixed(dotPx, dotPx))
        val full = dotPx + aroundPx
        val width = (full * dot.width.value.coerceIn(0f, 1f)).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = lineHeight.roundToPx().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            placeable.placeRelative(width - placeable.width, (height - placeable.height) / 2)
        }
    }
}

/**
 * The optional third line of a row: caption-size items that wrap. It arrives and leaves with the theme's motion, and
 * keeps the last content while it leaves, like every other optional part of the row.
 */
@Composable
private fun MetaLine(meta: (@Composable () -> Unit)?) {
    val last = remember { MetaSlotContent() }
    if (meta != null) last.content = meta
    if (meta == null && last.content == null) return
    val (enter, exit) = Weave.motion.expandCollapse()
    AnimatedVisibility(visible = meta != null, enter = enter, exit = exit, label = "weave-row-meta") {
        CompositionLocalProvider(LocalWeaveTextStyle provides Weave.type.caption) {
            FlowRow(
                Modifier.fillMaxWidth().padding(top = Weave.space.space1),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                last.content?.invoke()
            }
        }
    }
}

/** The meta line's last content, so it is still drawn while the line collapses away. */
private class MetaSlotContent {
    var content: (@Composable () -> Unit)? = null
}

/**
 * The row's words and its value, sharing the room between the leading slot and the trailing ones. The value gets what
 * the words don't need and always up to half, so "Account" leaves an email whole, and a long title and a long amount
 * each get a fair part.
 */
@Composable
private fun TextAndValue(modifier: Modifier, content: @Composable () -> Unit) {
    val gap = Weave.space.space3
    Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val value = measurables.getOrNull(1)?.let { slot ->
            val room = (constraints.maxWidth - gap.roundToPx()).coerceAtLeast(0)
            val half = room / 2
            val most = if (slot.maxIntrinsicWidth(constraints.maxHeight) <= half) half else maxOf(half, room - measurables[0].maxIntrinsicWidth(constraints.maxHeight))
            slot.measure(loose.copy(maxWidth = most))
        }
        val left = if (value == null) constraints.maxWidth else (constraints.maxWidth - gap.roundToPx() - value.width).coerceAtLeast(0)
        val words = measurables[0].measure(loose.copy(minWidth = left, maxWidth = left))
        val height = maxOf(words.height, value?.height ?: 0, constraints.minHeight)
        layout(constraints.maxWidth, height) {
            words.placeRelative(0, Alignment.CenterVertically.align(words.height, height))
            value?.placeRelative(constraints.maxWidth - value.width, Alignment.CenterVertically.align(value.height, height))
        }
    }
}

@Preview
@Composable
private fun WeaveListRowPreview() {
    WeavePreview { WeaveListRow("Notifications", subtitle = "Daily summary at 9:00", chevron = true, onClick = {}) }
}

@Preview
@Composable
private fun WeaveListRowStatesPreview() {
    WeavePreview {
        Column {
            WeaveListRow("Inbox", subtitle = "3 unread", emphasis = true, onClick = {})
            WeaveListRow("Weekly review", subtitle = "Every Sunday", checked = true, onClick = {})
            WeaveListRow("Design review", subtitle = "Notes from Thursday", meta = { WeaveText("12 Oct"); WeaveText("Home") }, onLongClick = {})
        }
    }
}