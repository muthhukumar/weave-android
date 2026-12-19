package com.muthukumar.weave.components

import android.content.Context
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** The nav bar: docked, floating, values, badges, selection pill, action, hiding, a11y and focus. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavBarTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @Composable get() = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )

    private val badgedItems
        @Composable get() = listOf(
            WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail, badge = WeaveBadgeValue.Count(3)),
            WeaveNavItem("today", "Today", WeaveIcons.Default.check, badge = WeaveBadgeValue.Dot),
            WeaveNavItem("alerts", "Alerts", WeaveIcons.Default.bell, badge = WeaveBadgeValue.Count(128)),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search, badge = WeaveBadgeValue.Count(0)),
        )

    @Test
    fun navBar() = compose.weaveSnapshot("WeaveNavBar", weaveVariants(TestThemes.all)) {
        WeaveNavBar(badgedItems, "inbox", {})
    }

    @Test
    fun counts() = compose.weaveSnapshot("WeaveNavBar_counts", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveNavBar(
                listOf(
                    WeaveNavItem("today", "Today", WeaveIcons.Default.check),
                    WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
                    WeaveNavItem("search", "Search", WeaveIcons.Default.search),
                ),
                "today",
                {},
            )
            WeaveNavBar(badgedItems, "today", {})
            WeaveNavBar(
                listOf(
                    WeaveNavItem("today", "Today", WeaveIcons.Default.check),
                    WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar, badge = WeaveBadgeValue.Count(3)),
                    WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail, badge = WeaveBadgeValue.Dot),
                    WeaveNavItem("alerts", "Alerts", WeaveIcons.Default.bell, badge = WeaveBadgeValue.Count(128)),
                    WeaveNavItem("search", "Search", WeaveIcons.Default.search),
                ),
                "search",
                {},
            )
        }
    }

    @Test
    fun floating() = compose.weaveSnapshot("WeaveNavBar_floating", weaveVariants(TestThemes.all)) {
        Box(Modifier.fillMaxWidth().height(Weave.space.space18 * 2), contentAlignment = Alignment.BottomCenter) {
            WeaveNavBar(
                badgedItems.take(3) + WeaveNavItem("search", "Search", WeaveIcons.Default.search),
                "inbox",
                {},
                style = WeaveNavBarStyle.Floating,
                action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}),
            )
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveNavBar_focus", NAV_ITEM_TAG_PREFIX + "Today") {
        WeaveNavBar(navItems, "today", {})
    }

    /** A badge coming or going never nudges the icon or the label, and a screen reader hears it. */
    @Test
    fun aBadgeTakesNoRoom() {
        var badge by mutableStateOf<WeaveBadgeValue?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveNavBar(
                    listOf(WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail, badge = badge), WeaveNavItem("today", "Today", WeaveIcons.Default.check)),
                    "inbox",
                    {},
                )
            }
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
    fun navBarReportsTheTappedTabByValue() {
        var selected by mutableStateOf("today")
        var taps = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveNavBar(navItems, selected, { taps++; selected = it })
            }
        }
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()
        assertEquals("search", selected)
        assertEquals(1, taps)
        // A second tap on the chosen destination changes nothing and stays silent.
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()
        assertEquals(1, taps)
        compose.onNodeWithContentDescription("Search").assertIsSelected()
        compose.onNodeWithContentDescription("Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    /** At 2× the content grows on, the bar's labels stop at 1.3×: "Components" stays whole in a third of a phone. */
    @Test
    fun navBarLabelsStopGrowingAt130Percent() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                NorthstarTheme(reduceMotion = true) { WeaveNavBar(navItems, "today", {}) }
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

    /** A theme with icon-only labels (style.navLabels = false) hides the visible label but keeps the destination's name for TalkBack. */
    @Test
    fun iconOnlyThemeHidesLabelsButKeepsTheirNames() {
        compose.setContent { FixtureTheme(reduceMotion = true) { WeaveNavBar(navItems, "today", {}) } }
        compose.waitForIdle()
        compose.onNodeWithText("Today", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Today").assertExists()
    }

    /**
     * The active pill belongs to the selected destination. Opening a screen over the tabs and coming back creates
     * the bar again: from its first frame the pill is where it was left, it never slides in from the start.
     */
    @Test
    fun navBarPillStaysPutAcrossNavigation() {
        var stack by mutableStateOf(listOf("Home"))
        var tab by mutableStateOf("today")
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
        compose.runOnIdle { tab = "search"; Snapshot.sendApplyNotifications() }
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
    fun unknownSelectedKeyDrawsNoPillAndSelectsFromNothing() {
        var selected by mutableStateOf("today")
        var navSelected = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            navSelected = Weave.colors.navSelected
            WeaveNavBar(navItems, selected, { selected = it }, modifier = Modifier.testTag("bar"))
        }
        compose.waitForIdle()
        fun pillAtRest(): Boolean {
            val bar = compose.onNodeWithTag("bar").fetchSemanticsNode()
            val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).fetchSemanticsNode()
            val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
            val x = (mark.positionInRoot.x - bar.positionInRoot.x + mark.size.width * 0.1f).toInt().coerceIn(0, image.width - 1)
            val y = (mark.positionInRoot.y - bar.positionInRoot.y + mark.size.height * 0.5f).toInt().coerceIn(0, image.height - 1)
            val p = image[x, y]
            return abs(p.red - navSelected.red) < 0.02f && abs(p.green - navSelected.green) < 0.02f && abs(p.blue - navSelected.blue) < 0.02f
        }
        assertTrue("a chosen destination draws its pill", pillAtRest())
        compose.runOnIdle { selected = "missing" }
        compose.waitForIdle()
        assertFalse("no pill for a key that is not in items", pillAtRest())
        compose.onNodeWithContentDescription("Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()
        assertEquals("search", selected)
        assertTrue("the pill is back", pillAtRest())
        compose.assertWeaveA11y()
    }

    @Test
    fun twoItemsWithTheSameKeySelectOnlyTheFirst() {
        val duplicate = listOf(
            WeaveNavItem("dup", "One", WeaveIcons.Default.check),
            WeaveNavItem("dup", "Two", WeaveIcons.Default.search),
        )
        var taps = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveNavBar(duplicate, "dup", { taps++ })
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("One").assertIsSelected()
        compose.onNodeWithContentDescription("Two").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertCountEquals(1)
        compose.onNodeWithContentDescription("Two").performClick()
        compose.waitForIdle()
        assertEquals("a duplicate of the selected key changes nothing", 0, taps)
        compose.assertWeaveA11y()
    }

    @Test
    fun itemsThatChangeOrderMoveThePillCalmly() {
        val initial = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )
        var items by mutableStateOf(initial)
        var selected by mutableStateOf("inbox")
        compose.setWeaveContent(reduceMotion = false) {
            WeaveNavBar(items, selected, { selected = it }, modifier = Modifier.testTag("bar"))
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        fun pillCentre(): Float {
            val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
            val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
            return ((mark.left + mark.right) / 2 - bar.left).value
        }
        val start = pillCentre()
        compose.runOnIdle { items = listOf(initial[1], initial[0], initial[2]) }
        val frames = compose.weaveFrames(60) { pillCentre() }
        assertTrue("the pill glides: distinct ${frames.distinct().size}", frames.distinct().size > 4)
        assertTrue("the pill moves toward the new cell: $start -> $frames", frames.zipWithNext().all { (a, b) -> b <= a + 0.01f })
        val end = frames.last()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot().width.value
        assertEquals("the pill sits in the middle of the first of three cells", bar / 6f, end, 1f)
        // Adding and removing items keeps the selected key and settles on its new cell.
        compose.mainClock.autoAdvance = true
        compose.runOnIdle {
            items = listOf(initial[0], initial[1], WeaveNavItem("alerts", "Alerts", WeaveIcons.Default.bell), initial[2])
        }
        compose.waitForIdle()
        assertEquals("selected stayed on Inbox", "inbox", selected)
        compose.onNodeWithContentDescription("Inbox").assertIsSelected()
    }

    @Test
    fun selectedIconSwapsWithoutAJump() {
        var selectedIcon by mutableStateOf(WeaveIcons.Default.check)
        compose.setWeaveContent(reduceMotion = false) {
            WeaveNavBar(
                listOf(
                    WeaveNavItem("today", "Today", WeaveIcons.Default.check, selectedIcon = selectedIcon),
                    WeaveNavItem("search", "Search", WeaveIcons.Default.search),
                ),
                "today",
                {},
                modifier = Modifier.testTag("bar"),
            )
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
        val before = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").getBoundsInRoot()
        val pixelsBefore = compose.onNodeWithTag("bar").captureToImage().toPixelMap().buffer.copyOf()
        compose.runOnIdle { selectedIcon = WeaveIcons.Default.star; Snapshot.sendApplyNotifications() }
        val bounds = compose.weaveFrames(40) { compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").getBoundsInRoot() }
        bounds.forEach { assertEquals("the item never moves", before, it) }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val pixelsAfter = compose.onNodeWithTag("bar").captureToImage().toPixelMap().buffer.copyOf()
        assertFalse("the icon changed", pixelsBefore.contentEquals(pixelsAfter))
        assertEquals(before, compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").getBoundsInRoot())
    }

    @Test
    fun floatingActionIsItsOwnButtonAndNamesItself() {
        var clicks = 0
        var selected by mutableStateOf("today")
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeaveNavBar(
                    navItems,
                    selected,
                    { selected = it },
                    style = WeaveNavBarStyle.Floating,
                    action = WeaveIconAction(WeaveIcons.Default.add, "New task", { clicks++ }),
                )
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("New task").performClick()
        compose.waitForIdle()
        assertEquals(1, clicks)

        val provider = requireNotNull(view?.accessibilityNodeProvider)
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).fetchSemanticsNode()
        assertEquals(Role.Button, action.config.getOrNull(SemanticsProperties.Role))
        assertEquals(listOf("New task"), action.config.getOrNull(SemanticsProperties.ContentDescription))
        val nodeInfo = requireNotNull(provider.createAccessibilityNodeInfo(action.id))
        assertTrue("the action is a clickable button on Android", nodeInfo.isClickable)
        val spoken = listOfNotNull(nodeInfo.contentDescription?.toString(), nodeInfo.text?.toString(), nodeInfo.actionList.firstOrNull { it.label != null && it.label != "Activate" }?.label?.toString()).joinToString(" ")
        assertEquals("the action says its name once: $spoken", 1, Regex("New task").findAll(spoken).count())
        val actionBounds = compose.onNodeWithTag(NAV_ACTION_TAG).getBoundsInRoot()
        assertEquals(56f, actionBounds.width.value, 0.5f)
        assertEquals(56f, actionBounds.height.value, 0.5f)

        val item = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode()
        assertEquals("the item is a tab, not a button", Role.Tab, item.config.getOrNull(SemanticsProperties.Role))
        val itemInfo = requireNotNull(provider.createAccessibilityNodeInfo(item.id))
        assertTrue("selected is reported to Android", itemInfo.isSelected)
        assertEquals(listOf("Today"), item.config.getOrNull(SemanticsProperties.ContentDescription))
        val itemSpoken = listOfNotNull(itemInfo.contentDescription?.toString(), itemInfo.text?.toString()).joinToString(" ")
        assertEquals("Today is said once: ${itemSpoken.ifEmpty { "in semantics" }}", 1, Regex("Today").findAll(itemSpoken.ifEmpty { "Today" }).count())
    }

    @Test
    fun tabGoesFromTheLastItemToTheAction() {
        var modes: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            modes = LocalInputModeManager.current
            WeaveNavBar(
                navItems,
                "today",
                {},
                style = WeaveNavBarStyle.Floating,
                action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}),
            )
        }
        compose.runOnIdle { modes!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        val last = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Search")
        last.requestFocus()
        compose.waitForIdle()
        assertTrue(last.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        last.performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).fetchSemanticsNode()
        assertEquals(Role.Button, action.config.getOrNull(SemanticsProperties.Role))
        assertTrue("Tab reaches the action", action.config.getOrNull(SemanticsProperties.Focused) == true)
        assertTrue("focus is not still on the item", last.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) != true)
    }

    @Test
    fun disabledActionIgnoresTapsAndIsReportedDisabled() {
        var clicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveNavBar(
                navItems,
                "today",
                {},
                style = WeaveNavBarStyle.Floating,
                action = WeaveIconAction(WeaveIcons.Default.add, "New task", { clicks++ }, enabled = false),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(NAV_ACTION_TAG).performClick()
        compose.waitForIdle()
        assertEquals(0, clicks)
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).fetchSemanticsNode()
        assertNotNull(action.config.getOrNull(SemanticsProperties.Disabled))
        compose.assertWeaveA11y()
    }

    @Test
    fun floatingTouchTargetsStayWholeWithFiveItemsAndActionAtTwoHundredPercent() {
        var clicks = 0
        var selected by mutableStateOf("today")
        val five = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
            WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail),
            WeaveNavItem("alerts", "Alerts", WeaveIcons.Default.bell),
            WeaveNavItem("search", "A very long destination name", WeaveIcons.Default.search),
        )
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            Box(Modifier.width(320.dp)) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    WeaveNavBar(
                        five,
                        selected,
                        { selected = it },
                        style = WeaveNavBarStyle.Floating,
                        action = WeaveIconAction(WeaveIcons.Default.add, "New task", { clicks++ }),
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).getBoundsInRoot()
        assertEquals(56f, action.width.value, 0.5f)
        assertEquals(56f, action.height.value, 0.5f)
        for (item in five) {
            val bounds = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + item.label).getBoundsInRoot()
            assertTrue("${item.label} target width ${bounds.width}", bounds.width.value >= 47.9f)
            assertTrue("${item.label} target height ${bounds.height}", bounds.height.value >= 47.9f)
        }
        compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "A very long destination name").performClick()
        compose.waitForIdle()
        assertEquals("search", selected)
        compose.onNodeWithContentDescription("New task").performClick()
        compose.waitForIdle()
        assertEquals(1, clicks)
        val bar = compose.onNodeWithTag(NAV_FLOATING_BAR_TAG).getBoundsInRoot()
        assertTrue("the whole group stays inside the 320 dp screen: ${bar.left}..${bar.right}", bar.left.value >= 0f && bar.right.value <= 320f)
    }

    @Test
    fun floatingBarIsInsetAboveTheNavigationBarAndCapsAtContentWidth() {
        var selected by mutableStateOf("today")
        var density = 1f
        var gutter = 0f
        var root: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gutter = Weave.space.screenGutter.value
            root = LocalView.current.rootView
            Box(Modifier.fillMaxSize().testTag("screen"), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(
                    navItems,
                    selected,
                    { selected = it },
                    style = WeaveNavBarStyle.Floating,
                    action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}),
                )
            }
        }
        compose.waitForIdle()
        fun dpPx(v: Int) = (v * density).toInt()
        dispatchInsets(
            root!!,
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, dpPx(24)))
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val bar = compose.onNodeWithTag(NAV_FLOATING_BAR_TAG).getBoundsInRoot()
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).getBoundsInRoot()
        assertEquals("inset from the start side", gutter, (bar.left - screen.left).value, 1.5f)
        assertEquals("the action ends at the gutter", screen.right.value - gutter, action.right.value, 1.5f)
        assertEquals("above the navigation bar and the bottom gutter", gutter + 24f, (screen.bottom - bar.bottom).value, 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun floatingBarCapsAtContentMaxWidthOnATabletLikeWindow() {
        var selected by mutableStateOf("today")
        compose.setWeaveContent(window = WeaveTestWidth.PhoneLandscape, reduceMotion = true) {
            Box(Modifier.fillMaxSize().testTag("screen"), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(
                    navItems,
                    selected,
                    { selected = it },
                    style = WeaveNavBarStyle.Floating,
                    action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}),
                )
            }
        }
        compose.waitForIdle()
        val bar = compose.onNodeWithTag(NAV_FLOATING_BAR_TAG).getBoundsInRoot()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        assertTrue("the floating bar stays within contentMaxWidth: ${bar.width}", bar.width.value <= 640f + 0.5f)
        assertEquals("it is centred on a wide window", screen.left.value + screen.width.value / 2f, bar.left.value + bar.width.value / 2f, 2f)
    }

    @Test
    fun floatingBarPassesTouchesBesideItToTheContent() {
        var behind = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveSurface(
                    action = WeaveAction.Click({ behind++ }),
                    indication = WeaveIndication.NoRipple,
                    modifier = Modifier.fillMaxSize(),
                ) {}
                WeaveNavBar(
                    navItems,
                    "today",
                    {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                    style = WeaveNavBarStyle.Floating,
                )
            }
        }
        compose.waitForIdle()
        compose.onRoot().performTouchInput {
            // In the side gutter beside the pill, at the pill's own height.
            click(Offset(4f, height - (16f + 32f)))
        }
        compose.waitForIdle()
        assertEquals("a touch beside the floating bar reaches the content", 1, behind)
    }

    @Test
    fun floatingBarMirrorsInRightToLeft() {
        var selected by mutableStateOf("today")
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    WeaveNavBar(
                        navItems,
                        selected,
                        { selected = it },
                        style = WeaveNavBarStyle.Floating,
                        action = WeaveIconAction(WeaveIcons.Default.add, "New task", {}),
                    )
                }
            }
        }
        compose.waitForIdle()
        val bar = compose.onNodeWithTag(NAV_FLOATING_BAR_TAG).getBoundsInRoot()
        val action = compose.onNodeWithTag(NAV_ACTION_TAG).getBoundsInRoot()
        val today = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").getBoundsInRoot()
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("in RTL the action starts the group on the left", bar.left.value, action.left.value, 1f)
        assertTrue("the destinations come after the action in RTL: ${action.right} < ${today.left}", action.right.value <= today.left.value + 0.5f)
        assertEquals("the pill sits over the first destination in RTL", today.left.value + today.width.value / 2f, mark.left.value + mark.width.value / 2f, 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun hideOnScrollSlidesTheBarAwayAndBackAtTheTop() {
        lateinit var behavior: WeaveScrollBehavior
        var selected by mutableStateOf("today")
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
            Box(Modifier.fillMaxSize().testTag("screen"), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(navItems, selected, { selected = it }, scrollBehavior = behavior, modifier = Modifier.testTag("bar"))
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val shown = compose.onNodeWithTag("bar").getBoundsInRoot()
        assertTrue("shown", shown.height.value > 20f)
        compose.runOnIdle { scroll(behavior, -10000f) }
        compose.waitForIdle()
        val hidden = compose.onNodeWithTag("bar").getBoundsInRoot()
        assertTrue("the bar is moved off screen for TalkBack and touch: $hidden", hidden.top.value >= screen.bottom.value - 0.5f)
        compose.runOnIdle { scroll(behavior, 10000f) }
        compose.waitForIdle()
        val back = compose.onNodeWithTag("bar").getBoundsInRoot()
        assertTrue("it comes back at the top", back.height.value > 20f)
    }

    @Test
    fun withTalkBackOnTheBarNeverHides() {
        var context: Context? = null
        lateinit var behavior: WeaveScrollBehavior
        compose.setWeaveContent(reduceMotion = true) {
            context = LocalContext.current
            behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
            WeaveNavBar(navItems, "today", {}, scrollBehavior = behavior)
        }
        val manager = context!!.getSystemService(AccessibilityManager::class.java)
        shadowOf(manager).setTouchExplorationEnabled(true)
        compose.waitForIdle()
        val before = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { scroll(behavior, -10000f) }
        compose.waitForIdle()
        val item = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode().boundsInRoot
        assertEquals("with TalkBack on, the bar stays on screen", before, item)
        shadowOf(manager).setTouchExplorationEnabled(false)
    }

    @Test
    fun aBarWithKeyboardFocusDoesNotHide() {
        lateinit var behavior: WeaveScrollBehavior
        var modes: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            modes = LocalInputModeManager.current
            behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
            WeaveNavBar(navItems, "today", {}, scrollBehavior = behavior)
        }
        compose.runOnIdle { modes!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").requestFocus()
        compose.waitForIdle()
        val before = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { scroll(behavior, -10000f) }
        compose.waitForIdle()
        val item = compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode().boundsInRoot
        assertEquals("with focus inside, the bar stays on screen", before, item)
    }

    @Test
    fun aLateOrRefusingCallerLeavesTheBarUsable() {
        var selected by mutableStateOf("today")
        var requested = mutableStateOf<String?>(null)
        var accept = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveNavBar(navItems, selected, { requested.value = it; if (accept) selected = it })
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        assertEquals("search", requested.value)
        assertEquals("today", selected)
        compose.onNodeWithContentDescription("Today").assertIsSelected()
        compose.runOnIdle { accept = true; selected = requested.value!! }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").assertIsSelected()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").assertIsSelected()
    }

    @Test
    fun aChangeInTheMiddleOfTheAnimationRetargets() {
        var selected by mutableStateOf("today")
        val four = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
            WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )
        compose.setWeaveContent(reduceMotion = false) {
            WeaveNavBar(four, selected, { selected = it }, modifier = Modifier.testTag("bar"))
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
        fun centre(): Float {
            val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
            val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
            return ((mark.left + mark.right) / 2 - bar.left).value
        }
        compose.runOnIdle { selected = "search"; Snapshot.sendApplyNotifications() }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { selected = "inbox"; Snapshot.sendApplyNotifications() }
        val frames = compose.weaveFrames(80) { centre() }
        assertTrue("more than four values", frames.distinct().size > 4)
        val barW = compose.onNodeWithTag("bar").getBoundsInRoot().width.value
        assertEquals("ends over the third of four cells", barW * 5f / 8f, frames.last(), 1f)
        assertTrue("never jumps back to the start: $frames", frames.all { it > barW * 1f / 8f })
    }

    @Test
    fun dockedRowsKeepTheirHeightInAnIntrinsicParent() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(320.dp)) {
                    WeaveNavBar(navItems, "today", {}, Modifier.testTag("plain"))
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) { WeaveNavBar(navItems, "today", {}) }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue("plain $plain px", plain > 0)
        assertEquals("same height in an intrinsic parent", plain, row)
    }

    @Test
    fun reduceMotionSnapsThePillWithoutInBetweenFrames() {
        var selected by mutableStateOf("today")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveNavBar(navItems, selected, { selected = it }, modifier = Modifier.testTag("bar"))
        }
        compose.mainClock.advanceTimeBy(1000)
        fun centre(): Float {
            val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
            val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
            return ((mark.left + mark.right) / 2 - bar.left).value
        }
        val barW = compose.onNodeWithTag("bar").getBoundsInRoot().width.value
        val start = centre() / barW
        assertEquals("starts over the first cell", 1f / 6f, start, 0.01f)
        compose.runOnIdle { selected = "search"; Snapshot.sendApplyNotifications() }
        val frames = List(6) { compose.mainClock.advanceTimeByFrame(); centre() / barW }
        val target = 5f / 6f
        assertTrue("no in-between position: $frames", frames.none { it > start + 0.01f && it < target - 0.01f })
        assertTrue("it snaps by a couple of frames: $frames", frames.take(4).any { abs(it - target) <= 0.01f })
    }

    @Test
    fun theBarHidesWhileTheKeyboardIsOpen() {
        var root: View? = null
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            root = LocalView.current.rootView
            density = LocalDensity.current.density
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(navItems, "today", {})
            }
        }
        compose.waitForIdle()
        assertTrue("the bar is shown without a keyboard", compose.onAllNodesWithTag(NAV_BAR_TAG).fetchSemanticsNodes().any { it.boundsInRoot.height > 20f })
        dispatchInsets(
            root!!,
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, (300 * density).toInt()))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build(),
        )
        val bars = compose.onAllNodesWithTag(NAV_BAR_TAG).fetchSemanticsNodes()
        assertTrue("the bar hides while the keyboard is open", bars.all { it.boundsInRoot.height < 1f })
    }

    @Test
    fun indianLabelsStayWholeWithoutClipping() {
        val labels = listOf("இன்று", "நாளை", "श्रीमान")
        val items = labels.mapIndexed { i, label -> WeaveNavItem("k$i", label, WeaveIcons.Default.check) }
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.width(320.dp)) {
                WeaveNavBar(items, "k0", {})
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        for (label in labels) compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + label).assertExists()
    }

    @Test
    fun anEmptyBarDrawsNothingAndCrashesNothing() {
        var selected by mutableStateOf("missing")
        var items by mutableStateOf(emptyList<WeaveNavItem<String>>())
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 2), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(items, selected, { selected = it })
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.runOnIdle {
            items = listOf(WeaveNavItem("today", "Today", WeaveIcons.Default.check))
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onNodeWithContentDescription("Today").performClick()
        compose.waitForIdle()
        assertEquals("today", selected)
        compose.assertWeaveA11y()
    }

    private fun scroll(behavior: WeaveScrollBehavior, delta: Float) {
        val conn = behavior.nestedScrollConnection
        conn.onPostScroll(Offset(0f, delta), Offset.Zero, NestedScrollSource.UserInput)
    }

    private fun dispatchInsets(root: View, insets: WindowInsetsCompat) {
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(root, insets) }
        compose.waitForIdle()
    }

    private fun barColorBox(image: androidx.compose.ui.graphics.PixelMap, color: Color): IntArray {
        var l = Int.MAX_VALUE
        var t = Int.MAX_VALUE
        var r = -1
        var b = -1
        for (x in 0 until image.width) for (y in 0 until image.height) {
            val c = image[x, y]
            if (abs(c.red - color.red) < 0.004f && abs(c.green - color.green) < 0.004f && abs(c.blue - color.blue) < 0.004f) {
                if (x < l) l = x
                if (y < t) t = y
                if (x > r) r = x
                if (y > b) b = y
            }
        }
        return intArrayOf(l, t, r, b)
    }

    @Test
    fun pressingADestinationLeavesThePillStill() {
        var pillColor = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                pillColor = Weave.colors.navSelected
                WeaveNavBar(navItems, "today", {}, Modifier.testTag(NAV_BAR_TAG))
            }
        }
        compose.waitForIdle()
        val pill = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true)
        val rest = barColorBox(pill.captureToImage().toPixelMap(), pillColor)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Upcoming").performTouchInput { down(center) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressed = barColorBox(pill.captureToImage().toPixelMap(), pillColor)
        compose.onNodeWithTag(NAV_ITEM_TAG_PREFIX + "Upcoming").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        assertTrue("the pill was not found", rest[0] >= 0 && rest[2] > rest[0])
        assertEquals("pressing a destination scaled the pill", rest.toList(), pressed.toList())
    }
}
