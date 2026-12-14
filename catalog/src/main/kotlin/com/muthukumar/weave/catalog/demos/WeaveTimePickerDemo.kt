package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveTimePicker]. */
@Composable
internal fun WeaveTimePickerDemo() {
    OverlayDemo("Pick a time") { open, close -> WeaveTimePicker(open, close, { _, _ -> close() }) }
}
