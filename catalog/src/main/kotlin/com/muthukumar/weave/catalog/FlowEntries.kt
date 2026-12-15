package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.flows.OfflineSyncFlow
import com.muthukumar.weave.catalog.flows.SettingsSafetyFlow
import com.muthukumar.weave.catalog.flows.RecordsCrudFlow
import com.muthukumar.weave.catalog.flows.EntryFlow
// weave:flow-imports (a flow package adds imports above this line)

/**
 * One runnable journey in the catalog's Flows tab: several templates wired together with fake, in-memory state,
 * so an agent can see a whole task from start to finish.
 */
internal class FlowEntry(val title: String, val content: @Composable () -> Unit)

/** Every example flow. `CAT/flows/<Name>.kt` adds entries above the marker. */
internal val flowEntries: List<FlowEntry> = listOf(
    FlowEntry("F1 Records CRUD") { RecordsCrudFlow() },
    FlowEntry("F2 Entry") { EntryFlow() },
    FlowEntry("F10 Settings and safety") { SettingsSafetyFlow() },
    FlowEntry("F11 Offline and sync") { OfflineSyncFlow() },
    // weave:flow-entries (a flow package adds entries above this line)
)
