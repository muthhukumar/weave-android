package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveTopBarSelection
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.rememberWeaveSelectionState

/** The catalog demo of [WeaveTopBar]. */
@Composable
internal fun WeaveTopBarDemo() {
    DemoColumn {
        DemoSection("Compact") {
            WeaveTopBar("Inbox", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
            WeaveTopBar("Notifications", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
        }
        DemoSection("Large, static") {
            WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true, leading = { WeaveAvatar("Ada") })
        }
        DemoSection("Search") {
            var query by remember { mutableStateOf("") }
            WeaveTopBar("Inbox", search = { WeaveSearchField(query, { query = it }) })
        }
        DemoSection("Large, collapsing") {
            CollapsingDemo()
        }
        DemoSection("Selection") {
            SelectionDemo()
        }
    }
}

/** A short mailbox whose large title collapses as the list scrolls, and comes back when the list reaches its top. */
@Composable
private fun CollapsingDemo() {
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    val mails = remember { List(30) { "Message ${it + 1} from the team" } }
    ScreenFrame(Weave.space.space18 * 3) {
        Column(Modifier.fillMaxSize()) {
            WeaveTopBar(
                "Inbox",
                subtitle = "30 messages",
                largeTitle = true,
                scrollBehavior = scroll,
                onBack = {},
                actions = { WeaveIconButton(Weave.icons.more, "More", {}) },
            )
            LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                items(mails, key = { it }) { mail -> WeaveListRow(mail, subtitle = "Tap to open") }
            }
        }
    }
}

/** A mail list in selection mode: long press a row, tick more, act from the bar. */
@Composable
private fun SelectionDemo() {
    val mails = remember { listOf("Design review", "Weekly invoice", "Trip to Chennai", "Standup notes", "Library due date") }
    val selection = rememberWeaveSelectionState<String>()
    Column {
        WeaveTopBar(
            "Inbox",
            onBack = if (selection.active) null else ({ }),
            selection = if (selection.active) {
                WeaveTopBarSelection(
                    count = selection.count,
                    onClear = { selection.clear() },
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", {}),
                    ),
                    onSelectAll = { selection.selectAll(mails) },
                )
            } else {
                null
            },
            actions = if (selection.active) {
                {}
            } else {
                {
                    WeaveIconButton(Weave.icons.more, "More", {})
                }
            },
        )
        mails.forEach { mail ->
            WeaveListRow(
                mail,
                subtitle = "Today",
                checked = selection.isSelected(mail).takeIf { selection.active },
                onClick = { if (selection.active) selection.toggle(mail) },
                onLongClick = {
                    selection.enter()
                    selection.select(mail)
                },
            )
        }
    }
}
