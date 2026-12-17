package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSearchEntry
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.Weave

/** The catalog demo of [WeaveSearchEntry]: the default pill, a long placeholder and what a tap does. */
@Composable
internal fun WeaveSearchEntryDemo() {
    var opened by remember { mutableIntStateOf(0) }
    DemoColumn {
        DemoSection("Search entry") {
            WeaveSearchEntry(placeholder = "Search tasks and projects", onClick = { opened++ })
            WeaveSearchEntry(
                placeholder = "Search a very long list of notes, projects and references that will truncate",
                onClick = { opened++ },
            )
            WeaveText(
                if (opened == 0) "Tap the entry to open search" else "opened:$opened",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
        }
    }
}
