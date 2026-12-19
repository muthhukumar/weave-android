package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.areaPath
import com.muthukumar.weave.components.internal.drawIn
import com.muthukumar.weave.components.internal.endY
import com.muthukumar.weave.components.internal.linePath
import com.muthukumar.weave.components.internal.paletteColor

/** One line of a [WeaveLineChart]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSeries(val label: String, val values: List<Float>, val color: Color? = null)
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(entries: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveForEach(entries, key = { it.first }) { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = color) {}
                WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}
/**
 * A line chart for one or more series over the same steps, on a dashed grid and baseline, with a legend. Smooth
 * lines with a soft wash and an end dot draw in from the left; a new data set fades through.
 *
 * @param series the lines.
 * @param modifier applied to the chart; it fills the width.
 * @param height the plot height.
 * @param legend false hides the legend (one obvious series).
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveLineChart(series: List<WeaveSeries>, modifier: Modifier = Modifier, height: Dp = Weave.space.space18 * 2, legend: Boolean = true) {
    val motion = Weave.motion
    val colors = series.mapIndexed { i, s -> paletteColor(i, s.color) }
    val grid = Weave.colors.chartGrid
    val axis = Weave.colors.chartAxis
    val washAlpha = Weave.opacity.tileGround
    val axisAlpha = Weave.opacity.dimmed
    val haloColor = Weave.colors.surface
    AnimatedContent(series, modifier, transitionSpec = { motion.fadeThrough() }, label = "weave-linechart") { data ->
        val reveal = drawIn(data)
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .semantics { contentDescription = "Line chart: " + data.joinToString { it.label } }
                    .drawWithCache {
                        // Laid out once per size and data set; drawing in only moves the clip.
                        val all = data.flatMap { it.values }
                        val max = all.maxOrNull() ?: 1f
                        val min = (all.minOrNull() ?: 0f).coerceAtMost(0f)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(size.height / 36f, size.height / 36f))
                        val stroke = (size.height / 64f).coerceAtLeast(2f)
                        val line = Stroke(stroke * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val dotR = stroke * 2.1f
                        val haloR = dotR + stroke * 0.7f
                        val paths = data.map { linePath(it.values, min, max, haloR, endInset = haloR) }
                        val areas = paths.map { areaPath(it, endInset = haloR) }
                        val washes = data.indices.map { i ->
                            val c = colors.getOrElse(i) { Color.Unspecified }
                            Brush.verticalGradient(listOf(c.copy(alpha = c.alpha * washAlpha), c.copy(alpha = 0f)))
                        }
                        val dotsY = data.map { endY(it.values, min, max, haloR) }
                        val dotX = (size.width - haloR).coerceAtLeast(0f)
                        onDrawBehind {
                            for (k in 0..2) {
                                val y = size.height * k / 3f
                                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                            }
                            drawLine(axis.copy(alpha = axis.alpha * axisAlpha), Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1f)
                            val right = size.width * reveal.value
                            clipRect(right = right) {
                                for (i in paths.indices) {
                                    drawPath(areas[i], brush = washes[i])
                                    drawPath(paths[i], colors.getOrElse(i) { Color.Unspecified }, style = line)
                                }
                            }
                            if (reveal.value >= 0.99f) {
                                for (i in data.indices) {
                                    if (data[i].values.isNotEmpty()) {
                                        val c = colors.getOrElse(i) { Color.Unspecified }
                                        drawCircle(haloColor, haloR, Offset(dotX, dotsY[i]))
                                        drawCircle(c, dotR, Offset(dotX, dotsY[i]))
                                    }
                                }
                            }
                        }
                    },
            )
            WeaveVisible(data.map { it.label }.zip(colors).takeIf { legend }) { Legend(it) }
        }
    }
}

@Preview
@Composable
private fun WeaveLineChartPreview() {
    WeavePreview { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f)))) }
}
