package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveNavRail demo composes in every theme, shows its badges and selects a new destination. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavRailDemoTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun scroll(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { scroll { WeaveNavRailDemo() } }

    @Test
    fun itsBadgesAreSpokenAndDestinationsSelect() {
        compose.setWeaveContent { scroll { WeaveNavRailDemo() } }
        fun states(label: String) = compose.onAllNodesWithContentDescription(label)
            .fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.StateDescription) }
        assertTrue("Inbox carries a count badge: ${states("Inbox")}", "3 new" in states("Inbox"))
        assertTrue("Alerts carries a dot badge: ${states("Alerts")}", "New" in states("Alerts"))
        assertTrue("Archive carries a capped count badge: ${states("Archive")}", "99+ new" in states("Archive"))
        compose.onAllNodesWithContentDescription("Upcoming")[0].performClick()
        compose.waitForIdle()
        assertTrue("a rail destination can be selected", compose.onAllNodesWithContentDescription("Upcoming").fetchSemanticsNodes().any { it.config.getOrNull(SemanticsProperties.Selected) == true })
    }
}
