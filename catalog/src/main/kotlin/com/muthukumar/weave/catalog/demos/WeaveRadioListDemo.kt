package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveRadioList]. */
@Composable
internal fun WeaveRadioListDemo() {
    var pick by remember { mutableStateOf("System") }
    WeaveRadioList(listOf("Light", "Dark", "System"), pick, { pick = it }, { it })
}
