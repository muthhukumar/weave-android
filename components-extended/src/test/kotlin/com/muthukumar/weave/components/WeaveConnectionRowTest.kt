package com.muthukumar.weave.components

import android.graphics.Rect
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Connection rows: state words and actions, busy and double taps, layout at 200 %, RTL and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveConnectionRowTest {
    @get:Rule val compose = createComposeRule()

    private val logo: @androidx.compose.runtime.Composable () -> Unit = { WeaveIconTile(Weave.icons.plug) }

    @Test
    fun connectionRow() = compose.weaveSnapshot("WeaveConnectionRow", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
            WeaveConnectionRow("Google Calendar", WeaveConnectionState.Connected, {}, icon = logo, detail = "Work account")
            WeaveConnectionRow("Slack", WeaveConnectionState.Disconnected, {}, icon = logo, detail = "Not connected")
            WeaveConnectionRow("Drive", WeaveConnectionState.Connecting, {}, detail = "Waiting for Google")
        }
    }

    @Test
    fun connectionRowAttentionStates() = compose.weaveSnapshot("WeaveConnectionRow_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
            WeaveConnectionRow("Mail", WeaveConnectionState.Error, {}, detail = "Check your password")
            WeaveConnectionRow("Storage", WeaveConnectionState.NeedsAttention, {}, detail = "Storage is full")
        }
    }

    @Test
    fun longText() = compose.weaveSnapshot("WeaveConnectionRow_long", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveConnectionRow(
                "Google Calendar Integration for the whole workspace team",
                WeaveConnectionState.Connected,
                {},
                icon = logo,
                detail = "Connected as priya.nair@example.com, last synced five minutes ago",
            )
            WeaveConnectionRow(
                "Drive",
                WeaveConnectionState.Disconnected,
                {},
                detail = "No account connected yet",
            )
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveConnectionRow_focus", "row") {
        WeaveConnectionRow(
            "Google Calendar",
            WeaveConnectionState.Disconnected,
            {},
            Modifier.testTag("row"),
            icon = logo,
            detail = "Work account",
            onClick = {},
        )
    }

    @Test
    fun defaultActionWordFollowsEveryState() {
        var state by mutableStateOf(WeaveConnectionState.Disconnected)
        compose.setWeaveContent(reduceMotion = true) { WeaveConnectionRow("Drive", state, {}) }
        compose.onNodeWithText("Connect").assertExists()
        state = WeaveConnectionState.Connected
        compose.waitForIdle()
        compose.onNodeWithText("Disconnect").assertExists()
        state = WeaveConnectionState.Error
        compose.waitForIdle()
        compose.onNodeWithText("Reconnect").assertExists()
        state = WeaveConnectionState.NeedsAttention
        compose.waitForIdle()
        compose.onNodeWithText("Fix").assertExists()
        state = WeaveConnectionState.Connecting
        compose.waitForIdle()
        val button = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        assertEquals(Role.Button, button.config.getOrNull(SemanticsProperties.Role))
        assertEquals("Loading", button.config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Test
    fun nullActionTextUsesDefaultAndBlankHidesTheButton() {
        var text by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) { WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, actionText = text) }
        compose.onNodeWithText("Connect").assertExists()
        assertEquals(1, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().size)
        text = ""
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)).fetchSemanticsNodes().isEmpty())
        text = "   "
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)).fetchSemanticsNodes().isEmpty())
        text = "Try now"
        compose.waitForIdle()
        compose.onNodeWithText("Try now").assertExists()
    }

    @Test
    fun detailSeparatorAppearsOnlyWhenThereIsDetail() {
        var detail by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) { WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, detail = detail) }
        compose.onNodeWithText("Disconnected").assertExists()
        detail = ""
        compose.waitForIdle()
        compose.onNodeWithText("Disconnected").assertExists()
        detail = "   "
        compose.waitForIdle()
        compose.onNodeWithText("Disconnected").assertExists()
        assertTrue(compose.onAllNodesWithText("·", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        detail = "Work account"
        compose.waitForIdle()
        compose.onNodeWithText("Disconnected · Work account").assertExists()
    }

    private fun button(): SemanticsNodeInteraction =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))[0]

    @Test
    fun connectingIsBusyAndIgnoresTapsUntilTheStateChanges() {
        var state by mutableStateOf(WeaveConnectionState.Connecting)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveConnectionRow("Slack", state, { calls++ })
        }
        compose.waitForIdle()
        val busy = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        assertEquals("Loading", busy.config.getOrNull(SemanticsProperties.StateDescription))
        button().performClick()
        button().performClick()
        compose.waitForIdle()
        assertEquals(0, calls)
        state = WeaveConnectionState.Connected
        compose.waitForIdle()
        compose.onNodeWithText("Disconnect").performClick()
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    @Test
    fun connectingButtonIsDisabledOnThePlatformNodeWithA48dpTarget() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveConnectionRow("Slack", WeaveConnectionState.Connecting, {}, Modifier.testTag("row"))
        }
        compose.waitForIdle()
        val node = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        val info = requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the button is not in the platform tree" }
        assertFalse("a connecting button is disabled", info.isEnabled)
        val density = node.layoutInfo.density.density
        val rect = Rect()
        info.getBoundsInScreen(rect)
        assertTrue("width ${rect.width()} is 48dp", rect.width() >= 48 * density - 1)
        assertTrue("height ${rect.height()} is 48dp", rect.height() >= 48 * density - 1)
    }

    @Test
    fun twoQuickTapsCallActionOnceAndARefusingCallerRecoversAfterTheDoubleTapWindow() {
        var calls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, { calls++ })
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Connect").performTouchInput { click() }
        compose.onNodeWithText("Connect").performTouchInput { click() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("two quick taps call once", 1, calls)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Connect").performTouchInput { click() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a caller that never answered leaves the button ready again", 2, calls)
    }

    @Test
    fun aCallerThatRepliesAfterTwoHundredMillisecondsStaysInStep() {
        var state by mutableStateOf(WeaveConnectionState.Disconnected)
        var calls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveConnectionRow("Drive", state, { calls++ })
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Connect").performClick()
        compose.mainClock.advanceTimeBy(200)
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, calls)
        state = WeaveConnectionState.Connecting
        compose.mainClock.advanceTimeByFrame()
        val busy = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        assertEquals("Loading", busy.config.getOrNull(SemanticsProperties.StateDescription))
        button().performClick()
        compose.mainClock.advanceTimeBy(100)
        assertEquals("a late Connecting state does not call again", 1, calls)
        state = WeaveConnectionState.Connected
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Disconnect").performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(2, calls)
    }

    @Test
    fun rowAndButtonAreTwoStopsThatEachSayWhatTheyDo() {
        var rowClicks = 0
        var actionClicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveConnectionRow(
                "Google Calendar",
                WeaveConnectionState.Disconnected,
                { actionClicks++ },
                Modifier.testTag("row"),
                detail = "Work account",
                onClick = { rowClicks++ },
            )
        }
        compose.waitForIdle()
        val stops = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        assertEquals("row and button are two stops", 2, stops.size)
        val row = stops.first { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open Google Calendar" }
        val button = stops.first { it.config.getOrNull(SemanticsProperties.ContentDescription) == listOf("Connect Google Calendar") }
        val rowText = row.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
        assertTrue("row says its name: $rowText", rowText.contains("Google Calendar"))
        assertTrue("row says its state: $rowText", rowText.contains("Disconnected"))
        assertTrue("row says its detail: $rowText", rowText.contains("Work account"))
        assertEquals(Role.Button, button.config.getOrNull(SemanticsProperties.Role))
        assertEquals(listOf("Connect"), button.config.getOrNull(SemanticsProperties.Text)?.map { it.text })
        compose.onNodeWithTag("row").performClick()
        compose.onNodeWithText("Connect").performClick()
        compose.waitForIdle()
        assertEquals(1, rowClicks)
        assertEquals(1, actionClicks)
    }

    @Test
    fun stateIsWrittenBesideTheDotForEveryState() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveConnectionRow("A", WeaveConnectionState.Connected, {})
                WeaveConnectionRow("B", WeaveConnectionState.Disconnected, {})
                WeaveConnectionRow("C", WeaveConnectionState.Connecting, {})
                WeaveConnectionRow("D", WeaveConnectionState.Error, {})
                WeaveConnectionRow("E", WeaveConnectionState.NeedsAttention, {})
            }
        }
        for (word in listOf("Connected", "Disconnected", "Connecting", "Error", "Needs attention")) {
            assertTrue("$word is written out", compose.onAllNodesWithText(word).fetchSemanticsNodes().isNotEmpty())
        }
        // The decorative dots add no words of their own.
        assertTrue(compose.onAllNodesWithText("Running", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun longNameAndDetailAt200PercentOn320dpKeepTheButtonWholeAndWrapTheWords() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8)) {
                        WeaveConnectionRow(
                            "Google Calendar Integration for the whole workspace team",
                            WeaveConnectionState.Connected,
                            {},
                            Modifier.testTag("row"),
                            icon = logo,
                            detail = "Connected as priya.nair@example.com, last synced five minutes ago",
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        val button = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        val buttonText = textLayout("Disconnect")
        assertFalse("the button keeps its whole label", buttonText.isLineEllipsized(0))
        assertEquals(1, buttonText.lineCount)
        val status = compose.onNodeWithText(
            "Connected · Connected as priya.nair@example.com, last synced five minutes ago",
        ).getBoundsInRoot()
        val statusLayout = textLayout("Connected · Connected as priya.nair@example.com, last synced five minutes ago")
        assertTrue("the detail wraps: ${statusLayout.lineCount}", statusLayout.lineCount > 1)
        assertTrue("the status stays wide: ${status.width} of ${row.width}", status.width.value >= row.width.value * 0.5f)
        assertTrue(
            "the button moves under the words: button top ${button.boundsInRoot.top}, status bottom ${status.bottom.value}",
            button.boundsInRoot.top >= status.bottom.value - 1f,
        )
        assertTrue("the whole button is on screen", button.boundsInRoot.right <= row.right.value + 1f)
    }

    @Test
    fun aLongStatusWordIsNotSplitAt200PercentOn320dp() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8)) {
                        WeaveConnectionRow(
                            "Drive",
                            WeaveConnectionState.Disconnected,
                            {},
                            Modifier.testTag("row"),
                            detail = "No account connected yet",
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val status = "Disconnected · No account connected yet"
        val layout = textLayout(status)
        val firstLine = status.substring(layout.getLineStart(0), layout.getLineEnd(0))
        assertTrue("the whole word stays on the first line: '$firstLine'", firstLine.contains("Disconnected"))
        val button = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        assertTrue("the button fits inside the row", button.boundsInRoot.right <= row.right.value + 1f)
    }

    @Test
    fun aShortRowKeepsItsActionBesideTheWords() {
        compose.setWeaveContent(reduceMotion = true, window = com.muthukumar.weave.testing.WeaveTestWidth.Phone) {
            WeaveConnectionRow("Slack", WeaveConnectionState.NeedsAttention, {}, actionText = "Fix", detail = "")
        }
        compose.waitForIdle()
        val button = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        val status = compose.onNodeWithText("Needs attention").fetchSemanticsNode()
        assertTrue(
            "button starts after the words: ${button.boundsInRoot.left} vs ${status.boundsInRoot.right}",
            button.boundsInRoot.left >= status.boundsInRoot.right - 1f,
        )
    }

    @Test
    fun rightToLeftMirrorsTheRow() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, Modifier.testTag("ltr"), icon = { Box(Modifier.testTag("logo-ltr").width(Weave.space.space10).height(Weave.space.space10)) })
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, Modifier.testTag("rtl"), icon = { Box(Modifier.testTag("logo-rtl").width(Weave.space.space10).height(Weave.space.space10)) })
                }
            }
        }
        val buttons = compose.onAllNodesWithText("Connect").fetchSemanticsNodes()
        assertEquals(2, buttons.size)
        val ltrButton = buttons.maxBy { it.boundsInRoot.left }
        val rtlButton = buttons.minBy { it.boundsInRoot.left }
        val ltrLogo = compose.onNodeWithTag("logo-ltr").getBoundsInRoot()
        val rtlLogo = compose.onNodeWithTag("logo-rtl").getBoundsInRoot()
        assertTrue("LTR logo is before the button", ltrLogo.left.value < ltrButton.boundsInRoot.left)
        assertTrue("RTL logo mirrors to the end", rtlLogo.left.value > rtlButton.boundsInRoot.left)
    }

    @Test
    fun aParentAsTallAsItsTallestChildGetsTheSameHeightAndItsWidthAnswers() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8).verticalScroll(rememberScrollState())) {
                    WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, Modifier.testTag("plain"), detail = "Not connected")
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                        WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, detail = "Not connected")
                    }
                    Column(Modifier.width(IntrinsicSize.Max).testTag("intrinsic")) {
                        WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, actionText = "Fix", detail = "")
                    }
                }
            }
        }
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("$plain px", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
        val intrinsicWidth = compose.onNodeWithTag("intrinsic").fetchSemanticsNode().size.width
        assertTrue("intrinsic width $intrinsicWidth", intrinsicWidth in 100..400)
    }

    @Test
    fun everyStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                for (state in WeaveConnectionState.entries) {
                    WeaveConnectionRow(
                        "Google Calendar",
                        state,
                        {},
                        icon = logo,
                        detail = "Work account",
                        onClick = {},
                    )
                    WeaveConnectionRow("Slack $state", state, {}, actionText = "")
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun theLogoOpensItsGapSidewaysAndClosesItWithoutAJump() {
        var showLogo by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveConnectionRow(
                "Drive",
                WeaveConnectionState.Disconnected,
                {},
                Modifier.testTag("row"),
                icon = if (showLogo) logo else null,
                actionText = "",
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun titleLeft(): Float = compose.onNodeWithText("Drive", useUnmergedTree = true).getBoundsInRoot().left.value
        val start = titleLeft()
        compose.runOnIdle { showLogo = true }
        Snapshot.sendApplyNotifications()
        val opening = List(50) {
            compose.mainClock.advanceTimeByFrame()
            titleLeft()
        }
        assertTrue("the words glide over many frames: ${opening.distinct().size}", opening.distinct().size > 4)
        assertEquals("the logo and its gap take their room: $start -> ${opening.last()}", start + 52f, opening.last(), 1.5f)
        compose.runOnIdle { showLogo = false }
        Snapshot.sendApplyNotifications()
        val closing = List(50) {
            compose.mainClock.advanceTimeByFrame()
            titleLeft()
        }
        assertTrue("the words glide back over many frames: ${closing.distinct().size}", closing.distinct().size > 4)
        assertEquals("the gap closes completely", start, closing.last(), 1f)
    }

    @Test
    fun theActionButtonMovesItsWidthWhenTheStateChanges() {
        var state by mutableStateOf(WeaveConnectionState.Connected)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveConnectionRow("Drive", state, {})
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun buttonLeft(): Float =
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))[0].getBoundsInRoot().left.value
        val start = buttonLeft()
        compose.runOnIdle { state = WeaveConnectionState.NeedsAttention }
        Snapshot.sendApplyNotifications()
        val lefts = List(50) {
            compose.mainClock.advanceTimeByFrame()
            buttonLeft()
        }
        assertTrue("the button moves through many places: ${lefts.distinct().size}", lefts.distinct().size > 4)
        assertTrue("it shrinks from Disconnect to Fix and slides to the end: $start -> ${lefts.last()}", lefts.last() > start + 10f)
    }

    @Test
    fun detailCrossFadesInsteadOfSnapping() {
        var detail by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, detail = detail)
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { detail = "Work account" }
        Snapshot.sendApplyNotifications()
        // By pixels: the old words are still drawn while they fade, but a screen reader no longer finds them.
        val looks = (1..12).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onRoot().captureToImage().toPixelMap().buffer.contentHashCode()
        }
        assertTrue("the words change over several frames: ${looks.distinct().size}", looks.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Disconnected · Work account").assertExists()
        assertTrue(
            "the old status leaves once the new one covers it",
            compose.onAllNodesWithText("Disconnected", useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun reduceMotionStillShowsConnectingAsBusyInOneFrame() {
        var state by mutableStateOf(WeaveConnectionState.Disconnected)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveConnectionRow("Slack", state, {})
        }
        compose.mainClock.advanceTimeByFrame()
        state = WeaveConnectionState.Connecting
        compose.mainClock.advanceTimeByFrame()
        val button = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().single()
        assertEquals("Loading", button.config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(1, button.config.getOrNull(SemanticsProperties.Text)?.size)
        assertTrue(button.config.getOrNull(SemanticsProperties.Text)!!.any { it.text.contains("Connecting") })
    }

    @Test
    fun reduceMotionSnapsTheLogoAndActionIntoPlaceWithoutAnimating() {
        var showLogo by mutableStateOf(false)
        var showButton by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveConnectionRow(
                "Drive",
                WeaveConnectionState.Disconnected,
                {},
                Modifier.testTag("row"),
                icon = if (showLogo) logo else null,
                actionText = if (showButton) "Connect" else "",
            )
        }
        compose.mainClock.advanceTimeByFrame()
        fun titleLeft(): Float = compose.onNodeWithText("Drive", useUnmergedTree = true).getBoundsInRoot().left.value
        fun buttons() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        val start = titleLeft()
        assertTrue("no action button while hidden", buttons().isEmpty())
        compose.runOnIdle {
            showLogo = true
            showButton = true
        }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the logo takes its full room at once", start + 52f, titleLeft(), 1.5f)
        assertEquals("the action button arrives whole", 1, buttons().size)
        val buttonLeft = buttons().single().boundsInRoot.left
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        assertTrue("the button stays inside the row at once", buttons().single().boundsInRoot.right <= row.right.value + 1f)
        assertTrue("the logo moved the words at once", titleLeft() >= start + 30f)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        assertEquals(start + 52f, titleLeft(), 1.5f)
        assertEquals(buttonLeft, buttons().single().boundsInRoot.left, 0.5f)
    }

    @Test
    fun slotsPresentOnFirstAppearanceDoNotAnimate() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveConnectionRow("Drive", WeaveConnectionState.Disconnected, {}, Modifier.testTag("row"), icon = logo, detail = "Not connected")
        }
        compose.mainClock.advanceTimeByFrame()
        fun titleLeft(): Float = compose.onNodeWithText("Drive", useUnmergedTree = true).getBoundsInRoot().left.value
        fun buttonLeft(): Float =
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))[0].getBoundsInRoot().left.value
        val title = titleLeft()
        val button = buttonLeft()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("the logo does not slide in on first appearance", title, titleLeft(), 0.5f)
            assertEquals("the action does not slide in on first appearance", button, buttonLeft(), 0.5f)
        }
    }

    private fun textLayout(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return requireNotNull(results.lastOrNull()) { "no text layout for $text" }
    }

    @Test
    fun aDoubleTapDoesNotUndoWhatItsFirstTapDid() {
        var state by mutableStateOf(WeaveConnectionState.Disconnected)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveConnectionRow("Drive", state, {
                state = if (state == WeaveConnectionState.Connected) WeaveConnectionState.Disconnected else WeaveConnectionState.Connected
            })
        }
        compose.mainClock.advanceTimeByFrame()
        val button = compose.onNode(hasClickAction())
        button.performTouchInput { click() }
        repeat(6) { compose.mainClock.advanceTimeByFrame() }
        button.performTouchInput { click() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(WeaveConnectionState.Connected, state)
    }

    @Test
    fun aButtonThatEndsUnderTheWordsOpensThereAndNeverBesideThem() {
        var word by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Box(Modifier.width(260.dp)) {
                WeaveConnectionRow("Drive", WeaveConnectionState.Error, {}, detail = "Check", actionText = word)
            }
        }
        compose.mainClock.advanceTimeBy(500)
        word = "Reconnect this account"
        val tops = mutableListOf<Float>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
                ?.takeIf { it.height > 1f }?.let { tops += it.top }
        }
        assertTrue("the button opens over several frames: $tops", tops.distinct().size > 3)
        val words = compose.onNodeWithText("Drive").getBoundsInRoot().bottom.value
        assertTrue("always under the name (its end is at $words): $tops", tops.all { it >= words })
    }

    @Test
    fun aScreenReaderHearsOnlyTheNewStateWhileTheWordsCrossFade() {
        var state by mutableStateOf(WeaveConnectionState.Connecting)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { WeaveConnectionRow("Drive", state, {}, actionText = "") }
        compose.mainClock.advanceTimeBy(500)
        state = WeaveConnectionState.Connected
        val heard = (1..20).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasText("Connect", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
                .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
        }
        assertTrue("one state at a time: $heard", heard.all { it.size == 1 })
        assertEquals(listOf("Connected"), heard.last())
    }
}
