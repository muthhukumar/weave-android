package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Inline code and the link beside it. */
@RunWith(RobolectricTestRunner::class)
class WeaveInlineCodeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun inlineCodeAndLink() = compose.weaveSnapshot("WeaveInlineCode", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveInlineCode("weaveCheck")
            WeaveLink("Learn more", {}, external = true)
        }
    }
}
