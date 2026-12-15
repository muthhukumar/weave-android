package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSearchSuggestions
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible

private val demoSuggestions = listOf(
    WeaveSuggestion("s1", "chai tapri Indiranagar", WeaveSuggestionKind.Suggestion, subtitle = "Tea stall · 800 m"),
    WeaveSuggestion("s2", "chai biscuit recipe", WeaveSuggestionKind.Suggestion, subtitle = "From your notes"),
    WeaveSuggestion("s3", "biryani near Indiranagar", WeaveSuggestionKind.Suggestion, subtitle = "Restaurants nearby"),
    WeaveSuggestion("s4", "book auto to office", WeaveSuggestionKind.Suggestion, subtitle = "Quick action"),
    WeaveSuggestion("s5", "தமிழ் பாடல் பட்டியல்", WeaveSuggestionKind.Suggestion, subtitle = "Playlist"),
    WeaveSuggestion("s6", "हिन्दी व्याकरण के नोट्स", WeaveSuggestionKind.Suggestion, subtitle = "Study notes"),
)

private val demoResults = listOf(
    WeaveSuggestion("r1", "Chai Point, MG Road", WeaveSuggestionKind.Result, subtitle = "Open until 11 pm · 1.2 km"),
    WeaveSuggestion("r2", "Rajdhani Thali, Jayanagar", WeaveSuggestionKind.Result, subtitle = "₹450 for two · 3.4 km"),
    WeaveSuggestion("r3", "Electricity bill ₹1,240", WeaveSuggestionKind.Result, subtitle = "Due 20 December"),
)

private val demoInitialRecents = listOf(
    WeaveSuggestion("recent-1", "chai near Jayanagar", WeaveSuggestionKind.Recent),
    WeaveSuggestion("recent-2", "water the plants", WeaveSuggestionKind.Recent),
    WeaveSuggestion("recent-3", "pay ₹1,240 electricity bill", WeaveSuggestionKind.Recent),
)

/** The catalog demo of [WeaveSearchSuggestions]: a working search field over recents, suggestions and results. */
@Composable
internal fun WeaveSearchSuggestionsDemo() {
    var query by remember { mutableStateOf("") }
    var recents by remember { mutableStateOf(demoInitialRecents) }
    var cleared by remember { mutableStateOf(emptyList<WeaveSuggestion>()) }
    var status by remember { mutableStateOf("Type to filter suggestions") }
    val needle = query.trim()
    val matches = { suggestion: WeaveSuggestion ->
        needle.isEmpty() ||
            suggestion.text.contains(needle, ignoreCase = true) ||
            suggestion.subtitle?.contains(needle, ignoreCase = true) == true
    }
    val rows = recents + demoSuggestions.filter(matches) + demoResults.filter(matches)
    DemoColumn {
        DemoSection("Search") {
            WeaveSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search tasks, notes and places",
                onSearch = { status = "Searching for: $it" },
            )
            WeaveSearchSuggestions(
                query = query,
                suggestions = rows,
                onSelect = {
                    status = "Selected: ${it.text}"
                    query = it.text
                },
                onFill = {
                    status = "Filled: ${it.text}"
                    query = it.text
                },
                onRemoveRecent = { recents = recents - it },
                onClearRecents = {
                    cleared = recents
                    recents = emptyList()
                },
            )
            WeaveVisible(cleared.takeIf { it.isNotEmpty() }) { saved ->
                WeaveButton(
                    text = "Bring back",
                    onClick = {
                        recents = saved
                        cleared = emptyList()
                    },
                    kind = WeaveButtonKind.Text,
                )
            }
            WeaveText(status, style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
    }
}
