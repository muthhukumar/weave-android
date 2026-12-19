package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalChipSelection
import com.muthukumar.weave.weaveInteractive


/**
 * A chip: one filter or tag the person can turn on and off. Selected it fills with the accent colour and
 * `onAccent` ink on a matching border, and its leading tick opens on `snappy`; unselected it sits on `surface` with a
 * hairline border. A tap gives a haptic tick and the pill scales to 0.94 on the bouncy spring. With [onRemove] it becomes an input chip —
 * a value that is in a field or a list and can be taken away — and grows a × at its end with its own target and its
 * own name ("Remove Design").
 *
 * Use it for a filter row ([WeaveChipRow] with `singleChoice`) or for the values that were chosen. Don't use it for a
 * setting (that is [WeaveSwitch]) or for a label nobody can tap (that is [WeaveBadge]).
 *
 * A removable chip takes its taps on a 48dp target that reaches above, below and past the end of the pill it draws;
 * the pill itself keeps the size it has always had. The × has a 48dp target of its own, centred on its glyph. A tap on
 * the pill is only the chip, a tap on the × only the removal, and Backspace or Delete with a keyboard removes a focused
 * chip too.
 *
 * @param text the label.
 * @param selected whether it is on.
 * @param onClick called on tap (toggle it). A tap on the × never calls it.
 * @param modifier applied to the chip.
 * @param icon an optional leading icon, in the label's colour.
 * @param leading an optional slot before the label for something with its own colour: a project's dot, a small
 *   avatar. For a plain icon use [icon], which follows the selection.
 * @param enabled false greys it out and ignores taps, on the chip and on its ×. A disabled chip that is selected
 *   keeps a muted selected fill.
 * @param onRemove called when the × is tapped, or when a focused chip gets Backspace or Delete; null for a chip that
 *   stays.
 * @param count a number after the label, e.g. how many results a filter has: "Tasks 12". Null shows none, 0 is shown. A
 *   label too long for the chip ends in dots before it. A screen reader says "Tasks, 12".
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["chip", "filter", "tag", "removable", "input chip", "facet", "selected"],
)
@WeaveChanged("0.2.0", "Adds `count`, `enabled` and `onRemove`: a removable input chip with its own 48dp × and keyboard removal.")
@WeaveChanged("0.3.0", "Presses scale the pill to 0.94 on the bouncy spring.")
@Composable
public fun WeaveChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onRemove: (() -> Unit)? = null,
    count: Int? = null,
) {
    val haptics = Weave.haptics
    val c = Weave.colors
    val group = LocalChipSelection.current
    val key = group?.member(selected)
    val row = LocalChipRow.current
    // Where focus goes when this chip is removed from the keyboard: the row knows the chips around it.
    // It is also what the row follows this chip by, from one layout to the next.
    val member = remember { ChipFocusMember() }
    if (row != null && onRemove != null) {
        DisposableEffect(row, member) {
            row.join(member)
            onDispose { row.leave(member) }
        }
    }
    val tick = if (group == null || !selected) haptics else null
    val action = WeaveAction.Select(selected, { tick?.tick(); onClick() }, Role.Checkbox)
    val source = remember { MutableInteractionSource() }
    val ink = inkOf(group, key, enabled)
    val pillHeight = Modifier.heightIn(min = Weave.space.space8)
    val number = count?.let { WeaveFormat.number(it.toDouble()) }
    val spoken = if (number == null) Modifier else Modifier.semantics { contentDescription = "$text, $number" }
    if (onRemove == null) {
        ChipPill(text, number, icon, leading, removable = false, enabled, selected, action, source, ink, modifier.chipCell(member).then(spoken).then(pillHeight))
        return
    }
    val keyboard = Modifier.focusRequester(member.requester).onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || (event.key != Key.Backspace && event.key != Key.Delete)) return@onKeyEvent false
        if (event.nativeKeyEvent.repeatCount == 0) {
            // The chip after this one takes the focus before this one goes, so a row can be emptied from the keyboard;
            // the last chip hands it back to the one before it.
            row?.nextAfter(member)?.requester?.requestFocus()
            onRemove()
        }
        true
    }
    val touch = Weave.size.touchMin
    val glyphMiddle = Weave.space.space3 + Weave.size.iconSm / 2
    val pill = remember { PillSize() }
    // The pill's 32dp can't hold two targets. So the chip is a 48dp target with the pill in its middle, and tells its
    // parent only the pill's size: a chip with a × stands in a row like one without.
    Layout(
        modifier = modifier
            .chipCell(member)
            .layout { measurable, constraints ->
                pill.minWidth = constraints.minWidth
                val target = measurable.measure(constraints.copy(minHeight = 0, maxHeight = maxOf(constraints.maxHeight, touch.roundToPx())))
                layout(constraints.constrainWidth(pill.width), constraints.constrainHeight(pill.height)) {
                    target.placeRelative(0, (pill.height - target.height) / 2)
                }
            }
            .then(keyboard)
            .then(spoken)
            .weaveInteractive(action, source, enabled),
        content = {
            ChipPill(text, number, icon, leading, removable = true, enabled, selected, action = null, source, ink, pillHeight)
            ChipRemove(if (text.isBlank()) "Remove" else "Remove $text", enabled, onRemove)
        },
    ) { measurables, constraints ->
        val reach = touch.roundToPx()
        val face = measurables[0].measure(constraints.copy(minWidth = pill.minWidth, minHeight = 0))
        pill.width = face.width
        pill.height = face.height
        val cross = measurables[1].measure(Constraints.fixed(reach, reach))
        val height = maxOf(face.height, reach)
        layout(maxOf(face.width, reach), height) {
            face.placeRelative(0, (height - face.height) / 2)
            cross.placeRelative(face.width - (glyphMiddle + touch / 2).roundToPx(), (height - reach) / 2)
        }
    }
}

/**
 * The pill itself, at the size its content gives it: the ground, the border and the label. In a single-choice row its
 * colours are animated frame by frame by the row's group and read while drawing; on its own the surface animates the
 * ground and the border from the colours it is given.
 */
@Composable
private fun ChipPill(
    text: String,
    number: String?,
    icon: ImageVector?,
    leading: (@Composable () -> Unit)?,
    removable: Boolean,
    enabled: Boolean,
    selected: Boolean,
    action: WeaveAction?,
    interaction: InteractionSource,
    ink: ColorProducer?,
    modifier: Modifier,
) {
    val shape = Weave.shapes.pill
    val c = Weave.colors
    val cross = Weave.size.iconSm + Weave.space.space1
    val label = @Composable {
        Box(contentAlignment = Alignment.CenterStart) {
            Row(
                Modifier
                    .padding(
                        start = Weave.space.space3,
                        end = Weave.space.space3 + if (removable) cross else Weave.space.space0,
                        top = Weave.space.space1 + Weave.space.space05,
                        bottom = Weave.space.space1 + Weave.space.space05,
                    )
                    .heightIn(min = Weave.space.space8 - (Weave.space.space1 + Weave.space.space05) * 2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveVisible(leading) { Box(Modifier.padding(end = Weave.space.space1)) { it() } }
                ChipTick(selected && icon == null && leading == null, ink)
                WeaveVisible(icon) { Box(Modifier.padding(end = Weave.space.space1)) { ChipGlyph(it, ink) } }
                if (number == null) ChipWords(text, ink) else ChipCount(text, number, ink)
            }
            if (removable) {
                Box(Modifier.matchParentSize().padding(end = Weave.space.space3), contentAlignment = Alignment.CenterEnd) { ChipGlyph(Weave.icons.close, ink) }
            }
        }
    }
    val ground = if (selected) (if (enabled) c.accent else c.accentSubtle) else c.surface
    val border = if (selected) (if (enabled) c.accent else c.border) else c.border
    val content = if (!enabled) c.textDisabled else if (selected) c.onAccent else c.textSecondary
    if (action != null) {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            modifier,
            enabled = enabled,
            shape = shape,
            ground = ground,
            border = border,
            contentColor = content,
            contentAlignment = Alignment.CenterStart,
            pressScale = CHIP_PRESS_SCALE,
        ) { label() }
    } else {
        WeaveSurface(
            modifier,
            shape,
            ground,
            content,
            border = border,
            contentAlignment = Alignment.CenterStart,
            interaction = WeaveInteraction(interaction, WeaveIndication.NoRipple, pressScale = CHIP_PRESS_SCALE),
        ) { label() }
    }
}

/** The leading tick of a selected chip; its width opens on `snappy` when the chip is selected. */
@Composable
internal fun ChipTick(selected: Boolean, ink: ColorProducer?, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    // Under reduce motion a width change has no travel: the tick is there or not, at once.
    if (motion.reduced) {
        if (selected) {
            Box(modifier.padding(end = Weave.space.space1)) {
                ChipGlyph(Weave.icons.check, ink)
            }
        }
        return
    }
    AnimatedVisibility(
        visible = selected,
        modifier = modifier,
        enter = expandHorizontally(motion.snappy(), expandFrom = Alignment.Start) + fadeIn(motion.color()),
        exit = shrinkHorizontally(motion.snappy(), shrinkTowards = Alignment.Start) + fadeOut(motion.color()),
    ) {
        Box(Modifier.padding(end = Weave.space.space1)) {
            ChipGlyph(Weave.icons.check, ink)
        }
    }
}

/**
 * The label and its [number], which keeps its room: a label too long for both ends in dots. Not a `weight`, which gives the
 * label nothing in a row that scrolls. The chip says both as one description.
 */
@Composable
private fun ChipCount(text: String, number: String, ink: ColorProducer?) {
    Layout(
        modifier = Modifier.clearAndSetSemantics { },
        content = {
            ChipWords(text, ink)
            ChipWords("\u00A0$number", ink)
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val count = measurables[1].measure(loose)
        val label = measurables[0].measure(loose.offset(horizontal = -count.width))
        val height = maxOf(label.height, count.height)
        layout(constraints.constrainWidth(label.width + count.width), constraints.constrainHeight(height)) {
            label.placeRelative(0, (height - label.height) / 2)
            count.placeRelative(label.width, (height - count.height) / 2)
        }
    }
}

/** Words of the chip in [ink], or in the surface's own content colour. */
@Composable
private fun ChipWords(words: String, ink: ColorProducer?, modifier: Modifier = Modifier) {
    if (ink == null) {
        WeaveText(words, modifier, style = Weave.type.label, maxLines = 1)
    } else {
        WeaveText(words, ink, modifier, style = Weave.type.label, maxLines = 1)
    }
}

/** A glyph of the chip in [ink], or in the surface's own content colour. */
@Composable
private fun ChipGlyph(icon: ImageVector, ink: ColorProducer?) {
    if (ink == null) {
        WeaveIcon(icon, contentDescription = null, size = Weave.size.iconSm)
    } else {
        WeaveIcon(icon, contentDescription = null, tint = ink, size = Weave.size.iconSm)
    }
}

/** How far a chip's pill scales while pressed. */
private const val CHIP_PRESS_SCALE = 0.94f

/** What a removable chip's two layouts tell each other: the pill's own size, and the width its parent insists on. */
private class PillSize {
    var width: Int = 0
    var height: Int = 0
    var minWidth: Int = 0
}

/** The ink of a chip's label and glyphs as the row's single choice moves, or null to inherit the surface's own ink. */
@Composable
private fun inkOf(group: SelectionGroup?, key: Any?, enabled: Boolean): ColorProducer? {
    val c = Weave.colors
    if (group == null || key == null) return null
    val on = if (enabled) c.onAccent else c.textDisabled
    val off = if (enabled) c.textSecondary else c.textDisabled
    return ColorProducer { group.color(key, on, off) }
}

/** The target over the × of a removable chip, which the pill draws: it says [label]. */
@Composable
private fun ChipRemove(label: String, enabled: Boolean, onRemove: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(Modifier.weaveInteractive(WeaveAction.Click(onRemove), source, enabled).semantics { contentDescription = label })
}

@Preview
@Composable
private fun WeaveChipPreview() {
    WeavePreview { WeaveChip("Today", selected = true, onClick = {}) }
}

@Preview
@Composable
private fun WeaveChipRemovablePreview() {
    WeavePreview { WeaveChip("Design", selected = true, onClick = {}, onRemove = {}) }
}
