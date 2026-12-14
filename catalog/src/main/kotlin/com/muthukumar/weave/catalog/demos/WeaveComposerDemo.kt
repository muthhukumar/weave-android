package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveComposer]. */
@Composable
internal fun WeaveComposerDemo() {
    var text by remember { mutableStateOf("") }
    WeaveComposer(text, { text = it }, { text = "" }, onVoice = {}, onAdd = {})
}
