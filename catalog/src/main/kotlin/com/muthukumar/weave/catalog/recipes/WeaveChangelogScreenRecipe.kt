package com.muthukumar.weave.catalog.recipes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.templates.WeaveChangelogScreen
import com.muthukumar.weave.templates.WeaveRelease
import java.time.LocalDate

private val changelogReleases = listOf(
    WeaveRelease(
        version = "2.4.0",
        date = LocalDate.of(2025, 12, 10),
        highlights = listOf(
            "Offline UPI receipts now sync when you're back online.",
            "Tamil and Hindi voice entry for daily expenses.",
            "Faster search across your Mylapore shop bills.",
        ),
        markdown = "Receipts snapped at **Saravana Stores** and **Ratna Café** now sync in the background, " +
            "even on a slow connection.",
    ),
    WeaveRelease(
        version = "2.3.0",
        date = LocalDate.of(2025, 11, 18),
        highlights = listOf(
            "Monthly budget alerts in ₹, with a quiet day once a week.",
            "Export your ledger to CSV for your accountant.",
        ),
    ),
    WeaveRelease(
        version = "2.2.0",
        date = LocalDate.of(2025, 10, 2),
        highlights = listOf(
            "Saved addresses for home and office in Chennai.",
            "Diwali offers are grouped in one place.",
        ),
        markdown = "Small fixes to **UPI autopay** reminders.",
    ),
)

/**
 * Recipe: the "What's new" changelog for Seva. Three releases newest first, the installed version marked, and an
 * "Update available" banner whose Update action installs the newest version and removes the banner. Copy this file
 * and replace the sample data.
 */
@Composable
internal fun WeaveChangelogScreenRecipe(onBack: () -> Unit = {}) {
    var updated by remember { mutableStateOf(false) }
    WeaveChangelogScreen(
        releases = changelogReleases,
        onBack = onBack,
        current = if (updated) "2.4.0" else "2.3.0",
        onUpdate = if (updated) null else {
            { updated = true }
        },
    )
}
