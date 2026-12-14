package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveThinking]. */
@Composable
internal fun WeaveThinkingDemo() {
    WeaveThinking(verbs = listOf("Thinking", "Reading files", "Writing"))
}
