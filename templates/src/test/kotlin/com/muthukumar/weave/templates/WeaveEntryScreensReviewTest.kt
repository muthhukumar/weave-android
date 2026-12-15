package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Faults found in the review of the sign-in, code and lock screens. */
@RunWith(RobolectricTestRunner::class)
class WeaveEntryScreensReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private var mode by mutableStateOf(WeaveAuthMode.SignIn)
    private var submitting by mutableStateOf(false)
    private var error by mutableStateOf<String?>(null)
    private var submits = 0

    private fun auth(fontScale: Float = 1f, reduceMotion: Boolean = true) = compose.setContent {
        WeaveTheme(TestThemes.default, reduceMotion = reduceMotion) {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                val form = rememberWeaveFormState()
                val fields = List(4) { form.field("f$it") { null } }
                WeaveAuthScreen(
                    mode = mode,
                    onModeChange = { mode = it },
                    form = form,
                    onSubmit = { submits++ },
                    submitting = submitting,
                    error = error,
                    providers = listOf(WeaveAuthProvider("work", "Continue with your work account")),
                    fields = {
                        fields.forEachIndexed { i, f ->
                            WeaveTextField(f.value, { f.value = it }, Modifier.weaveFormField(f).testTag("f$i"), label = "Field $i")
                        }
                    },
                )
            }
        }
    }

    @Test
    fun aPageThatLeavesKeepsItsOwnTitle() {
        compose.mainClock.autoAdvance = false
        auth(reduceMotion = false)
        compose.mainClock.advanceTimeBy(500)
        compose.runOnUiThread { mode = WeaveAuthMode.SignUp }
        compose.runOnIdle { }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the old links are still there", 1, compose.onAllNodesWithText("Forgot password?", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("the new page is there", 1, compose.onAllNodesWithText("Sign in instead", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("the old title while the old page fades", 1, compose.onAllNodesWithText("Welcome back", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Config(qualifiers = "w640dp-h360dp-mdpi")
    @Test
    fun anErrorThatArrivesAboveTheWindowIsScrolledTo() {
        auth(fontScale = 2f)
        compose.onNodeWithText("Sign in").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle { error = "That password doesn't match." }
        compose.waitForIdle()
        compose.onNodeWithText("That password doesn't match.").assertIsDisplayed()
    }

    @Test
    fun theSubmitButtonIsNotSwitchedOffByATapOrByLoading() {
        compose.mainClock.autoAdvance = false
        auth()
        compose.mainClock.advanceTimeBy(500)
        val button = compose.onNode(hasText("Sign in") and hasClickAction())
        button.performClick()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1, submits)
        button.assertIsEnabled()
    }

    @Config(qualifiers = "w320dp-h568dp-mdpi")
    @Test
    fun aProviderNameIsWholeAt200Percent() {
        auth(fontScale = 2f)
        assertWhole("Continue with your work account")
    }

    @Config(qualifiers = "w320dp-h568dp-mdpi")
    @Test
    fun aLongPinErrorIsWholeAndSpoken() {
        val message = "Wrong PIN. 2 tries left before this locks."
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    WeaveLockScreen(title = "Locked", error = message, subtitle = "Enter your PIN")
                }
            }
        }
        assertWhole(message)
        val live = compose.onNodeWithText(message).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)
        assertEquals("the message is announced", LiveRegionMode.Polite, live)
    }

    @Config(qualifiers = "w640dp-h260dp-mdpi")
    @Test
    fun everyKeyCanBeReachedInAVeryLowWindow() {
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) { WeaveLockScreen(title = "Locked", onForgot = {}) }
        }
        for (key in listOf("1", "0")) {
            val node = compose.onNode(hasText(key) and hasClickAction())
            runCatching { node.performScrollTo() }
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("key $key is whole: $bounds", bounds.top >= 0f && bounds.bottom <= 260f && bounds.height >= 48f)
        }
    }

    private fun assertWhole(text: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val layout = layouts.first()
        assertFalse("\"$text\" is cut", (0 until layout.lineCount).any { layout.isLineEllipsized(it) } || layout.hasVisualOverflow)
    }
}
