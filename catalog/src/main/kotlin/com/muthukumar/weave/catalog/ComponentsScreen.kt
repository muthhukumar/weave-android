package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible

/** One line of the components list: a category header or a component row. */
private sealed interface ComponentLine {
    val key: String
    data class Header(val category: WeaveCategory) : ComponentLine { override val key = "header:${category.name}" }
    data class Row(val name: String, val first: Boolean, val last: Boolean) : ComponentLine { override val key = name }
}

/** Whether [entry] answers the search box: its name, or any word from its `@WeaveComponent` keywords. */
internal fun CatalogEntry.matchesSearch(query: String, keywords: Map<String, List<String>> = weaveComponentKeywords): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return name.contains(q, ignoreCase = true) || keywords[name].orEmpty().any { it.contains(q, ignoreCase = true) }
}

/**
 * Every component, grouped by category, with a search field. One flat lazy list (a lazy row per
 * component), so nothing inside a row is composed or animated while scrolling.
 */
@Composable
internal fun ComponentsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val motion = Weave.motion
    val found = catalogEntries.filter { it.matchesSearch(query) }
    val lines = WeaveCategory.entries.flatMap { category ->
        val names = found.filter { it.category == category }.map { it.name }
        if (names.isEmpty()) {
            emptyList()
        } else {
            listOf(ComponentLine.Header(category)) +
                names.mapIndexed { i, n -> ComponentLine.Row(n, first = i == 0, last = i == names.lastIndex) }
        }
    }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Components",
                largeTitle = true,
                subtitle = "${catalogEntries.size} in Weave",
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find by name or what it does") },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4)) {
            items(lines, key = { it.key }, contentType = { it::class }) { line ->
                when (line) {
                    is ComponentLine.Header -> WeaveSectionHeader(line.category.name, Modifier.animateWeaveItem(this, motion))
                    is ComponentLine.Row -> GroupedRow(line.first, line.last, Modifier.animateWeaveItem(this, motion)) {
                        WeaveListRow(line.name, chevron = true, onClick = { onOpen(line.name) })
                    }
                }
            }
            item(key = "empty", contentType = "empty") {
                WeaveVisible(query.takeIf { lines.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
                    WeaveEmptyState(
                        "No component matches “$it”",
                        message = "Names start with Weave, e.g. WeaveButton. You can also search by what it is for.",
                        icon = Weave.icons.search,
                    )
                }
            }
        }
    }
}
