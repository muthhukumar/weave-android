package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveTabs

/** The catalog demo of [WeaveTabs]. */
@Composable
internal fun WeaveTabsDemo() {
    var two by remember { mutableStateOf("Open") }
    var three by remember { mutableStateOf("All") }
    var four by remember { mutableStateOf("Overview") }
    var many by remember { mutableStateOf("Inbox") }
    val icons = Weave.icons
    val sections = listOf("Inbox", "Sent", "Drafts", "Scheduled", "Archive", "Spam", "Trash", "Templates")
    DemoColumn {
        DemoSection("Variants") {
            WeaveTabs(listOf("Open", "Done"), two, { two = it }, tab = { WeaveTab(it) })
            WeaveTabs(listOf("All", "To do", "Done"), three, { three = it }, tab = { WeaveTab(it) })
            WeaveTabs(listOf("Overview", "Tasks", "Notes", "Files"), four, { four = it }, tab = { WeaveTab(it) })
        }
        DemoSection("Scrollable") {
            // Eight sections, one of them closed for good, a badge on another, and the row scrolls to what is chosen.
            WeaveTabs(
                sections,
                many,
                { many = it },
                tab = { section ->
                    WeaveTab(
                        label = section,
                        icon = if (section == "Inbox" || section == "Archive") icons.mail else null,
                        badge = when (section) {
                            "Inbox" -> WeaveBadgeValue.Count(3)
                            "Drafts" -> WeaveBadgeValue.Dot
                            else -> null
                        },
                        enabled = section != "Spam",
                    )
                },
                scrollable = true,
            )
        }
    }
}