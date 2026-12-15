package com.muthukumar.weave.templates

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** WeaveLockScreen: pictures, PIN guards, error shake, biometric key, passphrase, low window and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveLockScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private var view: View? = null

    private fun nodeInfo(node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    private fun leftMostContent(image: ImageBitmap): Int {
        val p = image.toPixelMap()
        val bg = p[0, 0]
        for (x in 0 until p.width) for (y in 0 until p.height) {
            val c = p[x, y]
            if (abs(c.red - bg.red) > 0.015f || abs(c.green - bg.green) > 0.015f || abs(c.blue - bg.blue) > 0.015f) return x
        }
        return -1
    }

    @Composable
    private fun Visual(
        title: String = "Locked",
        pinLength: Int = 6,
        entered: Int = 2,
        error: String? = null,
        subtitle: String? = "Enter your PIN",
        onBiometric: (() -> Unit)? = {},
        onForgot: (() -> Unit)? = {},
        passphrase: Boolean = false,
        passphraseValue: String = "",
    ) {
        view = LocalView.current
        WeaveLockScreen(
            title = title,
            pinLength = pinLength,
            entered = entered,
            error = error,
            subtitle = subtitle,
            onBiometric = onBiometric,
            onForgot = onForgot,
            passphrase = passphrase,
            passphraseValue = passphraseValue,
        )
    }

    // region snapshots

    @Test
    fun pinSnapshot() = compose.weaveSnapshot("WeaveLockScreen", weaveVariants(TestThemes.all)) {
        Visual()
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot("WeaveLockScreen/WeaveLockScreen_error", weaveVariants(TestThemes.all)) {
        Visual(error = "Wrong PIN. Try again.")
    }

    @Test
    fun passphraseSnapshot() = compose.weaveSnapshot("WeaveLockScreen/WeaveLockScreen_passphrase", weaveVariants(TestThemes.all)) {
        Visual(
            subtitle = "Enter your passphrase",
            passphrase = true,
            passphraseValue = "Mango@2580",
        )
    }

    @Test
    fun lowSnapshot() = compose.weaveSnapshot(
        "WeaveLockScreen/WeaveLockScreen_low",
        weaveVariants(listOf(TestThemes.default), widths = listOf(WeaveTestWidth.PhoneLandscape)),
    ) {
        Visual()
    }

    @Test
    fun sizesSnapshot() = compose.weaveSnapshot(
        "WeaveLockScreen/WeaveLockScreen_sizes",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        Visual()
    }

    // endregion

    @Test
    fun pinDigitsAreForwardedOnlyUntilFullAndDeleteStillWorks() {
        var entered by mutableStateOf(0)
        val digits = mutableListOf<Char>()
        var deletes = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveLockScreen(
                title = "Locked",
                pinLength = 4,
                entered = entered,
                onDigit = { ch -> digits += ch; entered = (entered + 1).coerceAtMost(4) },
                onBackspace = { deletes++ },
                subtitle = "Enter your PIN",
            )
        }
        compose.waitForIdle()
        for (d in listOf("1", "2", "3", "4")) {
            compose.onNode(hasText(d) and hasClickAction()).performClick()
            compose.waitForIdle()
        }
        assertEquals(listOf('1', '2', '3', '4'), digits)
        assertEquals(4, entered)
        compose.onNode(hasText("5") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals("no digit is accepted after the PIN is full", listOf('1', '2', '3', '4'), digits)
        compose.onNodeWithContentDescription("Delete").performClick()
        compose.waitForIdle()
        assertEquals("delete still works when the PIN is full", 1, deletes)
        compose.assertWeaveA11y()
    }

    @Test
    fun pinLengthBlocksExtraDigits() {
        var digits = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLockScreen(
                title = "Locked",
                pinLength = 2,
                entered = 2,
                onDigit = { digits++ },
                subtitle = "Enter your PIN",
                onBiometric = null,
            )
        }
        compose.waitForIdle()
        compose.onNode(hasText("3") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(0, digits)
    }

    @Test
    fun errorShakesTheDotsOnceAndTheSameErrorShakesAgainAfterClearing() {
        compose.mainClock.autoAdvance = false
        var error by mutableStateOf<String?>(null)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = false) {
                WeaveLockScreen(
                    title = "Locked",
                    pinLength = 4,
                    entered = 2,
                    error = error,
                    subtitle = "Enter your PIN",
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { error = "Wrong PIN. Try again." }
        val first = compose.weaveFrames(30) {
            leftMostContent(compose.onNodeWithTag("weave-pin-dots").captureToImage())
        }
        assertTrue("the dots shake when the error arrives: " + first, first.distinct().size > 4)
        compose.runOnIdle { error = null }
        compose.weaveFrames(20) { }
        compose.runOnIdle { error = "Wrong PIN. Try again." }
        val second = compose.weaveFrames(30) {
            leftMostContent(compose.onNodeWithTag("weave-pin-dots").captureToImage())
        }
        assertTrue("the same error after clearing shakes again: " + second, second.distinct().size > 4)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun subtitleOrErrorShareOneLineSoNothingMovesAndTheErrorIsSaidOnce() {
        var subtitle by mutableStateOf<String?>("Enter your PIN")
        var error by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveLockScreen(
                title = "Locked",
                pinLength = 6,
                entered = 3,
                error = error,
                subtitle = subtitle,
            )
        }
        compose.waitForIdle()
        val dotsBefore = compose.onNodeWithTag("weave-pin-dots").fetchSemanticsNode().boundsInRoot
        val key1Before = compose.onNode(hasText("1") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val keypadBefore = compose.onNode(hasText("5") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { error = "Wrong PIN. Try again." }
        compose.waitForIdle()
        val dotsAfter = compose.onNodeWithTag("weave-pin-dots").fetchSemanticsNode().boundsInRoot
        val key1After = compose.onNode(hasText("1") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val keypadAfter = compose.onNode(hasText("5") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertEquals("the dots do not move when the error arrives", dotsBefore, dotsAfter)
        assertEquals("the keypad does not move when the error arrives", key1Before, key1After)
        assertEquals("the keypad does not move when the error arrives", keypadBefore, keypadAfter)
        compose.onNodeWithText("Enter your PIN").assertDoesNotExist()
        compose.onNodeWithText("Wrong PIN. Try again.").assertExists()
        val probe = compose.weaveProbe()
        assertEquals("the error message is on screen once", 1, probe.lines().count { "Wrong PIN. Try again." in it })
        assertEquals("two live regions: the count in the dots and the words of the error", 2, probe.lines().count { it.contains("live=") })
        val dotsInfo = nodeInfo(compose.onNodeWithTag("weave-pin-dots").fetchSemanticsNode())
        assertEquals("PIN, 3 of 6 entered, error", dotsInfo.contentDescription?.toString())
        assertTrue("the dots announce the error once", (dotsInfo.contentDescription?.toString().orEmpty().split("error").size - 1) == 1)
        compose.runOnIdle { error = null; subtitle = null }
        compose.waitForIdle()
        assertEquals("the dots stay put with no subtitle and no error", dotsBefore, compose.onNodeWithTag("weave-pin-dots").fetchSemanticsNode().boundsInRoot)
        compose.assertWeaveA11y()
    }

    @Test
    fun biometricKeyOnlyWithItsCallbackAndNeverCalledByItself() {
        var show by mutableStateOf(false)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLockScreen(
                title = "Locked",
                pinLength = 4,
                entered = 0,
                onBiometric = if (show) ({ calls++ }) else null,
                subtitle = "Enter your PIN",
            )
        }
        compose.waitForIdle()
        assertEquals("no biometric key without a callback", 0, compose.onAllNodesWithContentDescription("Unlock with biometrics").fetchSemanticsNodes().size)
        compose.runOnIdle { show = true }
        compose.waitForIdle()
        compose.waitForIdle()
        assertEquals("the template never calls onBiometric by itself", 0, calls)
        compose.onNodeWithContentDescription("Unlock with biometrics").performClick()
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    @Test
    fun forgotLinkOnlyWithItsCallback() {
        var show by mutableStateOf(false)
        var forgot = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLockScreen(
                title = "Locked",
                pinLength = 4,
                entered = 0,
                onForgot = if (show) ({ forgot++ }) else null,
                subtitle = "Enter your PIN",
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Forgot?").assertDoesNotExist()
        compose.runOnIdle { show = true }
        compose.waitForIdle()
        compose.onNodeWithText("Forgot?").performClick()
        compose.waitForIdle()
        assertEquals(1, forgot)
    }

    @Test
    fun passphraseModeHasAFieldAnUnlockButtonThatIsOffWhileEmptyAndDoneSubmits() {
        var pass by mutableStateOf("")
        var submits = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveLockScreen(
                title = "Locked",
                subtitle = "Enter your passphrase",
                passphrase = true,
                passphraseValue = pass,
                onPassphraseChange = { pass = it },
                onSubmitPassphrase = { submits++ },
            )
        }
        compose.waitForIdle()
        val fieldMatcher = hasSetTextAction()
        compose.onNode(fieldMatcher, useUnmergedTree = true).assertExists()
        assertFalse("Unlock is off while the passphrase is empty", nodeInfo(compose.onNode(hasText("Unlock") and hasClickAction()).fetchSemanticsNode()).isEnabled)
        compose.onNodeWithText("Unlock").performClick()
        compose.waitForIdle()
        assertEquals(0, submits)
        compose.onNode(fieldMatcher, useUnmergedTree = true).performTextInput("Mango@2580")
        compose.waitForIdle()
        assertTrue("Unlock turns on when a passphrase is typed", nodeInfo(compose.onNode(hasText("Unlock") and hasClickAction()).fetchSemanticsNode()).isEnabled)
        compose.onNodeWithText("Unlock").performClick()
        compose.waitForIdle()
        assertEquals(1, submits)
        compose.mainClock.advanceTimeBy(400)
        compose.onNode(fieldMatcher, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        val connection = compose.runOnUiThread { requireNotNull(view?.onCreateInputConnection(EditorInfo())) }
        compose.runOnUiThread { connection.performEditorAction(EditorInfo.IME_ACTION_DONE) }
        compose.waitForIdle()
        assertEquals("Done on the keyboard submits too", 2, submits)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickUnlockTapsCallOnceAndErrorResetsTheGuard() {
        compose.mainClock.autoAdvance = false
        var pass by mutableStateOf("Mango@2580")
        var error by mutableStateOf<String?>(null)
        var submits by mutableStateOf(0)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveLockScreen(
                    title = "Locked",
                    passphrase = true,
                    passphraseValue = pass,
                    onPassphraseChange = { pass = it },
                    error = error,
                    onSubmitPassphrase = { submits++ },
                )
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Unlock").performClick()
        compose.onNodeWithText("Unlock").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps submit once", 1, submits)
        compose.runOnIdle { error = "That passphrase doesn't match. Try again." }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(300)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Unlock").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("after an error a new try is allowed", 2, submits)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun passphraseErrorSitsUnderTheFieldAndThePassphraseStaysOutOfSemantics() {
        val secret = "गुप्त@2580"
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveLockScreen(
                title = "Locked",
                passphrase = true,
                passphraseValue = secret,
                error = "That passphrase doesn't match. Try again.",
                onPassphraseChange = {},
            )
        }
        compose.waitForIdle()
        val field = compose.onNode(hasSetTextAction(), useUnmergedTree = true).fetchSemanticsNode()
        val fieldBounds = field.boundsInRoot
        val errorBounds = compose.onNodeWithText("That passphrase doesn't match. Try again.").fetchSemanticsNode().boundsInRoot
        assertTrue("the error is under the field: field " + fieldBounds.bottom + " error " + errorBounds.top, errorBounds.top >= fieldBounds.bottom - 1f)
        val info = nodeInfo(field)
        assertFalse("the passphrase is not in the Android text", info.text?.toString().orEmpty().contains(secret))
        assertTrue("the field is marked as a password", info.isPassword)
        val probe = compose.weaveProbe()
        assertFalse("the passphrase is nowhere in the semantics tree", probe.contains(secret))
        assertEquals("the error is said once", 1, probe.lines().count { "That passphrase doesn't match. Try again." in it })
        compose.assertWeaveA11y()
    }

    @Test
    fun rotationDoesNotRestoreThePassphraseThroughTheTemplate() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                var pass by androidx.compose.runtime.remember { mutableStateOf("") }
                WeaveLockScreen(
                    title = "Locked",
                    passphrase = true,
                    passphraseValue = pass,
                    onPassphraseChange = { pass = it },
                )
            }
        }
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performTextInput("Mango@2580")
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        val text = compose.onNode(hasSetTextAction(), useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.EditableText)?.text
        assertEquals("the template never saves the passphrase", "", text)
        val probe = compose.weaveProbe()
        assertFalse("the passphrase is not in semantics after restore", probe.contains("Mango@2580"))
    }

    @Config(qualifiers = "w640dp-h360dp-mdpi")
    @Test
    fun lowWindowPutsDotsAndKeypadSideBySideWithKeysAtLeast48At200Percent() {
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    view = LocalView.current
                    WeaveLockScreen(
                        title = "Locked",
                        pinLength = 4,
                        entered = 2,
                        error = "Wrong PIN. Try again.",
                        subtitle = "Enter your PIN",
                        onBiometric = {},
                        onForgot = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        val dots = compose.onNodeWithTag("weave-pin-dots").fetchSemanticsNode().boundsInRoot
        val key1 = compose.onNode(hasText("1") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val key5 = compose.onNode(hasText("5") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("dots sit beside the keypad: dots " + dots.right + " keypad " + key1.left, dots.right <= key1.left)
        assertTrue("dots are on screen: " + dots, dots.left >= 0f && dots.right <= 640f && dots.top >= 0f && dots.bottom <= 360f)
        for (key in listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) {
            val b = compose.onNode(hasText(key) and hasClickAction()).fetchSemanticsNode().boundsInRoot
            assertTrue("key " + key + " is at least 48dp: " + b.width + "x" + b.height, b.width >= 48f && b.height >= 48f)
            assertTrue("key " + key + " is on screen: " + b, b.left >= 0f && b.right <= 640f && b.top >= 0f && b.bottom <= 360f)
        }
        assertTrue("keypad fits the window", key5.bottom <= 360f)
        val titleLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNode(hasText("Locked") and heading, useUnmergedTree = true).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(titleLayouts)
        val titleLayout = titleLayouts.firstOrNull()
        assertNotNull(titleLayout)
        assertFalse("the title is not cut at 200%", (0 until titleLayout!!.lineCount).any { titleLayout.isLineEllipsized(it) })
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftKeepsTheKeypadOrder() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveLockScreen(title = "Locked", pinLength = 4, entered = 1, subtitle = "Enter your PIN")
            }
        }
        compose.waitForIdle()
        val x1 = compose.onNode(hasText("1") and hasClickAction()).fetchSemanticsNode().boundsInRoot.left
        val x2 = compose.onNode(hasText("2") and hasClickAction()).fetchSemanticsNode().boundsInRoot.left
        val x3 = compose.onNode(hasText("3") and hasClickAction()).fetchSemanticsNode().boundsInRoot.left
        assertTrue("digits stay left to right in RTL: " + x1 + ", " + x2 + ", " + x3, x1 < x2 && x2 < x3)
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSkipsTheShakeButShowsTheError() {
        compose.mainClock.autoAdvance = false
        var error by mutableStateOf<String?>(null)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveLockScreen(
                    title = "Locked",
                    pinLength = 4,
                    entered = 2,
                    error = error,
                    subtitle = "Enter your PIN",
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { error = "Wrong PIN. Try again." }
        Snapshot.sendApplyNotifications()
        val positions = compose.weaveFrames(12) {
            leftMostContent(compose.onNodeWithTag("weave-pin-dots").captureToImage())
        }
        assertEquals("no shake under reduce motion: " + positions, 1, positions.distinct().size)
        compose.onNodeWithText("Wrong PIN. Try again.").assertExists()
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun allStatesPassAccessibility() {
        var error by mutableStateOf<String?>(null)
        var passphrase by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLockScreen(
                title = "Locked",
                pinLength = 6,
                entered = 3,
                error = error,
                subtitle = "Enter your PIN",
                onBiometric = {},
                onForgot = {},
                passphrase = passphrase,
                passphraseValue = "",
                onPassphraseChange = {},
                onSubmitPassphrase = {},
            )
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { error = "Wrong PIN. Try again." }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { error = null; passphrase = true }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { error = "That passphrase doesn't match." }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun oneHeadingOnTheLockScreen() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLockScreen(
                title = "Welcome back, Ananya",
                pinLength = 4,
                entered = 2,
                subtitle = "Enter your PIN",
                onForgot = {},
            )
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodes(heading, useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNode(hasText("Welcome back, Ananya") and heading, useUnmergedTree = true).assertExists()
    }
}
