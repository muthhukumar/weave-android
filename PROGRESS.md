# Progress — 2026-12-10

## Goal
One shared Jetpack Compose design system and component library ("Weave") with a separate theme per app
(Northstar, Tide, Parcel; Atlas and Canvas later). It is the foundation for every future Android app,
which may be built by smaller models, so correct use must be enforced deterministically by the build.
Migrate Northstar → Tide → Parcel onto it, upgrading each app to the latest stable toolchain.

## Done
- [x] SPEC.md and PLAN.md approved (motion scope added 2026-12-10).
- [x] Phase 0 (cb0ebb1, 28c06da): repo github.com/muthhukumar/weave-android (private), toolchain,
  build-logic, modules, lint jar packaged into components, `weaveCheck`, CI green.
- [x] Phase 1 (2ce1dda, CI run 48446632704 green): token contract
  (`build-logic/src/main/kotlin/weave/tokens/TokenSpec.kt`), validator with `Fix:` messages and
  contrast/touch/motion rules, Kotlin generator (`weave.theme` plugin → build/), foundation runtime
  (`Weave.*`, `WeaveTheme`, motion vocabulary, haptics), Northstar/Tide/Parcel/template token files,
  `tokens/motion.json`, docs/tokens.md. Tests: 8 token tests, 4 Robolectric theme tests.
- [x] Phase 1 results reported to the user, including the decisions below.

## In progress
Nothing half-done. Working tree is clean at 2ce1dda (plus this file).

## Next
1. `cd ~/workspace/apps/weave && ./gradlew weaveCheck` — confirm green before starting.
2. Phase 2, guardrails (see PLAN.md Phase 2 for the full checklist):
   - `lint/`: rules for raw colour, direct Material components, MaterialTheme reads, fontSize/TextStyle,
     off-scale dp (warning); motion rules: raw tween/spring/keyframes/snap/repeatable/
     infiniteRepeatable/CubicBezierEasing, ms literals in animation calls, AnimatedVisibility/
     AnimatedContent/Crossfade/animate*AsState/animateContentSize/Modifier.animateItem() without a
     Weave.motion spec, Animatable.animateTo and Transition/InfiniteTransition.animate*; @Suppress of
     any Weave ID. Each message names the Weave replacement. Lint tests per rule.
   - App-side `weaveAppCheck` (fails on lint.xml/baselines that disable Weave issues).
   - `@WeaveComponent` annotation + Konsist tests: component rules; tokens/motion.json ↔
     `@WeaveMotionApi` with statuses; components animate only via Weave.motion.
   - Screenshot harness in `testing/` (Roborazzi, every component × every theme × modes).
   - ABI validation; docs generator (components.md/.json) with a freshness check;
     `newComponent` / `newTheme` generators. Fold all into `weaveCheck`.
3. Phase 3: WeaveIcons roles + ~30 components. Phase 4: catalog (incl. Motion screen where the user
   approves motions), recipes, `weave` skill, template update, publish 0.1.0.
4. Phases 5–7: migrate Northstar, Tide, Parcel → 1.0.

## Decisions
- Name Weave (Shadow Slave), prefix `Weave`, package `com.muthukumar.weave`.
- Distribution: GitHub Packages from muthhukumar/weave-android (`muthhukumar/weave` is an unrelated RN
  project — never push there). Themes live in this repo.
- Token format is flat Weave JSON, not DTCG (simpler for any model to edit correctly).
- Motion registry statuses: `named-in-spec` (code allowed), `proposed` (catalog preview only),
  `approved` (only the user sets it, from the catalog Motion screen). Publishing requires every motion
  with code to be approved. ambientLoop and pulse are proposed.
- Parcel colours nudged to pass WCAG (same hue): textTertiary slate #85827B→#8A8881, paper
  #7A7A72→#6D6D66; borderStrong slate #5A5853→#64625D, paper #A9A89F→#8B8A82.
- Tide rowCompact 48dp (was 44dp; rows must meet the touch target). Tide palette and borderStrong were
  chosen by Claude — review at Tide migration. Tide's italic serif wordmark stays local to Tide.

## Run / build
- Everything: `./gradlew weaveCheck` (build-logic tests, strict lint, unit + Robolectric tests).
- Token tests only: `./gradlew -p build-logic test`.
- Publish: CI on tag `v*` (`./gradlew publish -Pweave.version=…`).
- Catalog app id: `com.muthukumar.weave.catalog` (placeholder until Phase 4).

## Known issues / notes
- `components/` is still a placeholder; the lint registry has no issues yet.
- Built-in Kotlin (AGP 9): library modules do not apply org.jetbrains.kotlin.android.
- `lintPublish(project(":lint")) { isTransitive = false }` — otherwise kotlin-stdlib is published as a
  second jar and the build fails.
- Robolectric on Android 36 needs Java 21: tests run on a JDK 21 toolchain (foojay downloads it); the
  build stays on JDK 17. Robolectric SDK pinned in testing/src/test/resources/robolectric.properties.
- `ContentTransform` is built with its constructor (the `using` infix did not resolve on Compose 1.13.1).
- Lint is strict (warnings = errors). Version-gated constants need an inline `Build.VERSION.SDK_INT`
  check; lint cannot see through helper functions.
- `ls` is aliased to eza and hangs in this repo; use /bin/ls.
