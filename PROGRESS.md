# Progress — 2026-12-11 (v2 rewrite: Phase B complete; Phase C Layer 0 blueprint awaiting Architect approval)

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
vocabulary). AGENTS.md describes the v2 target; Layer 0 (`WeaveSurface`, `WeaveInteractive`…) does not exist
yet (Phase C).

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

## Next
1. Phase C, step 0: the Layer 0 API blueprint was sent to the Architect (Status: Needs Decision). Do not edit
   any Core component until it is approved. Then build Layer 0 in `:foundation`, delete the temporary debt
   below, enable the Konsist rule (after the user confirms it), and wire the ~25 Core components.
2. How the work runs: the user relays an external Architect's directives. After every task, or at any spec
   conflict, stop and reply with the ARCHITECT HANDOFF format. Never auto-advance; report only checks actually run.

How to work (user, 2026-12-11): the v2 rewrite is written directly in the session ("focus on writing it"), not
orchestrated through subagents. Use a swarm of testing agents only when the user asks for it.

## Architect decisions so far (2026-12-11)
- WeaveCalendarMonth lives in :components-extended; WeaveCodeBlock has a private copy action; tiers depend only on Core.
- WeaveThemeReveal is Tier 2; WeaveIconButtonPair, WeaveChipRow, WeaveSheetPages, WeaveSnackbarHost are Tier 1.
- Motion: snappy/gentle, enter/color (damping 1.0), 4 loops, 7 transitions + sharedAxis (public, in-container
  only) + opt-in listItemPlacement. bouncy, drag, @WeaveAnimated deleted. pressFeedback stays until Phase C.
- snappyColor/selectionColor move to Weave.motion.color() + single-owner selection in Phase C.
- Internal tweens in sheet/fadeThrough/sharedAxis/numberRoll stay; judge them on installRelease in Phase C/D.
- Skeleton fill = 17% text over surface (0.12 was too faint: 1.13:1); pixel test with reduceMotion = true.
- surfaceRaised always means raised (no flat-theme exemption); if Quill needs a darker well, add an optional
  derived `surfaceSunken` role in Phase C after comparing with ~/Desktop/screenshots.

## Temporary debt (remove in Phase C, when Layer 0 moves into foundation)
- `@WeaveInternalApi` (components/…/WeaveInternalApi.kt) and every symbol behind it: `weavePress`, `weaveGround`,
  `weaveTap`, `weaveToggle`, `weaveSelect`, `snappyColor`, `selectionColor`, `RollingNumber`, `toneColors`,
  `LocalRowGround`, `cardGround`, `EqualWidthRow`, `OptionalSlot`; plus the `-opt-in` compiler flag in the three
  component modules' build files. They are in the public ABI dumps until then.
- The `!hasAnnotationWithName("WeaveInternalApi")` exemption in `ComponentRules.publicComposables`.
- `Modifier.pressFeedback` (foundation) is replaced by `WeaveInteractive`.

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
- 3613ad4 and this commit are local only; nothing pushed since 2c60ec6.
- v1 technical notes (lint PSI quirks, ABI tooling on AGP 9, Robolectric on JDK 21, lintPublish transitive):
  `git show 3613ad4:PROGRESS.md`.
- `.claude/agents/sonnet-worker.md` defines a Sonnet agent (autocompact 400k) for swarm work.
