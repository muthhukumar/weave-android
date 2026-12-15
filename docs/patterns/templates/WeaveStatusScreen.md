# WeaveStatusScreen

A full-page status: an optional back-only top bar and one centred state — success, empty, or an error page
with the kind's icon. Use it for a page that has nothing else to show: a failure with details, offline, a
finished flow, an empty page, maintenance, not found, forbidden, rate limited, quota reached, or an update
required to continue.

Kind: Status · Since 0.2.0.

## API

```kotlin
public enum class WeaveStatusKind { Error, Offline, Success, Empty, Maintenance, NotFound, Forbidden, RateLimited, QuotaReached, UpdateRequired }

@Composable public fun WeaveStatusScreen(
    kind: WeaveStatusKind,
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    details: String? = null,
    primaryText: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    retryAt: Instant? = null,
    usage: (@Composable () -> Unit)? = null,
)
```

## Which state part

- Success is a `WeaveSuccessState` (celebrate = true), Empty a `WeaveEmptyState` with the inbox icon, and
  every other kind a `WeaveErrorState` with its icon: Error alert, Offline offline, Maintenance settings,
  NotFound search, Forbidden lock, RateLimited clock, QuotaReached wallet, UpdateRequired download.
- `details` is `WeaveErrorState`'s technical text (its Show details button, scrolling box, selectable
  text). Success and Empty have no details part, so on those kinds `details` is ignored.
- `usage` is a plain slot below the state and above the buttons — there is no WeaveLimitBar. The recipe
  fills it on QuotaReached with a `WeaveProgressBar` and a text.

## Defaults

Null title, message and primary take the kind's English default. An empty message hides the line; a blank
title takes the default so the heading is never empty; a blank primary hides the button.

| Kind | Default title | Default message | Default primary |
| --- | --- | --- | --- |
| Error | Something went wrong | Check your connection and try again. | Try again |
| Offline | You're offline | Showing what's saved on this device. | Try again |
| Success | Done | Everything went through successfully. | Continue |
| Empty | Nothing here yet | There's nothing to show yet. Check back later. | Try again |
| Maintenance | We'll be back soon | This is down for scheduled maintenance. Please try again later. | Try again |
| NotFound | Page not found | This page may have moved or been deleted. | Go back |
| Forbidden | You don't have access | You don't have permission to view this. Ask the owner for access. | Go back |
| RateLimited | Too many requests | Please wait a moment and try again. | Try again |
| QuotaReached | You've used this month's limit | You've reached your monthly limit. Upgrade to continue, or wait until next month. | See plans |
| UpdateRequired | Update required | This version is no longer supported. Update the app to continue. | Update now |

## Buttons, waiting and changing kind

- A button exists only with its callback: the default primary without `onPrimary` draws nothing, and a
  secondary text without its callback (or the other way round) draws nothing. Two quick taps on a button
  call it once for the system double-tap window.
- With `retryAt`, a `WeaveCountdownText` stands in the page ("Try again in 0:29") and the primary button
  is disabled until then; at that instant it becomes usable where it stands, and "You can try again now" is
  announced once. The running seconds are not announced, and a past `retryAt` is usable at once.
- Changing kind cross-fades (fadeThrough). The page that leaves keeps its own words, icon and buttons, is
  hidden from a screen reader and cannot be tapped. The new kind's title is announced politely once; the
  state's title is the screen's one heading (the top bar's title never shows).

## Layout

Centred in the room below the top bar, capped at the reading width the state views use. Taller than the
window (landscape, 200 % text, long details) it scrolls from the top. `onBack` null means no top bar at
all — no back button and no empty bar — and system Back is never handled by the template. Insets are taken
once around the content.

## Recipe

[`WeaveStatusScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveStatusScreenRecipe.kt)
steps through every kind with Previous and Next kind buttons, shows Error details, a real short countdown
on RateLimited, and the ₹ usage bar on QuotaReached.
