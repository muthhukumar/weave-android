package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.WeaveVariant
import com.muthukumar.weave.testing.WeaveVariantContent
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** WeaveOnboardingFlow: pages, Skip, Next/Finish, Back, state, motion, right-to-left, layout and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveOnboardingFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    // region snapshots

    @Test
    fun default() = compose.weaveSnapshot("WeaveOnboardingFlow", weaveVariants(TestThemes.all)) {
        OnboardingVisual()
    }

    @Test
    fun middlePage() = compose.captureOnboarding("middle_", weaveVariants(TestThemes.all), clicks = 1) {
        OnboardingVisual()
    }

    @Test
    fun lastPage() = compose.captureOnboarding("last_", weaveVariants(TestThemes.all), clicks = 2) {
        OnboardingVisual()
    }

    @Config(qualifiers = "w891dp-h411dp-mdpi")
    @Test
    fun adaptiveLandscape() = compose.captureOnboarding(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.PhoneLandscape)),
        clicks = 0,
    ) {
        OnboardingVisual()
    }

    @Config(qualifiers = "w673dp-h841dp-mdpi")
    @Test
    fun adaptiveFoldable() = compose.captureOnboarding(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Foldable)),
        clicks = 0,
    ) {
        OnboardingVisual()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun adaptiveTablet() = compose.captureOnboarding(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
        clicks = 0,
    ) {
        OnboardingVisual()
    }

    @Config(qualifiers = "w320dp-h608dp-mdpi")
    @Test
    fun narrow() = compose.captureOnboarding(
        "narrow_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
        clicks = 0,
    ) {
        WeaveOnboardingFlow(
            steps = listOf(
                WeaveOnboardingStep(
                    title = "பட்ஜெட்",
                    message = "₹18,500 மீதம் உள்ளது. बिल समय पर चुकाएँ.",
                    bullets = listOf(
                        WeaveBullet(Weave.icons.receipt, "बिल जोड़ें"),
                        WeaveBullet(Weave.icons.wallet, "₹18,500 बचे हैं"),
                    ),
                ),
                WeaveOnboardingStep(title = "Plan ahead"),
            ),
            onFinish = {},
        )
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveOnboardingFlow", ONBOARDING_PRIMARY_TAG) {
        OnboardingVisual()
    }

    // endregion

    // region navigation and actions

    @Test
    fun buttonGoesByHeadingPageKeepsItsWidthAndFinishesOnTheLastPage() {
        var finishes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page", message = "First message"),
                    WeaveOnboardingStep("Second page", message = "Second message"),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = { finishes++ },
            )
        }
        compose.waitForIdle()
        val nextWidth = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot.width
        compose.onNodeWithText("Next").assertExists()
        compose.onNodeWithText("Get started").assertDoesNotExist()

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("page 2 is visible", 1, compose.visibleTextCount("Second page"))
        assertEquals("the heading page is not the last yet", 1, compose.visibleTextCount("Next"))
        compose.onNodeWithText("Next").assertExists()
        assertEquals(
            "Next keeps its width",
            nextWidth,
            compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot.width,
            0.5f,
        )

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("page 3 is visible", 1, compose.visibleTextCount("Last page"))
        compose.onNodeWithText("Get started").assertExists()
        assertEquals(
            "Get started has the same width as Next",
            nextWidth,
            compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot.width,
            0.5f,
        )
        assertEquals("nothing finished before the last tap", 0, finishes)

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("Finish calls onFinish once", 1, finishes)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickTapsOnNextGoTwoPagesAndNeverPastLastNorFinishEarly() {
        compose.mainClock.autoAdvance = false
        var finishes = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page"),
                    WeaveOnboardingStep("Second page"),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = { finishes++ },
            )
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        val primary = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG)
        primary.performClick()
        primary.performClick()
        primary.performClick()
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the third quick tap is ignored while the last page arrives", 0, finishes)
        assertEquals("two taps landed on the last page", 1, compose.visibleTextCount("Last page"))
        assertEquals("the second page is no longer current", 0, compose.visibleTextCount("Second page"))
        assertEquals("the heading page is the last", 1, compose.visibleTextCount("Get started"))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("a tap once settled finishes", 1, finishes)
    }

    @Test
    fun tapWhileThePagerIsStillHeadingToLastDoesNotFinish() {
        compose.mainClock.autoAdvance = false
        var finishes = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("First page"), WeaveOnboardingStep("Last page")),
                onFinish = { finishes++ },
            )
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag(ONBOARDING_PAGER_TAG).performTouchInput {
            swipeLeft(startX = width * 0.85f, endX = width * 0.15f, durationMillis = 1_000)
        }
        // The pager heads for the last page while the fling is still running; the button already says Get started,
        // but a tap must wait until the page has settled instead of finishing by accident.
        var tapped = false
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val onHeadingLast = compose.visibleTextCount("Get started") == 1
            if (onHeadingLast && !tapped) {
                val before = compose.textLeft("Last page")
                tapped = true
                compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
                compose.mainClock.advanceTimeByFrame()
                val after = compose.textLeft("Last page")
                assertTrue("the pager was still moving when tapped: $before -> $after", before > 0f && kotlin.math.abs(before - after) > 0.5f)
            }
        }
        assertTrue("the button said Get started during the fling", tapped)
        assertEquals("a tap during the fling does not finish", 0, finishes)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("the last page settled", 1, compose.visibleTextCount("Last page"))
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("once settled the tap finishes", 1, finishes)
    }

    @Test
    fun twoQuickTapsOnFinishAndSkipCallOnceAndWorkAgainLater() {
        compose.mainClock.autoAdvance = false
        var finishes = 0
        var skips = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("First page"), WeaveOnboardingStep("Last page")),
                onFinish = { finishes++ },
                onSkip = { skips++ },
            )
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        val skip = compose.onNodeWithTag(ONBOARDING_SKIP_TAG)
        skip.performClick()
        skip.performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps on Skip call onSkip once", 1, skips)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        skip.performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("after the double-tap time Skip works again", 2, skips)

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        val finish = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG)
        finish.performClick()
        finish.performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps on Finish call onFinish once", 1, finishes)
        assertEquals("Skip taps never called onFinish", 2, skips)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        finish.performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("after the double-tap time Finish works again", 2, finishes)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun skipDefaultsToOnFinish() {
        var finishes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("First page"), WeaveOnboardingStep("Last page")),
                onFinish = { finishes++ },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_SKIP_TAG).performClick()
        compose.waitForIdle()
        assertEquals("the default Skip calls onFinish", 1, finishes)
    }

    @Test
    fun skipIsHiddenOnTheLastPageKeepsItsRoomAndWorksWithoutIt() {
        var skipAction by mutableStateOf<(() -> Unit)?>({ })
        var skips = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page"),
                    WeaveOnboardingStep("Second page"),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = {},
                onSkip = skipAction?.let { { skips++ } },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_SKIP_TAG).assertExists()
        val pagerWithSkip = compose.onNodeWithTag(ONBOARDING_PAGER_TAG).fetchSemanticsNode().boundsInRoot.height
        val primaryWithSkip = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("the last page is showing", 1, compose.visibleTextCount("Last page"))
        assertEquals("Skip has left the tree", 0, compose.onAllNodesWithTag(ONBOARDING_SKIP_TAG).fetchSemanticsNodes().size)
        assertEquals("Skip is not read", 0, compose.visibleTextCount("Skip"))
        assertEquals(
            "Skip keeps its room so the pager does not change height",
            pagerWithSkip,
            compose.onNodeWithTag(ONBOARDING_PAGER_TAG).fetchSemanticsNode().boundsInRoot.height,
            0.5f,
        )
        val primaryOnLast = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the action keeps its place", primaryWithSkip.top, primaryOnLast.top, 0.5f)
        assertEquals("the action keeps its height", primaryWithSkip.height, primaryOnLast.height, 0.5f)

        // Back to the first page: Skip returns and still works.
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_SKIP_TAG).assertExists()
        compose.onNodeWithTag(ONBOARDING_SKIP_TAG).performClick()
        compose.waitForIdle()
        assertEquals("Skip still calls its callback", 1, skips)

        // With onSkip = null Skip is never there and its room is given back to the pager.
        compose.runOnIdle { skipAction = null }
        compose.waitForIdle()
        assertEquals("no Skip with onSkip = null", 0, compose.onAllNodesWithTag(ONBOARDING_SKIP_TAG).fetchSemanticsNodes().size)
        assertEquals("no Skip words", 0, compose.visibleTextCount("Skip"))
        val pagerWithoutSkip = compose.onNodeWithTag(ONBOARDING_PAGER_TAG).fetchSemanticsNode().boundsInRoot.height
        assertTrue("the pager takes Skip's room", pagerWithoutSkip > pagerWithSkip + 1f)
        assertEquals(
            "the action stays at the bottom",
            primaryWithSkip.bottom,
            compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot.bottom,
            0.5f,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun oneStepShowsNoDotsAndItsOnlyButtonFinishes() {
        var finishes = 0
        var skips = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("Only page")),
                onFinish = { finishes++ },
                onSkip = { skips++ },
                finishText = "Start now",
            )
        }
        compose.waitForIdle()
        assertEquals("no dots for one page", 0, compose.onAllNodesWithTag(ONBOARDING_DOTS_TAG).fetchSemanticsNodes().size)
        compose.onNodeWithText("Start now").assertExists()
        compose.onNodeWithText("Next").assertDoesNotExist()
        assertEquals("Skip is not shown on the only and last page", 0, compose.visibleTextCount("Skip"))
        compose.onNodeWithText("Start now").performClick()
        compose.waitForIdle()
        assertEquals("the single button calls onFinish once", 1, finishes)
        assertEquals("Skip did not run", 0, skips)
        compose.onNodeWithContentDescription("Page 1 of 1", useUnmergedTree = true).assertDoesNotExist() // one page: there is nothing to count
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyStepsShowNothingAndNeverCallOnFinish() {
        var finishes = 0
        var skips = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = emptyList(),
                onFinish = { finishes++ },
                onSkip = { skips++ },
            )
        }
        compose.waitForIdle()
        assertEquals("nothing is clickable", 0, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        assertEquals("no dots", 0, compose.onAllNodesWithTag(ONBOARDING_DOTS_TAG).fetchSemanticsNodes().size)
        assertEquals("onFinish is never called by itself", 0, finishes)
        assertEquals("onSkip is never called by itself", 0, skips)
        compose.assertWeaveA11y()
    }

    // endregion

    // region back, state and steps

    @Test
    fun backGoesToPreviousPageAndTheFirstPageLeavesBackToTheApp() {
        var appBacks = 0
        compose.runOnUiThread {
            compose.activity.onBackPressedDispatcher.addCallback(
                compose.activity,
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        appBacks++
                    }
                },
            )
        }
        var finishes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page"),
                    WeaveOnboardingStep("Second page"),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = { finishes++ },
            )
        }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("the first page does not handle Back", 1, appBacks)
        assertEquals("still on the first page", 1, compose.visibleTextCount("First page"))

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("on the last page", 1, compose.visibleTextCount("Last page"))

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("Back goes to the previous page", 1, compose.visibleTextCount("Second page"))
        assertEquals("Back is handled by the flow, not the app", 1, appBacks)
        compose.onNodeWithText("Next").assertExists()
        assertEquals("Back never calls onFinish", 0, finishes)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("Back again returns to the first page", 1, compose.visibleTextCount("First page"))
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("the first page hands Back to the app again", 2, appBacks)
        compose.assertWeaveA11y()
    }

    @Test
    fun currentPageSurvivesRotationAndTwoSavedStateRestores() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveOnboardingFlow(
                    steps = listOf(
                        WeaveOnboardingStep("First page"),
                        WeaveOnboardingStep("Second page"),
                        WeaveOnboardingStep("Last page"),
                    ),
                    onFinish = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals(1, compose.visibleTextCount("Last page"))
        compose.onNodeWithText("Get started").assertExists()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("the last page survives the first restore", 1, compose.visibleTextCount("Last page"))
        compose.onNodeWithText("Get started").assertExists()
        compose.onNodeWithContentDescription("Page 3 of 3", useUnmergedTree = true).assertExists()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("the last page survives the second restore", 1, compose.visibleTextCount("Last page"))
        compose.onNodeWithText("Get started").assertExists()
        compose.onNodeWithContentDescription("Page 3 of 3", useUnmergedTree = true).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun shrinkingStepsKeepThePageInRangeAndEmptyStepsStopTheFlow() {
        var steps by mutableStateOf(
            listOf(
                WeaveOnboardingStep("First page"),
                WeaveOnboardingStep("Second page"),
                WeaveOnboardingStep("Last page"),
            ),
        )
        var finishes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = steps,
                onFinish = { finishes++ },
                finishText = "Done",
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals(1, compose.visibleTextCount("Last page"))

        compose.runOnIdle { steps = listOf(WeaveOnboardingStep("First page")) }
        compose.waitForIdle()
        assertEquals("the page is clamped to the remaining step", 1, compose.visibleTextCount("First page"))
        compose.onNodeWithText("Done").assertExists()
        assertEquals("one step has no dots", 0, compose.onAllNodesWithTag(ONBOARDING_DOTS_TAG).fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Page 1 of 1", useUnmergedTree = true).assertDoesNotExist() // one page: there is nothing to count
        assertEquals("shrinking steps never calls onFinish", 0, finishes)

        compose.runOnIdle { steps = emptyList() }
        compose.waitForIdle()
        assertEquals("nothing is clickable with no steps", 0, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        assertEquals("still no onFinish", 0, finishes)
        compose.assertWeaveA11y()
    }

    // endregion

    // region accessibility, motion and layout

    @Test
    fun titleIsHeadingLiveRegionAnnouncesThePageAndNeighbourPagesAreHiddenAndNotFocusable() {
        compose.setWeaveContent(reduceMotion = true) {
            val inputMode = LocalInputModeManager.current
            LaunchedEffect(Unit) { inputMode.requestInputMode(InputMode.Keyboard) }
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page", message = "First message"),
                    WeaveOnboardingStep(
                        title = "Second page",
                        illustration = {
                            WeaveButton("Page two action", {}, Modifier.testTag("page2-action"))
                        },
                    ),
                ),
                onFinish = {},
            )
        }
        compose.waitForIdle()
        val firstTitle = compose.onAllNodesWithText("First page", useUnmergedTree = true).fetchSemanticsNodes()
            .single { !it.hiddenFromA11y() }
        assertTrue("the first title is a heading", firstTitle.config.getOrNull(SemanticsProperties.Heading) != null)
        assertEquals("the first page is visible", 1, compose.visibleTextCount("First page"))
        assertEquals("the neighbour page is hidden from TalkBack", 0, compose.visibleTextCount("Second page"))
        val live = compose.onNodeWithContentDescription("Page 1 of 2", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, live.config[SemanticsProperties.LiveRegion])
        val hiddenLines = compose.weaveProbe().lines().filter { "Second page" in it }
        assertTrue("the hidden page is NOT OFFERED to Android: $hiddenLines", hiddenLines.isNotEmpty() && hiddenLines.any { "NOT OFFERED" in it })
        assertFalse("the hidden action is not focusable yet", compose.focusTag("page2-action"))

        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("the second page is now visible", 1, compose.visibleTextCount("Second page"))
        assertEquals("the first page is now hidden", 0, compose.visibleTextCount("First page"))
        val secondTitle = compose.onAllNodesWithText("Second page", useUnmergedTree = true).fetchSemanticsNodes()
            .single { !it.hiddenFromA11y() }
        assertTrue("the second title is a heading", secondTitle.config.getOrNull(SemanticsProperties.Heading) != null)
        compose.onNodeWithContentDescription("Page 2 of 2", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("page2-action", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertTrue("the current page's action can take focus", compose.focusTag("page2-action"))
        compose.assertWeaveA11y()
    }

    @Test
    fun equalStepTitlesAndDuplicateBulletTextsDoNotCrash() {
        compose.setWeaveContent(reduceMotion = true) {
            val duplicateBullets = listOf(
                WeaveBullet(Weave.icons.bell, "Same reminder"),
                WeaveBullet(Weave.icons.bell, "Same reminder"),
            )
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("Welcome", bullets = duplicateBullets),
                    WeaveOnboardingStep("Welcome", bullets = duplicateBullets),
                ),
                onFinish = {},
            )
        }
        compose.waitForIdle()
        assertTrue(
            "duplicate bullets on the current page are all there",
            compose.onAllNodesWithText("Same reminder", useUnmergedTree = true).fetchSemanticsNodes()
                .count { !it.hiddenFromA11y() } >= 2,
        )
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.waitForIdle()
        assertEquals("the second equal title is now the current page", 1, compose.visibleTextCount("Welcome"))
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSnapsPagesWithoutSliding() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveOnboardingFlow(
                steps = listOf(markerStep("First page"), WeaveOnboardingStep("Second page")),
                onFinish = {},
            )
        }
        compose.weaveFrames(10) { }
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        val lefts = compose.weaveFrames(20) { compose.markerLeft() }
        assertTrue("page 0 leaves: $lefts", lefts.isNotEmpty())
        assertEquals("no sliding frames under reduce motion: $lefts", 1, lefts.drop(1).distinct().size)
        assertEquals("the second page is shown", 1, compose.visibleTextCount("Second page"))
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun normalMotionSlidesPagesOverMoreThanFourFrames() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveOnboardingFlow(
                steps = listOf(markerStep("First page"), WeaveOnboardingStep("Second page")),
                onFinish = {},
            )
        }
        compose.weaveFrames(10) { }
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        val lefts = compose.weaveFrames(40) { compose.markerLeft() }
        assertTrue("pages slide through more than four positions: $lefts", lefts.distinct().size > 4)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun aFingerInterruptsThePageTurnTwiceAndNextStillWorks() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page"),
                    WeaveOnboardingStep("Second page"),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = {},
            )
        }
        compose.weaveFrames(10) { }
        repeat(2) { turn ->
            compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
            repeat(4) { compose.mainClock.advanceTimeByFrame() }
            compose.onNodeWithTag(ONBOARDING_PAGER_TAG).performTouchInput { swipeRight() }
            compose.mainClock.advanceTimeBy(600)
            compose.weaveFrames(10) { }
            assertEquals("the finger brought the flow back to page 1 on turn $turn", 1, compose.visibleTextCount("First page"))
            assertEquals("Next is offered again on turn $turn", 1, compose.visibleTextCount("Next"))
        }
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
        compose.mainClock.advanceTimeBy(600)
        compose.weaveFrames(10) { }
        assertEquals("after two interruptions Next still moves on", 1, compose.visibleTextCount("Second page"))
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun rightToLeftMirrorsSwipeSkipEdgeAndDots() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveOnboardingFlow(
                    steps = listOf(
                        WeaveOnboardingStep("First page"),
                        WeaveOnboardingStep("Second page"),
                        WeaveOnboardingStep("Last page"),
                    ),
                    onFinish = {},
                )
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("weave-screen").fetchSemanticsNode().boundsInRoot
        val skipLtr = compose.onNodeWithTag(ONBOARDING_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        val dotsLtr = compose.onNodeWithTag(ONBOARDING_DOTS_TAG).captureToImage().asAndroidBitmap()
        assertTrue("Skip sits at the right end in LTR", skipLtr.center.x > screen.center.x)

        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val skipRtl = compose.onNodeWithTag(ONBOARDING_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("Skip sits at the left end in RTL", skipRtl.center.x < screen.center.x)
        val dotsRtl = compose.onNodeWithTag(ONBOARDING_DOTS_TAG).captureToImage().asAndroidBitmap()
        val ltrCentre = dotsLtr.inkCentreX()
        val rtlCentre = dotsRtl.inkCentreX()
        assertTrue("the active first dot is left of centre in LTR: $ltrCentre", ltrCentre < dotsLtr.width / 2f)
        assertTrue("the active first dot is right of centre in RTL: $rtlCentre", rtlCentre > dotsRtl.width / 2f)
        assertEquals("the dots mirror across the centre", dotsLtr.width - 1 - ltrCentre, rtlCentre, 3f)

        // In RTL the next page is revealed by swiping to the right.
        compose.onNodeWithTag(ONBOARDING_PAGER_TAG).performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals("swiping right in RTL goes to the next page", 1, compose.visibleTextCount("Second page"))
        compose.onNodeWithContentDescription("Page 2 of 3", useUnmergedTree = true).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun focusTestShowsTheRingInKeyboardModeAndTheNodeIsFocused() {
        var inputMode = InputMode.Touch
        compose.setWeaveContent(reduceMotion = true) {
            val manager = LocalInputModeManager.current
            inputMode = manager.inputMode
            LaunchedEffect(manager) { manager.requestInputMode(InputMode.Keyboard) }
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("First page"), WeaveOnboardingStep("Last page")),
                onFinish = {},
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertEquals("keyboard input mode", InputMode.Keyboard, inputMode)
        val focused = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Focused)
        assertEquals("the primary button is focused", true, focused)
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG, useUnmergedTree = true).assertIsFocused()
        compose.assertWeaveA11y()
    }

    @Test
    fun insetsKeepContentClearOfBarsAndCutout() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveOnboardingFlow(
                steps = listOf(
                    WeaveOnboardingStep("First page", message = "Long enough message for checking insets."),
                    WeaveOnboardingStep("Last page"),
                ),
                onFinish = {},
                modifier = Modifier.testTag("onboarding-screen"),
            )
        }
        compose.waitForIdle()
        fun px(value: Int) = (value * density).toInt()
        val navigationBars = WindowInsets.Type.navigationBars()
        val systemBars = WindowInsets.Type.systemBars()
        val cutout = WindowInsets.Type.displayCutout()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBars, Insets.of(0, px(24), 0, px(24))).setVisible(systemBars, true)
                .setInsets(cutout, Insets.of(px(36), 0, 0, 0)).setVisible(cutout, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("onboarding-screen").fetchSemanticsNode().boundsInRoot
        val pager = compose.onNodeWithTag(ONBOARDING_PAGER_TAG).fetchSemanticsNode().boundsInRoot
        val primary = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val skip = compose.onNodeWithTag(ONBOARDING_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        val status = px(24).toFloat()
        val cutoutPx = px(36).toFloat()
        assertTrue("Skip clears the status bar: ${skip.top}", skip.top >= screen.top + status - 0.5f)
        assertTrue("Skip clears the cutout: ${skip.left}", skip.left >= screen.left + cutoutPx - 0.5f)
        assertTrue("the pager clears the cutout: ${pager.left}", pager.left >= screen.left + cutoutPx - 0.5f)
        assertTrue("the button clears the navigation bar: ${primary.bottom}", primary.bottom <= screen.bottom - status + 0.5f)
        assertWeaveA11y()
    }

    @Test
    fun wideWindowsCapAndCentreTheFlowIncludingTheButton() {
        var maxContent = 0f
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            density = LocalDensity.current.density
            maxContent = Weave.size.contentMaxWidth.value
            WeaveOnboardingFlow(
                steps = listOf(WeaveOnboardingStep("First page"), WeaveOnboardingStep("Last page")),
                onFinish = {},
                modifier = Modifier.testTag("onboarding-screen"),
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("onboarding-screen").fetchSemanticsNode().boundsInRoot
        val primary = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val screenWidthDp = screen.width / density
        val primaryWidthDp = primary.width / density
        assertTrue("the window is wide: $screenWidthDp dp", screenWidthDp > 1000f)
        assertTrue("the flow stays inside the content width: $primaryWidthDp vs $maxContent", primaryWidthDp <= maxContent + 1f)
        assertEquals("the flow is centred in the window", screen.center.x, primary.center.x, 3f)
        compose.assertWeaveA11y()
    }

    @Test
    fun longTamilHindiAndRupeeTextAtDoubleFontOnNarrowPhone() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            density = current.density
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Box(Modifier.width(320.dp).height(608.dp)) {
                    WeaveOnboardingFlow(
                        steps = listOf(
                            WeaveOnboardingStep(
                                title = "அனைத்து ரூபாய்களையும் கண்காணிக்கவும்",
                                message = "உங்கள் குடும்ப பட்ஜெட்டை ஒரே இடத்தில் வைத்திருங்கள். ₹18,500 மீதம் உள்ளது.",
                                bullets = listOf(
                                    WeaveBullet(Weave.icons.receipt, "बिल को कुछ सेकंड में जोड़ें"),
                                    WeaveBullet(Weave.icons.wallet, "इस महीने ₹18,500 बचे हैं"),
                                    WeaveBullet(Weave.icons.users, "பங்கேற்க அனன்யாவை அழைக்கவும்"),
                                ),
                            ),
                            WeaveOnboardingStep("Last page"),
                        ),
                        onFinish = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        assertTrue(density > 0f)
        assertEquals(1, compose.visibleTextCount("அனைத்து ரூபாய்களையும் கண்காணிக்கவும்"))
        assertTrue(
            "Tamil, Hindi and rupee copy is present",
            compose.onAllNodesWithText("₹18,500", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("बिल को कुछ सेकंड में जोड़ें", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
        )
        // The page scrolls so taller content can be brought into view while the button stays put.
        val titleBefore = compose.onAllNodesWithText("அனைத்து ரூபாய்களையும் கண்காணிக்கவும்", useUnmergedTree = true)
            .fetchSemanticsNodes().first().boundsInRoot.top
        val primaryBefore = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("weave-onboarding-page-0", useUnmergedTree = true).performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).assertExists()
        val titleAfter = compose.onAllNodesWithText("அனைத்து ரூபாய்களையும் கண்காணிக்கவும்", useUnmergedTree = true)
            .fetchSemanticsNodes().first().boundsInRoot.top
        assertTrue("the tall page scrolls up: $titleBefore -> $titleAfter", titleAfter < titleBefore - 1f)
        val primaryAfter = compose.onNodeWithTag(ONBOARDING_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the button stays in place while the page scrolls", primaryBefore.bottom, primaryAfter.bottom, 0.5f)
        compose.assertWeaveA11y()
    }

    // endregion

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }

    private fun assertWeaveA11y() {
        compose.assertWeaveA11y()
    }

    private fun markerStep(title: String) = WeaveOnboardingStep(
        title = title,
        illustration = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(80.dp).testTag("motion-marker"))
            }
        },
    )

    @Composable
    private fun OnboardingVisual() {
        WeaveOnboardingFlow(
            steps = listOf(
                WeaveOnboardingStep(
                    title = "Know where every rupee goes",
                    message = "Track your household budget in one place, from sabzi to school fees.",
                    illustration = { OnboardingArt(Weave.icons.wallet) },
                    bullets = listOf(
                        WeaveBullet(Weave.icons.receipt, "Add a bill in seconds"),
                        WeaveBullet(Weave.icons.wallet, "See ₹18,500 left for the month"),
                        WeaveBullet(Weave.icons.users, "Share the budget with family"),
                    ),
                ),
                WeaveOnboardingStep(
                    title = "Plan ahead",
                    message = "Set limits for groceries and rent.",
                    bullets = listOf(
                        WeaveBullet(Weave.icons.chartPie, "Set budgets"),
                        WeaveBullet(Weave.icons.target, "Save ₹50,000"),
                        WeaveBullet(Weave.icons.receipt, "बिल का हिसाब"),
                    ),
                ),
                WeaveOnboardingStep(
                    title = "Never miss a due date",
                    bullets = listOf(
                        WeaveBullet(Weave.icons.bell, "Reminders two days before"),
                        WeaveBullet(Weave.icons.calendar, "EMI and bill dates in one list"),
                    ),
                ),
            ),
            onFinish = {},
        )
    }

    @Composable
    private fun OnboardingArt(icon: ImageVector) {
        WeaveSurface(
            Modifier.fillMaxWidth(),
            shape = Weave.shapes.container,
            ground = Weave.colors.accentSubtle,
            contentAlignment = Alignment.Center,
        ) {
            WeaveIcon(
                icon,
                contentDescription = null,
                tint = Weave.colors.accent,
                modifier = Modifier.padding(Weave.space.space4),
                size = Weave.size.iconXl,
            )
        }
    }
}

/**
 * Captures [variants] of the onboarding flow into `src/test/snapshots/WeaveOnboardingFlow/` with a file-name
 * prefix, optionally advancing [clicks] pages first. Used for the middle and last pages, the other window sizes
 * and the narrow 200 % page, which do not share the first page's file names.
 */
private fun SemanticsNode.hiddenFromA11y(): Boolean {
    var node: SemanticsNode? = this
    while (node != null) {
        if (!node.layoutInfo.isPlaced) return true
        if (node.boundsInRoot.isEmpty) return true
        val config = node.config
        if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
            config.getOrNull(SemanticsProperties.InvisibleToUser) != null
        ) return true
        node = node.parent
    }
    return false
}

private fun ComposeContentTestRule.visibleTextCount(text: String): Int =
    onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().count { !it.hiddenFromA11y() }

private fun ComposeContentTestRule.focusTag(tag: String): Boolean =
    onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().any {
        it.config.getOrNull(SemanticsProperties.Focused) == true
    }

private fun ComposeContentTestRule.markerLeft(): Float =
    onNodeWithTag("motion-marker", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left

private fun ComposeContentTestRule.textLeft(text: String): Float =
    onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.left

/** The horizontal centre of the inked pixels (dots on the mode's ground), used to see the dots mirror. */
private fun android.graphics.Bitmap.inkCentreX(): Float {
    val ground = getPixel(0, 0)
    var weight = 0.0
    var sum = 0.0
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = getPixel(x, y)
            if (pixel == ground) continue
            val delta = kotlin.math.abs((pixel shr 16 and 0xFF) - (ground shr 16 and 0xFF)) +
                kotlin.math.abs((pixel shr 8 and 0xFF) - (ground shr 8 and 0xFF)) +
                kotlin.math.abs((pixel and 0xFF) - (ground and 0xFF))
            if (delta > 8) {
                weight += delta
                sum += x * delta
            }
        }
    }
    return if (weight == 0.0) width / 2f else (sum / weight).toFloat()
}

private fun ComposeContentTestRule.captureOnboarding(
    prefix: String,
    variants: List<WeaveVariant>,
    clicks: Int,
    content: @Composable () -> Unit,
) {
    var current by mutableStateOf(variants.first())
    setContent {
        WeaveVariantContent(current) {
            key(current) { content() }
        }
    }
    for (variant in variants) {
        current = variant
        waitForIdle()
        repeat(clicks) {
            onNodeWithTag(ONBOARDING_PRIMARY_TAG).performClick()
            waitForIdle()
        }
        onNodeWithTag("weave-snapshot").captureRoboImage(
            "src/test/snapshots/WeaveOnboardingFlow/$prefix${variant.id}.png",
            roborazziOptions = WeaveRoborazziOptions,
        )
    }
}
