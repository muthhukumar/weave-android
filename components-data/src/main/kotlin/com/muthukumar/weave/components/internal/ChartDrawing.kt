package com.muthukumar.weave.components.internal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.muthukumar.weave.Weave

/**
 * One chart's draw-in: 0 → 1 once, on gentle. "Already shown" is saveable, so a chart never draws in again after a
 * list scrolls back to it or a screen is restored. Under reduce motion it starts at 1 and never moves.
 */
@Composable
internal fun rememberChartReveal(): Animatable<Float, AnimationVector1D> {
    val motion = Weave.motion
    var shown by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (shown || motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            shown = true
            if (motion.reduced) reveal.snapTo(1f) else reveal.animateTo(1f, motion.gentle())
        }
    }
    return reveal
}

@Composable
internal fun paletteColor(i: Int, given: Color?): Color =
    given ?: Weave.colors.palette.let { p -> if (p.isEmpty()) Weave.colors.accent else p[i % p.size] }

/** Headroom above the highest data point so a line or dot never touches the plot's top edge. */
internal const val CHART_HEADROOM: Float = 0.08f

/** How far a chart has to be drawn in before its end dot starts arriving. */
private const val DOT_ARRIVE_START: Float = 0.8f

/** 0 → 1 as the line reaches the end of the plot; used for the dot's alpha and scale. */
internal fun dotArrival(reveal: Float): Float =
    ((reveal - DOT_ARRIVE_START) / (1f - DOT_ARRIVE_START)).coerceIn(0f, 1f)

/** The lower bound of a chart's vertical range: always includes zero, never degenerate. */
internal fun domainMin(dataMin: Float, dataMax: Float, headroom: Float = 0f): Float {
    if (!dataMin.isFinite() || !dataMax.isFinite() || dataMin > dataMax) return 0f
    val lo = minOf(dataMin, 0f)
    val hi = maxOf(dataMax, 0f)
    if (lo == hi) return 0f
    return if (headroom > 0f && dataMin < 0f) lo - (hi - lo) * headroom else lo
}

/** The upper bound of a chart's vertical range: always includes zero, never degenerate. */
internal fun domainMax(dataMin: Float, dataMax: Float, headroom: Float = 0f): Float {
    if (!dataMin.isFinite() || !dataMax.isFinite() || dataMin > dataMax) return 1f
    val lo = minOf(dataMin, 0f)
    val hi = maxOf(dataMax, 0f)
    if (lo == hi) return 1f
    return if (headroom > 0f && dataMax > 0f) hi + (hi - lo) * headroom else hi
}

/** The y pixel of [value] inside [top]..[bottom] for a [min]..[max] domain. */
internal fun chartY(value: Float, min: Float, max: Float, top: Float, bottom: Float): Float {
    val safe = if (value.isFinite()) value else 0f
    val span = (max - min).takeIf { it > 0f && it.isFinite() } ?: 1f
    return top + (bottom - top) * (1f - (safe - min) / span)
}

/**
 * Builds a monotone cubic (PCHIP) path through [count] values read from [valueAt] into a reused [path].
 * Every segment stays between its two end values, so the curve never overshoots a neighbour or leaves the data range.
 * Slopes at the ends are one-sided; interior slopes are the weighted harmonic mean of the neighbouring slopes, and
 * zero at a local peak or valley. Uniform x spacing over [x0]..[x1].
 */
internal inline fun buildMonotonePath(
    path: Path,
    count: Int,
    x0: Float,
    x1: Float,
    valueAt: (Int) -> Float,
    yOf: (Float) -> Float,
) {
    path.reset()
    if (count <= 0) return
    val startY = yOf(valueAt(0))
    path.moveTo(x0, startY)
    if (count == 1) return
    val h = (x1 - x0) / (count - 1)
    if (h <= 0f) {
        path.lineTo(x1, startY)
        return
    }
    var yA = startY
    var yB = yOf(valueAt(1))
    var deltaPrev = (yB - yA) / h
    var mPrev = deltaPrev
    for (i in 0 until count - 1) {
        val hasNext = i + 2 < count
        val yC = if (hasNext) yOf(valueAt(i + 2)) else yB
        val deltaNext = if (hasNext) (yC - yB) / h else 0f
        val mNext = when {
            !hasNext -> deltaPrev
            deltaPrev == 0f || deltaNext == 0f || deltaPrev * deltaNext <= 0f -> 0f
            else -> 2f * deltaPrev * deltaNext / (deltaPrev + deltaNext)
        }
        val xA = x0 + h * i
        val xB = xA + h
        val third = h / 3f
        path.cubicTo(xA + third, yA + mPrev * third, xB - third, yB + mNext * third, xB, yB)
        yA = yB
        yB = yC
        mPrev = mNext
        deltaPrev = deltaNext
    }
}

/** One cubic segment of [monotoneSegments], for measuring the curve in tests. */
internal data class CubicSegment(
    val x0: Float,
    val y0: Float,
    val c1x: Float,
    val c1y: Float,
    val c2x: Float,
    val c2y: Float,
    val x1: Float,
    val y1: Float,
) {
    /** The curve's y at [t] in 0..1. */
    fun yAt(t: Float): Float {
        val u = 1f - t
        return u * u * u * y0 + 3f * u * u * t * c1y + 3f * u * t * t * c2y + t * t * t * y1
    }

    fun xAt(t: Float): Float {
        val u = 1f - t
        return u * u * u * x0 + 3f * u * u * t * c1x + 3f * u * t * t * c2x + t * t * t * x1
    }
}

/** The monotone cubic segments through [points] (PCHIP, non-uniform x supported), pure so tests can sample it. */
internal fun monotoneSegments(points: List<Offset>): List<CubicSegment> {
    if (points.size < 2) return emptyList()
    val n = points.size
    val h = FloatArray(n - 1) { points[it + 1].x - points[it].x }
    val d = FloatArray(n - 1) { i -> if (h[i] == 0f) 0f else (points[i + 1].y - points[i].y) / h[i] }
    val m = FloatArray(n)
    m[0] = d[0]
    m[n - 1] = d[n - 2]
    for (i in 1 until n - 1) {
        val a = d[i - 1]
        val b = d[i]
        m[i] = if (a == 0f || b == 0f || a * b <= 0f) 0f else {
            val w1 = 2f * h[i] + h[i - 1]
            val w2 = h[i] + 2f * h[i - 1]
            (w1 + w2) / (w1 / a + w2 / b)
        }
    }
    return List(n - 1) { i ->
        val hi = h[i]
        val x0 = points[i].x
        val x1 = points[i + 1].x
        CubicSegment(
            x0 = x0,
            y0 = points[i].y,
            c1x = x0 + hi / 3f,
            c1y = points[i].y + m[i] * hi / 3f,
            c2x = x1 - hi / 3f,
            c2y = points[i + 1].y - m[i + 1] * hi / 3f,
            x1 = x1,
            y1 = points[i + 1].y,
        )
    }
}
