package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.dp
import android.graphics.Insets
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeInfo
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveBottomActionBar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveMarkdown
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The detail screen: its states, hero title, menu, bottom bar, insets, scrolling and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun content() = compose.weaveSnapshot("WeaveDetailScreen", weaveVariants(TestThemes.all)) {
        DetailVisual(WeaveScreenStatus.Content)
    }

    @Test
    fun loading() = compose.weaveSnapshot("WeaveDetailScreen_loading", weaveVariants(TestThemes.all)) {
        DetailVisual(WeaveScreenStatus.Loading)
    }

    @Test
    fun empty() = compose.weaveSnapshot("WeaveDetailScreen_empty", weaveVariants(TestThemes.all)) {
        DetailVisual(WeaveScreenStatus.Empty)
    }

    @Test
    fun error() = compose.weaveSnapshot("WeaveDetailScreen_error", weaveVariants(TestThemes.all)) {
        DetailVisual(WeaveScreenStatus.Error)
    }

    @Test
    fun offline() = compose.weaveSnapshot("WeaveDetailScreen_offline", weaveVariants(TestThemes.all)) {
        DetailVisual(WeaveScreenStatus.Offline)
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveDetailScreen_adaptive",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        DetailVisual(WeaveScreenStatus.Content)
    }

    @Test
    fun narrow() = compose.weaveSnapshot(
        "WeaveDetailScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        Box(Modifier.width(320.dp).height(608.dp)) { DetailVisual(WeaveScreenStatus.Content) }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveDetailScreen_focus", "edit-action") {
        DetailVisual(WeaveScreenStatus.Content, actionTag = "edit-action")
    }

    @Test
    fun changingStatusCrossFadesAndKeepsListScrollPosition() {
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = false) {
            WeaveDetailScreen(
                title = "Project",
                onBack = {},
                status = status,
                hero = { WeaveHeroHeader("Project") },
                content = {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4))
                    }
                },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        compose.waitForIdle()
        compose.onNodeWithText("Row 20").assertExists()
        val before = compose.onNodeWithText("Row 20").getBoundsInRoot()
        compose.runOnIdle { status = WeaveScreenStatus.Offline }
        compose.waitForIdle()
        compose.onNodeWithText("Offline").assertExists()
        compose.onNodeWithText("Row 20").assertExists()
        compose.onNodeWithText("Row 21").assertExists()
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        compose.waitForIdle()
        val after = compose.onNodeWithText("Row 20").getBoundsInRoot()
        assertEquals("the same row keeps its place", before.top.value, after.top.value, 1f)
        assertEquals(before.left.value, after.left.value, 1f)

        // The outgoing body stays for frames while it fades out instead of being cut.
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { status = WeaveScreenStatus.Empty }
        val oldFrames = compose.weaveFrames(30) {
            onAllNodesWithText("Row 20", useUnmergedTree = true).fetchSemanticsNodes().size
        }
        assertTrue("the old content starts visible in the tree", oldFrames.first() > 0)
        assertTrue("and stays composed while it fades: " + oldFrames.take(8), oldFrames.take(8).count { it > 0 } >= 2)
        assertEquals("and leaves once the fade is over", 0, oldFrames.last())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Nothing here yet").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun topBarStaysTheSameNodeAndBackWorksInEveryStatus() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var backs by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Project",
                onBack = { backs++ },
                status = status,
                actions = { WeaveButton("Save", {}) },
                menu = { dismiss -> WeaveMenuItem("Delete", { dismiss() }) },
                skeleton = { WeaveText("Skeleton") },
                content = { item(key = "body") { WeaveText("Loaded body") } },
            )
        }
        compose.waitForIdle()
        val titleId = compose.onNodeWithText("Project").fetchSemanticsNode().id
        val backId = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().id
        val moreId = compose.onNodeWithContentDescription("More actions").fetchSemanticsNode().id
        for (s in WeaveScreenStatus.entries) {
            compose.runOnIdle { status = s }
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitForIdle()
            assertEquals("Back is the same node in " + s, backId, compose.onNodeWithContentDescription("Back").fetchSemanticsNode().id)
            assertEquals("the title is the same node in " + s, titleId, compose.onNodeWithText("Project").fetchSemanticsNode().id)
            assertEquals("More actions is the same node in " + s, moreId, compose.onNodeWithContentDescription("More actions").fetchSemanticsNode().id)
            compose.assertWeaveA11y()
        }
        assertEquals("Back works in every status", WeaveScreenStatus.entries.size, backs)
    }

    @Test
    fun loadingKeepsBarTitleAndBackShowsTheSkeletonAndHidesBottomBar() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var backs by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Project",
                onBack = { backs++ },
                status = status,
                hero = { WeaveHeroHeader("Project") },
                skeleton = { WeaveText("Loading shape", Modifier.testTag("skeleton")) },
                bottomBar = {
                    WeaveBottomActionBar(
                        modifier = Modifier.testTag("bottom-bar"),
                        actions = { WeaveButton("Act", {}) },
                    )
                },
                content = { item(key = "body") { WeaveText("Loaded body") } },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Project").assertExists()
        compose.onNodeWithTag("skeleton").assertExists()
        compose.onNodeWithTag("bottom-bar").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
        compose.assertWeaveA11y()
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        compose.waitForIdle()
        compose.onNodeWithTag("skeleton").assertDoesNotExist()
        compose.onNodeWithTag("bottom-bar").assertExists()
        compose.onNodeWithText("Loaded body").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyAndErrorShowTheirStatesAndRetryAndBackWork() {
        var status by mutableStateOf(WeaveScreenStatus.Empty)
        var retries by mutableIntStateOf(0)
        var backs by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Project",
                onBack = { backs++ },
                status = status,
                onRetry = { retries++ },
                content = { item(key = "body") { WeaveText("Loaded body") } },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Nothing here yet").assertExists()
        compose.onNodeWithText("This page has no content yet.").assertExists()
        compose.assertWeaveA11y()
        compose.runOnIdle { status = WeaveScreenStatus.Error }
        compose.waitForIdle()
        compose.onNodeWithText("Couldn't load this page").assertExists()
        compose.onNodeWithText("Check your connection and try again.").assertExists()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals(1, retries)
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
    }

    @Test
    fun titleFadesInWhenTheHeroScrollsUnderAndOutWhenItReturns() {
        compose.setWeaveContent(reduceMotion = false) {
            WeaveDetailScreen(
                title = "Project Alpha",
                onBack = {},
                hero = { WeaveHeroHeader("Project Alpha", subtitle = "Kumar Traders") },
                content = {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4))
                    }
                },
            )
        }
        compose.waitForIdle()
        // At rest the hero carries the title; the bar's title is hidden from accessibility.
        assertEquals("said once at rest", 1, visibleTextNodes("Project Alpha"))
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        val heroTitle = visibleNodes("Project Alpha").single().boundsInRoot
        assertTrue("the hero title sits below the bar", heroTitle.top > back.bottom)

        // A fast fling takes the hero under the bar.
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val afterFling = visibleNodes("Project Alpha")
        assertEquals("said once after scrolling", 1, afterFling.size)
        assertTrue("the bar title is at the top", afterFling.single().boundsInRoot.top < back.bottom)

        // A programmatic jump to the far end also leaves the bar title in place.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        compose.waitForIdle()
        assertEquals("said once after a jump", 1, visibleTextNodes("Project Alpha"))
        compose.assertWeaveA11y()

        // Scrolling back to the very top brings the hero title back and hides the bar's.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.waitForIdle()
        assertEquals("said once again at the top", 1, visibleTextNodes("Project Alpha"))
        val returned = visibleNodes("Project Alpha").single().boundsInRoot
        assertTrue("the hero title is back below the bar", returned.top > back.bottom)
        compose.assertWeaveA11y()
    }

    @Test
    fun androidAccessibilitySaysTheTitleOnceAndKeepsControlsReachable() {
        var view: android.view.View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveDetailScreen(
                title = "Project Alpha",
                onBack = {},
                hero = { WeaveHeroHeader("Project Alpha", subtitle = "Kumar Traders") },
                actions = { WeaveButton("Save", {}, enabled = false) },
                menu = { dismiss -> WeaveMenuItem("Delete", { dismiss() }) },
                content = {
                    items((1..30).toList(), key = { it }) { i ->
                        WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4))
                    }
                },
            )
        }
        compose.waitForIdle()
        assertEquals("the title is said once on Android at rest", 1, androidTextCount(view, "Project Alpha"))
        val backInfo = nodeInfo(view, compose.onNodeWithContentDescription("Back").fetchSemanticsNode())
        assertTrue("Back is clickable on Android", backInfo.isClickable)
        assertTrue(backInfo.isEnabled)
        val moreInfo = nodeInfo(view, compose.onNodeWithContentDescription("More actions").fetchSemanticsNode())
        assertTrue("More actions is clickable on Android", moreInfo.isClickable)
        val saveNode = compose.onNode(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        assertEquals("the disabled Save button is the one disabled node", true, saveNode.config.getOrNull(SemanticsProperties.Disabled) != null)
        assertFalse("the disabled Save button is disabled on Android", nodeInfo(view, saveNode).isEnabled)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        compose.waitForIdle()
        assertEquals("the title is said once on Android after scrolling", 1, androidTextCount(view, "Project Alpha"))
        compose.assertWeaveA11y()
    }

    @Test
    fun titleFollowsAHeroThatChangesItsHeight() {
        var tall by mutableStateOf(false)
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveDetailScreen(
                title = "Project Alpha",
                onBack = {},
                hero = {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveHeroHeader("Project Alpha")
                        if (tall) {
                            Box(Modifier.fillMaxWidth().height(400.dp).testTag("extra-hero"))
                        }
                    }
                },
                content = {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4))
                    }
                },
            )
        }
        compose.waitForIdle()
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        val heroTitle = visibleNodes("Project Alpha").single().boundsInRoot
        val scrollBy = (heroTitle.bottom - back.bottom) + 40f * density
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, bottom - 20f))
            moveBy(Offset(0f, -scrollBy))
            up()
        }
        compose.waitForIdle()
        val afterScroll = visibleNodes("Project Alpha")
        assertEquals("one title after scrolling", 1, afterScroll.size)
        assertTrue("it is the bar title", afterScroll.single().boundsInRoot.top < back.bottom)

        // The hero grows below its title: the title is still under the bar, so the bar keeps it.
        compose.runOnIdle { tall = true }
        compose.waitForIdle()
        val afterGrowth = visibleNodes("Project Alpha")
        assertEquals("one title when the hero grew", 1, afterGrowth.size)
        assertTrue("the bar keeps the title while the hero title stays above", afterGrowth.single().boundsInRoot.top < back.bottom)

        // Shrinking it again changes nothing.
        compose.runOnIdle { tall = false }
        compose.waitForIdle()
        val afterShrink = visibleNodes("Project Alpha")
        assertEquals("one title when the hero shrank", 1, afterShrink.size)
        assertTrue("the bar keeps the title", afterShrink.single().boundsInRoot.top < back.bottom)
    }

    @Test
    fun theBarWaitsForTheHerosTitleWhenAHalfScrolledHeroChangesItsHeight() {
        var tall by mutableStateOf(false)
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveDetailScreen(title = "Project Alpha", onBack = {}, hero = { PhotoHero(tall) }, content = { rows() })
        }
        compose.waitForIdle()
        drag(150f * density)
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        assertTrue("the hero still says the title", visibleNodes("Project Alpha").single().boundsInRoot.top > back.bottom)
        compose.runOnIdle { tall = true }
        compose.waitForIdle()
        drag(20f * density)
        val title = visibleNodes("Project Alpha").single().boundsInRoot
        assertTrue("it still does after the hero grew: $title", title.top > back.bottom)
    }

    @Test
    fun theTitleIsSaidAfterRotationWhileTheHeroIsHalfUnderTheBar() {
        val restoration = StateRestorationTester(compose)
        var density = 1f
        restoration.setContent {
            density = LocalDensity.current.density
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveDetailScreen(title = "Project Alpha", onBack = {}, hero = { PhotoHero(tall = true) }, content = { rows() })
            }
        }
        compose.waitForIdle()
        drag(330f * density)
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        assertTrue("the bar says the title", visibleNodes("Project Alpha").single().boundsInRoot.top < back.bottom)
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue("and still does after the rotation", visibleNodes("Project Alpha").single().boundsInRoot.top < back.bottom)
    }

    @Test
    fun aHeroButtonStaysReachableWhileTheBarSaysTheTitle() {
        var view: android.view.View? = null
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            view = androidx.compose.ui.platform.LocalView.current
            density = LocalDensity.current.density
            WeaveDetailScreen(
                title = "Project Alpha",
                onBack = {},
                hero = {
                    Column {
                        WeaveHeroHeader("Project Alpha")
                        Box(Modifier.height(300.dp))
                        WeaveButton("Share hero", {})
                    }
                },
                content = { rows() },
            )
        }
        compose.waitForIdle()
        drag(200f * density)
        assertEquals("the title is said once", 1, androidTextCount(view, "Project Alpha"))
        assertEquals("and the button is still there", 1, androidTextCount(view, "Share hero"))
    }

    @Test
    fun aSectionMayUseAnyKey() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(title = "T", hero = { WeaveHeroHeader("Hero") }, content = { item(key = "headline") { WeaveText("Mine") } })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Mine").assertExists()
    }

    @Composable
    private fun PhotoHero(tall: Boolean) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(200.dp))
            WeaveHeroHeader("Project Alpha")
            Box(Modifier.fillMaxWidth().height(if (tall) 400.dp else 10.dp))
        }
    }

    private fun androidx.compose.foundation.lazy.LazyListScope.rows() {
        items((1..60).toList(), key = { it }) { i -> WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4)) }
    }

    private fun drag(distance: Float) {
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, bottom - 20f))
            moveBy(Offset(0f, -distance), delayMillis = 400)
            advanceEventTime(400)
            up()
        }
        compose.waitForIdle()
    }

    @Test
    fun withoutAHeroTheBarTitleIsThereFromTheStart() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "No hero page",
                onBack = {},
                content = { item(key = "body") { WeaveText("Body") } },
            )
        }
        compose.waitForIdle()
        assertEquals(1, visibleTextNodes("No hero page"))
        val title = visibleNodes("No hero page").single()
        assertTrue(title.config.getOrNull(SemanticsProperties.Heading) != null)
        compose.assertWeaveA11y()
    }

    @Test
    fun titleSurvivesRotationWhileScrolled() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveDetailScreen(
                    title = "Project Alpha",
                    onBack = {},
                    hero = { WeaveHeroHeader("Project Alpha") },
                    content = {
                        items((1..40).toList(), key = { it }) { i ->
                            WeaveText("Row " + i, Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4))
                        }
                    },
                )
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(12)
        compose.waitForIdle()
        val before = visibleNodes("Project Alpha")
        assertEquals(1, before.size)
        assertTrue("the bar title is shown before rotation", before.single().boundsInRoot.top < 120f)
        val titleTopBefore = before.single().boundsInRoot.top
        val rowBefore = compose.onNodeWithText("Row 13").getBoundsInRoot()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        val after = visibleNodes("Project Alpha")
        assertEquals("the title is said once after rotation", 1, after.size)
        assertTrue("the bar title is still shown after rotation", after.single().boundsInRoot.top < 120f)
        assertEquals("the bar title did not jump after rotation", titleTopBefore, after.single().boundsInRoot.top, 1f)
        val rowAfter = compose.onNodeWithText("Row 13").getBoundsInRoot()
        assertEquals("the list scroll position survived rotation", rowBefore.top.value, rowAfter.top.value, 1f)
    }

    @Test
    fun menuOpensFromMoreActionsAndClosesBeforeItsActionRuns() {
        var menuClicks by mutableIntStateOf(0)
        var dialogOpen by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Project",
                onBack = {},
                menu = { dismiss ->
                    WeaveMenuItem(
                        "Delete",
                        onClick = {
                            dismiss()
                            menuClicks++
                            dialogOpen = true
                        },
                        danger = true,
                    )
                },
                content = { item(key = "body") { WeaveText("Body") } },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertExists()
        compose.assertWeaveA11y()
        // Two quick taps on the choice act once.
        compose.onNodeWithText("Delete").performTouchInput {
            click()
            advanceEventTime(50)
            click()
        }
        compose.waitForIdle()
        assertEquals(1, menuClicks)
        compose.onNodeWithText("Delete").assertDoesNotExist()
        assertTrue(dialogOpen)
        compose.assertWeaveA11y()
    }

    @Test
    fun actionTakesKeyboardFocus() {
        var inputModeManager: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            inputModeManager = LocalInputModeManager.current
            WeaveDetailScreen(
                title = "Project",
                onBack = {},
                actions = { WeaveButton("Edit", {}, Modifier.testTag("edit-action")) },
                content = { item(key = "body") { WeaveText("Body") } },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("edit-action").requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("edit-action").fetchSemanticsNode().config
        assertEquals(true, config.getOrNull(SemanticsProperties.Focused))
        compose.assertWeaveA11y()
    }

    @Test
    fun bottomBarSitsAboveNavigationAndKeyboardAndTheLastSectionScrollsClear() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveDetailScreen(
                title = "Project",
                modifier = Modifier.testTag("screen"),
                onBack = {},
                bottomBar = {
                    WeaveBottomActionBar(
                        modifier = Modifier.testTag("bar"),
                        actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
                    )
                },
                content = {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveText(
                            if (i == 40) "Last section" else "Row " + i,
                            Modifier.testTag("row-" + i).fillMaxWidth().padding(horizontal = Weave.space.space4),
                        )
                    }
                },
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val restPay = compose.onNodeWithTag("pay").getBoundsInRoot().bottom
        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true)
                .build(),
        )
        assertEquals(
            "the bar sits above the navigation bar",
            24f,
            (restPay - compose.onNodeWithTag("pay").getBoundsInRoot().bottom).value,
            1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true)
                .setInsets(imeType, Insets.of(0, 0, 0, dpPx(280))).setVisible(imeType, true)
                .build(),
        )
        assertEquals(
            "the keyboard and navigation bar do not add up",
            280f,
            (restPay - compose.onNodeWithTag("pay").getBoundsInRoot().bottom).value,
            1.5f,
        )
        assertEquals("the bar ground reaches the bottom edge", screen.bottom.value, compose.onNodeWithTag("bar").getBoundsInRoot().bottom.value, 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val last = compose.onNodeWithTag("row-40").getBoundsInRoot()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
        assertTrue("the last section clears the bar", last.bottom <= bar.top)
        compose.assertWeaveA11y()
    }

    @Test
    fun contentKeepsClearOfCutoutAndBottomInsetWithoutABottomBar() {
        var density = 1f
        var gutter = 0f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gutter = Weave.space.space4.value
            WeaveDetailScreen(
                title = "Project",
                modifier = Modifier.testTag("screen"),
                onBack = {},
                content = {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveText(
                            if (i == 40) "Last section" else "Row " + i,
                            Modifier.testTag("row-" + i).fillMaxWidth().padding(horizontal = Weave.space.space4),
                        )
                    }
                },
            )
        }
        compose.waitForIdle()
        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBarsType, Insets.of(dpPx(44), dpPx(24), dpPx(0), dpPx(80))).setVisible(systemBarsType, true)
                .setInsets(cutoutType, Insets.of(dpPx(36), 0, 0, 0)).setVisible(cutoutType, true)
                .build(),
        )
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("the bar clears the status bar", back.top.value >= 24f)
        val row1 = compose.onNodeWithTag("row-1").getBoundsInRoot()
        assertTrue("content clears the cutout: " + row1.left.value, row1.left.value >= 36f - 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val last = compose.onNodeWithTag("row-40").getBoundsInRoot()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        assertTrue(
            "the last section clears the bottom inset: " + last.bottom.value + " / " + screen.bottom.value,
            last.bottom.value <= screen.bottom.value - 80f + 1.5f,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun longTamilAndHindiTextAndRupeeAmountsStayWhole() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "दिवाली की तैयारी",
                onBack = {},
                hero = { WeaveHeroHeader("இந்திய வீட்டு புதுப்பித்தல்", subtitle = "कुमार ट्रेडर्स · ₹18,500") },
                bottomBar = {
                    WeaveBottomActionBar(
                        leading = { WeaveAmountText(1_850_000, "INR") },
                        actions = { WeaveButton("Mark paid", {}) },
                    )
                },
                content = {
                    item(key = "tamil") {
                        WeaveText(
                            "கொடைக்கானல் பயணம்: மலைகள், மூடுபனி மற்றும் நல்ல சூப். மொத்த செலவு ₹18,500.",
                            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4),
                        )
                    }
                    item(key = "hindi") {
                        WeaveText(
                            "दिवाली की तैयारी शुरू: सजावट ₹2,500 और मिठाई ₹800.",
                            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4),
                        )
                    }
                },
            )
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSnapsTheBottomBarOpen() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var touchMin = 0f
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            touchMin = Weave.size.touchMin.value
            WeaveDetailScreen(
                title = "Project",
                onBack = {},
                status = status,
                bottomBar = {
                    WeaveBottomActionBar(
                        modifier = Modifier.testTag("bar"),
                        actions = { WeaveButton("Act", {}) },
                    )
                },
                content = { item(key = "body") { WeaveText("Body") } },
            )
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("bar").assertDoesNotExist()
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val shown = compose.onNodeWithTag("bar").getBoundsInRoot().height.value
        assertTrue("the bar is at its full height at once", shown > touchMin)
        val heights = List(10) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("bar").getBoundsInRoot().height.value
        }
        assertEquals("no sliding frames under reduce motion", 1, heights.distinct().size)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun theBarMirrorsRightToLeft() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveDetailScreen(
                    title = "Project",
                    onBack = {},
                    actions = { WeaveIconButton(Weave.icons.edit, "Edit", {}) },
                    menu = { dismiss -> WeaveMenuItem("Delete", { dismiss() }) },
                    content = { item(key = "body") { WeaveText("Body") } },
                )
            }
        }
        compose.waitForIdle()
        val backLtr = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val moreLtr = compose.onNodeWithContentDescription("More actions").getBoundsInRoot()
        assertTrue("Back starts at the left", backLtr.left < moreLtr.left)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val backRtl = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val moreRtl = compose.onNodeWithContentDescription("More actions").getBoundsInRoot()
        assertTrue("Back starts at the right in RTL", backRtl.left > moreRtl.left)
        compose.assertWeaveA11y()
    }

    @Composable
    private fun DetailVisual(status: WeaveScreenStatus, actionTag: String? = null) {
        val loaded = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
        WeaveDetailScreen(
            title = "Diwali home renovation",
            onBack = {},
            status = status,
            hero = if (loaded) {
                { WeaveHeroHeader("Diwali home renovation", subtitle = "Kumar Traders · ₹18,500") }
            } else {
                null
            },
            actions = {
                WeaveIconButton(
                    Weave.icons.edit,
                    "Edit",
                    {},
                    modifier = if (actionTag == null) Modifier else Modifier.testTag(actionTag),
                )
            },
            menu = { dismiss ->
                WeaveMenuItem("Rename", { dismiss() }, icon = Weave.icons.edit)
                WeaveMenuItem("Delete", { dismiss() }, icon = Weave.icons.delete, danger = true)
            },
            bottomBar = {
                WeaveBottomActionBar(
                    leading = { WeaveAmountText(1_850_000, "INR") },
                    actions = { WeaveButton("Mark paid", {}) },
                )
            },
            content = {
                item(key = "meta", contentType = "meta") {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
                    ) {
                        WeaveMetaChip("Due 18 Dec", icon = Weave.icons.calendar)
                        WeaveMetaChip("Home", icon = Weave.icons.tag)
                        WeaveMetaChip("₹18,500", icon = Weave.icons.receipt)
                    }
                }
                item(key = "details", contentType = "details") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveSectionHeader("Details")
                        WeaveDetailGroup(Modifier.testTag("weave-detail-card")) {
                            row("Paid to", "कुमार ट्रेडर्स · Kumar Traders")
                            row("Method", "UPI · HDFC ••9012", mono = true)
                            row("Amount", "₹18,500", emphasis = true)
                        }
                    }
                }
                item(key = "notes", contentType = "notes") {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveSectionHeader("Notes")
                        WeaveMarkdown(
                            "Waiting on the **countertop quote** before ordering cabinets.\n\n- Measure the window wall again",
                            Modifier.padding(horizontal = Weave.space.screenGutter),
                        )
                    }
                }
            },
        )
    }

    private fun visibleNodes(text: String): List<SemanticsNode> =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().filter { !it.hiddenFromA11y() }

    private fun visibleTextNodes(text: String): Int = visibleNodes(text).size

    private fun SemanticsNode.hiddenFromA11y(): Boolean {
        var node: SemanticsNode? = this
        while (node != null) {
            val config = node.config
            // A title the bar doesn't place isn't reported to Android either (androidAccessibilitySaysTheTitleOnce… checks it).
            if (!node.layoutInfo.isPlaced) return true
            if (node.boundsInRoot.isEmpty) return true
            if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
                config.getOrNull(SemanticsProperties.InvisibleToUser) != null
            ) return true
            node = node.parent
        }
        return false
    }

    private fun androidTextCount(view: android.view.View?, text: String): Int {
        var count = 0
        fun visit(node: SemanticsNode) {
            if (node.hiddenFromA11y()) return
            val info = nodeInfoOrNull(view, node)
            if (info != null && (info.text?.toString() == text || info.contentDescription?.toString() == text)) count++
            node.children.forEach(::visit)
        }
        compose.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true)
            .fetchSemanticsNodes().forEach(::visit)
        return count
    }

    private fun nodeInfoOrNull(view: android.view.View?, node: SemanticsNode): AccessibilityNodeInfo? =
        view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(node.id)

    private fun nodeInfo(view: android.view.View?, node: SemanticsNode): AccessibilityNodeInfo =
        requireNotNull(nodeInfoOrNull(view, node)) { "the node is not in the tree" }

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }

    private companion object {
        val navigationBarsType = WindowInsets.Type.navigationBars()
        val systemBarsType = WindowInsets.Type.systemBars()
        val imeType = WindowInsets.Type.ime()
        val cutoutType = WindowInsets.Type.displayCutout()
    }

    /** The detail skeleton's stacked rows are the height of the detail group rows that replace them. */
    @Test
    fun loadingSkeletonRowsMatchDetailRows() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Project",
                status = status,
                content = {
                    item(key = "loaded") {
                        WeaveDetailGroup {
                            row("Paid to", "Kumar Traders", modifier = Modifier.testTag("loaded-detail-row"))
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-detail-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded-detail-row").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the detail row's height", loaded, skeleton, 0.5f)
    }

    /** At double text the detail skeleton rows grow with the loaded detail rows. */
    @Test
    fun loadingSkeletonRowsMatchLoadedRowsAtDoubleText() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveDetailScreen(
                    title = "Project",
                    status = status,
                    content = {
                        item(key = "loaded") {
                            WeaveDetailGroup {
                                row("Paid to", "Kumar Traders", modifier = Modifier.testTag("loaded-detail-row"))
                            }
                        }
                    },
                )
            }
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-detail-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded-detail-row").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the loaded detail row's height at 200%", loaded, skeleton, 0.5f)
    }

    /** Every skeleton part starts where the loaded hero, headings, rows and paragraph start. */
    @Test
    fun loadingSkeletonFollowsTheLoadedLayout() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Expense",
                status = status,
                hero = { WeaveHeroHeader("Diwali home renovation", subtitle = "Kumar Traders · ₹18,500") },
                content = {
                    item(key = "details") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                            WeaveSectionHeader("Details")
                            WeaveDetailGroup {
                                row("Paid to", "Kumar Traders", modifier = Modifier.testTag("loaded-detail-row-0"))
                                row("Category", "Diwali preparation")
                                row("Amount", "₹18,500")
                            }
                        }
                    }
                    item(key = "notes") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                            WeaveText("First line\nSecond line\nThird line", style = Weave.type.body)
                        }
                    }
                    item(key = "extra") {
                        WeaveDetailGroup(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                            row("Method", "UPI · HDFC ••9012", modifier = Modifier.testTag("loaded-detail-row-3"), mono = true)
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        val skeletonTitle = compose.onNodeWithTag("weave-skeleton-header-title", useUnmergedTree = true).getBoundsInRoot().top.value
        val skeleton0 = compose.onNodeWithTag("weave-detail-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().top.value
        val skeleton3 = compose.onNodeWithTag("weave-detail-skeleton-row-3", useUnmergedTree = true).getBoundsInRoot().top.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loadedTitle = compose.onNodeWithText("Diwali home renovation", useUnmergedTree = true).getBoundsInRoot().top.value
        val loaded0 = compose.onNodeWithTag("loaded-detail-row-0").getBoundsInRoot().top.value
        val loaded3 = compose.onNodeWithTag("loaded-detail-row-3").getBoundsInRoot().top.value
        assertEquals("the header skeleton starts where the loaded hero title starts", loadedTitle, skeletonTitle, 2f)
        assertEquals("the first row starts where the loaded row will", loaded0, skeleton0, 2f)
        assertEquals("the row after the paragraph starts where the loaded row will", loaded3, skeleton3, 2f)
    }

    /** The section-header skeleton takes its room and text start from the real header's shared metrics. */
    @Test
    fun loadingSectionSkeletonMatchesRealSectionHeaderWithinFourDp() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDetailScreen(
                title = "Expense",
                status = status,
                hero = { WeaveHeroHeader("Expense", subtitle = "Kumar Traders · ₹18,500") },
                content = {
                    item(key = "details") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                            WeaveSectionHeader("Details", Modifier.testTag("real-section-header"))
                            WeaveDetailGroup {
                                row("Paid to", "Kumar Traders")
                            }
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-detail-section-skeleton", useUnmergedTree = true).getBoundsInRoot()
        val skeletonTitle = compose.onNodeWithTag("weave-skeleton-section-header-title", useUnmergedTree = true).getBoundsInRoot()
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val real = compose.onNodeWithTag("real-section-header").getBoundsInRoot()
        val realTitle = compose.onNodeWithText("Details", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("skeleton top", real.top.value, skeleton.top.value, 4f)
        assertEquals("skeleton bottom", real.bottom.value, skeleton.bottom.value, 4f)
        assertEquals("skeleton height", real.height.value, skeleton.height.value, 4f)
        assertEquals("skeleton text start", realTitle.left.value, skeletonTitle.left.value, 4f)
    }

    /** Every card sits exactly on the screen gutter in the loaded content and in the loading skeleton. */
    @Test
    fun detailCardsSitOnTheScreenGutterInContentAndSkeleton() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var gutter = 0f
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter.value
            Box(Modifier.testTag("page")) { DetailVisual(status) }
        }
        compose.waitForIdle()
        val page = compose.onNodeWithTag("page").getBoundsInRoot()
        fun assertCardOnGutter(tag: String) {
            val card = compose.onNodeWithTag(tag).getBoundsInRoot()
            assertEquals("$tag left edge", page.left.value + gutter, card.left.value, 1f)
            assertEquals("$tag right edge", page.right.value - gutter, card.right.value, 1f)
        }
        assertCardOnGutter("weave-detail-skeleton-group-0")
        assertCardOnGutter("weave-detail-skeleton-group-1")

        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        assertCardOnGutter("weave-detail-card")
        val detailsTitle = compose.onNodeWithText("Details", useUnmergedTree = true).getBoundsInRoot()
        val rowLabel = compose.onNodeWithText("Paid to", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("a section header above a card aligns with the card's text", rowLabel.left.value, detailsTitle.left.value, 1f)
        val notesTitle = compose.onNodeWithText("Notes", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("a section header above prose sits on the gutter", page.left.value + gutter, notesTitle.left.value, 1f)
    }
}
