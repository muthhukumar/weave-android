package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** The dialog: its window, its exit, its heading, the button that confirms, and what it holds while it works. */
@RunWith(RobolectricTestRunner::class)
class WeaveDialogTest {
    @get:Rule val compose = createComposeRule()

    /** The dialog as it is used most: a destructive confirmation with a body, at both font scales. */
    @Test
    fun dialogWindow() = compose.weaveWindowSnapshot("WeaveDialog", weaveVariants(TestThemes.all)) {
        WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", onConfirm = {}, danger = true)
    }

    @Test
    fun dialogIcon() = compose.weaveWindowSnapshot("WeaveDialog/icon", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDialog(
            true, {}, "Delete project?",
            text = "Its 12 tasks go too.",
            confirmText = "Delete",
            onConfirm = {},
            danger = true,
            checkboxLabel = "Also delete its backups",
            icon = Weave.icons.delete,
        )
    }

    /** The confirm button is the disabled state of its own [WeaveButton]: the spinner says what is happening. */
    @Test
    fun dialogLoading() = compose.weaveWindowSnapshot("WeaveDialog/loading", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDialog(
            true, {}, "Deleting project",
            text = "Its 12 tasks go too.",
            confirmText = "Delete",
            onConfirm = {},
            danger = true,
            checkboxLabel = "Also delete its backups",
            checked = true,
            confirmLoading = true,
            icon = Weave.icons.delete,
        )
    }

    /** A body longer than a phone held on its side at the largest font: it scrolls, the title and buttons stay. */
    @Test
    fun dialogLong() = compose.weaveWindowSnapshot(
        "WeaveDialog/long",
        weaveVariants(TestThemes.all, fontScales = listOf(2f), widths = listOf(WeaveTestWidth.PhoneLandscape)),
    ) {
        WeaveDialog(
            true, {}, "Delete this project and everything in it?",
            text = LONG_TEXT,
            confirmText = "Delete everything",
            dismissText = "Keep everything",
            onConfirm = {},
            danger = true,
            checkboxLabel = "I understand this cannot be undone",
        )
    }

    /** Every modal window leaves the system's window animation and dim off: the scrim and the motion are Weave's. */
    @Test
    fun overlayWindowsTurnOffSystemAnimationAndDim() {
        var which by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(which == 0, {}, "Dialog")
                WeaveSheet(which == 1, {}, title = "Sheet") {}
                WeaveFullScreenSheet(which == 2, {}, "Full", null, {}) {}
            }
        }
        for (i in 0..2) {
            which = i
            compose.waitForIdle()
            val attributes = ShadowDialog.getLatestDialog().window!!.attributes
            assertEquals("window animation of overlay $i", 0, attributes.windowAnimations)
            assertEquals("dim of overlay $i", 0f, attributes.dimAmount, 0f)
        }
    }

    /**
     * A closing dialog plays its exit: its window stays up while the card fades and shrinks a little, frame by
     * frame, and only goes once it is invisible. It never slides.
     */
    @Test
    fun dialogStaysMountedThroughItsExit() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveDialog(visible, { visible = false }, "Delete project?", Modifier.testTag("card")) }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val rest = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        visible = false
        Snapshot.sendApplyNotifications()
        val exit = mutableListOf<Rect>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodesWithTag("card").fetchSemanticsNodes().singleOrNull()?.let { exit += it.boundsInRoot }
        }
        assertTrue("only ${exit.size} exit frames", exit.size >= 8)
        compose.onNodeWithTag("card").assertDoesNotExist()
        for (frame in exit) {
            assertEquals("stays centred", rest.center.y, frame.center.y, 1f)
            assertTrue("scales to ${frame.width / rest.width}", frame.width / rest.width in 0.965f..1.001f)
        }
        assertTrue("shrinks as it leaves", exit.last().width < rest.width)
    }

    /** A window that says Back is not its business swallows the press: the window stays and nothing is dismissed. */
    @Test
    fun aWindowWithDismissOnBackOffSwallowsBack() {
        var dismissed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOverlayWindow(true, { dismissed++ }, dismissOnBack = false) { transition ->
                    WeaveScrimAndPanel(transition, null, Alignment.Center, Weave.motion.dialog()) {
                        WeaveSurface(Modifier.size(120.dp).testTag("card")) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        pressBack()
        compose.waitForIdle()
        assertEquals(0, dismissed)
        compose.onNodeWithTag("card").assertExists()
    }

    @Test
    fun backReachesOnDismissRequestByDefault() {
        var dismissed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOverlayWindow(true, { dismissed++ }) { transition ->
                    WeaveScrimAndPanel(transition, null, Alignment.Center, Weave.motion.dialog()) { WeaveText("Body") }
                }
            }
        }
        compose.waitForIdle()
        pressBack()
        assertEquals(1, dismissed)
    }

    /** The frame a closing window leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingDialogLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveDialog(visible, { visible = false }, "Delete project?") } }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        visible = false
        Snapshot.sendApplyNotifications()
        assertEquals(13, framesUntilGone(isDialog()))
    }

    private fun framesUntilGone(window: SemanticsMatcher): Int {
        var frames = 0
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        return frames
    }

    @Test
    fun dialogConfirms() {
        var confirmed = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = { confirmed = true }, danger = true)
            }
        }
        compose.onNodeWithText("Its tasks go too.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)
    }

    // ---- while the confirm is working ----------------------------------------------------------------

    /** Back does nothing at all while the work runs, and is not queued for the moment it finishes. */
    @Test
    fun backDoesNothingWhileTheConfirmIsLoading() {
        var visible by mutableStateOf(true)
        var loading by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(visible, { visible = false }, "Deleting project", confirmText = "Delete", confirmLoading = loading)
            }
        }
        compose.waitForIdle()
        pressBack()
        compose.waitForIdle()
        assertTrue("the dialog is still open", visible)
        compose.onNodeWithText("Deleting project").assertExists()
        loading = false
        compose.waitForIdle()
        assertTrue("the swallowed press was not remembered", visible)
        pressBack()
        compose.waitForIdle()
        assertFalse("the next Back closes it", visible)
    }

    /** The scrim and the dismiss button are inert too: the only way out is the caller ending the work. */
    @Test
    fun theScrimAndTheDismissButtonDoNothingWhileLoading() {
        var dismissed = 0
        var loading by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, { dismissed++ }, "Deleting project", confirmText = "Delete", confirmLoading = loading)
            }
        }
        compose.waitForIdle()
        compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        compose.waitForIdle()
        assertEquals("the scrim did nothing", 0, dismissed)
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals("the dismiss button did nothing", 0, dismissed)
        loading = false
        compose.waitForIdle()
        compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        compose.waitForIdle()
        assertEquals("the same tap on the scrim dismisses once the work is done", 1, dismissed)
    }

    /** An error ends the work without closing the dialog: every way out and every action works again. */
    @Test
    fun loadingThatFinishesWithoutClosingGivesEverythingBack() {
        var loading by mutableStateOf(true)
        var dismissed = 0
        var confirmed = 0
        var ticked by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(
                    true,
                    { dismissed++ },
                    "Delete project?",
                    confirmText = "Delete",
                    onConfirm = { confirmed++ },
                    confirmLoading = loading,
                    checkboxLabel = "Also delete backups",
                    checked = ticked,
                    onCheckedChange = { ticked = it },
                )
            }
        }
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals("a loading button takes no taps", 0, confirmed)
        loading = false
        compose.waitForIdle()
        compose.onNodeWithText("Cancel").assertIsEnabled()
        compose.onNodeWithText("Also delete backups").performClick()
        compose.waitForIdle()
        assertTrue("the checkbox is a checkbox again", ticked)
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(1, confirmed)
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun confirmRespectsConfirmEnabled() {
        var enabled by mutableStateOf(false)
        var confirmed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", confirmText = "Delete", onConfirm = { confirmed++ }, confirmEnabled = enabled)
            }
        }
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(0, confirmed)
        enabled = true
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsEnabled()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(1, confirmed)
    }

    /** The checkbox is part of the answer the dialog is waiting for, so it cannot be changed meanwhile. */
    @Test
    fun theCheckboxIsDisabledWhileLoading() {
        var checked by mutableStateOf(false)
        var loading by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(
                    true, {}, "Delete project?",
                    confirmText = "Delete",
                    confirmLoading = loading,
                    checkboxLabel = "Also delete backups",
                    checked = checked,
                    onCheckedChange = { checked = it },
                )
            }
        }
        compose.onNodeWithText("Also delete backups").assertIsNotEnabled()
        compose.onNodeWithText("Also delete backups").performClick()
        compose.waitForIdle()
        assertFalse(checked)
        loading = false
        compose.waitForIdle()
        compose.onNodeWithText("Also delete backups").performClick()
        compose.waitForIdle()
        assertTrue(checked)
    }

    /** Working never changes the button's width: the spinner stands where the leading icon was, or over the label. */
    @Test
    fun confirmLoadingKeepsTheConfirmButtonItsSize() {
        var loading by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", confirmText = "Delete", danger = true, confirmLoading = loading)
            }
        }
        val before = compose.onNodeWithText("Delete").fetchSemanticsNode().boundsInRoot
        loading = true
        compose.waitForIdle()
        val after = compose.onNodeWithText("Delete").fetchSemanticsNode().boundsInRoot
        assertEquals(before.width, after.width, 0.5f)
        assertEquals(before.height, after.height, 0.5f)
        compose.onNodeWithText("Delete").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading"))
    }

    // ---- closing keeps what it showed ----------------------------------------------------------------

    /**
     * Callers clear the title, the text, the icon and the loading state in the same frame as `visible = false`.
     * The card keeps all of it until its window is gone: the same height, the same words, the same spinner.
     */
    @Test
    fun closingKeepsTheTitleTheTextTheIconAndTheLoading() {
        var visible by mutableStateOf(true)
        var title by mutableStateOf("Delete project?")
        var text by mutableStateOf<String?>("Its 12 tasks go too.")
        var hasIcon by mutableStateOf(true)
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(
                    visible, { visible = false }, title, Modifier.testTag("card"),
                    text = text,
                    confirmText = "Delete",
                    danger = true,
                    confirmLoading = loading,
                    icon = if (hasIcon) Weave.icons.delete else null,
                )
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val rest = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        title = ""
        text = null
        hasIcon = false
        loading = false
        visible = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val leaving = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        assertEquals("the icon is still in the card", rest.height, leaving.height, 0.5f)
        compose.onNodeWithText("Delete project?").assertExists()
        compose.onNodeWithText("Its 12 tasks go too.").assertExists()
        compose.onNodeWithText("Delete").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading"))
        val titles = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("the window still has its title", "Delete project?", titles.single().config[SemanticsProperties.PaneTitle])
    }

    /**
     * The red button stays red while the exit plays: the confirm action's danger look is read from the same held
     * value as its haptic, and it still plays reject on the way out.
     */
    @Test
    fun closingKeepsTheRedButton() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        var visible by mutableStateOf(true)
        var danger by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveDialog(visible, { visible = false }, "Delete project?", confirmText = "Delete", danger = danger)
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        visible = false
        danger = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        played.clear()
        compose.onNodeWithText("Delete").performSemanticsAction(SemanticsActions.OnClick) { it() }
        assertEquals(listOf(HapticFeedbackType.Reject), played)
    }

    // ---- long content and long labels ----------------------------------------------------------------

    /** A body taller than the screen scrolls; the title above it and the buttons under it stay where they are. */
    @Test
    fun longContentScrollsWhileTheTitleAndButtonsStay() {
        var density = Density(1f)
        compose.setContent {
            density = LocalDensity.current
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    WeaveDialog(
                        true, {}, "Delete project?", Modifier.testTag("card"),
                        text = LONG_TEXT,
                        confirmText = "Delete",
                        danger = true,
                        checkboxLabel = "Also delete backups",
                    )
                }
            }
        }
        compose.waitForIdle()
        // The test window is 360 × 640 dp at mdpi, and the card's bounds include the gutter it is inset by.
        val window = 640f
        val card = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        assertTrue("the dialog fits the window: ${card.top}…${card.bottom}", card.top >= 0f && card.bottom <= window + 0.5f)
        compose.onNodeWithText("Delete project?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsDisplayed()
        val scroller = compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes()
        assertEquals("the body is the one thing that scrolls", 1, scroller.size)
        val before = compose.onNodeWithText(LONG_TEXT).fetchSemanticsNode().boundsInRoot
        compose.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val after = compose.onNodeWithText(LONG_TEXT).fetchSemanticsNode().boundsInRoot
        assertTrue("the body scrolled: ${before.top} then ${after.top}", after.top < before.top)
        compose.onNodeWithText("Delete project?").assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsDisplayed()
        assertEquals("scrolling moves nothing else", card.height, compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot.height, 0.5f)
    }

    /** Labels that no longer fit side by side stack, confirm on top, rather than ending in an ellipsis. */
    @Test
    fun longLabelsStackTheButtonsInsteadOfCuttingThem() {
        compose.setContent {
            val density = LocalDensity.current
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    WeaveDialog(
                        true, {}, "Delete this project?", Modifier.testTag("card"),
                        text = "Its tasks go too.",
                        confirmText = "Delete everything",
                        dismissText = "Keep everything",
                        danger = true,
                    )
                }
            }
        }
        compose.waitForIdle()
        val confirm = compose.onNodeWithText("Delete everything").fetchSemanticsNode().boundsInRoot
        val dismiss = compose.onNodeWithText("Keep everything").fetchSemanticsNode().boundsInRoot
        assertTrue("the confirm is above: ${confirm.top} ${dismiss.top}", confirm.bottom <= dismiss.top + 0.5f)
        assertEquals("both take the whole width", dismiss.width, confirm.width, 0.5f)
        assertFalse("the confirm label is cut", isCut("Delete everything"))
        assertFalse("the dismiss label is cut", isCut("Keep everything"))
    }

    /** Each button gets half the width: one long label beside a short one must fit its half, not only the sum. */
    @Test
    fun oneLongLabelBesideAShortOneIsNotCut() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveDialog(true, {}, "Delete?", confirmText = "Delete all my projects", dismissText = "No") } }
        compose.waitForIdle()
        assertFalse("the long label is cut", isCut("Delete all my projects"))
    }

    /** Two quick taps confirm once: the second lands on a dialog that is already on its way out. */
    @Test
    fun aSecondTapWhileItClosesDoesNothing() {
        var open by mutableStateOf(true)
        var confirmed = 0
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveDialog(open, { open = false }, "Delete?", confirmText = "Delete", onConfirm = { confirmed++; open = false }) } }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Delete").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Delete").performClick()
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(1, confirmed)
    }

    /** At the default font scale the two buttons sit side by side, each half the width, exactly as they always have. */
    @Test
    fun normalLabelsSitSideBySideAtEqualWidth() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", Modifier.testTag("card"), text = "Its tasks go too.", confirmText = "Delete", danger = true)
            }
        }
        compose.waitForIdle()
        val confirm = compose.onNodeWithText("Delete").fetchSemanticsNode().boundsInRoot
        val dismiss = compose.onNodeWithText("Cancel").fetchSemanticsNode().boundsInRoot
        assertEquals("one line of buttons", dismiss.top, confirm.top, 0.5f)
        assertTrue("the confirm is on the end", confirm.left > dismiss.right)
        assertEquals(dismiss.width, confirm.width, 0.5f)
    }

    // ---- what a screen reader gets -------------------------------------------------------------------

    /** The title is the dialog's heading and its pane title, read once; the icon beside it says nothing. */
    @Test
    fun theTitleIsAHeadingAndThePaneTitleAndTheIconIsSilent() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", danger = true, icon = Weave.icons.delete)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Delete project?").assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        compose.onAllNodesWithText("Delete project?").assertCountEquals(1)
        val titled = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("the window is called after its title", "Delete project?", titled.single().config[SemanticsProperties.PaneTitle])
        val images = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("the icon is decoration and has no node", images.isEmpty())
    }

    /**
     * What Android's own nodes report, not only Compose's semantics: the window is called after its title, every
     * control that cannot be used says it is disabled, the working confirm says what it is doing after its label, and
     * every control is at least 48 dp.
     */
    @Test
    fun thePlatformNodesSayWhatTheDialogIsDoing() {
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(
                    true, {}, "Delete project?",
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    confirmLoading = true,
                    checkboxLabel = "Also delete backups",
                    content = { view = LocalView.current },
                )
            }
        }
        compose.waitForIdle()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the dialog window has no accessibility provider" }
        fun info(text: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithText(text).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for \"$text\" is not in the tree" }
        }

        val title = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true).fetchSemanticsNodes().single()
        assertEquals("Delete project?", requireNotNull(provider.createAccessibilityNodeInfo(title.id)).paneTitle?.toString())

        val confirm = info("Delete")
        assertEquals("the label is not repeated into a description", null, confirm.contentDescription?.toString())
        assertEquals("the state follows it", "Loading", confirm.stateDescription?.toString())
        assertFalse("a working confirm cannot be used", confirm.isEnabled)
        val dismiss = info("Cancel")
        assertFalse("a dismiss button beside it cannot be used either", dismiss.isEnabled)
        assertEquals("and it says nothing extra", null, dismiss.stateDescription?.toString())

        val checkbox = info("Also delete backups")
        assertFalse("the checkbox cannot be changed meanwhile", checkbox.isEnabled)

        for (text in listOf("Delete", "Cancel", "Also delete backups")) {
            val bounds = android.graphics.Rect()
            info(text).getBoundsInScreen(bounds)
            assertTrue(text + " is at least 48 dp tall: " + bounds.height(), bounds.height() >= 48)
        }
    }

    @Test
    fun everyStatePassesTheAccessibilityRules() {
        var hasIcon by mutableStateOf(false)
        var danger by mutableStateOf(false)
        var loading by mutableStateOf(false)
        var checkbox by mutableStateOf<String?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(
                    true, {}, "Delete project?",
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    danger = danger,
                    icon = if (hasIcon) Weave.icons.delete else null,
                    confirmLoading = loading,
                    checkboxLabel = checkbox,
                )
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        hasIcon = true
        danger = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
        checkbox = "Also delete backups"
        compose.waitForIdle()
        compose.assertWeaveA11y()
        loading = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    // ---- motion --------------------------------------------------------------------------------------

    /** Turning the confirm's work on while the dialog is still arriving settles where it would have anyway. */
    @Test
    fun changingTheLoadingStateMidAnimationSettlesWhereItAlwaysDoes() {
        var loading by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveDialog(
                    true, {}, "Delete project?", Modifier.testTag("card"),
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    danger = true,
                    confirmLoading = loading,
                )
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        loading = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(2_000)
        val working = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Delete").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading"))
        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        val done = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        assertEquals("no width change", done.width, working.width, 0.5f)
        assertEquals("no height change", done.height, working.height, 0.5f)
    }

    /** Under reduce motion the card is at its size at once: it fades, it never grows into place. */
    @Test
    fun reduceMotionPutsTheCardAtItsSizeWithoutAMove() {
        var visible by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(visible, { visible = false }, "Delete project?", Modifier.testTag("card"), text = "Its 12 tasks go too.", confirmText = "Delete")
            }
        }
        compose.mainClock.advanceTimeByFrame()
        visible = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val early = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        assertEquals(settled.width, early.width, 0.5f)
        assertEquals(settled.height, early.height, 0.5f)
    }

    private fun pressBack() {
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
    }

    /** True when the label is cut off rather than wrapped: its last line ends in an ellipsis. */
    private fun isCut(text: String): Boolean {
        val layouts = mutableListOf<TextLayoutResult>()
        val action = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.GetTextLayoutResult) ?: return false
        action.action?.invoke(layouts)
        val layout = layouts.last()
        return layout.isLineEllipsized(layout.lineCount - 1)
    }
}

private const val LONG_TEXT =
    "This removes the project, its twelve tasks, the four notes pinned to it and the three files its people " +
        "shared with each other. Anyone who was working in it loses their place, and the links people keep to it " +
        "open an empty page. Backups run for thirty days, after which nothing can be brought back. If you only " +
        "want it out of the way for now, archive it instead and keep everything."
