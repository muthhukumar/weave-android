package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalChipSelection
import com.muthukumar.weave.weaveInteractive


/**
 * A chip: one filter or tag the person can turn on and off. Selected it takes the accent's soft fill; a tap gives a
 * haptic tick. With [onRemove] it becomes an input chip — a value that is in a field or a list and can be taken
 * away — and grows a × at its end with its own target and its own name ("Remove Design").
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
 *   still shows the selected fill.
 * @param onRemove called when the × is tapped, or when a focused chip gets Backspace or Delete; null for a chip that
 *   stays.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["chip", "filter", "tag", "removable", "input chip", "facet", "selected"],
)
@WeaveChanged("0.2.0", "Adds `enabled` and `onRemove`: a removable input chip with its own 48dp × and keyboard removal.")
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
) {
    val haptics = Weave.haptics
    val c = Weave.colors
    val group = LocalChipSelection.current
    val key = group?.member(selected)
    val row = LocalChipRow.current
    val removable = onRemove != null
    // The pill keeps the size it has always had; the tap target around it is as tall as any control, so a chip is as
    // easy to hit as anything else while nothing about its look changes.
    val touch = Weave.size.touchMin
    val corner = Weave.space.space3
    val glyph = Weave.size.iconSm
    val shapes = Weave.shapes
    val reach = with(LocalDensity.current) { touch.roundToPx() }
    // The pill's own size, measured this pass: the target takes up only what is over it.
    val natural = remember { PillSize() }
    // Where focus goes when this chip is removed from the keyboard: the row knows the chips around it.
    val member = remember { ChipFocusMember() }
    // What this chip is between two layouts of its row, which follows it as it moves.
    val cell = remember { Any() }
    if (row != null && removable) {
        DisposableEffect(row, member) {
            row.join(member)
            onDispose { row.leave(member) }
        }
    }
    val tick = if (group == null || !selected) haptics else null
    val action = WeaveAction.Select(selected, { tick?.tick(); onClick() }, Role.Checkbox)
    val source = remember { MutableInteractionSource() }
    val keyboard = Modifier.then(if (row != null) Modifier.focusRequester(member.requester) else Modifier).onKeyEvent { event ->
        if (onRemove == null || event.type != KeyEventType.KeyDown) return@onKeyEvent false
        if (event.key != Key.Backspace && event.key != Key.Delete) return@onKeyEvent false
        // The chip after this one takes the focus before this one goes, so a row can be emptied from the keyboard;
        // the last chip hands it back to the one before it.
        row?.nextAfter(member)?.requester?.requestFocus()
        onRemove.invoke()
        true
    }
    val pill = @Composable {
        ChipPill(
            text = text,
            icon = icon,
            leading = leading,
            removable = removable,
            enabled = enabled,
            selected = selected,
            action = if (removable) null else action,
            interaction = source,
            ink = inkOf(group, key, enabled),
            shape = shapes.pill,
            natural = natural,
            modifier = Modifier.heightIn(min = Weave.space.space8),
        )
    }
    Layout(
        modifier = Modifier.chipCell(cell),
        content = {
            // A chip with a × grows a target as tall as a control, because the × sits inside the pill and the two targets
            // would otherwise share the pill's own small body. Without one the pill is the target, as it always was.
            if (removable) {
                Box(
                    modifier.then(keyboard).then(Modifier.heightIn(min = touch).widthIn(min = touch)).then(Modifier.weaveInteractive(action, source, enabled)),
                    contentAlignment = Alignment.TopStart,
                    content = { pill() },
                )
            } else {
                ChipPill(
                    text = text,
                    icon = icon,
                    leading = leading,
                    removable = false,
                    enabled = enabled,
                    selected = selected,
                    action = action,
                    interaction = source,
                    ink = inkOf(group, key, enabled),
                    shape = shapes.pill,
                    natural = natural,
                    modifier = modifier.heightIn(min = Weave.space.space8).then(keyboard),
                )
            }
            if (onRemove != null) ChipRemove(label = removeLabelOf(text), enabled = enabled, ink = inkOf(group, key, enabled), onRemove = onRemove)
        },
    ) { measurables, constraints ->
        val face = measurables[0].measure(constraints)
        val removal = measurables.getOrNull(1)?.measure(Constraints.fixed(reach, reach))
        // With a × the node is the pill inside the target; without one the node is the pill itself.
        val width = if (removable && natural.width in 1..face.width) natural.width else face.width
        val height = if (removable && natural.height in 1..face.height) natural.height else face.height
        // The × sits with its middle on the glyph the pill leaves room for: half a glyph and the pill's end inset in
        // from its edge. Its 48dp is wider than that, so 4dp of it hangs past the chip — half the 8dp the row leaves
        // between two chips.
        val end = (corner + glyph / 2 + touch / 2).roundToPx()
        layout(width, height) {
            face.place(0, 0)
            removal?.place(width - end, (height - reach) / 2)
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
    icon: ImageVector?,
    leading: (@Composable () -> Unit)?,
    removable: Boolean,
    enabled: Boolean,
    selected: Boolean,
    action: WeaveAction?,
    interaction: InteractionSource,
    ink: ColorProducer?,
    shape: Shape,
    modifier: Modifier,
    natural: PillSize,
) {
    val c = Weave.colors
    val label: @Composable (ColorProducer?) -> Unit = { ink ->
        Row(
            Modifier.padding(horizontal = Weave.space.space3).heightIn(min = Weave.space.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveVisible(leading) { it() }
            WeaveVisible(icon) {
                if (ink == null) WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) else WeaveIcon(it, contentDescription = null, tint = ink, size = Weave.size.iconSm)
            }
            if (ink == null) WeaveText(text, style = Weave.type.label, maxLines = 1) else WeaveText(text, ink, style = Weave.type.label, maxLines = 1)
            // Room for the × that the chip draws over the end of the pill.
            if (removable) Spacer(Modifier.width(Weave.size.iconSm))
        }
    }
    val ground = if (selected) c.accentSubtle else Color.Transparent
    val border = if (selected) c.accentSubtle else c.border
    val content = if (!enabled) c.textDisabled else if (selected) c.accentText else c.textSecondary
    val drawn = modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        natural.width = placeable.width
        natural.height = placeable.height
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    if (action != null) {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            drawn,
            enabled = enabled,
            shape = shape,
            ground = ground,
            border = border,
            contentColor = content,
            contentAlignment = Alignment.CenterStart,
        ) { label(ink) }
    } else {
        WeaveSurface(
            drawn,
            shape,
            ground,
            content,
            border = border,
            contentAlignment = Alignment.CenterStart,
            // The ring and the pointer's layer belong to the pill, which is the shape a person sees lit.
            interaction = WeaveInteraction(interaction, WeaveIndication.NoRipple),
        ) { label(ink) }
    }
}

/** The pill's own size, measured while it lays out: what the chip's target is built around. */
@Stable
private class PillSize {
    var width: Int = 0
    var height: Int = 0
}

/** What the × says: "Remove Design", or "Remove" for a chip with no label of its own. */
private fun removeLabelOf(text: String): String = if (text.isBlank()) "Remove" else "Remove $text"

/** The ink of a chip's label and glyphs as the row's single choice moves, or null to inherit the surface's own ink. */
@Composable
private fun inkOf(group: SelectionGroup?, key: Any?, enabled: Boolean): ColorProducer? {
    val c = Weave.colors
    if (group == null || key == null) return null
    val on = if (enabled) c.accentText else c.textDisabled
    val off = if (enabled) c.textSecondary else c.textDisabled
    return ColorProducer { group.color(key, on, off) }
}

/** The × of a removable chip: a 48dp target that says "Remove <text>", drawn as the chip's own close glyph. */
@Composable
private fun ChipRemove(label: String, enabled: Boolean, ink: ColorProducer?, onRemove: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.weaveInteractive(WeaveAction.Click(onRemove, label = label), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        if (ink == null) {
            WeaveIcon(Weave.icons.close, contentDescription = label, size = Weave.size.iconSm)
        } else {
            WeaveIcon(Weave.icons.close, contentDescription = label, tint = ink, size = Weave.size.iconSm)
        }
    }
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
