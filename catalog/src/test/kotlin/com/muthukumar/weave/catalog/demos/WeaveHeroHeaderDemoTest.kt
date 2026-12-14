package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveHeroHeader demo composes in every theme, and its follow toggles really follow. */
@RunWith(RobolectricTestRunner::class)
class WeaveHeroHeaderDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() =
        compose.weaveRenderCheck {
            Column(Modifier.verticalScroll(rememberScrollState())) { WeaveHeroHeaderDemo() }
        }

    /** The demo's own state follows its first follow button: "Follow" becomes "Following" on tap. */
    @Test
    fun itsFollowButtonReallyFollows() {
        compose.weaveRenderCheck {
            Column(Modifier.verticalScroll(rememberScrollState())) { WeaveHeroHeaderDemo() }
        }
        compose.onAllNodesWithText("Following").fetchSemanticsNodes().isEmpty()
        compose.onAllNodesWithText("Follow")[0].performClick()
        compose.onAllNodesWithText("Following")[0].assertExists()
    }
}
