# Loading, content, empty, error

A screen that loads data has four faces. Show one at a time, in the same place,
so nothing jumps when the answer arrives.

## When

| The screen has… | Show |
|---|---|
| no answer yet, first load | a skeleton that keeps the final layout |
| data | the content |
| a successful answer with nothing in it | an empty state with a way forward |
| a failed answer | an error state with a retry |
| more to load at the bottom | a spinner in the list's footer |

Don't show a spinner in the middle of the screen for a first load when you know the
shape of the content: a skeleton is calmer and does not jump.

`WeaveLoadState.End` means everything loaded, not nothing there: show the empty
state only when the loaded list has no rows, and the end line when it has some.

## Anatomy

```
┌──────────────────────────────────┐
│ Today                            │
├──────────────────────────────────┤
│ ▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒      ← skeleton   │
│ ▒▒▒▒▒▒▒▒▒▒                       │
│                                  │
│         (  )        ← or spinner │
│                                  │
│  ┌────────────────────────────┐  │
│  │  !  Couldn't load tasks    │  │  error state
│  │     Check your connection  │  │
│  │     [ Try again ]          │  │
│  └────────────────────────────┘  │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveLoadState` | The shared model: `Idle`, `Loading`, `Error(message)`, `End`. |
| `WeaveSkeleton` | A loading placeholder over the real layout; it hides what it covers from a screen reader and says "Loading" once. |
| `WeaveSkeletonGroup` | One shared highlight clock for the skeleton shapes in a loading area. |
| `WeaveSkeletonRow` | A row-shaped placeholder: leading block, title and subtitle bars at the real row height and inset. |
| `WeaveSkeletonText` | A block of text-shaped bars with natural fixed widths. |
| `WeaveSkeletonHeader` | A hero or profile header placeholder: cover, avatar, title, stats and actions. |
| `WeaveSkeletonSectionHeader` | A section title placeholder, in the header's inset and line height, above the skeleton rows. |
| `WeaveSpinner` | Work of unknown length, small (a footer, a button). |
| `WeaveProgressBar` | Work with a known part, with a label and a value. |
| `WeaveProgressRing` | The same as a ring, for a compact header. |
| `WeaveEmptyState` | Nothing yet, or no results: icon, title, one line, an action. |
| `WeaveErrorState` | A failure: title, what happened, details, retry. |
| `WeaveSuccessState` | The end of a flow: done, with the next step. |
| `WeaveStatusScreen` | A whole page for one state (offline, maintenance, not found). |
| `WeaveVisible` | Shows a state only while it applies, with motion. |

## Sample

```kotlin
@Composable
private fun LoadStatesSample() {
    val tasks = remember { emptyList<String>() }
    var state by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading) }
    Column {
        when (val current = state) {
            WeaveLoadState.Idle -> WeaveText("Nothing loaded yet.")
            WeaveLoadState.Loading -> WeaveSkeleton(loading = true) { WeaveListRow("Plan the week") }
            is WeaveLoadState.Error -> WeaveErrorState(
                title = "Couldn't load your tasks",
                message = current.message,
                retryText = "Try again",
                onRetry = { state = WeaveLoadState.Loading },
            )
            WeaveLoadState.End -> if (tasks.isEmpty()) {
                WeaveEmptyState(
                    title = "No tasks yet",
                    message = "Tasks you add show up here.",
                    icon = Weave.icons.check,
                    actionText = "Add a task",
                    onAction = {},
                )
            } else {
                WeaveText("You're all caught up")
            }
        }
        WeaveButton("Load again", { state = WeaveLoadState.Loading }, kind = WeaveButtonKind.Text)
    }
}
```

## Do / Don't

- Do keep the last good content while a refresh runs, with the refresh indicator on
  top; don't replace a full list with a skeleton because the person pulled down.
- Do put the error's own words in `message` and the technical text in `details`:
  details are for the curious, not the first line.
- Do give an empty state one action ("Add a task"), not none.
- Don't show "No tasks yet" before the first answer: that is `Loading`, not empty.
- Don't stack a banner, a dialog and an error state for the same failure.

## Templates

[WeaveStatusScreen](templates/WeaveStatusScreen.md) for a whole page in one state ·
[WeaveListScreen](templates/WeaveListScreen.md) for the list, its skeleton and its empty state.
