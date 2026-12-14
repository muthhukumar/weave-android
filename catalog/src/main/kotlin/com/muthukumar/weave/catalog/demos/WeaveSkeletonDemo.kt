package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveSkeleton]: one placeholder, and a whole list under one skeleton. */
@Composable
internal fun WeaveSkeletonDemo() {
    var loading by remember { mutableStateOf(true) }
    DemoColumn {
        DemoSection("Placeholder") {
            Column {
                WeaveButton(if (loading) "Show content" else "Show placeholder", { loading = !loading })
                WeaveSkeleton(loading = loading) {
                    Column {
                        WeaveText("Plan the week", style = Weave.type.bodyStrong)
                        WeaveText("Today", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                }
            }
        }
        DemoSection("List") {
            // One skeleton around the list, so a screen reader hears "Loading" once for all of it.
            WeaveSkeleton(loading = loading) {
                WeaveGroup {
                    item { WeaveListRow("Plan the week", subtitle = "Today") }
                    item { WeaveListRow("Book the train to Chennai", subtitle = "Tomorrow, 6:10 AM") }
                    item { WeaveListRow("Call", subtitle = "Weekend") }
                }
            }
        }
    }
}
