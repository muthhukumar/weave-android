package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSwatchPicker]. */
@Composable
internal fun WeaveSwatchPickerDemo() {
    var i by remember { mutableIntStateOf(0) }
    WeaveSwatchPicker(listOf(WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)), WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent))), i, { i = it })
}
