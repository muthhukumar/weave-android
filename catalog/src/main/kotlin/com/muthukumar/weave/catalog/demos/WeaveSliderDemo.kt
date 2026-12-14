package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSlider]. */
@Composable
internal fun WeaveSliderDemo() {
    var v by remember { mutableFloatStateOf(0.4f) }
    WeaveSlider(v, { v = it })
}
