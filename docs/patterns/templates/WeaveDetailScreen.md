# WeaveDetailScreen

A detail page for one record: a title bar with Back, actions and an overflow menu; an optional hero; lazily
laid-out sections; an optional sticky bottom action bar; and the five screen states (Loading, Empty, Error,
Offline, Content).

## When to use

Use it for a record page such as an expense, task, note or group where the content is a list of sections and the
header is a hero component like `WeaveHeroHeader`. If the page is a collection, start from a collection template;
if it is mostly a form, use a form template.

## API

```kotlin
@Composable public fun WeaveDetailScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    hero: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    skeleton: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
)
```

## Anatomy

- **Top bar** — Back (when `onBack` is non-null), `title`, `actions`, and a "More actions" icon button that opens
  `menu`. The bar stays the same node through every status and Back works in every status.
- **Hero** — the optional `hero` slot, usually `WeaveHeroHeader`. It is the first item of the lazy list, so it
  scrolls away with the sections.
- **Sections** — `content` is a `LazyListScope`; each item you add is one section, separated by
  `Weave.space.sectionGap`. `content` is handed the full width: every item that shows content carries
  `Modifier.padding(horizontal = Weave.space.screenGutter)`, so card and group edges sit on the gutter, title,
  stats and buttons sit on the gutter, prose sits on the gutter, and only full-bleed media takes the full width.
  A `WeaveSectionHeader` above a card goes inside the same gutter padding as the card, so its text aligns with the
  text inside the card's rows (gutter + `space4`); a header above prose needs no outer padding, because its own
  start inset is the gutter and lines up with the prose below it. A `WeaveSectionHeader` that is the first item on
  the page passes `topSpace = Weave.space.space0`.
- **Bottom bar** — the optional `bottomBar`, usually `WeaveBottomActionBar`. It sits above the navigation bar and
  keyboard, is shown only for Content and Offline, and the last section scrolls clear of it.
- **Skeleton** — while Loading, `skeleton` fills the body; the bar, title and Back stay there.

## States

| `status` | What shows |
|---|---|
| `Content` | Hero (when given) and the lazy sections, with `bottomBar` when given. |
| `Offline` | The loaded content stays readable with a warning banner above it; the scroll position is kept across Content, Offline, Content. `bottomBar` stays available. |
| `Loading` | The bar, title and Back remain; `skeleton` fills the content; `bottomBar` is hidden. |
| `Empty` | Built-in "Nothing here yet" / "This page has no content yet." with the folder icon; `bottomBar` is hidden. |
| `Error` | Built-in "Couldn't load this page" / "Check your connection and try again." with `onRetry`; `bottomBar` is hidden. |

Changing status cross-fades with `fadeThrough`; the outgoing body is hidden from accessibility at once and the
list state is hoisted so Content → Offline → Content returns to the same row.

## Hero title

With a `hero`, the bar's title isn't there while the hero's own heading is on screen. Once that heading has scrolled
under the bar, the bar's title fades in, so the title is on screen and said once; whatever else the hero holds stays
reachable. Returning to the top fades it out again. Without a `hero`, or with one that has no heading, the title is
there from the start. The title state and list scroll survive rotation.

## Menu

When `menu` is non-null, a "More actions" button opens a `WeaveMenu`. Call the `dismiss` parameter passed to
`menu` before the action runs; the menu closes before a dialog or screen change. Two quick taps on an item act
once.

## Insets and windows

- The top bar applies safe-drawing top and horizontal insets; `bottomBar` handles its own bottom and IME insets.
- The content applies horizontal safe-drawing insets always, and bottom (including keyboard and cutout) insets
  when there is no bottom bar. When a bottom bar is present, the list sits above it in the scaffold so the last
  section can scroll clear.
- Reading content is capped at `Weave.size.contentMaxWidth` (640 dp) and centred on Medium and wider windows
  while the background fills the window; the bottom bar keeps its own end-aligned layout inside that width on
  wide windows.
- At 200 % text on a 320 dp phone, labels wrap or ellipsize rather than clipping; Tamil, Hindi and ₹ amounts are
  tested.

## Recipe

`catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveDetailScreenRecipe.kt` shows an expense detail
with a hero, meta chips, a detail group, Markdown notes, a bottom action bar and a delete confirmation opened from
the overflow menu.

```kotlin
var confirmDelete by remember { mutableStateOf(false) }
WeaveDetailScreen(
    title = "Diwali home renovation",
    onBack = onBack,
    hero = {
        WeaveHeroHeader(
            title = "Diwali home renovation",
            subtitle = "Kumar Traders · ₹18,500",
            meta = { /* meta chips */ },
        )
    },
    menu = { dismiss ->
        WeaveMenuItem("Delete", onClick = { dismiss(); confirmDelete = true }, icon = Weave.icons.delete, danger = true)
    },
    bottomBar = { WeaveBottomActionBar(/* amount and actions */) },
    skeleton = { WeaveSkeleton(loading = true) { /* same shape as content */ } },
    content = {
        item(key = "details") {
            Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                WeaveSectionHeader("Details")
                WeaveDetailGroup { row("Paid to", "Kumar Traders") }
            }
        }
        item(key = "notes") {
            Column(Modifier.fillMaxWidth()) {
                WeaveSectionHeader("Notes")
                WeaveMarkdown(markdown, Modifier.padding(horizontal = Weave.space.screenGutter))
            }
        }
    },
)
WeaveDialog(
    visible = confirmDelete,
    onDismiss = { confirmDelete = false },
    title = "Delete expense?",
    text = "This removes the expense and its notes from your ledger.",
    confirmText = "Delete",
    onConfirm = { confirmDelete = false; onBack() },
    danger = true,
)
```

## Accessibility

- `title` is a heading and is announced once (bar or hero, not both).
- Back and "More actions" have 48 dp targets and content descriptions.
- The menu is dismissed before its action; status bars are headings/announcements from their components.
- Disabled actions keep their label and report disabled to Android's accessibility service.

## Related

- `WeaveProfileScreen`
- `WeaveHeroHeader`, `WeaveDetailGroup`, `WeaveSectionHeader`, `WeaveMarkdown`, `WeaveBottomActionBar`
