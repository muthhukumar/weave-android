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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The weaveLoadState demo composes in every theme and its paging list really goes Loading → Error → Retry → End. */
@RunWith(RobolectricTestRunner::class)
class WeaveLoadStateDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveLoadStateDemo() } }

    @Test
    fun pagingGoesLoadingErrorRetryEnd() {
        compose.setWeaveContent { ScrollableDemo { WeaveLoadStateDemo() } }
        val list = compose.onNodeWithTag(LOAD_STATE_PAGING_TAG)
        list.performScrollTo()
        compose.waitForIdle()
        var swipes = 0
        while (compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isEmpty() && swipes < 10) {
            list.performTouchInput { swipeUp() }
            compose.waitForIdle()
            swipes++
        }
        assertTrue("scrolling to the end of the paging list shows the error's Retry", compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        var more = 0
        while (compose.onAllNodesWithText("You're all caught up").fetchSemanticsNodes().isEmpty() && more < 10) {
            list.performTouchInput { swipeUp() }
            compose.waitForIdle()
            more++
        }
        compose.onNodeWithText("You're all caught up").assertExists()
    }
}
