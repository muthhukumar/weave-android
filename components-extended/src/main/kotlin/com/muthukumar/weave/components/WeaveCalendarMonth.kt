package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelection
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as JavaTextStyle

/**
 * A month calendar: weekday header and a six-week grid of days; tap a day to select it, and marked days show a
 * dot inside their circle. Changing month slides sideways, and the grid keeps one height whether a month spans
 * five weeks or six. Days of the neighbouring months are shown quietly and cannot be selected; disabled days
 * take a [enabled] rule.
 *
 * @param month the month shown.
 * @param modifier applied to the calendar.
 * @param selected the selected day.
 * @param onSelect called with the tapped day.
 * @param marked days with a dot (have events).
 * @param firstDay the day weeks start on.
 * @param enabled which in-month dates can be chosen; false shows the day muted and ignores taps.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged("0.5.0", "Adds an enabled-date rule, adjacent-month days, a fixed six-week height and event dots inside the day circle.")
@Composable
public fun WeaveCalendarMonth(
    month: YearMonth,
    modifier: Modifier = Modifier,
    selected: LocalDate? = null,
    onSelect: (LocalDate) -> Unit = {},
    marked: Set<LocalDate> = emptySet(),
    firstDay: DayOfWeek = DayOfWeek.SUNDAY,
    enabled: (LocalDate) -> Boolean = { true },
) {
    val c = Weave.colors
    val motion = Weave.motion
    val today = weaveToday()
    val locale = LocalConfiguration.current.locales[0]
    val selection = rememberWeaveSelection(selected)
    val weekdays = remember(firstDay) { (0L until 7L).map { firstDay.plus(it) } }
    Column(modifier) {
        WeaveEqualWidthRow(Modifier.fillMaxWidth()) {
            WeaveForEach(weekdays, key = { it }) { d ->
                WeaveText(
                    d.getDisplayName(JavaTextStyle.NARROW, locale),
                    modifier = Modifier.padding(vertical = Weave.space.space05),
                    style = Weave.type.caption,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        AnimatedContent(
            month,
            transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) },
            label = "weave-calendar",
        ) { m ->
            val weeks = remember(m, firstDay) {
                val first = m.atDay(1)
                val lead = (first.dayOfWeek.value - firstDay.value + 7) % 7
                val start = first.minusDays(lead.toLong())
                // Always six rows: the month's own days plus the neighbouring days that fall in the grid.
                List(6) { row ->
                    List(7) { col -> start.plusDays((row * 7 + col).toLong()) }
                }
            }
            Column(Modifier.testTag(calendarGridTag(m))) {
                WeaveForEach(weeks.withIndex().toList(), key = { it.index }) { (_, week) ->
                    WeaveEqualWidthRow(Modifier.fillMaxWidth()) {
                        WeaveForEach(week.withIndex().toList(), key = { it.index }) { (_, day) ->
                            CalendarDay(
                                day = day,
                                inMonth = day.year == m.year && day.monthValue == m.monthValue,
                                isSelected = day.year == m.year && day.monthValue == m.monthValue && day == selected,
                                isToday = day.year == m.year && day.monthValue == m.monthValue && day == today,
                                marked = day in marked,
                                enabled = day.year == m.year && day.monthValue == m.monthValue && enabled(day),
                                selection = selection,
                                onSelect = onSelect,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    day: LocalDate,
    inMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    marked: Boolean,
    enabled: Boolean,
    selection: WeaveSelection<LocalDate>,
    onSelect: (LocalDate) -> Unit,
) {
    val c = Weave.colors
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(day, locale) {
        day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    }
    val spoken = buildString {
        append(date)
        if (isToday) append(", Today")
        if (marked) append(", Has events")
    }
    val maxDiameter = with(LocalDensity.current) { Weave.space.space10.roundToPx() }
    val surface = Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).padding(Weave.space.space05)
    Layout(
        modifier = surface,
        content = {
        val action = if (inMonth) WeaveAction.Select(isSelected, { onSelect(day) }) else null
        val ink: () -> Color = {
            when {
                !inMonth -> c.textTertiary
                !enabled -> c.textDisabled
                isSelected -> selection.color(day, on = c.onAccent, off = Color.Transparent)
                isToday -> selection.color(day, on = c.onAccent, off = c.accentText)
                else -> selection.color(day, on = c.onAccent, off = c.text)
            }
        }
        val dot: () -> Color = {
            when {
                !enabled -> c.textDisabled
                else -> selection.color(day, on = c.onAccent, off = if (isToday) c.accentText else c.accent)
            }
        }
        val border: ColorProducer? = when {
            !inMonth -> null
            !enabled -> if (isSelected) ColorProducer { c.border } else null
            isToday -> ColorProducer { selection.color(day, on = c.onAccent, off = c.borderStrong) }
            else -> null
        }
        val borderWidth = if (isToday && inMonth && enabled) Weave.stroke.emphasis else Dp.Hairline
        if (action != null) {
            WeaveSurface(
                action,
                WeaveIndication.NoRipple,
                ground = { if (!enabled) Color.Transparent else selection.color(day, on = c.accent, off = Color.Transparent) },
                modifier = Modifier
                    .testTag(calendarDayTag(day))
                    .semantics { contentDescription = spoken },
                enabled = enabled,
                shape = Weave.shapes.pill,
                contentColor = if (isSelected) c.onAccent else c.text,
                border = border,
                borderWidth = borderWidth,
                contentAlignment = Alignment.Center,
            ) {
                CalendarDayCircle(day.dayOfMonth, marked, ink, dot)
            }
        } else {
            WeaveSurface(
                modifier = Modifier
                    .testTag(calendarDayTag(day))
                    .clearAndSetSemantics {},
                shape = Weave.shapes.pill,
                ground = Color.Transparent,
                contentColor = c.textTertiary,
                contentAlignment = Alignment.Center,
            ) {
                CalendarDayCircle(day.dayOfMonth, marked = false, ink = { c.textTertiary }, dot = { c.textTertiary })
            }
        }
        },
    ) { measurables, constraints ->
        val diameter = minOf(maxDiameter, constraints.maxWidth)
        val placeable = measurables.single().measure(Constraints.fixed(diameter, diameter))
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else diameter
        val height = maxOf(constraints.minHeight, diameter)
        layout(width, height) {
            placeable.place((width - diameter) / 2, (height - diameter) / 2)
        }
    }
}

@Composable
private fun CalendarDayCircle(number: Int, marked: Boolean, ink: ColorProducer, dot: () -> Color) {
    val cap = with(LocalDensity.current) { 2 * Weave.space.space1.roundToPx() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Cap the number symmetrically so FitText shrinks it at large text to stay clear of the dot below,
        // while the visible digits remain centred in the circle whether the day is marked or not.
        Layout(
            content = {
                FitText(
                    text = "$number",
                    style = Weave.type.callout,
                    color = ink,
                    // The day's node speaks its full date; its painted number is not a second label.
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val maxHeight = (constraints.maxHeight - cap).coerceAtLeast(0)
            val placeable = measurables.single().measure(
                Constraints(minWidth = 0, maxWidth = constraints.maxWidth, minHeight = 0, maxHeight = maxHeight),
            )
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
            val height = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
            layout(width, height) {
                placeable.placeRelative((width - placeable.width) / 2, (height - placeable.height) / 2)
            }
        }
        if (marked) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Weave.space.space1)
                    .size(Weave.space.space1)
                    .testTag(CALENDAR_EVENT_DOT_TAG)
                    .drawBehind { drawCircle(dot(), radius = size.minDimension / 2f, center = center) },
            )
        }
    }
}

/** The tag of a day's circle: `weave-calendar-day-<ISO date>`. */
internal fun calendarDayTag(day: LocalDate): String = "weave-calendar-day-$day"

/** The tag of the event dot inside a marked day's circle. */
internal const val CALENDAR_EVENT_DOT_TAG = "weave-calendar-event-dot"

/** The tag of one month's grid, used to follow its slide. */
internal fun calendarGridTag(month: YearMonth): String = "weave-calendar-grid-$month"

/** The date calendars mark as today when it is not the real one: tests set it, so a snapshot never depends on the day it runs. */
internal val LocalWeaveToday = staticCompositionLocalOf<LocalDate?> { null }

/** Today, for calendars. */
@Composable
internal fun weaveToday(): LocalDate {
    val fixed = LocalWeaveToday.current
    return fixed ?: remember { LocalDate.now() }
}

@Preview
@Composable
private fun WeaveCalendarMonthPreview() {
    WeavePreview { WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11)) }
}
