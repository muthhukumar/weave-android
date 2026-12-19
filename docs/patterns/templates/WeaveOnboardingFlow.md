# WeaveOnboardingFlow

A multi-page onboarding walkthrough: swipeable pages with page dots, Skip at the top end and one fixed action at the
bottom. Use it for the first-run welcome, a what's-new tour or any linear set of intro pages.

Kind: Entry · Since 0.2.0.

## API

```kotlin
@Immutable public data class WeaveOnboardingStep(
    val title: String,
    val bullets: List<WeaveBullet> = emptyList(),
    val illustration: (@Composable () -> Unit)? = null,
    val message: String? = null,
)

@Composable public fun WeaveOnboardingFlow(
    steps: List<WeaveOnboardingStep>,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = onFinish,
    finishText: String = "Get started",
    nextText: String = "Next",
)
```

## Anatomy

- **Pages** — a Foundation `HorizontalPager` with one page per step. Each page is built in the template from
  `WeaveText` (title as `Weave.type.display` and a heading, message in secondary body) and `WeaveIconTile` bullets,
  with the same spacing and type as `WeaveOnboardingPage`. `WeaveOnboardingPage` itself doesn't scroll, has no
  message and carries its own buttons, so it isn't used inside the flow; `WeaveCarousel` shrinks and dims neighbours,
  so it isn't used either.
- **Illustration** — the optional `illustration` slot sits above the title. The template never gives it a description;
  the app describes it if it carries meaning.
- **Progress** — `WeavePageDots(count, current)` sits above the bottom button, only when there is more than one step.
  `WeavePageDots` itself says nothing to TalkBack; the flow adds a polite zero-size live region saying
  "Page 2 of 3" when the page changes, without taking focus.
- **Skip** — `WeaveButton(kind = Text)` at the top end. It isn't shown on the last page but keeps its `touchMin` room,
  so the page and bottom button don't jump. `onSkip = null` removes Skip and its room entirely. The default
  `onSkip = onFinish` makes Skip leave the flow the same way as Finish.
- **One fixed button** — a full-width Large (52dp) `WeaveButton` at the bottom, outside the pager. It reads `nextText` until the
  page the pager is heading for is the last one, and `finishText` on the last page (and on a one-step flow). Because
  it fills the reading width, its width does not change when the word changes.

## Next, Finish and Skip

- The bottom button follows the pager's heading page: two quick taps on Next advance two pages, never past the last.
- Two quick taps on Finish or Skip call their callback once; the lock is the platform double-tap time. Finish and
  Skip have separate locks.
- A tap that lands while the pager is still arriving at the last page does not finish by accident. Finish acts only
  once the last page has settled.
- Finish/Skip only call back; they don't advance the flow themselves. The app changes its state or navigates.

## Back, state and edge cases

- System Back goes to the previous page. On the first page the template doesn't handle Back, so the app or system
  does.
- The current page is saved with `rememberSaveable` and survives rotation and process death.
- If `steps` shrinks while open, the page is kept in range. One step shows no dots and its single button reads
  `finishText`. Empty `steps` shows an empty screen without crashing or dividing by zero, and never calls `onFinish`
  by itself.
- Duplicate step titles and equal bullet texts are keyed by position, so they never collide.

## Sizes, motion and accessibility

- Each page is a `LazyColumn`: it is centred vertically when it fits and scrolls on its own when taller (200 % text,
  landscape, long Tamil/Hindi copy), while Skip, the dots and the bottom button stay visible.
- On wide windows the flow is capped at `Weave.size.contentMaxWidth` and centred. Insets from `safeDrawing` are
  applied once, clear of status/navigation bars and cutouts.
- System Back, Next and Back-page animations use `Weave.motion.gentle()`; under reduce motion pages snap without
  sliding. Right-to-left mirrors the swipe direction, the inert row order of the dots and the Skip edge.
- Each page's title is a heading. Neighbour pages are hidden from accessibility with `weaveHidden` and cannot take
  keyboard focus. The current page's illustration and buttons are reachable as usual.

## Recipe

[`WeaveOnboardingFlowRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveOnboardingFlowRecipe.kt)
shows a three-page onboarding for an Indian household budget (rupees, an Indian name and Hindi/Tamil copy), followed
by `WeavePermissionScreen` for bill-reminder notifications; Allow and Open settings are simulated in the recipe so
the catalog and its tests never ask Android for a real permission.

## Related

- `WeaveBullet`, `WeaveIconTile`, `WeavePageDots`, `WeaveButton`, `WeaveScaffold`
- `WeavePermissionScreen`, `WeaveLaunchScreen`
