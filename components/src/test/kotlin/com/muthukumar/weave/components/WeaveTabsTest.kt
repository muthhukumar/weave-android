package com.muthukumar.weave.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WeaveTabsTest {
    @get:Rule val compose = createComposeRule()

    /** Read from right to left, the first tab is at the right, with the underline under it. */
    @Test
    fun tabsAndTheirMarkAreMirroredRightToLeft() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveTabs(listOf("Open", "Done"), 0, {})
                }
            }
        }
        val first = compose.onNodeWithText("Open").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("Done").fetchSemanticsNode().boundsInRoot
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("first at ${first.left}, second at ${second.left}", first.left > second.left)
        assertTrue("the mark is under the first tab", mark.center.x in first.left..first.right)
    }
}
