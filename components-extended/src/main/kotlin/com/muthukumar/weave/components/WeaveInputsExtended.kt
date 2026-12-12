package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveTrackColor
import java.time.DayOfWeek
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle as JavaTextStyle
import kotlin.math.roundToInt
/**
 * A slider for a value in a range. The thumb follows the finger with the drag spring; a tap jumps there.
 * With [steps] it snaps to evenly spaced values, each one a light haptic tick as the thumb reaches it.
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
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    // The thumb follows the finger directly while dragging; a tap or a value set from outside settles on snappy.
    var dragging by remember { mutableStateOf(false) }
    val thumb = remember { Animatable(fraction) }
    LaunchedEffect(fraction, dragging) { if (dragging) thumb.snapTo(fraction) else thumb.animateTo(fraction, motion.snappy()) }
    val onChange by rememberUpdatedState(onValueChange)
    val haptics by rememberUpdatedState(Weave.haptics)
    // The stop the thumb is at: a finger dragging across moves calls in before the new value comes back.
    val stop = remember { intArrayOf(0) }
    SideEffect { if (!dragging) stop[0] = (fraction * (steps + 1)).roundToInt() }
    fun pick(x: Float, width: Int) {
        var f = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (steps > 0) {
            val next = (f * (steps + 1)).roundToInt()
            if (next != stop[0]) haptics.frequentTick()
            stop[0] = next
            f = next / (steps + 1).toFloat()
        }
        onChange(valueRange.start + f * span)
    }
    val fill by animateWeaveColor(if (enabled) c.accent else c.textDisabled)
    val track = weaveTrackColor()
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
                if (enabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ -> pick(change.position.x, size.width) }
                }
            },
    ) {
        val r = size.height / 5f
        val y = size.height / 2
        val x = r + (size.width - 2 * r) * thumb.value
        val line = r / 2.5f
        // The track's round ends touch the slider's edges, so it lines up with the content around it.
        drawLine(track, Offset(line, y), Offset(size.width - line, y), line * 2, StrokeCap.Round)
        drawLine(fill, Offset(line, y), Offset(x, y), line * 2, StrokeCap.Round)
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
            WeaveRollingNumber("$value")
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
 * A field-shaped button showing the current choice and a chevron; tapping it opens a [WeaveMenu] (with
 * `matchAnchorWidth = true`, in the same `Box`) or [WeaveOptionSheet] that the caller shows.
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
        WeaveSurface(
            WeaveAction.Click(onClick),
            WeaveIndication.TonalRipple,
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
            shape = shape,
            ground = c.surface,
            contentColor = c.text,
            border = c.border,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The text and its ink come from the value being shown, so the one fading out keeps its own.
                AnimatedContent(value, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, contentAlignment = Alignment.CenterStart, label = "weave-dropdown") { shown ->
                    WeaveText(shown ?: placeholder, color = if (shown == null) c.textTertiary else c.text, maxLines = 1)
                }
                WeaveIcon(Weave.icons.chevronDown, contentDescription = null, Modifier.testTag(DROPDOWN_CHEVRON_TAG), tint = c.textSecondary, size = Weave.size.iconSm)
            }
        }
    }
}

/** Test tag of the chevron of [WeaveDropdownField]. */
internal const val DROPDOWN_CHEVRON_TAG = "weave-dropdown-chevron"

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
    WeaveEqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(days, key = { it }) { day ->
            val on = day in selected
            Box(Modifier.heightIn(min = Weave.size.touchMin), contentAlignment = Alignment.Center) {
                // NoRipple: the fill changing is the feedback.
                WeaveSurface(
                    WeaveAction.Toggle(on, {
                        haptics.toggle(it)
                        onSelectedChange(if (it) selected + day else selected - day)
                    }, Role.Checkbox),
                    WeaveIndication.NoRipple,
                    Modifier.size(Weave.space.space10),
                    shape = Weave.shapes.pill,
                    ground = if (on) c.accent else c.controlGround,
                    contentColor = if (on) c.onAccent else c.text,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(day.getDisplayName(JavaTextStyle.NARROW, locale), style = Weave.type.label)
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
public fun WeaveSwatchPicker(swatches: List<WeaveSwatch>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val shape = Weave.shapes.container
    val selection = rememberWeaveSelection(selected)
    WeaveEqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(swatches.withIndex().toList(), key = { it.index }) { (i, swatch) ->
            val isSelected = i == selected
            // One border per card: the ring hands over single-owner; the surface animates its width.
            WeaveSurface(
                WeaveAction.Select(isSelected, { onSelect(i) }, Role.RadioButton),
                WeaveIndication.NoRipple,
                ground = { c.surface },
                modifier = Modifier.padding(Weave.space.space1),
                shape = shape,
                border = { selection.color(i, on = c.accent, off = c.borderStrong) },
                borderWidth = if (isSelected) Weave.space.space05 else Dp.Hairline,
                propagateMinConstraints = true,
            ) {
            Column(
                Modifier.padding(Weave.space.space2),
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
    val today = weaveToday()
    var picked by remember(initial) { mutableStateOf(initial) }
    var month by remember(initial) { mutableStateOf(YearMonth.from(initial ?: today)) }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val motion = Weave.motion
    WeaveDialog(
        visible, onDismiss, title, modifier, confirmText = "Done",
        onConfirm = { onConfirm(picked?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()) },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // The chevron turned around, so previous and next mirror each other.
                WeaveIconButton(Weave.icons.chevron, "Previous month", onClick = { month = month.minusMonths(1) }, Modifier.graphicsLayer { rotationZ = 180f }, ground = false)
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state, colors = weaveTimePickerColors()) }
    }
}

/**
 * Every colour of the clock, from Weave's roles and not from `MaterialTheme`: an app that changes Material's scheme can't
 * put black on a dark accent here, and the clock face stands out from the dialog, which is `surfaceOverlay` too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun weaveTimePickerColors(): TimePickerColors {
    val c = Weave.colors
    return TimePickerDefaults.colors(
        clockDialColor = c.controlGround, selectorColor = c.accent, containerColor = c.surfaceOverlay,
        clockDialSelectedContentColor = c.onAccent, clockDialContentColor = c.text,
        periodSelectorBorderColor = c.border,
        periodSelectorSelectedContainerColor = c.accentSubtle, periodSelectorContainerColor = Color.Transparent,
        periodSelectorSelectedContentColor = c.accentText, periodSelectorContentColor = c.textSecondary,
        timeSelectorSelectedContainerColor = c.accentSubtle, timeSelectorContainerColor = c.controlGround,
        timeSelectorSelectedContentColor = c.accentText, timeSelectorContentColor = c.text,
    )
}

@Preview
@Composable
private fun WeaveTimePickerPreview() {
    WeavePreview { WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> }) }
}
