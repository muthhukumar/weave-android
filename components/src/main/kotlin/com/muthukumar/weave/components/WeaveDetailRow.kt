package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.LocalGroupPosition
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalWeaveDetailLayout

/**
 * One label and value inside a [WeaveDetailGroup]. The label is a caption in the secondary colour; the value
 * is body text on a line of its own in [WeaveDetailLayout.Stacked], or beside the label in
 * [WeaveDetailLayout.Inline]. Prefer declaring rows through the group's `row` so the layout is chosen once.
 *
 * A screen reader hears the label and value as one node ("Amount, ₹1,200"); a blank value leaves only the
 * label, and an action in [trailing] stays its own button. With [emphasis] both are `bodyStrong`; a
 * standalone row draws a hairline above itself, and inside a group the group's divider is that line (a
 * totals row that comes first gets none).
 *
 * @param label the field name.
 * @param value the value, already masked by the app when it is sensitive.
 * @param modifier applied to the row.
 * @param mono true writes the value in the theme's monospace role (15sp in Tide): numbers, IDs and codes.
 * @param emphasis true for a totals row: `bodyStrong` label and value, a stronger figure than the rows above.
 * @param trailing an optional action slot beside the label in Stacked, at the row's end in Inline.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.1")
@Composable
public fun WeaveDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    emphasis: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    // Only a row outside a group has no divider above it already; the first row of a group gets none.
    if (emphasis && LocalGroupPosition.current == null) {
        Column(modifier) {
            WeaveDivider(Modifier.padding(horizontal = Weave.space.space4))
            DetailRowContent(label, value, Modifier, mono, emphasis = true, trailing)
        }
    } else {
        DetailRowContent(label, value, modifier, mono, emphasis, trailing)
    }
}

@Composable
private fun DetailRowContent(
    label: String,
    value: String,
    modifier: Modifier,
    mono: Boolean,
    emphasis: Boolean,
    trailing: (@Composable () -> Unit)?,
) {
    val layout = LocalWeaveDetailLayout.current
    val valueStyle = detailValueStyle(mono, emphasis)
    val labelStyle = if (emphasis) Weave.type.bodyStrong else Weave.type.caption
    val labelColor = if (emphasis) Weave.colors.text else Weave.colors.textSecondary
    // One node for the label and value; a button in trailing is a merging node of its own and stays separate.
    val merge = Modifier.semantics(mergeDescendants = true) {}
    when (layout) {
        WeaveDetailLayout.Stacked -> Column(
            modifier.fillMaxWidth().then(merge).padding(horizontal = Weave.space.space4, vertical = Weave.space.space3),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                WeaveText(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = labelStyle,
                    color = labelColor,
                    maxLines = 2,
                )
                WeaveVisible(trailing) { it() }
            }
            WeaveVisible(Unit.takeIf { value.isNotBlank() }) {
                WeaveText(
                    text = value,
                    modifier = Modifier.padding(top = Weave.space.space1),
                    style = valueStyle,
                )
            }
        }
        WeaveDetailLayout.Inline -> Row(
            modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight).then(merge)
                .padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveText(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                style = labelStyle,
                color = labelColor,
                maxLines = 2,
            )
            WeaveText(
                text = value,
                modifier = Modifier.weight(1f),
                style = valueStyle,
                maxLines = 4,
            )
            WeaveVisible(trailing) { it() }
        }
    }
}

/** The value's type: mono stays mono under emphasis, only turning bold; otherwise emphasis is [com.muthukumar.weave.WeaveType.bodyStrong]. */
@Composable
private fun detailValueStyle(mono: Boolean, emphasis: Boolean): TextStyle = when {
    mono && emphasis -> Weave.type.mono.copy(fontWeight = FontWeight.Bold)
    mono -> Weave.type.mono
    emphasis -> Weave.type.bodyStrong
    else -> Weave.type.body
}

@Preview
@Composable
private fun WeaveDetailRowPreview() {
    WeavePreview { WeaveDetailRow("IFSC", "HDFC0000123", mono = true) }
}
