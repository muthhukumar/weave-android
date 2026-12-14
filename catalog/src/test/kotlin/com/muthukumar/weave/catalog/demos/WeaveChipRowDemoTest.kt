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

/** The WeaveChipRow demo composes in every theme, its choice moves, and its tags can be removed. */
@RunWith(RobolectricTestRunner::class)
class WeaveChipRowDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveChipRowDemo() } }

    /** Choosing a chip hands the selection over: the old one clears, the new one lights. */
    @Test
    fun itsChoiceMoves() {
        compose.setWeaveContent { ScrollableDemo { WeaveChipRowDemo() } }
        compose.onNodeWithText("All").assertIsSelected()
        compose.onNodeWithText("Flagged").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Flagged").assertIsSelected()
        compose.onNodeWithText("All").assertIsNotSelected()
    }

    /** The × on a tag takes that tag out of its row, and leaves the single-choice row above it alone. */
    @Test
    fun itsCrossRemovesTheTag() {
        compose.setWeaveContent { ScrollableDemo { WeaveChipRowDemo() } }
        compose.onNodeWithContentDescription("Remove Home").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Home").assertDoesNotExist()
        compose.onNodeWithText("Design").assertExists()
        compose.onNodeWithText("All").assertIsSelected()
    }
}
