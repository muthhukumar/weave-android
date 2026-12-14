# Using Weave in an app

New apps get all of this from `~/workspace/templates/android-app-template` (the `new-android-app`
skill). This page is for an existing app moving to Weave, and for knowing what the template does.

## What Weave publishes

GitHub Packages, `https://maven.pkg.github.com/muthhukumar/weave-android`, group `com.muthukumar.weave`:

| Artifact | What |
|---|---|
| `weave-catalog` | Gradle version catalog: Weave's toolchain (AGP, Kotlin, Compose BOM, SDK levels, test libraries) and every Weave artifact at one version |
| `weave-foundation` | `WeaveTheme`, `Weave.*` tokens, `Weave.motion` (the closed motion vocabulary), `WeaveForEach`, opt-in `animateWeaveItem` |
| `weave-components` | Tier 1 Core (~25 everyday components); carries Weave's lint rules, which then run on the app automatically |
| `weave-components-extended` | Tier 2, opt-in: pickers, calendar, stepper, slider, accordion, composer, drawer, gestures, onboarding |
| `weave-components-data` | Tier 3, opt-in: charts, heatmap, Markdown, code blocks, inline code, links |
| `weave-templates` | Tier 4, opt-in: screen templates (a whole screen an app fills with data; each has a recipe in the catalog) |
| `weave-theme-<name>` | one per theme: `northstar`, `tide`, `quill`, and each app theme made with `newTheme` |
| `weave-testing` | Screenshot, width, render-check and accessibility helpers for an app's own tests: `weaveSnapshot`, `weaveVariants` (with `WeaveTestWidth`), `setWeaveContent`, `assertWeaveA11y`, `weaveRenderCheck` |
| plugin `com.muthukumar.weave.app` | `weaveAppCheck`: fails the build if a Weave lint rule is switched off, ignored or baselined anywhere |

Releases are tagged `v<version>` in this repo; CI publishes them after `weaveCheck` passes.

## settings.gradle.kts

Copy `settings.gradle.kts` from the template. It does three things:

1. Adds the Weave Maven repository with credentials. The username comes from the `gpr.user` Gradle
   property or `GITHUB_ACTOR` in CI. The token comes from, in order, the `gpr.key` Gradle property,
   `WEAVE_PACKAGES_TOKEN`, or a 600 file at `~/.config/weave/packages-token`; CI uses the
   `WEAVE_PACKAGES_TOKEN` secret. Never put the plaintext token in `~/.gradle/gradle.properties`:
   `~/workspace/AGENTS.md` forbids it, and the file source above is the supported local path.
2. Makes `libs` Weave's catalog: `from("com.muthukumar.weave:weave-catalog:$weaveVersion")`. Delete
   the app's own `gradle/libs.versions.toml`, because Gradle would register it as `libs` too. Libraries
   only the app needs go in as plain coordinates or a second catalog (e.g. `appLibs`).
3. **Local mode:** with `weave.local=true` in `local.properties`, the app builds against the Weave
   sources at `../weave` (or `weave.dir=<path>`) instead of the packages:
   - `includeBuild(weaveDir)`, with a `dependencySubstitution` for each Weave module and theme;
   - `pluginManagement { includeBuild("$weaveDir/build-logic") }` for the app plugin;
   - `libs` read from `$weaveDir/gradle/libs.versions.toml`.

   Use local mode to build against unreleased Weave changes. Weave's lint and the app check still
   run.

## app/build.gradle.kts

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.weave.app)
}

android {
    compileSdk { version = release(37) { minorApiLevel = 1 } } // what Weave compiles against
    defaultConfig { minSdk = 26; targetSdk = 37 }
}

dependencies {
    implementation(libs.weave.components)
    implementation(libs.weave.theme.northstar) // or the app's own theme
    implementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.weave.testing)
}
```

Wrap the content in the theme (`NorthstarTheme { … }`). Every `Weave.*` read outside a theme fails at
runtime with the fix in the message.

## Upgrading Weave

Change `weaveVersion` in `settings.gradle.kts`. That one line moves Weave and the whole toolchain
(AGP, Kotlin, Compose) together. Then run the app's build and lint, and fix what the new rules name.

**0.1.1 migration:** the `code` type role is now required. A custom `tokens/*.tokens.json` that does not
define it fails the theme build. Add the role under `type`:

```json
"code": {"font": "mono", "size": 22, "lineHeight": 28, "weight": 500, "tabular": true}
```

## Releasing Weave (maintainers)

1. Review motion on the catalog's Motion screen in every theme, on a release build (`installRelease`).
2. Set `weave.version` in `gradle.properties` and `weave` in `gradle/libs.versions.toml` to the release
   (`weaveCatalogVersionCheck` fails if they differ), then `./gradlew weaveCheck`.
3. Tag `v<version>` and push the tag. CI runs `weaveCheck`, publishes the libraries and `weave-catalog`,
   then the app plugin.
