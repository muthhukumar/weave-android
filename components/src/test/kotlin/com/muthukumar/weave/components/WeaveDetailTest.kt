package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveDetailGroup: one stacked layout for every row, and the inline variant for short facts. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun stacked() = compose.weaveSnapshot("WeaveDetailGroup_stacked", weaveVariants(TestThemes.all)) {
        WeaveDetailGroup {
            row("Issuer", "HDFC Bank")
            row("Account number", "•••• 9012", mono = true)
            row("IFSC", "HDFC0000123", mono = true)
        }
    }

    @Test
    fun inline() = compose.weaveSnapshot("WeaveDetailGroup_inline", weaveVariants(TestThemes.all)) {
        WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
            row("Appearance", "System")
            row("Language", "English")
        }
    }

    @Test
    fun row() = compose.weaveSnapshot("WeaveDetailRow", weaveVariants(TestThemes.all)) {
        WeaveDetailRow("IFSC", "HDFC0000123", mono = true)
    }
}
