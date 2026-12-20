package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.weaveTextStart
import com.muthukumar.weave.weaveItemShape
import com.muthukumar.weave.weaveLiveRegion
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Where an integration or connected account stands. */
public enum class WeaveConnectionState {
    /** Connected and working. */
    Connected,

    /** Not connected; the action connects it. */
    Disconnected,

    /** A connection attempt is in flight; the action shows it is busy and ignores taps. */
    Connecting,

    /** Connecting failed; the action tries again. */
    Error,

    /** Connected, but something needs fixing before it can work. */
    NeedsAttention,
}

/**
 * One integration or connected account: a 40dp logo slot, the name, a status line with a coloured dot, the state
 * word and an optional detail, and one action button. Use it in a list or a settings screen; for a single sync of the
 * current screen use [WeaveSyncIndicator].
 *
 * The action's word follows [state] unless [actionText] overrides it: "Connect" when disconnected, "Disconnect" when
 * connected, "Reconnect" on error, "Fix" when attention is needed and "Connecting" with a spinner while connecting.
 * A null [actionText] keeps that default; a blank one hides the button so there is never an empty control. With
 * [state] [WeaveConnectionState.Connecting] the button is busy and ignores taps; two quick taps on any action call
 * [onAction] once, also when the first one changes [state] at once. If the caller answers late or never, the button is
 * ready again after the platform double-tap window rather than staying stuck. The state is always written out beside the dot, so colour never carries it alone.
 *
 * When [onClick] is given the whole row is a second TalkBack stop beside the action button: the row opens with its
 * action labelled "Open <name>" and the button says "<action> <name>" (for example "Connect Google Calendar"), not
 * only its verb. At 200 % text on a narrow screen the button keeps its whole label and the words wrap; when putting
 * the button beside the words would leave them less than half the row, or would split a word, the button moves under
 * them. A blank [detail] adds no separator; a null [icon] takes no room. Optional slots open and close their width
 * with the theme's motion. Right-to-left mirrors the row.
 *
 * @param name the integration or account name.
 * @param state where the connection stands; also picks the default action word and the dot's colour.
 * @param onAction called when the action button is tapped; ignored while [state] is [WeaveConnectionState.Connecting]
 *   and for a second quick tap.
 * @param modifier applied to the outermost row.
 * @param icon an optional 40dp logo or icon slot; null shows no leading slot.
 * @param detail an optional note after the state word ("Last used yesterday"); null or blank adds no separator.
 * @param actionText overrides the state's action word; null uses the default, blank hides the button.
 * @param onClick an optional tap on the whole row (for a detail screen); null makes the row a plain container.
 */
@WeaveComponent(
    WeaveCategory.Content,
    since = "0.2.0",
    keywords = ["connection", "integration", "connected account", "connect", "disconnect", "reconnect"],
)
@Composable
public fun WeaveConnectionRow(
    name: String,
    state: WeaveConnectionState,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    detail: String? = null,
    actionText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Weave.colors
    val space = Weave.space
    val motion = Weave.motion
    val label = when {
        actionText == null -> defaultConnectionAction(state)
        actionText.isBlank() -> null
        else -> actionText
    }
    val detailText = detail?.trim()?.takeIf { it.isNotEmpty() }
    val stateWords = connectionStateLabel(state)
    val status = buildAnnotatedString {
        append(stateWords)
        if (detailText != null) {
            append(" · ")
            withStyle(SpanStyle(color = c.textTertiary)) { append(detailText) }
        }
    }
    val statusColor = when (state) {
        WeaveConnectionState.Connected -> WeaveTone.Success
        WeaveConnectionState.Disconnected -> WeaveTone.Neutral
        WeaveConnectionState.Connecting -> WeaveTone.Info
        WeaveConnectionState.Error -> WeaveTone.Danger
        WeaveConnectionState.NeedsAttention -> WeaveTone.Warning
    }.colors().content
    val dotColor = when (state) {
        WeaveConnectionState.Connected -> c.success
        WeaveConnectionState.Disconnected -> c.borderStrong
        WeaveConnectionState.Connecting -> c.info
        WeaveConnectionState.Error -> c.danger
        WeaveConnectionState.NeedsAttention -> c.warning
    }
    // One quick press, once. A new state doesn't end the wait: the second tap of a double tap would undo the first.
    var acted by remember { mutableStateOf(false) }
    val doubleTap = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(acted) {
        if (!acted) return@LaunchedEffect
        delay(doubleTap)
        acted = false
    }
    val actionNow by rememberUpdatedState(onAction)
    val clickAction: () -> Unit = {
        if (state != WeaveConnectionState.Connecting && !acted) {
            acted = true
            actionNow()
        }
    }
    val rowClick by rememberUpdatedState(onClick)
    val rowLabel = if (name.isBlank()) "Open" else "Open $name"
    val leadingOpen = rememberRevealOpen(icon != null, "weave-connection-leading-open")
    val actionOpen = rememberRevealOpen(label != null, "weave-connection-action-open")
    val leading: @Composable () -> Unit = {
        // The box keeps this slot measurable while the icon is absent or closing; the gap travels with it.
        Box {
            RevealSlot(icon, leadingOpen, horizontal = true, vertical = true) { slot ->
                Box(Modifier.padding(end = space.space3)) {
                    Box(Modifier.size(space.space10), contentAlignment = Alignment.Center) { slot() }
                }
            }
        }
    }
    val words: @Composable () -> Unit = {
        Column(Modifier.weaveTextStart()) {
            if (name.isNotBlank()) {
                WeaveText(name, style = Weave.type.bodyStrong, color = c.text)
            }
            ConnectionStatus(dotColor = dotColor, statusColor = statusColor, status = status)
        }
    }
    val button: @Composable () -> Unit = {
        Box {
            RevealSlot(label, actionOpen, horizontal = true, vertical = true) { shownLabel ->
                val description = if (name.isBlank()) shownLabel else "$shownLabel $name"
                WeaveButton(
                    text = shownLabel,
                    onClick = { if (label != null) clickAction() },
                    modifier = Modifier
                        .animateContentSize(motion.gentle())
                        .semantics { contentDescription = description },
                    kind = WeaveButtonKind.Secondary,
                    size = WeaveButtonSize.Small,
                    loading = state == WeaveConnectionState.Connecting,
                )
            }
        }
    }
    val policy = remember(actionOpen, space.space3, space.space2) {
        ConnectionPolicy(inlineGap = space.space3, stackGap = space.space2, open = actionOpen)
    }
    val row: @Composable () -> Unit = {
        Layout(
            content = { leading(); words(); button() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = space.screenGutter, vertical = space.space1),
            measurePolicy = policy,
        )
    }
    val shape = weaveItemShape()
    val rowModifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight)
    if (onClick != null) {
        WeaveSurface(
            WeaveAction.Click({ rowClick?.invoke() }, label = rowLabel),
            WeaveIndication.TonalRipple,
            rowModifier,
            shape = shape,
            contentColor = c.text,
            contentAlignment = Alignment.CenterStart,
        ) { row() }
    } else {
        WeaveSurface(
            rowModifier,
            shape = shape,
            contentColor = c.text,
            contentAlignment = Alignment.CenterStart,
        ) { row() }
    }
}

/** The action word a state uses when the caller gives no [WeaveConnectionRow.actionText]. */
private fun defaultConnectionAction(state: WeaveConnectionState): String = when (state) {
    WeaveConnectionState.Connected -> "Disconnect"
    WeaveConnectionState.Disconnected -> "Connect"
    WeaveConnectionState.Connecting -> "Connecting"
    WeaveConnectionState.Error -> "Reconnect"
    WeaveConnectionState.NeedsAttention -> "Fix"
}

/** The state word shown beside the dot. */
private fun connectionStateLabel(state: WeaveConnectionState): String = when (state) {
    WeaveConnectionState.Connected -> "Connected"
    WeaveConnectionState.Disconnected -> "Disconnected"
    WeaveConnectionState.Connecting -> "Connecting"
    WeaveConnectionState.Error -> "Error"
    WeaveConnectionState.NeedsAttention -> "Needs attention"
}

/** The dot and the status sentence, the dot centred on the caption's first line. */
@Composable
private fun ConnectionStatus(dotColor: Color, statusColor: Color, status: AnnotatedString) {
    val caption = Weave.type.caption
    val motion = Weave.motion
    val dotSize = Weave.space.space2
    val lineHeight = with(LocalDensity.current) { if (caption.lineHeight.isSp) caption.lineHeight.toDp() else 0.dp }
    val top = ((lineHeight - dotSize) * HALF).coerceAtLeast(0.dp)
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = top)) {
            WeaveStatusDot(color = dotColor, label = null)
        }
        AnimatedContent(
            targetState = status,
            modifier = Modifier
                .weight(1f)
                .padding(start = Weave.space.space1)
                .weaveLiveRegion(),
            transitionSpec = { motion.crossDissolve().using(SizeTransform(clip = false) { _, _ -> motion.gentle() }) },
            contentAlignment = Alignment.CenterStart,
            label = "weave-connection-status",
        ) { shown ->
            WeaveText(shown, Modifier.saidOnlyWhen(shown == status), style = caption, color = statusColor)
        }
    }
}

/**
 * Lays out the logo, the words and the action button. At a bounded width the button keeps its whole width beside
 * the words only while the words keep at least half the row and every word fits whole; otherwise the button goes
 * under them. The decision uses the button's full width all through its reveal, so it never flips sides halfway;
 * the gap and the space under the words grow with [open]. Also answers a parent that asks for the intrinsic size.
 */
private class ConnectionPolicy(
    private val inlineGap: Dp,
    private val stackGap: Dp,
    private val open: State<Float>,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val inlinePx = inlineGap.roundToPx()
        val stackPx = stackGap.roundToPx()
        val progress = open.value.coerceIn(0f, 1f)
        val bounded = constraints.hasBoundedWidth
        val maxW = constraints.maxWidth
        val leading = measurables[0].measure(Constraints())
        val afterLead = if (bounded) (maxW - leading.width).coerceAtLeast(0) else Constraints.Infinity
        val action = measurables[2].measure(if (bounded) Constraints(maxWidth = afterLead) else Constraints())
        val actionFull = measurables[2].maxIntrinsicWidth(Constraints.Infinity)
        val targetGap = if (actionFull > 0) inlinePx else 0
        val sideRoom = if (bounded) (afterLead - targetGap - actionFull).coerceAtLeast(0) else Constraints.Infinity
        val wordsMin = measurables[1].minIntrinsicWidth(Constraints.Infinity)
        val stack = actionFull > 0 && bounded && (sideRoom < (maxW * HALF).toInt() || sideRoom < wordsMin)
        val gapNow = (inlinePx * progress).roundToInt()
        val wordsRoom = when {
            !bounded -> Constraints.Infinity
            stack -> afterLead
            else -> (afterLead - gapNow - action.width).coerceAtLeast(0)
        }
        val words = measurables[1].measure(if (wordsRoom == Constraints.Infinity) Constraints() else Constraints(maxWidth = wordsRoom))
        val natural = leading.width + words.width + gapNow + action.width
        val width = constraints.constrainWidth(if (bounded) maxW else natural)
        val stackNow = if (stack) (stackPx * progress).roundToInt() else 0
        val contentHeight = if (stack) {
            maxOf(leading.height, words.height + stackNow + action.height)
        } else {
            maxOf(leading.height, words.height, action.height)
        }
        val height = constraints.constrainHeight(contentHeight)
        return layout(width, height) {
            if (stack) {
                val leadY = ((words.height - leading.height) / 2).coerceAtLeast(0)
                leading.placeRelative(0, leadY)
                val start = leading.width
                words.placeRelative(start, 0)
                action.placeRelative(start, words.height + stackNow)
            } else {
                val leadY = (height - leading.height) / 2
                val wordsY = (height - words.height) / 2
                val actionY = (height - action.height) / 2
                val start = leading.width
                val actionX = if (bounded) width - action.width else start + words.width + gapNow
                leading.placeRelative(0, leadY)
                words.placeRelative(start, wordsY)
                action.placeRelative(actionX, actionY)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        heightOf(measurables, width, min = true)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        heightOf(measurables, width, min = false)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        widthOf(measurables, height, min = true)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        widthOf(measurables, height, min = false)

    private fun IntrinsicMeasureScope.widthOf(measurables: List<IntrinsicMeasurable>, height: Int, min: Boolean): Int {
        val inlinePx = inlineGap.roundToPx()
        val progress = open.value.coerceIn(0f, 1f)
        fun w(m: IntrinsicMeasurable) = if (min) m.minIntrinsicWidth(height) else m.maxIntrinsicWidth(height)
        val lead = w(measurables[0])
        val words = w(measurables[1])
        val action = (w(measurables[2]) * progress).roundToInt()
        val gap = if (action > 0) (inlinePx * progress).roundToInt() else 0
        return lead + words + gap + action
    }

    private fun IntrinsicMeasureScope.heightOf(measurables: List<IntrinsicMeasurable>, width: Int, min: Boolean): Int {
        val inlinePx = inlineGap.roundToPx()
        val stackPx = stackGap.roundToPx()
        val progress = open.value.coerceIn(0f, 1f)
        fun w(m: IntrinsicMeasurable) = m.maxIntrinsicWidth(Constraints.Infinity)
        fun h(m: IntrinsicMeasurable, w: Int) = if (min) m.minIntrinsicHeight(w) else m.maxIntrinsicHeight(w)
        val leadW = w(measurables[0])
        val leadH = h(measurables[0], leadW)
        val actionW = w(measurables[2])
        if (width == Constraints.Infinity) {
            return maxOf(leadH, h(measurables[1], Constraints.Infinity), if (actionW > 0) h(measurables[2], actionW) else 0)
        }
        val afterLead = (width - leadW).coerceAtLeast(0)
        val targetGap = if (actionW > 0) inlinePx else 0
        val sideRoom = (afterLead - targetGap - actionW).coerceAtLeast(0)
        val wordsMin = measurables[1].minIntrinsicWidth(Constraints.Infinity)
        val stack = actionW > 0 && (sideRoom < (width * HALF).toInt() || sideRoom < wordsMin)
        val actionWidth = actionW.coerceAtMost(afterLead)
        return if (stack) {
            val wordsH = h(measurables[1], afterLead)
            val actionH = h(measurables[2], actionWidth)
            maxOf(leadH, wordsH + (stackPx * progress).roundToInt() + actionH)
        } else {
            val gapNow = (inlinePx * progress).roundToInt()
            val wordsH = h(measurables[1], (afterLead - gapNow - (actionWidth * progress).roundToInt()).coerceAtLeast(0))
            maxOf(leadH, wordsH, if (actionW > 0) h(measurables[2], actionWidth) else 0)
        }
    }
}

private const val HALF = 0.5f

@Preview
@Composable
private fun WeaveConnectionRowPreview() {
    WeavePreview {
        WeaveConnectionRow(
            name = "Google Calendar",
            state = WeaveConnectionState.Disconnected,
            onAction = {},
            icon = { WeaveIconTile(Weave.icons.calendar) },
        )
    }
}

@Preview
@Composable
private fun WeaveConnectionRowStatesPreview() {
    WeavePreview {
        Column {
            WeaveConnectionRow("Google Calendar", WeaveConnectionState.Connected, {})
            WeaveConnectionRow("Slack", WeaveConnectionState.Disconnected, {}, detail = "Not connected")
            WeaveConnectionRow("Drive", WeaveConnectionState.Connecting, {})
            WeaveConnectionRow("Mail", WeaveConnectionState.Error, {}, actionText = "Try again")
            WeaveConnectionRow("Storage", WeaveConnectionState.NeedsAttention, {}, detail = "Storage is full")
        }
    }
}
