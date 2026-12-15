# Choosing an overlay

Something on top of the screen: a question, a short list of choices, a whole task.
Pick by what the person has to do, not by how big it looks.

## When

- The person must answer before going on → a dialog.
- The person picks from a few light choices → a sheet.
- The person creates or edits something with fields → a full-screen sheet.
- The person picks from a long list → an option sheet, or a picker for a date.
- The person needs a short menu next to a button → a menu.

## Anatomy

```
screen
└── scrim (dims what is behind, takes the taps)
    └── panel  ← dialog: centred · sheet: bottom edge · menu: beside its trigger
        └── title · content · actions
```

Usually one panel at a time. A full-screen sheet may open a picker, a menu or a
confirm over itself; don't stack two unrelated overlays.

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveDialog` | A short question with one or two answers; `danger` for delete. |
| `WeaveSheet` | Quick choices, toggles and filters; detents Content, Half, Full. |
| `WeaveFullScreenSheet` | One task with fields, keyboard and its own pickers. |
| `WeaveOptionSheet` | One of many options; searches itself above 12 options. |
| `WeaveMenu` | A short menu anchored to its trigger. |
| `WeaveDatePicker` / `WeaveTimePicker` | Choosing a date or a time in a dialog. |
| `WeaveSheetPages` | Drilling from one sheet page into another. |
| `WeaveTooltip` | One line about a control, on long press. |

## Sample

```kotlin
@Composable
private fun OverlayChoiceSample() {
    var filtersOpen by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Tasks",
                actions = {
                    WeaveIconButton(Weave.icons.sliders, "Filters", { filtersOpen = true })
                    WeaveIconButton(Weave.icons.add, "New task", { editorOpen = true })
                },
            )
        },
    ) {
        WeaveListRow("Pay the electricity bill", subtitle = "Due today", onClick = { deleteOpen = true })
    }
    WeaveSheet(filtersOpen, { filtersOpen = false }, title = "Filters") {
        WeaveChipRow {
            WeaveChip("Overdue", selected = true, onClick = {})
            WeaveChip("This week", selected = false, onClick = {})
        }
        WeaveButton("Show results", { filtersOpen = false }, fullWidth = true)
    }
    WeaveFullScreenSheet(editorOpen, { editorOpen = false }, "New task", "Save", { editorOpen = false }) {
        WeaveTextField(title, { title = it }, label = "Title")
    }
    WeaveDialog(
        deleteOpen,
        { deleteOpen = false },
        "Delete task?",
        text = "This cannot be undone.",
        confirmText = "Delete",
        onConfirm = { deleteOpen = false },
        danger = true,
    )
}
```

## Do / Don't

- Do keep every overlay composed and drive it by a boolean (`visible`, `expanded`):
  it can only animate out if it is still there.
- Do put menus, dialogs and pickers that open from a full-screen sheet either in
  its content or beside it.
- Don't use a dialog for typing: forms go in a full-screen sheet.
- Don't ask a destructive question in a sheet: the dialog's red confirm is built for it.
- Do make the confirm say the verb: "Delete", not "OK".
- Do set `confirmLoading` while a save runs: the confirm shows a spinner and Back
  and the scrim do nothing until it ends.

## Templates

[WeaveFormScreen](templates/WeaveFormScreen.md) (create and edit in a full-screen sheet) ·
[WeaveDetailScreen](templates/WeaveDetailScreen.md) (overflow menu and a delete dialog) ·
[WeaveSettingsScreen](templates/WeaveSettingsScreen.md) (option sheets).
