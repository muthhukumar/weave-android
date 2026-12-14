package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
// weave:flow-imports (a flow package adds imports above this line)

/**
 * One runnable journey in the catalog's Flows tab: several templates wired together with fake, in-memory state,
 * so an agent can see a whole task from start to finish.
 */
internal class FlowEntry(val title: String, val content: @Composable () -> Unit)

/** Every example flow. `CAT/flows/<Name>.kt` adds entries above the marker. */
internal val flowEntries: List<FlowEntry> = listOf(
    // weave:flow-entries (a flow package adds entries above this line)
)
