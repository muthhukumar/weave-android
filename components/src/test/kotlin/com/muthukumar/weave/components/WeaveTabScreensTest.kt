package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Tab screens switch in place, over an opaque page. */
@RunWith(RobolectricTestRunner::class)
class WeaveTabScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tabScreens() = compose.weaveSnapshot("WeaveTabScreens", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.height(Weave.space.space18 * 2)) {
            WeaveTabScreens("Inbox") { WeaveText(it, Modifier) }
        }
    }
    @Test
    fun tabSwitchNeverShowsTheEmptyPage() {
        // Two solid tabs, red and blue. Every frame of the switch the middle is red, blue or a blend of the
        // two (r + b ≈ 1); a dip through the empty page would show the theme's background instead.
        var tab by mutableStateOf("Red")
        compose.setContent {
            NorthstarTheme {
                Box(Modifier.height(Weave.space.space18).testTag("tabs")) {
                    WeaveTabScreens(tab) { t -> Box(Modifier.fillMaxSize().background(if (t == "Red") Color.Red else Color.Blue)) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        tab = "Blue"
        Snapshot.sendApplyNotifications()
        repeat(30) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val image = compose.onNodeWithTag("tabs").captureToImage().toPixelMap()
            val px = image[image.width / 2, image.height / 2]
            assertTrue("frame $frame shows $px", abs(px.red + px.blue - 1f) < 0.1f && px.green < 0.1f)
        }
    }

    private enum class MailTab { Inbox, Search }

    private data class MailRoute(val name: String)

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun fieldText(): String =
        compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    private fun <T : Any> keepsStateThroughTwoRestores(first: T, second: T, label: (T) -> String) {
        val restoration = StateRestorationTester(compose)
        var selected by mutableStateOf(first)
        restoration.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveTabScreens(selected, Modifier.fillMaxSize()) { tab ->
                    val head = label(tab)
                    var draft by rememberSaveable { mutableStateOf("") }
                    val list = rememberLazyListState()
                    Column(Modifier.fillMaxSize()) {
                        WeaveTextField(draft, { draft = it }, Modifier.testTag("field"), label = "$head draft")
                        LazyColumn(state = list, modifier = Modifier.weight(1f).testTag("list")) {
                            items(60) { i -> WeaveText("$head Row $i") }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("Draft one")
        compose.onNodeWithTag("list").performScrollToIndex(40)
        compose.waitForIdle()
        assertEquals("Draft one", fieldText())
        compose.onNodeWithText("${label(first)} Row 40").assertExists()

        compose.runOnIdle { selected = second }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("Draft two")
        compose.onNodeWithTag("list").performScrollToIndex(35)
        compose.waitForIdle()
        assertEquals("Draft two", fieldText())

        for (restore in 1..2) {
            restoration.emulateSavedInstanceStateRestore()
            compose.waitForIdle()
            assertEquals("second tab's text after restore $restore", "Draft two", fieldText())
            compose.onNodeWithText("${label(second)} Row 35").assertExists()
        }

        compose.runOnIdle { selected = first }
        compose.waitForIdle()
        assertEquals("the first tab kept its text while hidden", "Draft one", fieldText())
        compose.onNodeWithText("${label(first)} Row 40").assertExists()
    }

    @Test
    fun enumKeysKeepScrollAndTextThroughTwoRestores() {
        keepsStateThroughTwoRestores(MailTab.Inbox, MailTab.Search) { it.name }
    }

    @Test
    fun dataClassKeysKeepScrollAndTextThroughTwoRestores() {
        keepsStateThroughTwoRestores(MailRoute("inbox"), MailRoute("search")) { it.name }
    }
}
