package com.muthukumar.weave

import androidx.compose.animation.VectorConverter
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * A colour that follows [target] with `Weave.motion.color()`, the only colour spec.
 *
 * Fading to or from a transparent colour changes alpha only: the colour fades out as itself at alpha 0 and
 * fades in from the target at alpha 0. It never passes through black (`Color.Transparent` is black at
 * alpha 0), so selections and borders never flash a muddy grey.
 *
 * [WeaveSurface] already animates its ground, border and content colour with it; call this only for colours
 * a component draws itself (a `Canvas` mark, a switch thumb).
 */
@Composable
public fun animateWeaveColor(target: Color): State<Color> {
    val spec = Weave.motion.color<Color>()
    val anim = remember { Animatable(target, Color.VectorConverter(target.colorSpace)) }
    LaunchedEffect(target, spec) {
        val from = anim.value
        if (from == target) return@LaunchedEffect
        // Entering from nothing: start from the target itself, invisible.
        if (from.alpha == 0f && target.alpha > 0f) anim.snapTo(target.copy(alpha = 0f))
        // Leaving to nothing: end as the current colour, invisible.
        val to = if (target.alpha == 0f) anim.value.copy(alpha = 0f) else target
        anim.animateTo(to, spec)
        if (target.alpha == 0f) anim.snapTo(target)
    }
    return anim.asState()
}

/** [a] → [b] by [fraction], with the same alpha-0 rule as [animateWeaveColor]. */
internal fun lerpWeaveColor(a: Color, b: Color, fraction: Float): Color {
    val from = if (a.alpha == 0f) b.copy(alpha = 0f) else a
    val to = if (b.alpha == 0f) from.copy(alpha = 0f) else b
    return androidx.compose.ui.graphics.lerp(from, to, fraction.coerceIn(0f, 1f))
}
