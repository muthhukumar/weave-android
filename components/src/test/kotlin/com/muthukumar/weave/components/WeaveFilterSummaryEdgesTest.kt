package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The filter summary in a parent that measures its children, and beside a field that is being typed in. */
@RunWith(RobolectricTestRunner::class)
class WeaveFilterSummaryEdgesTest {
    @get:Rule val compose = createComposeRule()

    private val three = listOf("Due today", "High priority", "Work").map { WeaveActiveFilter(it, it) }

    /** A row as tall as its tallest child asks each child how tall it wants to be; both styles can answer. */
    @Test
    fun bothStylesWorkInARowThatMeasuresItsChildren() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    for (style in WeaveFilterSummaryStyle.entries) {
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            WeaveFilterSummary(three, {}, {}, {}, Modifier.weight(1f).testTag("$style"), style)
                        }
                    }
                }
            }
        }
        for (style in WeaveFilterSummaryStyle.entries) {
            assertTrue("$style", compose.onNodeWithTag("$style").fetchSemanticsNode().size.height >= 48)
        }
    }

    /** Removing a filter with a finger while searching leaves the cursor, and so the keyboard, in the search field. */
    @Test
    fun removingAFilterByTouchLeavesTheSearchFieldAlone() {
        var filters by mutableStateOf(three)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveSearchField("", {})
                    WeaveFilterSummary(filters, { gone -> filters = filters - gone }, {}, {})
                }
            }
        }
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithTag(activeFilterChipTag(0)).performClick()
        compose.waitForIdle()
        assertEquals(2, filters.size)
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }
}
