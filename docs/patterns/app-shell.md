# App shell

Every app has one frame around its screens: a top bar, the content, and a way to move
between the main places. Build it once with Weave, not with a raw `Scaffold`.

## When

- Use it for the screen that holds your app's main areas.
- Use it for a detail screen too: the same frame with a Back button in the top bar.
- Don't use it for a dialog, sheet or menu: those are overlays on top of the shell.

## Anatomy

```
┌──────────────────────────────────┐
│ Today                      ⋯     │  top bar
│ 3 of 5 done                      │
├──────────────────────────────────┤
│                                  │
│  Plan the week            ›      │  content
│  Call the bank            ›      │
│                                  │
├──────────────────────────────────┤
│  Today    Inbox    Settings      │  bottom bar (phone)
└──────────────────────────────────┘

On a tablet the bottom bar becomes a rail on the start edge:

┌────┬─────────────────────────────┐
│ ▣  │ Today                       │
│ ▤  │ ...                         │
│ ⚙  │                             │
└────┴─────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveScaffold` | The frame: top bar, content, bottom bar, rail, floating action, snackbar host. |
| `WeaveTopBar` | Title, subtitle, Back, actions, search, a large collapsing title (inline with actions when there is no Back or leading slot). |
| `WeaveNavBar` | The phone's bottom navigation, 3 to 5 destinations. |
| `WeaveNavRail` | The same destinations as a rail on a tablet or wide window. |
| `WeaveBottomActionBar` | A sticky bar for a screen's main actions (checkout, save). |
| `WeaveDrawer` | A push drawer for extra destinations, opened from the top bar. |
| `WeaveScreens` | A stack of screens with Back and the right motion. |
| `WeaveTabScreens` | One screen per bottom-bar tab, each keeping its own state. |
| `WeaveFab` | The screen's one floating action. |

## Sample

```kotlin
@Composable
private fun AppShellSample() {
    var tab by remember { mutableStateOf("today") }
    val narrow = Weave.window.width == WeaveWidthClass.Compact
    val destinations = listOf(
        WeaveNavItem("today", "Today", Weave.icons.check),
        WeaveNavItem("inbox", "Inbox", Weave.icons.inbox),
        WeaveNavItem("settings", "Settings", Weave.icons.settings),
    )
    WeaveScaffold(
        topBar = { WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true) },
        bottomBar = { if (narrow) WeaveNavBar(destinations, tab, { tab = it }) },
        navRail = { if (!narrow) WeaveNavRail(destinations, tab, { tab = it }) },
    ) {
        WeaveGroup {
            item { WeaveListRow("Plan the week", subtitle = "Monday", chevron = true, onClick = {}) }
            item { WeaveListRow("Call the bank", subtitle = "Today", chevron = true, onClick = {}) }
        }
    }
}
```

## Do / Don't

- Do pick the bar or the rail from `Weave.window`, not from a guessed screen width:
  the scaffold keeps the content as the same node, so state survives a fold.
- Do pass one `WeaveScrollBehavior` to the scaffold and to the bars that should
  collapse or hide; nothing follows the scroll without it.
- Don't put a `WeaveNavBar` in `bottomBar` and also draw your own padding for the
  navigation bar: the scaffold already clears it.
- Don't stack two scaffolds with two top bars. One shell per screen.

## Templates

Start from a whole screen when one fits:
[WeaveListScreen](templates/WeaveListScreen.md) ·
[WeaveDetailScreen](templates/WeaveDetailScreen.md) ·
[WeaveSettingsScreen](templates/WeaveSettingsScreen.md) ·
[WeaveStatusScreen](templates/WeaveStatusScreen.md).
Recipes: `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
