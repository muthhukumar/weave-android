package com.muthukumar.weave.components

import androidx.compose.ui.draw.rotate
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.Instant
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import java.time.DayOfWeek
import java.time.format.TextStyle as JavaTextStyle
import kotlin.math.roundToInt

/**
 * A text field: optional label above, the field on a control ground, and a helper or error line below.
 * One border: at rest a hairline in the border colour; on focus it grows and turns the focus colour (the
 * cursor matches it); an error turns it and the line below to danger. Helper and
 * error lines expand in and out.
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
    @WeaveAnimated enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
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
    val borderColor by snappyColor(borderTarget, "weave-field-border")
    val borderWidth by animateDpAsState(if (focused || error != null) Weave.space.space05 else Dp.Hairline, motion.snappy(), label = "weave-field-bloom")
    val textColor = if (enabled) c.text else c.textDisabled
    val style = (if (mono) Weave.type.mono else Weave.type.body).copy(color = textColor)
    val shape = Weave.shapes.control
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(label) { WeaveText(it, style = Weave.type.label, color = c.textSecondary) }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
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
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Weave.size.touchMin)
                        .weaveGround(shape, c.surface, borderColor, borderWidth)
                        .padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    WeaveVisible(leadingIcon) { WeaveIcon(it, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm) }
                    Box(Modifier.weight(1f)) {
                        WeaveVisible(placeholder) {
                            WeaveText(it, style = style, color = if (value.isEmpty()) c.textTertiary else Color.Transparent, maxLines = 1)
                        }
                        inner()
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
 * A search field with a search icon and a clear button that appears once there is text. With
 * [collapsible] it starts as a search icon and expands into the field when tapped (and collapses back,
 * clearing the query, from its close button).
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
    var open by rememberSaveable { mutableStateOf(!collapsible || query.isNotEmpty()) }
    val focus = remember { FocusRequester() }
    AnimatedContent(
        open || !collapsible,
        modifier,
        transitionSpec = { motion.fadeThrough() using SizeTransform(clip = true) { _, _ -> motion.gentle() } },
        contentAlignment = Alignment.CenterEnd,
        label = "weave-search",
    ) { expanded ->
        if (!expanded) {
            WeaveIconButton(Weave.icons.search, placeholder, onClick = { open = true })
        } else {
            LaunchedEffect(Unit) { if (collapsible) focus.requestFocus() }
            Row(
                Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).clip(Weave.shapes.pill).background(c.surfaceRaised)
                    .padding(start = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                WeaveIcon(Weave.icons.search, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm)
                Box(Modifier.weight(1f)) {
                    WeaveText(placeholder, color = if (query.isEmpty()) c.textTertiary else Color.Transparent, maxLines = 1)
                    BasicTextField(
                        query, onQueryChange, Modifier.fillMaxWidth().focusRequester(focus),
                        textStyle = Weave.type.body.copy(color = c.text), singleLine = true, cursorBrush = SolidColor(c.focusRing),
                    )
                }
                WeaveVisible(query.takeIf { it.isNotEmpty() || collapsible }) {
                    WeaveIconButton(Weave.icons.close, "Clear search", onClick = {
                        if (query.isEmpty()) open = false
                        onQueryChange("")
                    }, ground = false, tint = c.textSecondary)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSearchFieldPreview() {
    WeavePreview { WeaveSearchField("", {}) }
}

/**
 * An on/off switch. The thumb slides with a spring and the track colour cross-fades; turning it gives a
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
    @WeaveAnimated checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @WeaveAnimated enabled: Boolean = true,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val trackH = Weave.space.space5
    val trackW = Weave.space.space10 - Weave.space.space1
    val thumb = trackH - Weave.space.space1
    val trackTarget = when {
        checked && enabled -> c.accent
        checked -> c.accentSubtle
        else -> c.borderStrong
    }
    val track by snappyColor(trackTarget, "weave-switch-track")
    val thumbColor by snappyColor(if (enabled) c.onAccent else c.background, "weave-switch-thumb")
    val x by animateDpAsState(if (checked) trackW - thumb - Weave.space.space05 else Weave.space.space05, motion.snappy(), label = "weave-switch-x")
    Box(
        modifier
            .size(trackW + Weave.space.space3, Weave.size.touchMin)
            // No ripple: the thumb sliding across is the feedback.
            .toggleable(checked, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Switch) {
                haptics.toggle(it)
                onCheckedChange(it)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(trackW, trackH).clip(Weave.shapes.pill).background(track)) {
            Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.align(Alignment.CenterStart).size(thumb).clip(Weave.shapes.pill).background(thumbColor))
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
 * fades in.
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
    @WeaveAnimated checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    @WeaveAnimated enabled: Boolean = true,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val on = if (enabled) c.accent else c.textDisabled
    val fill by snappyColor(if (checked) on else Color.Transparent, "weave-checkbox-fill")
    val edge by snappyColor(if (checked) on else c.borderStrong, "weave-checkbox-edge")
    Row(
        modifier
            .heightIn(min = Weave.size.touchMin)
            .weaveToggle(checked, { haptics.toggle(it); onCheckedChange(it) }, rowShape(), ink = c.text, enabled = enabled, role = Role.Checkbox, press = false)
            .padding(horizontal = Weave.space.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
    ) {
        Box(
            Modifier.size(Weave.size.iconMd).clip(Weave.shapes.indicator).background(fill).border(Weave.space.space05, edge, Weave.shapes.indicator),
            contentAlignment = Alignment.Center,
        ) {
            val mark by snappyColor(if (checked) c.onAccent else Color.Transparent, "weave-checkbox-mark")
            WeaveIcon(Weave.icons.check, contentDescription = null, tint = mark, size = Weave.size.iconSm)
        }
        WeaveVisible(label) { WeaveText(it, color = if (enabled) c.text else c.textDisabled) }
    }
}

@Preview
@Composable
private fun WeaveCheckboxPreview() {
    WeavePreview { WeaveCheckbox(checked = true, onCheckedChange = {}, label = "Don't ask again") }
}

/**
 * A single-choice list: one row per option, with a check on the chosen one and an optional subtitle.
 * Use inside a [WeaveGroup] or a sheet.
 *
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option.
 * @param label the text for an option.
 * @param modifier applied to the column.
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space05)) {
        WeaveForEach(options, key = { it }) { option ->
            val isSelected = option == selected
            val check by selectionColor(isSelected, if (isSelected) c.accent else Color.Transparent, "weave-radio-check")
            WeaveListRow(
                title = label(option),
                modifier = Modifier.semantics { this.selected = isSelected },
                subtitle = subtitle(option),
                trailing = { WeaveIcon(Weave.icons.check, contentDescription = null, tint = check) },
                onClick = { onSelect(option) },
            )
        }
    }
}

@Preview
@Composable
private fun WeaveRadioListPreview() {
    WeavePreview { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }) }
}

/**
 * A selectable chip for filters and tags. Selected chips take the accent's soft fill.
 *
 * @param text the label.
 * @param selected whether it is on.
 * @param onClick called on tap (toggle it).
 * @param modifier applied to the chip.
 * @param icon an optional leading icon.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChip(
    text: String,
    @WeaveAnimated selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val c = Weave.colors
    val ground by selectionColor(selected, if (selected) c.accentSubtle else Color.Transparent, "weave-chip-ground")
    val edge by selectionColor(selected, if (selected) c.accentSubtle else c.border, "weave-chip-edge")
    val ink by selectionColor(selected, if (selected) c.accentText else c.textSecondary, "weave-chip-ink")
    Row(
        modifier
            .heightIn(min = Weave.space.space8)
            // No ripple: the fill changing is the feedback (a ripple on top read as a second highlight).
            .weaveSelect(selected, onClick, Weave.shapes.pill, ink = Color.Transparent, ground = ground, border = edge, role = Role.Checkbox)
            .padding(horizontal = Weave.space.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = ink, size = Weave.size.iconSm) }
        WeaveText(text, style = Weave.type.label, color = ink, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveChipPreview() {
    WeavePreview { WeaveChip("Today", selected = true, onClick = {}) }
}

/**
 * A row of chips that scrolls sideways, padded to the screen gutter (filter rows).
 *
 * @param modifier applied to the row.
 * @param content the chips.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(PaddingValues(horizontal = Weave.space.screenGutter)),
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Preview
@Composable
private fun WeaveChipRowPreview() {
    WeavePreview { WeaveChipRow { WeaveChip("All", true, {}); WeaveChip("Open", false, {}) } }
}

/**
 * A segmented control: two to four equal options on a track; the selected pill glides between them.
 *
 * @param options the option labels.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the control.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSegmented(options: List<String>, @WeaveAnimated selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val cell = with(density) { (width / options.size.coerceAtLeast(1)).toDp() }
    val x by animateDpAsState(cell * selected, motion.gentle(), label = "weave-segmented-pill")
    Box(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin - Weave.space.space1)
            .clip(Weave.shapes.pill)
            .background(c.controlGround)
            .onSizeChanged { width = it.width }
            .padding(Weave.space.space05),
    ) {
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(cell - Weave.space.space1).fillMaxHeight().clip(Weave.shapes.pill).background(c.accentSubtle))
        EqualWidthRow(Modifier.fillMaxWidth().fillMaxHeight()) {
            WeaveForEach(options.withIndex().toList(), key = { it.index }) { (i, text) ->
                val isSelected = i == selected
                val ink by selectionColor(isSelected, if (isSelected) c.accentText else c.textSecondary, "weave-segment-ink")
                Box(
                    Modifier.fillMaxHeight().weaveSelect(isSelected, { onSelect(i) }, Weave.shapes.pill, ink = Color.Transparent, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(text, style = Weave.type.label, color = ink, maxLines = 1)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSegmentedPreview() {
    WeavePreview { WeaveSegmented(listOf("Day", "Week", "Month"), 1, {}) }
}

/**
 * A slider for a value in a range. The thumb follows the finger with the drag spring; a tap jumps there.
 * With [steps] it snaps to evenly spaced values.
 *
 * @param value the current value.
 * @param onValueChange called while dragging.
 * @param modifier applied to the slider.
 * @param valueRange the allowed range.
 * @param steps how many values between the ends; 0 for continuous.
 * @param enabled false mutes it and ignores input.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSlider(
    @WeaveAnimated value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    @WeaveAnimated enabled: Boolean = true,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val shown by animateFloatAsState(fraction, motion.drag(), label = "weave-slider")
    val onChange by rememberUpdatedState(onValueChange)
    fun pick(x: Float, width: Int) {
        var f = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (steps > 0) f = (f * (steps + 1)).roundToInt() / (steps + 1).toFloat()
        onChange(valueRange.start + f * span)
    }
    val fill by snappyColor(if (enabled) c.accent else c.textDisabled, "weave-slider-fill")
    val track = c.surfaceRaised
    val thumbColor = c.background
    val edge = c.border
    Canvas(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                setProgress { v -> onChange(v.coerceIn(valueRange)); true }
            }
            .pointerInput(enabled, steps, valueRange) {
                if (enabled) detectTapGestures { pick(it.x, size.width) }
            }
            .pointerInput(enabled, steps, valueRange) {
                if (enabled) detectHorizontalDragGestures { change, _ -> pick(change.position.x, size.width) }
            },
    ) {
        val r = size.height / 5f
        val y = size.height / 2
        val x = r + (size.width - 2 * r) * shown
        val line = r / 2.5f
        drawLine(track, Offset(r, y), Offset(size.width - r, y), line * 2, StrokeCap.Round)
        drawLine(fill, Offset(r, y), Offset(x, y), line * 2, StrokeCap.Round)
        drawCircle(edge, r + 1f, Offset(x, y))
        drawCircle(thumbColor, r, Offset(x, y))
    }
}

@Preview
@Composable
private fun WeaveSliderPreview() {
    WeavePreview { WeaveSlider(0.4f, {}) }
}

/**
 * A number with minus and plus buttons; as it changes each digit rolls on its own (up when it grows,
 * down when it shrinks), clipped to the number's line. The buttons disable
 * at the ends of [range].
 *
 * @param value the current number.
 * @param onValueChange called with the new number.
 * @param modifier applied to the row.
 * @param range the allowed numbers.
 * @param step how much one tap changes it.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..99,
    step: Int = 1,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WeaveIconButton(Weave.icons.minus, "Decrease", onClick = {
            haptics.tick()
            onValueChange((value - step).coerceIn(range))
        }, enabled = value > range.first)
        Box(Modifier.width(Weave.space.space14), contentAlignment = Alignment.Center) {
            RollingNumber("$value", style = Weave.type.numeral, color = Weave.colors.text)
        }
        WeaveIconButton(Weave.icons.add, "Increase", onClick = {
            haptics.tick()
            onValueChange((value + step).coerceIn(range))
        }, enabled = value < range.last)
    }
}

@Preview
@Composable
private fun WeaveStepperPreview() {
    WeavePreview { WeaveStepper(3, {}) }
}

/**
 * A field-shaped button showing the current choice and a chevron; tapping it opens a [WeaveMenu] or
 * [WeaveOptionSheet] that the caller shows.
 *
 * @param value the current choice, or null for none.
 * @param onClick open the choices.
 * @param modifier applied to the field.
 * @param label a label above the field.
 * @param placeholder shown when [value] is null.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveDropdownField(
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "Choose",
) {
    val c = Weave.colors
    val motion = Weave.motion
    val shape = Weave.shapes.control
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(label) { WeaveText(it, style = Weave.type.label, color = c.textSecondary) }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Weave.size.touchMin)
                .weaveTap(onClick, shape, ink = c.text, ground = c.surface, border = c.border, press = false)
                .padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(value ?: placeholder, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, label = "weave-dropdown") { text ->
                WeaveText(text, color = if (value == null) c.textTertiary else c.text, maxLines = 1)
            }
            WeaveIcon(Weave.icons.chevronDown, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm)
        }
    }
}

@Preview
@Composable
private fun WeaveDropdownFieldPreview() {
    WeavePreview { WeaveDropdownField("Weekly", onClick = {}, label = "Repeat") }
}

/**
 * Pick days of the week: a row of seven round toggles (S M T W T F S).
 *
 * @param selected the chosen days.
 * @param onSelectedChange called with the new set.
 * @param modifier applied to the row.
 * @param firstDay the day the week starts on.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveDayPicker(
    selected: Set<DayOfWeek>,
    onSelectedChange: (Set<DayOfWeek>) -> Unit,
    modifier: Modifier = Modifier,
    firstDay: DayOfWeek = DayOfWeek.SUNDAY,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val days = remember(firstDay) { (0L until 7L).map { firstDay.plus(it) } }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    EqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(days, key = { it }) { day ->
            val on = day in selected
            val ground by snappyColor(if (on) c.accent else c.controlGround, "weave-day-ground")
            Box(Modifier.heightIn(min = Weave.size.touchMin), contentAlignment = Alignment.Center) {
                val ink by snappyColor(if (on) c.onAccent else c.text, "weave-day-ink")
                Box(
                    Modifier
                        .size(Weave.space.space10)
                        .weaveToggle(on, {
                            haptics.toggle(it)
                            onSelectedChange(if (it) selected + day else selected - day)
                        }, Weave.shapes.pill, ink = Color.Transparent, ground = ground, role = Role.Checkbox),
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(day.getDisplayName(JavaTextStyle.NARROW, locale), style = Weave.type.label, color = ink)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveDayPickerPreview() {
    WeavePreview { WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {}) }
}

/** One option of a [WeaveSwatchPicker]: a name and the colours that preview it. */
@Immutable
public data class WeaveSwatch(val label: String, val colors: List<Color>)

/**
 * Cards that preview colour choices (themes, modes, accents): each shows its colours and name; the
 * chosen one gets an accent ring.
 *
 * @param swatches the options.
 * @param selected the chosen index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSwatchPicker(swatches: List<WeaveSwatch>, @WeaveAnimated selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val shape = Weave.shapes.container
    EqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(swatches.withIndex().toList(), key = { it.index }) { (i, swatch) ->
            val isSelected = i == selected
            val ring by selectionColor(isSelected, if (isSelected) c.accent else c.borderStrong, "weave-swatch-ring")
            val ringWidth by animateDpAsState(if (isSelected) Weave.space.space05 else Dp.Hairline, motion.snappy(), label = "weave-swatch-width")
            Column(
                Modifier
                    .padding(Weave.space.space1)
                    .weaveSelect(isSelected, { onSelect(i) }, shape, ink = Color.Transparent, ground = c.surface, border = ring, borderWidth = ringWidth, role = Role.RadioButton)
                    .padding(Weave.space.space2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                Canvas(Modifier.fillMaxWidth().height(Weave.space.space10).clip(Weave.shapes.control)) {
                    val n = swatch.colors.size.coerceAtLeast(1)
                    val w = size.width / n
                    swatch.colors.forEachIndexed { k, color ->
                        drawRect(color, Offset(k * w, 0f), size.copy(width = w))
                    }
                }
                WeaveText(swatch.label, style = Weave.type.caption, maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSwatchPickerPreview() {
    WeavePreview {
        WeaveSwatchPicker(
            listOf(WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)), WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent))),
            selected = 0,
            onSelect = {},
        )
    }
}

/**
 * A date picker in a [WeaveDialog]: the month name between previous / next buttons over a
 * [WeaveCalendarMonth]; months slide sideways and the chosen day fills in.
 *
 * @param visible whether the dialog shows.
 * @param onDismiss called when it is dismissed without choosing.
 * @param onConfirm called with the chosen date (UTC millis at midnight), or null.
 * @param modifier applied to the dialog card.
 * @param initialMillis the date selected when it opens.
 * @param title the dialog title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveDatePicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    initialMillis: Long? = null,
    title: String = "Pick a date",
) {
    val initial = remember(initialMillis) { initialMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } }
    var picked by remember(initial) { mutableStateOf(initial) }
    var month by remember(initial) { mutableStateOf(YearMonth.from(initial ?: LocalDate.now())) }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val motion = Weave.motion
    WeaveDialog(
        visible, onDismiss, title, modifier, confirmText = "Done",
        onConfirm = { onConfirm(picked?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()) },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // The chevron turned around, so previous and next mirror each other.
                WeaveIconButton(Weave.icons.chevron, "Previous month", onClick = { month = month.minusMonths(1) }, Modifier.rotate(180f), ground = false)
                AnimatedContent(month, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, label = "weave-date-month") { m ->
                    WeaveText(
                        "${m.month.getDisplayName(JavaTextStyle.FULL, locale)} ${m.year}",
                        Modifier.fillMaxWidth(),
                        style = Weave.type.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                }
                WeaveIconButton(Weave.icons.chevron, "Next month", onClick = { month = month.plusMonths(1) }, ground = false)
            }
            WeaveCalendarMonth(month, Modifier.fillMaxWidth(), selected = picked, onSelect = { picked = it })
        }
    }
}

@Preview
@Composable
private fun WeaveDatePickerPreview() {
    WeavePreview { WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {}) }
}

/**
 * A time picker in a [WeaveDialog] (Material 3's clock, themed by Weave).
 *
 * @param visible whether the dialog shows.
 * @param onDismiss called when it is dismissed without choosing.
 * @param onConfirm called with the chosen hour (0–23) and minute.
 * @param modifier applied to the dialog card.
 * @param initialHour the hour shown when it opens.
 * @param initialMinute the minute shown when it opens.
 * @param is24Hour a 24-hour clock instead of AM/PM.
 * @param title the dialog title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveTimePicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    initialHour: Int = 9,
    initialMinute: Int = 0,
    is24Hour: Boolean = false,
    title: String = "Pick a time",
) {
    val state = rememberTimePickerState(initialHour, initialMinute, is24Hour)
    WeaveDialog(visible, onDismiss, title, modifier, confirmText = "Done", onConfirm = { onConfirm(state.hour, state.minute) }) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) }
    }
}

@Preview
@Composable
private fun WeaveTimePickerPreview() {
    WeavePreview { WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> }) }
}
