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

/** The tab pager demo composes in every theme and a tab three pages away opens its page. */
@RunWith(RobolectricTestRunner::class)
class WeaveTabPagerDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveTabPagerDemo() }

    @Test
    fun aFarTabOpensItsPage() {
        compose.setWeaveContent { WeaveTabPagerDemo() }
        compose.onNodeWithText("Today").assertIsSelected()
        compose.onNodeWithText("Later").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Later").assertIsSelected()
        compose.onNodeWithText("Later: pay the electricity bill").assertExists()
    }
}