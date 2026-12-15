# Filter and sort

Narrow a list, then order what is left. Filters say what is in; sort says in what
order. Keep both visible, and let one tap take them back.

## When

- Use filters when a list has more than one kind of thing (status, date, owner).
- Use sort when the same list can be read in different orders (date, amount, name).
- Don't hide the active filters: a list that is short for an unknown reason is a bug
  in the person's eyes.

## Anatomy

```
┌──────────────────────────────────┐
│ Due date  ↑        [ Filters 2 ] │  sort control + filter button
├──────────────────────────────────┤
│ Due today ✕   High ✕   Clear all│  active filter chips
├──────────────────────────────────┤
│ filtered rows                    │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveFilterSummary` | Active filters, remove one, clear all, open the chooser. |
| `WeaveActiveFilter` | One filter: a key and its label. |
| `WeaveChipRow` / `WeaveChip` | A row of filter chips; `singleChoice` for one of many. |
| `WeaveSortControl` | The current sort option, the direction arrow and its menu. |
| `WeaveSortDirection` | Ascending or descending. |
| `WeaveSegmented` | A short switch between views (Cards, List, Board). |
| `WeaveDropdownField` | One filter value in a form. |
| `WeaveOptionSheet` | The chooser when there are many options. |
| `WeaveSavedViews` | Saved combinations of filters. |
| `WeaveTabs` | Sections that each keep their own filters. |

## Sample

```kotlin
@Composable
private fun FilterAndSortSample() {
    var sort by remember { mutableStateOf("Due date") }
    var direction by remember { mutableStateOf(WeaveSortDirection.Ascending) }
    var active by remember { mutableStateOf(setOf("today")) }
    Column {
        WeaveSortControl(
            options = listOf("Due date", "Priority", "Title"),
            selected = sort,
            onSelect = { sort = it },
            direction = direction,
            onDirectionChange = { direction = it },
            label = { it },
        )
        WeaveFilterSummary(
            filters = listOf(WeaveActiveFilter("today", "Due today")),
            onRemove = { active = active - (it.key as String) },
            onClearAll = { active = emptySet() },
            onOpenFilters = {},
        )
        WeaveChipRow(singleChoice = true) {
            listOf("All", "Today", "Overdue").forEach { label ->
                key(label) {
                    WeaveChip(
                        text = label,
                        selected = (label == "Today") == ("today" in active),
                        onClick = { active = if (label == "Today") setOf("today") else emptySet() },
                    )
                }
            }
        }
    }
}
```

## Do / Don't

- Do keep the chosen sort and filters when new rows arrive, and when the screen rotates.
- Do show the count next to the filter button ("Filters 2") when something is on.
- Do combine filters with AND, and say so when a row matches any of several values
  inside one filter.
- Don't filter a lazy list by rebuilding it on every frame: derive the filtered list
  from the source, with `derivedStateOf` when the source changes in place.
- Don't reorder rows under a finger that is scrolling: sort first, then scroll.
- Don't clear the filters on Back: Back leaves the screen; "Clear all" clears.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) takes `filters`, `onRemoveFilter`,
`onClearFilters` and `onOpenFilters`; the sort/filter sheets are in the
Tabs + sheets recipe in `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
