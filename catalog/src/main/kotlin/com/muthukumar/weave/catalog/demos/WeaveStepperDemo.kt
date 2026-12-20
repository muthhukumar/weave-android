package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveStepper
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveStepper]: a normal value and the muted buttons at the range ends. */
@Composable
internal fun WeaveStepperDemo() {
    var n by remember { mutableIntStateOf(3) }
    var atMin by remember { mutableIntStateOf(0) }
    var atMax by remember { mutableIntStateOf(5) }
    DemoColumn {
        DemoSection("With a label") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveText("Guests")
                WeaveStepper(n, { n = it }, range = 0..8)
            }
        }
        DemoSection("At the range ends") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveStepper(atMin, { atMin = it }, range = 0..3)
                WeaveStepper(atMax, { atMax = it }, range = 0..5)
            }
        }
    }
}
