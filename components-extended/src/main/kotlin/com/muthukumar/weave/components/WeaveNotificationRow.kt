package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.muthukumar.weave.weaveItemShape
import java.time.Instant
import kotlinx.coroutines.delay

/**
 * One notification: an optional leading avatar or icon tile, an unread dot and strong title when unread, an
 * optional two-line body, the relative time and caller actions such as "Accept" and "Decline". Use it in a
 * notification centre; wrap it in the caller's `WeaveSwipeActions` when swiping should dismiss it.
 *
 * Unread is said first ("Unread, <title>, …") and takes no layout room: a small dot is drawn in the gap the row
 * already leaves before the title, never touching it, fades when the row is read, and the title starts at the same
 * place whether read or unread. A two-line row is at least 64dp tall and its body uses `callout`. The time follows [WeaveFormat] ("5m ago", "Yesterday", "12 Dec 2025") and moves once a minute only while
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
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = maxOf(Weave.size.rowHeight, Weave.size.rowTwoLine))
                .padding(horizontal = Weave.space.space4),
            verticalAlignment = Alignment.Top,
        ) {
            val leadingOpen = rememberRevealOpen(leading != null, "weave-notification-leading-open")
            RevealSlot(leading, leadingOpen, horizontal = true, vertical = true) { slot ->
                Box(
                    Modifier
                        .padding(end = Weave.space.space3)
                        .alignToTitleFirstLine(titleStyle, Weave.space.space2),
                ) { slot() }
            }
            Column(Modifier.weight(1f).padding(top = Weave.space.space2, bottom = Weave.space.space2)) {
                if (unread) UnreadWord()
                val dot = rememberUnreadDot(unread)
                WeaveText(
                    title,
                    modifier = if (dot == null) Modifier else Modifier.unreadDot(dot, titleStyle, beside = leading != null),
                    style = titleStyle,
                    color = c.text,
                )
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
                            override fun Modifier.alignBy(alignmentLine: androidx.compose.ui.layout.HorizontalAlignmentLine): Modifier =
                                with(flow) { this@alignBy.alignBy(alignmentLine) }
                            override fun Modifier.alignBy(alignmentLineBlock: (androidx.compose.ui.layout.Measured) -> Int): Modifier =
                                with(flow) { this@alignBy.alignBy(alignmentLineBlock) }
                            override fun Modifier.alignByBaseline(): Modifier =
                                with(flow) { this@alignByBaseline.alignByBaseline() }
                        }
                        with(row) { slot() }
                    }
                }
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

/**
 * Sits a leading avatar or icon against the title's first line: its centre meets the line's centre without
 * taking the title out of its place. [titleTopInset] is the space above the title's line; the result never
 * starts above the row, and the slot grows to hold the shifted block so nothing is clipped.
 */
private fun Modifier.alignToTitleFirstLine(style: TextStyle, titleTopInset: androidx.compose.ui.unit.Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val line = if (style.lineHeight.isSp) style.lineHeight.toDp().toPx() else placeable.height.toFloat()
        val shift = (titleTopInset.toPx() + (line - placeable.height) / 2f).coerceAtLeast(0f).toInt()
        layout(placeable.width, placeable.height + shift) { placeable.placeRelative(0, shift) }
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

/** The unread dot's fade, 0 to 1, or null while the row has never been unread (nothing to draw or animate). */
@Composable
private fun rememberUnreadDot(unread: Boolean): State<Float>? {
    val dot = remember { NotificationDotMotion(if (unread) 1f else 0f) }
    if (!dot.everUnread && !unread) return null
    dot.everUnread = true
    val motion = Weave.motion
    LaunchedEffect(unread, motion) { dot.progress.animateTo(if (unread) 1f else 0f, motion.color()) }
    return dot.progress.asState()
}

private class NotificationDotMotion(fraction: Float) {
    val progress = Animatable(fraction)
    var everUnread: Boolean = fraction > 0f
}

/**
 * Draws the unread dot where the title says nothing: the space the row already leaves before the text. It takes no
 * layout, so a read row's title starts where an unread row's does, and the dot fading out moves nothing.
 */
@Composable
private fun Modifier.unreadDot(progress: State<Float>, style: TextStyle, beside: Boolean): Modifier {
    val dotColor = Weave.colors.accent
    val diameter = Weave.space.space1 + Weave.space.space05
    val before = Weave.space.space3
    val gap = if (beside) (before - diameter) / 2 else Weave.space.space1
    val density = LocalDensity.current
    val line = with(density) { if (style.lineHeight.isSp) style.lineHeight.toPx() else 0f }
    return drawBehind {
        val dot = diameter.toPx()
        val firstLine = if (line > 0f) minOf(size.height, line) else size.height
        val at = Offset(-(gap.toPx() + dot / 2f), firstLine / 2)
        drawCircle(
            dotColor.copy(alpha = dotColor.alpha * progress.value),
            dot / 2,
            if (layoutDirection == LayoutDirection.Rtl) at.copy(x = size.width - at.x) else at,
        )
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
