package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveReorderableList]. */
@Composable
internal fun WeaveReorderableListDemo() {
    var items by remember { mutableStateOf(listOf("One", "Two", "Three")) }
    WeaveReorderableList(items, { it }, { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } }, Modifier.height(Weave.space.space18 * 3)) { item, _ ->
        WeaveListRow(item)
    }
}
