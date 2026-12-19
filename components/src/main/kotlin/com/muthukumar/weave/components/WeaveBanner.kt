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
 * The tone sets the subtle ground and the icon's ink; the title is drawn in `text` and the message in `textSecondary`,
 * so the words read easily and the tone is a signal; the message is a polite live region, so a screen reader says it once when the banner appears or its words
 * change, and never just because the screen recomposed. The leading icon sits on the message's first line, so a
 * wrapped message still starts beside it; an action or a close button opening or closing opens its place sideways
 * instead of jumping. When an action and a close button would leave the words too narrow a column, the action moves
 * under the message, where it keeps the banner's whole width.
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
    WeaveSurface(
        modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = ground,
        border = iconInk.copy(alpha = Weave.opacity.track),
        contentColor = c.text,
    ) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        // An action and a close button that need most of the row would leave the words a column of broken lines (at 200%
        // text they do): the action moves under the message, on its own end edge. Decided by the label's whole width, so
        // it can't change halfway while the action opens, and by the last label while it closes.
        val label = remember { LastLabel() }
        if (action != null) label.text = action.first
        val actionRoom = with(density) {
            (measurer.measure(AnnotatedString(label.text), Weave.type.label, maxLines = 1).size.width + (space.space5 * 2).roundToPx())
                .coerceAtLeast(Weave.size.touchMin.roundToPx())
        }
        val dismissRoom = if (onDismiss == null) 0 else with(density) { Weave.size.touchMin.roundToPx() }
        // Everything beside the words: the insets, the icon, the gaps and the controls.
        val beside = actionRoom + dismissRoom + with(density) { (Weave.size.iconMd + space.space3 * 5).roundToPx() }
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
            measurePolicy = BannerPolicy(gap = space.space3, inset = space.space3, beside = beside),
        )
    }
}

/** The last action label a banner showed, so its place is kept while the action closes. */
private class LastLabel {
    var text: String = ""
}

/**
 * The words, then the action and the close button beside them; or the action under them when everything [beside] the
 * words needs more than two thirds of the banner. Answers a parent that asks for its size without being measured.
 */
private class BannerPolicy(private val gap: Dp, private val inset: Dp, private val beside: Int) : MultiContentMeasurePolicy {
    private fun Density.under(width: Int): Boolean =
        width != Constraints.Infinity && beside * 3 > (width + inset.roundToPx() * 2) * 2

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val (words, action, dismiss) = measurables
        val gap = gap.roundToPx()
        val width = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth
        val under = under(width)
        fun room(used: Int) = if (bounded) (width - used).coerceAtLeast(0) else Constraints.Infinity
        val act = action.firstOrNull()?.measure(Constraints(maxWidth = width))
        var used = if (act != null && !under) act.width + gap else 0
        val close = dismiss.firstOrNull()?.measure(Constraints(maxWidth = room(used)))
        if (close != null) used += close.width + gap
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
        val under = under(width)
        fun taken(part: IntrinsicMeasurable?) = if (part == null) 0 else part.maxIntrinsicWidth(Constraints.Infinity) + gap.roundToPx()
        val used = taken(dismiss) + if (under) 0 else taken(action)
        val room = if (width == Constraints.Infinity) width else (width - used).coerceAtLeast(0)
        val act = action?.minIntrinsicHeight(width) ?: 0
        val row = maxOf(words?.minIntrinsicHeight(room) ?: 0, dismiss?.minIntrinsicHeight(width) ?: 0, if (under) 0 else act)
        return row + if (under) act else 0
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
