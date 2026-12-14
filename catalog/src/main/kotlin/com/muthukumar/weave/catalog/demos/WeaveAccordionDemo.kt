package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveAccordion]. */
@Composable
internal fun WeaveAccordionDemo() {
    var open by remember { mutableStateOf(false) }
    WeaveAccordion("Week 1", open, { open = it }, progress = 0.5f) { WeaveText("Read chapter 1") }
}
