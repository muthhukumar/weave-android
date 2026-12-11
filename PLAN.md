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
- [x] motion foundation: `WeaveMotion` specs (enter, snappy, gentle, bouncy, drag, color; `exit` was removed 2026-12-11) and
      transitions (fadeThrough, expand/collapse, inPlace for screens, sharedAxis, listItemPlacement, pressFeedback, sheet,
      numberRoll); per-theme values in token JSON; central reduce motion.
      ambientLoop, pulse, spin, shimmer: named-in-spec (user, 2026-12-11); approved from the catalog before release
- [x] motion registry `tokens/motion.json` (name, kind, purpose, status: named-in-spec / proposed / approved, approvedOn)
- [x] themes: northstar (from northstar.tokens.json, incl. geist palette), tide (Pool/Foam); parcel (Slate/Paper) removed 2026-12-11, in git history
- [x] unit tests: contrast, derivations, each theme generates and validates
- [x] theme quill (2026-12-11): from the reference screenshots (warm near-black, tonal depth, white CTAs,
      blue interactive state, terracotta focus/brand, Source Serif 4 + Inter + JetBrains Mono, OFL);
      substitutes listed in its `$comment`. Contract grew optional `primary`/`onPrimary` and `prose`
- [ ] Quill visual check against the screenshots once wave 1 exists (side-by-side catalog screenshots)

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
- [x] Phase 3 components obey it for their optional parts and state changes; `WeaveImage` cross-fades when it loads

## Phase 3 — Components (inventory and sources in SPEC "Component inventory")
Each: `newComponent`, style with token-derived defaults, preview, screenshot test in all three themes,
catalog entry, KDoc; obeys the motion rule. Behaviour column of the SPEC table is the acceptance test.

Wave 1 — basics
- [x] `WeaveIcons` roles (add, close, back, check, more, search, delete, edit, chevron, chevronDown,
      sort, share, copy, settings, info, warning, external, lock, globe, calendar, clock, mic, send, stop,
      attach, camera, photo, file, pin, archive, refresh, link, menu, thumbs) with a default set; themes override
- [x] Text, Icon, Divider, Image (cross-fade), Visible
- [x] Button (primary / secondary / tonal / text / danger; full-width; loading), IconButton (+ joined pair), Fab, CopyButton
- [x] ListRow, Group, SectionHeader, Footnote, Card, Badge, Avatar, IconTile

Wave 2 — inputs
- [x] TextField (single/multi/mono, helper/error, focus bloom), SearchField (expand from icon, clear)
- [x] Switch (incl. disabled-on), Checkbox, RadioList, Chip + filter row, Segmented (gliding pill)
- [x] Slider, Stepper, DropdownField, DayPicker, SwatchPicker, Date/TimePicker (M3 wrapped)

Wave 3 — overlays and feedback
- [x] Sheet (handle, header, drill-in sub-pages), OptionSheet, Dialog, Menu (anchored, corner origin)
- [x] ProgressBar, ProgressRing (with number), Spinner, Skeleton, Thinking, EmptyState
- [x] Snackbar + undo, Banner, Tooltip

Wave 4 — navigation and structure
- [x] TopBar (collapsing large title, pinned search), NavBar (sliding pill, hides with keyboard), Drawer,
      Tabs, Scaffold (tab, detail), Canvas panel
- [x] Accordion, DisclosureRow, StatRow, MetaChip, ThumbnailCard, Carousel + PageDots
- [x] SwipeActions, reorderable list, pull to refresh, grid item motion (`animateWeaveItem` for grids)

Wave 5 — content and data
- [x] Composer (morphing voice/send/stop, context chip, grows with lines)
- [x] InlineCode, Link, Markdown/prose block, CodeBlock
- [x] LineChart, BarChart, StackedBar + legend, Sparkline, Heatmap, CalendarMonth
- [x] OnboardingPage
- [x] new motions as `proposed` in tokens/motion.json (theme reveal, menu origin scale, sheet drill-in,
      collapsing title, shimmer, thinking pulse); user approves each in the catalog
      (done 2026-12-11: shimmer/pulse/spin named-in-spec by the user; sheet drill-in = sharedAxis X; collapsing
      title is scroll-linked (no timed motion); menus use expand/collapse; themeReveal and menuOriginScale
      registered as proposed)

## Phase 4 — Catalog, recipes, release 0.1
- [x] catalog app: component browser, theme/mode/font-scale switcher
- [x] catalog Motion screen: plays every motion in every theme, reduce motion on/off; user approves
      each motion here → `approved: true` in tokens/motion.json
- [x] Patterns / Navigation section: small demo screens, each runnable in all three themes:
      app shell (bottom nav sliding pill, side drawer, nav hiding with the keyboard); screen transitions
      (push/pop, circular light/dark wipe); scroll behaviours (large title collapsing into the top bar,
      pinned search, filter chips scrolling under it); overlays (sheet drilling into a sub-page, popovers
      growing from their trigger, dialogs); states (skeleton → content, empty, error); micro-interactions
      (press scale, switch thumb, segmented pill glide, accordion chevron, "Copied ✓")
- [x] recipes: list, detail, form, settings, states, tabs + sheets
- [x] `weave` skill; update `new-android-app` template + skill
- [x] publishing set up: weave-catalog (version catalog), weave-gradle-plugin (app plugin), libraries;
      `weave.local` source substitution verified with the template (build, Weave lint, weaveAppCheck)
- [ ] user approves every motion in the catalog (`./gradlew approveMotion --name=…`)
- [ ] publish 0.1.0 (tag v0.1.0); verify a consumer resolves it from GitHub Packages

## Phase 5 — Migrate Northstar
- [ ] upgrade toolchain; add Weave; map theme; replace components; delete duplicates; emulator check

## Phase 6 — Migrate Tide
## Phase 7 — Release 1.0 (Parcel migration dropped for now, 2026-12-11)
