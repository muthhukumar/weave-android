# Done report — W1-Z Remove shims and migrate callers
Status: DONE
Gate: weaveCheck passed on ba168bc
Branch: pkg/W1-Z   Last commit: ba168bc

## Files changed
- `components/src/main/kotlin/com/muthukumar/weave/components/WeaveSegmented.kt` — edited: removed the deprecated index overload; trimmed the `@WeaveChanged` wording and the private helper comment that said "both overloads".
- `components/src/main/kotlin/com/muthukumar/weave/components/WeaveAvatar.kt` — edited: removed the deprecated `Dp` overload; updated the private `Avatar` and `avatarInitialsRole(Dp)` comments.
- `components/src/main/kotlin/com/muthukumar/weave/components/WeaveTabs.kt` — edited: removed the deprecated index overload; trimmed the `@WeaveChanged` wording and the private `WeaveTabsRow` comment.
- `components/src/main/kotlin/com/muthukumar/weave/components/WeaveIconButtonPair.kt` — edited: removed the deprecated `WeaveIconAction` typealias.
- `components-extended/src/main/kotlin/com/muthukumar/weave/components/WeaveSwipeActions.kt` — edited: removed the deprecated `startAction`/`endAction` overload.
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveSegmentedTest.kt` — edited: index-shim test migrated to the value call (see Deviations).
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveTabsTest.kt` — edited: index-shim test migrated to the value call (see Deviations).
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveFocusRingTest.kt` — edited: tab/segment focus snapshots now call by value.
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveFullScreenSheetTest.kt` — edited: segmented calls by value (2 sites).
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveHapticsTest.kt` — edited: segment/tab test state now String values.
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveListRowTest.kt` — edited: segmented snapshot call by value.
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveSwitchTest.kt` — edited: segmented snapshot call by value.
- `components/src/test/kotlin/com/muthukumar/weave/components/WeaveTopBarTest.kt` — edited: tabs snapshot call by value; avatar `size = Weave.space.space10` (40.dp) → `WeaveAvatarSize.Md`.
- `components-extended/src/test/kotlin/com/muthukumar/weave/components/WeaveSwipeActionsTest.kt` — edited: deprecated-call test migrated to action lists; its `@Suppress("DEPRECATION")` removed (see Deviations).
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogScreens.kt` — edited: deleted `GroupedRow` and its now-unused imports.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/ComponentsScreen.kt` — edited: rows now `weaveGroup` per category with a header item; deleted the private `ComponentLine` list model.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/TemplatesScreen.kt` — edited: rows now `weaveGroup` per kind with a header item; deleted the private `TemplateLine` list model.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/PatternsScreen.kt` — edited: rows now `weaveGroup` per Interaction/Recipes group with a header item; MicroDemo segmented keeps its Int index as the value.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/FlowsScreen.kt` — edited: rows now one `weaveGroup` over all entries.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/WeaveFullScreenSheetDemo.kt` — edited: segmented call by value ("Normal").
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/FormRecipe.kt` — edited: segmented keeps the draft's Int priority as the value, words via `label`.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/ListRecipe.kt` — edited: segmented keeps the Int filter as the value, words via `label`; swipe call now `endActions = listOf(...)`.
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/TabsSheetsRecipe.kt` — edited: tabs keep the Int tab index as the value, words via `tab`.
- `reports/W1-Z.md` — created.

No other files changed. No snapshot was recorded, deleted or re-recorded; no demo was added.

## Public API added / changed / removed
- `WeaveSwipeActions(modifier: Modifier = Modifier, startAction: WeaveSwipeAction? = null, endAction: WeaveSwipeAction? = null, content: @Composable () -> Unit)` — removed (deprecated shim). The list overload and the no-action overload remain.
- `WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)` — removed (deprecated shim).
- `WeaveAvatar(name: String, modifier: Modifier = Modifier, size: Dp, picture: Painter? = null, color: Color = Weave.colors.brand, presence: WeavePresence = WeavePresence.None, onEdit: (() -> Unit)? = null)` — removed (deprecated shim).
- `WeaveTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)` — removed (deprecated shim).
- `public typealias WeaveIconAction = com.muthukumar.weave.WeaveIconAction` in `com.muthukumar.weave.components` — removed. The real type in `com.muthukumar.weave` is unchanged.
- Internal only: catalog `GroupedRow`, `ComponentLine` and `TemplateLine` deleted (catalog screens now use `LazyListScope.weaveGroup`).
- Nothing added, nothing else changed. `@WeaveChanged` text on `WeaveSegmented`/`WeaveTabs` no longer says "the index call is a deprecated shim".

## Shared-file requests (Opus applies; copy exactly)
### docs/migration-0.2.md
All five already have an entry, but four of them still say the old call compiles. Points (a)–(e) are the replacement lines; delete the stale sentence named in each.
- (a) `WeaveSwipeActions`: delete "The old call still compiles, with a warning." Old: `WeaveSwipeActions(startAction = a, endAction = b) { row }` New: `WeaveSwipeActions(startActions = listOf(a), endActions = listOf(b)) { row }`
- (b) `WeaveSegmented`: delete "The old calls still compile, with a warning and a quick fix." Old: `WeaveSegmented(listOf("Day", "Week"), index, { index = it })` New: `WeaveSegmented(listOf("Day", "Week"), choice, { choice = it }, label = { it })` — and, for an app that keeps an index: `WeaveSegmented(words.indices.toList(), index, { index = it }, label = { words[it] })`
- (c) `WeaveTabs`: same deleted sentence as (b). Old: `WeaveTabs(labels, index, { index = it })` New: `WeaveTabs(labels, choice, { choice = it }, tab = { WeaveTab(it) })` — and, for an app that keeps an index: `WeaveTabs(labels.indices.toList(), index, { index = it }, tab = { WeaveTab(labels[it]) })`
- (d) `WeaveAvatar`: delete "The `Dp` overload still compiles, with a warning." Old: `WeaveAvatar("Ada", size = 40.dp)` New: `WeaveAvatar("Ada", size = WeaveAvatarSize.Md)`
- (e) `WeaveIconAction`: delete "The old name stays as a deprecated typealias for one release." Old import: `import com.muthukumar.weave.components.WeaveIconAction` New import: `import com.muthukumar.weave.WeaveIconAction`
### Other
- Regenerate and commit the generated files this removal changes (the gate restores non-owned generated files): `./gradlew weaveDocs weaveAbiUpdate` — `docs/components.md`, `docs/components.json`, `docs/index.md`, `components/api/*.api`, `components-extended/api/*.api`. I did not commit any of them.

## Verify results
| Step | Command | Result |
|---|---|---|
| Compile all modules + own tests, batch 1 | `python3 docs/program/tools/t.py WeaveSegmentedTest WeaveSwipeActionsTest WeaveFullScreenSheetDemoTest CatalogSmokeTest WeaveListScreenTest WeaveMarkdownTest` | pass — 15 + 15 + 2 + 19 + 38 + 2 tests, 0 failed (first run, before caller fixes, reported the 20 expected compile errors) |
| Own tests, batch 2 | `python3 docs/program/tools/t.py WeaveTabsTest WeaveAvatarTest WeaveIconButtonPairTest WeaveFocusRingTest WeaveFullScreenSheetTest` | pass — 18 + 23 + 5 + 9 + 14 tests, 0 failed |
| Own tests, batch 3 | `python3 docs/program/tools/t.py WeaveHapticsTest WeaveListRowTest WeaveSwitchTest WeaveTopBarTest` | pass — 6 + 35 + 14 + 36 tests, 0 failed |
| Architecture (unused imports etc.) | `python3 docs/program/tools/t.py WeaveArchitectureTest` | pass — 8 passed (first run failed on one unused import in FlowsScreen, deleted, then pass) |
| No shim left | `grep -rn "@Deprecated" --include="*.kt"` over every module's sources (build outputs excluded) | no lines |
| Gate | `python3 docs/program/tools/gate.py W1-Z` | pass — see the Gate line stamped by the gate itself |

## Snapshots reviewed
- None recorded, changed or deleted (brief note 10: no new pictures). Every snapshot test named above ran in verify mode against its existing pictures and passed, so the migrated calls render pixel-identical pictures: WeaveSegmented, WeaveTabs (+scrollable), WeaveAvatar (+presence/edit/picture), WeaveSwipeActions, WeaveFocusRing tab/segment, WeaveFullScreenSheet (+tablet), WeaveTopBar (+slots), WeaveListRow states and the switch snapshots. The catalog screens have no snapshot tests; CatalogSmokeTest (every demo and recipe in every theme, screen tabs, empty states, search) passed unchanged.

## Deviations from spec
- `GroupedRow` replacement (note 6): the brief names a `Modifier.weaveGroup…` in foundation `WeaveGroup.kt`, but that file has no `Modifier.weaveGroup` — it provides `WeaveGroupLayout`, `weaveItemShape` and `LocalGroupPosition`. I used `LazyListScope.weaveGroup` (`components/WeaveLazyGroup.kt`, built on the foundation group) at the four LazyColumn callers: same surface ground, container corners on the first/last row, `space05` gap between rows and none at the group ends, with each section header kept as its own lazy item. CatalogSmokeTest and its accessibility checks pass as they were. If a `Modifier.weaveGroup` was meant to exist in foundation, it is missing — see Open questions.
- Choosing by value (note 4): callers that keep an Int index state (PatternsScreen MicroDemo, FormRecipe priority, ListRecipe filter, TabsSheetsRecipe tab) keep the index as the value — `options = words.indices.toList()`, `label = { words[it] }` — with no `indexOf` anywhere. Stateless literal calls (selected index with an empty `onSelect`) now select the word itself ("Normal", "Week", "Done", "Comfortable", "Open"); they select the same option, so their pictures are unchanged.
- Old-shim tests (note 5), old test → new test covering the same behaviour:
  - `WeaveSegmentedTest.theIndexShimAndTheValueCallBothChoose` → `theValueCallChoosesForIntAndForStringValues` (the Int- and String-value parts kept; clicking by text is also covered by `twoQuickTapsLandOnTheLastOne` and `aChoiceTicksOnceAndTheChosenOptionIsSilent`).
  - `WeaveTabsTest.theIndexShimAndTheValueCallBothChoose` → `theValueCallChoosesForIntValues`.
  - `WeaveSwipeActionsTest.deprecatedCallStillTriggersAndPlainRowCompiles` → `singleActionListsTriggerAndPlainRowCompiles` (same swipes and assertions on the list API; both-sides-single-action swiping is also covered by `rtlMirrorsStartAndEnd`).
  - Avatar `Dp` overload: no test called it (no `.dp` avatar size anywhere in WeaveAvatarTest); its only caller was `WeaveTopBarTest.barSlotsAndBadges` at `size = Weave.space.space10` (40.dp), now `WeaveAvatarSize.Md` with the same snapshot passing.
  - `WeaveIconAction` typealias: no test used the alias — every caller already imports `com.muthukumar.weave.WeaveIconAction`; `WeaveIconButtonPairTest` covers the pair with the real type.
  - The `@Suppress("DEPRECATION")` that only stood for the swipe shim is gone with that test. The ones in `testing/…/WeaveA11y.kt` (Android) and `TestingHelpersSelfTest` (Compose's deprecated `invisibleToUser`, not one of the five) stay, untouched.
- `@WeaveChanged` strings and private helper comments trimmed where they claimed a shim ("deprecated shim", "behind both overloads", "the dp overload…") so no KDoc asserts a declaration that no longer exists. Wording only; no behaviour or picture change.
- No `prove.py` run, per brief note 10 for this package.

## Open questions for Opus
- Note 6's `Modifier.weaveGroup` does not exist in foundation `WeaveGroup.kt` (see Deviations). Is `LazyListScope.weaveGroup` the intended replacement, or should a Modifier form be added to foundation in another package?
- The five migration entries in `docs/migration-0.2.md` still say the old calls compile (shared-file request above) — confirm the replacement sentences.

## What slowed me down
- The brief is stored as one very long line, so the read tool truncated it and the package text had to be re-read in slices · 2 runs · storing briefs wrapped (one paragraph per line) would make them readable in one read.
- The brief names a `Modifier.weaveGroup…` in foundation `WeaveGroup.kt` that does not exist; finding the real `LazyListScope.weaveGroup` and confirming its look matches `GroupedRow` took several searches across foundation and components · 3 searches · naming the exact symbol and file in the brief would have saved the hunt.
- The first `t.py` compile run after deleting the shims only reached the components and components-extended errors; catalog errors surfaced on the next run · 2 compile runs · expected behaviour for Gradle, but one line saying "fix these, re-run for the next module" would have set that expectation.
