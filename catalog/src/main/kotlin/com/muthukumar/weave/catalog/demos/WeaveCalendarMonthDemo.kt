package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*
import java.time.LocalDate
import java.time.YearMonth

/** The catalog demo of [WeaveCalendarMonth]. */
@Composable
internal fun WeaveCalendarMonthDemo() {
    var day by remember { mutableStateOf(LocalDate.now()) }
    WeaveCalendarMonth(YearMonth.from(day), selected = day, onSelect = { day = it })
}
