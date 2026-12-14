package com.muthukumar.weave.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalChipSelection

/**
 * A row of chips that scrolls sideways, padded to the screen gutter (filter rows). With [singleChoice] the
 * chips are one-of-many: the old chip clears before the new one lights, so two never look selected at once.
 *
 * @param modifier applied to the row.
 * @param singleChoice true when exactly one chip is selected at a time.
 * @param content the chips.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChipRow(modifier: Modifier = Modifier, singleChoice: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val group = if (singleChoice) rememberSelectionGroup() else null
    CompositionLocalProvider(LocalChipSelection provides group) {
        Row(
            modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(PaddingValues(horizontal = Weave.space.screenGutter)),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Preview
@Composable
private fun WeaveChipRowPreview() {
    WeavePreview { WeaveChipRow(singleChoice = true) { WeaveChip("All", true, {}); WeaveChip("Open", false, {}) } }
}
