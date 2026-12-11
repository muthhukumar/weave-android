# Weave — guide for agents and contributors

Weave is the shared Jetpack Compose design system for the user's Android apps. One component set;
each app has its own theme. Read SPEC.md (what and why), PLAN.md (phases), PROGRESS.md (where it stands).

## The one command

```
./gradlew weaveCheck
```

Run it before every commit. CI runs exactly this. If it fails, the message says what to fix — fix
that; do not suppress, baseline or work around a Weave check.

## Rules (all enforced by the build)

- Colours, type, shapes, spacing, sizes, icons and **motion** come only from `Weave.*` tokens.
  No colour literals, dp/sp literals off the scale, raw `tween`/`spring`/easings or millisecond literals.
- **Nothing appears, disappears or changes instantly.** Conditional UI goes in `AnimatedVisibility`
  (`Weave.motion.expand()`/`collapse()`) or `AnimatedContent` (`Weave.motion.fadeThrough()`), never behind
  an early `return`; lazy items have a `key` and `Modifier.animateWeaveItem(this, Weave.motion)`; repeated
  children in a Column/Row use `WeaveForEach(items, key) { }`; state-dependent colours/sizes/alpha go
  through `animate*AsState(…, Weave.motion.<spec>())`; changing text/numbers/icons through `AnimatedContent`;
  screens use `sharedAxis`; overlays use `WeaveDialog`/`WeaveSheet`. Weave components follow this too.
- A component parameter whose changes the component animates itself (a tint, an icon swap) is marked
  `@WeaveAnimated`; lint then accepts an `if`/`when` passed straight to it.
- Overlays keep their window only while their transition runs: `if (state.currentState || state.targetState)
  Popup { AnimatedVisibility(state, …) }` with a `MutableTransitionState` (lint accepts exactly this pattern).
- `rememberXState()` composables that return a value are state holders, not components.
- Shared components animate only through `Weave.motion`. A new motion starts as `proposed` in
  `tokens/motion.json` (catalog preview only). Only the user sets `approved`, from the catalog Motion screen.
- Token values live in `tokens/<theme>.tokens.json`; Kotlin token files are generated — never edit them.
- Public API changes are deliberate: update the ABI dump in the same change.
- Components used by only one app stay in that app.

## Adding things

- Component: `./gradlew newComponent --name=<Name> --category=<Text|Actions|Inputs|Display|Layout|Feedback|Overlays|Navigation>`.
  Write the component and its KDoc (no TODO may remain), add screenshot tests for its states, then
  `./gradlew :components:recordRoborazziDebug weaveDocs :components:weaveAbiUpdate` and `./gradlew weaveCheck`.
- Theme: `./gradlew newTheme --name=<app>`, edit `tokens/<app>.tokens.json`, then
  `./gradlew :components:recordRoborazziDebug :themes:<app>:weaveAbiUpdate` and `./gradlew weaveCheck`.
- Previews of Weave components wrap content in `WeavePreview { }` (neutral template theme).

## When weaveCheck fails

Every failure names its fix. The usual ones:
- Lint `Weave*` issue: use the replacement the message names. Never suppress or baseline it.
- Architecture test: the component's shape (name, `@WeaveComponent`, KDoc, `modifier`, preview, test, catalog entry).
- Screenshot verify: if the visual change is intended, `./gradlew recordRoborazziDebug` and review the PNG diff.
- `weaveAbiCheck`: if the API change is intended, `./gradlew weaveAbiUpdate` and commit `api/*.api`.
- Docs stale: `./gradlew weaveDocs`.
- Motion registry: `tokens/motion.json` and `@WeaveMotionApi` disagree; only the user sets `approved`.

## For apps

Apply `id("com.muthukumar.weave.app")` in the app module. It runs `weaveAppCheck` before every build
(no Weave rule disabled in lint.xml, a baseline or Gradle; no app code in a `com.muthukumar.weave` package)
and forces lint `abortOnError`. The lint rules come with `weave-components`.

## Shell note

`ls` is aliased to `eza` on this machine and hangs in this repo; use `/bin/ls`.
