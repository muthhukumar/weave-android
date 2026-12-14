package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveNavBar]: its destinations, the pill and every kind of badge. */
@Composable
internal fun WeaveNavBarDemo() {
    var i by remember { mutableIntStateOf(0) }
    DemoColumn {
        DemoSection("Variants") {
            ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(
                        listOf(
                            WeaveNavItem(Weave.icons.check, "Today"),
                            WeaveNavItem(Weave.icons.calendar, "Upcoming", WeaveBadgeValue.Count(3)),
                            WeaveNavItem(Weave.icons.mail, "Inbox", WeaveBadgeValue.Dot),
                            WeaveNavItem(Weave.icons.search, "Search"),
                        ),
                        i,
                        { i = it },
                    )
                }
            }
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveText("A count above ninety-nine reads 99+, and a count of zero shows nothing.", style = Weave.type.caption)
                ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        WeaveNavBar(
                            listOf(
                                WeaveNavItem(Weave.icons.bell, "Alerts", WeaveBadgeValue.Count(128)),
                                WeaveNavItem(Weave.icons.check, "Today"),
                                WeaveNavItem(Weave.icons.search, "Search", WeaveBadgeValue.Count(0)),
                            ),
                            0,
                            {},
                        )
                    }
                }
            }
        }
    }
}
