package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveTabs]. */
@Composable
internal fun WeaveTabsDemo() {
    var i by remember { mutableIntStateOf(0) }
    WeaveTabs(listOf("Open", "Done"), i, { i = it })
}
