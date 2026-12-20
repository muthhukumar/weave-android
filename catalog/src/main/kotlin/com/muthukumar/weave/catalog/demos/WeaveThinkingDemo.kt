package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveThinking

/** The catalog demo of [WeaveThinking]: a single verb and a cycling set of verbs. */
@Composable
internal fun WeaveThinkingDemo() {
    DemoColumn {
        DemoSection("One verb") {
            WeaveThinking()
        }
        DemoSection("Working through steps") {
            WeaveThinking(verbs = listOf("Thinking", "Reading files", "Writing the answer"))
        }
    }
}
