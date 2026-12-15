package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The dated list screen recipe renders everywhere, with rupee totals and working search. */
@RunWith(RobolectricTestRunner::class)
class WeaveDatedListScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun spoken(minor: Long, sign: WeaveSign = WeaveSign.Negative): String =
        WeaveFormat.amount(minor, "INR", sign).replace("\u2212", "minus ").replace("+", "plus ")

    private fun hasAmount(amount: String): Boolean =
        compose.onAllNodesWithContentDescription(amount, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveDatedListScreenRecipe() }

    @Test
    fun showsMonthSummaryDayTotalsAndRupeeAmounts() {
        val today = LocalDate.now()
        val entries = recipeTransactions(today)
        compose.setWeaveContent(reduceMotion = true) { WeaveDatedListScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText(today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))).assertExists()
        compose.onNodeWithText("Spent").assertExists()
        compose.onNodeWithText("Received").assertExists()
        compose.onNodeWithText("Swiggy order").assertExists()
        compose.onNodeWithText("Salary — Infosys").assertExists()

        val spent = entries.filter { it.minor < 0 }.sumOf { it.minor }
        val received = entries.filter { it.minor > 0 }.sumOf { it.minor }
        val todayTotal = entries.filter { it.day == today }.sumOf { it.minor }
        assertTrue("month spending is shown: ${spoken(spent)}", hasAmount(spoken(spent)))
        assertTrue("month income is shown: ${spoken(received, WeaveSign.Always)}", hasAmount(spoken(received, WeaveSign.Always)))
        assertTrue("today's day total is in its header: ${spoken(todayTotal)}", hasAmount(spoken(todayTotal)))
    }

    @Test
    fun searchKeepsFocusAndShowsNoMatches() {
        compose.setWeaveContent(reduceMotion = true) { WeaveDatedListScreenRecipe() }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("Swiggy")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("Swiggy order").assertExists()
        compose.onNodeWithText("Uber to T. Nagar").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("No transactions match").assertExists()
    }
}