# Weave recipes

Complete reference screens built only from Weave. Each one compiles in the catalog app, passes the
app-side Weave lint and is rendered in every theme by `CatalogSmokeTest`, so the code is known to work.
Copy the one closest to your screen, then change the data and wording.

Source: `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`. Run them in the catalog app,
Patterns tab → Recipes.

| Recipe | File | Use it for |
|---|---|---|
| List | `ListRecipe.kt` | any collection: inbox, tasks, notes, search results |
| Detail | `DetailRecipe.kt` | one item: header, meta, stats, prose, actions |
| Create task | `FormRecipe.kt` | create/edit in a full-screen sheet: fields, pickers, validation, save |
| Settings | `SettingsRecipe.kt` | preferences, account, destructive actions |
| States | `StatesRecipe.kt` | any screen that loads data: loading, empty, error, content |
| Tabs + sheets | `TabsSheetsRecipe.kt` | sections in tabs, sort/filter sheets, drill-in sheet pages |

## What each recipe shows

**List**: `WeaveScaffold` + `WeaveTopBar(search = { WeaveSearchField(…) })`, so the search stays pinned
above the list. `LazyColumn` items have a stable `key`; because rows are added and deleted on screen, they
also opt in to `Modifier.animateWeaveItem(this, Weave.motion)` (a plain scrolling list needs only the key). Rows are
`WeaveSwipeActions` around `WeaveListRow`. Delete calls `WeaveSnackbarHostState.show(…, "Undo")` and
restores the list on `ActionPerformed`. The empty state is a `WeaveVisible` item, never an `if`. A
`WeaveFab` adds rows, which animate in.

**Detail**: `WeaveMenu` anchored in a `Box` next to its `WeaveIconButton`. `WeaveMetaChip`,
`WeaveStatRow` and `WeaveMarkdown` for the body. The danger action confirms in a
`WeaveDialog(danger = true)`; the dialog is placed after the scaffold and driven by a boolean.

**Create task**: a `WeaveFab` opens a `WeaveFullScreenSheet` over the list; the sheet, its keyboard and everything
that opens over it stay in one task. Closing with typed text asks in a `WeaveDialog`. The error is `"…".takeIf { touched && title.isBlank() }`, passed to `WeaveTextField(error =)`,
which animates it in. Pickers are `WeaveDropdownField` → `WeaveMenu` / `WeaveOptionSheet` / `WeaveDatePicker`. The
section that only exists for weekly repeats is `WeaveVisible(repeat.takeIf { it == "Weekly" })`.
The action shows progress with `actionLoading`, then a snackbar confirms.

**Settings**: `WeaveGroup` sections with `WeaveSectionHeader`, `WeaveIconTile` leading icons, switches as
`trailing`, a value row opening a `WeaveOptionSheet`, a `WeaveSlider` as a row's `control`, and a row that appears with its
parent switch (`WeaveVisible(Unit.takeIf { notifications })`). Deleting an account uses `WeaveDialog`
with `checkboxLabel`.

**States**: one `AnimatedContent(state, transitionSpec = { Weave.motion.fadeThrough() })` with a
`when` inside it. Loading wraps the real rows in `WeaveSkeleton(loading = true)`, so the skeleton has the
content's exact shape. Errors use `WeaveBanner(tone = Danger, actionText = "Retry")`, and retry goes back
through loading.

**Tabs + sheets**: `WeaveTabs` + `AnimatedContent` with
`Weave.motion.sharedAxis(WeaveAxis.X, forward = target > initial)`. Sort is a `WeaveOptionSheet`.
Filter is a `WeaveSheet` whose content is `WeaveSheetPages(stack)`: push a page to drill in, and pass
`onBack` (only when the stack has more than one page) to come back.

## Rules the recipes follow (and lint enforces)

- Structural changes animate through Weave: optional sections use `WeaveVisible` or
  `AnimatedVisibility` with `Weave.motion.expandCollapse()`, swapped content uses `AnimatedContent` with
  `Weave.motion.fadeThrough()`. Small state changes (press, toggle, selection) are animated inside the
  components, so apps just pass values. Lazy list items always have a stable `key`; scrolling stays plain.
- Overlays (`WeaveSheet`, `WeaveDialog`, `WeaveMenu`, pickers) always stay composed and are driven by
  `visible`/`expanded`, so they can animate out.
- Only tokens: `Weave.colors`, `Weave.type`, `Weave.space`, `Weave.size`, `Weave.shapes`,
  `Weave.icons`, `Weave.motion`. No dp off the spacing scale, no raw colours, no Material components.
