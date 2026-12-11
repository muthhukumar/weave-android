# Weave v2 — Surgical Refactor & Rollout Plan

Keep the working Phases 0–2 infrastructure (Gradle plugins, codegen, ABI, lint jar, publishing).
Refactor Layer 0, quarantine Tier 2/3, make Core 100% harmonious on real emulator release builds,
then graduate Tier 2/3.

## Phase A — Snapshot & Safety Net
- [x] Commit all current uncommitted fix-pass changes on `main` with a clear snapshot message
      (e.g., `chore: snapshot v1 fix pass before v2 modular refactor`) so full history is preserved.
- [x] Save updated `SPEC.md`, `PLAN.md`, `AGENTS.md`, `docs/qa-checklist.md`, and global agent rules.

## Phase B — Architecture, Validator & Guardrail Cleanup
- [x] **Split Gradle modules:** create `:components-extended` and `:components-data` (both depending
      on `:components`, applying `weave.android.library` and `weave.publish`). Register them in
      `settings.gradle.kts` and `gradle/libs.versions.toml` (`weave-catalog`).
- [x] **Move Tier 2 & Tier 3 components** (and their tests/snapshots) out of `:components` into
      `:components-extended` and `:components-data`. Keep them compiling; do not fix them yet.
- [x] **Simplify Motion:** remove `tokens/motion.json`, `weaveMotionGate`, `approveMotion`,
      `@WeaveMotionApi`, and unused `easing.exit` from `TokenSpec` and all theme JSONs. Expose the
      closed Spatial/Effects spring vocabulary in `foundation`.
- [x] **Trim harmful lint rules:** remove `WeaveInstantAppearance` and `WeaveInstantChange` (and
      their tests). Scope `WeaveListItemMotion` to require stable `key`s only.
- [x] **Upgrade Token Validator:** add adjacent-surface luminance/border separation checks for both
      light and dark modes (`background` vs `surface`, `surface` vs `surfaceRaised`, `skeleton` vs
      `surface`). Fix any Northstar/Tide/Quill light/dark token failures exposed by this check.

## Phase C — Layer 0 Primitives & Core (~25 Components) Harmony
Run in three parts (Architect, 2026-12-11): part 1 builds Layer 0 in `:foundation` (done); part 2 migrates
Core and the Tier 2/3 `@WeaveInternalApi` callers, deletes the debt and enables the Konsist rule; part 3 is
`installRelease` QA in every theme and mode plus the Quill screenshot comparison. Blueprint: `docs/layer0-blueprint.md`.
- [x] **Part 1:** Layer 0 primitives + tests in `:foundation`, `Flat` → `Tonal`, `rememberWeaveScreensState`,
      `WeaveRollingNumber`, `WeaveTone.colors()`, Layer 0 Konsist rule built with fixtures (not enabled yet).
- [x] **Part 2:** Core and Tier 2/3 on Layer 0; `WeaveInternals`, `@WeaveInternalApi`, opt-in flags and
      `pressFeedback` deleted; Layer 0 Konsist rule live over all three component modules.
- [x] **Promote `WeaveInternals` to Layer 0** in `foundation`: `WeaveSurface`, `WeaveInteractive`
      (`PressScale`, `TonalRipple`, `NoRipple`), `WeaveGroupScope` (`LocalGroupPosition`), and
      `WeaveScreens` (default scroll preservation).
- [x] **Enable the Konsist Layer 0 rule** (`ComponentRules.layerZeroViolations`, user confirmed) once Core and
      Tier 2/3 no longer call raw `.clickable()`, `.border()`, `.background()` and friends.
- [x] **Audit & wire all ~25 Core components** onto Layer 0:
  - Ripples: single ripple, exact shape clip, matching ink color; zero ripple on Switch, Chip,
    Segmented, Tabs, NavBar.
  - Press: container scales, text stays full size.
  - Borders: single animated border layer on TextField, Card, Dialog, Button.
  - Skeleton: clearly visible in both light and dark modes across all 3 themes.
  - Menu: clean origin-scale reveal without clipping; consistent item background.
  - Scrolling & Navigation: plain smooth scrolling; `inPlace` transitions; back-navigation preserves
    scroll position.
- [x] **Quill visual parity check:** compare Core catalog screens side-by-side against
      `~/Desktop/screenshots` (warm dark tones, terracotta `#DA7757` brand/focus/avatar, blue
      interactive accent, pill CTAs, sentence-case headers, icon-only nav).
- [x] **Adversarial QA pass on `installRelease`:** run the QA checklist (`docs/qa-checklist.md`)
      across Northstar, Tide, and Quill in both light and dark modes. Fix every finding.
- [x] Run `recordRoborazziDebug`, `weaveAbiUpdate`, `weaveDocs`, and `./gradlew weaveCheck` green.
- [x] **Part 3 / 3b:** installRelease QA (3113e54) and the fix pass: `sheetGround` role (Quill dark `#151515`)
      with its validator rule, catalog on `rememberWeaveScreensState` + saveable settings, placeholder snap,
      SearchField focus border, Segmented pill on `surface`, system bars follow the mode,
      `WeaveTheme(animateColors = false)` under `WeaveThemeReveal`, `WeaveGroupScope.animatedItem`, avatar on
      `brand`. Every HIGH and MEDIUM re-verified on installRelease. **Phase C complete.**

## Phase D — Release `0.1.0` & Migrate Northstar
- [ ] Publish `0.1.0` (tag `v0.1.0`) to GitHub Packages; verify consumer resolution from template.
- [ ] Migrate **Northstar** onto Weave Core (`:components` + `:themes:northstar`), delete local
      duplicates, verify on emulator (`installRelease`).

## Phase E — Rebuild / Fix Tier 2 (`:components-extended`)
Fix or rebuild quarantined components on Layer 0, one group at a time, with adversarial emulator QA:
- [ ] Group 1 (Controls): `WeaveStepper` (clean vertical digit roll), `WeaveSlider`, `WeaveCopyButton`,
      `WeaveDropdownField`, `WeaveDayPicker`, `WeaveSwatchPicker`.
- [ ] Group 2 (Overlays & Feedback): `WeaveDatePicker` (rebuild cleanly on `WeaveDialog`),
      `WeaveTimePicker`, `WeaveOptionSheet`, `WeaveTooltip`, `WeaveThinking` (playful dot timing),
      `WeaveProgressRing`.
- [ ] Group 3 (Layout & Gestures): `WeaveAccordion`, `WeaveDisclosureRow`, `WeaveDrawer`,
      `WeaveCanvas`, `WeaveSwipeActions`, `WeaveReorderableList`, `WeavePullToRefresh`, `WeaveComposer`,
      `WeaveCarousel` + `WeavePageDots`, `WeaveStatRow`, `WeaveThumbnailCard`, `WeaveOnboardingPage`.

## Phase F — Rebuild / Fix Tier 3 (`:components-data`) & Migrate Tide
- [ ] Fix/rebuild `WeaveSparkline` (verify rendering), `WeaveCalendarMonth` (zero light-mode flash),
      `WeaveLineChart`, `WeaveBarChart`, `WeaveStackedBar`, `WeaveHeatmap`, `WeaveMarkdown`,
      `WeaveCodeBlock`, `WeaveInlineCode`, `WeaveLink`.
- [ ] Migrate **Tide** onto Weave (`:components` + `:components-data` + `:themes:tide`).
- [ ] Release **Weave 1.0.0**.
