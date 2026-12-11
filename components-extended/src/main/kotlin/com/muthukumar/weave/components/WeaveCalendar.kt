package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.LocalWeaveColorDriven
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle

/**
 * A month calendar: weekday header and a grid of days; tap a day to select it, and marked days show a
 * dot. Changing month slides sideways.
 *
 * @param month the month shown.
 * @param modifier applied to the calendar.
 * @param selected the selected day.
 * @param onSelect called with the tapped day.
 * @param marked days with a dot (have events).
 * @param firstDay the day weeks start on.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveCalendarMonth(
    month: YearMonth,
    modifier: Modifier = Modifier,
    selected: LocalDate? = null,
    onSelect: (LocalDate) -> Unit = {},
    marked: Set<LocalDate> = emptySet(),
    firstDay: DayOfWeek = DayOfWeek.SUNDAY,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val today = remember { LocalDate.now() }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val selection = rememberWeaveSelection(selected)
    AnimatedContent(month, modifier, transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) }, label = "weave-calendar") { m ->
        val weeks = remember(m, firstDay) {
            val first = m.atDay(1)
            val lead = (first.dayOfWeek.value - firstDay.value + 7) % 7
            val cells = List(lead) { null } + (1..m.lengthOfMonth()).map { m.atDay(it) }
            cells.chunked(7).map { w -> w + List(7 - w.size) { null } }
        }
        Column {
            WeaveEqualWidthRow(Modifier.fillMaxWidth()) {
                WeaveForEach((0L until 7L).map { firstDay.plus(it) }, key = { it }) { d ->
                    WeaveText(d.getDisplayName(JavaTextStyle.NARROW, locale), style = Weave.type.caption, color = c.textTertiary, textAlign = TextAlign.Center)
                }
            }
            WeaveForEach(weeks.withIndex().toList(), key = { it.index }) { (_, week) ->
                WeaveEqualWidthRow(Modifier.fillMaxWidth()) {
                    WeaveForEach(week.withIndex().toList(), key = { it.index }) { (_, day) ->
                        val isSelected = day != null && day == selected
                        val restingInk = when {
                            day == null -> Color.Transparent
                            day == today -> c.accentText
                            else -> c.text
                        }
                        Column(
                            Modifier.heightIn(min = Weave.size.touchMin).padding(Weave.space.space05),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // The circle and the label hand over single-owner, so a newly picked day never flashes.
                            CompositionLocalProvider(LocalWeaveColorDriven provides true) {
                                val ground = if (day == null) Color.Transparent else selection.color(day, on = c.accent, off = Color.Transparent)
                                val ink = if (day == null) Color.Transparent else selection.color(day, on = c.onAccent, off = restingInk)
                                val label: @Composable BoxScope.() -> Unit = {
                                    WeaveText(day?.dayOfMonth?.toString().orEmpty(), style = Weave.type.callout, color = ink)
                                }
                                if (day != null) {
                                    WeaveSurface(
                                        WeaveAction.Select(isSelected, { onSelect(day) }, Role.RadioButton),
                                        WeaveIndication.NoRipple,
                                        Modifier.size(Weave.space.space10),
                                        shape = Weave.shapes.pill,
                                        ground = ground,
                                        contentAlignment = Alignment.Center,
                                        content = label,
                                    )
                                } else {
                                    WeaveSurface(Modifier.size(Weave.space.space10), contentAlignment = Alignment.Center, content = label)
                                }
                            }
                            WeaveSurface(
                                Modifier.padding(top = Weave.space.space05).size(Weave.space.space1),
                                shape = Weave.shapes.pill,
                                ground = if (day in marked) c.accent else Color.Transparent,
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveCalendarMonthPreview() {
    WeavePreview { WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11)) }
}
