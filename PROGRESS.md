# Weave — Progress

Updated 2026-12-10.

## Done
- SPEC.md and PLAN.md approved (motion scope added 2026-12-10; motion registry uses statuses
  named-in-spec / proposed / approved — only the user sets approved).
- Phase 0: repo (github.com/muthhukumar/weave-android, private), toolchain, build-logic, modules,
  lint jar packaged into components, `weaveCheck`, CI green.
- Phase 1: token contract (`build-logic/.../weave/tokens/TokenSpec.kt`), validator with `Fix:` messages
  and contrast/touch/motion rules, Kotlin generator (`weave.theme` plugin → build/), foundation runtime
  (`Weave.*`, `WeaveTheme`, motion vocabulary, haptics), Northstar/Tide/Parcel/template token files,
  `tokens/motion.json`, docs/tokens.md. Tests: 8 token tests, 4 Robolectric theme tests.

## Decisions / changes to tell the user about
- Parcel colours nudged to pass WCAG (same hue): textTertiary slate #85827B→#8A8881, paper #7A7A72→#6D6D66;
  borderStrong slate #5A5853→#64625D, paper #A9A89F→#8B8A82.
- Tide rows: rowCompact 48dp (Tide used 44dp rows; the validator requires rows ≥ 48dp touch target).
- Tide's palette (8 categorical colours) and borderStrong were chosen by Claude — Tide had none; review
  at migration. Tide `wordmark` (italic serif) is not a Weave type role; Tide keeps it locally.
- Token format is a flat Weave JSON, not DTCG (simpler for any model to edit correctly).

## Next
- Phase 2: lint rules (colour, Material, type, spacing, motion incl. hidden defaults, @Suppress),
  Konsist (component rules + motion registry), screenshot harness, ABI check, docs generator, generators.

## Notes
- Built-in Kotlin (AGP 9): library modules do not apply org.jetbrains.kotlin.android.
- `lintPublish(project(":lint")) { isTransitive = false }` — otherwise kotlin-stdlib is published as a
  second jar and the build fails.
- Robolectric on Android 36 needs Java 21: tests run on a JDK 21 toolchain (foojay downloads it);
  the build itself stays on JDK 17. Robolectric SDK is pinned in testing/src/test/resources.
- `ContentTransform` is built with its constructor (the `using` infix did not resolve on Compose 1.13.1).
- Lint is strict (warnings = errors). Version-gated constants need an inline `Build.VERSION.SDK_INT`
  check; lint cannot see through helper functions.
- `ls` is aliased to eza and hangs in this repo; use /bin/ls.
