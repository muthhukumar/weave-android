package com.muthukumar.weave.templates

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.Instant
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveCodeVerifyScreen: pictures, auto-verify, verify guard, focus, error, resend and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeVerifyScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val past: Instant = Instant.parse("2026-12-15T10:00:00Z")
    private val focused = SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)
    private val editable = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)

    private var view: View? = null
    private var focusRing: Color = Color.Unspecified
    private var focusManager: androidx.compose.ui.focus.FocusManager? = null

    private fun nodeInfo(node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    private fun field() = compose.onNode(editable, useUnmergedTree = true)

    @Composable
    private fun Visual(
        code: String = "",
        verifying: Boolean = false,
        error: String? = null,
        destination: String = "98765 43210",
        resend: Instant = past,
        onChangeDestination: (() -> Unit)? = {},
        onBack: (() -> Unit)? = {},
    ) {
        view = LocalView.current
        WeaveCodeVerifyScreen(
            destination = destination,
            code = code,
            onCodeChange = {},
            onVerify = {},
            onResend = {},
            resendAvailableAt = resend,
            verifying = verifying,
            error = error,
            onBack = onBack,
            onChangeDestination = onChangeDestination,
        )
    }

    // region snapshots

    @Test
    fun emptySnapshot() = compose.weaveSnapshot("WeaveCodeVerifyScreen", weaveVariants(TestThemes.all)) {
        Visual()
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot("WeaveCodeVerifyScreen/WeaveCodeVerifyScreen_error", weaveVariants(TestThemes.all)) {
        Visual(code = "123456", error = "That code doesn't match. Check the six digits and try again.")
    }

    @Test
    fun verifyingSnapshot() = compose.weaveSnapshot("WeaveCodeVerifyScreen/WeaveCodeVerifyScreen_verifying", weaveVariants(TestThemes.all)) {
        Visual(code = "123456", verifying = true)
    }

    @Test
    fun longDestinationSnapshot() = compose.weaveSnapshot(
        "WeaveCodeVerifyScreen/WeaveCodeVerifyScreen_long",
        weaveVariants(listOf(TestThemes.default)),
    ) {
        Visual(destination = "ananya.iyer.ramaswamy@magnolia-tex.example.in")
    }

    @Test
    fun sizesSnapshot() = compose.weaveSnapshot(
        "WeaveCodeVerifyScreen/WeaveCodeVerifyScreen_sizes",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = com.muthukumar.weave.testing.WeaveTestWidth.all),
    ) {
        Visual()
    }

    // endregion

    @Test
    fun opensWithFocusInTheCodeFieldAndTheRingIsDrawn() {
        compose.setWeaveContent(reduceMotion = true) {
            focusRing = Weave.colors.focusRing
            focusManager = LocalFocusManager.current
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = "",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = past,
                modifier = Modifier.testTag("screen"),
            )
        }
        compose.waitForIdle()
        assertEquals("the field has focus at the start", true, field().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        val before = compose.onNodeWithTag("code-field").captureToImage().toPixelMap()
        var ringPixels = 0
        for (y in 0 until before.height) for (x in 0 until before.width) {
            val p = before[x, y]
            if (abs(p.red - focusRing.red) < 0.04f && abs(p.green - focusRing.green) < 0.04f && abs(p.blue - focusRing.blue) < 0.04f) ringPixels++
        }
        assertTrue("the focus ring is drawn around the focused cell, not only in semantics", ringPixels > 0)
        compose.runOnUiThread { focusManager?.clearFocus(force = true) }
        compose.waitForIdle()
        val after = compose.onNodeWithTag("code-field").captureToImage().toPixelMap()
        var ringAfter = 0
        for (y in 0 until after.height) for (x in 0 until after.width) {
            val p = after[x, y]
            if (abs(p.red - focusRing.red) < 0.04f && abs(p.green - focusRing.green) < 0.04f && abs(p.blue - focusRing.blue) < 0.04f) ringAfter++
        }
        assertTrue("the ring leaves when focus is lost: $ringAfter", ringAfter < ringPixels)
    }

    @Test
    fun verifyButtonIsOffUntilTheCodeIsFull() {
        var code by mutableStateOf("")
        val verified = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = code,
                onCodeChange = { code = it },
                onVerify = { verified += it },
                onResend = {},
                resendAvailableAt = past,
            )
        }
        compose.waitForIdle()
        val verify = compose.onNode(hasText("Verify") and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
        compose.runOnIdle { code = "12345" }
        compose.waitForIdle()
        val node = compose.onNode(hasText("Verify") and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNode()
        assertFalse("Verify is off until six digits are in", nodeInfo(node).isEnabled)
        compose.onNodeWithText("Verify").performClick()
        compose.waitForIdle()
        assertTrue("a disabled Verify calls nothing", verified.isEmpty())
        compose.runOnIdle { code = "123456" }
        compose.waitForIdle()
        compose.onNodeWithText("Verify").performClick()
        compose.waitForIdle()
        assertEquals(listOf("123456"), verified)
        verify.assertExists()
    }

    @Test
    fun completingTheCodeVerifiesOnceWithoutATap() {
        var code by mutableStateOf("")
        var verifying by mutableStateOf(false)
        val verified = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = code,
                onCodeChange = { code = it },
                onVerify = { verified += it; verifying = true },
                onResend = {},
                resendAvailableAt = past,
                verifying = verifying,
            )
        }
        compose.waitForIdle()
        field().performTextInput("123456")
        compose.waitForIdle()
        assertEquals("the full code verifies once without a tap", listOf("123456"), verified)
    }

    @Test
    fun whileVerifyingFieldIsOffButtonLoadsAndNoSecondCallIsMade() {
        var code by mutableStateOf("123456")
        var verifying by mutableStateOf(false)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = code,
                onCodeChange = { code = it },
                onVerify = { calls++ },
                onResend = {},
                resendAvailableAt = past,
                verifying = verifying,
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { verifying = true }
        compose.waitForIdle()
        val fieldNode = field().fetchSemanticsNode()
        assertFalse("the code field is off while verifying", nodeInfo(fieldNode).isEnabled)
        val button = compose.onNode(hasText("Verify") and SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNode()
        assertEquals("Loading", nodeInfo(button).stateDescription?.toString())
        assertFalse("the loading button is disabled", nodeInfo(button).isEnabled)
        compose.onNodeWithText("Verify").performClick()
        compose.waitForIdle()
        assertEquals("Verify calls nothing while verifying", 0, calls)
    }

    @Test
    fun twoQuickTapsOnVerifyCallOnceEvenWhenVerifyingArrivesLater() {
        compose.mainClock.autoAdvance = false
        var code by mutableStateOf("123456")
        var verifying by mutableStateOf(false)
        var requests by mutableStateOf(0)
        var calls = 0
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                LaunchedEffect(requests) {
                    if (requests == 0) return@LaunchedEffect
                    delay(200)
                    verifying = true
                }
                WeaveCodeVerifyScreen(
                    destination = "98765 43210",
                    code = code,
                    onCodeChange = { code = it },
                    onVerify = { calls++; requests++ },
                    onResend = {},
                    resendAvailableAt = past,
                    verifying = verifying,
                )
            }
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Verify").performClick()
        compose.onNodeWithText("Verify").performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps call onVerify once", 1, calls)
        compose.mainClock.advanceTimeBy(250)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("verifying arrived late", verifying)
        assertEquals(1, calls)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun focusReturnsToTheFieldAfterAWrongCodeAndANewFullCodeVerifiesAgain() {
        var code by mutableStateOf("")
        var verifying by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        val verified = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            focusManager = LocalFocusManager.current
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = code,
                onCodeChange = { code = it },
                onVerify = {
                    verified += it
                    verifying = true
                    error = null
                    code = ""
                },
                onResend = {},
                resendAvailableAt = past,
                verifying = verifying,
                error = error,
            )
        }
        compose.waitForIdle()
        field().performTextInput("111111")
        compose.waitForIdle()
        assertEquals(listOf("111111"), verified)
        compose.runOnUiThread { focusManager?.clearFocus(force = true) }
        compose.waitForIdle()
        compose.runOnIdle {
            verifying = false
            error = "That code doesn't match. Check the six digits and try again."
        }
        compose.waitForIdle()
        assertEquals("focus comes back to the code field after a wrong code", true, field().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        field().performTextInput("654321")
        compose.waitForIdle()
        assertEquals("a new code after an error is sent again without a tap", listOf("111111", "654321"), verified)
    }

    @Test
    fun resendInThePastShowsResendCodeAtOnceAndTwoQuickTapsCallOnce() {
        compose.mainClock.autoAdvance = false
        var resends = 0
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveCodeVerifyScreen(
                    destination = "98765 43210",
                    code = "",
                    onCodeChange = {},
                    onVerify = {},
                    onResend = { resends++ },
                    resendAvailableAt = past,
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Resend code").assertExists()
        assertEquals("no countdown when the instant is in the past", 0, compose.onAllNodes(hasText("Resend in", substring = true)).fetchSemanticsNodes().size)
        compose.onNodeWithText("Resend code").performClick()
        compose.onNodeWithText("Resend code").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps call onResend once", 1, resends)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Resend code").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("resend works again after the lock", 2, resends)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun aFutureResendInstantShowsTheCountdown() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = "",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = Instant.now().plusSeconds(3600),
            )
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(hasText("Resend code")).fetchSemanticsNodes().size)
        assertTrue(compose.onAllNodes(hasText("Resend in", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun changeDestinationAppearsOnlyWithItsCallback() {
        var change by mutableStateOf<(() -> Unit)?>(null)
        var changes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreen(
                destination = "ana@example.in",
                code = "",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = past,
                onChangeDestination = change,
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Wrong address?").assertDoesNotExist()
        compose.runOnIdle { change = { changes++ } }
        compose.waitForIdle()
        compose.onNodeWithText("Wrong address?").performClick()
        compose.waitForIdle()
        assertEquals(1, changes)
        compose.runOnIdle { change = null }
        compose.waitForIdle()
        compose.onNodeWithText("Wrong address?").assertDoesNotExist()
    }

    @Test
    fun aLongDestinationIsShownWholeAndWrapsAt200Percent() {
        val destination = "ananya.iyer.ramaswamy@magnolia-tex.example.in"
        var layout: TextLayoutResult? = null
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    WeaveCodeVerifyScreen(
                        destination = destination,
                        code = "",
                        onCodeChange = {},
                        onVerify = {},
                        onResend = {},
                        resendAvailableAt = past,
                    )
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onNode(hasText(destination, substring = true), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        layout = results.firstOrNull()
        assertNotNull(layout)
        val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
        assertTrue("the whole address is in the sentence", text.contains(destination))
        assertTrue("a long address wraps at 200%", layout!!.lineCount > 1)
        assertFalse("the address is never cut with an ellipsis", (0 until layout!!.lineCount).any { layout!!.isLineEllipsized(it) })
        compose.assertWeaveA11y()
    }

    @Test
    fun oneHeadingSaysWhatWasSentWhereAndAndroidSaysTheFieldStateAndError() {
        val error = "That code doesn't match. Check the six digits and try again."
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = "123456",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = past,
                error = error,
            )
        }
        compose.waitForIdle()
        val headings = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals("one heading on the code screen", 1, headings.size)
        compose.onNode(hasText("We sent a 6-digit code to 98765 43210.", substring = true), useUnmergedTree = true).assertExists()
        val info = nodeInfo(field().fetchSemanticsNode())
        assertEquals("Verification code, 6 of 6 entered", info.hintText?.toString())
        assertEquals("the wrong-code error is on the field", error, info.error?.toString())
        compose.assertWeaveA11y()
    }

    @Test
    fun allStatesPassAccessibility() {
        var error by mutableStateOf<String?>(null)
        var verifying by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = "123456",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = past,
                verifying = verifying,
                error = error,
                onBack = {},
                onChangeDestination = {},
            )
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { error = "That code doesn't match. Check the six digits and try again." }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle { verifying = true; error = null }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftKeepsCodeCellsLeftToRight() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveCodeVerifyScreen(
                    destination = "98765 43210",
                    code = "12",
                    onCodeChange = {},
                    onVerify = {},
                    onResend = {},
                    resendAvailableAt = past,
                )
            }
        }
        compose.waitForIdle()
        val first = compose.onNodeWithTag("weave-code-cell-0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithTag("weave-code-cell-1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("cell 0 stays left of cell 1 in RTL: $first vs $second", first.left < second.left)
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSettlesTheErrorAtOnce() {
        compose.mainClock.autoAdvance = false
        var error by mutableStateOf<String?>(null)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveCodeVerifyScreen(
                    destination = "98765 43210",
                    code = "123456",
                    onCodeChange = {},
                    onVerify = {},
                    onResend = {},
                    resendAvailableAt = past,
                    error = error,
                )
            }
        }
        repeat(6) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { error = "That code doesn't match. Check the six digits and try again." }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val heights = List(8) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNode(hasText("That code doesn't match", substring = true), useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("the error is visible", heights.all { it > 0f })
        assertEquals("no growth frames under reduce motion", 1, heights.distinct().size)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun theBackButtonCallsOnBackOnlyWhenGiven() {
        var backs = 0
        var show by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreen(
                destination = "98765 43210",
                code = "",
                onCodeChange = {},
                onVerify = {},
                onResend = {},
                resendAvailableAt = past,
                onBack = if (show) ({ backs++ }) else null,
            )
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().size)
        compose.runOnIdle { show = true }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
    }
}
