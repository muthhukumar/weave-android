package com.muthukumar.weave

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout

/**
 * Lays its children out side by side, each exactly an equal share of the width it is given, centred
 * vertically (segmented controls, tab rows, a week of day cells, chart columns).
 *
 * @param modifier applied to the row; give it a bounded width.
 * @param content the cells.
 */
@Composable
public fun WeaveEqualWidthRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val n = measurables.size.coerceAtLeast(1)
        val cell = constraints.maxWidth / n
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0)) }
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, p -> p.placeRelative(i * cell, (height - p.height) / 2) }
        }
    }
}
