package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHeading
import java.time.LocalDate
import kotlin.math.max

/**
 * The heading of one day in a list of things that happened: "Today", "Yesterday", "Monday", "12 Dec", with the day's
 * total at the end. It is a [WeaveSectionHeader] for time, so a list can mix the two. Use it above the items of one
 * day, inside a sticky section of a lazy list or between the groups of a message list.
 *
 * The day is taken when the header is composed: a screen left open over midnight keeps saying "Today" until it
 * recomposes, which is the caller's job to arrange (recompose the list at midnight, or pass a fresh [today]).
 *
 * @param date the day the header stands for.
 * @param modifier applied to the header.
 * @param today the day "Today" means; pass the user's today, so a screen and its tests agree.
 * @param trailing a slot at the end: the day's total ([com.muthukumar.weave.components.WeaveText] of
 *   `WeaveFormat.amount(…)`), a count, a short note. It is never cut; a long total makes the date give way.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.2.0", keywords = ["date", "day", "separator", "grouping", "total", "timeline"])
@Composable
public fun WeaveDateHeader(
    date: LocalDate,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    trailing: (@Composable () -> Unit)? = null,
) {
    WeaveDateHeader(WeaveFormat.relativeDate(date, today), modifier, trailing)
}

/**
 * A day heading in your own words, for text [WeaveFormat.relativeDate] cannot make: "This morning", "Last week".
 * Otherwise exactly [WeaveDateHeader] with a date; the two mix in one list.
 *
 * @param text the heading; keep it short, one line.
 * @param modifier applied to the header.
 * @param trailing a slot at the end: a total, a count. It is never cut; a long one makes [text] give way.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.2.0", keywords = ["date", "day", "separator", "grouping", "total", "timeline"])
@Composable
public fun WeaveDateHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val upper = Weave.style.uppercaseHeaders
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Weave.space.space4,
                end = Weave.space.space2,
                top = Weave.space.space4,
                bottom = Weave.space.space1,
            ),
        content = {
            WeaveText(
                text = if (upper) text.uppercase() else text,
                modifier = Modifier.weaveHeading(),
                style = if (upper) Weave.type.overline else Weave.type.label,
                color = Weave.colors.textSecondary,
                maxLines = 1,
            )
            if (trailing != null) {
                // The same slot padding as a section header's trailing slot, so the day's total ends where a row's
                // value below it does and both headers line up in one list.
                WeaveSurface(
                    Modifier.padding(horizontal = Weave.space.space2),
                    contentColor = Weave.colors.textTertiary,
                    textStyle = Weave.type.caption,
                ) { trailing() }
            }
        },
    ) { measurables, incoming ->
        val loose = incoming.copy(minWidth = 0, minHeight = 0)
        // The trailing slot is measured first and keeps all its width: a total is never cut, the date gives way.
        val trailingPlaceable = measurables.getOrNull(1)?.measure(loose)
        val total = trailingPlaceable?.width ?: 0
        val room = if (incoming.hasBoundedWidth) (incoming.maxWidth - total).coerceAtLeast(0) else Constraints.Infinity
        val textPlaceable = measurables[0].measure(loose.copy(maxWidth = room))
        // Inside something that scrolls sideways there is no width to fill: it takes what its words need.
        val width = if (incoming.hasBoundedWidth) incoming.maxWidth else maxOf(incoming.minWidth, textPlaceable.width + total)
        val textBaseline = textPlaceable[FirstBaseline]
        val trailingBaseline = trailingPlaceable?.get(FirstBaseline) ?: AlignmentLine.Unspecified
        // One baseline, at any font scale: the date and the total sit on the same line of writing.
        val onOneBaseline = textBaseline != AlignmentLine.Unspecified && trailingBaseline != AlignmentLine.Unspecified
        val baseline = max(textBaseline, trailingBaseline)
        val height = if (onOneBaseline) {
            maxOf(
                baseline + textPlaceable.height - textBaseline,
                baseline + (trailingPlaceable ?: textPlaceable).height - trailingBaseline,
            )
        } else {
            max(textPlaceable.height, trailingPlaceable?.height ?: 0)
        }
        layout(width, height) {
            if (onOneBaseline) {
                textPlaceable.placeRelative(0, baseline - textBaseline)
                trailingPlaceable?.placeRelative(width - trailingPlaceable.width, baseline - trailingBaseline)
            } else {
                // A trailing slot without a line of writing (an icon, a row of small things) is centred beside the date.
                textPlaceable.placeRelative(0, (height - textPlaceable.height) / 2)
                trailingPlaceable?.placeRelative(width - trailingPlaceable.width, (height - trailingPlaceable.height) / 2)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveDateHeaderPreview() {
    WeavePreview {
        Column {
            WeaveDateHeader(LocalDate.now(), trailing = { WeaveText(WeaveFormat.amount(120050, "INR")) })
            WeaveDateHeader(LocalDate.now().minusDays(1), trailing = { WeaveText(WeaveFormat.amount(-4000, "INR")) })
        }
    }
}

@Preview
@Composable
private fun WeaveDateHeaderTextPreview() {
    WeavePreview { WeaveDateHeader("This morning", trailing = { WeaveText("12") }) }
}
