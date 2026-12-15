package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview

/**
 * A single-choice row of search scopes (for example "All", "Tasks 12", "Notes 3") that sits under a search field.
 * The chosen chip is lit; tapping it again does nothing.
 *
 * Give each scope's [label] and optional [count]; the count sits after the name as "Tasks 12" and a screen reader
 * reads it once as "Tasks, 12". A null count is left out, zero is shown. If [selected] is not in [scopes], no chip is
 * selected and nothing crashes. When [selected] changes from outside the component (the app picks a scope), the
 * chip is scrolled into view.
 *
 * Use it for the scopes above a search result list. Don't use it for saved filters that can be renamed or deleted —
 * use [WeaveSavedViews] instead.
 *
 * @param scopes the choices, in order.
 * @param selected the chosen scope, by value; may be absent.
 * @param onSelect called with the tapped scope when it is not already chosen.
 * @param label the visible name of a scope.
 * @param modifier applied to the chip row.
 * @param count the number shown after a scope's name, or null to show no number (zero is shown as "0").
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["search scopes", "filters", "chips", "single choice", "segments", "search"],
)
@Composable
public fun <T> WeaveSearchScopes(
    scopes: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    count: (T) -> Int? = { null },
) {
    ScopesRow(modifier = modifier) {
        scopes.forEachIndexed { index, scope ->
            key(index, scope) {
                val bring = remember { BringIntoViewRequester() }
                val isSelected = scope == selected
                val name = label(scope)
                val number = count(scope)
                val numberText = number?.let { WeaveFormat.number(it.toDouble()) }
                val visibleText = if (numberText != null) "$name $numberText" else name
                val spoken = if (numberText != null) "$name, $numberText" else name
                LaunchedEffect(isSelected) {
                    if (isSelected) bring.bringIntoView()
                }
                val modifier = Modifier
                    .chipTouchTarget()
                    .widthIn(min = Weave.size.touchMin)
                    .bringIntoViewRequester(bring)
                    .testTag("weave-scope-$index")
                if (numberText != null) {
                    // The count is drawn in the leading slot, hidden from accessibility, and the chip says
                    // "Tasks, 12" once as its own description.
                    WeaveChip(
                        text = "",
                        selected = isSelected,
                        onClick = { if (!isSelected) onSelect(scope) },
                        modifier = modifier.semantics { contentDescription = spoken },
                        leading = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
                            ) {
                                WeaveText(
                                    visibleText,
                                    Modifier.clearAndSetSemantics { },
                                    style = Weave.type.label,
                                    maxLines = 1,
                                )
                            }
                        },
                    )
                } else {
                    WeaveChip(
                        text = name,
                        selected = isSelected,
                        onClick = { if (!isSelected) onSelect(scope) },
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

/** The single-choice chip row, answering intrinsic height itself so a parent that asks never measures the scroll row. */
@Composable
private fun ScopesRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val height = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
    Layout(
        modifier = modifier,
        content = { WeaveChipRow(singleChoice = true, content = content) },
        measurePolicy = ScopesRowMeasure(height),
    )
}

private class ScopesRowMeasure(private val rowHeight: Int) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeable = measurables.single().measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = rowHeight
}

/** Gives a chip a 48dp-tall tap target while its pill keeps its own height, centred. */
@Composable
private fun Modifier.chipTouchTarget(): Modifier {
    val reach = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
    return then(ChipTouchTargetModifier(reach))
}

private class ChipTouchTargetModifier(private val minHeight: Int) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.copy(minHeight = 0, minWidth = 0))
        val width = maxOf(placeable.width, minHeight).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(placeable.height, minHeight).coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(width, height) {
            placeable.placeRelative((width - placeable.width) / 2, (height - placeable.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        maxOf(measurable.minIntrinsicHeight(width), minHeight)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        maxOf(measurable.maxIntrinsicHeight(width), minHeight)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(measurable.minIntrinsicWidth(height), minHeight)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(measurable.maxIntrinsicWidth(height), minHeight)

    override fun equals(other: Any?): Boolean = other is ChipTouchTargetModifier && other.minHeight == minHeight

    override fun hashCode(): Int = minHeight
}

@Preview
@Composable
private fun WeaveSearchScopesPreview() {
    WeavePreview {
        WeaveSearchScopes(
            scopes = listOf("All", "Tasks", "Notes"),
            selected = "Tasks",
            onSelect = {},
            label = { it },
            count = { if (it == "All") 24 else if (it == "Tasks") 12 else 3 },
        )
    }
}
