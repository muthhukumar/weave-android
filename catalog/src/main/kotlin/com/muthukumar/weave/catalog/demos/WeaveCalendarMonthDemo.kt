package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveCalendarMonth
import java.time.LocalDate
import java.time.YearMonth

/** The catalog demo of [WeaveCalendarMonth]: selected, marked and disabled days. */
@Composable
internal fun WeaveCalendarMonthDemo() {
    var day by remember { mutableStateOf(LocalDate.now()) }
    val disabledDay = if (day.dayOfMonth != 3) 3 else 4
    DemoColumn {
        DemoSection("Selected, marked and disabled") {
            WeaveCalendarMonth(
                YearMonth.from(day),
                selected = day,
                onSelect = { day = it },
                marked = setOf(day.withDayOfMonth(5), day.withDayOfMonth(12)),
                enabled = { it.dayOfMonth != disabledDay },
            )
        }
    }
}
