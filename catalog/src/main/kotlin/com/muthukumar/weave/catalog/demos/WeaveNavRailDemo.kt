package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveNavRail
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveNavRail]: a rail with a header FAB and footer, and a rail with badges. */
@Composable
internal fun WeaveNavRailDemo() {
    val icons = Weave.icons
    var selected by remember { mutableStateOf("today") }
    var badged by remember { mutableStateOf("inbox") }
    val items = listOf(
        WeaveNavItem("today", "Today", icons.check),
        WeaveNavItem("upcoming", "Upcoming", icons.calendar),
        WeaveNavItem("inbox", "Inbox", icons.mail, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("search", "Search", icons.search),
    )
    val badgedItems = listOf(
        WeaveNavItem("inbox", "Inbox", icons.mail, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("alerts", "Alerts", icons.bell, badge = WeaveBadgeValue.Dot),
        WeaveNavItem("archive", "Archive", icons.archive, badge = WeaveBadgeValue.Count(128)),
        WeaveNavItem("search", "Search", icons.search),
    )
    DemoColumn {
        DemoSection("Variants") {
            ScreenFrame(Weave.space.space18 * 4) {
                Row(Modifier.fillMaxSize()) {
                    WeaveNavRail(
                        items,
                        selected,
                        { selected = it },
                        header = { WeaveFab(icons.add, "New task", {}) },
                        footer = { WeaveIconButton(icons.settings, "Settings", {}) },
                    )
                    Box(Modifier.weight(1f).fillMaxHeight().padding(Weave.space.space4)) {
                        WeaveText("Content beside the rail", style = Weave.type.titleSmall)
                    }
                }
            }
        }
        DemoSection("Badges") {
            ScreenFrame(Weave.space.space18 * 4) {
                Row(Modifier.fillMaxSize()) {
                    WeaveNavRail(badgedItems, badged, { badged = it })
                    Box(Modifier.weight(1f).fillMaxHeight().padding(Weave.space.space4)) {
                        WeaveText("Counts read 99+ above ninety-nine", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                }
            }
        }
    }
}
