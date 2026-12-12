package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A text field: optional label above, the field on a control ground, and a helper or error line below.
 * One border: at rest a hairline in the border colour; on focus it grows and turns the focus colour (the
 * cursor matches it); an error turns it and the line below to danger. Helper and
 * error lines expand in and out. Focus given by code puts the cursor after the text.
 *
 * This is the boxed field of a form. Text edited where it is read (a title, notes, a checklist line) is a
 * [WeaveInlineTextField].
 *
 * @param value the text.
 * @param onValueChange called with the new text.
 * @param modifier applied to the column.
 * @param label a label above the field.
 * @param placeholder shown while the field is empty.
 * @param helper a hint under the field.
 * @param error an error under the field; replaces [helper] and turns the field red.
 * @param singleLine false for multi-line notes; the field grows with its lines.
 * @param minLines minimum visible lines when not single-line.
 * @param mono true for code, keys and numbers (mono type).
 * @param enabled false greys the field and blocks input.
 * @param leadingIcon an optional icon at the start of the field.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation e.g. `PasswordVisualTransformation()`.
 * @param trailing an optional slot at the end of the field: a `WeaveIconButton(ground = false)` (show password, clear)
 *   or a short unit ("kg"). It gets a square touch target and does not make the field taller.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    mono: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val borderTarget = when {
        error != null -> c.danger
        focused -> c.focusRing
        else -> c.border
    }
    val textColor = if (enabled) c.text else c.textDisabled
    val style = (if (mono) Weave.type.mono else Weave.type.body).copy(color = textColor)
    val shape = Weave.shapes.control
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(label) { WeaveText(it, style = Weave.type.label, color = c.textSecondary) }
        val cursor = rememberFieldCursor(value)
        BasicTextField(
            value = cursor.value(value),
            onValueChange = { cursor.change(it, onValueChange) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            textStyle = style,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            visualTransformation = visualTransformation,
            interactionSource = source,
            cursorBrush = SolidColor(c.focusRing),
            decorationBox = { inner ->
                // One border: the resting hairline grows and turns the focus (or danger) colour in place.
                WeaveSurface(
                    Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
                    shape = shape,
                    ground = c.surface,
                    border = borderTarget,
                    borderWidth = if (focused || error != null) Weave.space.space05 else Dp.Hairline,
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    // The insets belong to the parts, not the row: a trailing button reaches the field's edges with its
                    // whole touch target and leaves the field's height alone.
                    Row(
                        Modifier.fillMaxWidth().padding(start = Weave.space.space3),
                        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    ) {
                        WeaveVisible(leadingIcon) {
                            WeaveIcon(it, contentDescription = null, Modifier.padding(top = Weave.space.space3, end = Weave.space.space2, bottom = Weave.space.space3), tint = c.textSecondary, size = Weave.size.iconSm)
                        }
                        Box(Modifier.weight(1f).padding(top = Weave.space.space3, end = Weave.space.space3, bottom = Weave.space.space3)) {
                            // The placeholder leaves in the frame the first character lands: it never fades over typed text.
                            if (value.isEmpty() && placeholder != null) {
                                WeaveText(placeholder, style = style, color = c.textTertiary, maxLines = 1)
                            }
                            inner()
                        }
                        WeaveVisible(trailing) { slot ->
                            WeaveSurface(
                                Modifier.sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin),
                                contentColor = if (enabled) c.textSecondary else c.textDisabled,
                                contentAlignment = Alignment.Center,
                            ) { slot() }
                        }
                    }
                }
            },
        )
        WeaveVisible(error ?: helper) {
            WeaveText(it, style = Weave.type.caption, color = if (error != null) c.danger else c.textSecondary)
        }
    }
}

@Preview
@Composable
private fun WeaveTextFieldPreview() {
    WeavePreview { WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short") }
}

/**
 * A search field with a search icon and a clear button that appears once there is text: a pill with the text fields'
 * one border, a hairline at rest and the focus ring while typing. A control that only looks like it and opens a search
 * screen is the overload with `onClick`. With
 * [collapsible] it starts as a round search button and grows into the field when tapped: one pill that
 * widens from its start edge with the icon pinned inside it, while the text fades in. Growing is the answer to
 * the tap, so it does not ripple. Its close button clears
 * the query, then shrinks it back.
 *
 * @param query the search text.
 * @param onQueryChange called with the new text.
 * @param modifier applied to the field.
 * @param placeholder shown while empty.
 * @param collapsible true starts collapsed to an icon button.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    collapsible: Boolean = false,
) {
    val c = Weave.colors
    val motion = Weave.motion
    var opened by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    val open = opened || !collapsible
    val focus = remember { FocusRequester() }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val press = remember { MutableInteractionSource() }
    // The same pill from button to field: its width moves on snappy, what is written in it fades on enter.
    val width = animateFloatAsState(if (open) 1f else 0f, motion.snappy(), label = "weave-search-width")
    val fade = animateFloatAsState(if (open) 1f else 0f, motion.enter(), label = "weave-search-text")
    val showsField by remember { derivedStateOf { fade.value > 0f } }
    val pill = remember { ExpandingPill() }
    val round = Weave.space.space10 + Weave.space.space1
    val touch = Weave.size.touchMin
    WeaveSurface(
        modifier
            .pillSize(pill, round, touch) { width.value }
            .then(
                if (open) {
                    Modifier
                } else {
                    Modifier
                        .weaveInteractive(WeaveAction.Click({ opened = true }), press)
                        .semantics { contentDescription = placeholder }
                },
            ),
        shape = Weave.shapes.pill,
        ground = if (open) c.surfaceRaised else c.controlGround,
        // One border slot, as in WeaveTextField: the hairline grows into the focus ring. The round button has none.
        border = when {
            !open -> c.border.copy(alpha = 0f)
            focused -> c.focusRing
            else -> c.border
        },
        borderWidth = if (focused && open) Weave.space.space05 else Dp.Hairline,
    ) {
        Row(
            Modifier.pillContent(pill, round, touch) { width.value }.padding(start = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            // In the round button the icon is an icon button's, centred in the circle; it never moves from there.
            WeaveIcon(
                Weave.icons.search,
                contentDescription = null,
                Modifier.testTag(SEARCH_ICON_TAG),
                tint = if (open) c.textSecondary else c.text,
                size = if (collapsible) Weave.size.iconMd else Weave.size.iconSm,
            )
            if (showsField) {
                if (collapsible) LaunchedEffect(open) { if (open) focus.requestFocus() else focus.freeFocus() }
                Box(Modifier.weight(1f).graphicsLayer { alpha = fade.value }) {
                    if (query.isEmpty()) WeaveText(placeholder, color = c.textTertiary, maxLines = 1)
                    val cursor = rememberFieldCursor(query)
                    BasicTextField(
                        cursor.value(query), { cursor.change(it, onQueryChange) }, Modifier.fillMaxWidth().focusRequester(focus), enabled = open,
                        textStyle = Weave.type.body.copy(color = c.text), singleLine = true, cursorBrush = SolidColor(c.focusRing),
                        interactionSource = source,
                    )
                }
                // The close button sits at the far edge: it shows once the pill has grown past it, so the edge never cuts it.
                WeaveVisible(
                    query.takeIf { it.isNotEmpty() || collapsible },
                    Modifier.graphicsLayer { alpha = fade.value * ((width.value - CLOSE_SHOWS_FROM) / (1f - CLOSE_SHOWS_FROM)).coerceIn(0f, 1f) },
                ) {
                    WeaveIconButton(Weave.icons.close, "Clear search", onClick = {
                        if (query.isEmpty()) opened = false
                        onQueryChange("")
                    }, ground = false, tint = c.textSecondary)
                }
            }
        }
    }
}

/** The full width of a pill that is growing from a round button, shared by the pill and its content while measuring. */
private class ExpandingPill {
    var full = 0
}

/** Sizes the pill: [openness] 0 is a [round] circle, 1 the whole width. The row around it keeps [touch]'s height throughout. */
private fun Modifier.pillSize(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier = layout { measurable, constraints ->
    val small = round.roundToPx()
    pill.full = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(constraints.minWidth, small * UNBOUNDED_FIELD)
    val w = lerp(small, pill.full, openness().coerceIn(0f, 1f))
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = 0))
    val h = maxOf(placeable.height, touch.roundToPx())
    layout(w, h) { placeable.place(0, (h - placeable.height) / 2) }
}

/** Lays the content out at the full width, cut off by the pill: growing uncovers the text, which never reflows or moves. */
private fun Modifier.pillContent(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = pill.full, maxWidth = pill.full, minHeight = 0))
    val h = lerp(round.roundToPx(), maxOf(placeable.height, touch.roundToPx()), openness().coerceIn(0f, 1f))
    layout(constraints.maxWidth, h) { placeable.place(0, (h - placeable.height) / 2) }
}

/** How open the pill of a search field is when its close button, inside the far edge, starts to show. */
private const val CLOSE_SHOWS_FROM = 0.95f

/** How many times its round size an open search field is where nothing bounds its width (a scrolling row). */
private const val UNBOUNDED_FIELD = 6

/** Test tag of the icon that stays put while [WeaveSearchField] opens. */
internal const val SEARCH_ICON_TAG = "weave-search-icon"

@Preview
@Composable
private fun WeaveSearchFieldPreview() {
    WeavePreview { WeaveSearchField("", {}) }
}

/**
 * A search field that only opens a search screen: the same pill, border, icon and placeholder as the field, but a tap
 * calls [onClick] instead of bringing up the keyboard. Use it at the top of a browse screen; never draw one by hand.
 *
 * @param onClick called on tap: open the search screen.
 * @param modifier applied to the field.
 * @param placeholder what can be searched.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSearchField(onClick: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search") {
    val c = Weave.colors
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.TonalRipple,
        modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        ground = c.surfaceRaised,
        border = c.border,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.padding(start = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            WeaveIcon(Weave.icons.search, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm)
            WeaveText(placeholder, Modifier.weight(1f), style = Weave.type.body, color = c.textTertiary, maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun WeaveSearchFieldTriggerPreview() {
    WeavePreview { WeaveSearchField(onClick = {}, placeholder = "Search tasks and projects") }
}

/**
 * An on/off switch. The thumb slides with a spring and the track takes its colour as the thumb crosses it; turning it gives a
 * toggle haptic. No ripple. A disabled switch keeps showing its state, muted.
 *
 * @param checked whether it is on.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the switch (a full touch target).
 * @param enabled false mutes it and ignores taps.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val trackH = Weave.space.space5
    val trackW = Weave.space.space10 - Weave.space.space1
    val thumb = trackH - Weave.space.space1
    val inset = Weave.space.space05
    val shape = Weave.shapes.pill
    // One progress drives the thumb and the track: the colour is as far across as the thumb is, never behind it.
    val position = animateFloatAsState(if (checked) 1f else 0f, motion.snappy(), label = "weave-switch")
    val on by animateWeaveColor(if (enabled) c.accent else c.accentSubtle)
    val off = c.borderStrong
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            // As wide as it looks, so it lines up with the content edge of its row; Compose extends the touch
            // target sideways to the minimum on its own.
            .size(trackW, Weave.size.touchMin)
            // NoRipple: the thumb sliding across is the feedback.
            .weaveInteractive(WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Switch), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(trackW, trackH).drawWithCache {
                val track = shape.createOutline(size, layoutDirection, this)
                onDrawBehind { drawOutline(track, lerp(off, on, position.value.coerceIn(0f, 1f))) }
            },
        ) {
            WeaveSurface(
                Modifier
                    .offset { IntOffset(lerp(inset.toPx(), (trackW - thumb - inset).toPx(), position.value).roundToInt(), 0) }
                    .align(Alignment.CenterStart)
                    .size(thumb),
                shape = shape,
                ground = if (enabled) c.onAccent else c.background,
            ) {}
        }
    }
}

@Preview
@Composable
private fun WeaveSwitchPreview() {
    WeavePreview { WeaveSwitch(checked = true, onCheckedChange = {}) }
}

/**
 * A checkbox, optionally with a label that is part of the touch target. The box fills and the check
 * fades in, with a toggle haptic; that is the feedback, so it does not ripple.
 *
 * @param checked whether it is ticked.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the row.
 * @param label optional text after the box.
 * @param enabled false mutes it and ignores taps.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val on = if (enabled) c.accent else c.textDisabled
    // NoRipple: the box filling is the feedback. The row (box and label) is the touch target.
    WeaveSurface(
        WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Checkbox),
        WeaveIndication.NoRipple,
        modifier.heightIn(min = Weave.size.touchMin),
        enabled = enabled,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveSurface(
                Modifier.size(Weave.size.iconMd),
                shape = Weave.shapes.indicator,
                ground = if (checked) on else Color.Transparent,
                border = if (checked) on else c.borderStrong,
                borderWidth = Weave.space.space05,
                contentAlignment = Alignment.Center,
            ) {
                WeaveIcon(Weave.icons.check, contentDescription = null, tint = if (checked) c.onAccent else Color.Transparent, size = Weave.size.iconSm)
            }
            WeaveVisible(label) { WeaveText(it, color = if (enabled) c.text else c.textDisabled) }
        }
    }
}

@Preview
@Composable
private fun WeaveCheckboxPreview() {
    WeavePreview { WeaveCheckbox(checked = true, onCheckedChange = {}, label = "Don't ask again") }
}

/**
 * A single-choice list: one row per option, with a check on the chosen one and an optional subtitle. Moving the
 * choice gives a haptic tick.
 * Renders as its own grouped card; do not wrap inside `WeaveGroup`.
 *
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option.
 * @param label the text for an option.
 * @param modifier applied to the group.
 * @param subtitle an optional second line for an option.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun <T : Any> WeaveRadioList(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    subtitle: (T) -> String? = { null },
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    // Single owner: the old check clears before the new one lights.
    val selection = rememberWeaveSelection(selected)
    WeaveGroupLayout(modifier) {
        options.forEach { option -> item(option) {
            val isSelected = option == selected
            WeaveListRow(
                title = label(option),
                modifier = Modifier.semantics { this.selected = isSelected },
                subtitle = subtitle(option),
                trailing = {
                    WeaveIcon(Weave.icons.check, contentDescription = null, tint = { selection.color(option, on = c.accentText, off = Color.Transparent) })
                },
                onClick = { if (option != selected) haptics.tick(); onSelect(option) },
            )
        } }
    }
}

@Preview
@Composable
private fun WeaveRadioListPreview() {
    WeavePreview { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }) }
}

/**
 * A selectable chip for filters and tags. Selected chips take the accent's soft fill; a tap gives a haptic tick.
 *
 * @param text the label.
 * @param selected whether it is on.
 * @param onClick called on tap (toggle it).
 * @param modifier applied to the chip.
 * @param icon an optional leading icon, in the label's colour.
 * @param leading an optional slot before the label for something with its own colour: a project's dot, a small avatar.
 *   For a plain icon use [icon], which follows the selection.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val group = LocalChipSelection.current
    val key = group?.member(selected)
    val label: @Composable (ColorProducer?) -> Unit = { ink ->
        Row(
            Modifier.padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveVisible(leading) { it() }
            WeaveVisible(icon) {
                if (ink == null) WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) else WeaveIcon(it, contentDescription = null, tint = ink, size = Weave.size.iconSm)
            }
            if (ink == null) WeaveText(text, style = Weave.type.label, maxLines = 1) else WeaveText(text, ink, style = Weave.type.label, maxLines = 1)
        }
    }
    val action = WeaveAction.Select(selected, { if (group == null || !selected) haptics.tick(); onClick() }, Role.Checkbox)
    val size = modifier.heightIn(min = Weave.space.space8)
    // NoRipple: the fill changing is the feedback (a ripple on top read as a second highlight).
    if (group != null && key != null) {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            ground = { group.color(key, c.accentSubtle, Color.Transparent) },
            modifier = size,
            shape = Weave.shapes.pill,
            border = { group.color(key, c.accentSubtle, c.border) },
            contentAlignment = Alignment.CenterStart,
        ) { label { group.color(key, c.accentText, c.textSecondary) } }
    } else {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            size,
            shape = Weave.shapes.pill,
            ground = if (selected) c.accentSubtle else Color.Transparent,
            border = if (selected) c.accentSubtle else c.border,
            contentColor = if (selected) c.accentText else c.textSecondary,
            contentAlignment = Alignment.CenterStart,
        ) { label(null) }
    }
}

@Preview
@Composable
private fun WeaveChipPreview() {
    WeavePreview { WeaveChip("Today", selected = true, onClick = {}) }
}

/**
 * A row of chips that scrolls sideways, padded to the screen gutter (filter rows). With [singleChoice] the
 * chips are one-of-many: the old chip clears before the new one lights, so two never look selected at once.
 *
 * @param modifier applied to the row.
 * @param singleChoice true when exactly one chip is selected at a time.
 * @param content the chips.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChipRow(modifier: Modifier = Modifier, singleChoice: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val group = if (singleChoice) rememberSelectionGroup() else null
    CompositionLocalProvider(LocalChipSelection provides group) {
        Row(
            modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(PaddingValues(horizontal = Weave.space.screenGutter)),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** The single-choice group of the [WeaveChipRow] a chip sits in, if any. */
private val LocalChipSelection = staticCompositionLocalOf<SelectionGroup?> { null }

@Preview
@Composable
private fun WeaveChipRowPreview() {
    WeavePreview { WeaveChipRow(singleChoice = true) { WeaveChip("All", true, {}); WeaveChip("Open", false, {}) } }
}

/**
 * A segmented control: two to four equal options on a track; the selected pill glides between them,
 * with a haptic tick. For more than four use a single-choice [WeaveChipRow] or [WeaveTabs]: the labels no longer fit.
 *
 * @param options the option labels, two to four.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the control.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    // One progress drives the pill and the labels: a label is lit by how much of the pill sits under it,
    // so the colour can never lag or lead the pill.
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-segmented-pill")
    val (pillGround, trackGround) = segmentedGrounds(c, Weave.mode.isDark)
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin - Weave.space.space1),
        shape = Weave.shapes.pill,
        ground = trackGround,
    ) {
        Box(Modifier.fillMaxSize().padding(Weave.space.space05)) {
            // The pill always sits above its track (lighter); Raised adds the hairline under "borders" and the
            // small shadow under "shadows".
            WeaveSurface(
                Modifier.cellMark(options.size, { position.value }).testTag(SELECTION_MARK_TAG).fillMaxHeight(),
                shape = Weave.shapes.pill,
                ground = pillGround,
                lift = WeaveLift.Raised,
            ) {}
            WeaveEqualWidthRow(Modifier.fillMaxWidth().fillMaxHeight()) {
                WeaveForEach(options.withIndex().toList(), key = { it.index }) { (i, text) ->
                    val source = remember { MutableInteractionSource() }
                    // NoRipple: the pill gliding is the feedback.
                    Box(
                        Modifier.fillMaxHeight().weaveInteractive(WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source),
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveText(
                            text,
                            { lerp(c.textSecondary, c.accentText, (1f - abs(position.value - i)).coerceIn(0f, 1f)) },
                            Modifier.padding(horizontal = Weave.space.space1),
                            style = Weave.type.label,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The selected pill and the track of [WeaveSegmented]. The pill is always the lighter, so it reads as raised, and the
 * track is never the ground it lies on: a screen, a group's surface or a sheet. Dark: `skeleton` on `controlGround`.
 * Light: the lightest ground on the darkest one (`controlGround`, or `surfaceOverlay` in a theme whose controls are white).
 */
internal fun segmentedGrounds(c: WeaveColors, dark: Boolean): Pair<Color, Color> {
    if (dark) return c.skeleton to c.controlGround
    val grounds = listOf(c.surface, c.controlGround, c.surfaceOverlay)
    return grounds.maxBy { it.luminance() } to grounds.minBy { it.luminance() }
}

@Preview
@Composable
private fun WeaveSegmentedPreview() {
    WeavePreview { WeaveSegmented(listOf("Day", "Week", "Month"), 1, {}) }
}
