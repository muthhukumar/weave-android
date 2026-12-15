package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import com.muthukumar.weave.WeaveStatus
import androidx.compose.ui.test.assertIsNotEnabled
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.height
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The top bar, its slots and its title. */
@RunWith(RobolectricTestRunner::class)
class WeaveTopBarTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @androidx.compose.runtime.Composable get() = listOf(
            WeaveNavItem("today", "Today", Weave.icons.check),
            WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
            WeaveNavItem("search", "Search", Weave.icons.search),
        )

    @Test
    fun bars() = compose.weaveSnapshot("WeaveTopBar", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
            WeaveTopBar("Today", largeTitle = true, search = { WeaveSearchField("", {}) })
            WeaveTabs(listOf("Open", "Done"), "Done", {}, tab = { WeaveTab(it) })
            WeaveNavBar(navItems, "today", {})
        }
    }
    @Test
    fun barSlotsAndBadges() = compose.weaveSnapshot("WeaveTopBarSlots", weaveVariants(TestThemes.all)) {
        val dot: @Composable () -> Unit = { WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {} }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Garden", subtitle = "Home", onBack = {}, titleLeading = dot)
            WeaveTopBar("Ada", subtitle = "Online", onBack = {}, leading = { WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Md) })
            WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true, leading = { WeaveAvatar("Me") }, titleLeading = dot)
            WeaveNavBar(
                listOf(
                    WeaveNavItem("inbox", "Inbox", Weave.icons.mail, badge = WeaveBadgeValue.Count(3)),
                    WeaveNavItem("today", "Today", Weave.icons.check, badge = WeaveBadgeValue.Dot),
                    WeaveNavItem("alerts", "Alerts", Weave.icons.bell, badge = WeaveBadgeValue.Count(128)),
                    WeaveNavItem("search", "Search", Weave.icons.search, badge = WeaveBadgeValue.Count(0)),
                ),
                "inbox", {},
            )
        }
    }

    // region collapsing

    /**
     * A bar wired to a scroll behaviour and driven to [fraction] before the picture is taken: the same nested
     * scroll steps a finger would send, then an extra scroll when [under] asks for the scrolled-under ground.
     */
    @Composable
    private fun DrivenTopBar(
        fraction: Float,
        under: Boolean = false,
        title: String = "Inbox",
        subtitle: String? = "12 tasks",
        search: (@Composable () -> Unit)? = null,
    ) {
        val behavior = rememberWeaveScrollBehavior()
        // A type role, read so that a theme change recomposes this and re-drives the new title height.
        val titleStyle = Weave.type.headline
        LaunchedEffect(behavior, fraction, under, titleStyle) {
            // Two frames: the first lays the new theme out, so its title height is the one measured here.
            withFrameNanos { }
            withFrameNanos { }
            val conn = behavior.nestedScrollConnection
            // From fully shown: the height is re-measured per theme, so the fraction is taken from what it is now.
            conn.onPostScroll(Offset.Zero, Offset(0f, 1_000_000f), NestedScrollSource.UserInput)
            val total = fraction * behavior.collapseDistance
            if (total > 0f) {
                val taken = conn.onPreScroll(Offset(0f, -total), NestedScrollSource.UserInput)
                conn.onPostScroll(Offset(0f, -total - taken.y), Offset.Zero, NestedScrollSource.UserInput)
            }
            if (under) conn.onPostScroll(Offset(0f, -200f), Offset.Zero, NestedScrollSource.UserInput)
        }
        WeaveTopBar(
            title,
            subtitle = subtitle,
            largeTitle = true,
            scrollBehavior = behavior,
            search = search,
            leading = { WeaveAvatar("Ada") },
            actions = { WeaveIconButton(Weave.icons.more, "More", {}) },
        )
    }

    @Test
    fun collapseFractions() = compose.weaveSnapshot("WeaveTopBar_collapse", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            DrivenTopBar(fraction = 0f)
            DrivenTopBar(fraction = 0.5f)
            DrivenTopBar(fraction = 1f)
        }
    }

    @Test
    fun collapseAtLargeText() = compose.weaveSnapshot("WeaveTopBar_collapseLargeText", weaveVariants(TestThemes.all, fontScales = listOf(2f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            DrivenTopBar(fraction = 0.5f, title = "A title long enough to need two lines")
            DrivenTopBar(fraction = 1f, title = "A title long enough to need two lines")
        }
    }

    @Test
    fun scrolledUnderGround() = compose.weaveSnapshot("WeaveTopBar_scrolledUnder", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            DrivenTopBar(fraction = 1f)
            DrivenTopBar(fraction = 1f, under = true)
        }
    }

    @Test
    fun selectionMode() = compose.weaveSnapshot("WeaveTopBar_selection", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, {}, actions = listOf(archive, delete, share), onSelectAll = {}))
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(128, {}, actions = listOf(archive, delete, share, edit)))
            DrivenTopBarSelection()
        }
    }

    @Composable
    private fun DrivenTopBarSelection() {
        WeaveTopBar(
            "Inbox",
            subtitle = "12 tasks",
            largeTitle = true,
            selection = WeaveTopBarSelection(2, {}, actions = listOf(archive)),
            leading = { WeaveAvatar("Ada") },
        )
    }

    @Test
    fun selectionAtLargeText() = compose.weaveSnapshot("WeaveTopBar_selectionLargeText", weaveVariants(TestThemes.all, fontScales = listOf(2f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, {}, actions = listOf(archive, delete, share), onSelectAll = {}))
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(128, {}, actions = listOf(archive, delete, share, edit)))
        }
    }

    private val archive: WeaveIconAction
        @Composable get() = WeaveIconAction(Weave.icons.archive, "Archive", {})
    private val delete: WeaveIconAction
        @Composable get() = WeaveIconAction(Weave.icons.delete, "Delete", {})
    private val share: WeaveIconAction
        @Composable get() = WeaveIconAction(Weave.icons.share, "Share", {})
    private val edit: WeaveIconAction
        @Composable get() = WeaveIconAction(Weave.icons.edit, "Edit", {})

    @Test
    fun selectionFocus() = compose.weaveKeyboardFocusSnapshot("WeaveTopBar_focus", TOP_BAR_CLOSE_TAG) {
        WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, {}, actions = listOf(archive)))
    }

    // endregion
    // region behaviour

    private lateinit var behavior: WeaveScrollBehavior

    /** One nested-scroll step, as the scrolling content would send it. */
    private fun scrollStep(delta: Float) = compose.runOnIdle {
        val conn = behavior.nestedScrollConnection
        val taken = conn.onPreScroll(Offset(0f, delta), NestedScrollSource.UserInput)
        conn.onPostScroll(Offset(0f, delta - taken.y), Offset.Zero, NestedScrollSource.UserInput)
    }

    /** The leftover of a finger at the top: it expands the title by exactly this many pixels. */
    private fun leftover(delta: Float) = compose.runOnIdle {
        behavior.nestedScrollConnection.onPostScroll(Offset.Zero, Offset(0f, delta), NestedScrollSource.UserInput)
    }

    /**
     * The bar and the content under it, at 0, 0.25, 0.5 and 1: the bar's bottom is the content's top (no gap, no
     * overlap) and its height is exactly what the scroll has not taken yet.
     */
    private fun assertMovesTogether(fontScale: Float) {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val here = LocalDensity.current
            density = here.density
            CompositionLocalProvider(LocalDensity provides Density(here.density, fontScale)) {
                behavior = rememberWeaveScrollBehavior()
                Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                    WeaveTopBar(
                        "A title long enough to wrap onto a second line",
                        modifier = Modifier.testTag(BAR),
                        subtitle = "12 tasks",
                        largeTitle = true,
                        scrollBehavior = behavior,
                        leading = { WeaveAvatar("Ada") },
                    )
                    Box(Modifier.fillMaxWidth().height(Weave.space.space10).testTag(CONTENT))
                }
            }
        }
        compose.waitForIdle()
        val start = compose.onNodeWithTag(BAR).getBoundsInRoot().let { (it.bottom - it.top).value }
        // The scroll distance is in pixels; the bounds are dp in the window's own density.
        val distance = compose.runOnIdle { behavior.collapseDistance } / density
        assertTrue("the bar measured what collapses: $distance", distance > 0f)

        // Each time: collapse fully, then come back by the leftover a finger would have at the top: an exact fraction.
        for (fraction in listOf(1f, 0.5f, 0.25f, 0f)) {
            scrollStep(-distance * density * 2f)
            leftover(distance * density * (1f - fraction))
            compose.waitForIdle()
            val bar = compose.onNodeWithTag(BAR).getBoundsInRoot()
            val content = compose.onNodeWithTag(CONTENT).getBoundsInRoot()
            assertEquals("bar bottom and content top at $fraction", bar.bottom.value.toDouble(), content.top.value.toDouble(), 0.51)
            // One pixel of rounding: a layout height is whole pixels, the fraction is not.
            assertEquals(
                "the bar's height at $fraction (start $start, distance $distance)",
                (start - distance * fraction).toDouble(),
                (bar.bottom - bar.top).value.toDouble(),
                1.0 / density + 0.01,
            )
        }
    }

    @Test
    fun theBarAndTheContentMoveTogetherAtNormalText() = assertMovesTogether(fontScale = 1f)

    @Test
    fun theBarAndTheContentMoveTogetherAtTwoHundredPercentText() = assertMovesTogether(fontScale = 2f)

    /** A plain class is unstable, so the probe cannot be skipped: it runs whenever the bar composes. */
    private class CompositionCounter {
        var count = 0
    }

    @Test
    fun scrollingTwoThousandPixelsRecomposesTheBarZeroTimes() {
        val counter = CompositionCounter()
        val unstable = StringBuilder()
        var subtitle by mutableStateOf("12 tasks")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar(
                    "Inbox",
                    subtitle = subtitle,
                    largeTitle = true,
                    scrollBehavior = behavior,
                    // The count sits in the lambda itself: a child composable could skip, the lambda cannot.
                    search = {
                        counter.count += unstable.length + 1
                        WeaveText("Search")
                    },
                )
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val before = counter.count
        // 200 steps of 10px: the fraction moves from 0 to 1 in the first steps and stays there for the rest.
        repeat(200) {
            scrollStep(-10f)
            compose.mainClock.advanceTimeByFrame()
        }
        assertEquals("no recomposition for 2,000 scrolled pixels", before, counter.count)
        assertEquals("the fraction really moved", 1f, compose.runOnIdle { behavior.collapsedFraction }, 0.001f)

        // The probe does catch a recomposition, so the count above means something.
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { subtitle = "13 tasks" }
        compose.waitForIdle()
        assertTrue("the probe counts a recomposition", counter.count > before)
    }

    @Test
    fun theScrolledUnderStateFollowsTheContent() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = behavior)
            }
        }
        compose.waitForIdle()
        scrollStep(-behavior.collapseDistance * 2f)
        scrollStep(-100f)
        assertTrue("the content is away from its top", compose.runOnIdle { behavior.scrolledUnder })
    }

    // endregion
    // region selection

    @Test
    fun theCountIsAnnouncedAsOnePoliteSentence() {
        compose.setWeaveContent { WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, {})) }
        compose.onNodeWithContentDescription("3 selected")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, androidx.compose.ui.semantics.LiveRegionMode.Polite))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        // The digits are a picture of the count: a reader hears the sentence once, not one number per digit.
        compose.onAllNodesWithText("3").assertCountEquals(0)
    }

    @Test
    fun aChangingCountUpdatesTheSameSentence() {
        var count by mutableIntStateOf(2)
        compose.setWeaveContent { WeaveTopBar("Inbox", selection = WeaveTopBarSelection(count, {})) }
        compose.onNodeWithContentDescription("2 selected").assertExists()
        compose.runOnIdle { count = 12 }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("12 selected").assertExists()
        compose.onAllNodesWithText("2").assertCountEquals(0)
    }

    @Test
    fun backClearsTheSelectionAndWinsOverTheScreenHandler() {
        var cleared = 0
        var screenBack = 0
        var dispatcher: androidx.activity.OnBackPressedDispatcher? = null
        compose.setWeaveContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            // The screen's own handler is composed first, so the bar has to register after it to win.
            BackHandler { screenBack++ }
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(1, { cleared++ }))
        }
        compose.waitForIdle()
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("the selection handled Back", 1, cleared)
        assertEquals("and the screen's handler did not also run", 0, screenBack)
    }

    @Test
    fun twoQuickTapsOnCloseClearOnce() {
        var cleared = 0
        var selecting by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveTopBar(
                "Inbox",
                selection = if (selecting) WeaveTopBarSelection(3, { cleared++; selecting = false }) else null,
            )
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithContentDescription("Clear selection").performClick()
        compose.mainClock.advanceTimeByFrame()
        // The row is still on screen while it fades out, but a tap during the exit does nothing.
        compose.onNodeWithContentDescription("Clear selection").performClick()
        assertEquals(1, cleared)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Clear selection").assertDoesNotExist()
    }

    @Test
    fun escapeLeavesSelection() {
        var cleared = 0
        lateinit var inputMode: androidx.compose.ui.input.InputModeManager
        compose.setWeaveContent {
            inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, { cleared++ }))
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag(TOP_BAR_CLOSE_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(TOP_BAR_CLOSE_TAG, useUnmergedTree = true).assertIsFocused()
        compose.onNodeWithTag(TOP_BAR_CLOSE_TAG, useUnmergedTree = true).performKeyInput { pressKey(Key.Escape) }
        assertEquals(1, cleared)
    }

    @Test
    fun moreThanThreeActionsGoBehindMore() {
        var shared = 0
        compose.setWeaveContent {
            WeaveTopBar(
                "Inbox",
                selection = WeaveTopBarSelection(
                    3, {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", { shared++ }),
                        WeaveIconAction(Weave.icons.edit, "Edit", {}),
                    ),
                ),
            )
        }
        // The count keeps its line, and the row did not grow a second one.
        compose.onNodeWithContentDescription("3 selected").assertExists()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.onNodeWithText("Share").performClick()
        assertEquals(1, shared)
    }

    @Test
    fun aDisabledActionLooksAndActsDisabledBehindMore() {
        compose.setWeaveContent {
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(3, {}, actions = listOf(archive, delete, share, WeaveIconAction(Weave.icons.edit, "Rename", {}, enabled = false))))
        }
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.onNodeWithText("Rename").assertIsNotEnabled()
    }

    @Test
    fun selectAllAddsEveryItem() {
        var all = 0
        compose.setWeaveContent {
            WeaveTopBar("Inbox", selection = WeaveTopBarSelection(1, {}, onSelectAll = { all++ }))
        }
        compose.onNodeWithText("Select all").performClick()
        assertEquals(1, all)
    }

    /**
     * Entering, counting, leaving and 200 % text never change the row's height: the selection lives in the same
     * fixed row as the title.
     */
    @Test
    fun selectionNeverChangesTheBarsHeight() {
        var selecting by mutableStateOf(false)
        var count by mutableIntStateOf(1)
        compose.setWeaveContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveTopBar(
                    "Inbox",
                    modifier = Modifier.testTag(BAR),
                    selection = if (selecting) WeaveTopBarSelection(count, {}) else null,
                )
            }
        }
        compose.waitForIdle()
        val rest = barHeight()
        compose.runOnIdle { selecting = true }
        compose.waitForIdle()
        val entering = barHeight()
        compose.runOnIdle { count = 12_345 }
        compose.waitForIdle()
        val counting = barHeight()
        compose.runOnIdle { selecting = false }
        compose.waitForIdle()
        val leaving = barHeight()
        assertEquals("the row is the same height when the selection enters", rest, entering)
        assertEquals("and when the count changes", entering, counting)
        assertEquals("and when it leaves", rest, leaving)
    }

    /** The row's height, in dp, where it sits. */
    private fun barHeight(): androidx.compose.ui.unit.Dp =
        compose.onNodeWithTag(BAR).getBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun reduceMotionSnapsInsteadOfSliding() {
        var selecting by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveTopBar(
                "Inbox",
                subtitle = "12 tasks",
                largeTitle = true,
                modifier = Modifier.testTag(BAR),
                selection = if (selecting) WeaveTopBarSelection(2, {}) else null,
            )
        }
        compose.mainClock.advanceTimeByFrame()
        val full = barHeight()
        compose.runOnIdle { selecting = true }
        // One value per frame: a slide would take many heights, a snap takes the two ends.
        val seen = mutableListOf<androidx.compose.ui.unit.Dp>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            seen += barHeight()
        }
        assertTrue("the large part closed", seen.last() < full)
        assertTrue("a snap, not a slide: ${seen.distinct()}", seen.distinct().size <= 3)
    }

    @Test
    fun theSelectionRunsRightToLeft() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveTopBar(
                    "Inbox",
                    modifier = Modifier.testTag(BAR),
                    selection = WeaveTopBarSelection(3, {}, onSelectAll = {}),
                )
            }
        }
        compose.waitForIdle()
        fun centreX(rect: androidx.compose.ui.unit.DpRect) = (rect.left + rect.right) / 2
        val barLtr = compose.onNodeWithTag(BAR).getBoundsInRoot()
        val closeLtr = compose.onNodeWithContentDescription("Clear selection").getBoundsInRoot()
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val barRtl = compose.onNodeWithTag(BAR).getBoundsInRoot()
        val closeRtl = compose.onNodeWithContentDescription("Clear selection").getBoundsInRoot()
        assertTrue("left to right the close button starts on the left", centreX(closeLtr) < centreX(barLtr))
        assertTrue("right to left it starts on the right", centreX(closeRtl) > centreX(barRtl))
    }

    /** The selection writes accentText on accentSubtle: readable in every theme and mode, at 4.5:1 or more. */
    @Test
    fun theSelectionInkReadsOnItsGround() {
        for (theme in TestThemes.all) for (mode in theme.modes) {
            val ratio = contrast(mode.colors.accentText, mode.colors.accentSubtle)
            assertTrue("${theme.name} ${mode.key}: $ratio", ratio >= 4.5)
        }
    }

    private fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: androidx.compose.ui.graphics.Color): Double {
        fun channel(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    /** A selection at rest passes the same accessibility rules as any screen. */
    @Test
    fun selectionPassesTheA11yRules() {
        compose.setWeaveContent {
            WeaveTopBar(
                "Inbox",
                selection = WeaveTopBarSelection(3, {}, actions = listOf(archive, delete, share), onSelectAll = {}),
            )
        }
        compose.assertWeaveA11y()
    }

    /** One title is heard at every fraction: the large one is decorative, the compact one is the heading. */
    // region what a person meets

    /** The titles a reader can land on: Android leaves out a node that is drawn with no opacity. */
    private fun titlesForAReader(view: android.view.View): List<String> {
        val provider = requireNotNull(view.accessibilityNodeProvider)
        return compose.onAllNodesWithText("Inbox", useUnmergedTree = true).fetchSemanticsNodes()
            .mapNotNull { provider.createAccessibilityNodeInfo(it.id) }.filter { it.isVisibleToUser }.map { it.text.toString() }
    }

    @Test
    fun aReaderLandsOnOneTitleAtEveryFraction() {
        var view: android.view.View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = androidx.compose.ui.platform.LocalView.current
            behavior = rememberWeaveScrollBehavior()
            WeaveTopBar("Inbox", subtitle = "12 tasks", largeTitle = true, scrollBehavior = behavior)
        }
        compose.waitForIdle()
        val distance = compose.runOnIdle { behavior.collapseDistance }
        val heard = listOf(0f, 0.5f, 0.8f, 1f).associateWith { fraction ->
            scrollStep(-distance * 2f)
            leftover(distance * (1f - fraction))
            compose.waitForIdle()
            titlesForAReader(requireNotNull(view))
        }
        assertEquals(heard.mapValues { listOf("Inbox") }, heard)
    }

    /** How far a list under the bar moves when a finger pushes it up by 120dp, on its first scroll. */
    private fun listMovesBy(bar: @Composable (WeaveScrollBehavior) -> Unit, before: () -> Unit = {}): Float {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                bar(behavior)
                androidx.compose.foundation.lazy.LazyColumn(Modifier.testTag("list").weight(1f)) {
                    items(60, key = { it }, contentType = { "row" }) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
                }
            }
        }
        before()
        compose.waitForIdle()
        val top = compose.onNodeWithTag("row5").getBoundsInRoot().top
        compose.onNodeWithTag("list").performTouchInput {
            down(Offset(width / 2f, height * 0.8f))
            repeat(12) { moveBy(Offset(0f, -10.dp.toPx())) }
        }
        return (top - compose.onNodeWithTag("row5").getBoundsInRoot().top).value
    }

    @Test
    fun aListScrollsAtOnceUnderABarWithNothingToCollapse() {
        val moved = listMovesBy({ WeaveTopBar("Inbox", scrollBehavior = it) })
        assertTrue("the finger moved 120dp less the touch slop, the list $moved", moved > 90f)
    }

    @Test
    fun aListScrollsAtOnceWhileSelecting() {
        var selection by mutableStateOf<WeaveTopBarSelection?>(null)
        val moved = listMovesBy({ WeaveTopBar("Inbox", subtitle = "12 tasks", largeTitle = true, scrollBehavior = it, selection = selection) }) {
            compose.waitForIdle()
            selection = WeaveTopBarSelection(1, {})
        }
        assertTrue("the finger moved 120dp less the touch slop, the list $moved", moved > 90f)
        // Leaving the mode down in the list must not push the list away under the reader's eyes.
        compose.onNodeWithTag("list").performTouchInput { advanceEventTime(300); up() }
        compose.waitForIdle()
        val row = compose.onNodeWithTag("row5").getBoundsInRoot().top
        selection = null
        compose.waitForIdle()
        assertEquals(row.value, compose.onNodeWithTag("row5").getBoundsInRoot().top.value, 1f)
    }

    @Test
    fun enteringASelectionFadesInABarWithoutAScrollBehavior() {
        var selection by mutableStateOf<WeaveTopBarSelection?>(null)
        compose.setWeaveContent { WeaveTopBar("Inbox", Modifier.testTag(BAR), selection = selection) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        selection = WeaveTopBarSelection(1, {})
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        val grounds = List(30) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag(BAR).captureToImage().toPixelMap().let { it[it.width / 2, 2] }
        }
        compose.mainClock.autoAdvance = true
        assertTrue("the ground took ${grounds.distinct().size} colours", grounds.distinct().size > 4)
    }

    /** With everything a selection can offer, on a phone, the count is whole and no button is squeezed. */
    @Test
    fun theCountIsWholeBesideEveryAction() {
        for (scale in listOf(1f, 2f)) assertSelectionFits(scale)
    }

    private var fitScale by mutableStateOf(1f)
    private var fitShown = false

    private fun assertSelectionFits(scale: Float) {
        fitScale = scale
        if (!fitShown) compose.setWeaveContent {
            val here = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(here.density, fitScale)) {
                Column(Modifier.width(360.dp)) {
                    WeaveText("128 selected", Modifier.testTag("natural"), style = Weave.type.titleSmall)
                    WeaveTopBar("Inbox", selection = WeaveTopBarSelection(128, {}, actions = listOf(archive, delete, share), onSelectAll = {}))
                }
            }
        }
        fitShown = true
        compose.waitForIdle()
        val room = compose.onNodeWithContentDescription("128 selected").getBoundsInRoot().let { it.right - it.left }
        val needed = compose.onNodeWithTag("natural").getBoundsInRoot().let { it.right - it.left }
        assertTrue("at text size $scale the count needs $needed and has $room", room >= needed)
        listOf("Clear selection", "Archive").forEach {
            val box = compose.onNodeWithContentDescription(it).getBoundsInRoot()
            assertTrue("$it is squeezed at text size $scale", box.right - box.left >= 44.dp && box.right <= 360.dp)
        }
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.onNodeWithText("Select all").assertExists()
    }

    /** The colour dot and the avatar belong to the title: they are beside the large one at rest, as without a scroll. */
    @Test
    fun theTitlesSlotsSitByTheLargeTitleAtRest() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column {
                WeaveTopBar("Still", Modifier.testTag("still"), largeTitle = true, leading = { WeaveAvatar("Ada") }, titleLeading = { WeaveStatusDot(WeaveStatus.Success) })
                WeaveTopBar(
                    "Still", Modifier.testTag("moving"), largeTitle = true, leading = { WeaveAvatar("Ada") }, titleLeading = { WeaveStatusDot(WeaveStatus.Success) },
                    scrollBehavior = behavior,
                )
            }
        }
        val still = compose.onNodeWithTag("still").captureToImage().toPixelMap()
        val moving = compose.onNodeWithTag("moving").captureToImage().toPixelMap()
        assertEquals(still.width to still.height, moving.width to moving.height)
        var changed = 0
        for (x in 0 until still.width) for (y in 0 until still.height) if (still[x, y] != moving[x, y]) changed++
        assertEquals("pixels that differ from the bar that stands still", 0, changed)
    }

    // endregion

    @Test
    fun theSearchStaysOpenWhileItIsFocused() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = behavior, search = { WeaveSearchField("", {}) })
            }
        }
        compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).requestFocus()
        compose.waitForIdle()
        scrollStep(-behavior.collapseDistance * 2f)
        compose.waitForIdle()
        assertEquals(1f, compose.runOnIdle { behavior.collapsedFraction }, 0.001f)
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).assertExists()
    }

    @Test
    fun theSearchStaysOpenWhenItHasText() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = behavior, search = { WeaveSearchField("invoice", {}) })
            }
        }
        compose.waitForIdle()
        scrollStep(-behavior.collapseDistance * 2f)
        compose.waitForIdle()
        assertEquals(1f, compose.runOnIdle { behavior.collapsedFraction }, 0.001f)
        compose.onNodeWithText("invoice").assertExists()
    }

    @Test
    fun theCollapsingBarPassesTheA11yRules() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar(
                    "Inbox", subtitle = "12 tasks", largeTitle = true, scrollBehavior = behavior,
                    onBack = {}, leading = { WeaveAvatar("Ada") },
                    actions = { WeaveIconButton(Weave.icons.more, "More", {}) },
                    search = { WeaveSearchField("", {}) },
                )
            }
        }
        compose.waitForIdle()
        scrollStep(-behavior.collapseDistance / 2f)
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun whatIsCollapsedLeavesTheAccessibilityTree() {
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior()
            Column(Modifier.nestedScroll(behavior.nestedScrollConnection)) {
                WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = behavior, search = { WeaveSearchField("", {}) })
            }
        }
        compose.waitForIdle()
        // The field, not its drawn placeholder: that one is never read.
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).assert(hiddenFromA11y(false))
        scrollStep(-behavior.collapseDistance * 2f)
        compose.waitForIdle()
        assertEquals("fully collapsed", 1f, compose.runOnIdle { behavior.collapsedFraction }, 0.001f)
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).assert(hiddenFromA11y(true))
        // And it cannot take focus any more, so Tab never lands on what nobody can see.
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).requestFocus()
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).assertIsNotFocused()
    }

    // endregion
    /** True when the node or one of its ancestors hides itself from accessibility. */
    private fun hiddenFromA11y(hidden: Boolean) = SemanticsMatcher("hides from accessibility: $hidden") { node ->
        var at: androidx.compose.ui.semantics.SemanticsNode? = node
        var found = false
        while (at != null) {
            if (at.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null) {
                found = true
                break
            }
            at = at.parent
        }
        found == hidden
    }

    private companion object {
        const val BAR = "bar"
        const val CONTENT = "content"
    }

    @Test
    fun aTitleAtAlphaZeroKeepsItsRoomAndIsNotThere() {
        var alpha by androidx.compose.runtime.mutableFloatStateOf(0f)
        compose.setWeaveContent(reduceMotion = true) { WeaveTopBar("Project Alpha", onBack = {}, titleAlpha = { alpha }) }
        compose.waitForIdle()
        val height = compose.onRoot().getBoundsInRoot().height
        assertFalse("not there at 0", compose.onNodeWithText("Project Alpha").fetchSemanticsNode().layoutInfo.isPlaced)
        compose.runOnIdle { alpha = 1f }
        compose.waitForIdle()
        assertTrue("there at 1", compose.onNodeWithText("Project Alpha").fetchSemanticsNode().layoutInfo.isPlaced)
        assertEquals("the bar keeps its height", height, compose.onRoot().getBoundsInRoot().height)
    }
}
