package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveLiveRegion

/**
 * A short message across the top of a screen or section ("You're offline"). Tinted by [tone], with an optional
 * action and close button.
 *
 * The tone sets the subtle ground and the icon's ink; the title is drawn in `text` and the message in
 * `textSecondary`, so the words read easily and the tone is a signal. The message is a polite live region, so a
 * screen reader says it once when the banner appears or its words change, and never just because the screen
 * recomposed. The leading icon sits on the message's first line, so a wrapped message still starts beside it; an
 * action or a close button opening or closing opens its place sideways instead of jumping. The choice between
 * placing the action beside or under the words uses the action's full label width and the close button's full
 * width, so it never flips halfway as a slot opens or closes. When an action would leave the words a column
 * narrower than about 60% of the banner, or make the message need more than three lines, the action moves under
 * the message, where it keeps the banner's whole width.
 *
 * @param message the message, one or two sentences; it is announced when it appears or changes.
 * @param modifier applied to the banner.
 * @param tone the colour of the message.
 * @param title an optional bold first line.
 * @param actionText an action label, shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param onDismiss shows a close button when given.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["banner", "notice", "offline", "inline message", "alert"])
@WeaveChanged("0.2.0", "Tone ink on the tinted ground, a live-region message, and an icon on the first line")
@Composable
public fun WeaveBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: WeaveTone = WeaveTone.Info,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val c = Weave.colors
    val toneColors = tone.colors()
    val ground = toneColors.ground
    val iconInk = toneColors.content
    val space = Weave.space
    val action = if (actionText != null && onAction != null) actionText to onAction else null
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Keep the last label while the slot closes, so the side-or-under decision does not change halfway through.
    val lastAction = remember { LastActionLabel() }
    if (action != null) lastAction.text = action.first
    val actionWidth = with(density) {
        (measurer.measure(AnnotatedString(lastAction.text), Weave.type.label, maxLines = 1).size.width +
            (space.space5 * 2).roundToPx()).coerceAtLeast(Weave.size.touchMin.roundToPx())
    }
    val closeWidth = with(density) { Weave.size.touchMin.roundToPx() }
    WeaveSurface(
        modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = ground,
        border = iconInk.copy(alpha = Weave.opacity.track),
        contentColor = c.text,
    ) {
        // An action that leaves the words under about 60% of the banner, or makes the message need more than three
        // lines, moves under the message on its own end edge.
        val messageStyle = Weave.type.callout
        val messageLinesAt: (Int) -> Int = { widthPx ->
            if (widthPx <= 0) {
                Int.MAX_VALUE
            } else {
                measurer.measure(AnnotatedString(message), messageStyle, constraints = Constraints(maxWidth = widthPx)).lineCount
            }
        }
        val icon = when (tone) {
            WeaveTone.Success -> Weave.icons.check
            WeaveTone.Warning, WeaveTone.Danger -> Weave.icons.warning
            else -> Weave.icons.info
        }
        Layout(
            contents = listOf(
                {
                    // The icon stands on the first line, and is centred with the words as one: a taller button beside
                    // them can't pull them apart.
                    FirstLineRow(
                        icon = { WeaveIcon(icon, contentDescription = null, tint = iconInk, modifier = Modifier.padding(end = space.space3)) },
                    ) {
                        Column {
                            WeaveVisible(title) { WeaveText(it, style = Weave.type.bodyStrong, color = c.text) }
                            WeaveText(message, Modifier.weaveLiveRegion(), style = Weave.type.callout, color = c.textSecondary)
                        }
                    }
                },
                { WeaveRowSlot(action) { (text, click) -> WeaveButton(text, click, kind = WeaveButtonKind.Text) } },
                {
                    WeaveRowSlot(onDismiss) { dismiss ->
                        WeaveIconButton(Weave.icons.close, "Dismiss", dismiss, ground = false, tint = c.textSecondary)
                    }
                },
            ),
            modifier = Modifier.fillMaxWidth().padding(space.space3),
            measurePolicy = BannerPolicy(
                gap = space.space3,
                inset = space.space3,
                messageLinesAt = messageLinesAt,
                actionWidth = actionWidth,
                closeWidth = closeWidth,
            ),
        )
    }
}

/** The last action label a banner showed, so its full width is kept while the slot closes. */
private class LastActionLabel {
    var text: String = ""
}

/**
 * The words, then the close button beside them, with the action beside them only when it leaves the words at least
 * about 60% of the banner and the message stays within three lines. Otherwise the action sits under the words at
 * the end edge. Answers a parent that asks for its size without being measured.
 */
private class BannerPolicy(
    private val gap: Dp,
    private val inset: Dp,
    private val messageLinesAt: (Int) -> Int,
    private val actionWidth: Int,
    private val closeWidth: Int,
) : MultiContentMeasurePolicy {
    private fun Density.actionGoesUnder(
        width: Int,
        actionWidth: Int,
        closeWidth: Int,
    ): Boolean {
        if (width == Constraints.Infinity) return false
        val gapPx = gap.roundToPx()
        val sideUsed = actionWidth + gapPx + (if (closeWidth > 0) closeWidth + gapPx else 0)
        val sideRoom = (width - sideUsed).coerceAtLeast(0)
        val outer = width + inset.roundToPx() * 2
        return sideRoom * 10 < outer * 6 || messageLinesAt(sideRoom) > 3
    }

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val (words, action, dismiss) = measurables
        val gap = gap.roundToPx()
        val width = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth
        val act = action.firstOrNull()?.measure(Constraints(maxWidth = width))
        val close = dismiss.firstOrNull()?.measure(Constraints(maxWidth = width))
        val under = act != null && actionGoesUnder(width, actionWidth, if (close != null) closeWidth else 0)
        fun room(used: Int) = if (bounded) (width - used).coerceAtLeast(0) else Constraints.Infinity
        val used = (if (act != null && !under) act.width + gap else 0) +
            (if (close != null) close.width + gap else 0)
        val text = words.first().measure(if (bounded) Constraints.fixedWidth(room(used)) else Constraints())
        val total = if (bounded) width else text.width + used
        val row = maxOf(text.height, close?.height ?: 0, if (under) 0 else act?.height ?: 0)
        val height = row + if (under) act?.height ?: 0 else 0
        return layout(total, constraints.constrainHeight(height)) {
            text.placeRelative(0, Alignment.CenterVertically.align(text.height, row))
            var end = total
            if (close != null) {
                end -= close.width
                close.placeRelative(end, Alignment.CenterVertically.align(close.height, row))
                end -= gap
            }
            if (act != null) {
                if (under) act.placeRelative(total - act.width, row) else act.placeRelative(end - act.width, Alignment.CenterVertically.align(act.height, row))
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int = height(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int = height(measurables, width)

    private fun Density.height(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int {
        val (words, action, dismiss) = measurables.map { it.firstOrNull() }
        val gapPx = gap.roundToPx()
        val under = action != null && actionGoesUnder(width, actionWidth, if (dismiss != null) closeWidth else 0)
        val used = (if (action != null && !under) actionWidth + gapPx else 0) +
            (if (dismiss != null) closeWidth + gapPx else 0)
        val room = if (width == Constraints.Infinity) width else (width - used).coerceAtLeast(0)
        val actHeight = if (action != null) action.minIntrinsicHeight(width) else 0
        val row = maxOf(
            words?.minIntrinsicHeight(room) ?: 0,
            dismiss?.minIntrinsicHeight(width) ?: 0,
            if (under) 0 else actHeight,
        )
        return if (under) row + actHeight else row
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int =
        measurables.maxOf { part -> part.firstOrNull()?.minIntrinsicWidth(height) ?: 0 }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int {
        val parts = measurables.mapNotNull { it.firstOrNull() }
        return parts.sumOf { it.maxIntrinsicWidth(height) } + gap.roundToPx() * (parts.size - 1)
    }
}

@Preview
@Composable
private fun WeaveBannerPreview() {
    WeavePreview { WeaveBanner("You're offline. Changes sync when you reconnect.", tone = WeaveTone.Warning) }
}
