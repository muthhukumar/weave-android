package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveNavBar demo composes in every theme and shows the badge its destinations carry. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavBarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveNavBarDemo() }

    @Test
    fun itsDestinationsCarryTheirBadges() {
        compose.setWeaveContent { WeaveNavBarDemo() }
        compose.onNodeWithContentDescription("Upcoming").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "3 new"))
        compose.onNodeWithContentDescription("Inbox").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "New"))
        compose.onNodeWithContentDescription("Alerts").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "99+ new"))
    }
}
