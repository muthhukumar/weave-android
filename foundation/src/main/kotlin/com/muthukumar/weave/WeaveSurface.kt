package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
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

    /**
     * Something picked up and moved (a reordered row, a card being dragged): Borders gets a hairline `borderStrong`,
     * Tonal a hairline `border` over `surfaceOverlay` (a transparent ground is raised to it), Shadows the larger
     * shadow. Callers pair it with `metrics.reorderLiftScale` while the finger holds it.
     */
    Dragging,
}

/**
 * Layer 0's ground: every Weave component that paints a ground, a border, a shadow or a press is built on it.
 *
 * - **One draw pass** paints the shadow, [ground], press ripple and border, in that order, in [shape]. A
 *   surface that scales on press ([WeaveIndication.PressScale] or a `pressScale` override) puts one scale
 *   layer on the whole control, so ground, border, ripple, shadow and [content] shrink together.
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
    val resting = when (lift) {
        WeaveLift.None -> Color.Transparent
        WeaveLift.Raised -> if (elevation == WeaveElevation.Borders) colors.border else Color.Transparent
        WeaveLift.Overlay -> colors.border
        WeaveLift.Floating -> Color.Transparent
        WeaveLift.Dragging -> when (elevation) {
            WeaveElevation.Borders -> colors.borderStrong
            WeaveElevation.Tonal -> colors.border
            WeaveElevation.Shadows -> Color.Transparent
        }
    }
    val shadow = when {
        elevation != WeaveElevation.Shadows -> Dp(0f)
        lift == WeaveLift.Raised -> space.space1
        lift == WeaveLift.Overlay || lift == WeaveLift.Floating -> space.space2
        lift == WeaveLift.Dragging -> space.space3
        else -> Dp(0f)
    }
    val explicit = border != Color.Unspecified
    // Picked up on a tonal theme: a plain ground (or none) steps up a tier, so it reads above the rows it is moving over;
    // a ground the caller chose for meaning (an accent, a status tint) keeps it.
    val plain = ground == Color.Transparent || ground == colors.background || ground == colors.surface || ground == colors.surfaceRaised
    val lifted = if (lift == WeaveLift.Dragging && elevation == WeaveElevation.Tonal && plain) colors.surfaceOverlay else ground
    val groundColor = animateWeaveColor(lifted)
    val borderColor = animateWeaveColor(if (explicit) border else resting)
    val width = animateBorderWidth(if (explicit) borderWidth else Dp.Hairline)
    SurfaceLayout(
        modifier, shape, { groundColor.value }, { borderColor.value }, width, contentColor, shadow, textStyle, clip,
        contentAlignment, propagateMinConstraints, interaction, content,
    )
}

/** The border's width on `snappy`. Most borders never change width, so nothing runs until the first change. */
@Composable
private fun animateBorderWidth(target: Dp): State<Dp> {
    val motion = remember { WidthMotion(target) }
    if (target != motion.resting) motion.moved = true
    if (motion.moved) {
        val spec = Weave.motion.snappy<Dp>()
        LaunchedEffect(target, spec) { motion.anim.animateTo(target, spec) }
    }
    return motion.anim.asState()
}

private class WidthMotion(val resting: Dp) {
    val anim = Animatable(resting, Dp.VectorConverter)
    var moved = false
}

/** The one layout behind every [WeaveSurface]. Colours, width and press are read while drawing, never in composition. */
@Composable
private fun SurfaceLayout(
    modifier: Modifier,
    shape: Shape,
    ground: ColorProducer,
    border: ColorProducer,
    borderWidth: State<Dp>,
    contentColor: Color,
    shadow: Dp,
    textStyle: TextStyle?,
    clip: Boolean,
    contentAlignment: Alignment,
    propagateMinConstraints: Boolean,
    interaction: WeaveInteraction?,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = rememberPressVisuals(interaction)
    // Focus and hover belong to the node that owns the gesture: a surface without one collects nothing.
    val focus = rememberFocusVisuals(interaction?.source)
    val focusRing = Weave.colors.focusRing
    val focusWidth = Weave.stroke.focus
    val paint = Modifier.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipPath = Path().apply { addOutline(outline) }
        val focusPx = focusWidth.toPx()
        // Snapshot-free cache for the common resting case; animated border width and focus reads stay in onDrawBehind.
        val restPx = 1f
        val restLine = Stroke(restPx)
        val restInner = shape.createOutline(Size(size.width - restPx, size.height - restPx), layoutDirection, this)
        val reach = max(hypot(size.width, size.height), 1f)
        onDrawBehind {
            val fill = ground()
            if (fill.alpha > 0f) drawOutline(outline, fill)
            // The pointer's layer, over the ground and under everything the surface holds.
            val hover = focus.hover.value
            if (hover > 0f) drawOutline(outline, contentColor.copy(alpha = hover * contentColor.alpha))
            val a = press.alpha.value
            if (a > 0f) {
                val at = press.origin.value.takeIf { it != Offset.Unspecified } ?: center
                clipPath(clipPath) { drawCircle(contentColor.copy(alpha = a * contentColor.alpha), reach * press.spread.value, at) }
            }
            val edge = border()
            val ring = focus.color.value
            // The ring replaces the border: same line, same place, wider and in the focus colour while visible.
            val drawn = when {
                ring <= 0f -> edge
                ring >= 1f -> focusRing
                edge.alpha <= 0f -> focusRing.copy(alpha = focusRing.alpha * ring)
                else -> lerpColor(edge, focusRing, ring)
            }
            if (drawn.alpha > 0f) {
                val lit = focus.width.value
                val resting = borderWidth.value.toPx().coerceAtLeast(1f)
                val stroke = if (lit > 0f) lerp(resting, focusPx, lit) else resting
                if (stroke == restPx) {
                    translate(restPx / 2, restPx / 2) { drawOutline(restInner, drawn, style = restLine) }
                } else {
                    // Clipping the outer outline and stroking twice the width paints an exact inner border with zero allocations.
                    clipPath(clipPath) { drawOutline(outline, drawn, style = Stroke(stroke * 2f)) }
                }
            }
        }
    }
    // A press that scales puts one layer on the whole control: ground, border, ripple, shadow and content
    // shrink together, the way a physical control does. Everything else paints behind its own content: one
    // node and one render layer less per surface.
    val scales = interaction?.indication == WeaveIndication.PressScale || interaction?.pressScale != null
    val hasShadow = shadow > Dp(0f)
    val layer = if (scales) {
        Modifier.graphicsLayer {
            val s = press.scale.value
            scaleX = s
            scaleY = s
            if (hasShadow) {
                shadowElevation = shadow.toPx()
                this.shape = shape
                this.clip = false
            }
        }
    } else if (hasShadow) {
        Modifier.graphicsLayer {
            shadowElevation = shadow.toPx()
            this.shape = shape
            this.clip = false
        }
    } else {
        Modifier
    }
    Box(modifier.then(layer).then(paint), propagateMinConstraints = true) {
        Box(if (clip) Modifier.clip(shape) else Modifier, contentAlignment = contentAlignment, propagateMinConstraints = propagateMinConstraints) {
            if (textStyle == null) {
                CompositionLocalProvider(LocalWeaveContentColor provides contentColor) { content() }
            } else {
                CompositionLocalProvider(LocalWeaveContentColor provides contentColor, LocalWeaveTextStyle provides textStyle) { content() }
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
 * @param pressScale optional per-control scale while pressed, overriding the theme's press scale; on a
 *   [WeaveIndication.TonalRipple] or [WeaveIndication.NoRipple] surface it opts into scaling too.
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
    pressScale: Float? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val interaction = remember(source, indication, pressScale) { WeaveInteraction(source, indication, pressScale) }
    WeaveSurface(
        modifier.weaveInteractive(action, source, enabled), shape, ground, contentColor, lift, border, borderWidth,
        textStyle, clip, contentAlignment, propagateMinConstraints, interaction, content,
    )
}

/**
 * A tappable [WeaveSurface] whose colours are already animated frame by frame, e.g. by a [WeaveSelection]:
 * `ground = { selection.color(key, on, off) }`. They are read while drawing, so a moving selection redraws the
 * surface without recomposing it, and they are followed exactly (nothing animates them a second time).
 *
 * @param action the tap's meaning.
 * @param indication how the surface answers the press.
 * @param ground the fill, read on every draw.
 * @param modifier applied to the surface.
 * @param enabled false ignores taps.
 * @param shape the ground, border, ripple and clip shape.
 * @param contentColor the ink of the content and of the ripple.
 * @param border the border colour, read on every draw; null for none.
 * @param borderWidth the border's width; changes settle on `snappy`.
 * @param contentAlignment where the content sits when the surface is larger than it.
 * @param propagateMinConstraints true gives the content the surface's minimum size.
 * @param pressScale optional per-control scale while pressed, overriding the theme's press scale.
 * @param content the surface's content.
 */
@Composable
public fun WeaveSurface(
    action: WeaveAction,
    indication: WeaveIndication,
    ground: ColorProducer,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    contentColor: Color = Weave.contentColor,
    border: ColorProducer? = null,
    borderWidth: Dp = Dp.Hairline,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    pressScale: Float? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val interaction = remember(source, indication, pressScale) { WeaveInteraction(source, indication, pressScale) }
    SurfaceLayout(
        modifier.weaveInteractive(action, source, enabled), shape, ground, border ?: NoBorder, animateBorderWidth(borderWidth),
        contentColor, Dp(0f), null, true, contentAlignment, propagateMinConstraints, interaction, content,
    )
}

private val NoBorder = ColorProducer { Color.Transparent }
