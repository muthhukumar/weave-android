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
| Form | `FormRecipe.kt` | create/edit: fields, pickers, validation, save |
| Settings | `SettingsRecipe.kt` | preferences, account, destructive actions |
| States | `StatesRecipe.kt` | any screen that loads data: loading, empty, error, content |
| Tabs + sheets | `TabsSheetsRecipe.kt` | sections in tabs, sort/filter sheets, drill-in sheet pages |

## What each recipe shows

**List**: `WeaveScaffold` + `WeaveTopBar(state = rememberWeaveTopBarState())` with
`Modifier.nestedScroll(state.nestedScrollConnection)`, so the large title collapses and the search stays
pinned. `LazyColumn` items have a `key` and `Modifier.animateWeaveItem(this, Weave.motion)`. Rows are
`WeaveSwipeActions` around `WeaveListRow`. Delete calls `WeaveSnackbarHostState.show(…, "Undo")` and
restores the list on `ActionPerformed`. The empty state is a `WeaveVisible` item, never an `if`. A
`WeaveFab` adds rows, which animate in.

**Detail**: `WeaveMenu` anchored in a `Box` next to its `WeaveIconButton`. `WeaveMetaChip`,
`WeaveStatRow` and `WeaveMarkdown` for the body. The danger action confirms in a
`WeaveDialog(danger = true)`; the dialog is placed after the scaffold and driven by a boolean.

**Form**: the error is `"…".takeIf { touched && title.isBlank() }`, passed to `WeaveTextField(error =)`,
which animates it in. Pickers are `WeaveDropdownField` → `WeaveOptionSheet` / `WeaveDatePicker`. The
section that only exists for weekly repeats is `WeaveVisible(repeat.takeIf { it == "Weekly" })`.
Save uses `WeaveButton(loading = saving)`, then a snackbar.

**Settings**: `WeaveGroup` sections with `WeaveSectionHeader`, `WeaveIconTile` leading icons, switches as
`trailing`, a value row opening a `WeaveOptionSheet`, a `WeaveSlider`, and a row that appears with its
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

- Nothing appears, disappears or changes instantly. Optional UI goes through `WeaveVisible`,
  `AnimatedVisibility` or `AnimatedContent`. Lists repeat through `WeaveForEach` or a keyed lazy list.
  Values chosen by `if`/`when` go into a local or an `animate*AsState`, unless the parameter is marked
  `@WeaveAnimated`.
- Overlays (`WeaveSheet`, `WeaveDialog`, `WeaveMenu`, pickers) always stay composed and are driven by
  `visible`/`expanded`, so they can animate out.
- Only tokens: `Weave.colors`, `Weave.type`, `Weave.space`, `Weave.size`, `Weave.shapes`,
  `Weave.icons`, `Weave.motion`. No dp off the spacing scale, no raw colours, no Material components.
