package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.barChartSummary
import com.muthukumar.weave.components.internal.domainMax
import com.muthukumar.weave.components.internal.domainMin
import com.muthukumar.weave.components.internal.chartY
import com.muthukumar.weave.components.internal.labelStep
import com.muthukumar.weave.components.internal.rememberChartReveal
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A bar chart: one bar per value with a label under it. Bars grow together from the zero baseline on a solid
 * hairline grid and baseline, with rounded top corners and a cap on their width, and morph to new values when the
 * bar count stays the same. Labels that do not fit are skipped (every second or third) instead of being cut off;
 * a different bar count fades through without a draw-in, and a restored chart never draws in again.
 *
 * @param values the bar values.
 * @param labels a short label per bar ("M", "T", …).
 * @param modifier applied to the chart.
 * @param height the plot height.
 * @param color the bar colour.
 * @param contentDescription what a screen reader says instead of the generated summary; null uses the summary.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Rounds only the top corners with a bar width cap; removes the track; solid hairline grid and zero baseline; " +
        "skips labels that do not fit; saveable one-time entrance and same-count morph; adds contentDescription",
)
@Composable
public fun WeaveBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = Weave.space.space18 * 2,
    color: Color = Weave.colors.accent,
    contentDescription: String? = null,
) {
    val motion = Weave.motion
    val summary = contentDescription ?: remember(values, labels) { barChartSummary(values, labels) }
    val reveal = rememberChartReveal()
    val grid = Weave.colors.chartGrid
    val axis = Weave.colors.chartAxis
    val hairline = Weave.stroke.hairline
    val maxBar = Weave.space.space8
    val barRatio = Weave.metrics.chartBarWidth
    val cornerRatio = Weave.metrics.chartBarCorner
    val caption = Weave.type.caption
    val labelColor = Weave.colors.textSecondary
    val gap = Weave.space.space1
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = summary },
    ) {
        AnimatedContent(
            targetState = values,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = { motion.fadeThrough() },
            contentKey = { it.size },
            label = "weave-barchart",
        ) { shown ->
            val anims = remember(shown.size) {
                List(shown.size) { i -> Animatable(shown.getOrElse(i) { 0f }.let { if (it.isFinite()) it else 0f }) }
            }
            LaunchedEffect(shown) {
                shown.forEachIndexed { i, v ->
                    val anim = anims.getOrNull(i) ?: return@forEachIndexed
                    launch { anim.animateTo(if (v.isFinite()) v else 0f, motion.gentle()) }
                }
            }
            val shownLabels = remember(shown.size, labels) { List(shown.size) { i -> labels.getOrNull(i).orEmpty() } }
            val barPath = remember { Path() }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    Canvas(Modifier.fillMaxWidth().height(height)) {
                        val gridPx = hairline.toPx()
                        val top = gridPx / 2f
                        val bottom = (size.height - gridPx / 2f).coerceAtLeast(top)
                        var dMin = Float.POSITIVE_INFINITY
                        var dMax = Float.NEGATIVE_INFINITY
                        var any = false
                        for (anim in anims) {
                            val v = anim.value
                            if (v.isFinite()) {
                                any = true
                                if (v < dMin) dMin = v
                                if (v > dMax) dMax = v
                            }
                        }
                        val dLo = domainMin(if (any) dMin else 0f, if (any) dMax else 0f)
                        val dHi = domainMax(if (any) dMin else 0f, if (any) dMax else 0f)
                        for (k in 0..2) {
                            val y = top + (bottom - top) * k / 3f
                            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = gridPx)
                        }
                        val zeroY = chartY(0f, dLo, dHi, top, bottom)
                        drawLine(axis, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = gridPx)
                        val n = anims.size
                        if (n == 0) return@Canvas
                        val slot = size.width / n
                        val bar = minOf(slot * barRatio, maxBar.toPx()).coerceAtLeast(0f)
                        if (bar <= 0f) return@Canvas
                        val maxCorner = bar * cornerRatio
                        val r = reveal.value.coerceIn(0f, 1f)
                        anims.forEachIndexed { i, anim ->
                            val v = anim.value
                            if (!v.isFinite() || v == 0f) return@forEachIndexed
                            val yValue = chartY(v, dLo, dHi, top, bottom)
                            val yNow = zeroY + (yValue - zeroY) * r
                            val barTop = minOf(zeroY, yNow)
                            val barBottom = maxOf(zeroY, yNow)
                            val h = barBottom - barTop
                            if (h <= 0.01f) return@forEachIndexed
                            val x = i * slot + (slot - bar) / 2f
                            val radius = minOf(maxCorner, bar / 2f, h / 2f)
                            barPath.reset()
                            if (v >= 0f) {
                                barPath.moveTo(x, barBottom)
                                barPath.lineTo(x, barTop + radius)
                                barPath.quadraticTo(x, barTop, x + radius, barTop)
                                barPath.lineTo(x + bar - radius, barTop)
                                barPath.quadraticTo(x + bar, barTop, x + bar, barTop + radius)
                                barPath.lineTo(x + bar, barBottom)
                                barPath.close()
                            } else {
                                barPath.moveTo(x, barTop)
                                barPath.lineTo(x + bar, barTop)
                                barPath.lineTo(x + bar, barBottom - radius)
                                barPath.quadraticTo(x + bar, barBottom, x + bar - radius, barBottom)
                                barPath.lineTo(x + radius, barBottom)
                                barPath.quadraticTo(x, barBottom, x, barBottom - radius)
                                barPath.close()
                            }
                            drawPath(barPath, color)
                        }
                    }
                    BarLabels(shownLabels, gap, labelColor, caption, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun BarLabels(labels: List<String>, gap: Dp, color: Color, style: TextStyle, modifier: Modifier) {
    Layout(
        modifier = modifier,
        content = {
            labels.forEach { label ->
                WeaveText(label, style = style, color = color, textAlign = TextAlign.Center, maxLines = 1)
            }
        },
    ) { measurables, constraints ->
        val rowWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        if (measurables.isEmpty() || rowWidth <= 0) {
            return@Layout layout(rowWidth, 0) {}
        }
        val placeables = measurables.map { m -> m.measure(Constraints(minWidth = 0, maxWidth = rowWidth, minHeight = 0)) }
        val widths = placeables.map { it.width.toFloat() }
        val slot = rowWidth.toFloat() / placeables.size
        val gapPx = gap.toPx()
        val step = labelStep(widths, slot, gapPx)
        var rowHeight = 0
        var read = 0
        while (read < placeables.size) {
            if (placeables[read].height > rowHeight) rowHeight = placeables[read].height
            read += step
        }
        layout(rowWidth, rowHeight) {
            var at = 0
            while (at < placeables.size) {
                val placeable = placeables[at]
                val center = (at + 0.5f) * slot
                val maxX = (rowWidth - placeable.width).coerceAtLeast(0)
                val x = (center - placeable.width / 2f).roundToInt().coerceIn(0, maxX)
                placeable.place(x, 0)
                at += step
            }
        }
    }
}

@Preview
@Composable
private fun WeaveBarChartPreview() {
    WeavePreview { WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F")) }
}
