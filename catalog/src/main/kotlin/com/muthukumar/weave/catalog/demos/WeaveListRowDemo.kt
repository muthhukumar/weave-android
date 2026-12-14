package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveListRow]. */
@Composable
internal fun WeaveListRowDemo() {
    var priority by remember { mutableStateOf("Must") }
    Column {
        WeaveListRow("Notifications", subtitle = "Daily at 9:00", chevron = true, onClick = {})
        WeaveListRow("Add deadline", quiet = true, chevron = true, onClick = {})
        listOf("Must", "Should").forEach { WeaveListRow(it, selected = priority == it, onClick = { priority = it }) }
    }
}
