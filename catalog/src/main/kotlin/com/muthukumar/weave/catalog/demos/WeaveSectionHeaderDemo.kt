package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier

/** The catalog demo of [WeaveSectionHeader]: plain, with a count, closing, and every slot. */
@Composable
internal fun WeaveSectionHeaderDemo() {
    // The caller owns the state; rememberSaveable keeps a closed section closed when the screen is rebuilt.
    var open by rememberSaveable { mutableStateOf(true) }
    DemoColumn {
        DemoSection("Variants") {
            WeaveSectionHeader("Recent", actionText = "See all", onAction = {})
            WeaveSectionHeader("3 from earlier", color = Weave.colors.danger)
            // A heading that opens something is a control: it keeps its own height, which is why a tap needs a row as
            // tall as a finger. A section that closes is a finger tall by itself.
            WeaveSectionHeader("Tap to open", Modifier.heightIn(min = Weave.size.touchMin), onClick = {})
        }
        DemoSection("Count") {
            WeaveSectionHeader("Today", count = 12)
            WeaveSectionHeader("All invoices this year", count = 1_234)
        }
        DemoSection("Closing") {
            var closed by remember { mutableStateOf(false) }
            WeaveSectionHeader(
                "This week",
                collapsed = closed,
                onCollapsedChange = { collapsedNow -> closed = collapsedNow },
                count = 8,
            )
            WeaveSectionHeader(
                "Last week",
                collapsed = !open,
                onCollapsedChange = { open = it },
                count = 1_234,
                trailing = { WeaveText("₹12,400") },
            )
        }
        DemoSection("Slots") {
            WeaveSectionHeader(
                "Home",
                leading = { WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.round, ground = Weave.colors.paletteColor(0)) {} },
                trailing = { WeaveText("12") },
                actionText = "New",
                onAction = {},
            )
            WeaveGroup {
                item { WeaveListRow("Water the plants", value = "Today") }
            }
        }
    }
}
