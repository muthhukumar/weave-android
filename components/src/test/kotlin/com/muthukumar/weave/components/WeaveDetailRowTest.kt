package com.muthukumar.weave.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.testing.setWeaveContent
import org.junit.Assert.assertTrue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.internal.LocalWeaveDetailLayout
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One label and value on its own, outside a group. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun row() = compose.weaveSnapshot("WeaveDetailRow", weaveVariants(TestThemes.all)) {
        WeaveDetailRow("IFSC", "HDFC0000123", mono = true)
    }

    /** A totals row is strong, keeps mono for the figures and gets its own hairline when it stands alone. */
    @Test
    fun emphasis() = compose.weaveSnapshot("WeaveDetailRow_emphasis", weaveVariants(TestThemes.all)) {
        WeaveDetailRow("Total", "₹12,34,56,789.00", mono = true, emphasis = true)
    }

    /** The label and the value are one node, so TalkBack stops once and reads the sentence. */
    @Test
    fun labelAndValueAreOneNode() {
        compose.setWeaveContent { WeaveDetailRow("Amount", "₹1,200") }
        assertEquals(listOf("Amount", "₹1,200"), compose.texts("Amount"))
    }

    /** Inline rows merge the same way. */
    @Test
    fun labelAndValueAreOneNodeInline() {
        compose.setWeaveContent {
            WeaveDetailGroup(layout = WeaveDetailLayout.Inline) { row("Amount", "₹1,200") }
        }
        assertEquals(listOf("Amount", "₹1,200"), compose.texts("Amount"))
    }

    /** A blank value says only the label: no empty second line, no stray comma. */
    @Test
    fun aBlankValueSaysOnlyTheLabel() {
        compose.setWeaveContent { WeaveDetailRow("Branch", "") }
        assertEquals(listOf("Branch"), compose.texts("Branch"))
    }

    /** The action beside the label is its own button, not swallowed by the row's merged node. */
    @Test
    fun theActionBesideTheLabelStaysItsOwnButton() {
        var copies = 0
        compose.setWeaveContent {
            WeaveDetailRow("Account", "•••• 9012", trailing = {
                WeaveIconButton(Weave.icons.copy, "Copy account", onClick = { copies++ })
            })
        }
        assertEquals(listOf("Account", "•••• 9012"), compose.texts("Account"))
        compose.onNodeWithContentDescription("Copy account").performClick()
        assertEquals(1, copies)
        compose.assertWeaveA11y()
    }

    /** Emphasis is bodyStrong; mono stays mono and only turns bold. */
    @Test
    fun emphasisIsStrongAndMonoStaysMono() {
        var mono: FontFamily? = null
        compose.setWeaveContent {
            mono = Weave.type.mono.fontFamily
            WeaveDetailRow("Total", "₹1,200", mono = true, emphasis = true)
        }
        val layout = compose.textLayout("₹1,200")
        assertEquals(mono, layout.layoutInput.style.fontFamily)
        assertEquals(FontWeight.Bold, layout.layoutInput.style.fontWeight)
    }

    /** At 200 % text a long Indian amount in Inline wraps; it never loses digits. */
    @Test
    fun aLongInlineValueIsNotCutAt200Percent() {
        compose.setWeaveContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
                    row("Total", "₹12,34,56,789.00", mono = true, emphasis = true)
                }
            }
        }
        val layout = compose.textLayout("₹12,34,56,789.00")
        assertFalse("the value is cut after ${layout.lineCount} line(s)", layout.hasVisualOverflow)
        compose.assertWeaveA11y()
    }

    /** Tamil and Hindi words are values too, and are read whole. */
    @Test
    fun tamilAndHindiValues() {
        compose.setWeaveContent {
            WeaveDetailRow("வங்கி", "எச்டிஎப்சி")
            WeaveDetailRow("खाता", "98765 43210", mono = true)
        }
        compose.onNodeWithText("எச்டிஎப்சி").assertExists()
        compose.onNodeWithText("98765 43210").assertExists()
        compose.assertWeaveA11y()
    }

    /** On its own a totals row has its line in both layouts, with the row's own room between the line and the words. */
    @Test
    fun aTotalsRowOnItsOwnHasItsLineInBothLayouts() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                for (layout in WeaveDetailLayout.entries) for (emphasis in listOf(false, true)) {
                    CompositionLocalProvider(LocalWeaveDetailLayout provides layout) {
                        WeaveDetailRow("$layout $emphasis", "₹1,200", Modifier.testTag("$layout $emphasis"), emphasis = emphasis)
                    }
                }
            }
        }
        for (layout in WeaveDetailLayout.entries) {
            val pixels = compose.onNodeWithTag("$layout true").captureToImage().toPixelMap()
            val x = pixels.width / 2
            assertTrue("$layout has no line", pixels[x, 0] != pixels[x, 4])
            val row = compose.onNodeWithTag("$layout true").getBoundsInRoot()
            val words = compose.onNodeWithText("$layout true", useUnmergedTree = true).getBoundsInRoot()
            assertTrue("$layout: the words stick to the line", words.top - row.top >= 8.dp)
        }
    }
}

/** The texts of the one node a reader stops on for [text], in reading order. */
private fun ComposeContentTestRule.texts(text: String): List<String> =
    onNodeWithText(text).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

/** The layout of the text node showing [text], for overflow and style checks. */
private fun ComposeContentTestRule.textLayout(text: String): TextLayoutResult {
    val node = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
    val results = mutableListOf<TextLayoutResult>()
    node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
    return results.last()
}
