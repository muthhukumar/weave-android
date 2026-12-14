package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveTextField]. */
@Composable
internal fun WeaveTextFieldDemo() {
    var text by remember { mutableStateOf("") }
    WeaveTextField(text, { text = it }, label = "Title", placeholder = "What needs doing?", error = "At least 3 letters".takeIf { text.length in 1..2 })
}
