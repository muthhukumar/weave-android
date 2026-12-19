# WeavePermissionScreen

A permission rationale screen: an icon, a heading title, a message, optional bullet points and Allow / Not now,
changing its words and actions with `WeavePermissionState`. Use it before asking for a runtime permission so the
person knows why the app needs it.

Kind: Entry · Since 0.2.0.

## API

```kotlin
public enum class WeavePermissionState { NotAsked, Denied, DeniedForever, Granted }

@Composable public fun WeavePermissionScreen(
    title: String,
    message: String,
    state: WeavePermissionState,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onSkip: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector = Weave.icons.bell,
    bullets: List<WeaveBullet> = emptyList(),
    allowText: String = "Allow",
    skipText: String = "Not now",
)
```

## Anatomy and states

- **Body** — a centred `WeaveIconTile`, the title (heading, `Weave.type.display`), the message (secondary body,
  centred, a polite live region) and optional `WeaveBullet` rows. The body scrolls on its own when taller than the
  room above the buttons.
- **NotAsked** — title, message, bullets, Allow and Not now.
- **Denied** — the same plus a short neutral sentence under the message: "Allow it now, or continue without it."
- **DeniedForever** — the same with "Permission is off. Turn it on in Settings."; the primary button reads
  "Open settings" and calls only `onOpenSettings`.
- **Granted** — the shared state page (`WeaveStatePage` + `WeaveSuccessState(celebrate = false)`): a raised
  56dp tile with a check mark and "Permission granted. You're all set." as a heading and live region, centred at
  40% of the free height, with no buttons at all. The app observes `state` and moves on by itself.
- **Buttons** — a full-width Large (52dp) primary `WeaveButton` above an optional full-width Large
  `WeaveButton(kind = Text)` for `skipText`. With `onSkip = null` there is no second button and no gap; two stacked
  buttons share the Large height.

## Asking for the permission

This screen asks for nothing itself and never checks Android's permission state. The app requests the permission
with `rememberLauncherForActivityResult` in `onRequest`, opens the system settings page in `onOpenSettings` and
passes the resulting `WeavePermissionState` back in.

- Two quick taps on Allow call `onRequest` once. The lock stays until `state` changes or the screen is resumed again
  (`ON_RESUME`): a permission dialog dismissed without a change leaves Allow usable as soon as the screen resumes.
- The same lock guards Open settings; two quick taps call `onOpenSettings` once until the state changes or the
  screen resumes.
- Not now is guarded separately with the platform double-tap time.
- The template never handles system Back; the app or system does.

## Changing state and motion

When `state` changes while the screen is open (for example coming back from Settings), the body swaps with
`Weave.motion.fadeThrough()`, the outgoing copy is hidden from accessibility at once, the buttons keep their place,
and the new message is announced once through its polite live region. Leaving buttons on `Granted` fade/collapse
with `WeaveVisible`, are hidden from TalkBack and ignore taps while they leave. The template never rewrites the
caller's state.

## Sizes, insets and accessibility

- Each body scrolls clear of status/navigation bars, cutouts and the keyboard; the primary and skip buttons stay
  visible and are never covered by the navigation bar.
- From Medium width on the content is capped at `Weave.size.contentMaxWidth` and centred, so the buttons aren't as
  wide as the window.
- 200 % text on a 320 dp phone and long Tamil, Hindi and ₹ copy wrap without clipping the controls; the body scrolls.
- Bullet rows mirror in right-to-left. The title and Granted confirmation are headings; the message and Granted
  confirmation are polite live regions; icons are decorative (the icon tile carries no description).

## Recipe

[`WeavePermissionScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeavePermissionScreenRecipe.kt)
shows the Seva notification rationale with a `WeaveSegmented` chooser for all four states. Allow and Open settings
are simulated in the recipe so the catalog and its tests never ask Android for a real permission.

## Notes

The frozen API has no copy parameter for the second explanations or the Granted confirmation, so the template uses
one short neutral English sentence for each (plus "Open settings"). A future `deniedMessage: String?` /
`deniedForeverMessage: String?` parameter would let apps localize and tailor them; see the W4-07 report.

## Related

- `WeaveBullet`, `WeaveIconTile`, `WeaveButton`, `WeaveScaffold`, `WeaveVisible`
- `WeaveOnboardingFlow`, `WeaveLaunchScreen`
