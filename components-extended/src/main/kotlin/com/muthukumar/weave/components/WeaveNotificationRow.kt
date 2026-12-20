package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.components.internal.weaveTextStart
import com.muthukumar.weave.weaveItemShape
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * One notification: an optional leading avatar or icon tile, an unread dot and strong title when unread, an
 * optional two-line body, the relative time and caller actions such as "Accept" and "Decline". Use it in a
 * notification centre; wrap it in the caller's `WeaveSwipeActions` when swiping should dismiss it.
 *
 * Unread is said first ("Unread, <title>, …"); a small accent dot sits at the end of the title line, ending at the
 * content's end edge with `space2` before it, and fades as the row is read while the title keeps its room, so it
 * neither jumps nor reflows and the row keeps its height. A leading avatar or icon shares the centreline of the title's first line, with the row's `space3` inset
 * above the taller of the two. A two-line row is at least 64dp tall and its body uses `callout`. The time follows [WeaveFormat] ("5m ago", "Yesterday", "12 Dec 2025") and moves once a minute only while
 * the row is on screen; a time ahead of the clock reads "Just now" rather than in the future. A null or blank
 * [body] takes no room. [actions] wrap onto a second line at large text or narrow widths instead of squeezing their
 * buttons; a tap on an action never also opens the row. With [onDismiss] the row
 * offers "Dismiss" to a screen reader; it runs once, and taps on the row or its actions do nothing while it leaves
 * (until the row is removed, or for about a second if the caller keeps it). Swiping is the caller's
 * `WeaveSwipeActions`.
 *
 * @param title the heading; strong when [unread], wraps as many lines as it needs.
 * @param time when the notification arrived; shown as relative time.
 * @param modifier applied to the outermost row.
 * @param body supporting text, at most two lines; null or blank shows nothing.
 * @param unread true draws the accent dot, makes [title] `bodyStrong` and announces "Unread" before the title.
 * @param leading an optional leading slot (a [WeaveAvatar] or [WeaveIconTile]); null takes no room.
 * @param onClick makes the row tappable; action taps never reach it.
 * @param actions inline actions laid out in a wrapping row (typically small [WeaveButton]s); null takes no room.
 * @param onDismiss adds the "Dismiss" screen-reader action and guards taps after it runs; null offers no Dismiss.
 */
@WeaveComponent(
    WeaveCategory.Content,
    since = "0.2.0",
    keywords = ["notification", "inbox", "unread", "message", "dismiss", "alert"],
)
@Composable
public fun WeaveNotificationRow(
    title: String,
    time: Instant,
    modifier: Modifier = Modifier,
    body: String? = null,
    unread: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val c = Weave.colors
    val relative = rememberRelativeTime(time)
    val gate = remember { DismissGate() }
    val doubleTap = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(gate.dismissed) {
        if (!gate.dismissed) return@LaunchedEffect
        delay(doubleTap * LEAVING_WINDOWS)
        gate.dismissed = false
    }
    val clickNow by rememberUpdatedState(onClick)
    val dismissNow by rememberUpdatedState(onDismiss)
    val action: WeaveAction? = if (onClick != null) {
        WeaveAction.Click(onClick = { if (!gate.dismissed) clickNow?.invoke() }, label = "Open")
    } else {
        null
    }
    val dismissActions = if (onDismiss != null) {
        listOf(WeaveA11yAction(DISMISS) { gate.dismiss { dismissNow?.invoke() } })
    } else {
        emptyList()
    }
    val rootModifier = modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
        .weaveA11yActions(dismissActions)
    val shape = weaveItemShape()
    val titleStyle = if (unread) Weave.type.bodyStrong else Weave.type.body
    val content: @Composable BoxScope.() -> Unit = {
        val bodyText = body?.takeIf { it.isNotBlank() }
        val layoutDensity = LocalDensity.current
        val insetPx = with(layoutDensity) { Weave.space.space3.roundToPx() }
        val linePx = with(layoutDensity) { if (titleStyle.lineHeight.isSp) titleStyle.lineHeight.toPx() else 0f }
        Layout(
            content = {
                val leadingOpen = rememberRevealOpen(leading != null, "weave-notification-leading-open")
                RevealSlot(leading, leadingOpen, horizontal = true, vertical = true) { slot ->
                    Box(Modifier.padding(end = Weave.space.space3)) { slot() }
                }
                Column(Modifier.weaveTextStart()) {
                    if (unread) UnreadWord()
                    val dot = rememberUnreadDot(unread)
                    NotificationTitleLine(dot, titleStyle) {
                        WeaveText(
                            title,
                            style = titleStyle,
                            color = c.text,
                        )
                    }
                    WeaveVisible(bodyText) { text ->
                        WeaveText(
                            text,
                            Modifier.padding(top = Weave.space.space1),
                            style = Weave.type.callout,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    WeaveText(
                        relative,
                        Modifier.padding(top = Weave.space.space1),
                        style = Weave.type.caption,
                        color = c.textTertiary,
                        maxLines = 1,
                    )
                    WeaveVisible(actions) { slot ->
                        FlowRow(
                            Modifier.saidOnlyWhen(!gate.dismissed).fillMaxWidth().padding(top = Weave.space.space2),
                            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2, Alignment.Start),
                            verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
                        ) {
                            val flow = this
                            val row = object : RowScope {
                                override fun Modifier.weight(weight: Float, fill: Boolean): Modifier =
                                    with(flow) { this@weight.weight(weight, fill) }
                                override fun Modifier.align(alignment: Alignment.Vertical): Modifier =
                                    with(flow) { this@align.align(alignment) }
                                override fun Modifier.alignBy(alignmentLine: HorizontalAlignmentLine): Modifier =
                                    with(flow) { this@alignBy.alignBy(alignmentLine) }
                                override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier =
                                    with(flow) { this@alignBy.alignBy(alignmentLineBlock) }
                                override fun Modifier.alignByBaseline(): Modifier =
                                    with(flow) { this@alignByBaseline.alignByBaseline() }
                            }
                            with(row) { slot() }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxOf(Weave.size.rowHeight, Weave.size.rowTwoLine))
                .padding(horizontal = Weave.space.space4),
        ) { measurables, constraints ->
            val leadingPlaceable = if (measurables.size > 1) measurables[0].measure(Constraints()) else null
            val leadingWidth = leadingPlaceable?.width ?: 0
            val columnWidth = (constraints.maxWidth - leadingWidth).coerceAtLeast(0)
            val column = if (constraints.hasBoundedWidth) {
                measurables.last().measure(Constraints(minWidth = columnWidth, maxWidth = columnWidth))
            } else {
                measurables.last().measure(Constraints())
            }
            val inset = insetPx
            val line = linePx
            val leadingHeight = leadingPlaceable?.height ?: 0
            val band = maxOf(line, leadingHeight.toFloat())
            val columnTop = inset + (band - line) / 2f
            val leadingTop = inset + (band - leadingHeight) / 2f
            val contentBottom = maxOf(columnTop + column.height, if (leadingPlaceable != null) leadingTop + leadingHeight else 0f)
            val contentHeight = contentBottom + inset
            val height = maxOf(contentHeight.roundToInt(), constraints.minHeight)
            val slack = (height - contentHeight) / 2f
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else leadingWidth + column.width
            layout(width, height) {
                leadingPlaceable?.placeRelative(0, (leadingTop + slack).roundToInt())
                column.placeRelative(leadingWidth, (columnTop + slack).roundToInt())
            }
        }
        if (gate.dismissed) {
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .matchParentSize()
                    .weaveHidden()
                    .weaveInteractive(WeaveAction.Click({}), source),
            )
        }
    }
    if (action != null) {
        WeaveSurface(
            action,
            WeaveIndication.TonalRipple,
            rootModifier,
            shape = shape,
            contentColor = c.text,
            contentAlignment = Alignment.CenterStart,
        ) { content() }
    } else {
        WeaveSurface(
            rootModifier,
            shape = shape,
            contentColor = c.text,
            contentAlignment = Alignment.CenterStart,
        ) { content() }
    }
}

/** Dismissing runs once and blocks taps while the row leaves; the gate opens again if the caller keeps the row. */
private class DismissGate {
    var dismissed by mutableStateOf(false)

    fun dismiss(action: () -> Unit) {
        if (!dismissed) {
            dismissed = true
            action()
        }
    }
}

private const val DISMISS = "Dismiss"

/** How many double-tap windows a dismissed row ignores taps: about a second, longer than any exit animation. */
private const val LEAVING_WINDOWS = 3
private const val UNREAD = "Unread"

/** "Unread", said before the title and taking no room; it merges into the row's own node ahead of the title. */
@Composable
private fun UnreadWord() {
    Box(Modifier.clearAndSetSemantics { this[SemanticsProperties.Text] = listOf(AnnotatedString(UNREAD)) })
}

/**
 * Places the title at the column's start with its natural width (wrapping inside the room left for the dot), and the
 * unread dot at the content's end edge. The title starts where it always did, so opening or closing the dot never
 * moves it.
 */
@Composable
private fun NotificationTitleLine(dot: NotificationDotMotion?, style: TextStyle, title: @Composable () -> Unit) {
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
            if (dot != null) NotificationUnreadDotSlot(dot, style)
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

/** The unread dot's fade and place, or null while the row has never been unread (nothing to draw or animate). */
@Composable
private fun rememberUnreadDot(unread: Boolean): NotificationDotMotion? {
    val dot = remember { NotificationDotMotion(if (unread) 1f else 0f) }
    if (!dot.everUnread && !unread) return null
    dot.everUnread = true
    val motion = Weave.motion
    LaunchedEffect(unread, motion) { dot.fade.animateTo(if (unread) 1f else 0f, motion.color()) }
    LaunchedEffect(unread, motion) { dot.width.animateTo(if (unread) 1f else 0f, motion.snappy()) }
    return dot
}

@Stable
private class NotificationDotMotion(fraction: Float) {
    val fade = Animatable(fraction)
    val width = Animatable(fraction)
    var everUnread: Boolean = fraction > 0f
}

/** The unread dot at the end of the title's first line: it fades at the content's end edge with space2 before it. */
@Composable
private fun NotificationUnreadDotSlot(dot: NotificationDotMotion, style: TextStyle) {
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

@Preview
@Composable
private fun WeaveNotificationRowPreview() {
    WeavePreview {
        WeaveNotificationRow(
            title = "Priya shared the October budget",
            time = Instant.now().minusSeconds(300),
            body = "Please check the supplier invoices before Friday.",
            unread = true,
            leading = { WeaveAvatar("Priya Nair") },
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun WeaveNotificationRowActionsPreview() {
    WeavePreview {
        Column {
            WeaveNotificationRow(
                title = "Team meeting moved to 4:00",
                time = Instant.now().minusSeconds(2_400),
                body = "Can you still make it?",
                leading = { WeaveIconTile(Weave.icons.calendar) },
                actions = {
                    WeaveButton("Accept", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                    WeaveButton("Decline", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                },
                onDismiss = {},
            )
            WeaveNotificationRow(
                title = "Backup finished",
                time = Instant.now().minusSeconds(90_000),
                body = "All 128 photos are safely backed up.",
            )
        }
    }
}
