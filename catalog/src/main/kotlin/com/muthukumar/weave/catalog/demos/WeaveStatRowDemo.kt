package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveStat
import com.muthukumar.weave.components.WeaveStatRow

/** The catalog demo of [WeaveStatRow]: two and three metrics, with captions. */
@Composable
internal fun WeaveStatRowDemo() {
    DemoColumn {
        DemoSection("Metrics") {
            WeaveStatRow(listOf(WeaveStat("Done", "12", "this week"), WeaveStat("Streak", "5 d")))
        }
        DemoSection("Three with captions") {
            WeaveStatRow(
                listOf(
                    WeaveStat("Done", "1,248", "this month"),
                    WeaveStat("Focus", "3 h", "today"),
                    WeaveStat("Streak", "12 d", "best 30 d"),
                ),
            )
        }
    }
}
