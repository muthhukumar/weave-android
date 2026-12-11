# Progress — 2026-12-11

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
- [x] Phase 2 guardrails (fea13dc … this commit; local, not yet pushed / CI not yet run):
  - lint (`lint/`): WeaveRawColor, WeaveMaterialComponent, WeaveMaterialThemeRead, WeaveHardcodedType,
    WeaveOffScaleDp (warning), WeaveRawMotion, WeaveDefaultMotion, WeaveSuppressedCheck. All
    non-suppressible. 18 lint tests; also verified on the real Compose libraries via a catalog probe.
    Components run the rules too (`lintChecks`); Weave library packages may use Material internally.
  - `com.muthukumar.weave.app` plugin: `weaveAppCheck` (lint.xml/baseline/Gradle overrides, `checkOnly`,
    app code in a Weave package) before preBuild/lint; forces `abortOnError`. The catalog applies it.
  - `:architecture` (Konsist): component shape rules, motion.json ↔ `@WeaveMotionApi`, docs freshness;
    fixtures prove each rule fires. `weaveDocs` generates docs/components.md/.json.
  - `weaveMotionGate`: publish fails while any motion with code is not approved (blocks today, correctly).
  - `testing`: `weaveVariants` + `weaveSnapshot` (Roborazzi; every mode × font 1.0/2.0, reduced motion);
    token swatch snapshots; weaveCheck runs `verifyRoborazziDebug`.
  - `weaveAbiCheck`/`weaveAbiUpdate`: api/<module>.api dumps for all 6 libraries.
  - `newComponent` / `newTheme` (weave.root plugin) — end-to-end tested: a generated component fails
    weaveCheck only on its TODO KDoc + the printed steps, then passes; a generated theme compiles everywhere.
  - Template theme generated into foundation (`com.muthukumar.weave.preview`) + `WeavePreview { }`.

- [x] Phase 2b "nothing appears instantly" (user rule 2026-12-11): SPEC principle; `instant` ≥ 60 ms;
  lint WeaveInstantAppearance (conditional UI outside AnimatedVisibility/AnimatedContent/Crossfade, once
  per branch; lazy items and effects exempt) and WeaveListItemMotion (lazy items need key +
  animateWeaveItem); NavHost without Weave transitions; window Dialog/Popup → WeaveDialog/WeaveSheet.
  Verified on real Compose via a catalog probe; found and fixed lint's broken argument mapping for compiled
  composable extensions (`passedParameters` reads names from the Kotlin source).

- [x] User answers 2026-12-11: changes on screen must animate too; reduce motion = short fade; catch loops
  and early returns. Done: lint WeaveInstantChange (if/when-picked colour/size/alpha/text/icon passed to UI
  or a modifier; fix message chosen by parameter name), loops + early returns in WeaveInstantAppearance,
  `WeaveForEach` in foundation (tested: enter, exit-before-removal). Gradle 9.9.4; lint's network
  "newer version" checks disabled (they broke CI the day 9.9.4 shipped); setup-java v5.

- [x] 2026-12-11: Quill theme from the reference screenshots (`tokens/quill.tokens.json`, fonts in
  themes/quill, OFL licences in assets). Contract: optional `primary`/`onPrimary` (CTA fill, default
  accent) and `prose` type role (default body). Survey of 29 Compose apps + screenshots → SPEC
  "Component inventory"; PLAN Phase 3 split into 5 waves; catalog Patterns/Navigation section in Phase 4.

- [x] 2026-12-11: Parcel dropped for now (theme module, tokens, snapshots, catalog/test deps removed; recover from git history at 751fad5).

## In progress
Nothing half-done. Phase 2 is complete; working tree clean after the last commit.

## Next
1. `cd ~/workspace/apps/weave && ./gradlew weaveCheck` — confirm green.
2. Push and watch CI (first CI run of Phase 2). Risk: Roborazzi snapshots recorded on macOS may differ
   on Linux beyond the 1% threshold; if so, raise the threshold slightly or record on CI.
3. Phase 3 (PLAN.md): WeaveIcons roles, then components wave 1, each via `./gradlew newComponent`.
   Every component must obey "nothing appears instantly" for its own optional parts (lint enforces it);
   consider `WeaveVisible(value) { }` for nullable content (AnimatedVisibility + last non-null value) and
   a `WeaveImage` that cross-fades on load, plus an `animateWeaveItem` overload for lazy grids.
   Lint messages already name the planned replacements (WeaveText, WeaveButton, WeaveTabBar, …);
   keep component names matching them. Remove `failOnNoDiscoveredTests = false` from components once
   the first component test exists.
4. Phase 4: catalog (browser on `catalogEntries`, Motion screen), recipes, `weave` skill, publish 0.1.0
   (also publish build-logic's `com.muthukumar.weave.app` plugin so apps can apply it).
5. Phases 5–7: migrate Northstar, Tide → 1.0 (Parcel dropped for now).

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

- Phase 2 (Claude's calls, review if you disagree): Gradle-file override check matches only lint's
  switch-off DSL (`disable`/`ignore`/`informational`/`warning` with a Weave id) and any `checkOnly`;
  `Color.Transparent`/`Unspecified` allowed; components may not contain any dp literal except 0.dp
  (stricter than apps, per SPEC); screenshot matrix covers every mode of every theme, not only light/dark.

## Run / build
- Everything: `./gradlew weaveCheck` (build-logic tests, strict lint, unit + Robolectric tests).
- Token tests only: `./gradlew -p build-logic test`.
- Publish: CI on tag `v*` (`./gradlew publish -Pweave.version=…`); blocked by `weaveMotionGate` until
  the user approves every motion.
- Snapshots: `./gradlew recordRoborazziDebug` (record), verify runs in weaveCheck.
- API dumps: `./gradlew weaveAbiUpdate`. Docs: `./gradlew weaveDocs`.
- Generators: `./gradlew newComponent --name=X --category=Y`, `./gradlew newTheme --name=x`.
- Catalog app id: `com.muthukumar.weave.catalog` (placeholder until Phase 4).

## Known issues / notes
- `components/` has no components yet (Phase 3).
- Kotlin's built-in `abiValidation` fails on AGP 9 built-in Kotlin ("provider has no value"), so Weave
  uses its own `weaveAbiCheck` built on org.jetbrains.kotlin:abi-tools.
- Lint's own abort text says "or create a baseline"; that route is blocked by weaveAppCheck in apps.
- Appearance/change rule gaps: a value chosen by if/when into a local `val` and then passed to UI is not
  tracked; `long`-typed if/when args are assumed to be colours unless the parameter name says otherwise;
  lazy grids are not covered yet (no grid `animateWeaveItem`). NavHost rule is tested
  with stubs only (navigation is not a dependency yet).
- In lint tests, TestMode.SUPPRESSIBLE is skipped (Weave issues are non-suppressible by design); lint
  itself reports "Issue … is not allowed to be suppressed" (LintError) on any suppression attempt.
- Built-in Kotlin (AGP 9): library modules do not apply org.jetbrains.kotlin.android.
- `lintPublish(project(":lint")) { isTransitive = false }` — otherwise kotlin-stdlib is published as a
  second jar and the build fails.
- Robolectric on Android 36 needs Java 21: tests run on a JDK 21 toolchain (foojay downloads it); the
  build stays on JDK 17. Robolectric SDK pinned in testing/src/test/resources/robolectric.properties.
- `ContentTransform` is built with its constructor (the `using` infix did not resolve on Compose 1.13.1).
- Lint is strict (warnings = errors). Version-gated constants need an inline `Build.VERSION.SDK_INT`
  check; lint cannot see through helper functions.
- `ls` is aliased to eza and hangs in this repo; use /bin/ls.
