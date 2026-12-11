package com.muthukumar.weave.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** A colour that follows [target] with the snappy spec (state changes: press, select, enable). */
@Composable
@WeaveInternalApi
public fun snappyColor(target: Color, label: String): State<Color> =
    animateColorAsState(target, Weave.motion.snappy(), label = label)

/**
 * The colour of one choice in a single-choice set. The old choice lets go on the snappy spring (fast and
 * short); the new one fills on the slower gentle spring, so it only brightens once the old one has cleared
 * and two choices never look selected at once.
 */
@Composable
@WeaveInternalApi
public fun selectionColor(selected: Boolean, target: Color, label: String): State<Color> {
    val motion = Weave.motion
    return animateColorAsState(target, if (selected) motion.gentle() else motion.snappy(), label = label)
}

/** Opacity of the press ripple, in the component's content colour. */
private const val RIPPLE_ALPHA = 0.14f

/**
 * The shape a row draws its ground and ripple in. A [WeaveGroup] clips its rows to its own rounded
 * corners, so rows inside one are square; a row on its own is rounded like a control.
 */
internal val LocalRowShape = staticCompositionLocalOf<Shape?> { null }

/**
 * Weave's press: draws a component's [ground], [border] and press ripple inside [shape]. On press that
 * layer (and only that layer) shrinks with the theme's press scale while the content (text, icons) stays
 * full size; the ripple spreads from the finger in [ink] (the component's content colour) and is
 * clipped to [shape], so it always matches the component's corners and size.
 */
@WeaveInternalApi
public fun Modifier.weavePress(
    source: InteractionSource,
    shape: Shape,
    ink: Color,
    ground: Color = Color.Transparent,
    border: Color = Color.Transparent,
    borderWidth: Dp = Dp.Hairline,
    press: Boolean = true,
): Modifier = composed {
    val motion = Weave.motion
    val pressScale = if (press) Weave.theme.motion.pressScale.takeUnless { motion.reduced } ?: 1f else 1f
    val scale = remember { Animatable(1f) }
    val radius = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val origin = remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(source, pressScale) {
        coroutineScope {
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        origin.value = i.pressPosition
                        launch { scale.animateTo(pressScale, motion.snappy()) }
                        launch { radius.snapTo(0f); radius.animateTo(1f, motion.enter()) }
                        launch { alpha.animateTo(RIPPLE_ALPHA, motion.snappy()) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch { scale.animateTo(1f, motion.snappy()) }
                        launch {
                            radius.animateTo(1f, motion.enter())
                            alpha.animateTo(0f, motion.gentle())
                        }
                    }
                }
            }
        }
    }
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clip = Path().apply { addOutline(outline) }
        val stroke = borderWidth.toPx().coerceAtLeast(1f)
        val inner = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
        val reach = max(hypot(size.width, size.height), 1f)
        onDrawWithContent {
            scale(scale.value, pivot = center) {
                if (ground.alpha > 0f) drawOutline(outline, ground)
                val a = alpha.value
                if (a > 0f) {
                    val at = origin.value.takeIf { it.isSpecified } ?: center
                    clipPath(clip) { drawCircle(ink.copy(alpha = a * ink.alpha), reach * radius.value, at) }
                }
                if (border.alpha > 0f) translate(stroke / 2, stroke / 2) { drawOutline(inner, border, style = Stroke(stroke)) }
            }
            drawContent()
        }
    }
}

/**
 * A component's resting ground and border in [shape], drawn like [weavePress] draws them (the border
 * inset inside the edge, so corners never show a halo of the ground outside the border).
 */
@WeaveInternalApi
public fun Modifier.weaveGround(shape: Shape, ground: Color, border: Color = Color.Transparent, borderWidth: Dp = Dp.Hairline): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = borderWidth.toPx().coerceAtLeast(1f)
        val inner = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
        onDrawBehind {
            if (ground.alpha > 0f) drawOutline(outline, ground)
            if (border.alpha > 0f) translate(stroke / 2, stroke / 2) { drawOutline(inner, border, style = Stroke(stroke)) }
        }
    }

private val Offset.isSpecified: Boolean get() = this != Offset.Unspecified

/**
 * Tappable with Weave's press (see [weavePress]): ground, border and ripple in [shape], content colour
 * [ink]. Put it before the component's padding so the press covers the whole component.
 */
@WeaveInternalApi
public fun Modifier.weaveTap(
    onClick: () -> Unit,
    shape: Shape,
    ink: Color,
    ground: Color = Color.Transparent,
    border: Color = Color.Transparent,
    borderWidth: Dp = Dp.Hairline,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    press: Boolean = true,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .weavePress(source, shape, ink, ground, border, borderWidth, press)
        .clickable(source, indication = null, enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
}

/** [weaveTap] for on/off controls (checkbox rows, day toggles). */
@WeaveInternalApi
public fun Modifier.weaveToggle(
    value: Boolean,
    onValueChange: (Boolean) -> Unit,
    shape: Shape,
    ink: Color,
    ground: Color = Color.Transparent,
    enabled: Boolean = true,
    role: Role,
    press: Boolean = true,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .weavePress(source, shape, ink, ground, press = press)
        .toggleable(value, source, indication = null, enabled = enabled, role = role, onValueChange = onValueChange)
}

/** [weaveTap] for one-of-many choices (tabs, segments, swatches, chips). */
@WeaveInternalApi
public fun Modifier.weaveSelect(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    ink: Color,
    ground: Color = Color.Transparent,
    border: Color = Color.Transparent,
    borderWidth: Dp = Dp.Hairline,
    role: Role,
    press: Boolean = true,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .weavePress(source, shape, ink, ground, border, borderWidth, press)
        .selectable(selected, source, indication = null, role = role, onClick = onClick)
}

/** A row's shape: square inside a [WeaveGroup] (the group rounds the outer corners), a control otherwise. */
@Composable
internal fun rowShape(): Shape = LocalRowShape.current ?: Weave.shapes.control

/** An optional slot that expands in and collapses out when it is given or taken away. */
@Composable
@WeaveInternalApi
public fun OptionalSlot(content: (@Composable () -> Unit)?, modifier: Modifier = Modifier) {
    WeaveVisible(content, modifier) { it() }
}

/** Lays its children out side by side, each the same width (an equal share of the width it is given). */
@Composable
@WeaveInternalApi
public fun EqualWidthRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { measurables, constraints ->
        val n = measurables.size.coerceAtLeast(1)
        val cell = constraints.maxWidth / n
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0)) }
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, p -> p.place(i * cell, (height - p.height) / 2) }
        }
    }
}
