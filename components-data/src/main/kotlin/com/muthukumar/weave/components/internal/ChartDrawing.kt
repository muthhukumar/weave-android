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
/** The line through [values] over the whole width, [min]..[max] over the height, inset by [stroke]. Empty below two points. */
internal fun CacheDrawScope.linePath(values: List<Float>, min: Float, max: Float, stroke: Float): Path {
    val path = Path()
    if (values.size < 2) return path
    val span = (max - min).takeIf { it > 0f } ?: 1f
    values.forEachIndexed { j, v ->
        val x = size.width * j / (values.size - 1)
        val y = stroke + (size.height - 2 * stroke) * (1f - (v - min) / span)
        if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}
