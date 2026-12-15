package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSuccessState demo composes in every theme with and without celebration. */
@RunWith(RobolectricTestRunner::class)
class WeaveSuccessStateDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSuccessStateDemo() } }

    @Test
    fun showsBothCelebrationModes() {
        compose.setWeaveContent { ScrollableDemo { WeaveSuccessStateDemo() } }
        compose.onNodeWithText("Task created").assertExists()
        compose.onNodeWithText("Backup finished").assertExists()
        compose.onNodeWithText("View task").assertExists()
        compose.onNodeWithText("Add another").assertExists()
    }
}
