package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The selection bar demo composes in every theme, and its real list swaps the nav bar for the selection bar. */
@RunWith(RobolectricTestRunner::class)
class WeaveSelectionBarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        ScrollableDemo { WeaveSelectionBarDemo() }
    }

    @Test
    fun selectingFromTheListSwapsTheBarsAndClearingReturnsTheNavBar() {
        compose.setWeaveContent { ScrollableDemo { WeaveSelectionBarDemo() } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Today").assertExists()
        compose.onNode(hasText("Design review") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).performTouchInput { click(center) }
        compose.waitForIdle()
        compose.onNode(hasContentDescription("Clear selection") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).assertExists()
        compose.onAllNodes(hasContentDescription("1 selected") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).assertCountEquals(1)
        compose.onNode(hasText("Weekly invoice") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).performTouchInput { click(center) }
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("2 selected") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).assertCountEquals(1)
        compose.onNode(hasContentDescription("Clear selection") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).performClick()
        compose.waitForIdle()
        compose.onNode(hasContentDescription("Clear selection") and hasAnyAncestor(hasTestTag("weave-selection-bar-demo"))).assertDoesNotExist()
        compose.onNodeWithContentDescription("Today").assertExists()
    }

    @Composable
    private fun ScrollableDemo(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
    }
}
