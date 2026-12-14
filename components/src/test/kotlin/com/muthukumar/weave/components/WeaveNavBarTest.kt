package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The nav bar: its badges, its pill and the labels that stop growing. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavBarTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @androidx.compose.runtime.Composable get() = listOf(
            WeaveNavItem(Weave.icons.check, "Today"),
            WeaveNavItem(Weave.icons.calendar, "Upcoming"),
            WeaveNavItem(Weave.icons.search, "Search"),
        )

    /** A badge coming or going never nudges the icon or the label, and a screen reader hears it. */
    @Test
    fun aBadgeTakesNoRoom() {
        var badge by mutableStateOf<WeaveBadgeValue?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveNavBar(listOf(WeaveNavItem(Weave.icons.mail, "Inbox", badge), WeaveNavItem(Weave.icons.check, "Today")), 0, {}) }
        }
        fun label() = compose.onNodeWithText("Inbox", useUnmergedTree = true).getBoundsInRoot()
        val before = label()
        for (b in listOf(WeaveBadgeValue.Dot to "New", WeaveBadgeValue.Count(3) to "3 new", WeaveBadgeValue.Count(128) to "99+ new")) {
            badge = b.first
            compose.waitForIdle()
            assertEquals(before, label())
            compose.onNodeWithContentDescription("Inbox").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, b.second))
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
}
