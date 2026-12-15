package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveStepper]. */
@Composable
internal fun WeaveStepperDemo() {
    var n by remember { mutableIntStateOf(3) }
    WeaveStepper(n, { n = it })
}
