# WeaveProfileScreen

A person or entity profile: a top bar with the name, a collapsible hero header, a pinned tab row over swipeable
pages, and the five screen states (Loading, Empty, Error, Offline, Content).

## When to use

Use it for a profile or account page whose header is supplied by the app (avatar, cover, stats, follow/message
actions) and whose tabs hold lists such as posts and likes. For a single record page use `WeaveDetailScreen`.

## API

```kotlin
@Composable public fun <T> WeaveProfileScreen(
    name: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    header: @Composable () -> Unit,
    tabs: List<T> = emptyList(),
    selectedTab: T? = null,
    onTabSelect: (T) -> Unit = {},
    tab: (T) -> WeaveTab = { WeaveTab(it.toString()) },
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    page: @Composable (T) -> Unit,
)
```

## Anatomy and scrolling

- **Top bar** — `WeaveTopBar` with `name` as its title, shown only once the header's own heading has scrolled under it (always without one), Back when `onBack` is non-null and `actions` at the end.
  It is the same node through every status.
- **Header** — the `header` slot, usually `WeaveHeroHeader`, with cover, avatar, stats, follow/message actions.
- **Tabs and pages** — `WeaveTabPager` pinned under the header. Each tab's label, icon and badge come from the
  non-composable `tab` lambda; because `Weave.icons` is composable, precompute any `WeaveTab` values that need
  icons in the composable body and map values to them in `tab`.
- **Collapsing** — one vertical drag first collapses the header (the header moves up with the finger and is clipped),
  then the remaining scroll goes to the selected page. Scrolling back to the top of the page brings the header
  back. This needs the page to own a vertical scrollable (for example a `LazyColumn`); a page without one has
  nothing to drag. The collapse offset is saved across configuration changes.
- **Pinned tabs** — once the header is gone the tab row sits under the top bar and stays there while the page
  scrolls on. Switching tabs leaves the header where it is, and each tab keeps its own scroll position.
- **Gestures** — horizontal swipes switch tabs, horizontal scrolling content inside a page (for example a
  `LazyRow` or `horizontalScroll`) consumes its own drag, and the template consumes only vertical scroll so the
  system Back edge gesture is untouched.
- **Page height** — `page` is an ordinary composable inside a bounded pager page, so it can hold its own
  `LazyColumn` without an endless-height crash.

## Tabs variations

- `tabs` empty: no tab row and no page is shown; `header` fills the body in a vertical scroll and `page` is not
  called.
- one tab: the row shows one tab and its page; swiping cannot move away from it.
- `selectedTab` null, or not in `tabs`: no tab is marked and the pager shows its first page; a tap or swipe
  still reports `onTabSelect`.
- `tabs` changing while shown: the pager re-finds the selected value's page; a removed selected value marks
  nothing and shows the first page; an empty list leaves the header alone. Nothing crashes.
- Page keys are positional and Bundle-safe, so each tab's scroll is kept while the tab list is stable.

## States

| `status` | What shows |
|---|---|
| `Content` | `header`, the tab row and the selected page. |
| `Offline` | The same header/tabs/pages with a warning banner above them; the page scroll position is kept across Content, Offline, Content. |
| `Loading` | A `WeaveSkeleton` over `header`'s shape, announced as "Loading" once; the header controls are covered, out of reach and hidden from TalkBack; tabs and pages are not composed. The bar, name and Back are there. With `tabs` empty only the header skeleton shows, matching the loaded empty-tab page; with tabs, a tab-row and row skeletons follow. |
| `Empty` | Built-in "Nothing here yet" / "This profile has nothing to show yet." with the person icon. |
| `Error` | Built-in "Couldn't load this profile" / "Check your connection and try again." with `onRetry`. |

Changing status cross-fades with `fadeThrough`; the outgoing body is hidden from accessibility at once.

## Insets and windows

- The top bar clears the status bar and horizontal cutouts; the body applies horizontal and bottom safe-drawing
  insets (including keyboard) once. The last page row can scroll clear of the keyboard.
- Reading content is capped at `Weave.size.contentMaxWidth` and centred on Medium and wider windows while the
  background fills the window; the top bar spans the window.
- At 200 % text on a 320 dp phone, the header, stats and tab row wrap without clipping their text; Tamil, Hindi
  and ₹ values are tested.

## Recipe

`catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveProfileScreenRecipe.kt` shows a person's profile
with a cover, avatar edit dialog, stats, Follow/Message actions, Posts and Likes tabs, ₹ amounts and Tamil/Hindi
posts.

```kotlin
val postsTab = WeaveTab("Posts", icon = Weave.icons.grid)
val likesTab = WeaveTab("Likes", icon = Weave.icons.heart)
WeaveProfileScreen(
    name = "Ananya Iyer",
    onBack = onBack,
    header = {
        WeaveHeroHeader(
            title = "Ananya Iyer",
            subtitle = "Food writer · Chennai",
            leading = { WeaveAvatar("Ananya Iyer", size = WeaveAvatarSize.Xl, onEdit = { editPhoto = true }) },
            stats = listOf(WeaveHeroStat("Posts", "128"), WeaveHeroStat("Followers", "12.4K")),
            actions = { WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following") },
        )
    },
    tabs = listOf("Posts", "Likes"),
    selectedTab = selected,
    onTabSelect = { selected = it },
    tab = { label -> if (label == "Posts") postsTab else likesTab },
    page = { label ->
        if (label == "Posts") {
            LazyColumn(Modifier.fillMaxSize()) { /* post cards with ₹ amounts and Tamil/Hindi text */ }
        } else {
            LazyColumn(Modifier.fillMaxSize()) { /* likes */ }
        }
    },
)
```

## Accessibility

- The top bar title is a heading; Back and actions are labelled icon buttons.
- Tabs are `Tab` controls with selected state; horizontal tab pages are reachable by swipe and tab tap.
- While Loading the header is hidden from TalkBack and "Loading" is said once; while the header is collapsed it
  is hidden from TalkBack but the tabs remain reachable.
- At 200 % text on 320 dp every label stays whole or ellipsizes on purpose.

## Related

- `WeaveDetailScreen`
- `WeaveHeroHeader`, `WeaveAvatar`, `WeaveTabPager`, `WeaveToggleButton`, `WeaveTopBar`, `WeaveSkeleton`
