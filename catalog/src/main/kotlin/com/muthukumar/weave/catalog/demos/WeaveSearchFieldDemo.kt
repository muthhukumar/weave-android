package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSearchField]. */
@Composable
internal fun WeaveSearchFieldDemo() {
    var q by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveSearchField(q, { q = it }, collapsible = true)
        WeaveSearchField(q, { q = it }, placeholder = "Type here")
        WeaveSearchField(onClick = {}, placeholder = "Opens a search screen")
    }
}
