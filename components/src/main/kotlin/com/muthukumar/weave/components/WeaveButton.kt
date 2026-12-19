package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weaveStateDescription
import kotlin.math.roundToInt

/** The look of a [WeaveButton], from most to least emphasis. */
public enum class WeaveButtonKind {
    /** The one main action on a screen: solid `primary` fill. */
    Primary,

    /** An alternative action: outlined. */
    Secondary,

    /** A soft accent fill, for actions that matter but are not the main one. */
    Tonal,

    /**
     * A plain text button, no fill and no underline: every low-emphasis action ("Cancel", "Add task", "See all").
     * `WeaveLink` is only for text that opens a web page or a reference, never for an action.
     */
    Text,

    /** The final step of a destructive action, in a confirmation: solid `danger` fill. */
    Danger,

    /** Starts a destructive action from a top bar or a row: `danger` text with no fill. The confirmation uses [Danger]. */
    DangerText,
}
/** How big a [WeaveButton] looks. Every size takes taps on the full touch target. */
public enum class WeaveButtonSize {
    /**
     * For use inside rows, bars, banners and cards: a compact 32dp button in the caption style with a 16dp icon,
     * centred in its 48dp touch target, which the layout keeps free.
     */
    Small,

    /** The standard 44dp button in the label style with a 20dp icon, centred in its 48dp touch target. */
    Medium,

    /**
     * The screen's one main action: 52dp tall in the bodyStrong style with a 20dp icon and wider insets. A form's
     * "Save", a checkout's "Pay", the button at the end of a sheet.
     */
    Large,
}

/**
 * A button with a label and optional leading and trailing icons, in the theme's button shape. Pressing shrinks the
 * whole button, label included, to the theme's press scale on the bouncy spring (a press never moves an edge more
 * than 3dp) and fades a tonal wash in the label colour inside the button's shape; every kind answers the same way.
 * Sizes are 32dp/44dp/52dp tall (controlSm/controlMd/controlLg); Small and Medium sit centred in the 48dp touch
 * target. A disabled solid button takes a muted `controlGround` and `textDisabled` ink; an outlined one keeps its
 * clear ground with a muted border, and a text one keeps no ground and only muted ink.
 * While [loading] a spinner fades and scales in from 0.8 in place of the leading icon (or, without one, over the
 * label, which fades but keeps its width) and taps are ignored, so the button never changes width.
 *
 * @param text the label, a short verb ("Save", "Delete project").
 * @param onClick called on tap.
 * @param modifier applied to the button.
 * @param kind the emphasis; one [WeaveButtonKind.Primary] per screen.
 * @param enabled false greys the button out and ignores taps; changes cross-fade.
 * @param loading true shows a spinner in place of the leading icon and ignores taps, without changing the button's
 * width; the label is read out with "Loading". Changes fade through.
 * @param fullWidth true stretches the button to the width of its container (sheet and form CTAs).
 * @param icon an optional leading icon from `Weave.icons`.
 * @param size [WeaveButtonSize.Small] for a compact button in a row, banner or card, [WeaveButtonSize.Large] for the
 * one main action of a screen; a small button's touch target stays full size.
 * @param trailingIcon an optional icon after the label, in the same size as [icon], for a direction or a place
 * ("Continue", "Open"); both icons may be set together.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0", keywords = ["button", "action", "cta", "submit", "save"])
@WeaveChanged("0.2.0", "Adds the Large size and a trailing icon; loading keeps the button's width")
@WeaveChanged("0.3.0", "Every kind scales the whole button to 0.96 on the bouncy spring, text kinds included.")
@WeaveChanged("0.5.0", "Presses use the theme's press scale and a tonal wash; sizes are 32/44/52dp and only solid kinds mute their ground when disabled.")
@Composable
public fun WeaveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: WeaveButtonKind = WeaveButtonKind.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = false,
    icon: ImageVector? = null,
    size: WeaveButtonSize = WeaveButtonSize.Medium,
    trailingIcon: ImageVector? = null,
) {
    WeaveButtonChrome(
        action = WeaveAction.Click(onClick),
        look = kind.look(),
        size = size,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        fullWidth = fullWidth,
        icon = icon,
        trailingIcon = trailingIcon,
    ) {
        WeaveText(text, style = size.labelStyle(), maxLines = 1)
    }
}

/**
 * The one place a button is drawn: [WeaveButton] and `WeaveToggleButton` share this surface, its sizes, its icons and
 * its loading rule, so the two can never drift apart. Callers choose the [action] (a tap or a toggle), the [look]
 * (fills for the current state) and the [label]; everything else is the button itself.
 *
 * While [loading] the leading icon's place is taken by a spinner and a [trailingIcon] keeps its place invisibly; with
 * no leading icon the label fades out where it is and the spinner is centred over it. Nothing is added to or removed
 * from the row, so the button's width is the same before, during and after loading.
 *
 * @param action what a tap means, with its accessibility semantics.
 * @param look the fills, border and press feedback for the current state.
 * @param size how tall the button draws and how big its icons and text are.
 * @param modifier applied to the touch target.
 * @param enabled false greys the button out and ignores taps.
 * @param loading true disables it and shows a spinner in a place that already existed.
 * @param fullWidth true stretches it to the width of its container.
 * @param icon an optional leading icon.
 * @param trailingIcon an optional icon after the label.
 * @param label the label, drawn between the icons.
 */
@Composable
internal fun WeaveButtonChrome(
    action: WeaveAction,
    look: WeaveButtonLook,
    size: WeaveButtonSize,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    label: @Composable () -> Unit,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val pressScale = Weave.theme.motion.pressScale
    val space = Weave.space
    val small = size == WeaveButtonSize.Small
    val touch = Weave.size.touchMin
    val iconSize = if (small) Weave.size.iconSm else Weave.size.iconMd
    val visualHeight = when (size) {
        WeaveButtonSize.Small -> Weave.size.controlSm
        WeaveButtonSize.Medium -> Weave.size.controlMd
        WeaveButtonSize.Large -> Weave.size.controlLg
    }
    val verticalInset = ((touch - visualHeight) / 2).coerceAtLeast(Dp(0f))
    val gap = if (small) space.space1 else space.space2
    // A long label ends in an ellipsis rather than squeezing the trailing icon out of the button: the label may not
    // take the room that icon and the gap before it need.
    val labelReserve = if (trailingIcon == null) 0 else with(LocalDensity.current) { iconSize.roundToPx() + gap.roundToPx() }
    val horizontal = when (size) {
        WeaveButtonSize.Small -> space.space3
        WeaveButtonSize.Medium -> space.space5
        WeaveButtonSize.Large -> space.space6
    }
    val source = remember { MutableInteractionSource() }
    // Loading fades the label only when the spinner has nowhere else to stand: a leading icon hands over its own place.
    val fade = animateFloatAsState(if (loading) 0f else 1f, motion.color(), label = "weave-button-loading")
    val labelFade = if (icon == null) fade else null
    val spinning by remember { derivedStateOf { fade.value < 1f } }
    val ground = if (enabled || !look.solid) look.ground else c.controlGround
    val border = if (enabled || look.border == Color.Transparent) look.border else c.border
    WeaveSurface(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .sizeIn(minWidth = touch, minHeight = maxOf(touch, visualHeight))
            .weaveInteractive(action, source, enabled && !loading)
            .then(if (loading) Modifier.weaveStateDescription(LOADING) else Modifier)
            .padding(vertical = verticalInset),
        interaction = remember(source, look.indication) {
            WeaveInteraction(source, look.indication, pressScale = pressScale)
        },
        shape = Weave.shapes.button,
        ground = ground,
        contentColor = if (enabled) look.content else c.textDisabled,
        border = border,
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.padding(
                    horizontal = horizontal,
                    vertical = if (small) space.space1 + space.space05 else space.space2,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconSlot(icon, iconSize, gapEnd = gap) { leading ->
                    Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = loading,
                            modifier = Modifier,
                            transitionSpec = { motion.fadeThrough() },
                            contentAlignment = Alignment.Center,
                            label = "weave-button-leading",
                        ) { busy ->
                            if (busy) {
                                WeaveSpinner(
                                    Modifier.weaveHidden().graphicsLayer {
                                        val p = fadeOut(1f - fade.value)
                                        scaleX = 0.8f + 0.2f * p
                                        scaleY = 0.8f + 0.2f * p
                                    },
                                    color = Weave.contentColor,
                                    size = iconSize,
                                )
                            } else {
                                WeaveIcon(leading, contentDescription = null, size = iconSize)
                            }
                        }
                    }
                }
                // The label takes what the icons leave and ellipsizes there; it keeps that space while it fades.
                Box(Modifier.reserveEnd(labelReserve).labelAlpha(labelFade)) { label() }
                IconSlot(trailingIcon, iconSize, gapStart = gap) {
                    WeaveIcon(it, contentDescription = null, Modifier.graphicsLayer { alpha = fadeOut(fade.value) }, size = iconSize)
                }
            }
            if (spinning && icon == null) {
                WeaveSpinner(
                    Modifier.weaveHidden().graphicsLayer {
                        val p = fadeOut(1f - fade.value)
                        alpha = p
                        scaleX = 0.8f + 0.2f * p
                        scaleY = 0.8f + 0.2f * p
                    },
                    color = Weave.contentColor,
                    size = iconSize,
                )
            }
        }
    }
}

/** The fills, border and press feedback of one button state. */
@Immutable
internal class WeaveButtonLook(
    /** The ground under the label; transparent for the kinds that have none. */
    val ground: Color,
    /** The ink of the label and the press wash. */
    val content: Color,
    /** The border line, or transparent for the kinds that have none. */
    val border: Color,
    /** How a press answers: the theme press scale for fills and outlines, a bounded tonal wash for text kinds. */
    val indication: WeaveIndication,
    /** True when [ground] is a fill that would be wrong to keep over a disabled button. */
    val solid: Boolean,
)

/** What a [WeaveButtonKind] draws in every state. Colours animate inside `WeaveSurface`, so a change cross-fades. */
@Composable
internal fun WeaveButtonKind.look(): WeaveButtonLook {
    val c = Weave.colors
    return when (this) {
        WeaveButtonKind.Primary -> WeaveButtonLook(c.primary, c.onPrimary, Color.Transparent, WeaveIndication.PressScale, solid = true)
        WeaveButtonKind.Secondary -> WeaveButtonLook(c.surface, c.text, c.border, WeaveIndication.PressScale, solid = false)
        WeaveButtonKind.Tonal -> WeaveButtonLook(c.accentSubtle, c.accentText, Color.Transparent, WeaveIndication.PressScale, solid = true)
        WeaveButtonKind.Text -> WeaveButtonLook(Color.Transparent, c.accentText, Color.Transparent, WeaveIndication.TonalRipple, solid = false)
        WeaveButtonKind.Danger -> WeaveButtonLook(c.danger, c.onDanger, Color.Transparent, WeaveIndication.PressScale, solid = true)
        WeaveButtonKind.DangerText -> WeaveButtonLook(Color.Transparent, c.dangerText, Color.Transparent, WeaveIndication.TonalRipple, solid = false)
    }
}

/** The type role of a button's label: caption for a small button, label for a medium one, bodyStrong for a large one. */
@Composable
internal fun WeaveButtonSize.labelStyle(): TextStyle = when (this) {
    WeaveButtonSize.Small -> Weave.type.caption
    WeaveButtonSize.Medium -> Weave.type.label
    WeaveButtonSize.Large -> Weave.type.bodyStrong
}

/**
 * An icon's place in the button's row, with the gap that belongs to it. When the icon comes or goes later, the place
 * opens or closes sideways and the label glides along: a "Follow" that becomes "✓ Following" never jumps.
 */
@Composable
private fun IconSlot(icon: ImageVector?, size: Dp, gapStart: Dp = 0.dp, gapEnd: Dp = 0.dp, content: @Composable (ImageVector) -> Unit) {
    val last = remember { arrayOfNulls<ImageVector>(1) }
    if (icon != null) last[0] = icon
    val open = animateFloatAsState(if (icon != null) 1f else 0f, Weave.motion.gentle(), label = "weave-button-icon")
    val gone by remember { derivedStateOf { open.value <= 0f } }
    val shown = last[0]
    if (shown == null || (icon == null && gone)) return
    Box(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout((placeable.width * open.value).roundToInt().coerceAtLeast(0), placeable.height) {
                    placeable.placeRelativeWithLayer(0, 0) { alpha = open.value.coerceIn(0f, 1f) }
                }
            }
            .padding(start = gapStart, end = gapEnd)
            .requiredSize(size),
        contentAlignment = Alignment.Center,
    ) { content(shown) }
}

/** Fades a label out where it stands, in the draw phase: nothing moves and nothing changes width. */
private fun Modifier.labelAlpha(fade: State<Float>?): Modifier =
    if (fade == null) this else graphicsLayer { alpha = fadeOut(fade.value) }

/** One thing is gone before the other comes: the label in the upper half of the fade, the spinner in the lower. */
private fun fadeOut(fade: Float): Float = (fade * 2f - 1f).coerceIn(0f, 1f)

/**
 * Measures the label with [px] of width kept free for what comes after it, so the label's own ellipsis gives way
 * before a trailing icon is pushed out. A width it can already fill (an unbounded row) is left alone.
 */
private fun Modifier.reserveEnd(px: Int): Modifier =
    if (px == 0) {
        this
    } else {
        layout { measurable, constraints ->
            val room = if (constraints.maxWidth == Constraints.Infinity) constraints.maxWidth else (constraints.maxWidth - px).coerceAtLeast(0)
            val placeable = measurable.measure(constraints.copy(maxWidth = room))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
    }

/** What a screen reader says after a button's label while it loads; the words carry the state, not a second node. */
private const val LOADING = "Loading"

@Preview
@Composable
private fun WeaveButtonPreview() {
    WeavePreview { WeaveButton("Save", onClick = {}) }
}

@Preview
@Composable
private fun WeaveButtonTextPreview() {
    WeavePreview { WeaveButton("Add task", onClick = {}, kind = WeaveButtonKind.Text, icon = Weave.icons.add, size = WeaveButtonSize.Small) }
}

@Preview
@Composable
private fun WeaveButtonDangerTextPreview() {
    WeavePreview { WeaveButton("Empty", onClick = {}, kind = WeaveButtonKind.DangerText) }
}

@Preview
@Composable
private fun WeaveButtonLargePreview() {
    WeavePreview { WeaveButton("Continue", onClick = {}, size = WeaveButtonSize.Large, trailingIcon = Weave.icons.forward) }
}