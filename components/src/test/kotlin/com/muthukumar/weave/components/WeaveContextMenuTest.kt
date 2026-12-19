package com.muthukumar.weave.components

import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalDensity
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowWindowManagerImpl

/** The context menu modifier: where it opens, what it leaves alone, and where it stays. */
@RunWith(RobolectricTestRunner::class)
class WeaveContextMenuTest {
    @get:Rule val compose = createComposeRule()

    private var clicks = 0

    private fun frame(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit = { dismiss -> WeaveMenuItem("Copy", { dismiss() }) },
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.fillMaxSize().padding(Weave.space.space4)) {
                        WeaveCard(Modifier.testTag("row").weaveContextMenu(content = content), onClick = { clicks++ }) { WeaveText("A row") }
                    }
                }
            }
        }
    }

    private fun rowBounds() = compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot

    private fun popupSize() = compose.onNode(isPopup()).fetchSemanticsNode().size

    /** Where the popup window really is: the WindowManager layout params of its view, as the system places it. */
    private fun popupOffset(): IntOffset {
        val windowManager = RuntimeEnvironment.getApplication().getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val popup = (shadowOf(windowManager) as ShadowWindowManagerImpl).views.last { it.javaClass.simpleName == "PopupLayout" }
        val params = popup.layoutParams as WindowManager.LayoutParams
        return IntOffset(params.x, params.y)
    }

    /** The menu card's visible corner is inside the popup's shadow margin (space1 = 4dp). */
    private fun cardOffset(): IntOffset = popupOffset() + IntOffset(4, 4)

    private fun hasPopup(): Boolean = compose.onAllNodes(isPopup()).fetchSemanticsNodes().isNotEmpty()

    /** A finger's long press: down, hold past the long-press time, up. */
    private fun longPress(tag: String, at: Offset) {
        compose.onNodeWithTag(tag).performTouchInput { down(at) }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag(tag).performTouchInput { up() }
        compose.waitForIdle()
    }

    /** A long press opens the menu at the finger, and no click follows the release. */
    @Test
    fun aLongPressOpensAtTheFingerWithoutAClick() {
        frame()
        val row = rowBounds()
        longPress("row", Offset(60f, 30f))
        assertTrue("no menu opened", hasPopup())
        assertEquals(IntOffset((row.left + 60).toInt(), (row.top + 30).toInt()), cardOffset())
        assertEquals("the long press also clicked", 0, clicks)
    }

    /** A row with a long press of its own keeps it: the menu adds its own, it does not replace the row's. */
    @Test
    fun aRowsOwnLongPressStillRuns() {
        var own = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveListRow(
                    "Notifications",
                    Modifier.testTag("row").weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) },
                    onLongClick = { own++ },
                )
            }
        }
        compose.onNodeWithTag("row").performTouchInput { longClick(center) }
        compose.waitForIdle()
        assertEquals("the row's own long press did not run", 1, own)
        assertTrue("the menu did not open", hasPopup())
    }

    /** An ordinary tap is still the row's own: the modifier takes nothing from it. */
    @Test
    fun anOrdinaryTapStillClicksTheRow() {
        frame()
        compose.onNodeWithTag("row").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(1, clicks)
        assertTrue("a tap opened the menu", !hasPopup())
    }

    /** A right click opens at the pointer. */
    @Test
    fun aRightClickOpensAtThePointer() {
        frame()
        val row = rowBounds()
        compose.onNodeWithTag("row").performMouseInput { rightClick(Offset(40f, 20f)) }
        compose.waitForIdle()
        assertEquals(IntOffset((row.left + 40).toInt(), (row.top + 20).toInt()), cardOffset())
    }

    /** A finger that moves is a scroll, not a long press: nothing opens. */
    @Test
    fun movingTheFingerCancelsTheMenu() {
        frame()
        compose.onNodeWithTag("row").performTouchInput {
            down(center)
            moveBy(Offset(0f, 120f))
            up()
        }
        compose.waitForIdle()
        assertTrue("moving opened the menu", !hasPopup())
    }

    /** One menu at a time: a second long press elsewhere moves it there. */
    @Test
    fun aSecondLongPressMovesTheMenu() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.fillMaxSize().padding(Weave.space.space4)) {
                    WeaveCard(Modifier.testTag("a").weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) }) { WeaveText("A") }
                    Box(Modifier.padding(top = Weave.space.space18)) {
                        WeaveCard(Modifier.testTag("b").weaveContextMenu { d -> WeaveMenuItem("Paste", { d() }) }) { WeaveText("B") }
                    }
                }
            }
        }
        longPress("a", Offset(20f, 10f))
        val b = compose.onNodeWithTag("b").fetchSemanticsNode().boundsInRoot
        longPress("b", Offset(30f, 10f))
        assertEquals(1, compose.onAllNodes(isPopup()).fetchSemanticsNodes().size)
        assertEquals(IntOffset((b.left + 30).toInt(), (b.top + 10).toInt()), cardOffset())
    }

    /** A finger that scrolls the list is not a hold: the row moves under it, so the menu stays shut. */
    @Test
    fun scrollingTheListCancelsTheMenu() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LazyColumn(Modifier.fillMaxSize()) {
                    items((0..20).toList(), key = { it }) { row ->
                        WeaveCard(
                            Modifier
                                .testTag("row$row")
                                .height(Weave.space.space18)
                                .weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) },
                        ) { WeaveText("Row $row") }
                    }
                }
            }
        }
        compose.onNodeWithTag("row0").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("row0").performTouchInput { moveBy(Offset(0f, -60f)) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("row0").performTouchInput { moveBy(Offset(0f, -60f)) }
        compose.onNodeWithTag("row0").performTouchInput { up() }
        compose.waitForIdle()
        assertTrue("scrolling opened the menu", !hasPopup())
    }

    /** A list that moves under a held finger is still a scroll: the row's own place is what moved. */
    @Test
    fun aListThatMovesUnderAHeldFingerCancelsTheMenu() {
        val list = androidx.compose.foundation.lazy.LazyListState()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                    items((0..20).toList(), key = { it }) { row ->
                        WeaveCard(
                            Modifier
                                .testTag("row$row")
                                .height(Weave.space.space18)
                                .weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) },
                        ) { WeaveText("Row $row") }
                    }
                }
            }
        }
        compose.onNodeWithTag("row0").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        compose.runOnIdle { list.dispatchRawDelta(30f) }
        compose.mainClock.advanceTimeByFrame()
        // The finger has not moved over the row: the row moved under it.
        compose.onNodeWithTag("row0").performTouchInput { moveBy(Offset(0f, 0f)) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("row0").performTouchInput { up() }
        compose.waitForIdle()
        assertTrue("the moving list opened the menu", !hasPopup())
    }

    /** The row leaving its list takes the menu with it, without a crash. */
    @Test
    fun aRowLeavingTheListClosesTheMenu() {
        var rows by mutableStateOf(listOf("One", "Two"))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LazyColumn {
                    items(rows, key = { it }) { row ->
                        WeaveCard(Modifier.testTag(row).weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) }) { WeaveText(row) }
                    }
                }
            }
        }
        longPress("One", Offset(10f, 10f))
        assertTrue("no menu opened", hasPopup())
        rows = listOf("Two")
        compose.waitForIdle()
        assertTrue("the menu stayed after its row left", !hasPopup())
    }

    /** A screen reader's custom action opens the menu at the row, not at the corner of the window. */
    @Test
    fun theAccessibilityActionOpensAtTheRow() {
        frame()
        val row = rowBounds()
        val actions = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(1, actions.size)
        compose.runOnUiThread { actions.first().action() }
        compose.waitForIdle()
        assertEquals(IntOffset(row.left.toInt(), row.top.toInt()), cardOffset())
    }

    /** In a right-to-left layout, pressed near the far corner, the card is still fully inside the window. */
    @Test
    fun rightToLeftNearTheEdgeStaysInside() {
        frame(direction = LayoutDirection.Rtl)
        val window = compose.onNode(isRoot()).fetchSemanticsNode().size
        longPress("row", Offset(compose.onNodeWithTag("row").fetchSemanticsNode().size.width - 10f, 30f))
        val at = popupOffset()
        val size = popupSize()
        assertTrue(at.x >= 0 && at.y >= 0)
        assertTrue("the card ends at " + (at.x + size.width) + " of " + window.width, at.x + size.width <= window.width)
        assertTrue("the card ends at " + (at.y + size.height) + " of " + window.height, at.y + size.height <= window.height)
    }

    /** A slow swipe is a swipe: no single step of it is long, all of them together are. */
    @Test
    fun aSlowDragNeverOpensTheMenu() {
        frame()
        compose.onNodeWithTag("row").performTouchInput {
            down(center)
            repeat(50) { moveBy(Offset(3f, 0f), delayMillis = 16) }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        assertTrue("a slow drag opened the menu", !hasPopup())
        compose.onNodeWithTag("row").performTouchInput { up() }
    }

    /** The menu takes no place in the layout it is written in, closed or open. */
    @Test
    fun theMenuMovesNothingInASpacedColumn() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
                    WeaveText("First", Modifier.testTag("first"))
                    WeaveCard(Modifier.testTag("row").weaveContextMenu { d -> WeaveMenuItem("Copy", { d() }) }) { WeaveText("A row") }
                    WeaveText("Last", Modifier.testTag("last"))
                }
                gap = with(LocalDensity.current) { Weave.space.space6.toPx() }
            }
        }
        fun gaps(): List<Float> {
            val (a, b, c) = listOf("first", "row", "last").map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
            return listOf(b.top - a.bottom, c.top - b.bottom)
        }
        assertEquals("closed", listOf(gap, gap), gaps())
        longPress("row", Offset(4f, 4f))
        assertTrue(hasPopup())
        assertEquals("open", listOf(gap, gap), gaps())
    }

    private var gap = 0f
}
