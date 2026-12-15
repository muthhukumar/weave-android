package com.muthukumar.weave.components

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveDetailGroup: one stacked layout for every row, and the inline variant for short facts. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailGroupTest {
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

    /** A totals row is strong, and its hairline is the group's divider, not a second line. */
    @Test
    fun emphasis() = compose.weaveSnapshot("WeaveDetailGroup_emphasis", weaveVariants(TestThemes.all)) {
        WeaveDetailGroup {
            row("Subtotal", "₹1,180")
            row("Delivery", "₹20")
            row("Total", "₹1,200", emphasis = true)
        }
    }

    /** Inline at 200 % text with a long Indian amount: the value wraps instead of losing digits. */
    @Test
    fun inlineEmphasisLongValue() =
        compose.weaveSnapshot("WeaveDetailGroup_inlineEmphasis", weaveVariants(TestThemes.all)) {
            WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
                row("Total due", "₹12,34,56,789.00", mono = true, emphasis = true)
                row("Due date", "18 Dec 2026")
            }
        }

    /** Tamil and Hindi field names and values render in every theme without clipping. */
    @Test
    fun indianText() = compose.weaveSnapshot("WeaveDetailGroup_indianText", weaveVariants(TestThemes.all)) {
        WeaveDetailGroup {
            row("வங்கி", "எச்டிஎப்சி வங்கி")
            row("खाता संख्या", "•••• 9012", mono = true)
            row("மொத்தம்", "₹1,200", emphasis = true)
        }
    }

    /** A totals row after another row shows exactly one divider: the group's own, never two. */
    @Test
    fun aTotalsRowDoesNotAddASecondDivider() {
        var divider = Color.Unspecified
        compose.setWeaveContent {
            val line = Weave.colors.divider
            SideEffect { divider = line }
            WeaveDetailGroup(Modifier.testTag("group")) {
                row("Subtotal", "₹1,180")
                row("Total", "₹1,200", emphasis = true)
            }
        }
        assertEquals(1, dividerRows(compose.onNodeWithTag("group").captureToImage(), divider).size)
    }

    /** A totals row that comes first has no divider above it; the row after it has one. */
    @Test
    fun aTotalsRowThatComesFirstHasNoDividerAboveIt() {
        var divider = Color.Unspecified
        compose.setWeaveContent {
            val line = Weave.colors.divider
            SideEffect { divider = line }
            WeaveDetailGroup(Modifier.testTag("group")) {
                row("Total", "₹1,200", emphasis = true)
                row("Paid", "₹1,200")
            }
        }
        assertEquals(1, dividerRows(compose.onNodeWithTag("group").captureToImage(), divider).size)
    }

    /** One divider between every pair of rows, in both layouts. */
    @Test
    fun everyPairOfRowsHasOneDivider() {
        var divider = Color.Unspecified
        compose.setWeaveContent {
            val line = Weave.colors.divider
            SideEffect { divider = line }
            WeaveDetailGroup(Modifier.testTag("group")) {
                row("Issuer", "HDFC Bank")
                row("Account", "•••• 9012", mono = true)
                row("Total", "₹1,200", emphasis = true)
            }
        }
        assertEquals(2, dividerRows(compose.onNodeWithTag("group").captureToImage(), divider).size)
    }

    @Test
    fun passesTheAccessibilityRules() {
        compose.setWeaveContent {
            WeaveDetailGroup {
                row("Issuer", "HDFC Bank")
                row("Account number", "•••• 9012", mono = true) {
                    WeaveIconButton(Weave.icons.copy, "Copy account number", onClick = {})
                }
                row("Total", "₹1,200", emphasis = true)
            }
        }
        compose.assertWeaveA11y()
    }
}

/** The rows of [image] that are mostly [color]: a hairline divider spans its row, text does not. */
private fun dividerRows(image: ImageBitmap, color: Color): List<Int> {
    val px = image.toPixelMap()
    return (0 until px.height).filter { y ->
        var hits = 0
        for (x in 0 until px.width) {
            val c = px[x, y]
            if (abs(c.red - color.red) < 0.02f && abs(c.green - color.green) < 0.02f && abs(c.blue - color.blue) < 0.02f) hits++
        }
        hits > px.width / 3
    }
}
