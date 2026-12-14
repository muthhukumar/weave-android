package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*
import java.time.DayOfWeek

/** The catalog demo of [WeaveDayPicker]. */
@Composable
internal fun WeaveDayPickerDemo() {
    var days by remember { mutableStateOf(setOf(DayOfWeek.MONDAY)) }
    WeaveDayPicker(days, { days = it })
}
