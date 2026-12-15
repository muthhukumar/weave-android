package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*
import com.muthukumar.weave.weaveLiveRegion

/** The tag of the onSearch field in the catalog demo. */
internal const val SEARCH_DEMO_FIELD_TAG = "search-demo-field"

/** The catalog demo of [WeaveSearchField]: empty, with text, collapsible, opening a search screen, and onSearch with a result count. */
@Composable
internal fun WeaveSearchFieldDemo() {
    val tasks = remember { listOf("Water the plants", "Water the balcony", "Book the van", "Buy milk", "Pay the electricity bill") }
    var empty by remember { mutableStateOf("") }
    var collapsibleQuery by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf(0) }
    DemoColumn {
        DemoSection("Empty and with text") {
            WeaveSearchField(empty, { empty = it }, placeholder = "Search tasks")
            WeaveSearchField("Water the plants", {}, placeholder = "Search tasks")
        }
        DemoSection("Collapsible") {
            WeaveSearchField(collapsibleQuery, { collapsibleQuery = it }, placeholder = "Search tasks", collapsible = true)
        }
        DemoSection("Opens a search screen") {
            WeaveSearchField(onClick = {}, placeholder = "Search tasks and projects")
        }
        DemoSection("Search action with results") {
            WeaveSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.testTag(SEARCH_DEMO_FIELD_TAG),
                placeholder = "Search tasks",
                onSearch = { text ->
                    searched = text
                    found = tasks.count { it.contains(text.trim(), ignoreCase = true) }
                },
            )
            WeaveText(
                text = when {
                    searched == null -> "Press Search to see matching tasks"
                    found == 0 -> "No tasks match \"$searched\""
                    else -> "$found of ${tasks.size} tasks match \"$searched\""
                },
                modifier = Modifier.weaveLiveRegion(),
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
        }
        DemoSection("Long text") {
            WeaveSearchField("Water the plants on the balcony before the weekend", {}, placeholder = "Search tasks")
        }
    }
}
