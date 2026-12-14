package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveTrackColor

/**
 * A horizontal progress bar on a track. It fills from empty when it first appears, then follows
 * [progress] smoothly.
 *
 * @param progress 0 to 1.
 * @param modifier applied to the bar; it fills the width it is given.
 * @param color the fill colour.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
) {
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), motion.gentle()) }
    val track = weaveTrackColor()
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.space.space1)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) },
        shape = Weave.shapes.pill,
        ground = track,
    ) {
        Spacer(Modifier.fillMaxSize().drawBehind { drawRect(color, size = size.copy(width = size.width * shown.value)) })
    }
}

@Preview
@Composable
private fun WeaveProgressBarPreview() {
    WeavePreview { WeaveProgressBar(0.6f) }
}
