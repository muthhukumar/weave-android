package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavBarStyle
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveNavRail
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveTopBar
import kotlinx.coroutines.launch

/** The catalog demo of [WeaveScaffold]: phone with a bottom bar and a floating action, and a rail layout. */
@Composable
internal fun WeaveScaffoldDemo() {
    val scope = rememberCoroutineScope()
    val snackbar = remember { WeaveSnackbarHostState() }
    val icons = Weave.icons
    var tab by remember { mutableStateOf("today") }
    var railTab by remember { mutableStateOf("today") }
    val items = listOf(
        WeaveNavItem("today", "Today", icons.check),
        WeaveNavItem("upcoming", "Upcoming", icons.calendar, badge = WeaveBadgeValue.Count(3)),
        WeaveNavItem("search", "Search", icons.search),
    )
    DemoColumn {
        DemoSection("Phone") {
            ScreenFrame(Weave.space.space18 * 4) {
                WeaveScaffold(
                    topBar = { WeaveTopBar("Today", largeTitle = true) },
                    bottomBar = { WeaveNavBar(items, tab, { tab = it }) },
                    floatingAction = { WeaveFab(icons.add, "Add", { scope.launch { snackbar.show("Task added", "Undo") } }) },
                    snackbarHostState = snackbar,
                ) {
                    Column(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                        WeaveGroup {
                            item { WeaveListRow("Plan the week") }
                            item { WeaveListRow("Call the bank") }
                        }
                    }
                }
            }
        }
        DemoSection("Rail") {
            ScreenFrame(Weave.space.space18 * 4) {
                WeaveScaffold(
                    topBar = {
                        WeaveTopBar(
                            "Library",
                            actions = { WeaveIconButton(icons.add, "New task", {}) },
                        )
                    },
                    navRail = {
                        WeaveNavRail(
                            items,
                            railTab,
                            { railTab = it },
                            header = { WeaveFab(icons.add, "New task", {}) },
                            footer = { WeaveIconButton(icons.settings, "Settings", {}) },
                        )
                    },
                    floatingAction = { WeaveFab(icons.search, "Search tasks", {}) },
                ) {
                    Column(Modifier.padding(Weave.space.space4)) {
                        WeaveGroup {
                            item { WeaveListRow("Content beside the rail") }
                            item { WeaveListRow("The top bar starts after the rail") }
                        }
                    }
                }
            }
        }
        DemoSection("Floating") {
            ScreenFrame(Weave.space.space18 * 3) {
                Box(Modifier.fillMaxSize()) {
                    WeaveNavBar(
                        items,
                        tab,
                        { tab = it },
                        style = WeaveNavBarStyle.Floating,
                        action = WeaveIconAction(icons.add, "New task", {}),
                    )
                }
            }
        }
    }
}
