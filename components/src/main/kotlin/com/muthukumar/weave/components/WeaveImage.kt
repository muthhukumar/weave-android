package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A picture that fades in over a quiet placeholder once it has loaded, instead of popping in. Works with
 * any painter: `painterResource(…)`, or an image loader's painter with [loaded] tied to its state, e.g.
 * Coil: `val p = rememberAsyncImagePainter(url)` and `loaded = p.state.collectAsState().value is Success`.
 * Give it a size through [modifier] (`size`, `aspectRatio`, `fillMaxWidth().height(…)`); it does not size
 * itself from the picture.
 *
 * @param painter the picture; pass a remembered painter. A different painter fades through.
 * @param contentDescription what the picture shows for screen readers; null when it is decorative.
 * @param modifier sizes and places the image.
 * @param loaded false shows the placeholder; becoming true fades the picture in.
 * @param contentScale how the picture fills the box.
 * @param shape the clip, from `Weave.shapes`.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveImage(
    @WeaveAnimated painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @WeaveAnimated loaded: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = Weave.shapes.container,
) {
    val motion = Weave.motion
    Box(modifier.clip(shape).background(Weave.colors.surface)) {
        AnimatedContent(
            targetState = painter.takeIf { loaded },
            modifier = Modifier.matchParentSize(),
            transitionSpec = { motion.fadeThrough() },
            label = "weave-image",
        ) { shown ->
            shown?.let {
                Image(it, contentDescription, Modifier.fillMaxSize(), contentScale = contentScale)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveImagePreview() {
    WeavePreview {
        WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.touchMin))
    }
}
