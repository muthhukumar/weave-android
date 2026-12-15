package com.muthukumar.weave.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.testing.setWeaveContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Faults found in the review of W1-09. All sizes are raw pixels. */
@RunWith(RobolectricTestRunner::class)
class WeaveScaffoldReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val items = listOf(
        WeaveNavItem("today", "Today", WeaveIcons.Default.check),
        WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
        WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail),
        WeaveNavItem("alerts", "Alerts", WeaveIcons.Default.bell),
    )

    private fun rect(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun navigationBar(bottom: Int) {
        compose.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(
                compose.activity.window.decorView,
                WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom)).build(),
            )
        }
        compose.waitForIdle()
    }

    /** A tab's screen often has a scaffold of its own inside the app's. */
    @Test
    fun aScaffoldInsideAnotherDoesNotPadTwice() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveScaffold {
                Box(Modifier.fillMaxSize().testTag("outer")) {
                    WeaveScaffold { Box(Modifier.fillMaxSize().testTag("inner")) }
                }
            }
        }
        navigationBar(60)
        assertEquals("the inner content ends with the outer", rect("outer").bottom, rect("inner").bottom, 1f)
    }

    /** With a bar below it, the app's scaffold has nothing left to keep clear of, and neither has the screen inside. */
    @Test
    fun aScaffoldAboveTheAppsBarDoesNotPadForTheNavigationBar() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveScaffold(bottomBar = { WeaveNavBar(items, "today", {}, Modifier.testTag("bar")) }) {
                WeaveScaffold { Box(Modifier.fillMaxSize().testTag("inner")) }
            }
        }
        navigationBar(60)
        assertEquals(rect("bar").top, rect("inner").bottom, 1f)
    }

    /** A screen that asks for no insets keeps its list behind the navigation bar, but not its "+" button. */
    @Test
    fun withoutContentInsetsTheFloatingActionStillClearsTheNavigationBar() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveScaffold(
                Modifier.testTag("screen"),
                floatingAction = { WeaveFab(WeaveIcons.Default.add, "New task", {}, Modifier.testTag("fab")) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { Box(Modifier.fillMaxSize().testTag("content")) }
        }
        val before = rect("fab").bottom
        navigationBar(60)
        assertEquals(rect("screen").bottom, rect("content").bottom, 1f)
        assertEquals("the button is lifted by the bar", before - 60f, rect("fab").bottom, 1f)
    }

    /** A bar that slides away leaves its room to the content, not an empty strip. */
    @Test
    fun aHiddenBarGivesItsRoomToTheContent() {
        lateinit var behavior: WeaveScrollBehavior
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
            WeaveScaffold(
                Modifier.testTag("screen"),
                bottomBar = { WeaveNavBar(items, "today", {}, scrollBehavior = behavior) },
                scrollBehavior = behavior,
            ) { LazyColumn(Modifier.fillMaxSize().testTag("content")) { items(60) { WeaveListRow("Row $it") } } }
        }
        compose.waitForIdle()
        val shown = rect("content").bottom
        fun scroll(by: Float) {
            compose.runOnIdle { behavior.nestedScrollConnection.onPostScroll(Offset(0f, by), Offset.Zero, NestedScrollSource.UserInput) }
            compose.waitForIdle()
        }
        scroll(-10_000f)
        assertEquals("the content reaches the bottom", rect("screen").bottom, rect("content").bottom, 1f)
        scroll(10_000f)
        assertEquals("and gives the room back", shown, rect("content").bottom, 1f)
    }

    /** At 320 dp five targets, the action, an 8 dp gap and 8 dp at each side fit exactly. */
    @Test
    fun theActionDoesNotTouchTheFloatingBarWhileThereIsRoom() {
        var width by mutableStateOf(320)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(0.5f, 1f)) {
                Box(Modifier.width(width.dp)) {
                    WeaveNavBar(items, "today", {}, style = WeaveNavBarStyle.Floating, action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}))
                }
            }
        }
        for (dp in listOf(320, 330, 340, 360)) {
            compose.runOnIdle { width = dp }
            compose.waitForIdle()
            val last = compose.onNodeWithContentDescription("Alerts").fetchSemanticsNode().boundsInRoot
            val action = compose.onNodeWithTag(NAV_ACTION_TAG).fetchSemanticsNode().boundsInRoot
            assertTrue("$dp dp: gap ${action.left - last.right} px, 4 wanted", action.left - last.right >= 3.5f)
            assertTrue("$dp dp: target ${last.width} px, 24 wanted", last.width >= 23.5f)
        }
    }

    /** The bar's labels stop growing at `navLabelMaxScale`; the rail is as narrow, so a word like "Search" would break in two. */
    @Test
    fun aShortRailLabelStaysOnOneLineAtDoubleText() {
        var scale by mutableStateOf(1f)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) { RailOnly() }
        }
        fun height() = compose.onNodeWithText("Search", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
        val single = height()
        compose.runOnIdle { scale = 2f }
        compose.waitForIdle()
        assertTrue("one line is $single high, at 200% ${height()}", height() < single * 1.6f)
    }

    @Composable
    private fun RailOnly() = WeaveNavRail(items, "today", {})
}
