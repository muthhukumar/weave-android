package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.heatmapSummary
import com.muthukumar.weave.components.internal.rememberChartReveal
import com.muthukumar.weave.weaveTrackColor
import kotlinx.coroutines.launch
import kotlin.math.ceil

/** How many visible shades a heatmap has from just above zero to full. Any positive value is at least the first. */
private const val HEATMAP_LEVELS: Int = 5

/** How much of the diagonal wave the last cell waits behind the first, as a share of the progress. */
private const val HEATMAP_WAVE_SPREAD: Float = 0.45f

/** The resting shade of [v]: empty below zero, otherwise the first to fifth even step. */
private fun heatShade(v: Float): Float {
    if (!v.isFinite() || v <= 0f) return 0f
    val level = ceil(v.coerceIn(0f, 1f) * HEATMAP_LEVELS).toInt().coerceIn(1, HEATMAP_LEVELS)
    return level.toFloat() / HEATMAP_LEVELS
}

/**
 * A grid of cells shaded by value (activity per day, habit streaks). Cells fade up to their shade in a short
 * diagonal wave the first time the chart appears, kept in saveable state. A value above zero is always at least
 * the first of five even steps, so it never looks empty in either mode. New values with the same cell count morph
 * their shade from the values on screen; a different grid fades through without a draw-in.
 *
 * @param values one value per cell, 0 to 1, row by row.
 * @param columns cells per row (7 for weeks).
 * @param modifier applied to the grid; it fills the width.
 * @param color the colour of a full cell.
 * @param contentDescription what a screen reader says instead of the generated summary; null uses the summary.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Any positive value is visibly shaded in five even steps in both modes; the diagonal wave is one-time, " +
        "saveable and short; same-grid values morph and a new grid fades through; adds contentDescription",
)
@Composable
public fun WeaveHeatmap(
    values: List<Float>,
    columns: Int,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
    contentDescription: String? = null,
) {
    val motion = Weave.motion
    val summary = contentDescription ?: remember(values, columns) { heatmapSummary(values, columns) }
    val reveal = rememberChartReveal()
    val empty = weaveTrackColor()
    val gapRatio = Weave.metrics.heatmapGap
    val targetCols = columns.coerceAtLeast(1)
    val targetRows = ceil(values.size / targetCols.toFloat()).toInt().coerceAtLeast(1)
    val state = remember(values, columns) { values to columns }
    AnimatedContent(
        targetState = state,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(targetCols / targetRows.toFloat())
            .clearAndSetSemantics { this.contentDescription = summary },
        transitionSpec = { motion.fadeThrough() },
        contentKey = { it.first.size to it.second },
        label = "weave-heatmap",
    ) { (shown, shownColumns) ->
        val cols = shownColumns.coerceAtLeast(1)
        val rows = ceil(shown.size / cols.toFloat()).toInt().coerceAtLeast(1)
        val shades = remember(shown.size) { List(shown.size) { i -> Animatable(heatShade(shown.getOrElse(i) { 0f })) } }
        LaunchedEffect(shown) {
            shown.forEachIndexed { i, v ->
                val anim = shades.getOrNull(i) ?: return@forEachIndexed
                launch { anim.animateTo(heatShade(v), motion.gentle()) }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / cols
            val gap = cell * gapRatio
            val radius = CornerRadius(gap, gap)
            val maxDiag = (rows + cols - 2).coerceAtLeast(1).toFloat()
            val progress = reveal.value.coerceIn(0f, 1f)
            shades.forEachIndexed { i, anim ->
                val col = i % cols
                val row = i / cols
                val x = col * cell
                val y = row * cell
                val offset = if (rows + cols > 2) (col + row) / maxDiag * HEATMAP_WAVE_SPREAD else 0f
                val cellReveal = if (offset <= 0f) progress else ((progress - offset) / (1f - offset)).coerceIn(0f, 1f)
                drawRoundRect(empty, Offset(x + gap / 2, y + gap / 2), Size(cell - gap, cell - gap), radius)
                val shade = anim.value
                if (shade > 0f && cellReveal > 0f) {
                    drawRoundRect(
                        color.copy(alpha = color.alpha * shade * cellReveal),
                        Offset(x + gap / 2, y + gap / 2),
                        Size(cell - gap, cell - gap),
                        radius,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveHeatmapPreview() {
    WeavePreview { WeaveHeatmap(List(28) { (it % 5) / 4f }, columns = 7) }
}
