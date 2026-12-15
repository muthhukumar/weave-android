# Settings and safety (F10)

A runnable journey: a searchable settings screen, a theme choice that re-skins the whole flow, an app-lock
switch and PIN lock screen, then the about and release-notes screens. The PIN in this example is **2580**.

Code: [SettingsSafetyFlow.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/SettingsSafetyFlow.kt)
and its fake data and state in
[SettingsSafetyFlowData.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/fake/SettingsSafetyFlowData.kt).

## The journey

1. **Settings** — [`WeaveSettingsScreen`](../templates/WeaveSettingsScreen.md) with its search field. The app
   filters its own sections and rows by the query (Account, Appearance, Security, About), and shows a
   "No settings match" empty state when nothing matches. Back clears the search before it leaves.
2. **Theme** — the Theme row shows the current choice and opens a `WeaveOptionSheet` (System, Light, Dark).
   Picking one closes the sheet first, then `WeaveThemeReveal` grows the new mode out of the row: the flow
   wraps itself in `WeaveThemeReveal` plus `WeaveTheme(animateColors = false)`, and the choice is made in
   `state.themeChoice`. (A segmented control in the row squeezed its labels at 200% text; the sheet does not.)
3. **App lock** — a whole-row switch (one TalkBack stop, its own switch role). Switching it on brings the
   "Lock now" row in with motion.
4. **Lock** — "Lock now" pushes [`WeaveLockScreen`](../templates/WeaveLockScreen.md) on the `WeaveScreens`
   stack. The app owns the PIN digits; four wrong digits show "Wrong PIN. Try again." and clear the dots,
   2580 pops back to the settings at the same scroll place. Back on the lock screen never pops it:
   `goBack()` refuses while the lock is on top. The lock route has its own `BackHandler`, so not even a
   half-finished back swipe shows what is behind it. Copy that line with it.
5. **About** — the About row pushes [`WeaveAboutScreen`](../templates/WeaveAboutScreen.md) with the app icon,
   name, version, licences and a "What's new" link.
6. **What's new** — the link (or the settings row) pushes
   [`WeaveChangelogScreen`](../templates/WeaveChangelogScreen.md); Back returns to About, then to Settings.

## What to copy from here

- **State**: one `@Stable` holder (`SettingsSafetyState`) with plain functions (`lockNow()`, `onDigit()`,
  `goBack()`), a `rememberSaveable` saver for the stack, search, theme and switch — and deliberately not
  the PIN being typed.
- **Back**: the stack is a plain list in the holder, handed to `WeaveScreens(stack, onBack = { goBack() })`;
  the holder decides what Back may do on each screen (the lock refuses), and covered screens keep their
  scroll and text.
- **Theme reveal**: read the current theme and mode with `Weave.theme` / `Weave.mode`, map the choice to a
  mode, and call `reveal.reveal(origin) { state.themeChoice = choice }` from a coroutine scope, closing any
  sheet first.
- **Tests**: walk the journey by the words on screen, `assertWeaveA11y()` on every screen, and drive the
  keypad by its digits. See the flow's test for the pattern.
