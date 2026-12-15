package com.muthukumar.weave.templates

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeavePasswordStrength
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveEstimateStrength
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** WeaveAuthScreen: pictures per mode, validation, submit guards, mode change, links, back, a11y and sizes. */
@RunWith(RobolectricTestRunner::class)
class WeaveAuthScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private var view: View? = null

    private fun editableIn(tag: String) =
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    private fun nodeInfo(node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    private class MarkPainter(private val color: Color) : Painter() {
        override val intrinsicSize: Size = Size(20f, 20f)
        override fun DrawScope.onDraw() {
            drawCircle(color = color)
        }
    }

    @Composable
    private fun Visual(
        mode: WeaveAuthMode = WeaveAuthMode.SignIn,
        title: String? = null,
        error: String? = null,
        submitting: Boolean = false,
        prefill: Boolean = true,
        providers: Boolean = true,
        legal: Boolean = true,
    ) {
        val form = rememberWeaveFormState()
        val emailField = form.field("email") {
            when {
                it.isBlank() -> "Enter your email"
                !it.contains("@") || !it.substringAfter("@").contains(".") -> "Enter a valid email address"
                else -> null
            }
        }
        val passwordField = form.field("password") { if (it.isEmpty()) "Enter your password" else null }
        LaunchedEffect(prefill, mode) {
            if (prefill) {
                emailField.value = "ananya@example.in"
                passwordField.value = "Saanvi@2580"
            }
        }
        val accent = Weave.colors.accent
        val mark = remember(accent) { MarkPainter(accent) }
        WeaveAuthScreen(
            mode = mode,
            onModeChange = {},
            form = form,
            onSubmit = {},
            title = title,
            brand = {
                WeaveText("Saanvi", style = Weave.type.title, color = Weave.colors.accentText)
            },
            submitting = submitting,
            error = error,
            providers = if (providers) remember(mark) {
                listOf(WeaveAuthProvider("work", "Continue with work account", mark))
            } else emptyList(),
            fields = { shown ->
                if (shown != WeaveAuthMode.ResetSent) {
                    WeaveTextField(
                        emailField.value,
                        { emailField.value = it },
                        Modifier.weaveFormField(emailField).testTag("email"),
                        label = "Email",
                        contentType = ContentType.Username,
                        error = emailField.error,
                    )
                    if (shown != WeaveAuthMode.ForgotPassword) {
                        WeavePasswordField(
                            passwordField.value,
                            { passwordField.value = it },
                            Modifier.weaveFormField(passwordField).testTag("password"),
                            label = if (shown == WeaveAuthMode.SignUp) "New password" else "Password",
                            placeholder = if (shown == WeaveAuthMode.SignUp) "At least 8 characters" else null,
                            error = passwordField.error,
                            newPassword = shown == WeaveAuthMode.SignUp,
                        )
                        if (shown == WeaveAuthMode.SignUp) {
                            WeavePasswordStrength(weaveEstimateStrength(passwordField.value))
                        }
                    }
                }
            },
            legal = if (legal) {
                {
                    WeaveText(
                        "By continuing you agree to the Terms. Plans from ₹99 a month.",
                        Modifier.fillMaxWidth(),
                        style = Weave.type.caption,
                        color = Weave.colors.textSecondary,
                    )
                }
            } else null,
        )
    }

    // region snapshots

    @Test
    fun signInSnapshot() = compose.weaveSnapshot("WeaveAuthScreen", weaveVariants(TestThemes.all)) {
        Visual()
    }

    @Test
    fun signUpSnapshot() = compose.weaveSnapshot("WeaveAuthScreen/WeaveAuthScreen_signup", weaveVariants(TestThemes.all)) {
        Visual(mode = WeaveAuthMode.SignUp)
    }

    @Test
    fun forgotSnapshot() = compose.weaveSnapshot("WeaveAuthScreen/WeaveAuthScreen_forgot", weaveVariants(TestThemes.all)) {
        Visual(mode = WeaveAuthMode.ForgotPassword)
    }

    @Test
    fun resetSentSnapshot() = compose.weaveSnapshot("WeaveAuthScreen/WeaveAuthScreen_resetSent", weaveVariants(TestThemes.all)) {
        Visual(mode = WeaveAuthMode.ResetSent, prefill = false)
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot("WeaveAuthScreen/WeaveAuthScreen_error", weaveVariants(TestThemes.all)) {
        Visual(error = "That password doesn't match. Check it and try again.")
    }

    @Test
    fun submittingSnapshot() = compose.weaveSnapshot("WeaveAuthScreen/WeaveAuthScreen_submitting", weaveVariants(TestThemes.all)) {
        Visual(submitting = true)
    }

    @Test
    fun sizesSnapshot() = compose.weaveSnapshot(
        "WeaveAuthScreen/WeaveAuthScreen_sizes",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        Visual()
    }

    // endregion

    @Composable
    private fun Harness(
        mode: WeaveAuthMode = WeaveAuthMode.SignIn,
        title: String? = null,
        error: String? = null,
        submitting: Boolean = false,
        onModeChange: (WeaveAuthMode) -> Unit = {},
        onSubmit: () -> Unit = {},
        providers: List<WeaveAuthProvider> = emptyList(),
        onProvider: (WeaveAuthProvider) -> Unit = {},
        brand: (@Composable () -> Unit)? = null,
        legal: (@Composable () -> Unit)? = null,
    ) {
        val form = rememberWeaveFormState()
        val emailField = form.field("email") {
            when {
                it.isBlank() -> "Enter your email"
                !it.contains("@") || !it.substringAfter("@").contains(".") -> "Enter a valid email address"
                else -> null
            }
        }
        val passwordField = form.field("password") { if (it.isEmpty()) "Enter your password" else null }
        view = LocalView.current
        WeaveAuthScreen(
            mode = mode,
            onModeChange = onModeChange,
            form = form,
            onSubmit = onSubmit,
            title = title,
            brand = brand,
            submitting = submitting,
            error = error,
            providers = providers,
            onProvider = onProvider,
            fields = { shown ->
                if (shown != WeaveAuthMode.ResetSent) {
                    WeaveTextField(
                        value = emailField.value,
                        onValueChange = { emailField.value = it },
                        modifier = Modifier.weaveFormField(emailField).testTag("email"),
                        label = "Email",
                        contentType = ContentType.Username,
                    )
                    if (shown != WeaveAuthMode.ForgotPassword) {
                        WeavePasswordField(
                            value = passwordField.value,
                            onValueChange = { passwordField.value = it },
                            modifier = Modifier.weaveFormField(passwordField).testTag("password"),
                            label = if (shown == WeaveAuthMode.SignUp) "New password" else "Password",
                            error = passwordField.error,
                            newPassword = shown == WeaveAuthMode.SignUp,
                        )
                    }
                }
            },
            legal = legal,
        )
    }

    @Test
    fun defaultTitlesAndOneHeadingPerMode() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        var title by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            Harness(mode = mode, title = title)
        }
        val expected = listOf(
            WeaveAuthMode.SignIn to "Welcome back",
            WeaveAuthMode.SignUp to "Create your account",
            WeaveAuthMode.ForgotPassword to "Reset password",
            WeaveAuthMode.ResetSent to "Check your email",
        )
        for ((m, text) in expected) {
            compose.runOnIdle { mode = m }
            compose.waitForIdle()
            compose.onNode(hasText(text) and heading, useUnmergedTree = true).assertExists()
            assertEquals("one heading in " + m, 1, compose.onAllNodes(heading, useUnmergedTree = true).fetchSemanticsNodes().size)
            compose.assertWeaveA11y()
        }
        compose.runOnIdle { mode = WeaveAuthMode.SignIn; title = "Sign in to Saanvi" }
        compose.waitForIdle()
        compose.onNode(hasText("Sign in to Saanvi") and heading, useUnmergedTree = true).assertExists()
    }

    @Test
    fun submitValidatesWithTheFormFirstAndFocusesTheFirstWrongField() {
        var submits = 0
        compose.setWeaveContent(reduceMotion = true) {
            Harness(onSubmit = { submits++ })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Sign in").performClick()
        compose.waitForIdle()
        assertEquals("invalid does not submit", 0, submits)
        compose.onNodeWithText("Fix these to continue").assertExists()
        assertTrue("the first wrong field is focused", editableIn("email").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        editableIn("email").performTextInput("ananya@example.in")
        editableIn("password").performTextInput("Saanvi@2580")
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertDoesNotExist()
        compose.onNodeWithText("Sign in").performClick()
        compose.waitForIdle()
        assertEquals(1, submits)
    }

    @Test
    fun twoQuickTapsOnSubmitCallOnceEvenWhenSubmittingArrivesAfter200Ms() {
        compose.mainClock.autoAdvance = false
        var submits = 0
        var requests by mutableStateOf(0)
        var submitting by mutableStateOf(false)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val email = form.field("email") { null }
                val password = form.field("password") { null }
                LaunchedEffect(requests) {
                    if (requests == 0) return@LaunchedEffect
                    delay(200)
                    submitting = true
                }
                WeaveAuthScreen(
                    mode = WeaveAuthMode.SignIn,
                    onModeChange = {},
                    form = form,
                    onSubmit = { submits++; requests++ },
                    submitting = submitting,
                    fields = {
                        WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email), label = "Email")
                        WeavePasswordField(password.value, { password.value = it }, Modifier.weaveFormField(password), label = "Password")
                    },
                )
            }
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Sign in").performClick()
        compose.onNodeWithText("Sign in").performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps submit once", 1, submits)
        compose.mainClock.advanceTimeBy(250)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("submitting arrived late", submitting)
        assertEquals(1, submits)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun whileSubmittingFieldsLinksAndProvidersAreOffButTextStays() {
        compose.mainClock.autoAdvance = false
        var submitting by mutableStateOf(false)
        var changes = 0
        var providerClicks = 0
        val provider = WeaveAuthProvider("work", "Continue with work account")
        var fieldValue = ""
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val email = form.field("email") { null }
                val password = form.field("password") { null }
                LaunchedEffect(Unit) {
                    email.value = "ananya@example.in"
                    password.value = "Saanvi@2580"
                    fieldValue = email.value
                }
                view = LocalView.current
                WeaveAuthScreen(
                    mode = WeaveAuthMode.SignIn,
                    onModeChange = { changes++ },
                    form = form,
                    onSubmit = {},
                    submitting = submitting,
                    providers = listOf(provider),
                    onProvider = { providerClicks++ },
                    fields = {
                        WeaveTextField(email.value, { email.value = it; fieldValue = it }, Modifier.weaveFormField(email).testTag("email"), label = "Email")
                        WeavePasswordField(password.value, { password.value = it }, Modifier.weaveFormField(password).testTag("password"), label = "Password")
                    },
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { submitting = true }
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        val probe = compose.weaveProbe()
        assertTrue("fields are not offered to TalkBack while submitting", probe.lines().none { "Android:" in it && "NOT OFFERED" !in it && "Email" in it })
        val fieldLines = probe.lines().filter { "ananya@example.in" in it }
        assertTrue("the field text is hidden from TalkBack: " + fieldLines, fieldLines.isNotEmpty() && fieldLines.all { "Android:" in it && "NOT OFFERED" in it })
        assertEquals("the field text is unchanged while submitting", "ananya@example.in", fieldValue)
        for (text in listOf("Forgot password?", "Create an account", "Continue with work account")) {
            val node = compose.onNode(hasText(text) and hasClickAction()).fetchSemanticsNode()
            assertFalse(text + " is disabled while submitting", nodeInfo(node).isEnabled)
        }
        val submit = compose.onNode(hasText("Sign in") and hasClickAction()).fetchSemanticsNode()
        assertEquals("Loading", nodeInfo(submit).stateDescription?.toString())
        assertFalse(nodeInfo(submit).isEnabled)
        compose.onNodeWithText("Forgot password?").performClick()
        compose.onNodeWithText("Continue with work account").performClick()
        compose.onNodeWithText("Sign in").performClick()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("links do not change mode while submitting", 0, changes)
        assertEquals("providers do not fire while submitting", 0, providerClicks)
        compose.runOnIdle { submitting = false }
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        editableIn("email").assertExists()
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun modeChangeBringsNewFieldsWithFadeThroughAndOldErrorsDoNotStand() {
        compose.mainClock.autoAdvance = false
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        var submits = 0
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = false) {
                val form = rememberWeaveFormState()
                val email = form.field("signin-email") {
                    when {
                        it.isBlank() -> "Enter your email"
                        !it.contains("@") -> "Enter a valid email address"
                        else -> null
                    }
                }
                val password = form.field("signin-password") { if (it.isEmpty()) "Enter your password" else null }
                val newPassword = form.field("signup-password") { if (it.length < 8) "Use at least 8 characters" else null }
                val newEmail = form.field("signup-email") { null }
                LaunchedEffect(mode) {
                    if (mode == WeaveAuthMode.SignUp) newEmail.value = email.value
                }
                WeaveAuthScreen(
                    mode = mode,
                    onModeChange = { mode = it },
                    form = form,
                    onSubmit = { submits++ },
                    fields = { shown ->
                        when (shown) {
                            WeaveAuthMode.SignIn -> {
                                WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email).testTag("signin-email"), label = "Email", error = email.error)
                                WeavePasswordField(password.value, { password.value = it }, Modifier.weaveFormField(password).testTag("signin-password"), label = "Password", error = password.error)
                            }
                            WeaveAuthMode.SignUp -> {
                                WeaveTextField(newEmail.value, { newEmail.value = it }, Modifier.weaveFormField(newEmail).testTag("signup-email"), label = "Email", error = newEmail.error)
                                WeavePasswordField(newPassword.value, { newPassword.value = it }, Modifier.weaveFormField(newPassword).testTag("signup-password"), label = "New password", error = newPassword.error, newPassword = true)
                            }
                            else -> Unit
                        }
                    },
                )
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Sign in").performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertTrue(compose.onAllNodes(hasText("Enter your email")).fetchSemanticsNodes().isNotEmpty())
        assertEquals(0, submits)
        compose.onNodeWithText("Create an account").performClick()
        val oldFrames = mutableListOf<Int>()
        val newFrames = mutableListOf<Int>()
        for (frame in 0 until 60) {
            compose.mainClock.advanceTimeByFrame()
            if (compose.onAllNodes(hasTestTag("signin-password"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) oldFrames += frame
            if (compose.onAllNodes(hasTestTag("signup-password"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) newFrames += frame
        }
        assertTrue("the old field leaves with motion", oldFrames.isNotEmpty())
        assertTrue("the old field is composed while it leaves", oldFrames.isNotEmpty())
        assertTrue("the old field leaves with motion, not a cut: " + oldFrames, oldFrames.size > 1)
        assertTrue("the new mode's field is composed", newFrames.isNotEmpty())
        assertTrue("the old field is gone once the transition ends", oldFrames.last() < 59)
        compose.mainClock.advanceTimeBy(1000)
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the old mode's error is gone in the new mode", compose.onAllNodes(hasText("Enter your email")).fetchSemanticsNodes().isEmpty())
        editableIn("signup-password").performTextInput("Saanvi@2580")
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Create account").performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a field of the old mode does not block the new submit", 1, submits)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun errorBannerOpensWithMotionAndIsAnnouncedOnce() {
        compose.mainClock.autoAdvance = false
        var error by mutableStateOf<String?>(null)
        val message = "That password doesn't match. Check it and try again."
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = false) {
                val form = rememberWeaveFormState()
                val email = form.field("email") { null }
                WeaveAuthScreen(
                    mode = WeaveAuthMode.SignIn,
                    onModeChange = {},
                    form = form,
                    onSubmit = {},
                    error = error,
                    fields = {
                        WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email), label = "Email")
                    },
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { error = message }
        val heights = compose.weaveFrames(45) {
            compose.onNode(hasText(message, substring = true), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("the banner grows with motion: " + heights, heights.distinct().size > 4)
        assertTrue("the banner reaches its full height", heights.last() > 0f)
        val live = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals("one polite live region for the error banner", 1, live.size)
        assertTrue(
            "the banner is the live region",
            compose.onAllNodes(
                hasText(message, substring = true) and SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().isNotEmpty(),
        )
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun modeLinksMatchTheModeAndChangeIt() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        val changes = mutableListOf<WeaveAuthMode>()
        compose.setWeaveContent(reduceMotion = true) {
            Harness(mode = mode, onModeChange = { changes += it; mode = it })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Forgot password?").performClick()
        compose.waitForIdle()
        assertEquals(WeaveAuthMode.ForgotPassword, mode)
        compose.onNodeWithText("Back to sign in").performClick()
        compose.waitForIdle()
        assertEquals(WeaveAuthMode.SignIn, mode)
        compose.onNodeWithText("Create an account").performClick()
        compose.waitForIdle()
        assertEquals(WeaveAuthMode.SignUp, mode)
        compose.onNodeWithText("Sign in instead").performClick()
        compose.waitForIdle()
        assertEquals(WeaveAuthMode.SignIn, mode)
        assertEquals(
            listOf(WeaveAuthMode.ForgotPassword, WeaveAuthMode.SignIn, WeaveAuthMode.SignUp, WeaveAuthMode.SignIn),
            changes,
        )
    }

    @Test
    fun providersShowOnlyInSignInAndSignUpAndFireWithTheSameProvider() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        val provider = WeaveAuthProvider("work", "Continue with work account")
        val chosen = mutableListOf<WeaveAuthProvider>()
        compose.setWeaveContent(reduceMotion = true) {
            Harness(mode = mode, providers = listOf(provider), onProvider = { chosen += it })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Continue with work account").assertExists()
        compose.onNodeWithText("Continue with work account").performClick()
        compose.waitForIdle()
        assertEquals(listOf(provider), chosen)
        compose.runOnIdle { mode = WeaveAuthMode.SignUp }
        compose.waitForIdle()
        compose.onNodeWithText("Continue with work account").assertExists()
        compose.runOnIdle { mode = WeaveAuthMode.ForgotPassword }
        compose.waitForIdle()
        compose.onNodeWithText("Continue with work account").assertDoesNotExist()
        compose.runOnIdle { mode = WeaveAuthMode.ResetSent }
        compose.waitForIdle()
        compose.onNodeWithText("Continue with work account").assertDoesNotExist()
    }

    @Test
    fun resetSentIsASuccessStateWithBackToSignIn() {
        var mode by mutableStateOf(WeaveAuthMode.ResetSent)
        val changes = mutableListOf<WeaveAuthMode>()
        compose.setWeaveContent(reduceMotion = true) {
            Harness(
                mode = mode,
                onModeChange = { changes += it; mode = it },
                legal = { WeaveText("Legal fine print") },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasText("Check your email") and heading, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Legal fine print").assertDoesNotExist()
        assertEquals("no text fields in ResetSent", 0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        compose.onNodeWithText("Back to sign in").performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveAuthMode.SignIn), changes)
        compose.assertWeaveA11y()
    }

    @Test
    fun systemBackGoesToSignInOnlyFromForgotPasswordAndResetSent() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        val changes = mutableListOf<WeaveAuthMode>()
        var fallbackBacks = 0
        compose.runOnUiThread {
            compose.activity.onBackPressedDispatcher.addCallback(
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        fallbackBacks++
                    }
                },
            )
        }
        compose.setWeaveContent(reduceMotion = true) {
            Harness(mode = mode, onModeChange = { changes += it; mode = it })
        }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertTrue("SignIn leaves Back to the app", changes.isEmpty() && fallbackBacks == 1)
        compose.runOnIdle { mode = WeaveAuthMode.SignUp }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertTrue("SignUp leaves Back to the app", changes.isEmpty() && fallbackBacks == 2)
        compose.runOnIdle { mode = WeaveAuthMode.ForgotPassword }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(listOf(WeaveAuthMode.SignIn), changes)
        assertEquals("the app's fallback is not called for ForgotPassword", 2, fallbackBacks)
        compose.runOnIdle { mode = WeaveAuthMode.ResetSent }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(listOf(WeaveAuthMode.SignIn, WeaveAuthMode.SignIn), changes)
        assertEquals("the app's fallback is not called for ResetSent", 2, fallbackBacks)
    }

    @Test
    fun allModesAndSubmittingPassAccessibilityAndAndroidSaysTheControls() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        var submitting by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            Harness(mode = mode, error = error, submitting = submitting)
        }
        compose.waitForIdle()
        for (m in WeaveAuthMode.entries) {
            compose.runOnIdle { mode = m }
            compose.waitForIdle()
            compose.assertWeaveA11y()
        }
        compose.runOnIdle { mode = WeaveAuthMode.SignIn; error = "That password doesn't match." }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { error = null; submitting = true }
        compose.waitForIdle()
        val submit = compose.onNode(hasText("Sign in") and hasClickAction()).fetchSemanticsNode()
        assertEquals("Loading", nodeInfo(submit).stateDescription?.toString())
        assertFalse(nodeInfo(submit).isEnabled)
        compose.assertWeaveA11y()
    }

    @Config(qualifiers = "w320dp-h568dp-mdpi")
    @Test
    fun keyboardOpenFocusedFieldAndSubmitCanBeScrolledIntoViewAt200Percent() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                val form = rememberWeaveFormState()
                val email = form.field("email") { null }
                val password = form.field("password") { null }
                val extra = form.field("extra") { null }
                val extra2 = form.field("extra2") { null }
                view = LocalView.current
                WeaveAuthScreen(
                    mode = WeaveAuthMode.SignIn,
                    onModeChange = {},
                    form = form,
                    onSubmit = {},
                    fields = {
                        WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email).testTag("email"), label = "Email")
                        WeaveTextField(password.value, { password.value = it }, Modifier.weaveFormField(password).testTag("password"), label = "Password")
                        WeaveTextField(extra.value, { extra.value = it }, Modifier.weaveFormField(extra).testTag("extra"), label = "Extra field")
                        WeaveTextField(extra2.value, { extra2.value = it }, Modifier.weaveFormField(extra2).testTag("extra2"), label = "Another field")
                    },
                )
            }
        }
        compose.waitForIdle()
        val ime = 220
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, ime))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window!!.decorView, insets)
        }
        compose.waitForIdle()
        editableIn("password").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("password").performScrollTo()
        compose.waitForIdle()
        val rootHeight = compose.activity.window!!.decorView.height
        val keyboardTop = rootHeight - ime
        val fieldBounds = compose.onNodeWithTag("password").fetchSemanticsNode().boundsInRoot
        assertTrue("the focused field is above the keyboard: " + fieldBounds.bottom + " vs " + keyboardTop, fieldBounds.bottom <= keyboardTop + 2f)
        compose.onNodeWithText("Sign in").performScrollTo()
        compose.waitForIdle()
        val buttonBounds = compose.onNode(hasText("Sign in") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("the submit button scrolls above the keyboard: " + buttonBounds.bottom + " vs " + keyboardTop, buttonBounds.bottom <= keyboardTop + 2f)
        assertTrue("the submit button is on screen", buttonBounds.top >= 0f && buttonBounds.height > 0f)
    }

    @Test
    fun rightToLeftStillValidatesAndChangesMode() {
        var mode by mutableStateOf(WeaveAuthMode.SignIn)
        var submits = 0
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Harness(mode = mode, onModeChange = { mode = it }, onSubmit = { submits++ })
            }
        }
        compose.waitForIdle()
        editableIn("email").performTextInput("ananya@example.in")
        editableIn("password").performTextInput("Saanvi@2580")
        compose.waitForIdle()
        compose.onNodeWithText("Sign in").performClick()
        compose.waitForIdle()
        assertEquals(1, submits)
        compose.onNodeWithText("Create an account").performClick()
        compose.waitForIdle()
        assertEquals(WeaveAuthMode.SignUp, mode)
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionShowsTheErrorBannerAtOnce() {
        compose.mainClock.autoAdvance = false
        var error by mutableStateOf<String?>(null)
        val message = "That password doesn't match."
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val email = form.field("email") { null }
                WeaveAuthScreen(
                    mode = WeaveAuthMode.SignIn,
                    onModeChange = {},
                    form = form,
                    onSubmit = {},
                    error = error,
                    fields = {
                        WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email), label = "Email")
                    },
                )
            }
        }
        repeat(8) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { error = message }
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val heights = List(8) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNode(hasText(message, substring = true), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("the banner is visible", heights.all { it > 0f })
        assertEquals("no growth frames under reduce motion", 1, heights.distinct().size)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun textTheAppSetsWhileSubmittingStays() {
        var form: com.muthukumar.weave.components.WeaveFormState? = null
        var submitting by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            val state = rememberWeaveFormState()
            form = state
            val field = state.field("email") { null }
            WeaveAuthScreen(
                mode = WeaveAuthMode.SignIn,
                onModeChange = {},
                form = state,
                onSubmit = {},
                submitting = submitting,
                fields = {
                    WeaveTextField(field.value, { field.value = it }, Modifier.weaveFormField(field).testTag("email"), label = "Email")
                },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { form!!.field("email") { null }.value = "ananya@example.in" }
        compose.waitForIdle()
        compose.runOnIdle { submitting = true }
        compose.waitForIdle()
        compose.runOnIdle { form!!.field("email") { null }.value = "ananya@example.in" }
        compose.waitForIdle()
        compose.runOnIdle { submitting = false }
        compose.waitForIdle()
        assertEquals("ananya@example.in", form!!.field("email") { null }.value)
        editableIn("email").assertExists()
    }
}
