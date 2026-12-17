package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive

/**
 * An icon-only button that is on or off: a favourite, a bookmark, a like, a pin, a mute. It looks like a
 * [WeaveIconButton]: flat by default, with the icon alone; pass `ground = true` for the round control ground.
 * Turning it on swaps in the filled icon, tints it and, with a ground, fills the round shape.
 *
 * Give it the outline role as [icon] and the filled one as [checkedIcon] so the state is visible without colour
 * (a heart that fills), then name the thing in [contentDescription] and never the state:
 *
 * ```kotlin
 * // Wrong: Android says "Saved" and then also says "not checked".
 * WeaveIconToggleButton(Weave.icons.bookmark, if (saved) "Saved" else "Save", saved, { saved = it })
 * // Right: the name stays put, and Android adds the state: "Save, checkbox, checked".
 * WeaveIconToggleButton(Weave.icons.bookmark, "Save", saved, { saved = it }, checkedIcon = Weave.icons.bookmarkFilled)
 * ```
 *
 * Turning it on gives one small scale pop (1 → 1.15 → 1) and a toggle haptic; appearing already on does not, and
 * neither does a row that is re-bound: give a lazy list's rows a stable `key`, so a row reused for another item is
 * a new node that starts still. Under reduce motion the pop is skipped. A disabled button shows its state by the
 * ground it keeps (and by the filled [checkedIcon]); its icon is muted in both states.
 *
 * @param icon the outline role from `Weave.icons`, drawn when it is off.
 * @param contentDescription the name of the thing that is on or off ("Favourite"), never the state.
 * @param checked whether it is on.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the button.
 * @param checkedIcon the icon drawn when it is on; the filled role ("heartFilled" for "heart"). Defaults to [icon].
 * @param checkedTint the on icon's colour; the off icon uses `Weave.colors.text`. Ignored while disabled.
 * @param enabled false mutes it and ignores taps.
 * @param size [WeaveIconButtonSize.Small] or the standard [WeaveIconButtonSize.Medium].
 * @param ground false (the default) leaves the button flat, so the filled [checkedIcon] alone shows the state;
 *   true gives it the round control ground, filled with `accentSubtle` while on.
 */
@WeaveComponent(
    WeaveCategory.Actions,
    since = "0.2.0",
    keywords = ["toggle", "favourite", "like", "bookmark", "pin", "mute", "reaction"],
)
@WeaveChanged("0.3.0", "Flat by default (no control ground unless ground = true); presses scale to 0.88 on the bouncy spring.")
@Composable
public fun WeaveIconToggleButton(
    icon: ImageVector,
    contentDescription: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedIcon: ImageVector = icon,
    checkedTint: Color = Weave.colors.accentText,
    enabled: Boolean = true,
    size: WeaveIconButtonSize = WeaveIconButtonSize.Medium,
    ground: Boolean = false,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val source = remember { MutableInteractionSource() }
    val diameter = iconButtonCircle(size)
    val glyph = iconButtonGlyph(size)
    val pulse = remember { Animatable(1f) }
    // The value this node has already shown. The first one is never a choice: appearing on, or a row newly bound
    // into this place, stays still. After that, a change to on — by a tap or by the caller — pops once.
    var shown by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        val turnedOn = checked && !shown
        shown = checked
        if (turnedOn && !motion.reduced) {
            // A second tap cancels this run; starting from the size it reached makes the last tap the one that
            // finishes.
            pulse.animateTo(TOGGLE_PULSE_SCALE, motion.snappy())
            pulse.animateTo(1f, motion.snappy())
        } else if (!motion.reduced) {
            // Turned off in the middle of a pop: it glides back from the size it reached.
            pulse.animateTo(1f, motion.snappy())
        } else {
            // Reduce motion skips the pop entirely: two snaps in a row would still flash the peak for a frame.
            pulse.snapTo(1f)
        }
    }
    val ink = when {
        !enabled -> c.textDisabled
        checked -> checkedTint
        else -> c.text
    }
    val fill = when {
        checked && ground -> c.accentSubtle
        ground -> c.controlGround
        else -> Color.Transparent
    }
    Box(
        modifier
            .size(Weave.size.touchMin)
            .weaveInteractive(
                WeaveAction.Toggle(checked, { on -> haptics.toggle(on); onCheckedChange(on) }, Role.Checkbox),
                source,
                enabled,
            ),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(diameter),
            shape = Weave.shapes.pill,
            ground = fill,
            contentColor = ink,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale, pressScale = ICON_BUTTON_PRESS_SCALE) },
        ) {
            Box(
                Modifier.size(glyph).graphicsLayer {
                    // Read while drawing: the pop never recomposes the icon, and it stays inside the circle.
                    scaleX = pulse.value
                    scaleY = pulse.value
                },
            ) {
                // The name lives on the icon and is merged into the button's one node; WeaveIcon fades a swap through.
                WeaveIcon(if (checked) checkedIcon else icon, contentDescription, size = glyph)
            }
        }
    }
}

/** How far the icon grows when it is turned on: a small pop, not a zoom. */
private const val TOGGLE_PULSE_SCALE = 1.15f

@Preview
@Composable
private fun WeaveIconToggleButtonPreview() {
    WeavePreview {
        WeaveIconToggleButton(Weave.icons.heart, "Favourite", checked = true, onCheckedChange = {})
        WeaveIconToggleButton(Weave.icons.bookmark, "Save", checked = false, onCheckedChange = {})
    }
}

@Preview
@Composable
private fun WeaveIconToggleButtonDisabledPreview() {
    WeavePreview {
        WeaveIconToggleButton(Weave.icons.star, "Pin", checked = false, onCheckedChange = {}, enabled = false)
        WeaveIconToggleButton(Weave.icons.star, "Pin", checked = true, onCheckedChange = {}, enabled = false, checkedIcon = Weave.icons.starFilled)
    }
}
