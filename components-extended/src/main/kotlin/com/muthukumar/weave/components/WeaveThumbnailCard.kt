package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A card with a preview on top and a title and meta line underneath (documents, projects, artifacts).
 *
 * @param title the item's name.
 * @param modifier applied to the card.
 * @param meta a short line under the title ("Edited 2 h ago").
 * @param onClick makes the card tappable.
 * @param preview the picture or rendering shown in a 4:3 frame.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@WeaveChanged("0.5.0", "Pads the caption with the shared card inset and pairs title and meta closely.")
@Composable
public fun WeaveThumbnailCard(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    onClick: (() -> Unit)? = null,
    preview: @Composable () -> Unit,
) {
    val body: @Composable BoxScope.() -> Unit = {
        Column {
            val top = Weave.shapes.container.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
            WeaveSurface(
                Modifier.fillMaxWidth().aspectRatio(Weave.metrics.thumbnailRatio),
                shape = top,
                ground = Weave.colors.surfaceRaised,
                contentAlignment = Alignment.Center,
            ) { preview() }
            WeaveDivider()
            Column(
                Modifier.padding(Weave.space.cardInset),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space05),
            ) {
                WeaveText(title, style = Weave.type.bodyStrong, maxLines = 1)
                WeaveVisible(meta) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1) }
            }
        }
    }
    val shape = Weave.shapes.container
    if (onClick != null) {
        WeaveSurface(
            WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier,
            shape = shape, ground = Weave.colors.surface, lift = WeaveLift.Raised, propagateMinConstraints = true,
            pressScale = THUMBNAIL_PRESS_SCALE, content = body,
        )
    } else {
        WeaveSurface(modifier, shape = shape, ground = Weave.colors.surface, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body)
    }
}

private const val THUMBNAIL_PRESS_SCALE = 0.98f

@Preview
@Composable
private fun WeaveThumbnailCardPreview() {
    WeavePreview { WeaveThumbnailCard("Quarterly plan", meta = "Edited 2 h ago") { WeaveIcon(Weave.icons.file, null) } }
}
