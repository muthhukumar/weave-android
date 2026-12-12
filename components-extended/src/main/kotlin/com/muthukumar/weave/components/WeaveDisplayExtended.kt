package com.muthukumar.weave.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlin.math.abs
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
    WeaveSurface(modifier.size(Weave.space.space10), shape = Weave.shapes.control, ground = tint.copy(alpha = 0.14f), contentAlignment = Alignment.Center) {
        WeaveIcon(icon, contentDescription = null, tint = tint, size = Weave.size.iconMd)
    }
}

@Preview
@Composable
private fun WeaveIconTilePreview() {
    WeavePreview { WeaveIconTile(Weave.icons.calendar) }
}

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
    val gutter = Weave.space.screenGutter
    HorizontalPager(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = gutter * 2),
        pageSpacing = Weave.space.space3,
        flingBehavior = PagerDefaults.flingBehavior(state, snapAnimationSpec = Weave.motion.gentle()),
    ) { index ->
        Box(
            Modifier.graphicsLayer {
                val offset = abs(state.currentPage - index + state.currentPageOffsetFraction).coerceIn(0f, 1f)
                val scale = 1f - 0.08f * offset
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.4f * offset
            },
        ) { page(index) }
    }
}

@Preview
@Composable
private fun WeaveCarouselPreview() {
    WeavePreview { WeaveCarousel(rememberPagerState { 3 }) { WeaveCard { WeaveText("Card ${it + 1}") } } }
}

/**
 * Page indicator dots; the current page's dot widens into a pill.
 *
 * @param count the number of pages.
 * @param current the current page.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeavePageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
        WeaveForEach((0 until count).toList(), key = { it }) { i ->
            val selected = i == current
            val width = animateDpAsState(if (selected) Weave.space.space5 else Weave.space.space2, motion.gentle(), label = "weave-dot-width")
            WeaveSurface(Modifier.height(Weave.space.space2).animatedWidth(width), shape = Weave.shapes.pill, ground = if (selected) Weave.colors.text else Weave.colors.border) {}
        }
    }
}

/** Reads [width] while measuring: the dots resize without recomposing. */
private fun Modifier.animatedWidth(width: State<Dp>): Modifier = layout { measurable, constraints ->
    val w = width.value.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(w, placeable.height) { placeable.place(0, 0) }
}

@Preview
@Composable
private fun WeavePageDotsPreview() {
    WeavePreview { WeavePageDots(count = 4, current = 1) }
}
