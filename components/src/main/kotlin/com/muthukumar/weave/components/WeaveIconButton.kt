package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.weaveInteractive

/** How big a [WeaveIconButton] or a [WeaveIconToggleButton] looks. Both sizes take taps on the full touch target. */
public enum class WeaveIconButtonSize {
    /** The small icon button: a 32dp shape with a small icon, centred in the 48dp touch target. */
    Small,

    /** The standard icon button: the 44dp shape, with the default icon. */
    Medium,
}

/**
 * A flat icon-only button, at least the touch target in size: the icon alone by default, with no ground. Pass
 * `ground = true` when the button needs a round control ground (a toolbar's primary action, a visible affordance on
 * a busy surface). Use for toolbar actions (close, back, more), a sheet's or a menu's actions, and search. Give
 * every one a [contentDescription].
 *
 * Pressing scales the whole icon to 0.88 on the bouncy spring and springs back; a [loading] button keeps its size,
 * ground and place while a spinner takes the icon's place, ignores taps and says it is loading. A [badge] hangs on
 * the icon, never over it, and stays part of the button's one screen-reader node ("Inbox, 3 new, button").
 *
 * Don't use it for an on/off control — use [WeaveIconToggleButton] — or for a labelled action, which is a
 * [WeaveButton].
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the button does, for screen readers ("Close"). The badge's count joins it, and
 *   while loading it reads "<description>, loading".
 * @param onClick called on tap. A [loading] button ignores it.
 * @param modifier applied to the button.
 * @param enabled false greys it out and ignores taps.
 * @param tint the icon colour; changes cross-fade.
 * @param ground false (the default) leaves the button flat with the icon alone; true draws the round control
 *   ground.
 * @param size [WeaveIconButtonSize.Small] for a 32dp shape in a dense row or compact bar;
 *   [WeaveIconButtonSize.Medium] keeps the standard 40dp shape.
 * @param loading true replaces the icon with a spinner of its size, keeps the ground and the width, hides the
 *   badge and ignores taps; changes fade through.
 * @param badge a dot or a count on the icon's top-end corner; null for none. A count of zero shows nothing and
 *   says nothing. Hidden while [loading].
 */
@WeaveComponent(
    WeaveCategory.Actions,
    since = "0.1.0",
    keywords = ["icon button", "toolbar action", "close", "more", "loading", "badge", "inbox"],
)
@WeaveChanged("0.2.0", "Adds a small size, a loading spinner and a badge; the badge joins the button's one node.")
@WeaveChanged("0.3.0", "Flat by default (no control ground unless ground = true); presses scale to 0.88 on the bouncy spring.")
@Composable
public fun WeaveIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Weave.colors.text,
    ground: Boolean = false,
    size: WeaveIconButtonSize = WeaveIconButtonSize.Medium,
    loading: Boolean = false,
    badge: WeaveBadgeValue? = null,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val source = remember { MutableInteractionSource() }
    val diameter = iconButtonCircle(size)
    val glyph = iconButtonGlyph(size)
    val loadingPresence by animateFloatAsState(if (loading) 1f else 0f, motion.color(), label = "weave-icon-button-loading-scale")
    Box(
        modifier
            .size(Weave.size.touchMin)
            .weaveInteractive(WeaveAction.Click(onClick, label = contentDescription), source, enabled && !loading),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(diameter),
            shape = Weave.shapes.pill,
            ground = if (ground) (if (enabled) c.controlGround else c.surfaceRaised) else Color.Transparent,
            contentColor = if (enabled) tint else c.textDisabled,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale, pressScale = ICON_BUTTON_PRESS_SCALE) },
        ) {
            AnimatedContent(
                targetState = loading,
                modifier = Modifier.size(glyph),
                transitionSpec = { motion.fadeThrough() },
                contentAlignment = Alignment.Center,
                label = "weave-icon-button-loading",
            ) { busy ->
                if (busy) {
                    // The spinner is the icon's size, so the circle, the ground and the button's place never move.
                    WeaveSpinner(
                        Modifier
                            .semantics { this.contentDescription = iconButtonLoadingDescription(contentDescription) }
                            .graphicsLayer {
                                scaleX = 0.8f + 0.2f * loadingPresence
                                scaleY = 0.8f + 0.2f * loadingPresence
                            },
                        color = Weave.contentColor,
                        size = glyph,
                    )
                } else {
                    WeaveIcon(icon, contentDescription, size = glyph)
                }
            }
        }
        // The badge hangs on the icon, outside the ground: the press scale and the circle's clip never touch it, and
        // a count wider than the button is drawn whole. It sits in the same node as the icon, so it is said once.
        val shownBadge = if (loading) null else badge
        Box(Modifier.size(glyph)) {
            WeaveContentBadge(
                badge = shownBadge,
                ground = c.danger,
                contentColor = c.contentOn(c.danger),
                announce = true,
            )
        }
    }
}

/**
 * The visible circle of an icon button of [size]: 32dp for [WeaveIconButtonSize.Small] and 40dp for
 * [WeaveIconButtonSize.Medium], centred in the 48dp touch target.
 */
@Composable
@ReadOnlyComposable
internal fun iconButtonCircle(size: WeaveIconButtonSize): Dp =
    if (size == WeaveIconButtonSize.Small) Weave.size.controlSm else Weave.space.space10

/** The icon (or spinner) inside [iconButtonCircle]: the small icon for a [WeaveIconButtonSize.Small] button. */
@Composable
@ReadOnlyComposable
internal fun iconButtonGlyph(size: WeaveIconButtonSize): Dp =
    if (size == WeaveIconButtonSize.Small) Weave.size.iconSm else Weave.size.iconMd

/** What a loading icon button says after its own name, so the state is heard and not only seen. */
internal fun iconButtonLoadingDescription(contentDescription: String): String = "$contentDescription, loading"

/** How far an icon button scales while pressed: a clear, quick reaction for an icon alone. */
internal const val ICON_BUTTON_PRESS_SCALE = 0.88f

@Preview
@Composable
private fun WeaveIconButtonPreview() {
    WeavePreview { WeaveIconButton(Weave.icons.close, "Close", onClick = {}) }
}

@Preview
@Composable
private fun WeaveIconButtonSizesPreview() {
    WeavePreview {
        WeaveIconButton(Weave.icons.close, "Close", onClick = {}, size = WeaveIconButtonSize.Small)
        WeaveIconButton(Weave.icons.close, "Close", onClick = {})
    }
}

@Preview
@Composable
private fun WeaveIconButtonLoadingPreview() {
    WeavePreview { WeaveIconButton(Weave.icons.refresh, "Refresh", onClick = {}, loading = true) }
}

@Preview
@Composable
private fun WeaveIconButtonBadgePreview() {
    WeavePreview { WeaveIconButton(Weave.icons.inbox, "Inbox", onClick = {}, badge = WeaveBadgeValue.Count(3)) }
}
