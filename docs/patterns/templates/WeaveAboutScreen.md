# WeaveAboutScreen

An about screen: the app's icon, name and version, rows for the app's links, a lazy list of open-source licences
and an optional footer. Use it for "About" and "Licences"; the template owns the header, lists, insets and motion.

Kind: Settings · Since 0.2.0.

## API

```kotlin
@Immutable public data class WeaveLicense(
    val name: String,
    val license: String,
    val url: String? = null,
)

@Composable public fun WeaveAboutScreen(
    appName: String,
    version: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    links: List<Pair<String, () -> Unit>> = emptyList(),
    licenses: List<WeaveLicense> = emptyList(),
    onCopyVersion: (() -> Unit)? = null,
    footer: String? = null,
)
```

## Anatomy

- **Top bar** — Back (when `onBack` is non-null) and the title "About"; the bar pads itself, pass no inset modifier.
- **Header** — centred: the optional `icon`, `appName` as a heading in the headline style (centred, wraps instead of
  clipping for long Tamil, Hindi or English names), and `version`.
- **Version** — with `onCopyVersion` the version is one 48 dp tap target; a tap or a long press plays the confirm
  haptic and calls `onCopyVersion` once. The template never touches the clipboard. Without `onCopyVersion` it is
  plain text.
- **Links** — `links` in order as `WeaveListRow`s with a chevron, each running its callback; the section is "Links"
  and is left out when empty.
- **Licences** — `licenses` in order as `WeaveListRow`s showing name and licence; the section is "Licences" and is
  left out when empty. A licence with a `url` shows an external icon and opens the address through
  `LocalUriHandler`; a licence with no `url` is plain text, not a button. An address the phone cannot handle (no
  browser) throws `IllegalArgumentException` and is ignored, doing nothing else. The list is lazy, so hundreds of
  licences compose only the rows on screen.
- **Footer** — an optional small line under the licences.

Links and licences key by index, so two entries with the same name keep separate rows and never crash. Optional
icon and footer arrive and leave through `WeaveVisible` with the theme's motion.

## Insets, width and rotation

- Rows scroll behind the navigation bar and the last one can be scrolled clear of it. The list ends at the keyboard and
  beside a cutout. The top bar pads itself.
- On Medium and wider windows the list is capped at `Weave.size.contentMaxWidth` (640 dp) and centred while the
  ground fills the window.
- The scroll position survives rotation; right to left mirrors the bar and content.
- At 200 % text on a 320 dp phone the long app name wraps centred and links, licences and footer stay reachable.

## Recipe

[`WeaveAboutScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveAboutScreenRecipe.kt)
shows the about screen for Seva with a custom `WeaveSurface` logo, version `2.4.0 (240)`, Website / Privacy policy /
Terms of use links, five licences (Material Icons has no URL), version copy through `LocalClipboard`, and the footer
"Made in Chennai, India · © 2026 Seva Labs".

```kotlin
WeaveAboutScreen(
    appName = "Seva",
    version = "2.4.0 (240)",
    onBack = onBack,
    icon = { WeaveIconTile(Weave.icons.sparkles) },
    links = listOf("Website" to {}, "Privacy policy" to {}),
    licenses = listOf(
        WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/"),
        WeaveLicense("Material Icons", "Apache 2.0"),
    ),
    onCopyVersion = { copyToClipboard("2.4.0 (240)") },
    footer = "Made in Chennai, India",
)
```

## Accessibility

- `appName` is a heading; with `onCopyVersion` the version has the Button role and a 48 dp target and carries the
  confirm haptic itself; without it the version has no tap action.
- Every link and URL licence is one labelled row; a licence without a URL has no click action and is not offered
  as a button. The decorative external icon has no description.
- The icon and footer are hidden from a screen reader when they are absent.

## Shared component note

`WeaveMarkdown` links (not used on this screen) currently expose a clickable node without a role or label to
Weave's legacy semantics accessibility check; see the W4-05 report for the shared-file request.

## Related

- `WeaveLicense`, `WeaveListRow`, `WeaveTopBar`, `WeaveVisible`
- `WeaveSettingsScreen`, `WeaveChangelogScreen`
