package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlin.math.abs

/**
 * Swipeable cards that snap one at a time; the cards beside the current one shrink and dim. Pair with
 * [WeavePageDots].
 *
 * @param state the pager state (`rememberPagerState { count }`), shared with the dots.
 * @param modifier applied to the carousel.
 * @param page the content of one page.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveCarousel(state: PagerState, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    val gutter = Weave.space.space10 + Weave.space.space1
    val gap = Weave.space.space3
    HorizontalPager(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = gutter),
        pageSpacing = gap,
        flingBehavior = PagerDefaults.flingBehavior(state, snapAnimationSpec = Weave.motion.gentle()),
    ) { index ->
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                val offset = abs(state.currentPage - index + state.currentPageOffsetFraction).coerceIn(0f, 1f)
                val scale = 1f - Weave.metrics.carouselScale * offset
                scaleX = scale
                scaleY = scale
                alpha = 1f - Weave.opacity.dimmed * offset
            },
            propagateMinConstraints = true,
        ) { page(index) }
    }
}

@Preview
@Composable
private fun WeaveCarouselPreview() {
    WeavePreview { WeaveCarousel(rememberPagerState { 3 }) { WeaveCard { WeaveText("Card ${it + 1}") } } }
}
