package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDatePicker]. */
@Composable
internal fun WeaveDatePickerDemo() {
    OverlayDemo("Pick a date") { open, close -> WeaveDatePicker(open, close, { close() }) }
}
