package com.muthukumar.weave.components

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveTrackColor
import kotlinx.coroutines.launch

/**
 * A bar chart: one bar per value with a label under it. Bars grow smoothly from the baseline and morph
 * directly to new values when the count stays the same.
 *
 * @param values the bar values.
 * @param labels a short label per bar ("M", "T", …).
 * @param modifier applied to the chart.
 * @param height the plot height.
 * @param color the bar colour.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = Weave.space.space18 * 2,
    color: Color = Weave.colors.accent,
) {
    val motion = Weave.motion
    val max = (values.maxOrNull() ?: 1f).takeIf { it > 0f } ?: 1f
    val targets = values.map { (it / max).coerceIn(0f, 1f) }
    val bars = remember(values.size) { List(values.size) { Animatable(0f) } }
    LaunchedEffect(values) {
        targets.forEachIndexed { i, target ->
            launch { bars[i].animateTo(target, motion.gentle()) }
        }
    }
    val track = weaveTrackColor()
    val axis = Weave.colors.chartAxis
    val trackAlpha = Weave.opacity.dimmed
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val slot = size.width / values.size.coerceAtLeast(1)
            val bar = slot * Weave.metrics.chartBarWidth
            val corner = bar * Weave.metrics.chartBarCorner
            val r = CornerRadius(corner, corner)
            val base = size.height
            drawLine(axis.copy(alpha = axis.alpha * trackAlpha), Offset(0f, base), Offset(size.width, base), strokeWidth = 1f)
            bars.forEachIndexed { i, anim ->
                val x = i * slot + (slot - bar) / 2
                drawRoundRect(track.copy(alpha = track.alpha * trackAlpha), Offset(x, 0f), Size(bar, base), r)
                val h = base * anim.value.coerceIn(0f, 1f)
                if (h > 0f) drawRoundRect(color, Offset(x, base - h), Size(bar, h), r)
            }
        }
        // The bars run from left to right in every language, and each label stays under its own bar.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            WeaveEqualWidthRow(Modifier.fillMaxWidth()) {
                WeaveForEach(labels.withIndex().toList(), key = { it.index }) { (_, label) ->
                    WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveBarChartPreview() {
    WeavePreview { WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F")) }
}
