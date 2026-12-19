package com.muthukumar.weave.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.drawIn
import com.muthukumar.weave.weaveTrackColor
import kotlin.math.ceil

/**
 * A grid of cells shaded by value (activity per day, habit streaks). Cells fade up to their shade.
 *
 * @param values one value per cell, 0 to 1, row by row.
 * @param columns cells per row (7 for weeks).
 * @param modifier applied to the grid; it fills the width.
 * @param color the colour of a full cell.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveHeatmap(values: List<Float>, columns: Int, modifier: Modifier = Modifier, color: Color = Weave.colors.accent) {
    val reveal = drawIn(values)
    val empty = weaveTrackColor()
    val rows = ceil(values.size / columns.coerceAtLeast(1).toFloat()).toInt().coerceAtLeast(1)
    Canvas(modifier.fillMaxWidth().aspectRatio(columns.coerceAtLeast(1) / rows.toFloat())) {
        val cols = columns.coerceAtLeast(1)
        val cell = size.width / cols
        val gap = cell * Weave.metrics.heatmapGap
        val radius = CornerRadius(gap, gap)
        val maxDiag = (rows + cols - 2).coerceAtLeast(1).toFloat()
        values.forEachIndexed { i, v ->
            val col = i % cols
            val row = i / cols
            val x = col * cell
            val y = row * cell
            val offset = (col + row) / maxDiag * 0.45f
            val cellReveal = ((reveal.value - offset) / (1f - offset)).coerceIn(0f, 1f)
            drawRoundRect(empty, Offset(x + gap / 2, y + gap / 2), Size(cell - gap, cell - gap), radius)
            drawRoundRect(color.copy(alpha = v.coerceIn(0f, 1f) * cellReveal), Offset(x + gap / 2, y + gap / 2), Size(cell - gap, cell - gap), radius)
        }
    }
}

@Preview
@Composable
private fun WeaveHeatmapPreview() {
    WeavePreview { WeaveHeatmap(List(28) { (it % 5) / 4f }, columns = 7) }
}
