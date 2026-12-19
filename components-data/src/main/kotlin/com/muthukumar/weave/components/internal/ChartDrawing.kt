package com.muthukumar.weave.components.internal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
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

/**
 * The values a chart draws: the values on screen and the new values, with one progress on gentle. Nothing runs
 * when new data equals the target; an interrupted change starts from the values on screen. Read [valueAt] in draw
 * only, and allocate only when the shape changes (charts remember one instance per shape).
 */
internal class ChartValues(initial: List<Float>) {
    private val from = FloatArray(initial.size) { safe(initial[it]) }
    private val to = FloatArray(initial.size) { safe(initial[it]) }
    private val progress = Animatable(1f)

    /** The number of values the chart draws. */
    val size: Int get() = to.size

    /** The value on screen at [index], read while drawing. */
    fun valueAt(index: Int): Float {
        if (index !in from.indices) return 0f
        val t = progress.value.coerceIn(0f, 1f)
        return if (t >= 1f) to[index] else from[index] + (to[index] - from[index]) * t
    }

    /** Moves from the values on screen to [next] with one progress; does nothing if they already match. */
    suspend fun moveTo(next: List<Float>, spec: FiniteAnimationSpec<Float>) {
        if (next.size != to.size) return
        var same = true
        for (i in to.indices) {
            if (safe(next[i]) != to[i]) {
                same = false
                break
            }
        }
        if (same && progress.value >= 1f) return
        val t = progress.value.coerceIn(0f, 1f)
        for (i in from.indices) {
            from[i] = if (t >= 1f) to[i] else from[i] + (to[i] - from[i]) * t
        }
        if (!same) {
            for (i in to.indices) to[i] = safe(next[i])
        }
        progress.snapTo(0f)
        progress.animateTo(1f, spec)
    }

    private fun safe(v: Float): Float = if (v.isFinite()) v else 0f
}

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
 * Walks a monotone cubic (PCHIP) through points 0..[count]-1, calling [emit] for each segment with its two control
 * points. Every segment stays between its two end values, so the curve never overshoots a neighbour; interior
 * tangents are the weighted harmonic mean of neighbouring slopes and zero at a local peak or valley; the slope is
 * continuous at every inner point. One implementation is shared by the drawing path and the tests.
 */
internal inline fun forEachMonotoneSegment(
    count: Int,
    crossinline xAt: (Int) -> Float,
    crossinline yAt: (Int) -> Float,
    crossinline emit: (x0: Float, y0: Float, c1x: Float, c1y: Float, c2x: Float, c2y: Float, x1: Float, y1: Float) -> Unit,
) {
    if (count < 2) return
    var xI = xAt(0)
    var yI = yAt(0)
    var xJ = xAt(1)
    var yJ = yAt(1)
    var hI = xJ - xI
    var deltaI = if (hI > 0f) (yJ - yI) / hI else 0f
    var mI = deltaI
    for (i in 0 until count - 1) {
        val hasNext = i + 2 < count
        var mJ: Float
        var xK = xJ
        var yK = yJ
        var hJ = 0f
        var deltaJ = 0f
        if (!hasNext) {
            mJ = deltaI
        } else {
            xK = xAt(i + 2)
            yK = yAt(i + 2)
            hJ = xK - xJ
            deltaJ = if (hJ > 0f) (yK - yJ) / hJ else 0f
            mJ = if (hI <= 0f || hJ <= 0f || deltaI == 0f || deltaJ == 0f || deltaI * deltaJ <= 0f) {
                0f
            } else {
                val w1 = 2f * hJ + hI
                val w2 = hJ + 2f * hI
                (w1 + w2) / (w1 / deltaI + w2 / deltaJ)
            }
        }
        val third = hI / 3f
        emit(xI, yI, xI + third, yI + mI * third, xJ - third, yJ - mJ * third, xJ, yJ)
        if (hasNext) {
            xI = xJ
            yI = yJ
            xJ = xK
            yJ = yK
            hI = hJ
            deltaI = deltaJ
            mI = mJ
        }
    }
}

/** Builds a monotone cubic path through [count] values into a reused [path], with uniform x over [x0]..[x1]. */
internal inline fun buildMonotonePath(
    path: Path,
    count: Int,
    x0: Float,
    x1: Float,
    crossinline valueAt: (Int) -> Float,
    crossinline yOf: (Float) -> Float,
) {
    path.reset()
    if (count <= 0) return
    val xAt: (Int) -> Float = { i -> if (count <= 1) x0 else x0 + (x1 - x0) * i / (count - 1) }
    val yAt: (Int) -> Float = { i -> yOf(valueAt(i)) }
    path.moveTo(xAt(0), yAt(0))
    if (count <= 1) return
    forEachMonotoneSegment(count, xAt, yAt) { _, _, c1x, c1y, c2x, c2y, x1p, y1p ->
        path.cubicTo(c1x, c1y, c2x, c2y, x1p, y1p)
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

/** Samples [forEachMonotoneSegment] for a test: the same implementation the charts draw with. */
internal fun monotoneSegments(points: List<Offset>): List<CubicSegment> {
    val out = ArrayList<CubicSegment>(maxOf(0, points.size - 1))
    forEachMonotoneSegment(points.size, { points[it].x }, { points[it].y }) { x0, y0, c1x, c1y, c2x, c2y, x1, y1 ->
        out += CubicSegment(x0, y0, c1x, c1y, c2x, c2y, x1, y1)
    }
    return out
}
