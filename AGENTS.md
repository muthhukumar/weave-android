# Weave — Repository Guide

Weave is the shared Jetpack Compose design system for the user's Android apps. Read `SPEC.md`
(architecture & tokens), `PLAN.md` (current phase), and `docs/qa-checklist.md` (UI quality bar).

## The One Command

```bash
./gradlew weaveCheck
```

Run before every commit. CI runs this exact command. Fix failures at the root—never suppress,
baseline, or disable a Weave check.

## Module Map

- `foundation`: tokens, `WeaveTheme`, Layer 0 primitives (`WeaveSurface`, `WeaveInteractive`,
  `WeaveGroupScope`, `WeaveScreens`), closed motion physics, haptics, icons.
- `components`: **Tier 1 Core** (~25 everyday components) + packages `lintPublish`.
- `components-extended`: **Tier 2** opt-in widgets (depends on `components`).
- `components-data`: **Tier 3** opt-in charts & content blocks (depends on `components`).
- `themes/northstar`: the one published theme. `themes/quill`: tests and catalog only. Other themes live in their app.

## Core Rules (Enforced by Build)

- **Tokens only:** All colors, type, shapes, spacing, sizes, icons, and motion come from `Weave.*`.
  No raw colors, off-scale dp literals, `MaterialTheme.*` reads, or raw `tween`/`spring`/ms literals.
- **Layer 0 primitives only:** Components in `components*` never call raw `.clickable()`,
  `.border()`, or `.background()`. Always compose with `WeaveSurface` and `WeaveInteractive`
  (`PressScale`, `TonalRipple`, `NoRipple`) so ripples, borders, and `LocalContentColor` stay exact.
- **Motion discipline:** Use the closed `Weave.motion.*` vocabulary: spatial springs `snappy`/`gentle`
  for movement, size and scale; zero-overshoot effects springs `enter`/`color` for opacity and colour;
  loops `pulse`/`spin`/`shimmer`/`ambientLoop`; and transitions picked by context: `tabSwitch` (peer tabs),
  `screenPush` (parent → child), `modalSheet` (task), `sharedAxis` (steps inside one container), `popover`
  (trigger → menu), `dialog` (interruption), `crossDissolve` (root reset), plus `fadeThrough`, `expandCollapse`,
  `numberRoll`. The matrix is in SPEC.md › Motion. Never add exit curves or new motions in an app. Keep list scrolling native and plain: lazy items need a stable `key`;
  `Modifier.animateWeaveItem` is opt-in for lists that change on screen.
- **Overlay selection:** `WeaveDialog` = short confirmations and destructive alerts (1–2 actions, no keyboard).
  `WeaveSheet` = quick light choices, toggles and filters (no heavy scrolling, no keyboard form).
  `WeaveFullScreenSheet` = any creation or editing flow, multi-field input, content that overflows a sheet, or a
  flow that opens its own pickers; it closes with an X, never a back arrow.
- **Performance:** read animated values in the draw or layout phase (`graphicsLayer { }`, `ColorProducer`
  overloads), never in composition. No `Path()`, `Paint()` or `Brush.*` inside a draw block. Every composable
  stays skippable with stable parameters (`weaveStabilityCheck`; outside types go in `gradle/compose-stability.conf`).
- **Haptics:** Core components play their own (table in SPEC.md › Haptic Grammar); never add a second one. Apps call
  only `Weave.haptics.confirm()` (created, sent) and `.reject()` (a form with errors). Row taps, buttons, Back and cancel
  are silent. Opt out with `hapticsEnabled = false` on the theme.
- **Groups:** rows share one inset and one height; a slider goes in `WeaveListRow(control = …)`, never hand-padded.
- **Navigation:** Screens use `WeaveScreens` (`screenPush` transition) and preserve scroll position on
  back navigation by default (`keepState = true`).
- **Generated files:** Never hand-edit generated token Kotlin files in `build/`. Edit
  `tokens/<theme>.tokens.json` instead.

- **Text fields:** `WeaveTextField` = the boxed field of a form. `WeaveInlineTextField` = text edited where it is read
  (a title, notes, a checklist line): no box, no padding, nothing moves when it is tapped.
- **Text buttons:** an action without a fill is `WeaveButton(kind = WeaveButtonKind.Text)`, never `WeaveLink` (underlined,
  only for text that opens something to read).
- **Keyboard and sheets:** overlays take the focus from the field underneath and ignore its keyboard
  (`Modifier.ownImePadding`). Never put plain `imePadding()` in an overlay window, and never hide the keyboard by hand.

## Adding Things

- **Upstream first:** when building or migrating an app shows that Weave lacks a reusable component, variant or size
  (an inline borderless input, a text button, a compact button), add it here on Layer 0. Never substitute the wrong
  component (`WeaveLink` for a text button) and never build an app-local workaround. UI that only one app's domain
  needs stays in that app.
- **Component:** `./gradlew newComponent --name=<Name> --category=<Category>`. Build on Layer 0,
  add KDoc + `@Preview` (`WeavePreview { }`) + screenshot test + catalog entry, then run:
  `./gradlew :components:recordRoborazziDebug weaveDocs :components:weaveAbiUpdate weaveCheck`
- **Theme:** `./gradlew newTheme --name=<app> --app=<the app's Gradle root>` makes it in the app, not here; edit the
  app's `tokens/<app>.tokens.json` and build the app.

## Testing on Device

Always install and review the catalog on a **release build**:
```bash
./gradlew :catalog:installRelease
```
Run `docs/qa-checklist.md` across Northstar and Quill in both light and dark modes before
marking any UI task complete.

The phone gets the catalog through Parcel: pushing a tag `catalog-v<version>` builds and signs it
(`.github/workflows/catalog-apk.yml`). Tag it only when the owner asks. Tags `v<version>` publish the libraries: the steps
are in `docs/releasing.md`.

## Shell Note

`ls` is aliased to `eza` on this machine and hangs in this repo; use `/bin/ls`.
