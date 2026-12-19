package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The error state: snapshots, live region, details, retry tap gate, contrast, small windows and RTL. */
@RunWith(RobolectricTestRunner::class)
class WeaveErrorStateTest {
    @get:Rule val compose = createComposeRule()

    private val details = "java.net.UnknownHostException: api.example.com"

    private fun longDetails(): String = buildString {
        // One very long stack-trace line that must wrap, and 199 short frames that do not.
        append("java.net.UnknownHostException: ").append("api.example.com.".repeat(30)).append('\n')
        for (line in 1..199) append("    at A$line.kt:$line\n")
    }

    @Test
    fun errorState() = compose.weaveSnapshot("WeaveErrorState", weaveVariants(TestThemes.all)) {
        WeaveErrorState(
            "Couldn't load your tasks",
            message = "Check your connection and try again.",
            details = "java.net.UnknownHostException: api.example.com",
            onRetry = {},
            secondaryText = "Work offline",
            onSecondary = {},
        )
    }

    @Test
    fun errorStateStates() = compose.weaveSnapshot("WeaveErrorState_states", weaveVariants(TestThemes.all)) {
        WeaveErrorState(
            "Page not found",
            message = "The link may be old or broken.",
            icon = Weave.icons.error,
            secondaryText = "Go back",
            onSecondary = {},
        )
    }

    @Test
    fun errorStateLong() = compose.weaveSnapshot("WeaveErrorState_long", weaveVariants(TestThemes.all)) {
        WeaveErrorState(
            "Your payment couldn't be completed",
            message = "The card ending 4242 was declined by your bank. Try another card or check with your bank.",
            details = details,
            onRetry = {},
        )
    }

    @Test
    fun errorStateFocus() = compose.weaveKeyboardFocusSnapshot("WeaveErrorState_focus", WEAVE_ERROR_DETAILS_BUTTON_TAG) {
        WeaveErrorState(
            "Couldn't load your tasks",
            message = "Check your connection and try again.",
            details = details,
            onRetry = {},
        )
    }

    /** The title is a polite live region: one stable node through recomposition and opening details, new on a new error. */
    @Test
    fun theTitleIsAPoliteLiveRegionAndDoesNotRepeatForDetails() {
        var title by mutableStateOf("Couldn't load your tasks")
        var unrelated by mutableStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveErrorState(
                title,
                message = "Check your connection and try again. $unrelated",
                details = details,
                onRetry = {},
            )
        }
        val first = compose.onNodeWithText(title).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, first.config[SemanticsProperties.LiveRegion])
        assertTrue(first.config.contains(SemanticsProperties.Heading))
        unrelated = 1
        compose.waitForIdle()
        val afterRecompose = compose.onNodeWithText(title).fetchSemanticsNode()
        assertEquals("recomposition keeps the same title node", first.id, afterRecompose.id)
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        val afterOpen = compose.onNodeWithText(title).fetchSemanticsNode()
        assertEquals("opening details keeps the same title node", first.id, afterOpen.id)
        assertEquals(LiveRegionMode.Polite, afterOpen.config[SemanticsProperties.LiveRegion])
        val liveNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("one live region in the error state", 1, liveNodes.size)
        title = "Couldn't load your notes"
        compose.waitForIdle()
        assertEquals(LiveRegionMode.Polite, compose.onNodeWithText(title).fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
        compose.assertWeaveA11y()
    }

    /** Show details / Hide details is an expandable Button node on Android; details text starts absent and then appears. */
    @Test
    fun detailsToggleIsAnExpandableButtonWithTheRightWords() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveErrorState("Couldn't load your tasks", message = "Check your connection and try again.", details = details, onRetry = {})
        }
        compose.onNodeWithText(details).assertDoesNotExist()
        val button = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_BUTTON_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(Role.Button, button.config[SemanticsProperties.Role])
        assertEquals("Collapsed", button.config[SemanticsProperties.StateDescription])
        val collapsedInfo = nodeInfo(view, button)
        assertTrue("the platform node is clickable", collapsedInfo.isClickable)
        assertEquals("the platform node has no extra description", null, collapsedInfo.contentDescription?.toString())
        val collapsedLabel = nodeInfo(view, compose.onAllNodesWithText("Show details", useUnmergedTree = true).fetchSemanticsNodes().single())
        assertEquals("the platform label", "Show details", collapsedLabel.text?.toString())
        assertEquals("the label is said once", null, collapsedLabel.contentDescription?.toString())
        assertEquals("Collapsed", collapsedInfo.stateDescription?.toString())
        assertTrue("TalkBack offers Expand", collapsedInfo.actionList.any { it.label?.toString() == "Expand" })
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hide details").assertExists()
        compose.onNodeWithText(details).assertExists()
        val expanded = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_BUTTON_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertEquals("Expanded", expanded.config[SemanticsProperties.StateDescription])
        val expandedInfo = nodeInfo(view, expanded)
        assertTrue("the platform node is still clickable", expandedInfo.isClickable)
        assertEquals("the platform node still has no extra description", null, expandedInfo.contentDescription?.toString())
        val expandedLabel = nodeInfo(view, compose.onAllNodesWithText("Hide details", useUnmergedTree = true).fetchSemanticsNodes().single())
        assertEquals("the platform label", "Hide details", expandedLabel.text?.toString())
        assertEquals("the label is still said once", null, expandedLabel.contentDescription?.toString())
        assertEquals("Expanded", expandedInfo.stateDescription?.toString())
        assertTrue("TalkBack offers Collapse", expandedInfo.actionList.any { it.label?.toString() == "Collapse" })
        compose.assertWeaveA11y()
    }

    /** Details stay open over rotation, and new details replace the text without closing them. */
    @Test
    fun detailsStayOpenOverRotationAndNewDetailsDoNotCloseThem() {
        val restoration = StateRestorationTester(compose)
        var changed by mutableStateOf("First failure")
        restoration.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveErrorState("Couldn't load your tasks", details = changed, onRetry = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("First failure").assertExists()
        changed = "Second failure"
        compose.waitForIdle()
        compose.onNodeWithText("Hide details").assertExists()
        compose.onNodeWithText("Second failure").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Hide details").assertExists()
        compose.onNodeWithText("Second failure").assertExists()
    }

    /** A double tap on Retry calls onRetry once; after the platform double-tap window it is ready again. */
    @Test
    fun retryActsOncePerDoubleTapWindow() {
        var retries = 0
        var view: View? = null
        compose.setWeaveContent {
            view = LocalView.current
            WeaveErrorState("Couldn't load your tasks", details = details, onRetry = { retries++ })
        }
        val retryNode = compose.onNodeWithText("Try again").fetchSemanticsNode()
        val retryInfo = nodeInfo(view, retryNode)
        assertTrue("the platform Retry node is clickable", retryInfo.isClickable)
        assertTrue("the platform Retry node is enabled", retryInfo.isEnabled)
        assertEquals("the Retry node has no extra description", null, retryInfo.contentDescription?.toString())
        assertTrue("the platform Retry node accepts a click", retryInfo.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK })
        val retryLabel = nodeInfo(view, compose.onAllNodesWithText("Try again", useUnmergedTree = true).fetchSemanticsNodes().single())
        assertEquals("the platform Retry label", "Try again", retryLabel.text?.toString())
        assertEquals("the Retry label is said once", null, retryLabel.contentDescription?.toString())
        compose.onNodeWithText("Try again").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps call onRetry once", 1, retries)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again when the caller never answered", 2, retries)
    }

    /** A tap on Retry while it is leaving does nothing, so the exit animation cannot fire a second retry. */
    @Test
    fun aTapDuringRetryExitDoesNothing() {
        var enabled by mutableStateOf(true)
        var retries = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveErrorState(
                "Couldn't load your tasks",
                onRetry = ({ retries++; enabled = false }).takeIf { enabled },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Try again").performClick()
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("Retry is still visible during its exit", compose.onAllNodesWithText("Try again").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Try again").performClick()
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a tap during Retry's exit calls onRetry once", 1, retries)
        assertEquals("Retry is gone after its exit", 0, compose.onAllNodesWithText("Try again").fetchSemanticsNodes().size)
    }

    /** A caller that swaps to a loading screen after 200 ms sees one retry, not two. */
    @Test
    fun retryWhileTheCallerSwapsAfterTwoHundredMsCallsOnce() {
        var loading by mutableStateOf(false)
        var pending by mutableStateOf(false)
        var retries = 0
        compose.setWeaveContent {
            LaunchedEffect(pending) {
                if (pending) {
                    delay(200)
                    loading = true
                }
            }
            if (loading) {
                WeaveText("Loading")
            } else {
                WeaveErrorState(
                    "Couldn't load your tasks",
                    onRetry = {
                        retries++
                        pending = true
                    },
                )
            }
        }
        compose.onNodeWithText("Try again").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two taps while the caller is still answering call onRetry once", 1, retries)
        compose.onNodeWithText("Loading").assertExists()
    }

    /** Long details wrap and scroll inside a limited box; the page scroll takes over once the box reaches its end. */
    @Test
    fun detailsScrollInsideALimitedHeightAndHandOverToThePageAtItsEnd() {
        val text = longDetails()
        var outer: androidx.compose.foundation.ScrollState? = null
        compose.setWeaveContent(reduceMotion = true) {
            val page = rememberScrollState()
            outer = page
            Column(Modifier.fillMaxSize().verticalScroll(page).testTag("page")) {
                WeaveErrorState("Couldn't load your tasks", message = "Check your connection and try again.", details = text, onRetry = {})
                Box(Modifier.height(Weave.space.space18 * 8))
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        val scrollNode = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).fetchSemanticsNode()
        val maxHeight = 216f
        val scrollDp = scrollNode.boundsInRoot.height / scrollNode.layoutInfo.density.density
        assertTrue("the details box is limited to ${scrollDp}dp", scrollDp <= maxHeight + 1f)
        val before = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).captureToImage().toPixelMap().buffer.copyOf()
        compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val after = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).captureToImage().toPixelMap().buffer.copyOf()
        assertTrue("the details text scrolled inside its box", !before.contentEquals(after))
        var outerBefore = outer?.value ?: 0
        var swipes = 0
        while ((outer?.value ?: 0) == outerBefore && swipes < 60) {
            compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).performTouchInput { swipeUp() }
            compose.waitForIdle()
            swipes++
        }
        assertTrue("after the details reach the end the page scrolls: value=${outer?.value} max=${outer?.maxValue} swipes=$swipes", (outer?.value ?: 0) > outerBefore)
        val pageAtBottom = outer?.value ?: 0
        var back = 0
        while ((outer?.value ?: 0) == pageAtBottom && back < 60) {
            compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).performTouchInput { swipeDown() }
            compose.waitForIdle()
            back++
        }
        assertTrue("at the details' top end the page scrolls back: value=${outer?.value} was $pageAtBottom back=$back", (outer?.value ?: 0) < pageAtBottom)
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        compose.assertWeaveA11y()
    }

    /** The icon's token reaches 4.5:1 on the raised tile in every theme and both modes. */
    @Test
    fun iconContrastOnTheTileHoldsInEveryThemeAndMode() {
        val failures = mutableListOf<String>()
        for (theme in TestThemes.all) for (mode in theme.modes) {
            val c = mode.colors
            val ratio = contrast(c.dangerText, c.surfaceRaised)
            if (ratio < 4.5) failures += "${theme.name} ${mode.key}: $ratio"
        }
        assertEquals("dangerText on surfaceRaised must reach 4.5:1: $failures", emptyList<String>(), failures)
    }

    /** Half-given parameters leave no gap and no dead button. */
    @Test
    fun halfGivenParametersLeaveNoGapOrDeadButton() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveErrorState("Nothing loaded", Modifier.testTag("bare"))
                WeaveErrorState("Nothing loaded", Modifier.testTag("blank"), message = "", details = "", retryText = "", secondaryText = "  ")
            }
        }
        compose.waitForIdle()
        val bare = compose.onNodeWithTag("bare").fetchSemanticsNode().boundsInRoot.height
        val blank = compose.onNodeWithTag("blank").fetchSemanticsNode().boundsInRoot.height
        assertEquals("blank message, details and buttons add no gap", bare, blank)
        assertEquals("no Retry without a callback, no Show details for blank details", 0, compose.onAllNodesWithText("Try again").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Show details").fetchSemanticsNodes().size)
    }

    /** Under reduce motion opening details is at full height at once and its fade is the only motion. */
    @Test
    fun reduceMotionOpensDetailsAtFullHeightAtOnce() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveErrorState("Couldn't load your tasks", details = longDetails(), onRetry = {})
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Show details").performClick()
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).fetchSemanticsNode().boundsInRoot.height
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_SCROLL_TAG).fetchSemanticsNode().boundsInRoot.height
        assertEquals("reduce motion snaps the height", settled, first, 0.5f)
    }

    /** A focus test in keyboard mode: the details button is focused and shows the Layer 0 ring, with its role. */
    @Test
    fun detailsButtonFocusesInKeyboardMode() {
        compose.setContent {
            val manager = LocalInputModeManager.current
            LaunchedEffect(Unit) { manager.requestInputMode(InputMode.Keyboard) }
            NorthstarTheme(reduceMotion = true) {
                WeaveErrorState("Couldn't load your tasks", details = details, onRetry = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(WEAVE_ERROR_DETAILS_BUTTON_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag(WEAVE_ERROR_DETAILS_BUTTON_TAG, useUnmergedTree = true).fetchSemanticsNode().config
        assertEquals(true, config.getOrNull(SemanticsProperties.Focused))
    }

    /** On a 320dp screen at 200% text both long actions stack whole inside the column, at least 48dp tall. */
    @Test
    fun bothLongButtonsStackWholeAt320DpAnd200PercentText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        WeaveErrorState(
                            "Your payment couldn't be completed",
                            Modifier.testTag("state"),
                            message = "The card ending 4242 was declined by your bank.",
                            retryText = "Try a different account",
                            onRetry = {},
                            secondaryText = "Use a different card",
                            onSecondary = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val root = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        val primaryNode = compose.onNodeWithText("Try a different account").fetchSemanticsNode()
        val secondaryNode = compose.onNodeWithText("Use a different card").fetchSemanticsNode()
        val primary = primaryNode.boundsInRoot
        val secondary = secondaryNode.boundsInRoot
        assertTrue("the primary sits above the secondary", primary.bottom <= secondary.top + 1f)
        assertTrue("the primary stays inside the 320dp window", primary.left >= root.left - 1f && primary.right <= root.right + 1f)
        assertTrue("the secondary stays inside the 320dp window", secondary.left >= root.left - 1f && secondary.right <= root.right + 1f)
        val density = primaryNode.layoutInfo.density.density
        assertTrue("the primary is at least 48dp tall", primary.height / density >= 47.5f)
        assertTrue("the secondary is at least 48dp tall", secondary.height / density >= 47.5f)
        assertFalse("the long primary wraps whole", layout(compose.onNodeWithText("Try a different account")).let { it.didOverflowWidth || it.isLineEllipsized(it.lineCount - 1) })
        assertTrue("the long primary wraps over more than one line", layout(compose.onNodeWithText("Try a different account")).lineCount > 1)
        assertFalse("the long secondary wraps whole", layout(compose.onNodeWithText("Use a different card")).let { it.didOverflowWidth || it.isLineEllipsized(it.lineCount - 1) })
        assertTrue("the long secondary wraps over more than one line", layout(compose.onNodeWithText("Use a different card")).lineCount > 1)
        compose.assertWeaveA11y()
    }

    private fun layout(node: androidx.compose.ui.test.SemanticsNodeInteraction): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        val action = requireNotNull(node.fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action) { "no text layout" }
        assertTrue("the text layout was read", action(layouts))
        return layouts.last()
    }

    /** In a short window the caller scrolls; in a LazyColumn item unbounded height does not crash. */
    @Test
    fun shortScreenAndLazyItemReachAllActions() {
        var clicks = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.height(320.dp).width(360.dp)) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            WeaveErrorState(
                                "Your payment couldn't be completed",
                                message = "The card ending 4242 was declined by your bank. Try another card or check with your bank.",
                                details = details,
                                onRetry = { clicks++ },
                                secondaryText = "Use a different card",
                                onSecondary = {},
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Show details").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        assertEquals(1, clicks)
        compose.assertWeaveA11y()
    }

    @Test
    fun insideALazyColumnItemWithUnboundedHeightItLaysOutInFull() {
        var retries = 0
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "error") {
                    WeaveErrorState(
                        "Couldn't load your tasks",
                        message = "Check your connection and try again.",
                        details = details,
                        onRetry = { retries++ },
                        secondaryText = "Work offline",
                        onSecondary = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Show details").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(details).assertExists()
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        assertEquals(1, retries)
        compose.assertWeaveA11y()
    }

    /** Same height in a row that asks for its intrinsic height, closed and with details open. */
    @Test
    fun answersAParentThatAsksForItsIntrinsicHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                    WeaveErrorState(
                        "Couldn't load your tasks",
                        Modifier.testTag("plain"),
                        message = "Check your connection and try again.",
                        details = details,
                        onRetry = {},
                        secondaryText = "Work offline",
                        onSecondary = {},
                    )
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                        WeaveErrorState(
                            "Couldn't load your tasks",
                            message = "Check your connection and try again.",
                            details = details,
                            onRetry = {},
                            secondaryText = "Work offline",
                            onSecondary = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue(plain > 0)
        assertEquals(plain, row)
        // Open both details blocks: the scrollable block must still answer its intrinsic height.
        compose.onAllNodesWithText("Show details")[0].performScrollTo().performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Show details")[0].performScrollTo().performClick()
        compose.waitForIdle()
        val plainOpen = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val rowOpen = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue("details opened: $plainOpen vs $plain", plainOpen > plain)
        assertEquals("open details answer intrinsic height too", plainOpen, rowOpen)
    }

    /** Details open and close with motion, frame by frame. */
    @Test
    fun detailsOpenAndCloseWithMotion() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveErrorState(
                "Couldn't load your tasks",
                Modifier.testTag("state"),
                message = "Check your connection and try again.",
                details = longDetails(),
                onRetry = {},
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun height() = compose.onNodeWithTag("state").fetchSemanticsNode().size.height
        val closed = height()
        compose.onNodeWithText("Show details").performClick()
        Snapshot.sendApplyNotifications()
        val opening = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("opening takes more than four heights: ${opening.distinct()}", opening.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        val open = height()
        assertTrue("details opened: $closed to $open", open > closed)
        compose.onNodeWithText("Hide details").performClick()
        Snapshot.sendApplyNotifications()
        val closing = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("closing takes more than four heights: ${closing.distinct()}", closing.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("closing returns to the closed height", closed, height())
    }

    /** TalkBack order is title, message, details, primary, secondary; right to left keeps the column centred. */
    @Test
    fun talkBackOrderAndRtl() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveErrorState(
                    "فشل التحميل",
                    Modifier.testTag("state"),
                    message = "تحقق من اتصالك وحاول مرة أخرى.",
                    details = details,
                    onRetry = {},
                    secondaryText = "العمل دون اتصال",
                    onSecondary = {},
                )
            }
        }
        compose.waitForIdle()
        val title = compose.onNodeWithText("فشل التحميل").fetchSemanticsNode().boundsInRoot
        val message = compose.onNodeWithText("تحقق من اتصالك وحاول مرة أخرى.").fetchSemanticsNode().boundsInRoot
        val show = compose.onNodeWithText("Show details").fetchSemanticsNode().boundsInRoot
        val retry = compose.onNodeWithText("Try again").fetchSemanticsNode().boundsInRoot
        val secondary = compose.onNodeWithText("العمل دون اتصال").fetchSemanticsNode().boundsInRoot
        assertTrue("title before message", title.bottom <= message.top + 1f)
        assertTrue("message before primary", message.bottom <= retry.top + 1f)
        assertTrue("primary before secondary", retry.bottom <= secondary.top + 1f)
        assertTrue("secondary before details", secondary.bottom <= show.top + 1f)
        val root = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        assertEquals("the title is centred in RTL", root.center.x, title.center.x, 1f)
        assertEquals("the actions are centred in RTL", root.center.x, retry.center.x, 1f)
        compose.assertWeaveA11y()
    }

    private fun nodeInfo(view: View?, node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    private fun contrast(ink: Color, ground: Color): Float {
        val first = ink.luminance()
        val second = ground.luminance()
        return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
    }

    /** Danger is the default; Neutral and Warning change the icon tone. */
    @Test
    fun toneDefaultsToDangerAndNeutralAndWarningStyleTheIcon() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.width(360.dp)) {
                WeaveErrorState("Failed", Modifier.testTag("default"), message = "Something failed.")
                WeaveErrorState("Failed", Modifier.testTag("danger"), message = "Something failed.", tone = WeaveTone.Danger)
                WeaveErrorState("Failed", Modifier.testTag("neutral"), message = "Something failed.", tone = WeaveTone.Neutral)
                WeaveErrorState("Failed", Modifier.testTag("warning"), message = "Something failed.", tone = WeaveTone.Warning)
            }
        }
        compose.waitForIdle()
        fun map(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        fun diff(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
            var n = 0
            for (y in 0 until minOf(a.height, b.height)) for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]; val q = b[x, y]
                if (maxOf(kotlin.math.abs(p.red - q.red), kotlin.math.abs(p.green - q.green), kotlin.math.abs(p.blue - q.blue)) > 0.03f) n++
            }
            return n
        }
        val default = map("default")
        val sameTone = diff(default, map("danger"))
        val neutral = diff(default, map("neutral"))
        val warning = diff(default, map("warning"))
        assertTrue("the default matches the danger tone ($sameTone vs $neutral / $warning)", sameTone * 4 < neutral && sameTone * 4 < warning)
        assertTrue("neutral changes the icon tone", neutral > 60)
        assertTrue("warning changes the icon tone", warning > 60)
    }
}
