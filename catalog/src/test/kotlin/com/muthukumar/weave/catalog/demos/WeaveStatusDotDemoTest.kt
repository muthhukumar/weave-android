package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The status dot demo composes in every theme and shows every status both with and without its word. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusDotDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveStatusDotDemo() }

    @Test
    fun everyStatusHasItsWord() {
        compose.setWeaveContent { WeaveStatusDotDemo() }
        val names = listOf("Idle", "Pending", "Running", "Done", "Warning", "Failed", "Cancelled", "Blocked")
        for (name in names) {
            // Each status appears at least once with its label ("Done" is the success word).
            assertEquals("$name is in the demo", true, compose.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty())
        }
    }
}
