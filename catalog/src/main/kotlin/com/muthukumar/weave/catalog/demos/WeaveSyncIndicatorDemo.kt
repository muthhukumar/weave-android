package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveSyncIndicator
import com.muthukumar.weave.components.WeaveSyncState
import com.muthukumar.weave.components.WeaveSyncStyle
import com.muthukumar.weave.components.WeaveText
import java.time.Instant

/** The catalog demo of [WeaveSyncIndicator]: every state and style, the half-given parameters, and a live retry. */
@Composable
internal fun WeaveSyncIndicatorDemo() {
    val syncedAt = remember { Instant.now().minusSeconds(300) }
    DemoColumn {
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = syncedAt)
                WeaveSyncIndicator(WeaveSyncState.Syncing)
                WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3)
                WeaveSyncIndicator(WeaveSyncState.Offline)
                WeaveSyncIndicator(WeaveSyncState.Failed)
            }
        }
        DemoSection("Styles") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = syncedAt, style = WeaveSyncStyle.Pill)
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = syncedAt, style = WeaveSyncStyle.Inline)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = syncedAt, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Syncing, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Offline, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {}, style = WeaveSyncStyle.Icon)
                }
            }
        }
        DemoSection("Half-given") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSyncIndicator(WeaveSyncState.Synced)
                WeaveSyncIndicator(WeaveSyncState.Pending)
                WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 124_000)
                WeaveSyncIndicator(WeaveSyncState.Failed, style = WeaveSyncStyle.Inline)
            }
        }
        DemoSection("Interactive retry") {
            var state by remember { mutableStateOf(WeaveSyncState.Failed) }
            var retries by remember { mutableIntStateOf(0) }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSyncIndicator(
                    state = state,
                    lastSynced = syncedAt,
                    onRetry = if (state == WeaveSyncState.Failed) {
                        {
                            retries++
                            state = WeaveSyncState.Syncing
                        }
                    } else {
                        null
                    },
                )
                WeaveText("Retry presses: $retries")
                WeaveButton(
                    "Finish sync",
                    { state = WeaveSyncState.Synced },
                    kind = WeaveButtonKind.Secondary,
                    size = WeaveButtonSize.Small,
                )
                WeaveButton(
                    "Reset to failed",
                    { state = WeaveSyncState.Failed },
                    kind = WeaveButtonKind.Text,
                    size = WeaveButtonSize.Small,
                )
            }
        }
    }
}
