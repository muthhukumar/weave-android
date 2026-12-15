# Auth and entry

The first minutes: sign in, sign up, a code, a password reset. It should feel like
one flow, not four screens that happen to share a button.

## When

- Use it before the app has anything to show.
- Use a code screen when the account is proven by a one-time code.
- Don't ask for a password twice on sign in; that is for sign up.

## Anatomy

```
┌──────────────────────────────────┐
│          [ brand ]               │
│  Welcome back                    │  title for the mode
│  Sign in · Sign up               │  mode switch
├──────────────────────────────────┤
│  Email                           │
│  ┌────────────────────────────┐  │
│  │ ananya@example.in          │  │
│  └────────────────────────────┘  │
│  Password          ••••••••  👁  │
│  Forgot password?                │
│  [        Sign in        ]       │
├──────────────────────────────────┤
│  By continuing you agree to …    │  legal slot
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveAuthScreen` | The whole entry screen: mode, title, fields slot, error, submitting, providers, legal. |
| `WeaveCodeVerifyScreen` | The one-time code screen with resend and a countdown. |
| `WeavePasswordField` | Masked input with show/hide and new-password autofill. |
| `WeavePasswordStrength` | The meter under a new password. |
| `WeaveCodeField` | The cells for an OTP, with a completion callback. |
| `WeaveCountdownText` | "Resend in 0:28", then a resend button. |
| `WeaveButton` | The one main action; `loading` while the request runs. |
| `WeaveTextField` | Email, phone, name. |
| `WeaveBanner` | The wrong-password message above the fields. |

`WeaveOnboardingFlow` is being merged now: a short first-run flow of pages.
`WeaveLaunchScreen` is being merged now: the branded moment while the app starts.
`WeavePermissionScreen` is being merged now: asking for one system permission with a reason.

## Sample

```kotlin
@Composable
private fun AuthEntrySample() {
    val form = rememberWeaveFormState()
    var mode by remember { mutableStateOf(WeaveAuthMode.SignIn) }
    val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
    val password = form.field("password") { if (it.length < 8) "Use at least 8 characters" else null }
    WeaveAuthScreen(
        mode = mode,
        onModeChange = { mode = it },
        form = form,
        onSubmit = { /* send the sign-in request */ },
        title = "Welcome back",
        fields = {
            WeaveTextField(
                email.value,
                { email.value = it },
                Modifier.weaveFormField(email),
                label = "Email",
                error = email.error,
            )
            WeavePasswordField(
                password.value,
                { password.value = it },
                Modifier.weaveFormField(password),
                label = "Password",
                error = password.error,
                newPassword = mode == WeaveAuthMode.SignUp,
            )
        },
    )
}
```

## Do / Don't

- Do rely on the screen to validate: `onSubmit` runs only when every field is
  valid; put the request in it.
- Do keep the email when the mode changes: retyping it is a small tax on every mistake.
- Do say which field is wrong, not "Login failed", when you know.
- Do keep the code screen after a wrong code, with the code cleared and the error
  under the cells.
- Don't clear the password on a wrong email: clear only the field that is wrong.
- Don't block the back gesture forever: on the forgot-password and reset pages,
  Back returns to sign in, as the auth screen already does.
- Don't show the password strength on sign in: it is for a new password.

## Templates

[WeaveAuthScreen](templates/WeaveAuthScreen.md) ·
[WeaveCodeVerifyScreen](templates/WeaveCodeVerifyScreen.md) ·
[WeaveLockScreen](templates/WeaveLockScreen.md).
Recipes for the auth and code screens: `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
