package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalWeaveDetailLayout

/** How a [WeaveDetailGroup] lays out its rows. Set it once on the group; rows never choose their own. */
public enum class WeaveDetailLayout {
    /** The label on its own line, the value full width below it: the default for a record's details. */
    Stacked,

    /** Label and value on one line, for short settings-style facts. */
    Inline,
}
/** Declares the rows of a [WeaveDetailGroup]. */
public interface WeaveDetailGroupScope {
    /**
     * One detail: a label and its value, with an optional action beside the label.
     *
     * @param label the field name, e.g. "IFSC".
     * @param value the value, already masked by the app when it is sensitive.
     * @param mono true writes the value in the theme's monospace role (numbers, IDs, codes).
     * @param modifier applied to this row.
     * @param emphasis true for a totals row: `bodyStrong` label and value; its hairline replaces the
     *   group's ordinary divider, and a totals row that comes first has none above it.
     * @param trailing an optional action slot beside the label in Stacked, at the row's end in Inline.
     */
    public fun row(
        label: String,
        value: String,
        mono: Boolean = false,
        modifier: Modifier = Modifier,
        emphasis: Boolean = false,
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
        emphasis: Boolean,
        trailing: (@Composable () -> Unit)?,
    ) {
        rows += DetailRowSpec(label, value, mono, emphasis, trailing, modifier)
    }
}

private class DetailRowSpec(
    val label: String,
    val value: String,
    val mono: Boolean,
    val emphasis: Boolean,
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
                        emphasis = row.emphasis,
                        trailing = row.trailing,
                    )
                }
            }
        }
    }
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
