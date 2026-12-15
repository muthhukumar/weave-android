# Paging

A list longer than one screen loads a few rows at a time, and more when the person
reaches the end. The list stays put; only the footer changes.

## When

- Use it for a list that can grow without a known end (invoices, messages, search).
- Don't page a short, fixed list: load it once.
- Don't replace the list with a spinner when page two loads: the person is reading.

## Anatomy

```
┌──────────────────────────────────┐
│ Invoice 1                 ₹1,200 │
│ Invoice 2                 ₹1,450 │
│ …                                │
│ Invoice 8                 ₹2,000 │
├──────────────────────────────────┤
│          (  )  loading more      │  footer: spinner
│   or  [ Load more ]              │  footer: button
│   or  That's everything.          │  footer: end
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveLoadState` | `Idle`, `Loading`, `Error(message)`, `End` for the footer. |
| `WeaveSpinner` | The footer while the next page loads. |
| `WeaveButton` | A "Load more" or "Try again" footer. |
| `WeaveProgressBar` | A known part, when the total is known. |
| `WeaveListScreen` | Takes `loadState` and `onLoadMore`; the whole screen already pages. |
| `WeaveDatedListScreen` | The same engine, grouped by day. |
| `WeaveErrorState` | A first page that failed (not a footer). |
| `WeaveEmptyState` | A first page with no rows at all. |

## Sample

```kotlin
@Composable
private fun PagingSample() {
    val invoices = remember { (1..40).map { "Invoice $it" } }
    var loaded by remember { mutableIntStateOf(8) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(800)
            loaded = (loaded + 8).coerceAtMost(invoices.size)
            loading = false
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(invoices.take(loaded), key = { it }) { invoice ->
            WeaveListRow(invoice, subtitle = "₹1,200", onClick = {})
        }
        item {
            when {
                loaded == invoices.size -> WeaveText(
                    "That's everything.",
                    Modifier.padding(Weave.space.space3),
                    style = Weave.type.caption,
                    color = Weave.colors.textSecondary,
                )
                loading -> WeaveSpinner(Modifier.padding(Weave.space.space3))
                else -> WeaveButton("Load more", { loading = true }, kind = WeaveButtonKind.Secondary, fullWidth = true)
            }
        }
    }
}
```

## Do / Don't

- Do keep a stable `key` per row, so an inserted page does not move the scroll.
- Do keep the rows you have when a page fails: show the error in the footer with a retry.
- Do ignore a second "load more" while one is running: check `loading` first.
- Do stop at the end: `WeaveLoadState.End` shows one line, not an endless spinner.
- Don't throw away the typed search when a page arrives.
- Don't load page two on the first frame just because the list is short: wait for the
  end to come into view, or the list never fills.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) ·
[WeaveDatedListScreen](templates/WeaveDatedListScreen.md).
Both take `loadState` and `onLoadMore`; leave `onLoadMore` empty to load everything at once.
