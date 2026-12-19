package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlin.math.abs

/**
 * Page indicator dots that take only the room they need and centre themselves when given a wider row
 * (`Modifier.fillMaxWidth()`); the current page's dot widens into a pill.
 *
 * @param count the number of pages.
 * @param current the current page.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0", keywords = ["page dots", "indicator", "pager", "carousel", "steps"])
@WeaveChanged("0.5.0", "Centres the dots and adds a PagerState overload whose active pill follows the finger.")
@Composable
public fun WeavePageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val position = animateFloatAsState(current.toFloat(), Weave.motion.snappy(), label = "weave-page-dot")
    PageDots(count, modifier) { position.value }
}

/**
 * Page dots paired with a [PagerState]: the active pill's width and ink follow the pager continuously while the
 * finger drags, read only in the draw phase.
 *
 * @param state the pager state shared with [WeaveCarousel].
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.5.0", keywords = ["page dots", "indicator", "pager", "carousel", "steps"])
@Composable
public fun WeavePageDots(state: PagerState, modifier: Modifier = Modifier) {
    PageDots(state.pageCount, modifier) { state.currentPage + state.currentPageOffsetFraction }
}

@Composable
private fun PageDots(count: Int, modifier: Modifier, position: () -> Float) {
    val rest = Weave.space.space2
    val active = Weave.space.space5
    val gap = Weave.space.space1
    val total = rest * count + (active - rest) + gap * (count - 1).coerceAtLeast(0)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (count <= 0) return@Box
        val restColor = Weave.colors.border
        val activeColor = Weave.colors.text
        Canvas(Modifier.size(width = total, height = rest)) {
            val pos = position().coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())
            val restPx = rest.toPx()
            val activePx = active.toPx()
            val gapPx = gap.toPx()
            val radius = size.height / 2f
            var x = 0f
            val rtl = layoutDirection == LayoutDirection.Rtl
            for (i in 0 until count) {
                val weight = (1f - abs(pos - i)).coerceIn(0f, 1f)
                val w = lerp(restPx, activePx, weight)
                val left = if (rtl) size.width - x - w else x
                drawRoundRect(
                    color = lerpColor(restColor, activeColor, weight),
                    topLeft = Offset(left, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
                x += w + gapPx
            }
        }
    }
}


@Preview
@Composable
private fun WeavePageDotsPreview() {
    WeavePreview { WeavePageDots(count = 4, current = 1) }
}
