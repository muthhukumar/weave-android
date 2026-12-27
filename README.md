# Weave

Weave is a Jetpack Compose design system for Android: tokens, themes, components, whole-screen
templates and a catalog app that shows every piece. It is the shared UI layer used by Braine and
other apps in this workspace.

- `foundation/` — `WeaveTheme`, `Weave.*` tokens, `Weave.motion` and the layer-0 primitives
- `components/` — everyday components and Weave's lint rules
- `components-extended/` — pickers, calendar, stepper, slider, drawer, gestures
- `components-data/` — charts, heatmaps, Markdown, code blocks
- `templates/` — whole screens with a recipe each
- `themes/northstar/` — the built-in theme (Inter + Geist Mono)
- `testing/`, `lint/`, `architecture/` — testing helpers and build guardrails
- `catalog/` — the reference app that shows every component, template and motion sample
- `docs/` — component reference, patterns and recipes
- `build-logic/` — Gradle plugins, token/code generators and publishing

## Build and test

Requirements: JDK 25, Android SDK with platform 37.1, Gradle 9.9.4 (wrapper included).

```bash
./gradlew weaveCheck                 # all guardrails: lint, unit, architecture and screenshot tests
./gradlew weaveCheckFast             # architecture, lint, version catalog, theme and build-logic checks
./gradlew :catalog:assembleDebug     # the catalog app
```

The catalog app can be installed on a device or emulator with
`./gradlew :catalog:installDebug`.

## Using Weave in an app

See [`docs/using-weave.md`](docs/using-weave.md) for the full guide. The simplest way for a fork is
to build from source beside the app:

```bash
git clone https://github.com/muthhukumar/weave-android.git weave
```

Then point the app's `settings.gradle.kts` at the local checkout (Braine's `settings.gradle.kts`
is a working example: it uses `../weave` when present and falls back to the published packages).

Weave is also published as `com.muthukumar.weave:weave-*` to GitHub Packages
(`https://maven.pkg.github.com/muthhukumar/weave-android`). Reading GitHub Packages requires a
token with `read:packages`; building from source needs no token. See [`docs/using-weave.md`](docs/using-weave.md)
for credentials and the Gradle setup.

## Docs

- [`docs/index.md`](docs/index.md) — keyword map from “I need…” to a component or template
- [`docs/components.md`](docs/components.md) — component reference
- [`docs/using-weave.md`](docs/using-weave.md) — install, theme, rules and a first screen
- [`docs/choosing.md`](docs/choosing.md) — choosing guides
- [`docs/patterns/`](docs/patterns/) — screen patterns and template recipes
- [`docs/tokens.md`](docs/tokens.md) — token contract and themes
- [`docs/migration-0.5.md`](docs/migration-0.5.md), [`docs/migration-0.2.md`](docs/migration-0.2.md) — upgrade notes

## License

MIT. See [LICENSE](LICENSE). Bundled third-party assets:

- Inter and Geist Mono fonts — SIL Open Font License 1.1; license texts in
  `themes/northstar/src/main/assets/licenses/`
- Lucide icons — ISC License; see `foundation/src/main/assets/licenses/lucide_ISC.txt`

See [NOTICE](NOTICE) for details.

## Status

Personal project published as open source, provided as-is. Issues and pull requests are not
monitored; fork it and make it your own.
