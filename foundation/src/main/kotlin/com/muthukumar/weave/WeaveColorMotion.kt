package com.muthukumar.weave

import androidx.compose.animation.VectorConverter
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * A colour that follows [target] with `Weave.motion.color()`, the only colour spec.
 *
 * Fading to or from a transparent colour changes alpha only: the colour fades out as itself at alpha 0 and
 * fades in from the target at alpha 0. It never passes through black (`Color.Transparent` is black at
 * alpha 0), so selections and borders never flash a muddy grey.
 *
 * [WeaveSurface] already animates its ground, border and content colour with it; call this only for colours
 * a component draws itself (a `Canvas` mark, a switch thumb). Inside [LocalWeaveColorDriven] it follows the
 * target exactly.
 */
@Composable
public fun animateWeaveColor(target: Color): State<Color> {
    val spec = Weave.motion.color<Color>()
    val driven = LocalWeaveColorDriven.current
    val anim = remember { Animatable(target, Color.VectorConverter(target.colorSpace)) }
    // A theme or mode switch shown another way (WeaveTheme(animateColors = false)): every colour jumps with it.
    val epoch = LocalWeaveColorEpoch.current
    val seen = remember { arrayOf(epoch) }
    val jump = seen[0] !== epoch
    SideEffect { seen[0] = epoch }
    LaunchedEffect(target, spec, driven, epoch) {
        if (driven || jump) {
            anim.snapTo(target)
            return@LaunchedEffect
        }
        val from = anim.value
        if (from == target) return@LaunchedEffect
        // Entering from nothing: start from the target itself, invisible.
        if (from.alpha == 0f && target.alpha > 0f) anim.snapTo(target.copy(alpha = 0f))
        // Leaving to nothing: end as the current colour, invisible.
        val to = if (target.alpha == 0f) anim.value.copy(alpha = 0f) else target
        anim.animateTo(to, spec)
        if (target.alpha == 0f) anim.snapTo(target)
    }
    return if (driven || jump) rememberUpdatedState(target) else anim.asState()
}

/**
 * True inside content whose colours are already animated frame by frame: by a [WeaveSelection], or by the
 * theme's own cross-fade. [animateWeaveColor] (and so text, icons and surfaces) then follows its target exactly
 * instead of animating it a second time, which would lag and blur the hand-over.
 */
public val LocalWeaveColorDriven: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/** [a] → [b] by [fraction], with the same alpha-0 rule as [animateWeaveColor]. */
internal fun lerpWeaveColor(a: Color, b: Color, fraction: Float): Color {
    val from = if (a.alpha == 0f) b.copy(alpha = 0f) else a
    val to = if (b.alpha == 0f) from.copy(alpha = 0f) else b
    return androidx.compose.ui.graphics.lerp(from, to, fraction.coerceIn(0f, 1f))
}

/**
 * Changes when [WeaveTheme] switches theme or mode with `animateColors = false`; [animateWeaveColor] snaps
 * to its target in that frame instead of easing, so the whole UI shows the new colours at once.
 */
internal val LocalWeaveColorEpoch: ProvidableCompositionLocal<Any?> = staticCompositionLocalOf { null }
