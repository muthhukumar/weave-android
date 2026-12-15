# Entry (F2)

A runnable journey: a branded launch hand-off, onboarding, a sign-up with its strength meter, a six-digit code
check, a permission explanation with fake answers, and a home screen greeting the name that was typed.

Code: [EntryFlow.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/EntryFlow.kt)
and its fake data and state in
[EntryFlowData.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/fake/EntryFlowData.kt).

## The journey

1. **Launch** — [`WeaveLaunchScreen`](../templates/WeaveLaunchScreen.md) shows the brand until `ready` is true,
   then cross-fades to the first screen. The flow's effect waits `launchDelayMillis` (a parameter) and sets it;
   the content is never composed before ready.
2. **Onboarding** — [`WeaveOnboardingFlow`](../templates/WeaveOnboardingFlow.md): Next walks the pages (one
   carries Hindi and Tamil bill lines), Skip leaves from any page including the second, and Get started finishes
   on the last. System Back steps to the page before inside the screen.
3. **Sign up** — [`WeaveAuthScreen`](../templates/WeaveAuthScreen.md) in SignUp mode: Name and Email fields
   (trimmed, blank refused), a new-password field with `WeavePasswordStrength` under it. Submitting captures the
   name and e-mail in the state and runs behind the flow's submit delay; the password never enters the state.
   Back before any code was sent steps back to onboarding; the name and e-mail are still there on return, the
   password is cleared as the screen is left. "Forgot password?" ends at "Check your email": a link never signs in.
4. **Code** — [`WeaveCodeVerifyScreen`](../templates/WeaveCodeVerifyScreen.md) for the typed e-mail: the example
   code is **246810**. A wrong code shows its error (and shakes, in the template); Resend code appears after its
   countdown (`resendCooldownMillis`, read against the state's clock) and starts a fresh one. Back here goes
   nowhere: the route has its own `BackHandler`, so not even a half-finished back swipe shows the auth screen —
   leave by the code, or by "Wrong address?", which returns to the sign-up with its typed words kept.
5. **Permission** — [`WeavePermissionScreen`](../templates/WeavePermissionScreen.md) explains bill reminders.
   No real permission is ever asked: Allow is answered by the fake walk Denied, then DeniedForever (the button
   becomes Open settings, answered Granted), and "Not now" goes on either way. Back goes nowhere here either.
6. **Home** — a `WeaveScaffold` home greeting the typed name, with the account and next bill in a
   `WeaveDetailGroup`. Home replaces the whole stack, so Back can never return to sign-up, code or onboarding.

## What to copy from here

- **State**: one `@Stable` holder (`EntryFlowState`) with plain functions (`finishOnboarding`, `requestSubmit`,
  `finishVerify`, `resendCode`, `permissionRequest`, `skipPermission`), its clock as a constructor parameter,
  and the flows' delays as parameters of the composable — tests pin the clock and pass zero delays. The saver
  keeps a running submit's or check's captured words so a rotation restarts it; the half-typed
  code isn't saved. The password is only in the form, which saves its text with the screen, so the flow empties it as
  soon as the code is accepted or the screen is left.
- **Back**: before a code is sent, Back steps back one screen and typed words (never the password) survive the
  round trip. From the code-sent point on, the routes that must not go back carry their own `BackHandler` —
  copy that line with them, because it is also what stops a half-finished swipe previewing the screen behind.
  Signing in replaces the stack with the one home root.
- **Fake answers**: put the platform asks behind two plain functions in the holder (`permissionRequest`,
  `permissionOpenSettings`) and walk a believable sequence of answers in the example. The screens never change.
- **Tests**: walk the journey by the words on screen, `assertWeaveA11y()` on every screen, step the clock
  through resends, and prove the password's absence and the swipe's blindness after the code is sent, not just
  the happy path. See the flow's test for the pattern.