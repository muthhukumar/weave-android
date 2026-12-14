package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveInlineTextField]. */
@Composable
internal fun WeaveInlineTextFieldDemo() {
    var title by remember { mutableStateOf("Water the plants") }
    var notes by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveInlineTextField(title, { title = it }, placeholder = "Title", style = Weave.type.headline, singleLine = false)
        WeaveInlineTextField(notes, { notes = it }, placeholder = "Notes", singleLine = false, minLines = 3)
    }
}
