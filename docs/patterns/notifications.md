# Notifications

Two different things: the system notification the phone shows, and the in-app
list that shows what happened. This page is guidance for both; Weave draws the
in-app parts.

## When

- Use a system notification when the app is not on screen and something needs the person.
- Use the in-app list for things that happened while they were in the app.
- Don't notify for every change: one channel per kind, and a good default for each.
- Don't use a notification to ask a question that needs an answer now: open the app
  to a dialog instead.

## Channels and settings

Give each kind its own Android notification channel, so a person can turn one off
without turning all off:

| Channel | Importance | What goes there |
|---|---|---|
| Reminders | Default | a task or bill at its time |
| Messages | High | someone wrote to you |
| Sync | Low | an upload finished, a backup failed, a new version |

A settings screen (with `WeaveSwitch` rows) should change the same channels, not a
shadow copy of them.

## Small icon rules

- One colour only: Android draws the small icon as a mask; anything coloured
  becomes a white blob. No text, no logo, no full-colour image.
- 24 dp on the 24 × 24 grid, with the shape inside a safe area of about 2 dp.
- Take it from the theme's icon roles, which are Lucide-derived: `Weave.icons.bell`,
  `Weave.icons.mail`, `Weave.icons.check` and the rest.
- The notification's colour comes from the theme's `accent` (`Weave.colors.accent`),
  so all Weave apps look like themselves.

## Copy voice

- Say the event, not the app: "Electricity bill due today", not "Weave reminds you!".
- One line, sentence case, no exclamation mark; put the amount in it: "₹1,240 due today".
- The action text is a verb: "Mark paid", "Reply", "Snooze".
- Never put a secret (an OTP, a password) in the notification text.

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveNotificationRow` | One in-app notification: avatar or icon, unread dot, title, body, time, actions. |
| `WeaveBadgedBox` | The count on the bell icon. |
| `WeaveBadgeValue` | A dot or a count; the description is read by TalkBack. |
| `WeaveSnackbar` / `WeaveSnackbarHost` | A short in-app message with an action. |
| `WeaveBanner` | A staying notice at the top of a screen. |
| `WeaveStatusDot` | The state of a channel or a connection. |
| `WeaveSwitch` | One notification setting. |

## Sample

```kotlin
@Composable
private fun NotificationSample() {
    val now = remember { Instant.now() }
    Column {
        WeaveBadgedBox(WeaveBadgeValue.Count(3)) {
            WeaveIcon(Weave.icons.bell, "Notifications")
        }
        WeaveNotificationRow(
            title = "Priya shared the October budget",
            time = now.minusSeconds(300),
            body = "Please check the supplier invoices before Friday.",
            unread = true,
            leading = { WeaveAvatar("Priya Nair") },
            onClick = {},
            actions = {
                WeaveButton("Open", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
            },
            onDismiss = {},
        )
    }
}
```

## Do / Don't

- Do mark a notification read when it is opened, and keep it in the list until dismissed.
- Don't post from a service that will be killed; post when the event happens.
- Don't make the notification the only place the information exists: the in-app list
  and the record itself should show it too.
- Don't deep-link to a screen that needs an account without handling the signed-out
  case: open sign in, then continue.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) for the in-app list of notifications ·
[WeaveSettingsScreen](templates/WeaveSettingsScreen.md) for the channel switches.
