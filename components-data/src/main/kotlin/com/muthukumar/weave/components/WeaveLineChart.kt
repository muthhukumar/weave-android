package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.CHART_HEADROOM
import com.muthukumar.weave.components.internal.buildMonotonePath
import com.muthukumar.weave.components.internal.domainMax
import com.muthukumar.weave.components.internal.domainMin
import com.muthukumar.weave.components.internal.ChartValues
import com.muthukumar.weave.components.internal.chartY
import com.muthukumar.weave.components.internal.dotArrival
import com.muthukumar.weave.components.internal.lineChartSummary
import com.muthukumar.weave.components.internal.paletteColor
import com.muthukumar.weave.components.internal.rememberChartReveal

/** One line of a [WeaveLineChart]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSeries(val label: String, val values: List<Float>, val color: Color? = null)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(entries: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveForEach(entries.withIndex().toList(), key = { it.index }) { (_, entry) ->
            val (label, color) = entry
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = color) {}
                WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}

private fun seriesShape(series: List<WeaveSeries>): List<Pair<String, Int>> =
    series.map { it.label to it.values.size }

/**
 * A line chart for one or more series over the same steps, on a solid hairline grid and baseline, with a legend.
 * Smooth monotone lines with round caps draw in once from the left, a soft wash appears only for a single series,
 * and the end dot fades and scales in as the line arrives. New data with the same series labels and point count
 * morphs from the values on screen; any other new data fades through without a draw-in. Empty and flat data never
 * divide by zero, and the zero baseline is drawn wherever zero falls, also with negative values.
 *
 * @param series the lines.
 * @param modifier applied to the chart; it fills the width.
 * @param height the plot height.
 * @param legend false hides the legend (one obvious series).
 * @param contentDescription what a screen reader says instead of the generated summary; null uses the summary.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Monotone curve on the chart line stroke; solid hairline grid and zero baseline; wash only for one series; " +
        "saveable one-time draw-in and same-shape morph; end dot fades and scales in; adds contentDescription",
)
@Composable
public fun WeaveLineChart(
    series: List<WeaveSeries>,
    modifier: Modifier = Modifier,
    height: Dp = Weave.space.space18 * 2,
    legend: Boolean = true,
    contentDescription: String? = null,
) {
    val motion = Weave.motion
    val summary = contentDescription ?: remember(series) { lineChartSummary(series) }
    val reveal = rememberChartReveal()
    val grid = Weave.colors.chartGrid
    val axis = Weave.colors.chartAxis
    val haloColor = Weave.colors.surface
    val washAlpha = Weave.opacity.tileGround
    val chartLine = Weave.stroke.chartLine
    val hairline = Weave.stroke.hairline
    val density = LocalDensity.current
    val strokePx = with(density) { chartLine.toPx() }
    val lineStroke = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val dotR = strokePx * 2.1f
    val haloR = dotR + strokePx * 0.7f
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = summary },
    ) {
        AnimatedContent(
            targetState = series,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = { motion.fadeThrough() },
            contentKey = { seriesShape(it) },
            label = "weave-linechart",
        ) { shown ->
            val shownColors = shown.mapIndexed { i, s -> paletteColor(i, s.color) }
            val shape = remember(shown) { seriesShape(shown) }
            val target = shown.flatMap { s -> s.values.map { if (it.isFinite()) it else 0f } }
            val values = remember(shape) { ChartValues(target) }
            LaunchedEffect(target) { values.moveTo(target, motion.gentle()) }
            val counts = remember(shape) { IntArray(shown.size) { shown[it].values.size } }
            val offsets = remember(shape) {
                IntArray(shown.size).also { out ->
                    var at = 0
                    for (s in shown.indices) {
                        out[s] = at
                        at += shown[s].values.size
                    }
                }
            }
            val linePaths = remember(shape) { List(shown.size) { Path() } }
            val areaPath = remember(shape) { Path() }
            val washes = remember(shownColors, washAlpha) {
                shownColors.map { c ->
                    Brush.verticalGradient(listOf(c.copy(alpha = c.alpha * washAlpha), c.copy(alpha = 0f)))
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Canvas(Modifier.fillMaxWidth().height(height)) {
                    var dMin = Float.POSITIVE_INFINITY
                    var dMax = Float.NEGATIVE_INFINITY
                    var any = false
                    for (i in 0 until values.size) {
                        val v = values.valueAt(i)
                        if (v.isFinite()) {
                            any = true
                            if (v < dMin) dMin = v
                            if (v > dMax) dMax = v
                        }
                    }
                    val dLo = domainMin(if (any) dMin else 0f, if (any) dMax else 0f, CHART_HEADROOM)
                    val dHi = domainMax(if (any) dMin else 0f, if (any) dMax else 0f, CHART_HEADROOM)
                    val r = reveal.value
                    val top = haloR
                    val bottom = (size.height - haloR).coerceAtLeast(top)
                    val x0 = strokePx / 2f
                    val xEnd = (size.width - haloR).coerceAtLeast(x0)
                    val singleX = (x0 + xEnd) / 2f
                    val gridPx = hairline.toPx()
                    for (k in 0..2) {
                        val y = top + (bottom - top) * k / 3f
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = gridPx)
                    }
                    val zeroY = chartY(0f, dLo, dHi, top, bottom)
                    drawLine(axis, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = gridPx)
                    clipRect(right = size.width * r) {
                        for (s in counts.indices) {
                            val count = counts[s]
                            if (count == 0) continue
                            val offset = offsets[s]
                            val path = linePaths[s]
                            val lastX: Float
                            if (count == 1) {
                                path.reset()
                                lastX = singleX
                                path.moveTo(lastX, chartY(values.valueAt(offset), dLo, dHi, top, bottom))
                            } else {
                                lastX = xEnd
                                buildMonotonePath(path, count, x0, xEnd, { p -> values.valueAt(offset + p) }, { v -> chartY(v, dLo, dHi, top, bottom) })
                            }
                            if (counts.size == 1) {
                                areaPath.reset()
                                areaPath.addPath(path)
                                areaPath.lineTo(lastX, zeroY)
                                areaPath.lineTo(if (count == 1) lastX else x0, zeroY)
                                areaPath.close()
                                washes.getOrNull(s)?.let { drawPath(areaPath, brush = it) }
                            }
                            shownColors.getOrNull(s)?.let { drawPath(path, it, style = lineStroke) }
                        }
                    }
                    val progress = dotArrival(r)
                    if (progress > 0f) {
                        val eased = progress * progress * (3f - 2f * progress)
                        val scale = 0.4f + 0.6f * eased
                        for (s in counts.indices) {
                            val count = counts[s]
                            if (count <= 0) continue
                            val color = shownColors.getOrNull(s) ?: continue
                            val x = if (count == 1) singleX else xEnd
                            val y = chartY(values.valueAt(offsets[s] + count - 1), dLo, dHi, top, bottom)
                            drawCircle(haloColor.copy(alpha = haloColor.alpha * eased), haloR * scale, Offset(x, y))
                            drawCircle(color.copy(alpha = color.alpha * eased), dotR * scale, Offset(x, y))
                        }
                    }
                }
                WeaveVisible(if (legend) shown.mapIndexed { i, s -> s.label to shownColors.getOrElse(i) { Color.Unspecified } } else null) {
                    Legend(it)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveLineChartPreview() {
    WeavePreview { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f)))) }
}
