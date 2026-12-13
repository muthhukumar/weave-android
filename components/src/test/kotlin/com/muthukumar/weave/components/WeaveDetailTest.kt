package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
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
    fun stackedTrailing() =
        compose.weaveSnapshot("WeaveDetailGroup_stackedTrailing", weaveVariants(TestThemes.all)) {
            WeaveDetailGroup {
                row("Account number", "5010 0123 4567 9012", mono = true) {
                    WeaveIconButton(Weave.icons.copy, "Copy account number", onClick = {})
                }
                row("IFSC", "HDFC0000123")
                row("Branch", "")
            }
        }

    @Test
    fun inline() = compose.weaveSnapshot("WeaveDetailGroup_inline", weaveVariants(TestThemes.all)) {
        WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
            row("Appearance", "System")
            row("Language", "English")
            row("Last backup", "Yesterday at 23:58, over Wi-Fi")
        }
    }

    @Test
    fun row() = compose.weaveSnapshot("WeaveDetailRow", weaveVariants(TestThemes.all)) {
        WeaveDetailRow("IFSC", "HDFC0000123", mono = true)
    }
}
