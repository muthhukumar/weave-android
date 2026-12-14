package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Swiping a row, reordering and pulling to refresh. */
@RunWith(RobolectricTestRunner::class)
class WeaveSwipeActionsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun gestures() = compose.weaveSnapshot("WeaveGestures", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSwipeActions(endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") {}) { WeaveListRow("Swipe to delete") }
            WeaveReorderableList(listOf("First", "Second"), key = { it }, onMove = { _, _ -> }, modifier = Modifier.height(Weave.space.space18 * 2)) { item, _ -> WeaveListRow(item) }
            WeavePullToRefresh(refreshing = false, onRefresh = {}) { WeaveText("Pull to refresh") }
        }
    }
    /** Every swipe triggers once, and a row its action keeps glides back, ready for the next swipe. */
    @Test
    fun everySwipeTriggersAndAKeptRowComesBack() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ }) { WeaveListRow("Swipe me") }
            }
        }
        repeat(5) { turn ->
            compose.onNodeWithTag("swipe").performTouchInput {
                down(Offset(width * 0.9f, height / 2f))
                repeat(8) { moveBy(Offset(-width * 0.1f, 0f), delayMillis = 8) }
                up()
            }
            compose.waitForIdle()
            assertEquals("swipe ${turn + 1}", turn + 1, triggered)
        }
    }
}
