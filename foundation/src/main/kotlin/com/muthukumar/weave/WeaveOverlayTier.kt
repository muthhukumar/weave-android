package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp

/** True inside a [WeaveOverlayTier]: an overlay opened from an overlay does not climb another tier. */
private val LocalWeaveOverlayRaised = staticCompositionLocalOf { false }

/**
 * Climbing a tier for an overlay's content: in dark modes a sheet, full-screen sheet or drawer reads one tone lighter
 * than the page behind it, so [WeaveColors.background] is `sheetGround`, [WeaveColors.surface] is `surfaceRaised`,
 * `surfaceRaised` and `controlGround` are `surfaceOverlay`, and [WeaveColors.divider] is `border`. Light modes
 * keep the theme's colours. The change blends on `color` as the theme changes mode, and snaps when the theme snaps
 * its colours; a nested provider keeps the tier it is already in.
 *
 * @param content the overlay's content, reading the raised colours through `Weave.colors`.
 */
@Composable
public fun WeaveOverlayTier(content: @Composable () -> Unit) {
    if (LocalWeaveOverlayRaised.current) {
        content()
        return
    }
    val colors = Weave.colors
    val fraction = animateOverlayDarkFraction(Weave.mode.isDark, LocalWeaveColorEpoch.current)
    val raised = remember(colors) {
        colors.copy(
            background = colors.sheetGround,
            surface = colors.surfaceRaised,
            surfaceRaised = colors.surfaceOverlay,
            controlGround = colors.surfaceOverlay,
            divider = colors.border,
        )
    }
    val tier = remember(colors, raised, fraction) {
        if (fraction <= 0f) colors else if (fraction >= 1f) raised else lerp(colors, raised, fraction)
    }
    CompositionLocalProvider(LocalWeaveColors provides tier, LocalWeaveOverlayRaised provides true, content = content)
}

private fun lerp(from: WeaveColors, to: WeaveColors, fraction: Float): WeaveColors = from.copy(
    background = lerp(from.background, to.background, fraction),
    surface = lerp(from.surface, to.surface, fraction),
    surfaceRaised = lerp(from.surfaceRaised, to.surfaceRaised, fraction),
    controlGround = lerp(from.controlGround, to.controlGround, fraction),
    divider = lerp(from.divider, to.divider, fraction),
)

@Composable
private fun animateOverlayDarkFraction(dark: Boolean, epoch: Any?): Float {
    val target = if (dark) 1f else 0f
    // A new epoch is a snap (animateColors = false): a new holder starts at the target instead of easing there.
    val state = remember(epoch) { OverlayTierMotion(target) }
    val spec = Weave.motion.color<Float>()
    LaunchedEffect(state, target, spec) {
        if (state.value.value != target) state.value.animateTo(target, spec)
    }
    return state.value.value
}

private class OverlayTierMotion(initial: Float) {
    val value = Animatable(initial)
}
