# Search

Finding one thing in a lot: type, narrow, open. Search is a field, a few scopes,
and a result list that says why each row matched.

## When

- Use it when a list can be long, or when a person knows the name of what they want.
- Don't add search to a screen with five rows: the list itself is faster.
- Don't search on every keystroke over the network without a debounce
  (`Weave.timing.searchDebounce` is 250 ms).

## Anatomy

```
┌──────────────────────────────────┐
│ 🔍  chai                        ✕│  search field
├──────────────────────────────────┤
│ All 24   Tasks 12   Notes 3      │  scopes
├──────────────────────────────────┤
│ Recent                 Clear    │  suggestions, recents first
│ chai near Jayanagar             │
├──────────────────────────────────┤
│ Chai Point, MG Road             │  results
│ Open until 11 pm · 1.2 km       │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveSearchField` | The field with search icon, clear button and a search action; or the pill that opens a search screen. |
| `WeaveSearchEntry` | The open search pill as one tappable button when the field only opens a search screen. |
| `WeaveSearchBar` | A field that opens into a search layer over the page: the whole window on a phone, a panel under the field on a wider one. |
| `WeaveSearchScopes` | A single-choice row under the field: All, Tasks, Notes. |
| `WeaveSearchSuggestions` | Recents with a Clear action, then suggestions, then results. |
| `WeaveListRow` | A result row; pass `highlight = query` to mark the matches in its title and subtitle. |
| `WeaveHighlightedText` | Shows the matching words in a custom result row. |
| `WeaveSavedViews` | Saved searches beside the field. |
| `WeaveEmptyState` | No results, with a way to clear the query. |
| `WeaveTopBar` | Its `search` slot keeps the field under the title. |
| `WeaveListScreen` | A list screen that already has search. |

## Sample

```kotlin
@Composable
private fun SearchSample() {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("All") }
    val tasks = remember { listOf("Water the plants", "Water the balcony", "Book the van", "Buy milk") }
    val results = tasks.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    Column {
        WeaveSearchField(query, { query = it }, placeholder = "Search tasks", onSearch = {})
        WeaveSearchScopes(
            scopes = listOf("All", "Tasks", "Notes"),
            selected = scope,
            onSelect = { scope = it },
            label = { it },
            modifier = Modifier.padding(vertical = Weave.space.space3),
            count = { if (it == "All") results.size else null },
        )
        results.forEach { task ->
            WeaveListRow(task, leading = { WeaveIcon(Weave.icons.search, null) }, highlight = query, onClick = {})
        }
        if (results.isEmpty()) {
            WeaveEmptyState(title = "No results", message = "Try a shorter search.", icon = Weave.icons.search)
        }
    }
}
```

### Search that opens over the page

```kotlin
@Composable
private fun SearchBarSample() {
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    val notes = remember { listOf("Tamil class notes", "Water the plants", "Chai near Jayanagar") }
    WeaveSearchBar(
        query = query,
        onQueryChange = { query = it },
        expanded = open,
        onExpandedChange = { open = it },
        onSearch = {},
        placeholder = "Search notes",
    ) {
        notes.filter { it.contains(query, ignoreCase = true) }.forEach { note ->
            WeaveListRow(note, highlight = query, onClick = { open = false })
        }
    }
}
```

## Do / Don't

- Do keep the query when the person opens a result and comes back.
- Do show the count per scope when you have it; a scope with 0 is still useful.
- Do clear both the query and the results with the clear button.
- Don't keep a stale result list under a new query: show the old one only while a
  new one loads, and say it is loading.
- Don't put the search field inside the scrolling list: it should stay reachable.
  `WeaveTopBar(search = …)` keeps it out of the list; with a scroll behavior its
  search row still collapses unless the field has focus or text.
- Do remember that only an Expanded window keeps a collapsible search field open:
  on Compact and Medium widths it collapses.
- Don't search case-sensitively: "Chai" and "chai" are the same search.

## Templates

[WeaveSearchScreen](templates/WeaveSearchScreen.md) (a whole search page: recents, suggestions, scopes, results) ·
[WeaveListScreen](templates/WeaveListScreen.md) (search, filters and no-results)
· [WeaveDatedListScreen](templates/WeaveDatedListScreen.md) (search over day groups).
