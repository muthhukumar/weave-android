package com.muthukumar.weave.catalog.flows

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.TestThemes
import com.muthukumar.weave.catalog.flows.fake.EntryFlowState
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.templates.WeavePermissionState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F2 Entry: the whole journey by the words on screen, plus its pictures and wrong turns. */
@RunWith(RobolectricTestRunner::class)
class EntryFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val noon: Instant = Instant.parse("2026-12-15T12:00:00Z")

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** Half a back swipe, finger still down: whatever the handler previews is what is on screen now. */
    private fun halfBackSwipe() {
        val back = compose.activity.onBackPressedDispatcher
        compose.mainClock.autoAdvance = false
        fun event(progress: Float) = BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)
        compose.runOnUiThread { back.dispatchOnBackStarted(event(0f)) }
        compose.weaveFrames(3) { }
        compose.runOnUiThread { back.dispatchOnBackProgressed(event(0.5f)) }
        compose.weaveFrames(5) { }
        compose.mainClock.autoAdvance = true
    }

    /** Waits (in real time, like the countdown itself) for a text to appear. */
    private fun waitForText(text: String) {
        var waitedMillis = 0
        while (waitedMillis < 6_000) {
            try {
                compose.onNodeWithText(text).assertExists()
                return
            } catch (_: AssertionError) {
                Thread.sleep(100)
                waitedMillis += 100
                compose.mainClock.advanceTimeBy(200)
                compose.waitForIdle()
            }
        }
        compose.onNodeWithText(text).assertExists()
    }

    private fun atCodeScreen(resendCooldownMillis: Long = 30_000L): EntryFlowState {
        return EntryFlowState { noon }.apply {
            launchReady = true
            finishOnboarding()
            requestSubmit("Ananya Iyer", "ananya@example.in")
            finishSubmit(resendCooldownMillis)
        }
    }

    private fun nameField() = compose.onAllNodes(hasSetTextAction())[0]
    private fun emailField() = compose.onAllNodes(hasSetTextAction())[1]
    private fun passwordField() = compose.onAllNodes(hasSetTextAction())[2]

    private fun typeSignUp(name: String, email: String, password: String) {
        nameField().performTextInput(name)
        emailField().performTextInput(email)
        passwordField().performTextInput(password)
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        EntryFlow(launchDelayMillis = 60_000)
    }

    @Test
    fun theWholeJourneyLaunchOnboardingSignUpCodePermissionHome() {
        // The code screen's countdown reads the real clock, so this journey runs on it and waits it out.
        val state = EntryFlowState()
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(
                state = state,
                launchDelayMillis = 60_000,
                submitDelayMillis = 0,
                verifyDelayMillis = 0,
                resendCooldownMillis = 2_000,
            )
        }
        compose.waitForIdle()
        // The brand shows until ready; the first real screen is not composed behind it.
        compose.onNodeWithText("Seva").assertExists()
        compose.onNodeWithText("Know where every rupee goes").assertDoesNotExist()
        compose.assertWeaveA11y()
        compose.runOnUiThread { state.launchReady = true }
        compose.waitForIdle()
        compose.onNodeWithText("Know where every rupee goes").assertExists()
        compose.assertWeaveA11y()

        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Plan the month together").assertExists()
        compose.onNode(hasText("दवाई और बिजली बिल का हिसाब", substring = true)).assertExists()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Never miss a due date").assertExists()
        compose.onNodeWithText("Get started").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Create your account").assertExists()
        compose.assertWeaveA11y()

        // Pasted surrounding spaces never fail a good name or address; the meter answers the password.
        typeSignUp("  Ananya Iyer  ", "  ananya@example.in  ", "Saanvi@2580")
        compose.assertWeaveA11y()
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        compose.assertWeaveA11y()

        // A wrong code shows its error; Resend waits out its countdown, twice.
        compose.onNode(hasSetTextAction()).performTextInput("111111")
        compose.waitForIdle()
        compose.onNode(hasText("That code doesn't match", substring = true)).assertExists()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Resend code").assertDoesNotExist()
        waitForText("Resend code")
        compose.onNodeWithText("Resend code").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Resend code").assertDoesNotExist()
        waitForText("Resend code")
        compose.onNodeWithText("Resend code").performClick()
        compose.waitForIdle()
        waitForText("Resend code")

        // The right code opens the permission screen.
        compose.onNode(hasSetTextAction()).performTextInput("246810")
        compose.waitForIdle()
        compose.onNodeWithText("Reminders for your bills").assertExists()
        compose.assertWeaveA11y()

        // Denied, then denied forever, then Not now goes on to a home with the typed name.
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        assertEquals(WeavePermissionState.Denied, state.permissionState)
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        assertEquals(WeavePermissionState.DeniedForever, state.permissionState)
        compose.onNodeWithText("Open settings").assertExists()
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Welcome, Ananya Iyer").assertExists()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun skipOnTheSecondOnboardingPageGoesToSignUp() {
        val state = EntryFlowState { noon }.apply { launchReady = true }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Plan the month together").assertExists()
        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Create your account").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun backBeforeTheCodeKeepsTypedWordsButNotThePassword() {
        val state = EntryFlowState { noon }.apply { launchReady = true; finishOnboarding() }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
        }
        compose.waitForIdle()
        typeSignUp("Ananya Iyer", "ananya@example.in", "Saanvi@2580")
        pressBack()
        compose.waitForIdle()
        compose.onNodeWithText("Know where every rupee goes").assertExists()
        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()
        nameField().assert(hasText("Ananya Iyer", substring = true))
        emailField().assert(hasText("ananya@example.in", substring = true))
        val passwordText = passwordField().fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        assertTrue("the password was left behind, found: '$passwordText'", passwordText.isBlank())
    }

    @Test
    fun backOnCodeAndPermissionScreensGoesNowhereAndPreviewsNothing() {
        val state = atCodeScreen()
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        pressBack()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        halfBackSwipe()
        compose.onNodeWithText("Create your account").assertDoesNotExist()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextInput("246810")
        compose.waitForIdle()
        compose.onNodeWithText("Reminders for your bills").assertExists()
        pressBack()
        compose.onNodeWithText("Reminders for your bills").assertExists()
        halfBackSwipe()
        compose.onNodeWithText("Create your account").assertDoesNotExist()
        compose.onNodeWithText("Reminders for your bills").assertExists()
        compose.waitForIdle()
    }

    @Test
    fun twoQuickTapsOnSignUpAndOnVerifyActOnce() {
        val state = EntryFlowState { noon }.apply { launchReady = true; finishOnboarding() }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 60_000, verifyDelayMillis = 60_000)
        }
        compose.waitForIdle()
        typeSignUp("Ananya Iyer", "ananya@example.in", "Saanvi@2580")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Create account").performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeByFrame()
        assertTrue(state.submitting)
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(61_000)
        compose.waitForIdle()
        // The one submit landed on the code screen exactly once.
        assertEquals(3, state.stack.size)
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        // Let the auth screen finish leaving, until the code field is the only text field left.
        var settleFrames = 0
        while (compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size > 1 && settleFrames < 40) {
            compose.mainClock.advanceTimeByFrame()
            settleFrames++
        }
        compose.waitForIdle()

        // A second check asked for while one runs does nothing, however it arrives.
        compose.onNode(hasSetTextAction()).performTextInput("246810")
        compose.waitForIdle()
        assertTrue(state.verifying)
        state.requestVerify("246810")
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(61_000)
        compose.waitForIdle()
        assertEquals(WeavePermissionState.NotAsked, state.permissionState)
        compose.onNodeWithText("Reminders for your bills").assertExists()
        assertEquals(1, state.stack.count { it.name == "Permission" })
    }

    @Test
    fun badInputBlankNameBadEmailShortPasswordAndSpacedCode() {
        val state = EntryFlowState { noon }.apply { launchReady = true; finishOnboarding() }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(
                state = state,
                launchDelayMillis = 0,
                submitDelayMillis = 0,
                verifyDelayMillis = 0,
                resendCooldownMillis = 0,
            )
        }
        compose.waitForIdle()
        typeSignUp("   ", "ananya@", "abc")
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Enter your name").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Enter a valid email address").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Use at least 8 characters").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Create your account").assertExists()
        compose.assertWeaveA11y()

        // Fixed with a long Tamil name pasted whole and a spaced address.
        nameField().performTextReplacement("அனன்யா ஐயர் அனன்யா ஐயர் அனன்யா ஐயர்")
        emailField().performTextReplacement("  ananya@example.in ")
        passwordField().performTextReplacement("Saanvi@2580")
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()

        // A code pasted with spaces between its digits is cleaned by the holder itself, then opens from the field.
        state.onCodeChange("24 68 10")
        assertEquals("246810", state.code)
        state.onCodeChange("")
        compose.onNode(hasSetTextAction()).performTextReplacement("24 68 10")
        compose.waitForIdle()
        compose.onNodeWithText("Reminders for your bills").assertExists()
    }

    @Test
    fun openSettingsGrantedGoesHomeAndBackNeverReturns() {
        val state = atCodeScreen().apply {
            name = "Ananya Iyer"
            requestVerify("246810")
            finishVerify()
            permissionRequest()
            permissionRequest()
        }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Open settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Welcome, Ananya Iyer").assertExists()
        assertEquals(1, state.stack.size)
        halfBackSwipe()
        compose.onNodeWithText("Create your account").assertDoesNotExist()
        compose.onNodeWithText("Know where every rupee goes").assertDoesNotExist()
        compose.onNodeWithText("Welcome, Ananya Iyer").assertExists()
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun rotationKeepsTypedWordsCodeScreenAndPermissionAnswer() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default) {
                EntryFlow(launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()
        typeSignUp("Ananya Iyer", "ananya@example.in", "Saanvi@2580")
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        nameField().assert(hasText("Ananya Iyer", substring = true))
        emailField().assert(hasText("ananya@example.in", substring = true))
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNode(hasText("ananya@example.in", substring = true)).assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("246810")
        compose.waitForIdle()
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Reminders for your bills").assertExists()
        // Denied still stands: Allow is offered again (the state is checked in the journey test).
        compose.onNodeWithText("Allow").assertExists()
    }

    @Test
    fun launchScreenInEveryTheme() = compose.weaveSnapshot(
        "EntryFlow",
        weaveVariants(TestThemes.all),
    ) { EntryAtLaunch() }

    @Test
    fun launchScreenOnATablet() = compose.weaveSnapshot(
        "EntryFlow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) { EntryAtLaunch() }

    @Test
    fun onboardingPictures() = compose.weaveSnapshot(
        "EntryFlow/onboarding",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { EntryAtOnboarding() }

    @Test
    fun authPictures() = compose.weaveSnapshot(
        "EntryFlow/auth",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { EntryAtAuth() }

    @Test
    fun codePictures() = compose.weaveSnapshot(
        "EntryFlow/code",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { EntryAtCode() }

    @Test
    fun permissionPictures() = compose.weaveSnapshot(
        "EntryFlow/permission",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { EntryAtPermission() }

    @Test
    fun homePictures() = compose.weaveSnapshot(
        "EntryFlow/home",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { EntryAtHome() }
}

/** The flow still on its brand, for its picture: ready never arrives inside one. */
@Composable
private fun EntryAtLaunch() {
    val state = remember { EntryFlowState() }
    EntryFlow(state = state, launchDelayMillis = 60_000)
}

/** The flow on its first onboarding page, for its picture. */
@Composable
private fun EntryAtOnboarding() {
    val state = remember { EntryFlowState().apply { launchReady = true } }
    EntryFlow(state = state, launchDelayMillis = 0)
}

/** The flow on sign-up with the name and e-mail already typed, for its picture. */
@Composable
private fun EntryAtAuth() {
    val state = remember {
        EntryFlowState().apply {
            launchReady = true
            finishOnboarding()
            name = "Ananya Iyer"
            email = "ananya@example.in"
        }
    }
    EntryFlow(state = state, launchDelayMillis = 0)
}

/** The flow on the code screen with Resend already due, for its picture. */
@Composable
private fun EntryAtCode() {
    val state = remember {
        EntryFlowState().apply {
            launchReady = true
            finishOnboarding()
            requestSubmit("Ananya Iyer", "ananya@example.in")
            finishSubmit(-1L)
        }
    }
    EntryFlow(state = state, launchDelayMillis = 0, resendCooldownMillis = 0)
}

/** The flow on the permission screen, for its picture. */
@Composable
private fun EntryAtPermission() {
    val state = remember {
        EntryFlowState().apply {
            launchReady = true
            finishOnboarding()
            requestSubmit("Ananya Iyer", "ananya@example.in")
            finishSubmit(0L)
            requestVerify("246810")
            finishVerify()
        }
    }
    EntryFlow(state = state, launchDelayMillis = 0, resendCooldownMillis = 0)
}

/** The flow signed in at home, for its picture. */
@Composable
private fun EntryAtHome() {
    val state = remember {
        EntryFlowState().apply {
            launchReady = true
            name = "Ananya Iyer"
            email = "ananya@example.in"
            enterHome()
        }
    }
    EntryFlow(state = state, launchDelayMillis = 0)
}