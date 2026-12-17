# Progress — 2026-12-17 (Weave 0.2.1 is released)

## Weave 0.2 program — read this first
**Goal:** the 0.2.0 expansion in `docs/program/weave-0.2-spec.md`, cut to 54 packages by the user (`../weave-program/SCOPE.md`): reference screens decide which components get built, so that smaller models
can build good apps with Weave. Claude orchestrates: briefs, dispatch, review, merge. Cheap workers write the code.

**Done: all 54, all on `weave-0.2` and merged into `main` on 15 Dec 2026 (4c6997fd, GitHub's check passed).** **Weave 0.2.0 is published (16 Dec 2026, tag `v0.2.0`, 360e39ba).** **Weave 0.2.1 is published (17 Dec 2026, tag `v0.2.1`, 4a0322e5): Quill is removed and Northstar is the only theme in the repo, catalog and screenshots. GitHub Actions run 50009539507 passed weaveCheck and published the packages.** The app template is on 0.2.0 too and builds from the published packages; its changes are not committed, because its folder held earlier uncommitted work of the owner. The experiments report: `../weave-program/report/`. Next: the owner's walk through the catalog (Motion screen too; it wasn't reviewed on a release build before 0.2.0); findings go into a later 0.2.x. Step 1 foundation 11 of 11. Step 2 "Browse and open" 22 of 22. Step 3 "Add, edit and settings" 8 of 8. Step 4 "First use, sign-in, search, status" 9 of 9. Step 5 "Whole-app examples and guide" 4 of 4. The full check passed with W5-05 merged, and everything up to there is pushed.

**Resumed by the owner on 15 Dec 2026, evening: finish the 54.** New runs use Muse Ember and SubQ Savant, both at max thinking, on the Mac and the PC (owner). Savant takes the hard packages, Ember the easier ones; Savant can't see
pictures, so look at all of its yourself. The first catalog preview is on GitHub for Parcel (tag `catalog-v0.2.0-preview1`). Next: the second catalog preview, the owner's walk through the catalog on the phone, and the 0.2.0 release.
The question about smaller packages and shorter briefs is still unanswered.
Decided by the owner on 15 Dec 2026: a second catalog preview once W4-06 is merged and checked; the catalog's tabs are called "Parts" and "Screens"; after the 0.2.0 release DeepSeek updates the app template (`~/workspace/templates/android-app-template`: version, token advice in README and settings, `templates` in local mode). Also decided: Weave publishes only Northstar. Tide is out (its app never used Weave; its tokens stay as a fixture of the token tests). Quill stays for the tests and the catalog, unpublished. `newTheme --app=` makes a theme in an app. **Seal** is on Quill 0.1.1: when it moves to 0.2 it takes Quill along, by the steps in `docs/migration-0.2.md`. Preview 2 (`catalog-v0.2.0-preview2`) is published.
Decided by the owner on 17 Dec 2026: Quill is removed from Weave too. Northstar is the only theme in the repo, catalog and screenshots; a set of `:components` behavioural tests use a synthetic `TestThemes.fixture` theme (different palette, tonal elevation, sentence-case headers, icon-only nav labels) so they still catch Northstar-only assumptions. Quill's source for Seal's migration stays available in the `v0.2.0` tag.

**W4-02 (max) and W2-07 (default) were merged on 2026-12-15.** Max against default: serious faults about the same per 1,000 lines, default has twice as many small ones and is much faster; new runs stay at default (numbers in `docs/program/LESSONS.md`, section 7).

**Next:**
1. Running since 13:20 on 2026-12-15, all at default: W1-09 and W4-04 on the Mac, W4-05 on the PC. Review and merge them; that completes step 3. Read "What slowed me down" in each report FIRST.
2. Smaller: `WeaveBadgedBoxDemo.kt:42` still wraps an icon button (use the button's own `badge`); TalkBack check of swipe and refresh actions; `WeaveTopBar`'s selection row turns grey while it leaves.
3. **Keep `docs/program/LESSONS.md` up to date** (owner): every issue, optimization and useful fact, from the PC too.
4. How to review: end of `../weave-program/NOTES.md` and the last reviews in `../weave-program/reviews/`.

**How many workers (user, 2026-12-15):** two on the Mac, one on the PC. With 4 to 5 on the Mac a package took 144 min on average, 49 of them in the build queue; one Gradle build nearly fills this CPU.
Never run `weaveCheck` on `weave-0.2` while workers build: it took 14 min instead of 2 and held them all up. `../weave-program/worker_stats.py` shows model, queue and build time.
**Pictures** must match exactly on the Mac (since 9b9316b); other machines keep 1 %.

**Decisions by the user:** workers only in OpenCode; models see above (until 15 Dec evening it was DeepSeek 1214 at default thinking, record in `../weave-program/DEEPSEEK-1214.md`). Compact rupees K/L/Cr. Dialog with an icon is centred.
Don't ask about routine steps (pushing `weave-0.2` and `pkg/*`, worker models). The Northstar app repo stays untouched.

**For later (Northstar, project "Weave 0.2"):** a skill made of this way of working; a way to use several computers without Claude Code on each.

**Run:** `buildq ./gradlew weaveCheck` (2 to 3 min alone); dispatch `../weave-program/dispatch.sh <ID> "<title>"`, other models through `DS_WORKER_MODEL`.

---

# Earlier: Weave 0.1 (2026-12-12)

## Progress — 2026-12-12 (Phase D complete: Weave v0.1.0 published, Northstar merged to main, live release verified; NEXT: the user re-tests on their phone)

## Goal
One shared Jetpack Compose design system ("Weave") with a theme per app (Northstar, Tide, Quill; Atlas and
Canvas later). In the user's words: "i want this to be a foundation", built so "the app might be built by a
smaller model… have enough deterministic things that will ensure all the model big or small use these
components properly". v2 priority: "consistent ui for better experience. Everything should work harmoniously."
Full intent in the user's words: INTENT.md. Every issue they have raised: FEEDBACK.md.

## Source of truth for v2
SPEC.md, PLAN.md, AGENTS.md and docs/qa-checklist.md were written verbatim from the user's handoff
(/Users/muthu/Downloads/weave_v2_master_handoff.md). The user said its decisions are **final** and override
anything earlier (including the motion approval gate, the "never instantly" lint rules and the v1 motion
vocabulary). AGENTS.md describes the v2 target; Layer 0 (`WeaveSurface`, `WeaveInteractive`…) lives in
`:foundation` and every component module is built on it (Phase C part 2).

## Done
- [x] v1 Phases 0–4 (to 2c60ec6) and the v1 fix pass. History and v1 notes: `git show 3613ad4:PROGRESS.md`.
- [x] 2026-12-11 (3613ad4, local, not pushed): screen transition `slideOver` → `inPlace` (fade + 0.97/1.03
  settle, background ground behind screens); `exit` motion spec removed (enter/gentle instead); Quill palette
  harmonised (light surfaceRaised, status grounds, success, palette slots). weaveCheck green at that commit.
- [x] Phase A: snapshot commit 3613ad4; v2 SPEC/PLAN/AGENTS/qa-checklist written (this commit).
- [x] Phase B, part 1 (938ba50): module split (Core / :components-extended / :components-data), tier rule in
  architecture tests, `newComponent --tier`, lint trim (InstantAppearance/InstantChange removed, ListItemMotion =
  key only). WeaveCalendarMonth moved to extended by the user's decision.
- [x] Phase B, part 2 (4aab6f5): closed motion vocabulary (snappy/gentle spatial; enter/color zero-overshoot springs with
  stiffness-only tokens; pulse/spin/shimmer/ambientLoop; inPlace/sheet/popover/fadeThrough/expandCollapse/
  numberRoll/sharedAxis; opt-in listItemPlacement). Registry, gate, approveMotion, @WeaveMotionApi, easing.exit,
  bouncy, drag and @WeaveAnimated deleted. Catalog Motion screen lists the vocabulary from code.
- [x] Global agent rules saved to ~/.claude/CLAUDE.md (handoff Section 3 + adversarial testers + swarm only
  when the user asks).

- [x] Phase B, part 3 (this commit): adjacent-surface token validator (build-logic TokenParser.checkSurfaces +
  TokenSpec: surface tiers ≥ 1.06, dark non-inversion, border ≥ 1.30 when surface ≈ background, controlGround
  ≥ 1.06, skeleton ≥ 1.10, effects stiffness 330–1600) and the derived colour role `skeleton` =
  `Mix("surface", "text", 0.17)` (Architect: 0.17, 1.27:1 on Quill light). WeaveFeedbackTest.skeletonPaintsTheSkeletonRole
  asserts the skeleton's centre pixel equals Weave.colors.skeleton in every theme/mode (reduceMotion = true);
  mutation-checked. Approved token edits for Tide pool, Quill dark/light and template applied.
  **Phase B is complete.**
- [x] Phase C part 1 (this commit): Layer 0 in `:foundation` per docs/layer0-blueprint.md — `WeaveSurface`
  (+ `WeaveLift`), `WeaveInteractive` (`WeaveAction`, `WeaveIndication`, `WeaveInteraction`, `weaveInteractive`),
  `animateWeaveColor`, `WeaveSelection` (staggered 0–0.4 / 0.35–1), `WeaveGroupLayout`/`LocalGroupPosition`/
  `weaveItemShape`, `WeaveEqualWidthRow`, `LocalWeaveContentColor`/`LocalWeaveTextStyle`. `Flat` → `Tonal`.
  `:components`: `rememberWeaveScreensState` + `WeaveScreens(state)`, `WeaveRollingNumber` (Tier 1),
  `WeaveTone.colors()`. `ComponentRules.layerZeroViolations` + RawLayerZero.kt fixture (not enabled).
  Tests: foundation WeaveSurfaceTest/WeaveSelectionTest/WeaveGroupLayoutTest (11), components
  WeaveScreensStateTest (3); each guard was mutation-checked.

- [x] Phase C part 2 (this commit): Core, Tier 2 and Tier 3 on Layer 0 (strict PressScale / TonalRipple /
  NoRipple mapping, single border slot, single-owner selection, `WeaveGroup { item { } }`). Debt deleted:
  WeaveInternals.kt, `@WeaveInternalApi` + 3 opt-in flags, `RollingNumber`/`toneColors` aliases,
  `Modifier.pressFeedback`, the `WeaveInternalApi` exemption. Layer 0 Konsist rule live (zero exemptions;
  mutation-checked on a real module). New: `WeaveLift.Floating`, `LocalWeaveColorDriven`,
  `WeaveSurface(propagateMinConstraints)`, `WeaveChipRow(singleChoice)`, `WeaveGroup(separator, dividerInset)`;
  WeaveRadioList is its own group. Foundation tests: driven colours, no flash on first composition,
  intrinsic size, first-frame selection.

- [x] Phase C part 3 prep (this commit): text actions (WeaveLink, WeaveSectionAction, snackbar action) on
  TonalRipple, WeaveCopyButton stays PressScale; WeaveRadioList KDoc "do not wrap inside WeaveGroup". Guardrails
  (user-confirmed): `ComponentRules.unusedImports` live over every module's main+test sources (fixtures +
  mutation-checked: a `key` import used only as `key = …` fails); `weaveWindowSnapshot` in :testing with
  WeaveDialog / WeaveSheet / WeaveMenu window snapshots in every theme and mode.
- [x] Phase C part 3 QA (installRelease, all 8 modes): handoff with pass/fail table and bug ledger.
- [x] Phase C part 3b (this commit), every item re-verified on installRelease:
  - `sheetGround` colour role (derived from `background`; Quill dark `#151515`), validator: sheetGround vs surface
    and controlGround vs sheetGround ≥ 1.06 (borders: the border may separate instead). WeaveSheet draws on it.
  - Catalog: stack on `rememberWeaveScreensState` (String saver), tab/settings/sheet in `rememberSaveable`,
    rotation keeps page, theme and mode. Transitions demo on WeaveScreens (Back pops the detail first).
  - Placeholders leave in the frame text arrives (TextField, SearchField, composer); SearchField focus ring.
  - Segmented: pill = `surface` + Raised lift, labels lit by the pill's own position; test over all modes.
  - System bar icons follow `Weave.mode.isDark` (catalog). `WeaveTheme(animateColors = false)` (also on generated
    wrappers): no root cross-fade, and every `animateWeaveColor` snaps in that frame (epoch) under the reveal.
  - `WeaveGroupScope.animatedItem(visible, key)`: item + separator expand/collapse (Settings "Quiet hours").
  - WeaveAvatar on `brand` (`color =` to override); RadioList and option-sheet checks on `accentText`;
    overlay windows inherit the caller's density (font scale); NavBar/Segmented label padding; interactive ChipRow;
    sample frame on `background`; stale "X axis" copy; Settings text size + slider in one item.
- [x] Phase C final polish (this commit): bottom-nav tab switch flash (whole screens dipped through the empty page
  in `fadeThrough`) fixed with Core `WeaveTabScreens` + `Weave.motion.tabSwitch()` (new tab fades in over the
  held old one; per-tab saved state; opaque background) and a frame-by-frame no-empty-page test (mutation-checked);
  Segmented pill = lighter of surface/controlGround, track = darker (test over all 8 modes); Transitions demo
  status bar follows the demo's own mode and restores the catalog's on leave.

- [x] 2026-12-12 Milestone 1 of the hold pass (this commit). Motion: one spring cadence per theme, context matrix
  (`screenPush` replaces `inPlace`; `modalSheet`/`dialog` replace `sheet`; `crossDissolve`, `WeaveScreensState.reset`).
  New Core component `WeaveFullScreenSheet`; FormRecipe is now Create task in it; overlay selection rule in SPEC, AGENTS
  and the weave skill. Performance: animated values read in the draw/layout phase (`ColorProducer` overloads of
  WeaveText/WeaveIcon/WeaveSurface), nothing allocated per frame, instances at rest run nothing. Fixed: nav/tab/segmented
  pill reset on re-creation (`cellMark`), overlay exits, taps on a panel's padding dismissing it, search pill, thinking
  dots, dropdown demo, checkbox ripple, group rhythm (`WeaveListRow(control =)`), skeleton bleed and shimmer.
  Guardrails (requested): `weaveStabilityCheck` + `gradle/compose-stability.conf`, Konsist draw-allocation rule, geometry /
  pixel / exit-frame tests.

- [x] 2026-12-12 Milestone 2 of the hold pass. `Weave.haptics` now sends Compose's `HapticFeedbackType` through
  `LocalHapticFeedback`; Core plays the grammar in SPEC.md by default; `hapticsEnabled` on the theme (replaces the unused
  `WeaveHapticsLevel`) and `LocalWeaveHapticsEnabled` opt out. Switch colour follows the thumb on one progress.
  WeaveThinking is one overlapping wave (user: "The thinking animation looks stiff"). Calendars take a fixed today in
  tests (`LocalWeaveToday`). `~/workspace/kit/scripts/emu` refuses input unless the launched app is in front.
  QA fixes: a covered screen takes no more taps (a double tap opened a screen twice; asked at each touch against the live
  stack, because a second tap can come before the push is composed); a theme change no longer strands a ripple (the press
  effect isn't keyed on motion); catalog modes are a `WeaveChipRow` (a segmented control is for 2 to 4 options); the
  search pill's close button shows only once it fits.

- [x] 2026-12-12 Motion timing recalibration and polish. The user found the motion too slow on the device, so springs are
  tiered by element type (table in SPEC.md): controls ~130 ms, screens/sheets/dialogs ~190 ms with exits ~165 ms, fades
  ~120 ms, only the theme circle ~300 ms (`themeReveal()`, new). Shapes of the transitions unchanged. LOW items of the last
  QA run fixed; nav labels stop growing at 1.3x; lint rule `WeaveSegmentedOptions` (static lists over 4 options);
  `WeaveMenu(matchAnchorWidth)`. Found by QA and fixed: a second snackbar was wiped by the first one's cleanup; a fast
  swipe could freeze a row half-way (the last drag step was queued and cancelled the slide; `WeaveSheet` had the same
  pattern); a row its swipe action keeps never came back; shimmer pause; List recipe's Undo restored an old list; the
  Transitions demo ignored a dark app mode.

- [x] 2026-12-12 Phase D step 1. The user approved the release build on their device. System Back in a sheet's sub-page goes
  one page back (`WeaveSheet(onBack)`); the catalog's theme choice closes the sheet, then plays the circle; resting tracks
  use `weaveTrackColor()` (dark: `border`). Konsist rule against `launch { x.snapTo() }` in drag handlers. In kit (not
  committed there): `emu` refuses swipes starting at a screen edge, and Back without a fresh screenshot.

- [x] 2026-12-12 Phase D step 2. Weave `6bfba9b` (local): light tracks use `skeleton` (`border` was 1.24:1 on Quill light);
  button sizes, field trailing slot, section header / top bar / chip slots, nav badges, ring centre, meta chip colour, 17
  icons (53 roles), and the motion lint rule knows Navigation 3's `NavDisplay`. Northstar `feat/weave-migration @ 4b31ef0`
  (local, from `6851106`): Weave's toolchain and catalog + `appLibs`, `weave.app` plugin, root `NorthstarTheme`; `NsTheme` is
  now only a bridge that hands Weave's values to the old `Ns*` components.

- [x] 2026-12-12 Phase D step 3, Slice 2a. Northstar `feat/weave-migration @ 40b8e64` (local): basic `Ns*` components, icons and
  haptics replaced by Weave across the app; Settings, Data and Browse rebuilt with no lint findings; 58 unused icons dropped
  through `tools/icons/build.mjs`; the 4 non-Weave lint errors fixed. Kept on purpose: `NsHeader` (Today, Insights), `NsListRow`
  and `NsSectionHeader` (see gaps), `NsSheet`, `NsProgressRing`, `NsCrossfade`, the Undo pill.
- [x] 2026-12-12 Phase D step 4, part 1 (Weave, local): readable time picker in all 8 modes, segmented track visible inside
  groups, 12dp under `WeaveListRow(control =)`, `WeaveButtonKind.DangerText`, `WeaveListRow(quiet, selected)`,
  `WeaveSectionHeader(color, onClick)`; plus two gaps 2b needs: `<App>Theme.extrasOf(mode)` (widgets) and lint allowing
  `Color.Black` as an icon path's mask. `weaveCheck` passes. Part 2 (Northstar 2b) is read and planned, not started.
- [x] 2026-12-12 Phase D step 4, Slice 2b-1. Northstar `feat/weave-migration @ eba3413` (local): tab bar, swipe, task row, check
  and skeleton rebuilt on Layer 0; Today, Insights, Review, Find, Setup, Auth, Attachments, the lists and Settings have no Weave
  findings; `NsListRow`, `NsSectionHeader`, `NsHeader`, `NsProgressRing`, `NsCrossfade`, `NsIcon` deleted. Build and 30 unit tests
  pass. Not run on a device (the user tests the release APK after 2b-2).
- [x] 2026-12-12 Phase D step 4, Slice 2b-2. Northstar `feat/weave-migration @ 806ee39` (local): every screen, sheet, widget and
  transition on Weave; New task and Move to are full-screen sheets in the shell; `NsTheme`, `NorthstarTokens.kt`, `NsSheet`, the
  Geist copies and Material 3 gone. Weave lint: 371 errors + 80 warnings at the start, now 0 + 0. Build, 35 unit tests, lint and the
  demo release build (with `lintVitalRelease`) pass. **Not run on a device.**

- [x] 2026-12-12 Phase D step 5, Weave part (the user's 9 phone-test issues). `WeaveInlineTextField` (no box; the same text at rest
  and in editing); every field puts the cursor after the text when focus comes from code; the section header's action is a small
  text button, no longer underlined; `WeaveButtonSize.Small` is 28dp with caption text (48dp touch target); Northstar has only
  `geistDark`/`geistLight` and a neutral focus ring; one search shape, with `WeaveSearchField(onClick =)` as the link to a search
  screen; `WeaveFullScreenSheet(bottomBar =, contentInset =)`. Sheet jump: a new window is told the height of the keyboard that is
  still up for the field *under* it, so `imePadding()` opened the sheet that much too high and it fell as the keyboard left. Opening
  an overlay now clears the focus below it, and a sheet only makes room for a keyboard of its own (`ownImePadding`,
  `WeaveKeyboardTest`). "Upstream first" rule in AGENTS.md and the weave skill (kit, not committed there).

- [x] 2026-12-12 Phase D step 5, Northstar part: `feat/weave-migration` (local), all 9 issues applied; `WeaveText(AnnotatedString)` added
  for notes with links. Build, tests, lint and the demo release build pass. **Not run on a device.**

- [x] 2026-12-12 **Phase D complete — Weave v0.1.0 released and Northstar on the published release.**
  Weave: `weave.version` set to `0.1.0` (commit `173558c`), `main` CI PASS (run 48997783446), tag `v0.1.0` pushed,
  publish workflow PASS (run 48999118266). Published to GitHub Packages
  (`com.muthukumar.weave`): `weave-foundation`, `weave-components`, `weave-components-extended`,
  `weave-components-data`, `weave-theme-northstar`, `weave-theme-tide`, `weave-theme-quill`, `weave-testing`,
  `weave-catalog`, `weave-gradle-plugin` (all `0.1.0`) plus the plugin marker artifacts.
  Northstar: `feat/weave-migration` (11 commits) fast-forward merged to `main` @ `d88b9a0` and pushed;
  `weave.local=false`, Weave 0.1.0 resolved from GitHub Packages — `--refresh-dependencies :app:assembleDebug test`
  PASS, `lintDebug` PASS (0 errors, 18 pre-existing warnings, 0 Weave findings), `:app:assembleRelease
  -Pbackend=demo` PASS with `lintVitalRelease`. Repo secret `WEAVE_PACKAGES_TOKEN` created and `release-apk.yml`
  passes it to the Build step; live release run 49002283549 PASS (8m16s), Release `v0.1.11-5` with the signed APK.

## Next: the user's second phone test of Northstar's released APK
- APK: `~/workspace/apps/northstar/android/app/build/outputs/apk/release/app-release.apk` (package `…northstar.demo`).
- Weave gaps the migration worked around, for the Architect to rank: Markdown
  bare links, check items and line breaks; a way to keep an overlay composed while it closes (Northstar's `OverlayHost`); a duration
  for `screenPush`; calendar month header, day labels for TalkBack, today and past days;
  `NorthstarMode` → `WeaveMode`.
- The branch is merged: Weave `v0.1.0` is published and Northstar's repo has `WEAVE_PACKAGES_TOKEN`, so a push to `main`
  now releases from CI against the published Weave release (run 49002283549, Release `v0.1.11-5`).

**Limits:** Do not push or commit `~/workspace/kit` or `~/workspace/templates/android-app-template`. No more performance
work unless the user feels slowness. Weave `v0.1.0` is immutable: bump `weave.version` + `libs.versions.toml`'s `weave`
for the next release.

Open LOW: Tide foam Segmented
reads as a darker well (surface on a white track); avatars no longer vary per person by default; `emu` scales taps for
portrait only.

How to work (user, 2026-12-11): the v2 rewrite is written directly in the session ("focus on writing it"), not
orchestrated through subagents. Use a swarm of testing agents only when the user asks for it.

## Sonnet QA trial (user's decision, 2026-12-12)
Is one Sonnet tester worth it, or should the main session test? Too early to say from one run, so keep using Sonnet and
collect samples. After each run, add a row: its cost at API prices, the estimated cost of the main model doing the
same, real bugs, false alarms, and what it missed. If it keeps missing something, first try a text fix in the
instructions (proposed to the user); if it still fails with that, drop it.

| Date | Task | Sonnet cost | Main model (estimate) | Real bugs | False alarms | Missed |
|---|---|---|---|---|---|---|
| 2026-12-12 | Milestone 2 release QA, 3 themes, 29 min, 193 requests | $5.53 | ~$11 (the same tokens at Opus 5.5 prices; not a measured run) | 4 fixed: double push, stuck ripple, cut mode names, clipped search close button | 1: landscape sheet (it scrolls) | Nothing new in a short second pass over its gaps. It left Reduce motion, List/Detail and swipe-to-delete untested, and sent one Back without looking first |
| 2026-12-12 | Timing recalibration release QA, 18 checks x 6 modes, 2 rounds, 324 requests, stopped once by the usage limit | $10.36 ($7.13 + $3.23 for the re-check) | ~$21 (the same tokens at Opus 5.5 prices; not a measured run) | 3 fixed: shimmer pause, List Undo, Transitions demo ignoring dark mode. 3 reported, open: Back in a sheet sub-page, theme circle above an open sheet, a two-finger race in Create task | 1: the menu's approved scale-in | Saw "only the first snackbar showed" but called it unconfirmed; checking it led the main session to the snackbar bug, the frozen swipe row and the kept row that never came back. One Back without looking first |

A long tester run also costs the main session: its prompt cache expires after about an hour, so the first step after a long
wait reloads the whole conversation ($2.64 once on 2026-12-12). Compact before a long run.

Phase E: no today marker in Tide's date picker, pool and foam: today is marked by `accentText`, and Tide's accent equals
its text colour. Not a token bug; it needs a marker that isn't only a colour (a dot, a ring).

## Architect decisions so far (2026-12-11)
- WeaveCalendarMonth lives in :components-extended; WeaveCodeBlock has a private copy action; tiers depend only on Core.
- WeaveThemeReveal is Tier 2; WeaveIconButtonPair, WeaveChipRow, WeaveSheetPages, WeaveSnackbarHost are Tier 1.
- Motion: snappy/gentle, enter/color (damping 1.0), 4 loops, 7 transitions + sharedAxis (public, in-container
  only) + opt-in listItemPlacement. bouncy, drag, @WeaveAnimated deleted. pressFeedback deleted in Phase C part 2.
- snappyColor/selectionColor move to Weave.motion.color() + single-owner selection in Phase C.
- Internal tweens in sheet/fadeThrough/sharedAxis/numberRoll stay; judge them on installRelease in Phase C/D.
- Phase C runs in 3 parts. NoRipple = no ripple and no scale. Group API = `item { }` DSL. WeaveScreens stays in
  Core. WeaveEqualWidthRow in foundation; WeaveRollingNumber Tier 1; WeaveTone.colors() public. Konsist Layer 0
  rule confirmed by the user (enable in part 2). Elevation `Flat` renamed `Tonal`.
- Skeleton fill = 17% text over surface (0.12 was too faint: 1.13:1); pixel test with reduceMotion = true.
- surfaceRaised always means raised (no flat-theme exemption); if Quill needs a darker well, add an optional
  derived `surfaceSunken` role in Phase C after comparing with ~/Desktop/screenshots.
- Part 3b: not `surfaceSunken` but an optional derived `sheetGround` (default `background`); Quill dark `#151515`,
  Quill light keeps `#F0EFEB`. Avatar fill defaults to `brand`. Placeholders snap, never fade over typed text.

## Temporary debt — deleted in Phase C part 2
All of it (WeaveInternals.kt, `@WeaveInternalApi`, opt-in flags, `pressFeedback`, the rule exemption) is gone.

## Open bugs found by the 2026-12-11 test round (fold into Phase C/E/F)
- HIGH: selection colours fade to `Color.Transparent` (black at alpha 0), so chips, radio, checkbox, calendar,
  date picker, menu and option-sheet checks flash muddy grey (WeaveInputs.kt:330,382,419; WeaveInternals
  selectionColor; WeaveOverlays menu/option sheet; WeaveCharts calendar). Fade to the same colour at alpha 0.
  v2's zero-overshoot effects springs + single-owner selection should cover it.
- HIGH: WeaveDrawer's scrim (WeaveNavigation.kt ~272) always covers the screen and eats every touch even when
  closed; the drawer and the App shell demo are dead. (Tier 2, Phase E.)
- MEDIUM: status bar icons follow the system mode, not the Weave mode (invisible in Quill dark on a light
  phone); font-scale change makes the settings sheet vanish and re-enter, and overlays ignore the catalog's
  font scale; menus span the full screen width; rotation loses screen stack, scroll and settings; Quill
  avatar is teal (SPEC v2: terracotta avatar); swipe-to-delete red band lingers ~1.5 s; Quill dark slider
  thumb is near-black.
- LOW: nav label overflows its pill at 2.0x; WeaveSheetPages title swaps before the body; catalog
  WeaveSnackbarHost empty and WeaveChipRow static; Motion demos (listItemPlacement padding, menuOriginScale
  white-on-white, spin faint); Copy-link empty pill flash; Detail stat row tight; skeleton shimmer heavy;
  accessibility tree null root; ghosting when back is pressed mid-transition; Patterns descriptions still say
  "X axis".
- Quill items left for the user by the colour pass: dark `danger` as text is 3.4:1 (a `dangerText` role would
  fix it); light-mode `controlGround` is white, so round buttons vanish on white cards; `WeaveInlineCode`
  ignores the codeInline extras.

## Decisions
- Name Weave (Shadow Slave), prefix `Weave`, package `com.muthukumar.weave`. Repo
  github.com/muthhukumar/weave-android (private); `muthhukumar/weave` is an unrelated project — never push there.
- Distribution: GitHub Packages; themes live in this repo; flat Weave token JSON.
- v2 decisions: SPEC.md (final, per the user).
- Quill follows ~/Desktop/screenshots: terracotta #DA7757 for brand/focus/avatar, blue for interactive state.
- Press: container shape scales, text/icons stay full size. Ripples clip to the component's shape in its
  content colour; no ripple on switch, chip, segmented, tabs, nav bar, calendar cells.
- Scrolling is plain native scrolling. Back keeps scroll position by default.

## Run / build
- Everything: `./gradlew weaveCheck`. Snapshots: `./gradlew recordRoborazziDebug`. API: `./gradlew weaveAbiUpdate`.
  Docs: `./gradlew weaveDocs`.
- Catalog: `./gradlew :catalog:installRelease` (review motion on release only). App id `com.muthukumar.weave.catalog`.
- Generators: `./gradlew newComponent --name=X --category=Y`, `./gradlew newTheme --name=x`.
- `ls` is aliased to eza and hangs here; use /bin/ls. Don't pipe Gradle into `head`.

## Known issues / notes
- A theme or mode switch with `animateColors = true` still recomposes the tree on every frame of the cross-fade (the
  catalog uses the reveal instead). `duration.*` and `easing.*` tokens now only time loops and reduce-motion fades.
- The Kotlin plugin re-enables incremental compilation after plugin configuration; `WeaveStability` turns it off in
  `doFirst`, because an incremental compile writes a partial Compose report.
- 3613ad4 and this commit are local only; nothing pushed since 2c60ec6.
- v1 technical notes (lint PSI quirks, ABI tooling on AGP 9, Robolectric on JDK 21, lintPublish transitive):
  `git show 3613ad4:PROGRESS.md`.
- `.claude/agents/sonnet-worker.md` defines a Sonnet agent (autocompact 400k) for swarm work.
