# Lock

The app is open again, but the person must prove it is them: a PIN, a passphrase
or a fingerprint. Unlike sign-in, this is one small screen with a keypad.

## When

- Use it when the app has private data and the person was away for a while.
- Use the passphrase mode when the PIN is too weak for what is behind it.
- Don't lock on every background moment: a lock that never rests teaches people
  to type their PIN without looking.

## Anatomy

```
┌──────────────────────────────────┐
│  Enter your PIN                  │  title
│  Unlock to see your tasks        │  subtitle
│                                  │
│          ● ● ○ ○                 │  pin dots
│                                  │
│          1     2     3           │
│          4     5     6           │  keypad
│   👆     7     8     9           │
│          0     ⌫                │
│                                  │
│  Forgot?                         │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveLockScreen` | The whole screen: title, dots or passphrase field, keypad, biometric key, error. |
| `WeavePinDots` | The dots alone, for showing how much of a PIN is entered. |
| `WeaveKeypad` | The 3 × 4 keypad, with an optional left key (fingerprint). |
| `WeavePasswordField` | The passphrase mode's field. |
| `WeaveIconButton` | A custom biometric key. |
| `WeaveButton` | "Forgot your PIN?" or a mode switch. |

## Sample

```kotlin
@Composable
private fun LockSample() {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    WeaveLockScreen(
        title = "Enter your PIN",
        subtitle = "Unlock to see your tasks",
        pinLength = 4,
        entered = pin.length,
        error = error,
        onDigit = { digit ->
            val next = pin + digit
            if (next.length == 4) {
                // The app checks the PIN and unlocks; a wrong one shakes and clears.
                if (next != "2580") error = "Wrong PIN. Try again."
                pin = ""
            } else {
                pin = next
                error = null
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        onBiometric = {},
    )
}
```

## Do / Don't

- Do own the PIN in the app: the screen is told how many dots are filled and calls
  back on each key; it never checks the PIN itself.
- Do clear the dots and show a wrong PIN as an error: the dots turn red, the row
  shakes once and a reject haptic plays (no shake under reduce motion).
- Do show the error as words too, not only red dots.
- Do clear the error as soon as typing starts again.
- Don't show the PIN digits, ever, and don't keep the PIN in saved state: a PIN in
  a Bundle can outlive the screen it was typed on.
- Don't offer a biometric key that does nothing: if the device cannot, leave
  `onBiometric` null.
- Don't submit the passphrase twice: the screen ignores a second submit within the
  double-tap time.

## Templates

[WeaveLockScreen](templates/WeaveLockScreen.md). The lock recipe in
`catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/` shows the wrong-PIN
path and the passphrase switch.
