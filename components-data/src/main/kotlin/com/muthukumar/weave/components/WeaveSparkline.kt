package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.buildMonotonePath
import com.muthukumar.weave.components.internal.chartY
import com.muthukumar.weave.components.internal.dotArrival
import com.muthukumar.weave.components.internal.rememberChartReveal
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.launch

/**
 * A tiny trend line with no axes, for rows and stat tiles. Draws in once from the left with a smooth monotone curve
 * and soft wash, in the chart line's dp width. Equal values sit in the middle of the box rather than on its bottom
 * edge. New data with the same point count morphs from the values on screen; a different count fades through without
 * a draw-in. By default it is decorative and hidden from screen readers; pass [contentDescription] when it stands
 * alone.
 *
 * @param values the points.
 * @param modifier applied to the line; give it a size (defaults to a small inline size).
 * @param color the line colour.
 * @param contentDescription what a screen reader says for the sparkline; null hides it as decoration.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Equal values draw in the middle; chart line dp width; saveable one-time draw-in and same-count morph; " +
        "decorative unless contentDescription is given",
)
@Composable
public fun WeaveSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
    contentDescription: String? = null,
) {
    val motion = Weave.motion
    val reveal = rememberChartReveal()
    val description = contentDescription
    val semantics = if (description.isNullOrBlank()) Modifier.weaveHidden() else
        Modifier.clearAndSetSemantics { this.contentDescription = description }
    val washAlpha = Weave.opacity.tileGround
    val brush = remember(color, washAlpha) {
        Brush.verticalGradient(listOf(color.copy(alpha = color.alpha * washAlpha), color.copy(alpha = 0f)))
    }
    val chartLine = Weave.stroke.chartLine
    val strokePx = with(LocalDensity.current) { chartLine.toPx() }
    val dotR = strokePx * 1.4f
    val lineStroke = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    Box(modifier.defaultMinSize(Weave.space.space18, Weave.space.space6).then(semantics)) {
        AnimatedContent(
            targetState = values,
            modifier = Modifier.matchParentSize(),
            transitionSpec = { motion.fadeThrough() },
            contentKey = { it.size },
            contentAlignment = Alignment.Center,
            label = "weave-sparkline",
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
            val line = remember(anims) { Path() }
            val area = remember(anims) { Path() }
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val count = anims.size
                    if (count == 0) return@drawBehind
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
                    if (!any) return@drawBehind
                    val flat = dMax == dMin
                    val lo = if (flat) dMin - 1f else dMin
                    val hi = if (flat) dMax + 1f else dMax
                    val top = dotR
                    val bottom = (size.height - dotR).coerceAtLeast(top)
                    val x0 = strokePx / 2f
                    val xEnd = (size.width - dotR).coerceAtLeast(x0)
                    val singleX = (x0 + xEnd) / 2f
                    val lastX: Float
                    if (count == 1) {
                        lastX = singleX
                        line.reset()
                        line.moveTo(singleX, chartY(anims[0].value, lo, hi, top, bottom))
                    } else {
                        lastX = xEnd
                        buildMonotonePath(line, count, x0, xEnd, { p -> anims[p].value }, { v -> chartY(v, lo, hi, top, bottom) })
                    }
                    area.reset()
                    area.addPath(line)
                    area.lineTo(lastX, size.height)
                    area.lineTo(if (count == 1) lastX else x0, size.height)
                    area.close()
                    val r = reveal.value
                    clipRect(right = size.width * r) {
                        drawPath(area, brush = brush)
                        drawPath(line, color, style = lineStroke)
                    }
                    val progress = dotArrival(r)
                    if (progress > 0f) {
                        val eased = progress * progress * (3f - 2f * progress)
                        val scale = 0.4f + 0.6f * eased
                        val x = lastX
                        val y = chartY(anims.last().value, lo, hi, top, bottom)
                        drawCircle(color.copy(alpha = color.alpha * eased), dotR * scale, Offset(x, y))
                    }
                },
            )
        }
    }
}

@Preview
@Composable
private fun WeaveSparklinePreview() {
    WeavePreview { WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f)) }
}
