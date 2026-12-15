package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The segmented demo composes in every theme and its options really choose. */
@RunWith(RobolectricTestRunner::class)
class WeaveSegmentedDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSegmentedDemo() }

    @Test
    fun itsOptionsChoose() {
        compose.setWeaveContent { WeaveSegmentedDemo() }
        compose.onNodeWithText("This year").assertIsSelected()
        compose.onNodeWithText("This month").performClick()
        compose.onNodeWithText("This month").assertIsSelected()
        compose.onNodeWithText("This year").performClick()
        compose.onNodeWithText("This year").assertIsSelected()
    }
}