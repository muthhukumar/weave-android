package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** How a [WeaveSurface] answers a press. */
public enum class WeaveIndication {
    /**
     * The surface's ground, border, ripple and shadow shrink to the theme's press scale on the snappy spring;
     * its content (text, icons) stays full size. A ripple in the content colour spreads from the finger,
     * clipped to the shape. For padded controls: buttons, icon buttons, FABs.
     */
    PressScale,

    /** The ripple only, no scale: list rows, cards, thumbnails, menu items, icon buttons in bars. */
    TonalRipple,

    /** No ripple and no scale: switches, chips, segmented controls, tabs, nav items, calendar cells. Their state motion is the feedback. */
    NoRipple,
}

/** What a tap on a [WeaveSurface] means. Each maps to one Compose gesture with its accessibility semantics. */
@Immutable
public sealed interface WeaveAction {
    /** A button: [onClick] on tap, [onLongClick] on long press. [label] is read by TalkBack ("Delete"). */
    public class Click(
        public val onClick: () -> Unit,
        public val role: Role? = Role.Button,
        public val label: String? = null,
        public val onLongClick: (() -> Unit)? = null,
    ) : WeaveAction

    /** An on/off control (checkbox, switch). */
    public class Toggle(public val value: Boolean, public val onValueChange: (Boolean) -> Unit, public val role: Role) : WeaveAction

    /** One choice among several (tab, segment, radio, nav item). */
    public class Select(public val selected: Boolean, public val onClick: () -> Unit, public val role: Role) : WeaveAction
}

/**
 * The press visuals of a surface whose gesture lives on another node, e.g. an icon button whose 48dp touch
 * target is bigger than its visible circle: put `Modifier.weaveInteractive(action, source)` on the target and
 * pass `WeaveInteraction(source, indication)` to the [WeaveSurface] inside it.
 */
@Immutable
public class WeaveInteraction(public val source: InteractionSource, public val indication: WeaveIndication)

/**
 * The gesture and accessibility semantics of [action], with no visuals of its own (a [WeaveSurface] draws
 * the press). The only place Weave components get taps from: they never call `clickable`, `toggleable` or
 * `selectable` themselves.
 */
public fun Modifier.weaveInteractive(action: WeaveAction, source: MutableInteractionSource, enabled: Boolean = true): Modifier =
    when (action) {
        is WeaveAction.Click -> if (action.onLongClick != null) {
            combinedClickable(
                interactionSource = source, indication = null, enabled = enabled, onClickLabel = action.label,
                role = action.role, onLongClick = action.onLongClick, onClick = action.onClick,
            )
        } else {
            clickable(source, indication = null, enabled = enabled, onClickLabel = action.label, role = action.role, onClick = action.onClick)
        }
        is WeaveAction.Toggle -> toggleable(action.value, source, indication = null, enabled = enabled, role = action.role, onValueChange = action.onValueChange)
        is WeaveAction.Select -> selectable(action.selected, source, indication = null, enabled = enabled, role = action.role, onClick = action.onClick)
    }

/** The animated values one press draws: layer scale, ripple spread (0..1 of the reach) and opacity, and where the finger went down. */
@Stable
internal class PressVisuals {
    val scale = Animatable(1f)
    val spread = Animatable(0f)
    val alpha = Animatable(0f)
    val origin = mutableStateOf(Offset.Unspecified)
}

/** The press of everything that shows none (plain grounds, NoRipple controls): nothing to remember, nothing to collect. */
private val NoPress = PressVisuals()

/** Follows [interaction]'s presses with the theme's press scale and ripple. Reduce motion: no scale, no spread (the ripple only fades). */
@Composable
internal fun rememberPressVisuals(interaction: WeaveInteraction?): PressVisuals {
    if (interaction == null || interaction.indication == WeaveIndication.NoRipple) return NoPress
    val visuals = remember { PressVisuals() }
    val motion = Weave.motion
    // The press ripple, in the surface's content colour (0.14: one meaning, one alpha, every theme).
    val rippleAlpha = Weave.opacity.pressed
    val source = interaction.source
    // Read when a press needs them, never a key of the effect: a tap that changes the theme gets a new `motion` while
    // its ripple is still fading, and restarting the effect there would leave the ripple on screen for good.
    val spec by rememberUpdatedState(motion)
    val pressScale by rememberUpdatedState(if (interaction.indication == WeaveIndication.PressScale && !motion.reduced) Weave.theme.motion.pressScale else 1f)
    LaunchedEffect(source) {
        coroutineScope {
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        visuals.origin.value = i.pressPosition
                        launch { visuals.scale.animateTo(pressScale, spec.snappy()) }
                        launch { if (spec.reduced) visuals.spread.snapTo(1f) else { visuals.spread.snapTo(0f); visuals.spread.animateTo(1f, spec.enter()) } }
                        launch { visuals.alpha.animateTo(rippleAlpha, spec.color()) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch { visuals.scale.animateTo(1f, spec.snappy()) }
                        launch {
                            visuals.spread.animateTo(1f, if (spec.reduced) spec.snappy() else spec.enter())
                            visuals.alpha.animateTo(0f, spec.color())
                        }
                    }
                }
            }
        }
    }
    return visuals
}
