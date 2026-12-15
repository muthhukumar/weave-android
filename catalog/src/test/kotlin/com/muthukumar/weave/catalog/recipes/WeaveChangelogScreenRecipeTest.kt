package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The changelog recipe renders everywhere and its update action moves the installed badge and leaves. */
@RunWith(RobolectricTestRunner::class)
class WeaveChangelogScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun heading(version: String) = compose.onNode(
        hasText(version) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
    )

    private fun headingText(version: String): String =
        heading(version).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(" ") { it.text }
            .orEmpty()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveChangelogScreenRecipe() }

    @Test
    fun updateMovesInstalledBadgeHidesBannerAndBackWorks() {
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveChangelogScreenRecipe(onBack = { backs++ }) }
        compose.waitForIdle()
        compose.onNodeWithText("Update available").assertExists()
        compose.onNodeWithText(WeaveFormat.relativeDate(LocalDate.of(2025, 12, 10))).assertExists()
        compose.onNodeWithText(WeaveFormat.relativeDate(LocalDate.of(2025, 11, 18))).assertExists()
        assertTrue("2.3.0 is installed at first", headingText("2.3.0").contains("Installed"))
        assertFalse("2.4.0 is not installed at first", headingText("2.4.0").contains("Installed"))
        compose.onNodeWithText("Offline UPI receipts now sync when you're back online.").assertExists()
        compose.onNodeWithText("Receipts snapped at Saravana Stores and Ratna Café now sync in the background, even on a slow connection.").assertExists()

        compose.onNode(hasText("Update") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Update available").assertDoesNotExist()
        assertTrue("2.4.0 is installed after the update", headingText("2.4.0").contains("Installed"))
        assertFalse("2.3.0 is no longer installed", headingText("2.3.0").contains("Installed"))

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("2.2.0"))
        compose.waitForIdle()
        compose.onNodeWithText(WeaveFormat.relativeDate(LocalDate.of(2025, 10, 2))).assertExists()
        compose.onNodeWithText("Saved addresses for home and office in Chennai.").assertExists()
        compose.assertWeaveA11y()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        org.junit.Assert.assertEquals(1, backs)
    }
}
