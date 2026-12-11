package com.muthukumar.weave

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import kotlin.math.hypot
import kotlin.math.max

/** How a [WeaveSurface] separates from what is under it. The theme's `elevation` style decides the look. */
public enum class WeaveLift {
    /** Ground only: rows, chips, fields, buttons. */
    None,

    /** Cards. Borders: a hairline `border`. Tonal: nothing (the ground tier does it). Shadows: a small shadow. */
    Raised,

    /** Menus, dialogs, sheets: a hairline `border` in every theme, plus a larger shadow under Shadows. */
    Overlay,

    /** A solid control floating over content (the FAB): the larger shadow under Shadows, no border in any theme. */
    Floating,
}

/**
 * Layer 0's ground: every Weave component that paints a ground, a border, a shadow or a press is built on it.
 *
 * - **One draw layer** paints the shadow, [ground], press ripple and border, in that order, in [shape]. With
 *   [WeaveIndication.PressScale] that layer (shadow included) shrinks while [content] stays full size.
 * - **One border, ever.** [border] (when specified) replaces the [lift]'s resting border instead of adding a
 *   second line; it is inset by half its width so corners never show a halo of ground. Its colour animates
 *   with `Weave.motion.color()` and its width with `snappy`, so a focus bloom is the same line growing.
 * - [ground] and [border] are targets: the surface animates them (alpha-0 rule, see [animateWeaveColor]).
 *   Components never animate their own ground.
 * - Content inherits [contentColor] (`Weave.contentColor`; text and icons animate to it) and [textStyle].
 *
 * @param modifier applied to the surface; its size is the ground's size.
 * @param shape the ground, border, ripple and clip shape, from `Weave.shapes`.
 * @param ground the fill.
 * @param contentColor the ink of the content and of the ripple.
 * @param lift how the surface separates from what is under it.
 * @param border an explicit border colour replacing the lift's resting border; unspecified keeps the resting one.
 * @param borderWidth the explicit border's width (hairline = one pixel).
 * @param textStyle the style content inherits; null keeps the inherited one.
 * @param clip clips the content to [shape].
 * @param contentAlignment where the content sits when the surface is larger than it.
 * @param propagateMinConstraints true gives the content the surface's minimum size (a card's column fills the card).
 * @param interaction the press to draw, when the gesture lives on another node (see [WeaveInteraction]).
 * @param content the surface's content.
 */
@Composable
public fun WeaveSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    ground: Color = Color.Transparent,
    contentColor: Color = Weave.contentColor,
    lift: WeaveLift = WeaveLift.None,
    border: Color = Color.Unspecified,
    borderWidth: Dp = Dp.Hairline,
    textStyle: TextStyle? = null,
    clip: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    interaction: WeaveInteraction? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = Weave.colors
    val space = Weave.space
    val elevation = Weave.style.elevation
    val motion = Weave.motion
    val resting = when (lift) {
        WeaveLift.None -> Color.Transparent
        WeaveLift.Raised -> if (elevation == WeaveElevation.Borders) colors.border else Color.Transparent
        WeaveLift.Overlay -> colors.border
        WeaveLift.Floating -> Color.Transparent
    }
    val shadow = when {
        elevation != WeaveElevation.Shadows -> Dp(0f)
        lift == WeaveLift.Raised -> space.space1
        lift == WeaveLift.Overlay || lift == WeaveLift.Floating -> space.space2
        else -> Dp(0f)
    }
    val explicit = border != Color.Unspecified
    val groundColor by animateWeaveColor(ground)
    val borderColor by animateWeaveColor(if (explicit) border else resting)
    val width by animateDpAsState(if (explicit) borderWidth else Dp.Hairline, motion.snappy(), label = "weave-surface-border")
    val ink = contentColor
    val press = rememberPressVisuals(interaction)

    Box(modifier, propagateMinConstraints = true) {
        Spacer(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val s = press.scale.value
                    scaleX = s
                    scaleY = s
                    shadowElevation = shadow.toPx()
                    this.shape = shape
                    this.clip = false
                }
                .drawWithCache {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val clipPath = Path().apply { addOutline(outline) }
                    val stroke = width.toPx().coerceAtLeast(1f)
                    val inner = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
                    val reach = max(hypot(size.width, size.height), 1f)
                    onDrawBehind {
                        if (groundColor.alpha > 0f) drawOutline(outline, groundColor)
                        val a = press.alpha.value
                        if (a > 0f) {
                            val at = press.origin.value.takeIf { it != Offset.Unspecified } ?: center
                            clipPath(clipPath) { drawCircle(ink.copy(alpha = a * ink.alpha), reach * press.spread.value, at) }
                        }
                        if (borderColor.alpha > 0f) translate(stroke / 2, stroke / 2) { drawOutline(inner, borderColor, style = Stroke(stroke)) }
                    }
                },
        )
        Box(if (clip) Modifier.clip(shape) else Modifier, contentAlignment = contentAlignment, propagateMinConstraints = propagateMinConstraints) {
            val style = textStyle
            if (style == null) {
                CompositionLocalProvider(LocalWeaveContentColor provides contentColor) { content() }
            } else {
                CompositionLocalProvider(LocalWeaveContentColor provides contentColor, LocalWeaveTextStyle provides style) { content() }
            }
        }
    }
}

/**
 * A [WeaveSurface] that takes the tap itself: [action] says what the tap means (with its accessibility
 * semantics) and [indication] how the surface answers the press. Disabled surfaces ignore taps; show it in
 * the colours you pass.
 *
 * @param action the tap's meaning: [WeaveAction.Click], [WeaveAction.Toggle] or [WeaveAction.Select].
 * @param indication [WeaveIndication.PressScale] for padded controls, [WeaveIndication.TonalRipple] for rows and
 *   cards, [WeaveIndication.NoRipple] for controls whose state motion is the feedback.
 * @param modifier applied to the surface.
 * @param enabled false ignores taps.
 * @param shape see the other overload; so are the remaining parameters.
 */
@Composable
public fun WeaveSurface(
    action: WeaveAction,
    indication: WeaveIndication,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    ground: Color = Color.Transparent,
    contentColor: Color = Weave.contentColor,
    lift: WeaveLift = WeaveLift.None,
    border: Color = Color.Unspecified,
    borderWidth: Dp = Dp.Hairline,
    textStyle: TextStyle? = null,
    clip: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val interaction = remember(source, indication) { WeaveInteraction(source, indication) }
    WeaveSurface(
        modifier.weaveInteractive(action, source, enabled), shape, ground, contentColor, lift, border, borderWidth,
        textStyle, clip, contentAlignment, propagateMinConstraints, interaction, content,
    )
}
