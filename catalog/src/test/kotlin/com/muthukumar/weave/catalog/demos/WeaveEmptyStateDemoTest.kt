package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveEmptyState demo composes in every theme and shows its icon, illustration and two-action states. */
@RunWith(RobolectricTestRunner::class)
class WeaveEmptyStateDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveEmptyStateDemo() } }

    @Test
    fun showsTheStatesFromTheCatalogList() {
        compose.setWeaveContent { ScrollableDemo { WeaveEmptyStateDemo() } }
        compose.onNodeWithText("No tasks yet").assertExists()
        compose.onNodeWithText("No photos yet").assertExists()
        compose.onNodeWithText("Add photos").assertExists()
        assertEquals("both states show the long secondary label", 2, compose.onAllNodesWithText("Try a different account").fetchSemanticsNodes().size)
    }
}
