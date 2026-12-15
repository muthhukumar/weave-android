package com.muthukumar.weave.catalog.demos

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveSelectionBar
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.rememberWeaveSelectionState

/** The catalog demo of [WeaveSelectionBar]: a real list whose nav bar swaps for the selection bar, and its states. */
@Composable
internal fun WeaveSelectionBarDemo() {
    DemoColumn {
        DemoSection("Bulk selection") {
            WeaveText(
                "Long-press or tap a message to select it.",
                Modifier.padding(bottom = Weave.space.space2),
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
            )
            SelectionScreen()
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveSelectionBar(count = 1, onClear = {}, actions = emptyList(), onSelectAll = {})
                WeaveSelectionBar(
                    count = 128,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", {}),
                        WeaveIconAction(Weave.icons.edit, "Edit", {}),
                    ),
                    onSelectAll = {},
                    overflow = listOf(
                        WeaveIconAction(Weave.icons.copy, "Copy", {}),
                        WeaveIconAction(Weave.icons.tag, "Label", {}),
                    ),
                )
                WeaveSelectionBar(
                    count = 5,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}, enabled = false),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                    ),
                )
                WeaveSelectionBar(
                    count = 9,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.bell, "Notifications", {}),
                        WeaveIconAction(Weave.icons.delete, "நீக்கு", {}),
                    ),
                )
            }
        }
    }
}

/** A real list in a small phone screen: long-press selects, the nav bar swaps for the selection bar and Back clears. */
@Composable
private fun SelectionScreen() {
    val messages = remember {
        listOf("Design review", "Weekly invoice", "Trip to Chennai", "Standup notes", "Library due date", "Diwali plans")
    }
    val selection = rememberWeaveSelectionState<String>()
    val motion = Weave.motion
    Box(Modifier.testTag("weave-selection-bar-demo")) {
        ScreenFrame(Weave.space.space18 * 4) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(messages, key = { it }) { message ->
                        WeaveListRow(
                            message,
                            subtitle = "Today",
                            checked = selection.isSelected(message).takeIf { selection.active },
                            onClick = {
                                if (selection.active) selection.toggle(message) else selection.select(message)
                            },
                            onLongClick = {
                                selection.enter()
                                selection.select(message)
                            },
                        )
                    }
                }
                AnimatedContent(
                    targetState = selection.active,
                    transitionSpec = { motion.fadeThrough() },
                    modifier = Modifier.fillMaxWidth(),
                    label = "weave-selection-bar-swap",
                ) { selecting ->
                    if (selecting) {
                        WeaveSelectionBar(
                            count = selection.count,
                            onClear = { selection.clear() },
                            actions = listOf(
                                WeaveIconAction(Weave.icons.archive, "Archive", { selection.clear() }),
                                WeaveIconAction(Weave.icons.delete, "Delete", { selection.clear() }),
                                WeaveIconAction(Weave.icons.share, "Share", { selection.clear() }),
                            ),
                            onSelectAll = { selection.selectAll(messages) },
                            overflow = listOf(
                                WeaveIconAction(Weave.icons.copy, "Copy", { selection.clear() }),
                                WeaveIconAction(Weave.icons.tag, "Label", { selection.clear() }),
                            ),
                        )
                    } else {
                        WeaveNavBar(
                            listOf(
                                WeaveNavItem("today", "Today", Weave.icons.check),
                                WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
                                WeaveNavItem("search", "Search", Weave.icons.search),
                            ),
                            selected = "today",
                            onSelect = {},
                        )
                    }
                }
            }
        }
    }
}
