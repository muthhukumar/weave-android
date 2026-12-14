package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCarousel]. */
@Composable
internal fun WeaveCarouselDemo() {
    WeaveCarousel(rememberPagerState { 3 }) { WeaveCard { WeaveText("Card ${it + 1}") } }
}
