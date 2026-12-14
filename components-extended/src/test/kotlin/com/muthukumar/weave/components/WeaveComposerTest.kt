package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The composer's three faces, in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveComposerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun composer() = compose.weaveSnapshot("WeaveComposer", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveComposer("", {}, {}, onVoice = {}, onAdd = {})
            WeaveComposer("Summarise this", {}, {}, onAdd = {}, contextLabel = "design.pdf")
            WeaveComposer("", {}, {}, busy = true)
        }
    }
}
