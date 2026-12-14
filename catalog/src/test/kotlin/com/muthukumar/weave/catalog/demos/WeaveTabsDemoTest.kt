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

/** The tabs demo composes in every theme and a scrolled, badged row still chooses. */
@RunWith(RobolectricTestRunner::class)
class WeaveTabsDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveTabsDemo() }

    @Test
    fun itsScrollableRowChooses() {
        compose.setWeaveContent { WeaveTabsDemo() }
        compose.onNodeWithText("Inbox").assertIsSelected()
        compose.onNodeWithText("Archive").performClick()
        compose.onNodeWithText("Archive").assertIsSelected()
    }
}