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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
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
import com.muthukumar.weave.components.internal.drawIn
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
 * A line chart for one or more series over the same steps, on a dashed grid, with a legend. Lines draw
 * in from the left; a new data set fades through.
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
    val grid = Weave.colors.divider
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
                        val dash = PathEffect.dashPathEffect(floatArrayOf(size.height / 40f, size.height / 40f))
                        val stroke = size.height / 70f
                        val line = Stroke(stroke * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val paths = data.map { linePath(it.values, min, max, stroke) }
                        onDrawBehind {
                            for (k in 0..3) {
                                val y = size.height * k / 3f
                                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                            }
                            clipRect(right = size.width * reveal.value) {
                                for (i in paths.indices) drawPath(paths[i], colors.getOrElse(i) { Color.Unspecified }, style = line)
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
