package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.Preview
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
import java.time.DayOfWeek
import java.time.format.TextStyle as JavaTextStyle

/**
 * Pick days of the week: a row of seven round toggles (S M T W T F S). An unselected day has a hairline border
 * on its control ground; choosing one blends its ground, ink and border on the theme's motion.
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
    val locale = LocalConfiguration.current.locales[0]
    WeaveEqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(days, key = { it }) { day ->
            val on = day in selected
            val ground = animateWeaveColor(if (on) c.accent else c.controlGround)
            val ink = animateWeaveColor(if (on) c.onAccent else c.text)
            val edge = animateWeaveColor(if (on) Color.Transparent else c.border)
            Box(Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin), contentAlignment = Alignment.Center) {
                WeaveSurface(
                    WeaveAction.Toggle(on, {
                        haptics.toggle(it)
                        onSelectedChange(if (it) selected + day else selected - day)
                    }, Role.Checkbox),
                    WeaveIndication.NoRipple,
                    ground = { ground.value },
                    modifier = Modifier.size(Weave.space.space10).testTag(dayPickerTag(day)),
                    shape = Weave.shapes.pill,
                    contentColor = c.text,
                    border = { edge.value },
                    borderWidth = Weave.stroke.hairline,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(day.getDisplayName(JavaTextStyle.NARROW, locale), color = { ink.value }, style = Weave.type.label)
                }
            }
        }
    }
}

/** The tag of one day's toggle. */
internal fun dayPickerTag(day: DayOfWeek): String = "weave-day-picker-${day.value}"

@Preview
@Composable
private fun WeaveDayPickerPreview() {
    WeavePreview { WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {}) }
}
