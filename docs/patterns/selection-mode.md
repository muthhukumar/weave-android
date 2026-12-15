# Selection mode

Picking many things and then doing one thing to all of them: archive five mails,
delete three drafts, share two files.

## When

- Use it when a list has bulk actions and the person picks more than one item.
- Use a plain checkbox instead when the choice is a form value (one item, one setting).
- Don't start the mode with a toolbar button alone: a long press on a row is the
  gesture people try first, and the toolbar's "Select" can enter it too.

## Anatomy

```
┌──────────────────────────────────┐
│ ✕  3 selected        ⋮  🗑  ↗    │  top bar (wide window)
├──────────────────────────────────┤
│ ☑ Design review                  │
│ ☑ Weekly invoice                 │
│ ☐ Trip to Chennai                │
│                                  │
├──────────────────────────────────┤
│ 3 selected        Select all     │  selection bar (phone)
└──────────────────────────────────┘
```

Show one of the two bars, never both: the top bar on a wide window, the bottom bar on a phone.

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveSelectionState` | The selected keys, the count, whether the mode is on. |
| `rememberWeaveSelectionState` | Remembers it across recomposition and rotation. |
| `WeaveSelectionBar` | The bottom bar: count, close, actions, select all, overflow. |
| `WeaveTopBarSelection` | The same mode in the top bar, for wide windows. |
| `WeaveListRow` | A row with `checked`, `onClick` and `onLongClick`. |
| `WeaveCheckbox` | A checkbox for a grid or a custom row. |
| `WeaveIconAction` | One bulk action with its name. |

## Sample

```kotlin
@Composable
private fun SelectionModeSample() {
    val messages = remember { listOf("Design review", "Weekly invoice", "Trip to Chennai") }
    val selection = rememberWeaveSelectionState<String>()
    val compact = Weave.window.width == WeaveWidthClass.Compact
    var opened by remember { mutableStateOf<String?>(null) }
    Column {
        WeaveTopBar(
            "Inbox",
            selection = if (!compact && selection.active) {
                WeaveTopBarSelection(
                    count = selection.count,
                    onClear = { selection.clear() },
                    actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", { selection.clear() })),
                    onSelectAll = { selection.selectAll(messages) },
                )
            } else {
                null
            },
        )
        messages.forEach { message ->
            WeaveListRow(
                message,
                checked = selection.isSelected(message).takeIf { selection.active },
                onClick = { if (selection.active) selection.toggle(message) else opened = message },
                onLongClick = {
                    selection.enter()
                    selection.select(message)
                },
            )
        }
        WeaveText(
            opened?.let { "Opened $it" } ?: "Tap a row to open it; long-press to select.",
            Modifier.padding(Weave.space.space2),
            style = Weave.type.caption,
            color = Weave.colors.textSecondary,
        )
        if (compact && selection.active) {
            WeaveSelectionBar(
                count = selection.count,
                onClear = { selection.clear() },
                actions = listOf(WeaveIconAction(Weave.icons.delete, "Delete", { selection.clear() })),
            )
        }
    }
}
```

## Do / Don't

- Do pass `checked = null` when the mode is off: the row then has no checkbox.
- Do let the state decide `active`: it is true while something is selected or after
  `enter()`, so the bar does not flicker between the last deselect and the exit.
- Do install Back: the bar that shows the selection clears it on Back. If you show
  no bar, handle Back yourself with `BackHandler`.
- Don't keep a second list of selected items beside the state: one owner.
- Don't make every row a checkbox in normal mode: the mode changes the rows, the
  rows don't change the mode.
- Do clear the selection after a bulk action.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) already takes a `WeaveSelectionState`
and a selection bar; the recipe is in `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
