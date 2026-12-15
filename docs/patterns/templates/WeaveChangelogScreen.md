# WeaveChangelogScreen

A "What's new" changelog screen: a list of releases newest first, each with its version and date as a heading,
highlight bullets, optional Markdown notes and an "Installed" badge on the current version. When `onUpdate` is
given, an "Update available" banner sits above the releases.

Kind: Settings · Since 0.2.0.

## API

```kotlin
@Immutable public data class WeaveRelease(
    val version: String,
    val date: LocalDate,
    val highlights: List<String>,
    val markdown: String? = null,
)

@Composable public fun WeaveChangelogScreen(
    releases: List<WeaveRelease>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    current: String? = null,
    onUpdate: (() -> Unit)? = null,
)
```

## Anatomy

- **Top bar** — Back (when `onBack` is non-null) and the title "What's new"; the bar pads itself, pass no inset
  modifier.
- **Update banner** — when `onUpdate` is non-null, a `WeaveBanner` titled "Update available" with the action
  "Update" is the first item of the list, so it scrolls away with the releases. Its action calls `onUpdate`; when
  `onUpdate` becomes null or non-null while the screen is open, the banner collapses or expands with the theme's
  motion, the list keeps its place, and a tap while the banner is leaving does nothing.
- **Releases** — shown in the order given; the app puts the newest first and the template never sorts them. Each
  release is a heading for TalkBack containing its version, an "Installed" badge when its version equals `current`
  (the badge arrives and leaves with motion when `current` changes) and its date through `WeaveFormat.relativeDate`.
- **Highlights** — each point is a bullet whose wrapped lines start under the highlight's own text, not under the
  dot. Empty highlights show no bullet block.
- **Markdown** — non-blank `markdown` renders through `WeaveMarkdown` under the highlights; links open through the
  platform's `LocalUriHandler`, and an address the phone cannot open (no browser) is ignored instead of crashing.
  `WeaveMarkdown` remembers its parsed blocks for the current text, so a long (20,000-letter) note is not reparsed
  while the list scrolls.
- **Empty** — an empty `releases` list shows "Nothing new yet" with the history icon; the update banner still shows
  above it when `onUpdate` is given.

Releases key by index and version and highlights key by index, so two releases of the same version and duplicate
highlights keep their own place and never crash.

## Insets, width and rotation

- Rows scroll behind the navigation bar and the last one can be scrolled clear of it. The list ends at the keyboard and
  beside a cutout. The top bar pads itself.
- On Medium and wider windows the list is capped at `Weave.size.contentMaxWidth` (640 dp) and centred while the
  ground fills the window; release rows and the banner share the same centred column.
- The scroll position survives rotation; right to left mirrors the bar and places bullets on the right of the text.
- At 200 % text on a 320 dp phone bullets and Markdown wrap; Tamil, Hindi and ₹ text is not clipped.

## Recipe

[`WeaveChangelogScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveChangelogScreenRecipe.kt)
shows Seva's 2.4.0, 2.3.0 and 2.2.0 releases with fixed dates, installed 2.3.0 and an Update banner that installs
2.4.0 and removes the banner.

```kotlin
var updated by remember { mutableStateOf(false) }
WeaveChangelogScreen(
    releases = releases,
    onBack = onBack,
    current = if (updated) "2.4.0" else "2.3.0",
    onUpdate = if (updated) null else ({ updated = true }),
)
```

## Accessibility

- Each release's version, badge and date merge into one heading node, so a reader hears "Installed" with its
  release.
- The update banner is a `WeaveBanner` live region with a labelled "Update" action; the leaving banner ignores
  taps and is removed from the tree when its exit finishes.
- Bullets are decorative text beside the highlight text; the highlight reads as one sentence.
- Markdown highlights and links use the app's theme colours through `WeaveMarkdown`.

## Shared component note

`WeaveMarkdown` link spans currently expose an unlabelled clickable node without a role to Weave's legacy
semantics accessibility check, so the recipe's Markdown uses bold styling without a link and linked Markdown is
tested in the template test without that check. See the W4-05 report for the shared-file request.

## Related

- `WeaveRelease`, `WeaveBanner`, `WeaveBadge`, `WeaveMarkdown`, `WeaveEmptyState`, `WeaveTopBar`
- `WeaveSettingsScreen`, `WeaveAboutScreen`
