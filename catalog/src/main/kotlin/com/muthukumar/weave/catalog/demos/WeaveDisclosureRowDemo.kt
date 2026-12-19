package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDisclosureRow
import com.muthukumar.weave.components.WeaveInlineCode
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveDisclosureRow]: closed, open and a long summary line. */
@Composable
internal fun WeaveDisclosureRowDemo() {
    var first by remember { mutableStateOf(true) }
    var second by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Details") {
            WeaveDisclosureRow("Ran 4 commands", first, { first = it }) { WeaveInlineCode("git status") }
            WeaveDisclosureRow("Ran 12 commands in the workspace before the last check", second, { second = it }) {
                WeaveText("Each command's output stays available under the summary.")
            }
        }
    }
}
