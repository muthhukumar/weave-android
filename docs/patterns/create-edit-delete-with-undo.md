# Create, edit and delete, with undo

One task at a time: open it, change it, save it. A delete is the one action that
needs a way back.

## When

- Create: a full-screen sheet with an empty form and one "Create" action.
- Edit: the same sheet with the values filled; the title says "Edit task".
- Delete: a confirm dialog for something big, a swipe plus undo for one row.
- Don't use a dialog for the form, and don't delete without either a confirm or an undo.

## Anatomy

```
┌──────────────────────────────────┐
│ ✕  New task                  Save│  full-screen sheet
├──────────────────────────────────┤
│ Title                            │
│ ┌──────────────────────────────┐ │
│ │ Pay the electricity bill     │ │
│ └──────────────────────────────┘ │
│ Due date            Today    ›   │
└──────────────────────────────────┘

after a swipe delete:

┌──────────────────────────────────┐
│ Task deleted               Undo  │  snackbar, 8 s
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveFullScreenSheet` | The create/edit task: title, one action, close. |
| `WeaveFormScreen` | A whole form screen with save and discard, as a template. |
| `WeaveForm` | Fields, validation and the error summary inside it. |
| `WeaveTextField` / `WeaveInlineTextField` | The fields; the inline one edits a title in place. |
| `WeaveDatePicker` / `WeaveDropdownField` | Pickers that open from the form. |
| `WeaveDialog` | "Delete task?" with `danger = true`, or "Discard changes?". |
| `WeaveSwipeActions` | Delete or archive one row with a swipe. |
| `WeaveSnackbarHostState` | Shows "Task deleted" with an Undo action. |
| `WeaveSnackbarHost` | Where the snackbar appears (the scaffold can host it). |
| `WeaveButton` | The one save action; `loading` while saving. |

## Sample

```kotlin
@Composable
private fun UndoDeleteSample() {
    var tasks by remember { mutableStateOf(listOf("Pay rent", "Book the cab", "Buy milk")) }
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    WeaveScaffold(snackbarHostState = snackbar) {
        WeaveGroup {
            tasks.forEach { task ->
                item(key = task) {
                    WeaveSwipeActions(
                        endActions = listOf(
                            WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) {
                                val index = tasks.indexOf(task)
                                tasks = tasks - task
                                scope.launch {
                                    if (snackbar.show("Task deleted", "Undo") == WeaveSnackbarResult.ActionPerformed) {
                                        tasks = tasks.toMutableList().apply { add(index.coerceAtMost(size), task) }
                                    }
                                }
                            },
                        ),
                    ) {
                        WeaveListRow(task, onClick = {})
                    }
                }
            }
        }
    }
}
```

## Do / Don't

- Do remove the row at once and offer Undo, for a small delete: it is faster than a dialog.
- Do keep the dialog for deletes you cannot undo, and say so: "This cannot be undone."
- Do wait for the save: `loading = true` on the button, and keep the sheet open on failure.
- Do ask before throwing away typed changes: "Discard changes?".
- Don't restore the row into a different place on Undo: put it back at its old index.
- Don't show two snackbars for one action: one message, one Undo.

## Whole journey

[Records](flows/RecordsCrudFlow.md) walks a list, a detail, an edit and a delete with Undo as one
runnable flow.

## Templates

[WeaveFormScreen](templates/WeaveFormScreen.md) ·
[WeaveDetailScreen](templates/WeaveDetailScreen.md) (danger action with a dialog) ·
[WeaveListScreen](templates/WeaveListScreen.md) (swipe and selection).
