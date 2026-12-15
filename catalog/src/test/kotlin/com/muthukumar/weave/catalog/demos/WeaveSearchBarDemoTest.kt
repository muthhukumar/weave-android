package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The search bar demo composes in every theme, and its search finds a person, a note or a task. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchBarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSearchBarDemo() }

    @Test
    fun rendersOnATablet() {
        compose.setWeaveContent(window = WeaveTestWidth.Tablet) { WeaveSearchBarDemo() }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun typingOffersMatchesAndSearchingShowsResults() {
        compose.setWeaveContent { WeaveSearchBarDemo() }
        compose.waitForIdle()
        compose.onNodeWithText("Search people, notes and tasks").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performTextInput("chai")
        compose.waitForIdle()
        compose.onNode(hasText("Chai with Meera") and hasClickAction()).assertExists()
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performImeAction()
        compose.waitForIdle()
        compose.onNode(hasText("Chai with Meera") and hasClickAction()).assertExists()
    }
}
