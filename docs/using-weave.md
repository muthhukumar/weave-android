# Using Weave in an app

Weave is the design system for this app: the components, the screen templates and
the theme. This page is the shortest path from an empty project to a screen that
looks right, and the rules that keep it that way.

## Install

The simplest way for a fork is to build Weave from a local checkout beside the app (clone
`https://github.com/muthhukumar/weave-android.git` as `../weave`; set `weave.local=true` or
`weave.dir=<path>` in `local.properties` if it lives elsewhere), as Braine's
`settings.gradle.kts` does. The workflows below use the published packages instead.

Weave is also published to GitHub Packages, `https://maven.pkg.github.com/muthhukumar/weave-android`,
group `com.muthukumar.weave`. Reading GitHub Packages needs a token with `read:packages` even when
the repository is public:

| Artifact | What |
|---|---|
| `weave-catalog` | The Gradle version catalog: Weave's toolchain (AGP, Kotlin, Compose) and every Weave artifact at one version |
| `weave-foundation` | `WeaveTheme`, `Weave.*` tokens, `Weave.motion`, `WeaveForEach` |
| `weave-components` | Tier 1: the everyday components; carries Weave's lint rules |
| `weave-components-extended` | Tier 2: pickers, calendar, stepper, slider, drawer, gestures |
| `weave-components-data` | Tier 3: charts, heatmap, Markdown, code blocks |
| `weave-templates` | Tier 4: whole screens with a recipe each |
| `weave-theme-<name>` | `northstar`, the built-in theme; an app with its own look has its own theme module instead |
| `weave-testing` | Screenshot, render-check and accessibility helpers for your tests |
| plugin `com.muthukumar.weave.app` | Fails the build if a Weave lint rule is turned off, ignored or baselined |

Copy `settings.gradle.kts` from the app template. It does three things:

1. It adds the Weave Maven repository with credentials. The username comes from the
   `gpr.user` Gradle property or `GITHUB_ACTOR`. The token comes from, in this order:
   the `gpr.key` Gradle property, `WEAVE_PACKAGES_TOKEN`, or a file at
   `~/.config/weave/packages-token`. On your own machine use the file, with mode 600;
   in CI use the variable.
2. It makes `libs` Weave's catalog: `from("com.muthukumar.weave:weave-catalog:<version>")`.
   Delete the app's own `gradle/libs.versions.toml`, because Gradle would register
   it as `libs` too. Libraries only the app needs go in as plain coordinates.
3. It can build in local mode: with `weave.local=true` in `local.properties` (and
   `weave.dir=<path>` when the checkout is not `../weave`) the app builds against
   the Weave sources instead of the packages; alternatively omit `weave.local`
   and place the checkout at `../weave`.

Never put the plaintext token in `~/.gradle/gradle.properties`: the file source
above is the supported local path. When building from a local Weave checkout no
token is needed.

The Weave parts of that file; the template has the same repository in
`pluginManagement` too, for the app plugin:

```text
dependencyResolutionManagement {
    repositories {
        maven {
            url = uri("https://maven.pkg.github.com/muthhukumar/weave-android")
            credentials {
                username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                // In this order: the gpr.key property, WEAVE_PACKAGES_TOKEN, then the token file.
                password = providers.gradleProperty("gpr.key").orNull
                    ?: System.getenv("WEAVE_PACKAGES_TOKEN")
                    ?: java.io.File(System.getProperty("user.home"), ".config/weave/packages-token")
                        .takeIf { it.isFile }?.readText()?.trim()
                        ?.takeIf { it.isNotEmpty() }
            }
        }
    }
    versionCatalogs {
        create("libs") { from("com.muthukumar.weave:weave-catalog:<weave-version>") }
    }
}
```

In `app/build.gradle.kts`, apply the app plugin, set the SDK levels Weave builds
with, and depend on what you use:

```text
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
    implementation(libs.weave.theme.northstar) // or your app's theme
    implementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.weave.testing)
}
```

## Theme

Wrap the whole app content in the theme once, at the root:

```text
setContent {
    NorthstarTheme {
        App()
    }
}
```

`NorthstarTheme` is the built-in theme. For another look, run
`./gradlew newTheme --name=<app> --app=<the app's Gradle root>` in Weave: it makes a theme module in your app
([Themes and tokens](tokens.md)). Every `Weave.*` read outside a theme fails at
runtime with a message that says how to fix it. Material 3 parts Weave uses internally (time picker, text
selection) take the theme's colours and font too.

## The rules

1. **Never build UI that Weave has.** Search first; a Weave row, field or screen is
   already built for you.
2. **Search `docs/index.md` by keyword first.** It maps "I need…" words like `otp`,
   `swipe`, `settings`, `empty` to the piece. Then open that piece's page.
3. **Start a screen from a template recipe** when one fits: a whole screen you copy
   and fill with data, rather than ten components you wire yourself.
4. **If nothing fits, compose from Weave components**, never from Material
   components or raw layout modifiers. A `WeaveScaffold`, `WeaveGroup` and
   `WeaveListRow` cover most screens.
5. **If a needed piece is missing, report it to the Weave owner** instead of
   inventing it. A private copy of a Weave look drifts and breaks the app's lint.

## Find a piece

1. Open `docs/index.md` and search for the words you would say: "one-time code",
   "pull to refresh", "danger dialog".
2. Follow the link to the component or template page in `docs/components.md`.
3. Read its "When to use" and its parameters; copy the sample.
4. Still nothing: open `docs/choosing.md` and pick by the kind of decision
   (an overlay, an input, a message).

The catalog app shows every piece, Northstar's light and dark modes and the recipes; run it on a phone
or emulator when a picture is worth more than a page.

## Start from a template

The templates are whole screens: `WeaveListScreen`, `WeaveDatedListScreen`, `WeaveSearchScreen`,
`WeaveDetailScreen`, `WeaveProfileScreen`, `WeaveFormScreen`, `WeaveSettingsScreen`, `WeaveAuthScreen`,
`WeaveCodeVerifyScreen`, `WeaveLockScreen`, `WeaveStatusScreen`, `WeavePermissionScreen`,
`WeaveOnboardingFlow`, `WeaveLaunchScreen`, `WeaveChangelogScreen` and `WeaveAboutScreen`. Each has a page in
`docs/patterns/templates/` and a recipe in `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`. Copy
the recipe closest to your screen, keep its structure, replace its sample data.

Layout rules the templates share: one `Weave.space.screenGutter` on the page or lazy list; the first
`WeaveSectionHeader` or `weaveSection` on a page or sheet uses `topSpace = Weave.space.space0`; a full-width
main action is `WeaveButtonSize.Large` (52dp), and stacked full-width actions share that height; group
dividers align with the rows' text start automatically (`dividerInset` only to force a start).

## A first complete screen

```kotlin
@Composable
private fun FirstScreenSample() {
    var done by remember { mutableStateOf(setOf<Int>()) }
    val tasks = remember { listOf(1 to "Pay the electricity bill", 2 to "Book the cab", 3 to "Buy milk") }
    WeaveScaffold(topBar = { WeaveTopBar("Today", subtitle = "${done.size} of ${tasks.size} done") }) {
        WeaveGroup {
            tasks.forEach { (id, title) ->
                item(key = id) {
                    WeaveListRow(
                        title,
                        checked = id in done,
                        onClick = { done = if (id in done) done - id else done + id },
                    )
                }
            }
        }
    }
}
```

That is the whole shape: a scaffold, a top bar, a group, and rows that hold their
own state in the caller.

## Mistakes seen most often

| Mistake | What to do instead |
|---|---|
| `Scaffold`, `Button`, `Text` from Material | `WeaveScaffold`, `WeaveButton`, `WeaveText` |
| `Modifier.clickable`, `background`, `border` | `WeaveSurface` with a `WeaveAction`, or a Weave component |
| A raw colour, `16.dp`, `200` ms | `Weave.colors.*`, `Weave.space.*`, `Weave.motion.*` |
| A theme read outside the theme | wrap the content in the app theme |
| A lazy list without keys | `items(list, key = { it.id })` |
| A dialog with text fields | `WeaveFullScreenSheet` |
| An error before the first submit | show it after `validateAll()` or a blur |
| Building a list screen by hand | `WeaveListScreen` already has search, filters, paging, refresh |
| Business state inside a component | hoist it: the component takes `value` and `onValueChange` |

## When something is missing

Do not build a private copy and do not fall back to Material. Use the closest
Weave pieces, keep the need visible in your own code (a small wrapper is fine),
and report the missing piece to the Weave owner with the screen and the words you
searched. It can then be added to Weave once, for every app.

## Upgrading Weave

Change the Weave version in `settings.gradle.kts`: that one line moves Weave and
the whole toolchain together. Then build, run lint, and fix what the new rules name.
Check `docs/migration-0.5.md` for what changed in 0.5 and `docs/migration-0.2.md` for renamed APIs.
