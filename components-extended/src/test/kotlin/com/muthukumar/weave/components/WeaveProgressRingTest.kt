package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The progress ring and the thinking indicator. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressRingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun progressExtras() = compose.weaveSnapshot("WeaveProgressRing", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
                WeaveProgressRing(0.6f, center = { WeaveIcon(Weave.icons.check, null, tint = Weave.colors.accentText) })
                WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
            }
            WeaveThinking(verbs = listOf("Thinking"))
        }
    }
}
