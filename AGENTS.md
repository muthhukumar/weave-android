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
- Shared components animate only through `Weave.motion`. A new motion starts as `proposed` in
  `tokens/motion.json` (catalog preview only). Only the user sets `approved`, from the catalog Motion screen.
- Token values live in `tokens/<theme>.tokens.json`; Kotlin token files are generated — never edit them.
- Public API changes are deliberate: update the ABI dump in the same change.
- Components used by only one app stay in that app.

## Adding things (Phase 2 lands the generators)

- Component: `./gradlew newComponent --name=<Name> --category=<category>`, then fill in the generated files.
- Theme: `./gradlew newTheme --name=<app>`, then edit `tokens/<app>.tokens.json`.

## Shell note

`ls` is aliased to `eza` on this machine and hangs in this repo; use `/bin/ls`.
