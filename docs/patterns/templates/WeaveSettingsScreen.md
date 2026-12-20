# WeaveSettingsScreen

A settings screen: a top bar with Back and an optional search field over lazily laid-out sections the app builds
from `weaveSection`, `weaveGroup` and `WeaveListRow`. Use it for preferences and account settings; the app owns the
rows and filtering, the template owns the bar, search, insets, reading width and scroll behaviour.

Kind: Settings · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveSettingsScreen(
    modifier: Modifier = Modifier,
    title: String = "Settings",
    onBack: (() -> Unit)? = null,
    query: String? = null,
    onQueryChange: ((String) -> Unit)? = null,
    content: LazyListScope.() -> Unit,
)
```

## Anatomy

- **Top bar** — Back (when `onBack` is non-null), `title`, and a `WeaveSearchField` when `onQueryChange` is
  non-null. The bar applies its own top and side insets; pass no inset modifier to it.
- **Search** — the field shows `query.orEmpty()`. The template cannot filter an arbitrary `LazyListScope`, so the
  app filters its sections and rows by `query` as it builds `content`; emit an empty-state item when nothing matches.
  Typing keeps the field's focus, also when no row is left.
- **Sections** — `content` is a `LazyListScope`. The list applies `Weave.space.screenGutter` as horizontal content
  padding, so grouped `WeaveListRow`s, `WeaveSectionHeader` and `WeaveConnectionRow` line up; don't pad them
  again. A first `weaveSection` on the page passes `topSpace = Weave.space.space0`; later ones keep `space5`.
  horizontally yourself.
- **Back** — when `query` is non-blank, the Back button and system Back clear it through `onQueryChange("")` first;
  only a blank search calls `onBack`.

## Insets, width and rotation

- Rows scroll behind the navigation bar and the last one can be scrolled clear of it. The list ends at the keyboard and
  beside a cutout. The top bar pads itself.
- On Medium and wider windows the list is capped at `Weave.size.contentMaxWidth` (640 dp) and centred while the
  screen's ground fills the window; the top bar stays full width.
- The list keeps its scroll position across rotation.
- Right to left mirrors the top bar and field; at 200 % text on a 320 dp phone rows grow with their words and
  Tamil, Hindi and ₹ text is not clipped (app content can still constrain a subtitle with `subtitleMaxLines`).

## Recipe

[`WeaveSettingsScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveSettingsScreenRecipe.kt)
shows a settings screen for Ananya Iyer:

- account row (`Ananya Iyer`, `98765 43210`);
- appearance with `WeaveSegmented` over System, Light and Dark;
- notification switches where the whole row is one target (the recipe helper hides the inner switch from TalkBack
  and keyboard focus) and Quiet hours / Daily summary are disabled while Notifications is off;
- data with `WeaveConnectionRow`s (Google Drive, UPI payment alerts) and Import from file / Export data rows;
- a danger zone whose Delete account row opens `WeaveDialog(danger = true)` with a `WeaveTextField`; the confirm
  button is enabled only when the trimmed text equals `DELETE` ignoring case, two quick taps call `onDeleteAccount`
  once, and Cancel or Back clear the typed word;
- search filtering section and row titles with a "No settings match" empty state.

```kotlin
var query by remember { mutableStateOf("") }
val firstTop = Weave.space.space0
WeaveSettingsScreen(title = "Settings", onBack = onBack, query = query, onQueryChange = { query = it }) {
    val matches = "Ananya Iyer".contains(query.trim(), ignoreCase = true)
    if (matches) {
        weaveSection(key = "account", title = "Account", topSpace = firstTop) {
            weaveGroup(key = "account-rows", items = listOf("account"), itemKey = { it }) {
                WeaveListRow("Ananya Iyer", subtitle = "98765 43210", chevron = true, onClick = {})
            }
        }
    } else {
        item(key = "empty") { WeaveEmptyState("No settings match", icon = Weave.icons.search) }
    }
}
```

## Accessibility

- Back is a 48 dp button labelled "Back"; the search field keeps focus while results change, including the empty
  state.
- Rows take their role and gesture from `WeaveAction`; the recipe's switches read as one switch per row with its
  title and subtitle, and dependent rows report disabled while they are disabled.
- The delete dialog is a modal heading with a labelled field and a disabled confirm button until DELETE is typed.

## Related

- `WeaveListRow`, `WeaveConnectionRow`, `WeaveSegmented`, `WeaveSearchField`, `WeaveDialog`
- `WeaveAboutScreen`, `WeaveChangelogScreen`
