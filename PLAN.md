# Weave — Plan

See SPEC.md for the what and why. Each phase ends with `./gradlew weaveCheck` green (from Phase 0 on)
and a PROGRESS.md update.

## Phase 0 — Repo and toolchain
- [x] git repo, `.gitignore`, Gradle 9.9.3 wrapper, `gradle.properties`
- [x] `gradle/libs.versions.toml` with the SPEC toolchain
- [x] `build-logic` included build: convention plugins `weave.android.library` (Compose, explicit API,
      SDK levels, strict lint, JDK 21 for tests), `weave.publish`, `weave.theme`
- [x] empty modules: foundation, components, lint, testing, themes/{northstar,tide,parcel}, catalog
- [x] `weaveCheck` aggregate task (initially: build + lint + unit tests)
- [x] GitHub Actions: `weaveCheck` on push/PR; publish to GitHub Packages on tag `v*`
- [x] AGENTS.md skeleton (+ CLAUDE.md pointer)

## Phase 1 — Foundation and themes
- [x] token contract (`TokenSpec.kt`) with required roles and derivations; `tokens/template.tokens.json`
- [x] codegen in build-logic: JSON → Kotlin (`generateWeaveTokens`) into build/ (never stale)
- [x] validator: required/unknown keys, contrast rules, touch targets, motion ranges; tests
- [x] foundation: `WeaveColors`, `WeaveType`, `WeaveShapes`, `WeaveSpace`, `WeaveSize`, `WeaveStyle`,
      `WeaveMotion` (+ reduce motion), `WeaveHaptics`, `WeaveThemeDefinition`, `WeaveTheme`, `Weave`
      accessor, M3 bridge, colour cross-fade, fail-loud locals (icon roles moved to Phase 3)
- [x] motion foundation: `WeaveMotion` specs (enter, exit, snappy, gentle, bouncy, drag, color) and
      transitions (fadeThrough, expand/collapse, sharedAxis, listItemPlacement, pressFeedback, sheet,
      numberRoll); per-theme values in token JSON; central reduce motion.
      ambientLoop and pulse are `proposed` in the registry: previewed in Phase 4, coded only once approved
- [x] motion registry `tokens/motion.json` (name, kind, purpose, status: named-in-spec / proposed / approved, approvedOn)
- [x] themes: northstar (from northstar.tokens.json, incl. geist palette), tide (Pool/Foam), parcel (Slate/Paper)
- [x] unit tests: contrast, derivations, each theme generates and validates

## Phase 2 — Guardrails
- [x] lint checks (raw colour, Material component, MaterialTheme reads, fontSize/TextStyle, dp scale)
      with tests; packaged via `lintPublish` from components
- [x] motion lint (errors): raw tween/spring/keyframes/snap/repeatable/infiniteRepeatable/
      CubicBezierEasing/ms literals; animation APIs called without a Weave.motion spec
      (AnimatedVisibility, AnimatedContent, Crossfade, animate*AsState, animateContentSize,
      animateItem, Animatable.animateTo, Transition/InfiniteTransition.animate*); @Suppress of Weave IDs;
      all Weave issues non-suppressible; `weaveAppCheck` for lint.xml/baseline overrides
- [x] Konsist: motion registry ↔ @WeaveMotionApi / public motion API (statuses per SPEC); publish blocked until all approved; components animate only via Weave.motion
- [x] `@WeaveComponent` annotation + Konsist architecture tests
- [x] testing module: theme matrix, Roborazzi rule, font-scale variants
- [x] ABI validation + explicit API
- [x] docs generator (`components.md`/`.json`) + freshness check
- [x] `newComponent` / `newTheme` generators with templates
- [x] `weaveCheck` runs all of the above

## Phase 2b — Nothing appears instantly (user rule, 2026-12-11)
- [x] SPEC: principle + reduce motion = short fade, never a cut
- [x] token validator: `instant` ≥ 60 ms
- [x] lint `WeaveInstantAppearance`: conditional UI outside an animated container
- [x] lint `WeaveListItemMotion`: lazy items need `key` + `animateWeaveItem`
- [x] lint: `NavHost` without Weave transitions; window `Dialog`/`Popup`
- [x] changes animate too: lint `WeaveInstantChange` (colour/size/alpha/text/icon chosen by if/when)
- [x] loops and early returns: `WeaveInstantAppearance` covers them; `WeaveForEach` for non-lazy lists
- [ ] Phase 3 components obey it for their optional parts and state changes; `WeaveImage` cross-fades when it loads

## Phase 3 — Components wave 1
Each: style with token-derived defaults, preview, screenshot test, catalog entry, KDoc.
- [ ] `WeaveIcons` roles (add, close, back, check, more, search, delete, edit, chevron, …) with a default set; themes override
- [ ] Text, Icon, Divider, Spacer helpers
- [ ] Button (primary / secondary / text / danger), IconButton, Fab
- [ ] TextField, Switch, Checkbox, Chip, Segmented
- [ ] ListRow, SectionHeader, Card/Tile, Badge, Avatar/IconTile
- [ ] Sheet, Dialog, Snackbar/Undo, Banner
- [ ] EmptyState, Loading, Skeleton, ProgressBar, ProgressRing
- [ ] TopBar/Header, TabBar/NavBar, Scaffold (tab, detail), SwipeActions

## Phase 4 — Catalog, recipes, release 0.1
- [ ] catalog app: component browser, theme/mode/font-scale switcher
- [ ] catalog Motion screen: plays every motion in every theme, reduce motion on/off; user approves
      each motion here → `approved: true` in tokens/motion.json
- [ ] recipes: list, detail, form, settings, states, tabs + sheets
- [ ] `weave` skill; update `new-android-app` template + skill
- [ ] publish 0.1.0 to GitHub Packages; verify a consumer resolves it

## Phase 5 — Migrate Northstar
- [ ] upgrade toolchain; add Weave; map theme; replace components; delete duplicates; emulator check

## Phase 6 — Migrate Tide
## Phase 7 — Migrate Parcel → release 1.0
