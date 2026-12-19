package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.WeaveMode
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveLink: text lines up with the column, the wash has room, and the touch target is 48dp tall. */
@RunWith(RobolectricTestRunner::class)
class WeaveLinkTest {
    @get:Rule val compose = createComposeRule()
    private val light: WeaveMode = TestThemes.default.modes.first { !it.isDark }

    private fun Color.dist(other: Color): Float =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue)

    private fun textNode(text: String) = compose.onAllNodes(
        SemanticsMatcher("text $text") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
        },
        useUnmergedTree = true,
    ).fetchSemanticsNodes().first()

    @Test
    fun linkTextLinesUpWithColumnWashHasRoomAndTargetIs48() {
        var bg = Color.Unspecified
        var density = 1f
        var touchMin = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                bg = Weave.colors.background
                density = LocalDensity.current.density
                touchMin = Weave.size.touchMin.value
                Box(Modifier.fillMaxSize().background(bg).testTag("frame")) {
                    Column(Modifier.padding(Weave.space.space4)) {
                        WeaveText("The text above", style = Weave.type.body)
                        WeaveLink("Learn more", {}, Modifier.testTag("link"), external = true)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.assertWeaveA11y()
        val above = textNode("The text above")
        val linkText = textNode("Learn more")
        assertTrue("the link's text starts on the column edge (above=${above.boundsInRoot.left}, link=${linkText.boundsInRoot.left})",
            abs(above.boundsInRoot.left - linkText.boundsInRoot.left) < 0.6f * density)
        val clickNode = compose.onAllNodes(
            SemanticsMatcher("clickable link") { node ->
                node.config.getOrNull(SemanticsProperties.Role) != null && node.config.getOrNull(SemanticsActions.OnClick) != null
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().first()
        val targetHeight = clickNode.boundsInRoot.bottom - clickNode.boundsInRoot.top
        assertTrue("the link touch target is 48dp high ($targetHeight)", targetHeight >= touchMin * density - 0.5f)
        val textH = linkText.boundsInRoot.bottom - linkText.boundsInRoot.top
        assertTrue("the touch target is taller than the visible text ($targetHeight vs $textH)", targetHeight > textH)

        val before = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
        val linkBounds = compose.onNodeWithTag("link").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("frame").performTouchInput { down(linkBounds.center) }
        repeat(16) { compose.mainClock.advanceTimeByFrame() }
        val pressed = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
        compose.onNodeWithTag("frame").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(400)
        val textLeft = linkText.boundsInRoot.left
        val y = ((linkText.boundsInRoot.top + linkText.boundsInRoot.bottom) / 2f).toInt()
        val washLeft = (textLeft - 2f * density).toInt()
        val outside = (textLeft - 6f * density).toInt()
        assertTrue("the press wash reaches left of the text (wash pixel changed)",
            before[washLeft, y].dist(pressed[washLeft, y]) > 0.015f)
        assertTrue("the press wash does not extend past its 4dp bleed",
            before[outside, y].dist(pressed[outside, y]) < 0.01f)
    }
}
