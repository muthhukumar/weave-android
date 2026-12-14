package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.text.TextLayoutResult
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveLinkifiedText demo composes in every theme, and a tap on a link says what it got. */
@RunWith(RobolectricTestRunner::class)
class WeaveLinkifiedTextDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveLinkifiedTextDemo() } }

    /** Tapping the demo's own link tells the footnote what was found, so the catalog shows what an app would open. */
    @Test
    fun tappingALinkSaysWhatItFound() {
        compose.setWeaveContent { ScrollableDemo { WeaveLinkifiedTextDemo() } }
        compose.onNodeWithText("Nothing opened yet", useUnmergedTree = true)
        tapFirstLinkIn("Flat swap! See example.com/flat-west for photos")
        compose.onNodeWithText("Url https://example.com/flat-west", useUnmergedTree = true).assertExists()
    }

    private fun tapFirstLinkIn(prefix: String) {
        val root = compose.onAllNodes(androidx.compose.ui.test.hasText(prefix, substring = true), useUnmergedTree = true)
        val node = root[0].fetchSemanticsNode()
        val layout = layoutOf(node)
        val text = layout.layoutInput.text.text
        val linkStart = text.indexOf("example.com/flat-west")
        val box = layout.getBoundingBox(linkStart + 1)
        compose.onAllNodes(androidx.compose.ui.test.hasText(prefix, substring = true), useUnmergedTree = true)[0]
            .performTouchInput { click(Offset((box.left + box.right) / 2f, (box.top + box.bottom) / 2f)) }
        compose.waitForIdle()
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        fun find(n: SemanticsNode): TextLayoutResult? {
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.let { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                action.action?.invoke(layouts)
                return layouts.lastOrNull()
            }
            for (child in n.children) find(child)?.let { return it }
            return null
        }
        return requireNotNull(find(node)) { "no text layout" }
    }
}
