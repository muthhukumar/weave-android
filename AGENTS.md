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
- `themes/<app>`: generated tokens, fonts, icons, and extras per app.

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

## Adding Things

- **Component:** `./gradlew newComponent --name=<Name> --category=<Category>`. Build on Layer 0,
  add KDoc + `@Preview` (`WeavePreview { }`) + screenshot test + catalog entry, then run:
  `./gradlew :components:recordRoborazziDebug weaveDocs :components:weaveAbiUpdate weaveCheck`
- **Theme:** `./gradlew newTheme --name=<app>`, edit `tokens/<app>.tokens.json`, then update
  snapshots/ABI and run `weaveCheck`.

## Testing on Device

Always install and review the catalog on a **release build**:
```bash
./gradlew :catalog:installRelease
```
Run `docs/qa-checklist.md` across Northstar, Tide, and Quill in both light and dark modes before
marking any UI task complete.

## Shell Note

`ls` is aliased to `eza` on this machine and hangs in this repo; use `/bin/ls`.
