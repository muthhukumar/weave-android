package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Drill-in pages inside a sheet: shared-axis steps, focus moving to the new page, and the sheet's own title. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetPagesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sheetPagesWindow() = compose.weaveWindowSnapshot("WeaveSheetPages", weaveVariants(TestThemes.all)) {
        WeaveSheet(true, {}, title = "Theme") {
            WeaveSheetPages(listOf("Settings", "Theme")) { page ->
                if (page == "Theme") {
                    WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it })
                } else {
                    WeaveText("App settings")
                }
            }
        }
    }

    /** A step is announced on the new page: keyboard focus moves there after the step, not on first show. */
    @Test
    fun aStepMovesFocusToTheNewPage() {
        var stack by mutableStateOf(listOf("Settings"))
        var manager: InputModeManager? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val input = LocalInputModeManager.current
                SideEffect { manager = input }
                Column {
                    WeaveButton("Other", {}, Modifier.testTag("other"))
                    WeaveSheetPages(stack) { page -> WeaveText("Page " + page, Modifier.testTag("page-" + page)) }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { manager?.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("other").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("other").assertIsFocused()
        stack = listOf("Settings", "Theme")
        compose.waitForIdle()
        compose.onNodeWithTag(SHEET_PAGE_TAG).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
        )
        compose.onNodeWithTag("page-Theme").assertExists()
        stack = listOf("Settings")
        compose.waitForIdle()
        compose.onNodeWithTag(SHEET_PAGE_TAG).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
        )
        compose.onNodeWithTag("page-Settings").assertExists()
    }

    @Test
    fun rapidStepsDuringTheSlideEndOnTheLatestPageFocused() {
        var stack by mutableStateOf(listOf("A"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheetPages(stack) { page -> WeaveText("Page " + page, Modifier.testTag("page-" + page)) }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        stack = listOf("A", "B")
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        stack = listOf("A", "B", "C")
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithTag("page-C").assertExists()
        compose.onNodeWithTag(SHEET_PAGE_TAG).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
        )
        compose.onNodeWithTag("page-A").assertDoesNotExist()
        compose.onNodeWithTag("page-B").assertDoesNotExist()
    }

    /** The sheet's own title is the heading and pane title, and changes with the page on the same beat. */
    @Test
    fun sheetTitleAndBackIconFollowThePages() {
        var pages by mutableStateOf(listOf("Settings"))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, {}, title = pages.last(),
                    onBack = ({ pages = pages.dropLast(1) }.takeIf { pages.size > 1 }),
                ) {
                    WeaveSheetPages(pages) { page ->
                        Column(Modifier.fillMaxWidth()) {
                            WeaveText("Page " + page, Modifier.testTag("page-" + page))
                            if (page == "Settings") WeaveButton("Open theme", { pages = pages + "Theme" })
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Settings", useUnmergedTree = true).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit),
        )
        val firstTitle = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("Settings", firstTitle.single().config[SemanticsProperties.PaneTitle])
        compose.onNodeWithContentDescription("Close").assertExists()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()

        compose.onNodeWithText("Open theme").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Theme").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit),
        )
        val nextTitle = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("Theme", nextTitle.single().config[SemanticsProperties.PaneTitle])
        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onNodeWithContentDescription("Close").assertDoesNotExist()
        compose.onNodeWithTag("page-Theme").assertExists()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("page-Settings").assertExists()
        compose.onNodeWithContentDescription("Close").assertExists()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun reduceMotionSnapsTheStepAndMovesFocusAtOnce() {
        var stack by mutableStateOf(listOf("Settings"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheetPages(stack) { page -> WeaveText("Page " + page, Modifier.testTag("page-" + page)) }
            }
        }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        stack = listOf("Settings", "Theme")
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("page-Theme").assertExists()
        compose.onNodeWithTag("page-Settings").assertDoesNotExist()
        compose.onNodeWithTag(SHEET_PAGE_TAG).assertIsFocused()
    }

    @Test
    fun pagesPassAccessibilityRulesAndHandleAnEmptyStack() {
        var stack by mutableStateOf(listOf("Settings", "Theme"))
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSheetPages(stack) { page ->
                    WeaveListRow("Page " + page, onClick = { stack = stack + "More" })
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        stack = emptyList()
        compose.waitForIdle()
        compose.onAllNodes(isFocused()).assertCountEquals(0)
    }
}
