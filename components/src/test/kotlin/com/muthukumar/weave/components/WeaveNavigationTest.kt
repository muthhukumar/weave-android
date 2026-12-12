package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Top bars, the nav bar, tabs, the scaffold and screens. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavigationTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @androidx.compose.runtime.Composable get() = listOf(
            WeaveNavItem(Weave.icons.check, "Today"),
            WeaveNavItem(Weave.icons.calendar, "Upcoming"),
            WeaveNavItem(Weave.icons.search, "Search"),
        )

    @Test
    fun bars() = compose.weaveSnapshot("WeaveTopBar", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
            WeaveTopBar("Today", largeTitle = true, search = { WeaveSearchField("", {}) })
            WeaveTabs(listOf("Open", "Done"), 1, {})
            WeaveNavBar(navItems, 0, {})
        }
    }

    @Test
    fun barSlotsAndBadges() = compose.weaveSnapshot("WeaveTopBarSlots", weaveVariants(TestThemes.all)) {
        val dot: @Composable () -> Unit = { WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {} }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Garden", subtitle = "Home", onBack = {}, titleLeading = dot)
            WeaveTopBar("Ada", subtitle = "Online", onBack = {}, leading = { WeaveAvatar("Ada Lovelace", size = Weave.space.space10) })
            WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true, leading = { WeaveAvatar("Me") }, titleLeading = dot)
            WeaveNavBar(
                listOf(
                    WeaveNavItem(Weave.icons.mail, "Inbox", WeaveNavBadge.Count(3)),
                    WeaveNavItem(Weave.icons.check, "Today", WeaveNavBadge.Dot),
                    WeaveNavItem(Weave.icons.bell, "Alerts", WeaveNavBadge.Count(128)),
                    WeaveNavItem(Weave.icons.search, "Search", WeaveNavBadge.Count(0)),
                ),
                0, {},
            )
        }
    }

    /** A badge coming or going never nudges the icon or the label, and a screen reader hears it. */
    @Test
    fun aBadgeTakesNoRoom() {
        var badge by mutableStateOf<WeaveNavBadge?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveNavBar(listOf(WeaveNavItem(Weave.icons.mail, "Inbox", badge), WeaveNavItem(Weave.icons.check, "Today")), 0, {}) }
        }
        fun label() = compose.onNodeWithText("Inbox", useUnmergedTree = true).getBoundsInRoot()
        val before = label()
        for (b in listOf(WeaveNavBadge.Dot to "New", WeaveNavBadge.Count(3) to "3 new", WeaveNavBadge.Count(128) to "99+ new")) {
            badge = b.first
            compose.waitForIdle()
            assertEquals(before, label())
            compose.onNodeWithContentDescription("Inbox").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, b.second))
        }
    }

    @Test
    fun scaffold() = compose.weaveSnapshot("WeaveScaffold", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, 0, {}) },
                floatingAction = { WeaveFab(Weave.icons.add, "New task", {}) },
            ) { WeaveText("Content", Modifier) }
        }
    }

    @Test
    fun navBarReportsTheTappedTab() {
        var selected = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveNavBar(navItems, selected, { selected = it }) }
        }
        compose.onNodeWithText("Search").performClick()
        assertEquals(2, selected)
    }

    @Test
    fun screens() = compose.weaveSnapshot("WeaveScreens", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveScreens(listOf("Inbox", "Task"), Modifier.height(Weave.space.space18 * 2)) { WeaveText(it) }
    }

    /** At 2× the content grows on, the bar's labels stop at 1.3×: "Components" stays whole in a third of a phone. */
    @Test
    fun navBarLabelsStopGrowingAt130Percent() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                NorthstarTheme(reduceMotion = true) { WeaveNavBar(navItems, 0, {}) }
            }
        }
        fun height(): Int {
            compose.waitForIdle()
            return compose.onNodeWithText("Today", useUnmergedTree = true).fetchSemanticsNode().size.height
        }
        val normal = height()
        scale = 1.3f
        val large = height()
        scale = 2f
        assertTrue("labels don't grow at all", large > normal)
        assertEquals(large, height())
    }

    /** The second tap lands on the list while the detail is still fading in over it: it opens nothing. */
    @Test
    fun aDoubleTapOnARowOpensItsScreenOnce() = doubleTapOpensOnce(framesBetween = 3)

    /** Nor when it comes before the detail was even composed. */
    @Test
    fun twoTapsInOneFrameOpenAScreenOnce() = doubleTapOpensOnce(framesBetween = 0)

    private fun doubleTapOpensOnce(framesBetween: Int) {
        val screens = WeaveScreensState(listOf("List"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(screens, Modifier.fillMaxSize()) { name ->
                    if (name == "List") WeaveListRow("Open", onClick = { screens.push("Detail") }) else WeaveText(name)
                }
            }
        }
        compose.mainClock.autoAdvance = false
        val row = compose.onNodeWithText("Open").fetchSemanticsNode().boundsInRoot.center
        repeat(2) {
            compose.onRoot().performTouchInput { down(row); up() }
            repeat(framesBetween) { compose.mainClock.advanceTimeByFrame() }
        }
        assertEquals(listOf("List", "Detail"), screens.stack)
    }

    /**
     * Opening a screen is a subtle shared axis: the detail starts a few dp towards the end, only ever moves to its
     * place, and never changes size; going back is the reverse. Whichever screen is underneath stays mounted until
     * the one above has finished.
     */
    @Test
    fun screensPushAndPopOnASubtleSharedAxis() {
        var stack by mutableStateOf(listOf("List"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(stack, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) { WeaveText(name) } }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        val width = compose.onRoot().fetchSemanticsNode().size.width

        fun left(tag: String): Float? {
            val node = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().singleOrNull() ?: return null
            assertEquals("$tag changed size", width, node.size.width)
            return node.positionInRoot.x
        }

        fun frames(to: List<String>): List<Pair<Float?, Float?>> {
            compose.runOnIdle { stack = to; Snapshot.sendApplyNotifications() }
            return List(60) {
                compose.mainClock.advanceTimeByFrame()
                left("List") to left("Detail")
            }
        }

        val push = frames(listOf("List", "Detail"))
        val arriving = push.mapNotNull { it.second }
        assertTrue("starts ${arriving.max()}px away", arriving.max() in 16f..32f)
        assertEquals(0f, arriving.last(), 0.5f)
        assertTrue("moves one way: $arriving", arriving.zipWithNext().all { (a, b) -> b <= a })
        assertTrue("the list keeps still underneath", push.mapNotNull { it.first }.all { it == 0f })
        assertEquals("the list is gone at rest", null, push.last().first)

        val pop = frames(listOf("List"))
        val leaving = pop.mapNotNull { it.second }
        assertTrue("leaves towards the end: $leaving", leaving.zipWithNext().all { (a, b) -> b >= a } && leaving.max() in 16f..32f)
        assertTrue("the list is there from the first frames", pop.drop(2).all { it.first != null })
        assertTrue("and has not moved", pop.mapNotNull { it.first }.all { it == 0f })
        assertEquals(null, pop.last().second)
    }

    /** No frame of a push or pop shows the empty page: every pixel is one screen, the other, or a blend of them. */
    @Test
    fun screensNeverFlashTheEmptyPage() {
        var stack by mutableStateOf(listOf("Red"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.height(Weave.space.space18).testTag("screens")) {
                    WeaveScreens(stack) { t -> Box(Modifier.fillMaxSize().background(if (t == "Red") Color.Red else Color.Blue)) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        for (next in listOf(listOf("Red", "Blue"), listOf("Red"), listOf("Blue"))) {
            stack = next
            Snapshot.sendApplyNotifications()
            repeat(30) { frame ->
                compose.mainClock.advanceTimeByFrame()
                val image = compose.onNodeWithTag("screens").captureToImage().toPixelMap()
                val px = image[image.width / 2, image.height / 2]
                assertTrue("to $next, frame $frame shows $px", abs(px.red + px.blue - 1f) < 0.1f && px.green < 0.1f)
            }
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    /** Replacing the root is a context jump: the new root dissolves in exactly where it is. */
    @Test
    fun resettingTheRootDoesNotMove() {
        val state = WeaveScreensState(listOf("Welcome", "Sign in"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(state, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.runOnIdle { state.reset("Home"); Snapshot.sendApplyNotifications() }
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            for (tag in listOf("Home", "Sign in")) {
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().forEach { assertEquals(tag, 0f, it.positionInRoot.x, 0f) }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("Home").assertExists()
        compose.onNodeWithTag("Sign in").assertDoesNotExist()
    }

    /**
     * The active pill belongs to the selected destination. Opening a screen over the tabs and coming back creates
     * the bar again: from its first frame the pill is where it was left, it never slides in from the start.
     */
    @Test
    fun navBarPillStaysPutAcrossNavigation() {
        var stack by mutableStateOf(listOf("Home"))
        var tab by mutableStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(stack, Modifier.fillMaxSize()) { name ->
                    Box(Modifier.fillMaxSize().testTag(name)) { if (name == "Home") WeaveNavBar(navItems, tab, { tab = it }) }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1000)

        /** The pill's centre as a share of the bar's width: 1/6, 3/6, 5/6 for the three destinations. */
        fun pill(): Float? {
            val home = compose.onAllNodesWithTag("Home").fetchSemanticsNodes().singleOrNull() ?: return null
            val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).fetchSemanticsNode()
            return (mark.positionInRoot.x - home.positionInRoot.x + mark.size.width / 2f) / home.size.width
        }
        assertEquals(1f / 6, pill()!!, 0.01f)

        // Switching tabs glides one way, without a step back.
        compose.runOnIdle { tab = 2; Snapshot.sendApplyNotifications() }
        val glide = List(60) { compose.mainClock.advanceTimeByFrame(); pill()!! }
        assertTrue("glides one way: $glide", glide.zipWithNext().all { (a, b) -> b >= a - 0.001f })
        assertEquals(5f / 6, glide.last(), 0.01f)

        for (next in listOf(listOf("Home", "Detail"), listOf("Home"))) {
            compose.runOnIdle { stack = next; Snapshot.sendApplyNotifications() }
            val seen = List(60) { compose.mainClock.advanceTimeByFrame(); pill() }
            seen.filterNotNull().forEach { assertEquals("to $next: $seen", 5f / 6, it, 0.01f) }
        }
        assertEquals(5f / 6, pill()!!, 0.01f)
    }

    @Test
    fun tabScreens() = compose.weaveSnapshot("WeaveTabScreens", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.height(Weave.space.space18 * 2)) {
            WeaveTabScreens("Inbox") { WeaveText(it, Modifier) }
        }
    }

    @Test
    fun tabSwitchNeverShowsTheEmptyPage() {
        // Two solid tabs, red and blue. Every frame of the switch the middle is red, blue or a blend of the
        // two (r + b ≈ 1); a dip through the empty page would show the theme's background instead.
        var tab by mutableStateOf("Red")
        compose.setContent {
            NorthstarTheme {
                Box(Modifier.height(Weave.space.space18).testTag("tabs")) {
                    WeaveTabScreens(tab) { t -> Box(Modifier.fillMaxSize().background(if (t == "Red") Color.Red else Color.Blue)) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        tab = "Blue"
        Snapshot.sendApplyNotifications()
        repeat(30) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val image = compose.onNodeWithTag("tabs").captureToImage().toPixelMap()
            val px = image[image.width / 2, image.height / 2]
            assertTrue("frame $frame shows $px", abs(px.red + px.blue - 1f) < 0.1f && px.green < 0.1f)
        }
    }
}
