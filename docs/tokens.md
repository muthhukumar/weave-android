# Themes and tokens

A Weave theme is one JSON file, `tokens/<app>.tokens.json`, plus (optionally) font files in
`themes/<app>/src/main/res/font/`. Kotlin is generated from the JSON on every build; never write it by hand.

## Make a new theme

1. Copy `tokens/template.tokens.json` to `tokens/<app>.tokens.json` and set `"name": "<app>"`
   (lower-case, matches the file name) and `"displayName"`. (Phase 2 adds `./gradlew newTheme --name=<app>`.)
2. Add `include(":themes:<app>")` to `settings.gradle.kts` and copy `themes/quill/build.gradle.kts`,
   changing the namespace.
3. Edit the values. Run `./gradlew weaveCheck`. Every problem is listed with a `Fix:` line — do what it says.

The app then calls the generated wrapper: `<App>Theme { … }` (e.g. `TideTheme(mode = TideMode.System) { }`).

## Format at a glance

| Section | What it holds |
|---|---|
| `modes` | colour modes, each `{"dark": true/false}`; at least one dark and one light |
| `defaultModes` | which mode `System` uses when the device is dark / light |
| `fonts` | font families: `{"resource": "<res/font name>", "variable": true}` or `{"system": "sans|serif|mono"}` |
| `color` | every colour role → `{"<mode>": "#RRGGBB"}`, or `{"hex": "#RRGGBB", "alpha": 0.7}` for translucent |
| `palette` | exactly 8 categorical colours (tags, projects, chart series) |
| `type` | 14 text roles: `font`, `size`, `lineHeight` (sp), `weight`, optional `tracking` (sp), `italic`, `tabular` (`figure`, `numeral`, `mono` and `code` must set it) |
| `shape` | corner radius (dp, or `"full"`) for control, container, sheet, dialog, pill, indicator; optional `button` (default: control) |
| `space` | screenGutter, sectionGap, rowGap, sheetInset, cardInset (dp); the 4dp scale is shared |
| `size` | touchMin (≥ 48), row heights (≥ touchMin), icon sizes; the avatar, control and layout-width steps are the same in every theme (defaults on `WeaveSize`) |
| `motion` | durations (ms, growing), easings (cubic-bezier), springs (damping, stiffness), pressScale |
| `style` | `elevation`: borders, shadows or tonal; `icons`: `default` (Weave's Lucide set) or `custom` (the theme module defines `internal val <App>Icons: WeaveIcons = WeaveIcons.Default.copy(…)`); `headerCase`: `upper` (default) or `sentence` for section headers; `navLabels`: `true` (default) or `false` for an icon-only nav bar |
| `extras` | app-only colours (`extras.color`), read through `<App>Theme.extras`; shared components never use them |

The full list of roles, which ones are optional and how optional ones are derived lives in
`build-logic/src/main/kotlin/weave/tokens/TokenSpec.kt`.

### Status ink, code, charts and trends

Each status role has three colours: the strong `danger` (a fill, a dot, a 3:1 icon), the tinted
`dangerSubtle` (a badge or banner ground) and `dangerText` (text and thin icons on any ground). The
`*Text` role is derived, like almost everything below, so a theme gets it without edits:

| Role | Derived from |
|---|---|
| `dangerText`, `successText`, `warningText`, `infoText` | the first 5% step from the status colour toward `text` that reaches 4.5:1 on `*Subtle`, `background`, `surface` and `surfaceOverlay` |
| `highlight` (the ground behind search matches) | 24% `warning` over `background` |
| `chartGrid`, `chartAxis` | `divider`, `textTertiary` |
| `codeInline`, `codeInlineGround` | `accentText`, `accentSubtle` |
| `diffAddedGround`, `diffRemovedGround` | `successSubtle`, `dangerSubtle` |
| `syntaxKeyword`, `syntaxString`, `syntaxNumber`, `syntaxComment`, `syntaxType`, `syntaxFunction` | `accentText`, `successText`, `warningText`, `textTertiary`, `infoText`, `text` |
| `trendUp`, `trendDown` | `successText`, `dangerText` |

Any of them can be set in the theme to override the derivation (Quill's light mode pins `successText`,
`warningText` and `infoText` so that its code colours also reach 4.5:1 on the raised code block). For text
and icons on a solid status fill use `Weave.colors.contentOn(fill)`: black or white, whichever contrasts
more, with the fill measured as if it were opaque. `accentPressed` no longer exists; it was never used.

## Values every theme shares

Four token groups are not in the JSON: they are the same in every theme, so they are constants on their classes
and read through `Weave`:

| Accessor | What it holds |
|---|---|
| `Weave.metrics` | gesture constants and fractions: sheet max height and dismiss distance, drawer width (capped by `size.drawerMaxWidth`), swipe threshold and icon growth, pull resistance and overshoot, carousel scale, reorder lift scale, thumbnail and media ratios, chart bar width and corner, heatmap gap, slider thumb, nav label cap, badge max count |
| `Weave.opacity` | alphas: `hover`, `focus`, `pressed`, `dragged`, `dimmed`, `track`, `tileGround`, `skeletonHighlightLight/Dark`, `thinkingMin` |
| `Weave.stroke` | line widths: `hairline` (one **pixel** at any density, so it is `1/density` dp), `emphasis`, `focus`, `chartLine` (2dp) and `icon` (1.75 on the 24-unit grid) |
| `Weave.timing` | reading pauses in ms: `snackbarShort`, `snackbarLong`, `confirmHold`, `tooltipHold`, `undoWindow`, `searchDebounce`, `secretAutoHide`, `resendCooldown` |
| `WeaveZ` | local drawing order for `Modifier.zIndex`: `content`, `raised`, `sticky`, `inlineOverlay`, `dragging` |

A component may not write a literal alpha, fraction or duration of its own: a literal there would ignore these.
The architecture tests flag a literal alpha in `Modifier.alpha(…)`, `graphicsLayer { alpha = … }` and
`color.copy(alpha = …)` (`0f` and `1f` alone are fine).

## Rules the build enforces

- Every required role present in every mode; unknown keys rejected (with "did you mean").
- Contrast, after compositing translucent colours: text, textSecondary, textTertiary ≥ 4.5:1 on
  background, surface and surfaceRaised; accentText ≥ 4.5:1; onAccent on accent and onDanger on danger
  ≥ 4.5:1; onNavSelected on navSelected ≥ 4.5:1; status colours, borderStrong, focusRing and brand ≥ 3:1
  on background.
- Status ink: each `*Text` ≥ 4.5:1 on its own `*Subtle` ground and on background, surface and
  surfaceOverlay; `text` ≥ 4.5:1 on `highlight`; each `syntax*` colour ≥ 4.5:1 on `surfaceRaised`.
- Control edges: `borderStrong` ≥ 3:1 on background, surface and surfaceRaised; `focusRing` ≥ 3:1 on
  background and surface.
- Adjacent grounds differ by ≥ 1.06:1 in every mode: each surface tier from the one below, controlGround from
  background, surface and sheetGround, sheetGround (the ground of sheets) from surface, and skeleton
  (≥ 1.10:1) from background and surface. Under elevation `borders` a strong enough border may do the separating.
- touchMin ≥ 48dp and rows ≥ touchMin; durations grow instant → deliberate.
- Tabular figures (`"tabular": true`) on `figure`, `numeral`, `mono` and `code`, so a number never jumps
  sideways as it changes. The one exception is Northstar's `numeral`, which stays proportional until the package
  that re-records `WeaveRollingNumber`'s screenshots; `TokenSpec.tabularExceptions` lists it.

## Adding a token role (Weave contributors)

1. Add it to `TokenSpec` — as required (major version) or with a derivation (minor version).
2. Add the field to the runtime class in `foundation` and to `KotlinGenerator` if it is a new section.
3. Run `./gradlew weaveCheck`; existing themes get the derived value without edits.
