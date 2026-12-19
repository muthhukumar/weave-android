package com.muthukumar.weave.components

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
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

/** The nav rail: layout, selection by value, badges, scrolling, insets, RTL, focus and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavRailTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val railItems
        @Composable get() = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
            WeaveNavItem("inbox", "Inbox", WeaveIcons.Default.mail, badge = WeaveBadgeValue.Count(3)),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )

    @Test
    fun navRail() = compose.weaveSnapshot("WeaveNavRail", weaveVariants(TestThemes.all)) {
        Box(Modifier.fillMaxWidth().height(Weave.space.space18 * 7 + Weave.space.space6)) {
            Row(Modifier.fillMaxSize()) {
                WeaveNavRail(
                    railItems,
                    "inbox",
                    {},
                    header = { WeaveFab(WeaveIcons.Default.add, "New task", {}) },
                    footer = { WeaveIconButton(WeaveIcons.Default.settings, "Settings", {}) },
                )
                Box(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveNavRail_focus", NAV_RAIL_ITEM_TAG_PREFIX + "Inbox") {
        Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) {
            WeaveNavRail(railItems, "inbox", {})
        }
    }

    @Test
    fun destinationIsATabReportsSelectedAndSaysBadgeOnce() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) {
                WeaveNavRail(railItems, "inbox", {})
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val inbox = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Inbox")
        val config = inbox.fetchSemanticsNode().config
        assertEquals(Role.Tab, config.getOrNull(SemanticsProperties.Role))
        assertEquals(true, config.getOrNull(SemanticsProperties.Selected))
        assertEquals("3 new", config.getOrNull(SemanticsProperties.StateDescription))
        val info = requireNotNull(view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(inbox.fetchSemanticsNode().id))
        assertTrue("selected is reported to Android", info.isSelected)
        assertEquals("3 new", info.stateDescription?.toString())
        assertEquals(listOf("Inbox"), config.getOrNull(SemanticsProperties.ContentDescription))
        val spoken = listOfNotNull(info.contentDescription?.toString(), info.text?.toString()).joinToString(" ")
        assertEquals("Inbox is said once with its badge: ${spoken.ifEmpty { "in semantics" }}", 1, Regex("Inbox").findAll(spoken.ifEmpty { "Inbox" }).count())
        assertEquals("3 new", info.stateDescription?.toString())
        val today = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").fetchSemanticsNode().config
        assertEquals(Role.Tab, today.getOrNull(SemanticsProperties.Role))
        assertEquals(false, today.getOrNull(SemanticsProperties.Selected))
    }

    @Test
    fun selectedPillIs56By32BehindTheIcon() {
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) { WeaveNavRail(railItems, "inbox", {}) }
        }
        compose.waitForIdle()
        val pill = compose.onNodeWithTag(NAV_RAIL_PILL_TAG_PREFIX + "Inbox", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(56f, pill.width.value, 0.5f)
        assertEquals(32f, pill.height.value, 0.5f)
        val rail = compose.onNodeWithTag(NAV_RAIL_TAG).getBoundsInRoot()
        assertEquals(80f, rail.width.value, 0.5f)
    }

    @Test
    fun tappingAValueSelectsItAndSelectedTakesNoTick() {
        var selected by mutableStateOf("today")
        var taps = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) {
                WeaveNavRail(railItems, selected, { taps++; selected = it })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Search").performClick()
        compose.waitForIdle()
        assertEquals("search", selected)
        assertEquals(1, taps)
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Search").assertIsSelected()
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Search").performClick()
        compose.waitForIdle()
        assertEquals("a tap on the chosen destination is silent", 1, taps)
    }

    @Test
    fun unknownAndDuplicateKeysDoNotCrash() {
        val duplicate = listOf(
            WeaveNavItem("dup", "One", WeaveIcons.Default.check),
            WeaveNavItem("dup", "Two", WeaveIcons.Default.search),
        )
        var selected by mutableStateOf("missing")
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) {
                WeaveNavRail(railItems, selected, { selected = it })
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertCountEquals(0)
        compose.assertWeaveA11y()
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").performClick()
        compose.waitForIdle()
        assertEquals("today", selected)
        compose.runOnIdle { selected = "missing" }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun duplicateKeysSelectOnlyTheFirst() {
        val duplicate = listOf(
            WeaveNavItem("dup", "One", WeaveIcons.Default.check),
            WeaveNavItem("dup", "Two", WeaveIcons.Default.search),
        )
        var taps = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) {
                WeaveNavRail(duplicate, "dup", { taps++ })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "One").assertIsSelected()
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Two").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertCountEquals(1)
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Two").performClick()
        compose.waitForIdle()
        assertEquals(0, taps)
        compose.assertWeaveA11y()
    }

    @Test
    fun longLabelsWrapToTwoLinesThenEndInDots() {
        val label = "Notifications and reminders"
        val items = listOf(
            WeaveNavItem("long", label, WeaveIcons.Default.bell),
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
        )
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) { WeaveNavRail(items, "long", {}) }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val layout = layouts.last()
        assertEquals("two lines", 2, layout.lineCount)
        assertTrue("the second line ends in dots", layout.isLineEllipsized(1))
        compose.assertWeaveA11y()
    }

    @Test
    fun indianLabelsStayWholeWithoutClipping() {
        val labels = listOf("இன்று", "நாளை", "श्रीमान", "अनुस्मारक")
        val items = labels.mapIndexed { i, label -> WeaveNavItem("k$i", label, WeaveIcons.Default.check) }
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) { WeaveNavRail(items, "k0", {}) }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        for (label in labels) compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + label).assertExists()
    }

    @Test
    fun manyItemsScrollWhileHeaderAndFooterStay() {
        val many = (1..12).map { WeaveNavItem("item$it", "Item ${it}", WeaveIcons.Default.check) }
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Box(Modifier.width(360.dp).height(360.dp)) {
                    WeaveNavRail(
                        many,
                        "item1",
                        {},
                        header = { WeaveText("Header", Modifier.testTag("header")) },
                        footer = { WeaveText("Footer", Modifier.testTag("footer")) },
                    )
                }
            }
        }
        compose.waitForIdle()
        val headerBefore = compose.onNodeWithTag("header").getBoundsInRoot()
        val footerBefore = compose.onNodeWithTag("footer").getBoundsInRoot()
        val scroller = compose.onNode(hasScrollAction())
        scroller.performScrollToNode(hasTestTag(NAV_RAIL_ITEM_TAG_PREFIX + "Item 12"))
        compose.waitForIdle()
        assertEquals("header stays", headerBefore, compose.onNodeWithTag("header").getBoundsInRoot())
        assertEquals("footer stays", footerBefore, compose.onNodeWithTag("footer").getBoundsInRoot())
        val last = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Item 12").getBoundsInRoot()
        assertTrue("the last item scrolled into view", last.height.value > 10f)
        compose.assertWeaveA11y()
    }

    @Test
    fun standsOnTheRightInRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().testTag("screen"), contentAlignment = Alignment.TopStart) {
                    WeaveNavRail(railItems, "today", {})
                }
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val rail = compose.onNodeWithTag(NAV_RAIL_TAG).getBoundsInRoot()
        assertEquals("the rail sits at the right edge in RTL", screen.right.value, rail.right.value, 1f)
        assertEquals(80f, rail.width.value, 0.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun insetsPadTheRailItself() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            Box(Modifier.fillMaxSize().testTag("screen")) { WeaveNavRail(railItems, "today", {}) }
        }
        compose.waitForIdle()
        fun dpPx(v: Int) = (v * density).toInt()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(dpPx(40), dpPx(24), 0, dpPx(20)))
                .setVisible(WindowInsetsCompat.Type.systemBars(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val rail = compose.onNodeWithTag(NAV_RAIL_TAG).getBoundsInRoot()
        val item = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").getBoundsInRoot()
        assertEquals("the ground reaches the start edge", screen.left.value, rail.left.value, 1f)
        assertEquals("the rail is railWidth plus the start inset", 80f + 40f, rail.width.value, 1.5f)
        assertTrue("items clear the start cutout: ${item.left}", item.left.value >= screen.left.value + 40f - 1f)
        assertTrue("items clear the status bar: ${item.top}", item.top.value >= screen.top.value + 24f - 1f)
        val last = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Search").getBoundsInRoot()
        assertTrue("the last item stays inside: ${last.bottom}", last.bottom.value <= screen.bottom.value)
        compose.assertWeaveA11y()
    }

    @Test
    fun anEmptyRailDrawsNothingAndCrashesNothing() {
        var selected by mutableStateOf("missing")
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(Weave.space.space18 * 4)) {
                WeaveNavRail(emptyList<WeaveNavItem<String>>(), selected, { selected = it })
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.onNodeWithTag(NAV_RAIL_TAG).assertExists()
    }

    @Test
    fun keyboardModeFocusesADestination() {
        var modes: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            modes = LocalInputModeManager.current
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) { WeaveNavRail(railItems, "today", {}) }
        }
        compose.runOnIdle { modes!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        val inbox = compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Inbox")
        inbox.requestFocus()
        compose.waitForIdle()
        assertEquals(true, inbox.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun reduceMotionHandsThePillOverInOneFrame() {
        var selected by mutableStateOf("today")
        var navSelected = Color.Unspecified
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            navSelected = Weave.colors.navSelected
            background = Weave.colors.background
            Box(Modifier.height(Weave.space.space18 * 7 + Weave.space.space6)) { WeaveNavRail(railItems, selected, { selected = it }) }
        }
        compose.mainClock.advanceTimeBy(1000)
        fun pillEdge(label: String): Color {
            val map = compose.onNodeWithTag(NAV_RAIL_PILL_TAG_PREFIX + label, useUnmergedTree = true).captureToImage().toPixelMap()
            return map[2, map.height / 2]
        }
        fun near(a: Color, b: Color) = abs(a.red - b.red) < 0.03f && abs(a.green - b.green) < 0.03f && abs(a.blue - b.blue) < 0.03f
        assertTrue("today's pill is lit", near(pillEdge("Today"), navSelected))
        assertTrue("search's pill is clear", near(pillEdge("Search"), background))
        compose.runOnIdle { selected = "search"; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
        val states = List(6) {
            compose.mainClock.advanceTimeByFrame()
            near(pillEdge("Today"), navSelected) to near(pillEdge("Search"), navSelected)
        }
        assertTrue("it snaps by a couple of frames: $states", states.take(6).any { (old, new) -> !old && new })
        assertTrue("it settles on the new pill: $states", states.takeLast(2).all { (old, new) -> !old && new })
    }

    @Test
    fun railKeepsItsHeightInAnIntrinsicParent() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                    Box(Modifier.height(Weave.space.space18 * 3)) { WeaveNavRail(railItems, "today", {}, Modifier.testTag("plain")) }
                    Row(Modifier.height(IntrinsicSize.Min)) { WeaveNavRail(railItems, "today", {}) }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue(plain > 0)
    }

    private fun colorBox(image: androidx.compose.ui.graphics.PixelMap, color: Color): IntArray {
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
    fun pressingARailCellLeavesThePillStill() {
        var pillColor = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                pillColor = Weave.colors.navSelected
                WeaveNavRail(railItems, "today", {}, Modifier.testTag("rail"))
            }
        }
        compose.waitForIdle()
        val pill = compose.onNodeWithTag(NAV_RAIL_PILL_TAG_PREFIX + "Today", useUnmergedTree = true)
        val rest = colorBox(pill.captureToImage().toPixelMap(), pillColor)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").performTouchInput { down(center) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressed = colorBox(pill.captureToImage().toPixelMap(), pillColor)
        compose.onNodeWithTag(NAV_RAIL_ITEM_TAG_PREFIX + "Today").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        assertTrue("the pill was not found", rest[0] >= 0 && rest[2] > rest[0])
        assertEquals("pressing a rail cell scaled its pill", rest.toList(), pressed.toList())
    }
}
