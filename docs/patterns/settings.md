# Settings

One screen of preferences, grouped by what they change: account, appearance,
notifications, data, and the things you can't undo at the bottom. Rows, not forms.

## When

- Use it for preferences that apply at once (a switch, a theme) rather than a form
  you submit.
- Use a form for something with fields and a Save (your profile, an address).
- Don't put a destructive action in the middle of the list: keep it in its own
  section at the end, in danger colour, behind a confirm.

## Anatomy

```
┌──────────────────────────────────┐
│ ‹ Settings              🔍       │  top bar + search
├──────────────────────────────────┤
│ NOTIFICATIONS                    │  section header
│ ┌──────────────────────────────┐ │
│ │ Notifications        [ on ]  │ │  rows in one group
│ │ Quiet hours          [ off ] │ │
│ └──────────────────────────────┘ │
│ APPEARANCE                       │
│ ┌──────────────────────────────┐ │
│ │ Theme            System   ›  │ │
│ └──────────────────────────────┘ │
│ DANGER ZONE                      │
│ Delete account                   │  danger text
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveSettingsScreen` | The screen: top bar, search, a lazy list you fill with sections. |
| `weaveSection` | One titled section in that list, optionally collapsible. |
| `weaveGroup` | Rows in one group with shared corners. |
| `WeaveListRow` | A setting: title, subtitle, value, chevron, trailing control. |
| `WeaveSwitch` | On/off settings. |
| `WeaveRadioList` / `WeaveSegmented` | One-of-a-few settings. |
| `WeaveSlider` | A value in a range, as a row's `control`. |
| `WeaveDropdownField` + `WeaveOptionSheet` | One-of-many settings. |
| `WeaveDialog` | Delete account, sign out, reset. |
| `WeaveAboutScreen` / `WeaveChangelogScreen` | The about and "what's new" pages settings links to. |
| `WeaveThemeReveal` | Switching theme with a circle from the control. |

## Sample

```kotlin
@Composable
private fun SettingsSample() {
    var notifications by remember { mutableStateOf(true) }
    var quietHours by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val firstTop = Weave.space.space0
    WeaveSettingsScreen(title = "Settings", onBack = {}, query = query, onQueryChange = { query = it }) {
        weaveSection(key = "notifications", title = "Notifications", topSpace = firstTop) {
            weaveGroup(
                key = "notification-rows",
                items = listOf("notifications", "quiet"),
                itemKey = { it },
            ) { row ->
                when (row) {
                    "notifications" -> WeaveListRow(
                        "Notifications",
                        subtitle = "Reminders and updates",
                        trailing = { WeaveSwitch(notifications, { notifications = it }, label = "Notifications") },
                    )
                    else -> WeaveListRow(
                        "Quiet hours",
                        subtitle = "Silence at night",
                        trailing = { WeaveSwitch(quietHours, { quietHours = it }, label = "Quiet hours") },
                    )
                }
            }
        }
    }
}
```

## Do / Don't

- Do pass `onQueryChange` to get the search field: the query itself may be empty.
- Do know what Back does: with text in the search it clears the search first, and
  only the next Back leaves the screen.
- Do keep the change immediate and undoable where you can; settings have no Save.
- Do disable rows that depend on a switch that is off, instead of hiding them.
- Do give a trailing switch a `label`: without one a screen reader meets a switch with no name.
- Don't put a trailing switch on a row that also has an `onClick`: two actions on
  one row confuse a tap.
- Don't use a settings screen as a menu: it is for state that persists.

## Whole journey

[Settings and safety](flows/SettingsSafetyFlow.md) walks settings, a theme switch,
an app lock and the about pages as one runnable flow.

## Templates

[WeaveSettingsScreen](templates/WeaveSettingsScreen.md) ·
[WeaveAboutScreen](templates/WeaveAboutScreen.md) ·
[WeaveChangelogScreen](templates/WeaveChangelogScreen.md).
Recipe: the settings screen in `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
