# WeaveAuthScreen

A full-screen sign-in, sign-up, forgot-password or reset-sent screen: an optional brand slot, a title for the mode,
an error banner, the app's fields inside a `WeaveForm`, a primary submit button, optional password-free providers,
the mode links and optional legal text. Use it instead of wiring the fields, form and links by hand.

Kind: Auth · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveAuthScreen(
    mode: WeaveAuthMode,
    onModeChange: (WeaveAuthMode) -> Unit,
    form: WeaveFormState,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    brand: (@Composable () -> Unit)? = null,
    submitting: Boolean = false,
    error: String? = null,
    providers: List<WeaveAuthProvider> = emptyList(),
    onProvider: (WeaveAuthProvider) -> Unit = {},
    fields: @Composable ColumnScope.(WeaveAuthMode) -> Unit,
    legal: (@Composable () -> Unit)? = null,
)
```

## Anatomy

- **Column** — a scrolling reading-width column centred from Medium width on, above the safe drawing insets.
- **Brand and title** — the optional `brand` slot above the mode's heading, then the mode title.
- **Error banner** — a danger `WeaveBanner` above the fields, opened with `WeaveVisible` and announced once as a
  polite live region. The app clears `error`; the template never hides it on its own.
- **Fields** — the app builds each field with `form.field(key) { … }` and `Modifier.weaveFormField(field)`.
  The recipe shows autofill: `ContentType.Username` for the e-mail, `WeavePasswordField(newPassword = false)` for
  the current password in SignIn, `newPassword = true` and `WeavePasswordStrength` in SignUp.
- **Submit** — a full-width Large (52dp) primary `WeaveButton` that validates with `form.validateAll()` before
  calling `onSubmit`. A failed validation opens the error summary and focuses the first wrong field.
- **Providers** — plain full-width Secondary buttons at the Large control height (`controlLg`) with `bodyStrong`
  labels and `iconMd` marks, drawn untinted, in SignIn and SignUp only. No trademarks or logos belong in the
  template or the catalog.
- **Links** — a wrapping row of text buttons: SignIn has "Forgot password?" and "Create an account", SignUp has
  "Sign in instead", ForgotPassword has "Back to sign in".
- **ResetSent** — `WeaveSuccessState(celebrate = false)` with "Back to sign in" and no fields, providers or legal.

## Submitting

The first tap locks the button for the system double-tap time so two quick taps call `onSubmit` once, and taps
while `submitting` are ignored. While `submitting` is true the button loads, fields, links and providers are
disabled but keep their text, and the text the app sets meanwhile stays as set. A caller that sets `submitting`
late or never is still protected by the short tap lock.

## Changing mode

The new mode's fields come with `fadeThrough`; the outgoing mode leaves first. The template does not keep field
text between modes (the app keeps the e-mail), and `WeaveFormState` forgets a field that left, so its old error
does not stand and it no longer blocks the next submit. System Back is handled only in ForgotPassword and ResetSent,
where it returns to SignIn.

## Recipe

[`WeaveAuthScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveAuthScreenRecipe.kt)
shows all four modes with a fake delay, the Indian sample account, a wrong password, password strength, a provider
button, ₹99 legal text and a "98765 43210" phone emphasis.
