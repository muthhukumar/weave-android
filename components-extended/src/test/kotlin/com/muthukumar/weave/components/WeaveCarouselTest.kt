package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The carousel and its page dots. */
@RunWith(RobolectricTestRunner::class)
class WeaveCarouselTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun carousel() = compose.weaveSnapshot("WeaveCarousel", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val state = rememberPagerState(initialPage = 1) { 3 }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCarousel(state) { WeaveCard { WeaveText("Card ${it + 1}", style = Weave.type.title) } }
            WeavePageDots(count = 3, current = 1)
        }
    }
}
