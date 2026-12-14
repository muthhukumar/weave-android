package com.muthukumar.weave.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A hairline between groups of menu rows, with a small gap above and below.
 *
 * A divider at the top or the bottom of a menu, or two in a row, is the caller's mistake: it is a separator between
 * things, so leave it out where there is nothing on one side.
 *
 * @param modifier applied to the line.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.2.0", keywords = ["menu divider", "separator", "line", "menu"])
@Composable
public fun WeaveMenuDivider(modifier: Modifier = Modifier) {
    WeaveDivider(modifier.padding(vertical = Weave.space.space1))
}

@Preview
@Composable
private fun WeaveMenuDividerPreview() {
    WeavePreview { WeaveMenuDivider() }
}
