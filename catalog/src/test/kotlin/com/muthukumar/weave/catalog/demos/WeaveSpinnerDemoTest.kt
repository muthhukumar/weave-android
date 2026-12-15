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

/** The WeaveSpinner demo composes in every theme beside its "Saving" words. */
@RunWith(RobolectricTestRunner::class)
class WeaveSpinnerDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSpinnerDemo() }

    @Test
    fun savingWordsAreOnScreenBesideTheSpinner() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSpinnerDemo() }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithText("Saving").fetchSemanticsNodes().size)
    }
}
