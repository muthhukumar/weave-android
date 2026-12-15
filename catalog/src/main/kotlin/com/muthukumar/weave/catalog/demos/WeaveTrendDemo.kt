package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveTrend
import com.muthukumar.weave.components.WeaveTrendFormat

/** The catalog demo of [WeaveTrend]: goods and bads, the number format, the two quiet states. */
@Composable
internal fun WeaveTrendDemo() {
    DemoColumn {
        DemoSection("Directions") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveTrend(0.12, label = "vs last month")
                WeaveTrend(0.04, goodWhenUp = false, label = "cost vs last month")
                WeaveTrend(-0.08, label = "vs last week")
                WeaveTrend(-0.03, goodWhenUp = false, label = "errors vs last week")
            }
        }
        DemoSection("Formats") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveTrend(0.125, label = "vs last month")
                WeaveTrend(12.0, format = WeaveTrendFormat.Number, label = "new sign-ups")
                WeaveTrend(12.54, format = WeaveTrendFormat.Number)
            }
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveTrend(0.0004, label = "vs last month")
                WeaveTrend(Double.NaN)
            }
        }
        DemoSection("Labels") {
            WeaveTrend(-0.06, label = "vs the same week last month, across every region")
        }
    }
}
