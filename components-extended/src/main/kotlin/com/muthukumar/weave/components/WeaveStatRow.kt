package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview

/** One metric of a [WeaveStatRow]. */
@Immutable
public data class WeaveStat(val label: String, val value: String, val caption: String? = null)

/**
 * Two or three metrics side by side (label, big value, optional caption). A changing value rolls digit
 * by digit.
 *
 * @param stats the metrics, two or three.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveStatRow(stats: List<WeaveStat>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
        WeaveForEach(stats, key = { it.label }) { stat ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Weave.space.space05)) {
                WeaveText(stat.label, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                WeaveRollingNumber(stat.value, style = Weave.type.figure)
                WeaveVisible(stat.caption) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textTertiary, maxLines = 1) }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveStatRowPreview() {
    WeavePreview { WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d"), WeaveStat("Focus", "3 h"))) }
}
