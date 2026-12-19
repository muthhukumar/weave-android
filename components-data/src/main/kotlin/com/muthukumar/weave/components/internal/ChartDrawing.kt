package com.muthukumar.weave.components.internal

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.muthukumar.weave.Weave

/** 0 → 1 once per [key]: charts draw in when they appear and when their data changes. */
@Composable
internal fun drawIn(key: Any): State<Float> {
    val reveal = remember(key) { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(key) { reveal.animateTo(1f, motion.gentle()) }
    return reveal.asState()
}

@Composable
internal fun paletteColor(i: Int, given: Color?): Color =
    given ?: Weave.colors.palette.let { p -> if (p.isEmpty()) Weave.colors.accent else p[i % p.size] }
/**
 * A smooth cubic path through [values] over `0..(size.width - endInset)`, [min]..[max] over the height, inset by [stroke].
 * Control points sit halfway horizontally so the curve stays monotone-feeling with no sharp corners or overshoots.
 * Empty below two points.
 */
internal fun CacheDrawScope.linePath(values: List<Float>, min: Float, max: Float, stroke: Float, endInset: Float = 0f): Path {
    val path = Path()
    if (values.size < 2) return path
    val w = (size.width - endInset).coerceAtLeast(1f)
    val span = (max - min).takeIf { it > 0f } ?: 1f
    fun pointX(j: Int) = w * j / (values.size - 1)
    fun pointY(v: Float) = stroke + (size.height - 2 * stroke) * (1f - (v - min) / span)
    var prevX = pointX(0)
    var prevY = pointY(values[0])
    path.moveTo(prevX, prevY)
    for (j in 1 until values.size) {
        val x = pointX(j)
        val y = pointY(values[j])
        val midX = (prevX + x) / 2f
        path.cubicTo(midX, prevY, midX, y, x, y)
        prevX = x
        prevY = y
    }
    return path
}

/** A closed area under [line] reaching the bottom of the plot, ending at `size.width - endInset`. */
internal fun CacheDrawScope.areaPath(line: Path, endInset: Float = 0f): Path = Path().apply {
    addPath(line)
    lineTo((size.width - endInset).coerceAtLeast(0f), size.height)
    lineTo(0f, size.height)
    close()
}

/** Y coordinate of the last point in [values], inset by [stroke], for drawing an endpoint dot. */
internal fun CacheDrawScope.endY(values: List<Float>, min: Float, max: Float, stroke: Float): Float {
    if (values.isEmpty()) return size.height
    val span = (max - min).takeIf { it > 0f } ?: 1f
    return stroke + (size.height - 2 * stroke) * (1f - (values.last() - min) / span)
}
