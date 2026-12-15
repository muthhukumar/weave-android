package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSearchBar
import com.muthukumar.weave.components.WeaveSearchScopes
import com.muthukumar.weave.components.WeaveSearchSuggestions
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

/** One thing a search can find, in the demo's small sample of people, notes and tasks from an Indian day. */
private data class DemoHit(
    val title: String,
    val group: String,
    val subtitle: String,
)

private val HITS = listOf(
    DemoHit("Meera Krishnan", "People", "Product designer, Bengaluru"),
    DemoHit("Ravi Kulkarni", "People", "Backend engineer, Pune"),
    DemoHit("Ananya Iyer", "People", "Singer, Chennai"),
    DemoHit("Arjun Nair", "People", "Delivery partner, Kochi"),
    DemoHit("Priya Subramanian", "People", "Teacher, Madurai"),
    DemoHit("Chai with Meera", "Notes", "Saturday, 4 pm, Jayanagar"),
    DemoHit("Diwali shopping list", "Notes", "Sweets, diyas, ₹2,400"),
    DemoHit("Tamil class notes", "Notes", "Vowel signs and sandhi"),
    DemoHit("December rent", "Notes", "₹24,000 paid by UPI"),
    DemoHit("Pay electricity bill", "Tasks", "₹1,860 due tomorrow"),
    DemoHit("Book the van for Sunday", "Tasks", "For the temple trip"),
    DemoHit("Water the plants", "Tasks", "Every second day"),
    DemoHit("Call the plumber", "Tasks", "Kitchen tap, Hindi speaking"),
)

private val SCOPES = listOf("All", "People", "Notes", "Tasks")

/** The catalog demo of [WeaveSearchBar]: a top bar over people, notes and tasks, with recents, suggestions, scopes and results. */
@Composable
internal fun WeaveSearchBarDemo() {
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf<String?>(null) }
    var scope by remember { mutableStateOf("All") }
    val recents = remember { mutableStateListOf("chai near Jayanagar", "Suresh Rao", "Tamil class notes") }
    val inScope = HITS.filter { scope == "All" || it.group == scope }
    val matches = inScope.filter { it.title.contains(query.trim(), ignoreCase = true) }

    fun suggestion(hit: DemoHit, kind: WeaveSuggestionKind) =
        WeaveSuggestion(hit.title, hit.title, kind = kind, subtitle = hit.subtitle)

    DemoColumn {
        DemoSection("In a top bar") {
            WeaveTopBar(
                title = "Search",
                search = {
                    WeaveSearchBar(
                        query = query,
                        onQueryChange = { query = it; searched = null },
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        onSearch = { searched = it },
                        placeholder = "Search people, notes and tasks",
                        scopes = {
                            WeaveSearchScopes(
                                scopes = SCOPES,
                                selected = scope,
                                onSelect = { scope = it },
                                label = { it },
                                count = { name -> HITS.count { name == "All" || it.group == name } },
                            )
                        },
                    ) {
                        when {
                            searched != null -> {
                                val results = inScope.filter { it.title.contains(searched.orEmpty().trim(), ignoreCase = true) }
                                if (results.isEmpty()) {
                                    WeaveText(
                                        "Nothing matches \"$searched\" in $scope",
                                        color = Weave.colors.textSecondary,
                                    )
                                } else {
                                    WeaveSearchSuggestions(
                                        query = searched.orEmpty(),
                                        suggestions = results.map { suggestion(it, WeaveSuggestionKind.Result) },
                                        onSelect = { query = it.text; searched = null },
                                        onFill = { query = it.text; searched = null },
                                    )
                                }
                            }
                            query.isNotEmpty() -> WeaveSearchSuggestions(
                                query = query,
                                suggestions = matches.map { suggestion(it, WeaveSuggestionKind.Suggestion) },
                                onSelect = { query = it.text; searched = it.text },
                                onFill = { query = it.text },
                            )
                            else -> WeaveSearchSuggestions(
                                query = "",
                                suggestions = recents.map { WeaveSuggestion(it, it, WeaveSuggestionKind.Recent) },
                                onSelect = { query = it.text },
                                onFill = { query = it.text },
                                onRemoveRecent = { recents.remove(it.text) },
                                onClearRecents = { recents.clear() },
                            )
                        }
                    }
                },
            )
        }
    }
}
