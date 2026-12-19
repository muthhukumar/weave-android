package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveCarousel
import com.muthukumar.weave.components.WeavePageDots
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveCarousel]: swiping pages with the paired page dots. */
@Composable
internal fun WeaveCarouselDemo() {
    val state = rememberPagerState { 3 }
    DemoColumn {
        DemoSection("Swipe between pages") {
            WeaveCarousel(state) { index ->
                WeaveCard {
                    WeaveText("Card ${index + 1}", style = Weave.type.title)
                    WeaveText("Swipe to see the next card scale and settle.", style = Weave.type.callout, color = Weave.colors.textSecondary)
                }
            }
            WeavePageDots(state, Modifier.fillMaxWidth())
        }
    }
}
