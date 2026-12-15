package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveConnectionRow
import com.muthukumar.weave.components.WeaveConnectionState
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveConnectionRow]: every state, custom action words, long text and a live connection. */
@Composable
internal fun WeaveConnectionRowDemo() {
    val calendar: @Composable () -> Unit = { WeaveIconTile(Weave.icons.calendar) }
    val plug: @Composable () -> Unit = { WeaveIconTile(Weave.icons.plug) }
    val cloud: @Composable () -> Unit = { WeaveIconTile(Weave.icons.cloud) }
    DemoColumn {
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveConnectionRow("Google Calendar", WeaveConnectionState.Connected, {}, icon = calendar, detail = "Work account")
                WeaveConnectionRow("Slack", WeaveConnectionState.Disconnected, {}, icon = plug, detail = "Not connected")
                WeaveConnectionRow("Drive", WeaveConnectionState.Connecting, {}, icon = cloud, detail = "Waiting for Google")
                WeaveConnectionRow("Mail", WeaveConnectionState.Error, {}, detail = "Check your password")
                WeaveConnectionRow("Storage", WeaveConnectionState.NeedsAttention, {}, detail = "Storage is full")
            }
        }
        DemoSection("Action words") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveConnectionRow("Calendar", WeaveConnectionState.Disconnected, {}, actionText = "Add account")
                WeaveConnectionRow("Tasks", WeaveConnectionState.Connected, {}, actionText = "")
                WeaveConnectionRow("Notes", WeaveConnectionState.Disconnected, {}, detail = "")
            }
        }
        DemoSection("Long text") {
            WeaveConnectionRow(
                "Google Calendar Integration for the whole workspace team",
                WeaveConnectionState.Connected,
                {},
                icon = calendar,
                detail = "Connected as priya.nair@example.com, last synced five minutes ago",
            )
        }
        DemoSection("Interactive") {
            var connected by remember { mutableStateOf(false) }
            var opened by remember { mutableIntStateOf(0) }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveConnectionRow(
                    "Figma",
                    if (connected) WeaveConnectionState.Connected else WeaveConnectionState.Disconnected,
                    onAction = { connected = !connected },
                    icon = plug,
                    detail = if (connected) "Workspace: Northstar" else "Not connected",
                    onClick = { opened++ },
                )
                WeaveText("Row opens: $opened")
            }
        }
    }
}
