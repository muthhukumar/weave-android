package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveInlineTextField

/** The catalog demo of [WeaveInlineTextField]: title and body styles, and disabled. */
@Composable
internal fun WeaveInlineTextFieldDemo() {
    var title by remember { mutableStateOf("Water the plants") }
    var notes by remember { mutableStateOf("") }
    DemoColumn {
        DemoSection("Title and body") {
            WeaveInlineTextField(title, { title = it }, placeholder = "Title", style = Weave.type.headline, singleLine = false)
            WeaveInlineTextField(notes, { notes = it }, placeholder = "Add notes", singleLine = false, minLines = 3)
        }
        DemoSection("Disabled") {
            WeaveInlineTextField("Locked title", {}, style = Weave.type.headline, enabled = false)
            WeaveInlineTextField("Locked note", {}, enabled = false)
            WeaveInlineTextField("", {}, placeholder = "Notes", style = Weave.type.body, enabled = false)
        }
    }
}
