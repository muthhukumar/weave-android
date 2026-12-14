package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCheckbox]. */
@Composable
internal fun WeaveCheckboxDemo() {
    var on by remember { mutableStateOf(false) }
    WeaveCheckbox(on, { on = it }, label = "Don't ask again")
}
