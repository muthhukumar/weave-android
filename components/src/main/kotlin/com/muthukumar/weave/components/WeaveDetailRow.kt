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
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalWeaveDetailLayout

/**
 * One label and value inside a [WeaveDetailGroup]. The label is a caption in the secondary colour; the value
 * is body text on a line of its own in [WeaveDetailLayout.Stacked], or beside the label in
 * [WeaveDetailLayout.Inline]. Prefer declaring rows through the group's `row` so the layout is chosen once.
 *
 * @param label the field name.
 * @param value the value, already masked by the app when it is sensitive.
 * @param modifier applied to the row.
 * @param mono true writes the value in the theme's monospace role (15sp in Tide): numbers, IDs and codes.
 * @param trailing an optional action slot beside the label in Stacked, at the row's end in Inline.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.1")
@Composable
public fun WeaveDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val layout = LocalWeaveDetailLayout.current
    val valueStyle = if (mono) Weave.type.mono else Weave.type.body
    when (layout) {
        WeaveDetailLayout.Stacked -> Column(
            modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space3),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                WeaveText(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = Weave.type.caption,
                    color = Weave.colors.textSecondary,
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
            modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight)
                .padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveText(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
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

@Preview
@Composable
private fun WeaveDetailRowPreview() {
    WeavePreview { WeaveDetailRow("IFSC", "HDFC0000123", mono = true) }
}
