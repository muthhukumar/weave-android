package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow

/** The catalog demo of [WeaveFootnote]: a short note and a long one under a group. */
@Composable
internal fun WeaveFootnoteDemo() {
    DemoColumn {
        DemoSection("Under a group") {
            WeaveGroup {
                item { WeaveListRow("Notifications", value = "On", onClick = {}) }
                item { WeaveListRow("Quiet hours", value = "22:00 to 07:00", onClick = {}) }
            }
            WeaveFootnote("Notifications arrive at most once an hour.")
        }
        DemoSection("A long note") {
            WeaveFootnote(
                "Amounts over ₹50,000 need a second approval from the account owner. " +
                    "Until then the payment waits in Pending and can still be cancelled.",
            )
        }
    }
}
