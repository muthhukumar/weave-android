package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavBarStyle
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.rememberWeaveScrollBehavior

/** The catalog demo of [WeaveNavBar]: docked with three, four and five destinations, a floating bar with an action, and hiding on scroll. */
@Composable
internal fun WeaveNavBarDemo() {
    val icons = Weave.icons
    var three by remember { mutableStateOf("today") }
    var four by remember { mutableStateOf("today") }
    var five by remember { mutableStateOf("today") }
    var floating by remember { mutableStateOf("today") }
    val threeItems = listOf(
        WeaveNavItem("today", "Today", icons.check),
        WeaveNavItem("upcoming", "Upcoming", icons.calendar, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("search", "Search", icons.search),
    )
    val fourItems = listOf(
        WeaveNavItem("today", "Today", icons.check),
        WeaveNavItem("upcoming", "Upcoming", icons.calendar, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("inbox", "Inbox", icons.mail, badge = WeaveBadgeValue.Dot),
        WeaveNavItem("search", "Search", icons.search),
    )
    val fiveItems = listOf(
        WeaveNavItem("today", "Today", icons.check),
        WeaveNavItem("upcoming", "Upcoming", icons.calendar, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("inbox", "Inbox", icons.mail, badge = WeaveBadgeValue.Dot),
        WeaveNavItem("alerts", "Alerts", icons.bell, badge = WeaveBadgeValue.Count(128)),
        WeaveNavItem("search", "Search", icons.search, badge = WeaveBadgeValue.Count(0)),
    )
    DemoColumn {
        DemoSection("Docked") {
            ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(threeItems, three, { three = it })
                }
            }
            ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(fourItems, four, { four = it })
                }
            }
            ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(fiveItems, five, { five = it })
                }
            }
        }
        DemoSection("Floating") {
            ScreenFrame(Weave.space.space18 * 2) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(
                        fourItems,
                        floating,
                        { floating = it },
                        style = WeaveNavBarStyle.Floating,
                        action = WeaveIconAction(icons.add, "New task", {}),
                    )
                }
            }
        }
        DemoSection("Hide on scroll") {
            WeaveScrollDemo()
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveText("A count above ninety-nine reads 99+, and a count of zero shows nothing.", style = Weave.type.caption)
                ScreenFrame(Weave.space.space18 + Weave.space.space4) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        WeaveNavBar(
                            listOf(
                                WeaveNavItem("alerts", "Alerts", icons.bell, badge = WeaveBadgeValue.Count(128)),
                                WeaveNavItem("today", "Today", icons.check),
                                WeaveNavItem("search", "Search", icons.search, badge = WeaveBadgeValue.Count(0)),
                            ),
                            "alerts",
                            {},
                        )
                    }
                }
            }
        }
    }
}

/** A short list in a screen whose bottom bar hides as the list scrolls down and returns at the top. */
@Composable
private fun WeaveScrollDemo() {
    val listState = rememberLazyListState()
    val behavior: WeaveScrollBehavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true, atTop = { !listState.canScrollBackward })
    var selected by remember { mutableStateOf("today") }
    val items = listOf(
        WeaveNavItem("today", "Today", Weave.icons.check),
        WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
        WeaveNavItem("search", "Search", Weave.icons.search),
    )
    ScreenFrame(Weave.space.space18 * 3) {
        WeaveScaffold(
            topBar = { WeaveTopBar("Scroll to hide the bar") },
            bottomBar = { WeaveNavBar(items, selected, { selected = it }, scrollBehavior = behavior) },
            scrollBehavior = behavior,
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items((1..20).toList(), key = { it }) { i ->
                    WeaveListRow("Task $i", subtitle = "Scroll down to slide the bar away", modifier = Modifier.fillMaxWidth().padding(horizontal = Weave.space.space2))
                }
            }
        }
    }
}
