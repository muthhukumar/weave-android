package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The menu: its window, its width and its items. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuWindow() = compose.weaveWindowSnapshot("WeaveMenu", weaveVariants(TestThemes.all, fontScales = listOf(1f)), window = isPopup()) {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
        }
    }
    /** The frame a closing menu leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingMenuLeavesOnTheFrameItAlwaysHas() {
        var expanded by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveMenu(expanded, { expanded = false }) { WeaveMenuItem("Rename", {}) } } }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        expanded = false
        Snapshot.sendApplyNotifications()
        var frames = 0
        val window: SemanticsMatcher = isPopup()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(13, frames)
    }

    /** The choices of a field read as part of it: the card starts and ends where the field does. */
    @Test
    fun aMenuCanBeExactlyAsWideAsItsAnchor() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.width(300.dp).height(48.dp)) {
                    WeaveMenu(expanded = true, onDismiss = {}, Modifier.testTag("menu"), matchAnchorWidth = true) { WeaveMenuItem("Home", {}) }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(300, compose.onNodeWithTag("menu").fetchSemanticsNode().size.width)
    }
    @Test
    fun menuShowsItsItems() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", {}) }
            }
        }
        compose.onNodeWithText("Rename").assertExists()
    }
}
