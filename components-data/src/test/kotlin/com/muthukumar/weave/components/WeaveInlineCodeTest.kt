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

/** Inline code and the link beside text it should line up with. */
@RunWith(RobolectricTestRunner::class)
class WeaveInlineCodeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun inlineCodeAndLink() = compose.weaveSnapshot("WeaveInlineCode", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveText("Run the checks before every commit:", style = Weave.type.body)
            WeaveInlineCode("./gradlew weaveCheck")
            WeaveText("The link below starts at the same edge as this text.", style = Weave.type.body)
            WeaveLink("Read the review guide", {}, external = true)
        }
    }
}
