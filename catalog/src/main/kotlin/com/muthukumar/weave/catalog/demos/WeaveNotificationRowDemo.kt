package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveNotificationRow
import com.muthukumar.weave.components.WeaveSwipeAction
import com.muthukumar.weave.components.WeaveSwipeActions
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import java.time.Duration
import java.time.Instant

private data class DemoNotice(
    val id: Int,
    val title: String,
    val body: String,
    val minutesAgo: Long,
    val unread: Boolean,
)

/** The catalog demo of [WeaveNotificationRow]: unread and read, actions, dismiss, times and a swipeable list. */
@Composable
internal fun WeaveNotificationRowDemo() {
    val now = remember { Instant.now() }
    var unread by remember { mutableStateOf(true) }
    var lastAction by remember { mutableStateOf("None") }
    var opened by remember { mutableIntStateOf(0) }
    var notices by remember {
        mutableStateOf(
            listOf(
                DemoNotice(1, "Daily standup notes", "Agenda and decisions from this morning.", 5, true),
                DemoNotice(2, "Team meeting moved to 4:00", "Can you still make it?", 120, false),
                DemoNotice(3, "Backup finished", "All 128 photos are safely backed up.", 1_440, false),
            ),
        )
    }
    val actions: @Composable RowScope.() -> Unit = {
        WeaveButton("Accept", { lastAction = "Accepted" }, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
        WeaveButton("Decline", { lastAction = "Declined" }, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
    }
    DemoColumn {
        DemoSection("Unread and read") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveNotificationRow(
                    title = "Priya shared the October budget",
                    time = now.minusSeconds(300),
                    body = "Please check the supplier invoices before Friday.",
                    unread = unread,
                    leading = { WeaveAvatar("Priya Nair") },
                    onClick = { unread = false },
                )
                WeaveText("Read state: " + if (unread) "unread" else "read")
                WeaveNotificationRow(
                    title = "Team meeting moved to 4:00",
                    time = now.minusSeconds(7_200),
                    body = "Can you still make it?",
                    leading = { WeaveIconTile(Weave.icons.calendar) },
                )
                WeaveNotificationRow(
                    title = "Backup finished",
                    time = now.minus(Duration.ofDays(1)),
                    body = "All 128 photos are safely backed up.",
                )
                WeaveNotificationRow("Storage is almost full", time = now.minusSeconds(120))
            }
        }
        DemoSection("Actions and dismiss") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveNotificationRow(
                    title = "Design review moved to 4:00",
                    time = now.minusSeconds(2_400),
                    body = "Choose whether to join the review.",
                    leading = { WeaveAvatar("Priya Nair") },
                    onClick = { opened++ },
                    actions = actions,
                    onDismiss = { lastAction = "Dismissed" },
                )
                WeaveText("Last action: $lastAction · Row opens: $opened")
            }
        }
        DemoSection("Long text") {
            WeaveNotificationRow(
                title = "Reconcile the quarterly supplier invoices for the north region",
                time = now.minusSeconds(300),
                body = "Priya asked for the revised totals, the GST breakdown and the payment reference before Friday afternoon.",
                unread = true,
                leading = { WeaveAvatar("Priya Nair") },
                actions = {
                    WeaveButton("Review", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                    WeaveButton("Later", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                },
                onDismiss = { lastAction = "Dismissed" },
            )
        }
        DemoSection("Swipe to dismiss in a list") {
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 5)) {
                items(notices, key = { it.id }) { notice ->
                    WeaveSwipeActions(
                        modifier = Modifier.animateWeaveItem(this, Weave.motion),
                        endActions = listOf(
                            WeaveSwipeAction(Weave.icons.delete, "Dismiss", WeaveTone.Danger) {
                                notices = notices.filterNot { it.id == notice.id }
                            },
                        ),
                    ) {
                        WeaveNotificationRow(
                            title = notice.title,
                            time = now.minusSeconds(notice.minutesAgo * 60),
                            body = notice.body,
                            unread = notice.unread,
                            onClick = {},
                            onDismiss = { notices = notices.filterNot { it.id == notice.id } },
                        )
                    }
                }
            }
            if (notices.isEmpty()) WeaveText("All caught up")
        }
    }
}
