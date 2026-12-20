# WeaveCodeVerifyScreen

A one-time code verification screen: a heading, the destination the code was sent to, a `WeaveCodeField`, a
"Verify" button, a resend countdown and an optional "Wrong address?" link.

Kind: Auth · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveCodeVerifyScreen(
    destination: String,
    code: String,
    onCodeChange: (String) -> Unit,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    resendAvailableAt: Instant,
    modifier: Modifier = Modifier,
    length: Int = 6,
    verifying: Boolean = false,
    error: String? = null,
    onBack: (() -> Unit)? = null,
    onChangeDestination: (() -> Unit)? = null,
)
```

## Anatomy

- **Back** — an optional icon button, shown only when `onBack` is given.
- **Heading and destination** — one heading, then a sentence stating what was sent where. `destination` stays
  whole and wraps when it is long.
- **Code field** — `WeaveCodeField` owns the cells, the error text and the shake. The screen opens with focus in
  the field and the soft keyboard up.
- **Verify** — a full-width Large (52dp) primary `WeaveButton`, disabled until the code is full and loading while
  `verifying`.
- **Resend** — `WeaveCountdownText` while `resendAvailableAt` is in the future; "Resend code" at once when it is
  in the past.
- **Wrong address?** — a text button shown only when `onChangeDestination` is given.

## Rules

- `onVerify` runs once when the code becomes full (from `WeaveCodeField.onComplete`) and from the button. Two
  quick taps or a completed code while `verifying` never make a second call.
- While `verifying` is true the field is disabled and the button loads. When `error` arrives after a failed
  check, focus returns to the code field so the person can type again; a new full code is verified without a tap.
- Two quick taps on "Resend code" call `onResend` once; the lock lasts the system double-tap time.
- The screen scrolls in a reading-width column centred from Medium width on; the field and Verify scroll clear of
  the keyboard and system bars. A right-to-left layout keeps the cells' digit order.

## Recipe

[`WeaveCodeVerifyScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveCodeVerifyScreenRecipe.kt)
sends a code to "98765 43210", accepts "123456" and shows a fake delay, a wrong-code error, resend cooldown and the
change-destination link.
