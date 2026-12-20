package com.muthukumar.weave.catalog

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The home recipe is a preview inside the Components list: dragging over it scrolls that list, not the recipe. */
@RunWith(RobolectricTestRunner::class)
class ComponentsHomePreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun draggingOverTheHomePreviewScrollsTheComponentsList() {
        compose.setWeaveContent(reduceMotion = true) { ComponentsScreen(onOpen = {}, onSettings = {}) }
        compose.waitForIdle()
        val before = compose.onNodeWithText("Text", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithTag("home-preview").performTouchInput {
            swipe(
                start = Offset(width / 2f, height * 0.85f),
                end = Offset(width / 2f, height * 0.15f),
                durationMillis = 300,
            )
        }
        compose.waitForIdle()
        val after = compose.onNodeWithText("Text", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        assertTrue("a drag over the preview scrolls the Components list: $before -> $after", after < before - 100f)
    }
}
