package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * An icon from the theme's icon roles (`Weave.icons.search`), tinted and sized from tokens. Swapping the
 * icon fades through and a changing tint cross-fades, so `WeaveIcon(if (done) Weave.icons.check else …)`
 * needs no extra animation.
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the icon means for screen readers; null when it is decorative
 *   (the text next to it already says it).
 * @param modifier applied to the icon box.
 * @param tint a colour from `Weave.colors`; changes cross-fade.
 * @param size `Weave.size.iconSm`, `iconMd` or `iconLg`.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveIcon(
    @WeaveAnimated icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @WeaveAnimated tint: Color = Weave.colors.text,
    size: Dp = Weave.size.iconMd,
) {
    val motion = Weave.motion
    val animatedTint = animateColorAsState(tint, motion.color(), label = "weave-icon-tint")
    AnimatedContent(
        targetState = icon,
        modifier = modifier.size(size),
        transitionSpec = { motion.fadeThrough() },
        contentAlignment = Alignment.Center,
        label = "weave-icon",
    ) { shown ->
        Image(
            painter = rememberVectorPainter(shown),
            contentDescription = contentDescription,
            modifier = Modifier.size(size),
            colorFilter = ColorFilter.tint(animatedTint.value),
        )
    }
}

@Preview
@Composable
private fun WeaveIconPreview() {
    WeavePreview { WeaveIcon(Weave.icons.search, contentDescription = "Search") }
}
