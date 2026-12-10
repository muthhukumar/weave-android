# Weave — Plan

See SPEC.md for the what and why. Each phase ends with `./gradlew weaveCheck` green (from Phase 0 on)
and a PROGRESS.md update.

## Phase 0 — Repo and toolchain
- [ ] git repo, `.gitignore`, Gradle 9.9.3 wrapper, `gradle.properties`
- [ ] `gradle/libs.versions.toml` with the SPEC toolchain
- [ ] `build-logic` included build: convention plugins `weave.android.library`, `weave.compose`,
      `weave.publish`, `weave.explicit-api`
- [ ] empty modules: foundation, components, lint, testing, themes/{northstar,tide,parcel}, catalog
- [ ] `weaveCheck` aggregate task (initially: build + lint + unit tests)
- [ ] GitHub Actions: `weaveCheck` on push/PR; publish to GitHub Packages on tag `v*`
- [ ] AGENTS.md skeleton (+ CLAUDE.md pointer)

## Phase 1 — Foundation and themes
- [ ] token JSON schema (`tokens/schema.json`) with required roles and derivations
- [ ] codegen in build-logic: JSON → Kotlin (`generateWeaveTokens`), freshness check
- [ ] validator: schema, unknown keys, contrast rules, touchMin
- [ ] foundation: `WeaveColors`, `WeaveType`, `WeaveShapes`, `WeaveSpace`, `WeaveSize`,
      `WeaveMotion` (+ reduce motion), `WeaveIcons` roles, `WeaveHaptics`, `WeaveTokens`,
      `WeaveTheme`, `Weave` accessor, M3 bridge, colour cross-fade, fail-loud locals
- [ ] motion foundation: `WeaveMotion` specs (enter, exit, snappy, gentle, bouncy, drag, color,
      ambientLoop*, pulse*) and transitions (fadeThrough, expand/collapse, sharedAxis,
      listItemPlacement, pressFeedback, sheet, numberRoll); per-theme values in token JSON; central
      reduce motion (*pending approval)
- [ ] motion registry `tokens/motion.json` (name, kind, purpose, approved, approvedOn)
- [ ] themes: northstar (from northstar.tokens.json, incl. geist palette), tide (Pool/Foam), parcel (Slate/Paper)
- [ ] unit tests: contrast, derivations, each theme generates and validates

## Phase 2 — Guardrails
- [ ] lint checks (raw colour, Material component, MaterialTheme reads, fontSize/TextStyle, dp scale)
      with tests; packaged via `lintPublish` from components
- [ ] motion lint (errors): raw tween/spring/keyframes/snap/repeatable/infiniteRepeatable/
      CubicBezierEasing/ms literals; animation APIs called without a Weave.motion spec
      (AnimatedVisibility, AnimatedContent, Crossfade, animate*AsState, animateContentSize,
      animateItem, Animatable.animateTo, Transition/InfiniteTransition.animate*); @Suppress of Weave IDs;
      all Weave issues non-suppressible; `weaveAppCheck` for lint.xml/baseline overrides
- [ ] Konsist: motion registry ↔ WeaveMotion public API, all approved; components animate only via Weave.motion
- [ ] `@WeaveComponent` annotation + Konsist architecture tests
- [ ] testing module: theme matrix, Roborazzi rule, font-scale variants
- [ ] ABI validation + explicit API
- [ ] docs generator (`components.md`/`.json`) + freshness check
- [ ] `newComponent` / `newTheme` generators with templates
- [ ] `weaveCheck` runs all of the above

## Phase 3 — Components wave 1
Each: style with token-derived defaults, preview, screenshot test, catalog entry, KDoc.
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
