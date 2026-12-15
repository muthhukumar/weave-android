package com.muthukumar.weave.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * An icon on a soft rounded tile, for leading slots of rows and feature lists.
 *
 * @param icon a role from `Weave.icons`.
 * @param modifier applied to the tile.
 * @param tint the icon colour; the tile is a soft version of it.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Weave.colors.accent,
) {
    WeaveSurface(modifier.size(Weave.space.space10), shape = Weave.shapes.control, ground = tint.copy(alpha = Weave.opacity.tileGround), contentAlignment = Alignment.Center) {
        WeaveIcon(icon, contentDescription = null, tint = tint, size = Weave.size.iconMd)
    }
}

@Preview
@Composable
private fun WeaveIconTilePreview() {
    WeavePreview { WeaveIconTile(Weave.icons.calendar) }
}
