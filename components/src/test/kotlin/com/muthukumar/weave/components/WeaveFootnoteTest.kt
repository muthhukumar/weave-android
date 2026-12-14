package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The small note under a group: quiet, and lined up with the row titles above it. */
@RunWith(RobolectricTestRunner::class)
class WeaveFootnoteTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun variants() = compose.weaveSnapshot("WeaveFootnote", weaveVariants(TestThemes.all)) {
        Column {
            WeaveGroup {
                item { WeaveListRow("Notifications", value = "On", onClick = {}) }
                item { WeaveListRow("Quiet hours", value = "22:00 to 07:00", onClick = {}) }
            }
            WeaveFootnote("Notifications arrive at most once an hour.")
            // A long note wraps, and nothing is cut at 200% text.
            WeaveFootnote(
                "Amounts over ₹50,000 need a second approval from the account owner. " +
                    "Until then the payment waits in Pending and can still be cancelled.",
            )
        }
    }

    @Test
    fun aFootnoteStartsWhereARowTitleDoes() {
        compose.setWeaveContent {
            Column(Modifier.fillMaxWidth()) {
                WeaveGroup { item { WeaveListRow("Notifications", value = "On", onClick = {}) } }
                WeaveFootnote("Delivered at most once an hour.")
            }
        }
        val title = compose.onNodeWithText("Notifications", useUnmergedTree = true).getBoundsInRoot()
        val note = compose.onNodeWithText("Delivered at most once an hour.", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the note starts under the title, not the row's edge", title.left, note.left)
        assertTrue("and it is below the group", note.top > title.top)
    }
}
