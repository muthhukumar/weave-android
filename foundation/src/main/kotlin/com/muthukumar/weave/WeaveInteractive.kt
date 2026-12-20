package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.min

/** How a [WeaveSurface] answers a press. */
public enum class WeaveIndication {
    /**
     * The whole surface — ground, border, wash, shadow and its content — shrinks to the theme's press scale on
     * the bouncy spring, then springs back. A press never moves an edge more than 3 dp. A tonal wash in the
     * content colour fills the shape on `color`. For padded controls: buttons, icon buttons, FABs.
     */
    PressScale,

    /**
     * The wash only, no scale by default: list rows, thumbnails, menu items. Give [WeaveInteraction.pressScale]
     * (or [WeaveSurface]'s `pressScale`) to shrink the whole control subtly with the wash, as cards do.
     */
    TonalRipple,

    /**
     * No wash and no scale by default: switches, segmented controls, tabs, nav items, calendar cells. Their
     * state motion is the feedback; a [WeaveInteraction.pressScale] still scales without a wash, as chips do.
     */
    NoRipple,
}

/**
 * The kind of single choice a [WeaveAction.Select] is: it decides the role TalkBack announces and how "selected"
 * is read out.
 */
public enum class WeaveSelectRole {
    /** One choice among a few, read as a radio button ("Day, radio button, selected"). */
    Radio,

    /** A tab: read as a tab, which announces its own selected state. */
    Tab,

    /**
     * One row of a list or a menu that is the chosen one, e.g. the selected sort order. Read as a radio button with
     * its selected state; it adds no second "selected" of its own, so TalkBack says it once.
     */
    Option,
}

/** What a tap on a [WeaveSurface] means. Each maps to one Compose gesture with its accessibility semantics. */
@Immutable
public sealed interface WeaveAction {
    /**
     * A button: [onClick] on tap, [onLongClick] on long press (and on a secondary, right click when a pointer is
     * present), [onDoubleClick] on a double tap. [label] is read by TalkBack ("Delete").
     */
    public class Click(
        public val onClick: () -> Unit,
        public val role: Role? = Role.Button,
        public val label: String? = null,
        public val onLongClick: (() -> Unit)? = null,
        public val onDoubleClick: (() -> Unit)? = null,
    ) : WeaveAction

    /** An on/off control (checkbox, switch). */
    public class Toggle(public val value: Boolean, public val onValueChange: (Boolean) -> Unit, public val role: Role) : WeaveAction

    /** A checkbox that is on, off or partly on ("some items selected"). Read as a checkbox with its mixed state. */
    public class TriState(public val state: ToggleableState, public val onClick: () -> Unit) : WeaveAction

    /** One choice among several (tab, segment, radio, nav item). */
    public class Select(public val selected: Boolean, public val onClick: () -> Unit, public val role: Role) : WeaveAction {
        /** A choice by [role]: a radio button, a tab, or an option of a list or menu. */
        public constructor(selected: Boolean, onClick: () -> Unit, role: WeaveSelectRole = WeaveSelectRole.Radio) :
            this(selected, onClick, role.let { if (it == WeaveSelectRole.Tab) Role.Tab else Role.RadioButton })
    }

    /** Something that opens and closes in place (a section, a filter panel): button semantics plus expand/collapse. */
    public class Expand(public val expanded: Boolean, public val onExpandedChange: (Boolean) -> Unit) : WeaveAction
}

/**
 * The press visuals of a surface whose gesture lives on another node, e.g. an icon button whose 48dp touch
 * target is bigger than its visible circle: put `Modifier.weaveInteractive(action, source)` on the target and
 * pass `WeaveInteraction(source, indication, pressScale)` to the [WeaveSurface] inside it.
 *
 * @param source the interaction source the gesture reports to.
 * @param indication how the surface answers a press.
 * @param pressScale optional per-control scale while pressed, overriding the theme's press scale; on
 *   [WeaveIndication.TonalRipple] and [WeaveIndication.NoRipple] it opts the surface into scaling too. Null uses
 *   the theme's press scale for [WeaveIndication.PressScale] and no scale for the other indications.
 */
@Immutable
public class WeaveInteraction(
    public val source: InteractionSource,
    public val indication: WeaveIndication,
    public val pressScale: Float? = null,
)

/**
 * The gesture and accessibility semantics of [action], with no press visuals of its own (a [WeaveSurface] draws
 * the press). The only place Weave components get taps from: they never call `clickable`, `toggleable`,
 * `triStateToggleable` or `selectable` themselves.
 *
 * Give [focusShape] only to a control whose tap lives on a node that is not a [WeaveSurface] (a segment, a tab, a
 * switch): that node then draws the keyboard focus ring and the pointer hover layer itself, in that shape — the
 * shape a person sees selected or pressed. Leave it null when a [WeaveSurface] with the same [source] draws them:
 * one node draws the ring, so no control ever shows two rings or two hover layers.
 *
 * @param action what the tap means; its semantics (role, selected, checked, expanded) come from it.
 * @param source the interaction source the gesture reports to, and the one a [WeaveSurface] draws press, focus and
 *   hover from.
 * @param enabled false ignores taps, hover and focus.
 * @param focusShape the shape this node draws the focus ring and hover layer in, or null for none.
 */
@Composable
public fun Modifier.weaveInteractive(
    action: WeaveAction,
    source: MutableInteractionSource,
    enabled: Boolean = true,
    focusShape: Shape? = null,
): Modifier {
    // Every piece starts from an empty Modifier: the caller's modifiers are added exactly once, at the end, so a padding
    // or a clip of the caller's cannot be applied twice (which would change the node's size).
    val gesture = when (action) {
        is WeaveAction.Click -> Modifier.click(action, source, enabled)
        is WeaveAction.Toggle -> Modifier.toggleable(action.value, source, indication = null, enabled = enabled, role = action.role, onValueChange = action.onValueChange)
        is WeaveAction.TriState -> Modifier.triStateToggleable(action.state, source, indication = null, enabled = enabled, role = Role.Checkbox, onClick = action.onClick)
        is WeaveAction.Select -> Modifier.selectable(action.selected, source, indication = null, enabled = enabled, role = action.role, onClick = action.onClick)
        is WeaveAction.Expand -> Modifier.expandGesture(action, source, enabled)
    }
    val ring = if (focusShape == null) Modifier else Modifier.weaveFocusRing(focusShape, source)
    return then(ring).then(gesture)
}

/** A click, with a long press, a double tap or a secondary (right) click when the action has them. */
@Composable
private fun Modifier.click(action: WeaveAction.Click, source: MutableInteractionSource, enabled: Boolean): Modifier {
    val long = action.onLongClick
    val twice = action.onDoubleClick
    // Kept out of the pointer input's keys: a new lambda on every recomposition must not restart the gesture.
    val longNow = rememberUpdatedState(long)
    val gesture = if (long != null || twice != null) {
        this.combinedClickable(
            interactionSource = source, indication = null, enabled = enabled,
            onClickLabel = action.label, role = action.role,
            onLongClick = long, onDoubleClick = twice, onClick = action.onClick,
        )
    } else {
        this.clickable(source, indication = null, enabled = enabled, onClickLabel = action.label, role = action.role, onClick = action.onClick)
    }
    // A secondary click is the pointer's long press. It is always taken here, or it would arrive as a click; the action
    // only has something to open when it has a long press. It sits inside the tap, at the end of this node's chain, so
    // it runs after a child's own action (which wins) and before this node's click sees the press.
    return gesture.then(Modifier.secondaryClick(enabled) { longNow.value?.invoke() })
}

/**
 * Takes a secondary (right) click and calls [onLongClick] once, so the same press can never also click. It works in the
 * main pass, innermost first, like a tap: an event a child already took is left alone, and a press released outside
 * the surface opens nothing.
 */
private fun Modifier.secondaryClick(enabled: Boolean, onLongClick: () -> Unit): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitPointerEventScope {
        while (true) {
            val press = awaitPointerEvent(PointerEventPass.Main)
            if (press.type != PointerEventType.Press || !press.buttons.isSecondaryPressed) continue
            if (press.changes.any { it.isConsumed }) continue
            press.changes.forEach { it.consume() }
            var at = press.changes.first().position
            var taken = true
            while (true) {
                val next = awaitPointerEvent(PointerEventPass.Main)
                if (next.changes.any { it.isConsumed }) taken = false
                next.changes.forEach { it.consume() }
                next.changes.firstOrNull()?.let { at = it.position }
                if (next.changes.none { it.pressed }) break
            }
            if (taken && Rect(Offset.Zero, Size(size.width.toFloat(), size.height.toFloat())).contains(at)) onLongClick()
        }
    }
}

/** A button that opens and closes: button semantics plus the expand and collapse actions a screen reader offers. */
private fun Modifier.expandGesture(action: WeaveAction.Expand, source: MutableInteractionSource, enabled: Boolean): Modifier =
    this.clickable(
        interactionSource = source, indication = null, enabled = enabled,
        onClickLabel = if (action.expanded) "Collapse" else "Expand", role = Role.Button,
    ) { action.onExpandedChange(!action.expanded) }
        .semantics {
            stateDescription = if (action.expanded) "Expanded" else "Collapsed"
            if (enabled) {
                if (action.expanded) {
                    collapse { action.onExpandedChange(false); true }
                } else {
                    expand { action.onExpandedChange(true); true }
                }
            }
        }

/**
 * The focus ring and hover layer of a node that is not a [WeaveSurface], in [shape]: the ring replaces the outline
 * while a keyboard focuses the node, the hover layer follows the pointer, both read while drawing.
 */
@Composable
private fun Modifier.weaveFocusRing(shape: Shape, source: InteractionSource): Modifier {
    val visuals = rememberFocusVisuals(source)
    val ring = Weave.colors.focusRing
    val ink = Weave.contentColor
    val focusWidth = Weave.stroke.focus
    return this.then(
        Modifier.drawWithCache {
        // Never wider than half the shorter side: a ring on a tiny cell stays a ring, not a filled shape.
        val width = (focusWidth.toPx() * visuals.width.value).coerceIn(0f, min(size.width, size.height) / 2f)
        val outline = shape.createOutline(size, layoutDirection, this)
        val inner = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
        onDrawBehind {
            val hover = visuals.hover.value
            if (hover > 0f) drawOutline(outline, ink.copy(alpha = hover * ink.alpha))
            val lit = visuals.color.value
            if (lit > 0f && width > 0f) {
                translate(width / 2, width / 2) { drawOutline(inner, ring.copy(alpha = ring.alpha * lit), style = Stroke(width)) }
            }
        }
        },
    )
}

/**
 * The animated values of one node's focus ring and hover layer: `color` (0…1) fades the ring in, `width` (0…1)
 * grows it, `hover` is the hover layer's alpha. They are read while drawing, so neither focus nor hover
 * recomposes the content.
 *
 * A source of null (a surface without an action) gets nothing to remember and nothing to collect.
 */
@Stable
internal class FocusVisuals {
    val color = Animatable(0f)
    val width = Animatable(0f)
    val hover = Animatable(0f)

    /** How many times the source was collected; more than once means an effect restarted and could lose an event. */
    internal var collections = 0
}

/** What everything without an action draws: no state, no coroutine, nothing. */
private val NoFocus = FocusVisuals()

/** True when a keyboard, not a finger, is in charge of the screen: what makes a focus ring visible. */
private fun keyboardVisible(inputMode: InputMode): Boolean = inputMode == InputMode.Keyboard

/**
 * Follows [source]'s focus and hover. The ring is shown for a keyboard only, read from the input mode as it is now,
 * so touching the screen hides it; the hover layer needs a pointer and fades out when one goes away or a finger
 * takes over.
 */
@Composable
internal fun rememberFocusVisuals(source: InteractionSource?): FocusVisuals {
    if (source == null) return NoFocus
    val visuals = remember { FocusVisuals() }
    // Read as they are when a layer changes, never keys of the effect: a source has no replay, so restarting the
    // collector for a theme or a pointer change would lose the event that came with it and leave its layer on screen.
    val motion by rememberUpdatedState(Weave.motion)
    val pointer by rememberUpdatedState(Weave.window.pointer)
    val inputMode by rememberUpdatedState(LocalInputModeManager.current)
    val hoverAlpha by rememberUpdatedState(Weave.opacity.hover)
    val focused = remember { mutableStateOf(false) }
    val hovered = remember { mutableStateOf(false) }
    LaunchedEffect(source) {
        coroutineScope {
            launch {
                visuals.collections++
                source.interactions.collect { i ->
                    when (i) {
                        is FocusInteraction.Focus -> focused.value = true
                        is FocusInteraction.Unfocus -> focused.value = false
                        is HoverInteraction.Enter -> hovered.value = true
                        is HoverInteraction.Exit -> hovered.value = false
                        else -> Unit
                    }
                }
            }
            launch {
                snapshotFlow { focused.value && keyboardVisible(inputMode.inputMode) }.distinctUntilChanged().collect { on ->
                    launch { visuals.color.animateTo(if (on) 1f else 0f, motion.color()) }
                    launch { visuals.width.animateTo(if (on) 1f else 0f, motion.snappy()) }
                }
            }
            launch {
                snapshotFlow { hovered.value && pointer }.distinctUntilChanged().collect { on ->
                    visuals.hover.animateTo(if (on) hoverAlpha else 0f, motion.color())
                }
            }
        }
    }
    return visuals
}

/** The animated values one press draws: the layer scale and the wash's opacity. */
@Stable
internal class PressVisuals {
    val scale = Animatable(1f)
    val alpha = Animatable(0f)
}

/** The press of everything that shows none (plain grounds, NoRipple controls): nothing to remember, nothing to collect. */
private val NoPress = PressVisuals()

/**
 * Follows [interaction]'s presses with the control's press scale (on [WeaveMotion.bouncy]) and wash, if its
 * [WeaveIndication] asks for either. [WeaveIndication.NoRipple] without a [WeaveInteraction.pressScale] draws
 * nothing; [WeaveInteraction.pressScale] scales any indication; a [WeaveIndication.TonalRipple] with a scale
 * does both. Reduce motion: no scale (the wash only fades). A quick tap still shows the wash: lifting before the
 * peak first reaches it, then fades.
 */
@Composable
internal fun rememberPressVisuals(interaction: WeaveInteraction?): PressVisuals {
    if (interaction == null) return NoPress
    val scales = interaction.indication == WeaveIndication.PressScale || interaction.pressScale != null
    val washes = interaction.indication != WeaveIndication.NoRipple
    if (!scales && !washes) return NoPress
    val visuals = remember { PressVisuals() }
    val motion = Weave.motion
    val washAlpha = Weave.opacity.pressed
    val source = interaction.source
    // Read when a press needs them, never a key of the effect: a tap that changes the theme gets a new `motion` while
    // its wash is still fading, and restarting the effect there would leave the wash on screen for good.
    val spec by rememberUpdatedState(motion)
    val scaleNow by rememberUpdatedState(
        if (motion.reduced || !scales) {
            1f
        } else {
            interaction.pressScale ?: if (interaction.indication == WeaveIndication.PressScale) Weave.theme.motion.pressScale else 1f
        },
    )
    val scalesNow by rememberUpdatedState(scales)
    val washesNow by rememberUpdatedState(washes)
    LaunchedEffect(source) {
        coroutineScope {
            var scaleJob: Job? = null
            var washJob: Job? = null
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        if (scalesNow) {
                            scaleJob?.cancel()
                            scaleJob = launch { visuals.scale.animateTo(scaleNow, spec.bouncy()) }
                        }
                        if (washesNow) {
                            washJob?.cancel()
                            washJob = launch { visuals.alpha.animateTo(washAlpha, spec.color()) }
                        }
                    }
                    is PressInteraction.Release -> {
                        if (scalesNow) {
                            scaleJob?.cancel()
                            scaleJob = launch { visuals.scale.animateTo(1f, spec.bouncy()) }
                        }
                        if (washesNow) {
                            washJob?.cancel()
                            washJob = launch {
                                if (visuals.alpha.value < washAlpha) visuals.alpha.animateTo(washAlpha, spec.color())
                                visuals.alpha.animateTo(0f, spec.color())
                            }
                        }
                    }
                    is PressInteraction.Cancel -> {
                        if (scalesNow) {
                            scaleJob?.cancel()
                            scaleJob = launch { visuals.scale.animateTo(1f, spec.bouncy()) }
                        }
                        if (washesNow) {
                            washJob?.cancel()
                            washJob = launch { visuals.alpha.animateTo(0f, spec.color()) }
                        }
                    }
                }
            }
        }
    }
    return visuals
}

/**
 * Scales this content to [pressScale] while [source] is pressed, for a control whose cell, ground and pill stay
 * still and only its ink answers a press (a segmented option, a tab, a nav destination). Never moves an edge more
 * than 3 dp; under reduce motion it stays at 1. Read while drawing, so a press never recomposes.
 */
@Composable
public fun Modifier.weavePressScale(source: InteractionSource, pressScale: Float): Modifier {
    val visuals = rememberPressVisuals(remember(source, pressScale) { WeaveInteraction(source, WeaveIndication.NoRipple, pressScale) })
    val travel = Weave.space.space1 + Weave.space.space05
    return this.graphicsLayer {
        val longer = maxOf(size.width, size.height)
        val requested = visuals.scale.value
        val capped = if (longer > 0f) maxOf(requested, 1f - travel.toPx() / longer) else requested
        scaleX = capped
        scaleY = capped
    }
}
