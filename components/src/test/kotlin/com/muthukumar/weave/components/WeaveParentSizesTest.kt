package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** In a row as tall as its tallest child (`height(IntrinsicSize.Min)`) a component is exactly as tall as anywhere else. */
@RunWith(RobolectricTestRunner::class)
class WeaveParentSizesTest {
    @get:Rule val compose = createComposeRule()

    private fun sameHeight(fontScale: Float = 1f, content: @Composable (Modifier) -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                        content(Modifier.testTag("plain"))
                        Row(Modifier.height(IntrinsicSize.Min).testTag("row")) { content(Modifier) }
                    }
                }
            }
        }
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("$plain px", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
    }

    private val long = "You're offline. Your changes are kept on this phone and sync when you are connected again."

    @Test fun aPlainBanner() = sameHeight { WeaveBanner(long, it) }

    @Test fun aBannerWithEverythingBesideTheWords() =
        sameHeight { WeaveBanner(long, it, title = "No connection", actionText = "Retry", onAction = {}, onDismiss = {}) }

    @Test fun aBannerWithItsActionUnderTheWords() =
        sameHeight(fontScale = 2f) { WeaveBanner(long, it, actionText = "Try again", onAction = {}, onDismiss = {}) }

    @Test fun aHighlightedTextThatIsCut() =
        sameHeight { WeaveHighlightedText("$long $long", "connected", it, maxLines = 2) }

    /** The width too: a parent as wide as the words asks for it. */
    @Test
    fun bothAnswerForTheirWidth() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    Column(Modifier.width(IntrinsicSize.Max).testTag("banner")) { WeaveBanner("Saved", actionText = "Undo", onAction = {}) }
                    Column(Modifier.width(IntrinsicSize.Max).testTag("text")) { WeaveHighlightedText("Water the plants", "plants", maxLines = 1) }
                }
            }
        }
        for (tag in listOf("banner", "text")) {
            val width = compose.onNodeWithTag(tag).fetchSemanticsNode().size.width
            assertTrue("$tag is $width px wide", width in 60..250)
        }
    }
}
