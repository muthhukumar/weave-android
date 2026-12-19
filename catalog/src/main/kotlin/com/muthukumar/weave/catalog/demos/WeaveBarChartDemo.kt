package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.components.WeaveBarChart
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize

/** The catalog demo of [WeaveBarChart]. */
@Composable
internal fun WeaveBarChartDemo() {
    var alt by remember { mutableStateOf(false) }
    val values = if (alt) listOf(6f, 3f, 7f, 4f, 5f, 8f, 4f) else listOf(3f, 5f, 2f, 6f, 4f, 7f, 3f)
    DemoColumn {
        WeaveBarChart(values, listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"))
        WeaveButton("Switch week", { alt = !alt }, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
    }
}
