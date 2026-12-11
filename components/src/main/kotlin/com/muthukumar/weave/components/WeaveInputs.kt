package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.LocalWeaveColorDriven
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
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weaveItemShape
import kotlin.math.abs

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
    enabled: Boolean = true,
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
                // One border: the resting hairline grows and turns the focus (or danger) colour in place.
                WeaveSurface(
                    Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
                    shape = shape,
                    ground = c.surface,
                    border = borderTarget,
                    borderWidth = if (focused || error != null) Weave.space.space05 else Dp.Hairline,
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
                        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveVisible(leadingIcon) { WeaveIcon(it, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm) }
                        Box(Modifier.weight(1f)) {
                            // The placeholder leaves in the frame the first character lands: it never fades over typed text.
                            if (value.isEmpty() && placeholder != null) {
                                WeaveText(placeholder, style = style, color = c.textTertiary, maxLines = 1)
                            }
                            inner()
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
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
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
            WeaveSurface(
                Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
                shape = Weave.shapes.pill,
                ground = c.surfaceRaised,
                // One border slot, as in WeaveTextField: the focus ring fades in alpha-only when focused.
                border = if (focused) c.focusRing else c.focusRing.copy(alpha = 0f),
                borderWidth = Weave.space.space05,
                contentAlignment = Alignment.CenterStart,
            ) {
            Row(
                Modifier.fillMaxWidth().padding(start = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                WeaveIcon(Weave.icons.search, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) WeaveText(placeholder, color = c.textTertiary, maxLines = 1)
                    BasicTextField(
                        query, onQueryChange, Modifier.fillMaxWidth().focusRequester(focus),
                        textStyle = Weave.type.body.copy(color = c.text), singleLine = true, cursorBrush = SolidColor(c.focusRing),
                        interactionSource = source,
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
    val trackTarget = when {
        checked && enabled -> c.accent
        checked -> c.accentSubtle
        else -> c.borderStrong
    }
    val x by animateDpAsState(if (checked) trackW - thumb - Weave.space.space05 else Weave.space.space05, motion.snappy(), label = "weave-switch-x")
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(trackW + Weave.space.space3, Weave.size.touchMin)
            // NoRipple: the thumb sliding across is the feedback.
            .weaveInteractive(WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Switch), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(Modifier.size(trackW, trackH), shape = Weave.shapes.pill, ground = trackTarget) {
            WeaveSurface(
                Modifier.offset { IntOffset(x.roundToPx(), 0) }.align(Alignment.CenterStart).size(thumb),
                shape = Weave.shapes.pill,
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
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val on = if (enabled) c.accent else c.textDisabled
    // The row is the touch target and ripples in its item shape; the box itself has no ripple of its own.
    WeaveSurface(
        WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Checkbox),
        WeaveIndication.TonalRipple,
        modifier.heightIn(min = Weave.size.touchMin),
        enabled = enabled,
        shape = weaveItemShape(),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.padding(horizontal = Weave.space.space2),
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
 * A single-choice list: one row per option, with a check on the chosen one and an optional subtitle.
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
                    CompositionLocalProvider(LocalWeaveColorDriven provides true) {
                        WeaveIcon(Weave.icons.check, contentDescription = null, tint = selection.color(option, on = c.accentText, off = Color.Transparent))
                    }
                },
                onClick = { onSelect(option) },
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
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val c = Weave.colors
    val group = LocalChipSelection.current
    val key = group?.member(selected)
    fun colors(on: Color, off: Color): Color = if (group != null && key != null) group.color(key, on, off) else if (selected) on else off
    // NoRipple: the fill changing is the feedback (a ripple on top read as a second highlight).
    CompositionLocalProvider(LocalWeaveColorDriven provides (group != null)) {
        WeaveSurface(
            WeaveAction.Select(selected, onClick, Role.Checkbox),
            WeaveIndication.NoRipple,
            modifier.heightIn(min = Weave.space.space8),
            shape = Weave.shapes.pill,
            ground = colors(c.accentSubtle, Color.Transparent),
            border = colors(c.accentSubtle, c.border),
            contentColor = colors(c.accentText, c.textSecondary),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.padding(horizontal = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
                WeaveText(text, style = Weave.type.label, maxLines = 1)
            }
        }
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
 * A segmented control: two to four equal options on a track; the selected pill glides between them.
 *
 * @param options the option labels.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the control.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val cell = with(density) { (width / options.size.coerceAtLeast(1)).toDp() }
    // One progress drives the pill and the labels: a label is lit by how much of the pill sits under it,
    // so the colour can never lag or lead the pill.
    val pos by animateFloatAsState(selected.toFloat(), motion.gentle(), label = "weave-segmented-pill")
    val (pillGround, trackGround) = segmentedGrounds(c)
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin - Weave.space.space1)
            .onSizeChanged { width = it.width },
        shape = Weave.shapes.pill,
        ground = trackGround,
    ) {
        Box(Modifier.fillMaxSize().padding(Weave.space.space05)) {
            // The pill always sits above its track (lighter); Raised adds the hairline under "borders" and the
            // small shadow under "shadows".
            WeaveSurface(
                Modifier.offset { IntOffset((cell * pos).roundToPx(), 0) }.width(cell - Weave.space.space1).fillMaxHeight(),
                shape = Weave.shapes.pill,
                ground = pillGround,
                lift = WeaveLift.Raised,
            ) {}
            WeaveEqualWidthRow(Modifier.fillMaxWidth().fillMaxHeight()) {
                WeaveForEach(options.withIndex().toList(), key = { it.index }) { (i, text) ->
                    val source = remember { MutableInteractionSource() }
                    // NoRipple: the pill gliding is the feedback.
                    Box(
                        Modifier.fillMaxHeight().weaveInteractive(WeaveAction.Select(i == selected, { onSelect(i) }, Role.Tab), source),
                        contentAlignment = Alignment.Center,
                    ) {
                        val lit = (1f - abs(pos - i)).coerceIn(0f, 1f)
                        CompositionLocalProvider(LocalWeaveColorDriven provides true) {
                            WeaveText(
                                text,
                                Modifier.padding(horizontal = Weave.space.space1),
                                style = Weave.type.label,
                                color = lerp(c.textSecondary, c.accentText, lit),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The selected pill and the track of [WeaveSegmented]: of `surface` and `controlGround`, the lighter is the
 * pill and the darker the track, so the pill always reads as raised in every theme and mode. The token
 * validator keeps the two at least 1.06:1 apart.
 */
internal fun segmentedGrounds(c: WeaveColors): Pair<Color, Color> =
    if (c.surface.luminance() >= c.controlGround.luminance()) c.surface to c.controlGround else c.controlGround to c.surface

@Preview
@Composable
private fun WeaveSegmentedPreview() {
    WeavePreview { WeaveSegmented(listOf("Day", "Week", "Month"), 1, {}) }
}
