package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/** One action of a [WeaveIconButtonPair]. */
@Immutable
public data class WeaveIconAction(val icon: ImageVector, val contentDescription: String, val onClick: () -> Unit)

/**
 * Two icon actions joined on one pill ground with a thin divider between them (e.g. undo / redo,
 * thumbs up / down). Each half is a full touch target.
 *
 * @param first the leading action.
 * @param second the trailing action.
 * @param modifier applied to the pair.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveIconButtonPair(first: WeaveIconAction, second: WeaveIconAction, modifier: Modifier = Modifier) {
    val hairline = with(LocalDensity.current) { 1f.toDp() }
    WeaveSurface(modifier, shape = Weave.shapes.pill, ground = Weave.colors.controlGround) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeaveIconButton(first.icon, first.contentDescription, first.onClick, ground = false)
            WeaveSurface(Modifier.size(hairline, Weave.size.iconMd), ground = Weave.colors.border) {}
            WeaveIconButton(second.icon, second.contentDescription, second.onClick, ground = false)
        }
    }
}

@Preview
@Composable
private fun WeaveIconButtonPairPreview() {
    WeavePreview {
        WeaveIconButtonPair(
            WeaveIconAction(Weave.icons.thumbsUp, "Good response") {},
            WeaveIconAction(Weave.icons.thumbsDown, "Bad response") {},
        )
    }
}
