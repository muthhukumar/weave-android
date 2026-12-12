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
    // A theme or mode switch shown another way (WeaveTheme(animateColors = false)): every colour jumps with it.
    val epoch = LocalWeaveColorEpoch.current
    val motion = remember { ColorMotion(target, epoch) }
    val jump = motion.epoch !== epoch
    if (jump) SideEffect { motion.epoch = epoch }
    if (LocalWeaveColorDriven.current || jump) {
        motion.followed = target
        return rememberUpdatedState(target)
    }
    motion.resumeFromFollowed()
    // Most colours never change while they are on screen: no coroutine until the first change.
    if (target != motion.resting) motion.moved = true
    if (motion.moved) {
        val anim = motion.anim
        val spec = Weave.motion.color<Color>()
        LaunchedEffect(anim, target, spec) {
            val from = anim.value
            if (from == target) return@LaunchedEffect
            // Entering from nothing: start from the target itself, invisible.
            if (from.alpha == 0f && target.alpha > 0f) anim.snapTo(target.copy(alpha = 0f))
            // Leaving to nothing: end as the current colour, invisible.
            val to = if (target.alpha == 0f) anim.value.copy(alpha = 0f) else target
            anim.animateTo(to, spec)
            if (target.alpha == 0f) anim.snapTo(target)
        }
    }
    return motion.anim.asState()
}

/** What [animateWeaveColor] keeps between compositions. Plain fields: only the [anim] value is observed. */
private class ColorMotion(initial: Color, var epoch: Any?) {
    var anim = animatable(initial)
        private set

    /** The colour [anim] was created at; while the target equals it nothing has to run. */
    var resting = initial
        private set
    var moved = false

    /** The last colour shown while something else drove it; the animation picks up from there. */
    var followed: Color? = null

    fun resumeFromFollowed() {
        val from = followed ?: return
        followed = null
        anim = animatable(from)
        resting = from
        moved = false
    }

    private fun animatable(color: Color) = Animatable(color, Color.VectorConverter(color.colorSpace))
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
