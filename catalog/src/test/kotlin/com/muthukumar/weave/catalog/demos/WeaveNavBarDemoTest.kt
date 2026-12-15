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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveNavBar demo composes in every theme and shows every badge its destinations carry. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavBarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun scroll(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { scroll { WeaveNavBarDemo() } }

    @Test
    fun itsDestinationsCarryTheirBadges() {
        compose.setWeaveContent { scroll { WeaveNavBarDemo() } }
        fun states(label: String) = compose.onAllNodesWithContentDescription(label)
            .fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.StateDescription) }
        assertTrue("Upcoming carries a count badge: ${states("Upcoming")}", "3 new" in states("Upcoming"))
        assertTrue("Inbox carries a dot badge: ${states("Inbox")}", "New" in states("Inbox"))
        assertTrue("Alerts carries a capped count badge: ${states("Alerts")}", "99+ new" in states("Alerts"))
    }
}
