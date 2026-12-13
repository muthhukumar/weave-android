package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeavePreview

/** How a [WeaveDetailGroup] lays out its rows. Set it once on the group; rows never choose their own. */
public enum class WeaveDetailLayout {
    /** The label on its own line, the value full width below it: the default for a record's details. */
    Stacked,

    /** Label and value on one line, for short settings-style facts. */
    Inline,
}

/** The layout of the [WeaveDetailGroup] a [WeaveDetailRow] sits in; Stacked outside a group. */
private val LocalWeaveDetailLayout = staticCompositionLocalOf { WeaveDetailLayout.Stacked }

/** Declares the rows of a [WeaveDetailGroup]. */
public interface WeaveDetailGroupScope {
    /**
     * One detail: a label and its value, with an optional action beside the label.
     *
     * @param label the field name, e.g. "IFSC".
     * @param value the value, already masked by the app when it is sensitive.
     * @param mono true writes the value in the theme's monospace role (numbers, IDs, codes).
     * @param trailing an optional action slot beside the label in Stacked, at the row's end in Inline.
     * @param modifier applied to this row.
     */
    public fun row(
        label: String,
        value: String,
        mono: Boolean = false,
        modifier: Modifier = Modifier,
        trailing: (@Composable () -> Unit)? = null,
    )
}

private class DetailRows : WeaveDetailGroupScope {
    val rows = mutableListOf<DetailRowSpec>()

    override fun row(
        label: String,
        value: String,
        mono: Boolean,
        modifier: Modifier,
        trailing: (@Composable () -> Unit)?,
    ) {
        rows += DetailRowSpec(label, value, mono, trailing, modifier)
    }
}

private class DetailRowSpec(
    val label: String,
    val value: String,
    val mono: Boolean,
    val trailing: (@Composable () -> Unit)?,
    val modifier: Modifier,
)

/**
 * A grouped card of label/value details for one record: bank, card, address, ID. One surface, hairline
 * dividers, one layout for the whole group. Use [WeaveDetailLayout.Stacked] (the default) when a value is
 * long or masked; [WeaveDetailLayout.Inline] only for short settings-style facts.
 *
 * ```
 * WeaveDetailGroup(layout = WeaveDetailLayout.Stacked) {
 *     row("Issuer", "HDFC Bank")
 *     row("Account number", "•••• 9012", mono = true) { copyButton() }
 * }
 * ```
 *
 * @param modifier applied to the group.
 * @param layout how every row in this group lays out its label and value.
 * @param content the rows, declared with [WeaveDetailGroupScope.row].
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.1")
@Composable
public fun WeaveDetailGroup(
    modifier: Modifier = Modifier,
    layout: WeaveDetailLayout = WeaveDetailLayout.Stacked,
    content: WeaveDetailGroupScope.() -> Unit,
) {
    val rows = DetailRows().apply(content).rows
    CompositionLocalProvider(LocalWeaveDetailLayout provides layout) {
        WeaveGroup(modifier, separator = WeaveGroupSeparator.Divider, dividerInset = Weave.space.space4) {
            rows.forEachIndexed { index, row ->
                item(index) {
                    WeaveDetailRow(
                        label = row.label,
                        value = row.value,
                        modifier = row.modifier,
                        mono = row.mono,
                        trailing = row.trailing,
                    )
                }
            }
        }
    }
}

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

@Preview
@Composable
private fun WeaveDetailGroupPreview() {
    WeavePreview {
        WeaveDetailGroup {
            row("Issuer", "HDFC Bank")
            row("Account number", "•••• 9012", mono = true) {
                WeaveIconButton(Weave.icons.copy, "Copy account number", onClick = {})
            }
        }
    }
}
