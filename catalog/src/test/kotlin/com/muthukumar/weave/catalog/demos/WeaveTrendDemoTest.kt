package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The trend demo composes in every theme and each reader hears the direction and whether it is good. */
@RunWith(RobolectricTestRunner::class)
class WeaveTrendDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveTrendDemo() }

    @Test
    fun itsTrendsSpeakForThemselves() {
        compose.setWeaveContent { WeaveTrendDemo() }
        compose.onNodeWithContentDescription("Up 12% vs last month, good").assertExists()
        compose.onNodeWithContentDescription("Up 4% cost vs last month, bad").assertExists()
        compose.onNodeWithContentDescription("No data").assertExists()
    }
}
