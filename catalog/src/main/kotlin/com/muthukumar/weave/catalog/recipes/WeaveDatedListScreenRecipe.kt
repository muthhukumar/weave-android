package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.templates.WeaveDatedListScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** One transaction in the dated-list recipe, in paise. */
@Immutable
internal data class RecipeTransaction(
    val id: Int,
    val title: String,
    val category: String,
    val method: String,
    val day: LocalDate,
    val minor: Long,
    val pending: Boolean = false,
)

internal fun recipeTransactions(today: LocalDate): List<RecipeTransaction> = listOf(
    RecipeTransaction(1, "Swiggy order", "Food", "UPI", today, -48500),
    RecipeTransaction(2, "Salary — Infosys", "Income", "Bank transfer", today, 6500000),
    RecipeTransaction(3, "Metro card recharge", "Travel", "Card", today, -20000),
    RecipeTransaction(4, "Chai at Iyer's", "Food", "Cash", today, -3000),
    RecipeTransaction(5, "Uber to T. Nagar", "Travel", "UPI", today.minusDays(1), -21500),
    RecipeTransaction(6, "Jio recharge — 98765 43210", "Bills", "UPI", today.minusDays(1), -29900),
    RecipeTransaction(7, "Sangeetha Veg Restaurant", "Food", "Card", today.minusDays(1), -34000),
    RecipeTransaction(8, "TNEB electricity bill", "Bills", "Net banking", today.minusDays(2), -124000),
    RecipeTransaction(9, "Dividend — ITC", "Income", "Bank transfer", today.minusDays(2), 185000),
    RecipeTransaction(10, "Auto to Marina Beach", "Travel", "Cash", today.minusDays(4), -9000),
    RecipeTransaction(11, "Books from Higginbothams", "Shopping", "Card", today.minusDays(4), -45000),
)

/**
 * Recipe: the dated list screen filled with a month of transactions in rupees. The summary card shows the month's
 * spending and income, each day header carries its net total, and search filters by merchant, category or payment
 * method. Copy this file and replace the sample data.
 */
@Composable
internal fun WeaveDatedListScreenRecipe(onBack: () -> Unit = {}) {
    val today = remember { LocalDate.now() }
    val all = remember(today) { recipeTransactions(today) }
    var query by remember { mutableStateOf("") }
    val shown = all.filter { entry ->
        val q = query.trim()
        q.isBlank() ||
            entry.title.contains(q, ignoreCase = true) ||
            entry.category.contains(q, ignoreCase = true) ||
            entry.method.contains(q, ignoreCase = true)
    }
    val spent = all.filter { it.minor < 0 }.sumOf { it.minor }
    val received = all.filter { it.minor > 0 }.sumOf { it.minor }
    val monthName = remember(today) { today.format(DateTimeFormatter.ofPattern("MMMM yyyy")) }

    WeaveDatedListScreen(
        title = "Transactions",
        items = shown,
        key = { it.id },
        date = { it.day },
        onBack = onBack,
        query = query,
        onQueryChange = { query = it },
        summary = {
            WeaveCard {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveText(monthName, style = Weave.type.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WeaveText("Spent", style = Weave.type.callout, color = Weave.colors.textSecondary)
                        WeaveAmountText(spent, "INR", style = Weave.type.figure, colored = true)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WeaveText("Received", style = Weave.type.callout, color = Weave.colors.textSecondary)
                        WeaveAmountText(received, "INR", style = Weave.type.figure, sign = WeaveSign.Always, colored = true)
                    }
                }
            }
        },
        dayTrailing = { _, rows ->
            WeaveAmountText(
                rows.sumOf { it.minor },
                "INR",
                style = Weave.type.caption,
                colored = true,
            )
        },
        empty = {
            WeaveEmptyState(
                "No transactions yet",
                message = "Spend or receive money and it shows up here.",
                icon = Weave.icons.receipt,
            )
        },
        noResults = {
            WeaveEmptyState(
                "No transactions match",
                message = "Try another merchant, category or payment method.",
                icon = Weave.icons.search,
            )
        },
        skeletonItem = { WeaveListRow("Loading transaction", subtitle = "Today") },
        item = { entry, _ ->
            WeaveListRow(
                title = entry.title,
                subtitle = "${entry.category} · ${entry.method}",
                trailing = {
                    WeaveAmountText(
                        entry.minor,
                        "INR",
                        colored = true,
                        pending = entry.pending,
                    )
                },
                onClick = {},
            )
        },
    )
}