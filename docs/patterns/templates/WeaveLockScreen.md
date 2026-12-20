# WeaveLockScreen

A lock screen: a centred title and subtitle (or error), PIN dots and `WeaveKeypad` with an optional biometric key,
or a passphrase `WeavePasswordField` with an "Unlock" button, plus an optional "Forgot?" link.

Kind: Lock · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveLockScreen(
    title: String,
    modifier: Modifier = Modifier,
    pinLength: Int = 6,
    entered: Int = 0,
    onDigit: (Char) -> Unit = {},
    onBackspace: () -> Unit = {},
    onBiometric: (() -> Unit)? = null,
    biometricIcon: ImageVector = Weave.icons.fingerprint,
    error: String? = null,
    subtitle: String? = null,
    onForgot: (() -> Unit)? = null,
    passphrase: Boolean = false,
    passphraseValue: String = "",
    onPassphraseChange: (String) -> Unit = {},
    onSubmitPassphrase: () -> Unit = {},
)
```

## PIN mode

- The app owns the PIN. The template receives `entered` and forwards digits and deletes through `onDigit` and
  `onBackspace`.
- Once `entered` reaches `pinLength` the keypad ignores further digits; delete still works.
- `error` colours the dots as danger and shakes them once through `WeavePinDots`. To show the same error twice,
  clear `error` in between. `subtitle` and `error` share one single-line slot under the title so nothing moves.
- The biometric key appears only with `onBiometric`, is named "Unlock with biometrics" and is never called by the
  template itself; the app starts its BiometricPrompt when ready.
- "Forgot?" appears only with `onForgot`.
- TalkBack hears "PIN, 3 of 6 entered" and the error once from the dots.

## Passphrase mode

`passphrase = true` shows `WeavePasswordField` (label "Passphrase") with `error` under the field, a full-width
Large (52dp) "Unlock" button that is off while `passphraseValue` is empty, and the keyboard Done action submits through
`onSubmitPassphrase`. Two quick taps or repeats of Done call it once until the double-tap time passes or
`error` arrives. The template never puts the passphrase in saved state, logs or semantics.

## Sizes and windows

On an ordinary window the content is a scrolling reading-width column centred from Medium width on. On a low window
(Compact height, such as a phone in landscape) in PIN mode the title, dots and links sit beside the keypad; keys
stay at least 48 dp and nothing is clipped at 200% text. A right-to-left layout keeps the keypad's digit order.

## Recipe

[`WeaveLockScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveLockScreenRecipe.kt)
unlocks with PIN 2580 or the passphrase "Mango@2580", shows the wrong-PIN error and switches between PIN and
passphrase.
