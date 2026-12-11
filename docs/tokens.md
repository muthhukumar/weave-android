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
| `type` | 12 text roles: `font`, `size`, `lineHeight` (sp), `weight`, optional `tracking` (sp), `italic`, `tabular` |
| `shape` | corner radius (dp, or `"full"`) for control, container, sheet, dialog, pill, indicator; optional `button` (default: control) |
| `space` | screenGutter, sectionGap, rowGap, sheetInset (dp); the 4dp scale is shared |
| `size` | touchMin (≥ 48), row heights (≥ touchMin), icon sizes |
| `motion` | durations (ms, growing), easings (cubic-bezier), springs (damping, stiffness), pressScale |
| `style` | `elevation`: borders, shadows or tonal; `icons`: `default` (Weave's Lucide set) or `custom` (the theme module defines `internal val <App>Icons: WeaveIcons = WeaveIcons.Default.copy(…)`); `headerCase`: `upper` (default) or `sentence` for section headers; `navLabels`: `true` (default) or `false` for an icon-only nav bar |
| `extras` | app-only colours (`extras.color`), read through `<App>Theme.extras`; shared components never use them |

The full list of roles, which ones are optional and how optional ones are derived lives in
`build-logic/src/main/kotlin/weave/tokens/TokenSpec.kt`.

## Rules the build enforces

- Every required role present in every mode; unknown keys rejected (with "did you mean").
- Contrast, after compositing translucent colours: text, textSecondary, textTertiary ≥ 4.5:1 on
  background, surface and surfaceRaised; accentText ≥ 4.5:1; onAccent on accent and onDanger on danger
  ≥ 4.5:1; onNavSelected on navSelected ≥ 4.5:1; status colours, borderStrong, focusRing and brand ≥ 3:1
  on background.
- Adjacent grounds differ by ≥ 1.06:1 in every mode: each surface tier from the one below, controlGround from
  background, surface and sheetGround, sheetGround (the ground of sheets) from surface, and skeleton
  (≥ 1.10:1) from background and surface. Under elevation `borders` a strong enough border may do the separating.
- touchMin ≥ 48dp and rows ≥ touchMin; durations grow instant → deliberate.

## Adding a token role (Weave contributors)

1. Add it to `TokenSpec` — as required (major version) or with a derivation (minor version).
2. Add the field to the runtime class in `foundation` and to `KotlinGenerator` if it is a new section.
3. Run `./gradlew weaveCheck`; existing themes get the derived value without edits.
