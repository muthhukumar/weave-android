package com.muthukumar.weave.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the review of the scopes and saved views looked for. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchRowsReviewTest {
    @get:Rule val compose = createComposeRule()

    private fun left(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left

    /** The chosen scope is scrolled to in its own row; the page it stands on stays where the person left it. */
    @Test
    fun aRowFurtherDownThePageDoesNotPullThePageToItself() {
        val page = ScrollState(0)
        var selected by mutableStateOf("Notes")
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.height(300.dp).verticalScroll(page)) {
                Spacer(Modifier.height(900.dp))
                WeaveSearchScopes(listOf("All", "Tasks", "Notes"), selected, {}, { it })
            }
        }
        compose.waitForIdle()
        assertEquals("at the start", 0, page.value)
        selected = "All"
        compose.waitForIdle()
        assertEquals("after the app chose another scope", 0, page.value)
    }

    /** Deleting a view lets the others glide into its place, as chips do everywhere else. */
    @Test
    fun theOtherViewsGlideWhenOneIsDeleted() {
        var views by mutableStateOf(listOf("Overdue", "This week", "Chai").map { WeaveSavedView(it, it) })
        compose.setWeaveContent(reduceMotion = false) { WeaveSavedViews(views, null, {}) }
        compose.waitForIdle()
        val from = left("weave-saved-view-1")
        compose.mainClock.autoAdvance = false
        views = views.drop(1)
        val places = compose.weaveFrames(40) { left("weave-saved-view-0") }
        compose.mainClock.autoAdvance = true
        val to = places.last()
        assertTrue("from $from to $to: $places", places.count { it > to + 2 && it < from - 2 } >= 3)
    }

    /** A count that changes while a chip has the focus doesn't take the focus away. */
    @Test
    fun aNewCountKeepsTheFocus() {
        var count by mutableStateOf(4)
        compose.setWeaveContent(reduceMotion = true) {
            val input = LocalInputModeManager.current
            LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
            WeaveSavedViews(listOf(WeaveSavedView("o", "Overdue", count = count)), null, {})
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-saved-view-0").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("weave-saved-view-0").assertIsFocused()
        count = 5
        compose.waitForIdle()
        compose.onNodeWithTag("weave-saved-view-0").assertIsFocused()
    }

    /** A long name ends in dots before its count, not in place of it. */
    @Test
    fun aLongNameLeavesRoomForItsCount() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSavedViews(listOf(WeaveSavedView("o", "Everything that is late in the office and at home since spring", count = 4)), null, {})
        }
        val lines = compose.weaveProbe().lines()
        assertTrue(lines.joinToString("\n"), lines.any { it.contains("\"\u00A04\"") && !it.contains("[x 0..0") })
    }
}
