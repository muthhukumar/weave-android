package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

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

    /** Opening a screen and going back happen in place: at no frame is a screen moved across the display. */
    @Test
    fun screensChangeInPlace() {
        var stack by mutableStateOf(listOf("List"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(stack, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) { WeaveText(name) } }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.width

        fun stayedInPlace(tag: String) {
            val box = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag moved to ${box.left}..${box.right} of $width", box.left in -0.05f * width..0.05f * width && box.right in 0.95f * width..1.05f * width)
        }

        compose.runOnIdle { stack = listOf("List", "Detail"); Snapshot.sendApplyNotifications() }
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            stayedInPlace("Detail")
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("Detail").assertExists()
        compose.onNodeWithTag("List").assertDoesNotExist()

        compose.runOnIdle { stack = listOf("List"); Snapshot.sendApplyNotifications() }
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            stayedInPlace("List")
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("List").assertExists()
        compose.onNodeWithTag("Detail").assertDoesNotExist()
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
