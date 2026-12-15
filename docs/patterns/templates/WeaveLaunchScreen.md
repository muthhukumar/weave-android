# WeaveLaunchScreen

The in-app branded hand-off after the system splash: `brand` is centred on the theme's `background` until `ready`,
then cross-fades to `content` with `Weave.motion.crossDissolve()`. Use it so a cold start shows the app's brand
immediately and then its first real screen, without a blank frame between them.

Kind: Entry · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveLaunchScreen(
    ready: Boolean,
    modifier: Modifier = Modifier,
    brand: @Composable () -> Unit,
    content: @Composable () -> Unit,
)
```

## Anatomy

- **Brand** — the `brand` slot, centred on the screen surface (`Weave.colors.background`). The app names it for
  TalkBack (a visible app name, or a content description on its logo); a decorative logo alone should have no
  description.
- **Content** — the first real screen, placed on an opaque `Weave.colors.background` surface so the leaving brand
  never shows through. `content` is never composed before `ready` is true.
- **Hand-off** — `AnimatedContent` with `Weave.motion.crossDissolve()`. With `ready = true` on the first frame the
  content is shown at once, without `brand` being composed and without an opening transition.

## No minimum time and no timer

The template contains no timer and no minimum display time. The system splash covers the cold-start load using the
app theme's `windowBackground`; the app sets `ready` as soon as its first frame is ready to draw (data loaded, state
restored). A fast start therefore never waits, and a slow one keeps the brand without an arbitrary delay.

## Latching and saved state

`shown` is a `rememberSaveable` flag initialised from `ready` and only ever set to true. Once `content` has been
shown it stays for the life of the screen, even if `ready` turns false again, and after rotation or process death:
the shown flag and the content's own saved state survive both, so the first screen is never lost or recreated.

## During the fade

While the brand is leaving it:

- is hidden from accessibility with `weaveHidden`, so TalkBack doesn't read it;
- is covered by a pointer-input layer that consumes touches, so it takes no taps even where the new content isn't
  interactive yet;
- is drawn behind the content's opaque ground, so it doesn't bleed through.

The content's actions work as soon as it is composed.

## Theme XML for the system splash

The template is only the in-app hand-off. To keep the system splash and the in-app brand on the same colour in
light and dark, set `windowBackground` to the theme's `background` value (`Weave.colors.background`, from
`tokens/<theme>.tokens.json`) and, on Android 12+, the splash attributes. Docs only: the library ships no XML.

For example, Northstar's `background` is `#FAFAFA` in `geistLight` and `#0A0A0A` in `geistDark`:

```xml
<!-- res/values/colors.xml -->
<resources>
    <color name="seva_background">#FAFAFA</color>
</resources>
```

```xml
<!-- res/values-night/colors.xml -->
<resources>
    <color name="seva_background">#0A0A0A</color>
</resources>
```

```xml
<!-- res/values/themes.xml -->
<resources>
    <style name="Theme.Seva" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/seva_background</item>
    </style>
</resources>
```

```xml
<!-- res/values-v31/themes.xml -->
<resources>
    <style name="Theme.Seva" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/seva_background</item>
        <item name="android:windowSplashScreenBackground">@color/seva_background</item>
        <item name="android:windowSplashScreenAnimatedIcon">@drawable/seva_splash_icon</item>
    </style>
</resources>
```

Use the matching `background` value for Tide (`foam` `#F2EEE4`, `pool` `#0A0B0B`) or Quill (`light` `#F0EFEB`,
`dark` `#0B0B0A`), or point the theme at `Weave.colors.background` through your own resource. Keep the splash icon
simple and on the same background so the system splash hands over to `WeaveLaunchScreen`'s `brand` slot without a
colour jump.

## Recipe

[`WeaveLaunchScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveLaunchScreenRecipe.kt)
shows the Seva brand while a recipe-local fake loading timer runs (the timer lives in the recipe, never in the
template), then cross-fades to a warm home greeting with a rupee balance.

## Related

- `WeaveSurface`, `Weave` motion `crossDissolve`
- `WeaveOnboardingFlow`, `WeavePermissionScreen`
