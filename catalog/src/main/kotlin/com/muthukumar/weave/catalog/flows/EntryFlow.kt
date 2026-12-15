package com.muthukumar.weave.catalog.flows

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeavePasswordStrength
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveEstimateStrength
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.catalog.flows.fake.EntryFlowState
import com.muthukumar.weave.catalog.flows.fake.EntryRoute
import com.muthukumar.weave.catalog.flows.fake.entryEmailError
import com.muthukumar.weave.catalog.flows.fake.entryNameError
import com.muthukumar.weave.catalog.flows.fake.entryPasswordError
import com.muthukumar.weave.catalog.flows.fake.entryPasswordHints
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.templates.WeaveAuthScreen
import com.muthukumar.weave.templates.WeaveCodeVerifyScreen
import com.muthukumar.weave.templates.WeaveLaunchScreen
import com.muthukumar.weave.templates.WeaveOnboardingFlow
import com.muthukumar.weave.templates.WeaveOnboardingStep
import com.muthukumar.weave.templates.WeavePermissionScreen
import com.muthukumar.weave.templates.WeavePermissionState
import com.muthukumar.weave.weaveHeading
import java.time.Instant
import kotlinx.coroutines.delay

/** The entry flow's state, kept across rotation and process death by its saver (a running submit or check starts again). */
@Composable
internal fun rememberEntryFlowState(now: () -> Instant = { Instant.now() }): EntryFlowState =
    rememberSaveable(saver = EntryFlowState.saver(now)) { EntryFlowState(now) }

/**
 * Example flow F2, entry: a [WeaveLaunchScreen] brand until the first data is ready, then [WeaveOnboardingFlow],
 * a [WeaveAuthScreen] sign-up with its strength meter, a [WeaveCodeVerifyScreen] (246810 in this example; a wrong
 * code shows its error, and Resend works after its countdown), a [WeavePermissionScreen] whose fake answers are
 * denied, then denied forever ("Not now" goes on), and at last a home screen greeting the name that was typed.
 * The real notification permission is never asked for.
 *
 * All state lives in one [EntryFlowState]; the screens are a stack in [WeaveScreens]. Before a code is sent,
 * Back steps back to the screen before and the typed name and e-mail are still there (the password is cleared as
 * the auth screen is left). Once a code is sent, Back goes nowhere — the route's own BackHandler also stops a
 * half-finished back swipe from showing the screen behind — and once signed in, home is the only root, so Back
 * can never return. Copy this file and
 * [com.muthukumar.weave.catalog.flows.fake.EntryFlowData] into an app, replace the fake clocks, delays and
 * permission answers with real ones behind the same plain functions, and keep the stack.
 *
 * Time is a parameter: [EntryFlowState]'s clock answers the resend countdown, and the launch, submit and verify
 * delays below say how long each fake wait runs; tests pass zero and pin the clock. Nothing here touches a
 * network, a permission or the device storage.
 *
 * @param modifier applied to the outer screen.
 * @param state the flow's state; the default is remembered and saved.
 * @param launchDelayMillis how long the brand shows before the first screen; tests pass zero or a long time.
 * @param submitDelayMillis how long a sign-up submit runs; tests pass zero.
 * @param verifyDelayMillis how long a code check runs; tests pass zero.
 * @param resendCooldownMillis how long Resend code waits; tests pass zero or step the state's clock forwards.
 */
@Composable
internal fun EntryFlow(
    modifier: Modifier = Modifier,
    state: EntryFlowState = rememberEntryFlowState(),
    launchDelayMillis: Long = 1_200L,
    submitDelayMillis: Long = 800L,
    verifyDelayMillis: Long = 600L,
    resendCooldownMillis: Long = 30_000L,
) {
    // The auth form lives at the flow's root, so leaving the auth screen can clear the password field itself:
    // stepping back keeps the name and e-mail (in the state) and never the password typed.
    val authForm = rememberWeaveFormState()
    val nameField = authForm.field("name") { entryNameError(it) }
    val emailField = authForm.field("email") { entryEmailError(it) }
    val signInPasswordField = authForm.field("signin-password") { if (it.isEmpty()) "Enter your password" else null }
    val signUpPasswordField = authForm.field("signup-password") { entryPasswordError(it) }

    // Empties the form (its errors too) and puts back what may stay. The form saves its text with the screen, so a
    // password must not stay in it longer than it is needed.
    val forgetPasswords = {
        authForm.reset()
        nameField.value = state.name
        emailField.value = state.email
    }
    LaunchedEffect(state.current) {
        if (state.current == EntryRoute.Permission || state.current == EntryRoute.Home) forgetPasswords()
    }

    LaunchedEffect(state.launchReady) {
        if (!state.launchReady) {
            delay(launchDelayMillis)
            state.launchReady = true
        }
    }
    // A finger or a rotation interrupts a submit or a check: the effect is cancelled and starts again from the
    // words the state captured, so neither waits forever on a screen nobody is looking at.
    LaunchedEffect(state.submitting) {
        if (state.submitting) {
            delay(submitDelayMillis)
            state.finishSubmit(resendCooldownMillis)
        }
    }
    LaunchedEffect(state.verifying) {
        if (state.verifying) {
            delay(verifyDelayMillis)
            state.finishVerify()
        }
    }
    LaunchedEffect(state.permissionState) {
        if (state.permissionState == WeavePermissionState.Granted) state.enterHome()
    }
    // A restored name or e-mail (a new process kept the words but not the form) goes back into its field once.
    LaunchedEffect(state.name, state.email) {
        if (nameField.value.isBlank() && state.name.isNotBlank()) nameField.value = state.name
        if (emailField.value.isBlank() && state.email.isNotBlank()) emailField.value = state.email
    }

    WeaveLaunchScreen(
        ready = state.launchReady,
        modifier = modifier,
        brand = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
            ) {
                WeaveSurface(
                    Modifier.size(Weave.size.avatarXl),
                    shape = Weave.shapes.control,
                    ground = Weave.colors.accentSubtle,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveIcon(Weave.icons.wallet, contentDescription = null, tint = Weave.colors.accent, size = Weave.size.iconXl)
                }
                WeaveText("Seva", style = Weave.type.display)
                WeaveText(
                    "Household bills, without the slips of paper",
                    style = Weave.type.body,
                    color = Weave.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        },
        content = {
            WeaveScreens(
                stack = state.stack,
                modifier = Modifier.fillMaxSize(),
                // Past the code-sent point (and once signed in) a back swipe must not preview the screen behind:
                // those routes carry their own BackHandler below, registered after this stack's.
                onBack = {
                    if (state.goBack()) forgetPasswords()
                },
            ) { route ->
                when (route) {
                    EntryRoute.Onboarding -> WeaveOnboardingFlow(
                        steps = entryOnboardingSteps(),
                        onFinish = { state.finishOnboarding() },
                    )
                    EntryRoute.Auth -> WeaveAuthScreen(
                        mode = state.authMode,
                        onModeChange = { state.authMode = it },
                        form = authForm,
                        onSubmit = { state.requestSubmit(nameField.value, emailField.value) },
                        submitting = state.submitting,
                        brand = {
                            WeaveText("Seva", style = Weave.type.title, color = Weave.colors.accentText)
                        },
                        legal = {
                            WeaveText(
                                text = "By continuing you agree to the Terms and Privacy Policy. Help: 98765 43210.",
                                modifier = Modifier.fillMaxWidth(),
                                style = Weave.type.caption,
                                color = Weave.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        },
                        fields = { shownMode ->
                            when (shownMode) {
                                WeaveAuthMode.SignUp -> {
                                    WeaveTextField(
                                        value = nameField.value,
                                        onValueChange = { nameField.value = it; state.name = it },
                                        modifier = Modifier.weaveFormField(nameField).testTag("entry-name"),
                                        label = "Name",
                                        placeholder = "Your name",
                                        error = nameField.error,
                                        contentType = ContentType.PersonFullName,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    )
                                    WeaveTextField(
                                        value = emailField.value,
                                        onValueChange = { emailField.value = it; state.email = it.trim() },
                                        modifier = Modifier.weaveFormField(emailField).testTag("entry-email"),
                                        label = "Email",
                                        placeholder = "you@example.in",
                                        contentType = ContentType.Username,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                        error = emailField.error,
                                    )
                                    WeavePasswordField(
                                        value = signUpPasswordField.value,
                                        onValueChange = { signUpPasswordField.value = it },
                                        modifier = Modifier.weaveFormField(signUpPasswordField).testTag("entry-password"),
                                        label = "New password",
                                        placeholder = "At least 8 characters",
                                        error = signUpPasswordField.error,
                                        newPassword = true,
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (!state.submitting && authForm.validateAll()) {
                                                state.requestSubmit(nameField.value, emailField.value)
                                            }
                                        }),
                                    )
                                    WeavePasswordStrength(
                                        strength = weaveEstimateStrength(signUpPasswordField.value),
                                        hints = entryPasswordHints(signUpPasswordField.value),
                                    )
                                }
                                WeaveAuthMode.SignIn -> {
                                    WeaveTextField(
                                        value = emailField.value,
                                        onValueChange = { emailField.value = it; state.email = it.trim() },
                                        modifier = Modifier.weaveFormField(emailField).testTag("entry-email"),
                                        label = "Email",
                                        placeholder = "you@example.in",
                                        contentType = ContentType.Username,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                        error = emailField.error,
                                    )
                                    WeavePasswordField(
                                        value = signInPasswordField.value,
                                        onValueChange = { signInPasswordField.value = it },
                                        modifier = Modifier.weaveFormField(signInPasswordField).testTag("entry-password"),
                                        label = "Password",
                                        error = signInPasswordField.error,
                                        newPassword = false,
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (!state.submitting && authForm.validateAll()) {
                                                state.requestSubmit(nameField.value, emailField.value)
                                            }
                                        }),
                                    )
                                }
                                WeaveAuthMode.ForgotPassword -> {
                                    WeaveTextField(
                                        value = emailField.value,
                                        onValueChange = { emailField.value = it; state.email = it.trim() },
                                        modifier = Modifier.weaveFormField(emailField).testTag("entry-email"),
                                        label = "Email",
                                        placeholder = "you@example.in",
                                        contentType = ContentType.Username,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (!state.submitting && authForm.validateAll()) {
                                                state.requestSubmit(nameField.value, emailField.value)
                                            }
                                        }),
                                        error = emailField.error,
                                    )
                                }
                                WeaveAuthMode.ResetSent -> Unit
                            }
                        },
                    )
                    EntryRoute.Code -> {
                        // Takes Back before the stack does: a half-finished swipe must not show the auth screen.
                        BackHandler(enabled = state.current == EntryRoute.Code) { }
                        WeaveCodeVerifyScreen(
                            destination = state.email,
                            code = state.code,
                            onCodeChange = state::onCodeChange,
                            onVerify = state::requestVerify,
                            onResend = { state.resendCode(resendCooldownMillis) },
                            resendAvailableAt = state.resendAvailableAt,
                            verifying = state.verifying,
                            error = state.codeError,
                            onBack = null,
                            onChangeDestination = {
                                forgetPasswords()
                                state.wrongAddress()
                            },
                        )
                    }
                    EntryRoute.Permission -> {
                        // The code has already been sent and accepted: Back nowhere, swipe previews nothing.
                        BackHandler(enabled = state.current == EntryRoute.Permission) { }
                        WeavePermissionScreen(
                            title = "Reminders for your bills",
                            message = "Allow Seva to remind you before Electricity bill ₹1,240 and Rent ₹18,500 are due.",
                            state = state.permissionState,
                            onRequest = { state.permissionRequest() },
                            onOpenSettings = { state.permissionOpenSettings() },
                            onSkip = { state.skipPermission() },
                            icon = Weave.icons.bell,
                            bullets = listOf(
                                WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                                WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
                                WeaveBullet(Weave.icons.wallet, "Budget alerts before you overspend"),
                            ),
                        )
                    }
                    EntryRoute.Home -> EntryHome(state)
                }
            }
        },
    )
}

@Composable
private fun EntryHome(state: EntryFlowState) {
    val name = state.name.trim()
    WeaveScaffold(topBar = { WeaveTopBar("Home") }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space6),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
        ) {
            WeaveText(if (name.isEmpty()) "Welcome" else "Welcome, $name", style = Weave.type.headline, modifier = Modifier.weaveHeading())
            WeaveText(
                "You are signed in. Electricity bill ₹1,240 is due on 28 Dec.",
                style = Weave.type.body,
                color = Weave.colors.textSecondary,
            )
            WeaveDetailGroup {
                if (name.isNotEmpty()) row("Name", name)
                row("Account", state.email.ifBlank { "you@example.in" })
                row("Next bill", "Electricity bill ₹1,240 · 28 Dec")
            }
        }
    }
}

@Composable
private fun EntryIllustration(icon: ImageVector) {
    WeaveSurface(
        Modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.accentSubtle,
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.padding(Weave.space.space6)) {
            WeaveIcon(icon, contentDescription = null, tint = Weave.colors.accent, size = Weave.size.iconXl)
        }
    }
}

/** The three onboarding pages: what the app does, with a line in Hindi and one in Tamil. */
@Composable
private fun entryOnboardingSteps(): List<WeaveOnboardingStep> =
    listOf(
        WeaveOnboardingStep(
            title = "Know where every rupee goes",
            message = "Track your household budget in one place, from sabzi to school fees.",
            illustration = { EntryIllustration(Weave.icons.wallet) },
            bullets = listOf(
                WeaveBullet(Weave.icons.receipt, "Add a bill in seconds"),
                WeaveBullet(Weave.icons.wallet, "See ₹18,500 left for the month"),
                WeaveBullet(Weave.icons.users, "Share the budget with family"),
            ),
        ),
        WeaveOnboardingStep(
            title = "Plan the month together",
            message = "Set limits for groceries, rent and savings before the month begins.",
            illustration = { EntryIllustration(Weave.icons.chartPie) },
            bullets = listOf(
                WeaveBullet(Weave.icons.chartPie, "Budgets for each category"),
                WeaveBullet(Weave.icons.receipt, "दवाई और बिजली बिल का हिसाब"),
                WeaveBullet(Weave.icons.receipt, "மின்சாரக் கட்டணம் ₹1,240"),
            ),
        ),
        WeaveOnboardingStep(
            title = "Never miss a due date",
            message = "Get a nudge before rent, electricity and EMIs are due.",
            illustration = { EntryIllustration(Weave.icons.bell) },
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Reminders two days before"),
                WeaveBullet(Weave.icons.calendar, "EMI and bill dates in one list"),
                WeaveBullet(Weave.icons.clock, "At the time of day you choose"),
            ),
        ),
    )
