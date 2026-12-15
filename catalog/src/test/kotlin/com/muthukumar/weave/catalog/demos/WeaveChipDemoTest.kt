package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveChip demo composes in every theme, its chip toggles, and its × takes a chip out. */
@RunWith(RobolectricTestRunner::class)
class WeaveChipDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveChipDemo() } }

    /** The first chip is the demo's own state: a tap turns it on, another turns it off. */
    @Test
    fun itsChipToggles() {
        compose.setWeaveContent { ScrollableDemo { WeaveChipDemo() } }
        compose.onNodeWithText("Today").assertIsSelected()
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertIsNotSelected()
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertIsSelected()
    }

    /** The × on a tag takes that tag out of the row, and leaves the others. */
    @Test
    fun itsCrossRemovesTheTag() {
        compose.setWeaveContent { ScrollableDemo { WeaveChipDemo() } }
        compose.onNodeWithContentDescription("Remove Design").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Design").assertDoesNotExist()
        compose.onNodeWithText("Home").assertExists()
        compose.onNodeWithText("Reading").assertExists()
    }
}
