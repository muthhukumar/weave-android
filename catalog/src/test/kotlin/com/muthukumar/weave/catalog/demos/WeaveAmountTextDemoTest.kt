package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The amount demo composes in every theme and its balance buttons really change the amount. */
@RunWith(RobolectricTestRunner::class)
class WeaveAmountTextDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveAmountTextDemo() }

    @Test
    fun itsButtonsChangeTheBalance() {
        compose.setWeaveContent { WeaveAmountTextDemo() }
        assertEquals(0, compose.onAllNodesWithContentDescription("₹1,700").fetchSemanticsNodes().size)
        compose.onNodeWithText("Add ₹500").performClick()
        assertEquals(1, compose.onAllNodesWithContentDescription("₹1,700").fetchSemanticsNodes().size)
        compose.onNodeWithText("Refund").performClick()
        assertEquals(0, compose.onAllNodesWithContentDescription("₹1,700").fetchSemanticsNodes().size)
    }
}
