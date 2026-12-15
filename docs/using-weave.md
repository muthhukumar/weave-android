# Using Weave in an app

Weave is the design system for this app: the components, the screen templates and
the theme. This page is the shortest path from an empty project to a screen that
looks right, and the rules that keep it that way.

## Install

Weave comes from GitHub Packages, `https://maven.pkg.github.com/muthhukumar/weave-android`,
group `com.muthukumar.weave`:

| Artifact | What |
|---|---|
| `weave-catalog` | The Gradle version catalog: Weave's toolchain (AGP, Kotlin, Compose) and every Weave artifact at one version |
| `weave-foundation` | `WeaveTheme`, `Weave.*` tokens, `Weave.motion`, `WeaveForEach` |
| `weave-components` | Tier 1: the everyday components; carries Weave's lint rules |
| `weave-components-extended` | Tier 2: pickers, calendar, stepper, slider, drawer, gestures |
| `weave-components-data` | Tier 3: charts, heatmap, Markdown, code blocks |
| `weave-templates` | Tier 4: whole screens with a recipe each |
| `weave-theme-<name>` | One per theme: `northstar`, `tide`, `quill`, or your app's own |
| `weave-testing` | Screenshot, render-check and accessibility helpers for your tests |
| plugin `com.muthukumar.weave.app` | Fails the build if a Weave lint rule is turned off, ignored or baselined |

In `settings.gradle.kts`, add the Weave repository with credentials and make `libs`
Weave's catalog. The token comes from `WEAVE_PACKAGES_TOKEN`, the `gpr.key`
property, or `~/.config/weave/packages-token`; never commit it.

```text
dependencyResolutionManagement {
    repositories {
        maven {
            url = uri("https://maven.pkg.github.com/muthhukumar/weave-android")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(System.getenv("GITHUB_ACTOR")).get()
                password = providers.gradleProperty("gpr.key")
                    .orElse(System.getenv("WEAVE_PACKAGES_TOKEN")).get()
            }
        }
    }
    versionCatalogs {
        create("libs") { from("com.muthukumar.weave:weave-catalog:$weaveVersion") }
    }
}
```

In `app/build.gradle.kts`, apply the app plugin and depend on what you use:

```text
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.weave.app)
}

dependencies {
    implementation(libs.weave.components)
    implementation(libs.weave.theme.northstar) // or your app's theme
    implementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.weave.testing)
}
```

Local mode, for unreleased Weave changes: set `weave.local=true` in `local.properties`
(and `weave.dir=<path>` if the checkout is not `../weave`); the app then builds against
the sources instead of the packages.

## Theme

Wrap the whole app content in the theme once, at the root:

```text
setContent {
    NorthstarTheme {
        App()
    }
}
```

`NorthstarTheme`, `TideTheme` and `QuillTheme` are the built-in themes; a new app
theme is made with `newTheme`. Every `Weave.*` read outside a theme fails at
runtime with a message that says how to fix it.

## The rules

1. **Never build UI that Weave has.** Search first; a Weave row, field or screen is
   already themed, accessible and tested.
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

The catalog app shows every piece, every theme and the recipes; run it on a phone
or emulator when a picture is worth more than a page.

## Start from a template

The templates are whole screens: a list, a detail, a form, settings, auth, a code,
a lock, a status. Each has a page in `docs/patterns/templates/` and a recipe in
`catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`. Copy the recipe
closest to your screen, keep its structure, replace its sample data.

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

Change `weaveVersion` in `settings.gradle.kts`: that one line moves Weave and the
whole toolchain together. Then build, run lint, and fix what the new rules name.
Check `docs/migration-0.2.md` for renamed APIs.
