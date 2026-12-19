package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveLineChart
import com.muthukumar.weave.components.WeaveSeries

/** The catalog demo of [WeaveLineChart]. */
@Composable
internal fun WeaveLineChartDemo() {
    var sprint by remember { mutableStateOf(false) }
    val series = if (sprint) {
        listOf(
            WeaveSeries("Done", listOf(3f, 5f, 4f, 8f, 7f, 10f)),
            WeaveSeries("Added", listOf(4f, 3f, 6f, 5f, 4f, 6f)),
        )
    } else {
        listOf(
            WeaveSeries("Done", listOf(2f, 4f, 3f, 6f, 5f, 8f)),
            WeaveSeries("Added", listOf(3f, 3f, 5f, 4f, 6f, 5f)),
        )
    }
    DemoColumn {
        WeaveLineChart(series)
        WeaveButton(if (sprint) "Previous week" else "This week", { sprint = !sprint }, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
    }
}
