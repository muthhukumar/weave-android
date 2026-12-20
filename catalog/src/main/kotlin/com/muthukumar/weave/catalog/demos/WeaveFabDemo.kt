package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveFab

/** The catalog demo of [WeaveFab]: the standard circle and the extended button. */
@Composable
internal fun WeaveFabDemo() {
    DemoColumn {
        DemoSection("Standard and extended") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveFab(Weave.icons.add, "New task", {})
                WeaveFab(Weave.icons.add, "New task", {}, text = "New task")
            }
        }
    }
}
