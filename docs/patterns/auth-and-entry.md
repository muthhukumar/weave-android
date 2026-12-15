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
├──────────────────────────────────┤
│  Email                           │
│  ┌────────────────────────────┐  │
│  │ ananya@example.in          │  │
│  └────────────────────────────┘  │
│  Password          ••••••••  👁  │
│  Forgot password?                │
│  [        Sign in        ]       │
│        Create an account         │  link to the other mode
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
| `WeaveLaunchScreen` | The branded moment while the app starts, then the first screen. |
| `WeaveOnboardingFlow` | A short first-run walkthrough, one page at a time. |
| `WeavePermissionScreen` | Asking for one system permission with a reason. |

## Sample

```kotlin
@Composable
private fun AuthEntrySample() {
    val form = rememberWeaveFormState()
    var mode by remember { mutableStateOf(WeaveAuthMode.SignIn) }
    val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
    val password = form.field("password") {
        when {
            it.isEmpty() -> "Enter your password"
            mode == WeaveAuthMode.SignUp && it.length < 8 -> "Use at least 8 characters"
            else -> null
        }
    }
    WeaveAuthScreen(
        mode = mode,
        onModeChange = { mode = it },
        form = form,
        onSubmit = {
            // Send the request for this mode here. A reset link ends on its own page and never signs anybody in.
            if (mode == WeaveAuthMode.ForgotPassword) mode = WeaveAuthMode.ResetSent
        },
        fields = { shown ->
            WeaveTextField(
                email.value,
                { email.value = it },
                Modifier.weaveFormField(email),
                label = "Email",
                error = email.error,
            )
            // A forgotten password needs only the e-mail.
            if (shown != WeaveAuthMode.ForgotPassword) {
                WeavePasswordField(
                    password.value,
                    { password.value = it },
                    Modifier.weaveFormField(password),
                    label = "Password",
                    error = password.error,
                    newPassword = shown == WeaveAuthMode.SignUp,
                )
            }
        },
    )
}
```

### Launch

```kotlin
@Composable
private fun LaunchSample() {
    WeaveLaunchScreen(
        ready = false, // true once the app has loaded what its first screen needs
        brand = { WeaveText("Seva", style = Weave.type.display) },
        content = { WeaveText("Home") },
    )
}
```

### Onboarding

```kotlin
@Composable
private fun OnboardingSample() {
    WeaveOnboardingFlow(
        steps = listOf(
            WeaveOnboardingStep(
                title = "Track every rupee",
                bullets = listOf(WeaveBullet(Weave.icons.receipt, "Add a bill in seconds")),
                message = "See where your money goes each month.",
            ),
            WeaveOnboardingStep(
                title = "Plan your month",
                bullets = listOf(WeaveBullet(Weave.icons.chartPie, "Set a budget for groceries")),
            ),
        ),
        onFinish = {},
    )
}
```

### Permission

```kotlin
@Composable
private fun PermissionSample() {
    WeavePermissionScreen(
        title = "Stay on top of your bills",
        message = "Allow Seva to send reminders for bills like ₹1,240 due Friday.",
        state = WeavePermissionState.NotAsked,
        onRequest = {},
        onOpenSettings = {},
        onSkip = {},
        bullets = listOf(WeaveBullet(Weave.icons.bell, "Due-date reminders")),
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

## Whole journey

[Entry](flows/EntryFlow.md) walks launch, onboarding, sign-up, a wrong and a right code and a
permission as one runnable flow.

## Templates

[WeaveAuthScreen](templates/WeaveAuthScreen.md) ·
[WeaveCodeVerifyScreen](templates/WeaveCodeVerifyScreen.md) ·
[WeaveLaunchScreen](templates/WeaveLaunchScreen.md) ·
[WeaveOnboardingFlow](templates/WeaveOnboardingFlow.md) ·
[WeavePermissionScreen](templates/WeavePermissionScreen.md) ·
[WeaveLockScreen](templates/WeaveLockScreen.md).
Recipes for the auth and code screens: `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/`.
