package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val SAVED_VIEWS = listOf(
    WeaveSavedView("overdue", "Overdue", count = 4),
    WeaveSavedView("chai", "Chai", count = 2),
)

@Composable
private fun AsKeyboard(content: @Composable () -> Unit) {
    val input = LocalInputModeManager.current
    LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
    content()
}

/** Saved views: single choice, save, rename and delete in the menu and for TalkBack, long names, no room when empty. */
@RunWith(RobolectricTestRunner::class)
class WeaveSavedViewsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun savedViews() = compose.weaveSnapshot("WeaveSavedViews", weaveVariants(TestThemes.all)) {
        WeaveSavedViews(
            views = listOf(WeaveSavedView("all", "All", count = 4)),
            selected = "all",
            onSelect = {},
            onSaveCurrent = {},
            onRename = {},
            onDelete = {},
        )
    }

    @Test
    fun savedViewsInUse() = compose.weaveSnapshot("WeaveSavedViews_inUse", weaveVariants(TestThemes.all)) {
        Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
            Column(
                Modifier.padding(vertical = Weave.space.space3),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                Box(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                    WeaveSearchEntry(placeholder = "Search tasks and projects", onClick = {})
                }
                WeaveSearchScopes(
                    scopes = listOf("All", "Tasks", "Notes"),
                    selected = "Tasks",
                    onSelect = {},
                    label = { it },
                    count = { if (it == "All") 24 else if (it == "Tasks") 12 else 3 },
                )
                WeaveSavedViews(
                    views = listOf(
                        WeaveSavedView("overdue", "Overdue", icon = Weave.icons.warning, count = 4),
                        WeaveSavedView("week", "This week", count = 9),
                        WeaveSavedView("flagged", "Flagged", icon = Weave.icons.flag, count = 2),
                    ),
                    selected = "overdue",
                    onSelect = {},
                    onSaveCurrent = {},
                    onRename = {},
                    onDelete = {},
                )
                Column(
                    Modifier.padding(horizontal = Weave.space.screenGutter),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    WeaveCard {
                        WeaveText("Renew the domain", style = Weave.type.bodyStrong)
                        WeaveMetaChip("Due today", icon = Weave.icons.clock, color = Weave.colors.dangerText)
                    }
                    WeaveCard {
                        WeaveText("Send Q4 invoices", style = Weave.type.bodyStrong)
                        WeaveMetaChip("Overdue by 2 days", icon = Weave.icons.warning, color = Weave.colors.dangerText)
                    }
                    WeaveCard {
                        WeaveText("Archive the October receipts", style = Weave.type.bodyStrong)
                        WeaveMetaChip("Overdue since Monday", icon = Weave.icons.clock, color = Weave.colors.dangerText)
                    }
                }
            }
        }
    }

    @Test
    fun withoutSaveView() = compose.weaveSnapshot("WeaveSavedViews_withoutSave", weaveVariants(TestThemes.all)) {
        WeaveSavedViews(
            views = SAVED_VIEWS,
            selected = "chai",
            onSelect = {},
        )
    }

    @Test
    fun narrow() = compose.weaveSnapshot("WeaveSavedViews_narrow", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.width(320.dp)) {
            WeaveSavedViews(
                views = listOf(
                    WeaveSavedView("ta", "தமிழ் நோட்டுகள்", count = 12),
                    WeaveSavedView("hi", "हिन्दी किताबें", count = 3),
                ),
                selected = "ta",
                onSelect = {},
                onRename = {},
                onDelete = {},
            )
        }
    }

    @Test
    fun focusRing() = compose.weaveKeyboardFocusSnapshot("WeaveSavedViews_focus", "weave-saved-view-0") {
        WeaveSavedViews(
            views = SAVED_VIEWS,
            selected = "overdue",
            onSelect = {},
            onSaveCurrent = {},
        )
    }

    @Test
    fun singleChoiceAndTappingTheChosenViewAgainCallsOnSelect() {
        val views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"))
        var selected by mutableStateOf<Any?>("a")
        val calls = mutableListOf<String>()
        compose.setWeaveContent {
            WeaveSavedViews(
                views = views,
                selected = selected,
                onSelect = {
                    calls += it.name
                    selected = if (selected == it.key) null else it.key
                },
            )
        }
        compose.onNodeWithText("All").assertIsSelected()
        compose.onNodeWithText("Tasks").assertIsNotSelected()
        compose.onNodeWithText("All").performClick()
        compose.waitForIdle()
        assertEquals(listOf("All"), calls)
        assertNull("the app cleared the chosen view", selected)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("All").performClick()
        compose.waitForIdle()
        assertEquals(listOf("All", "All"), calls)
        assertEquals("a", selected)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("All").performClick()
        compose.waitForIdle()
        assertEquals(listOf("All", "All", "All"), calls)
        assertNull(selected)
    }

    @Test
    fun twoQuickTapsOnOneViewActOnce() {
        val views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"))
        var selected by mutableStateOf<Any?>("a")
        var calls by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSavedViews(
                views = views,
                selected = selected,
                onSelect = {
                    calls++
                    selected = it.key
                },
            )
        }
        compose.onNodeWithText("Tasks").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(1, calls)
        assertEquals("b", selected)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tasks").performClick()
        compose.waitForIdle()
        assertEquals("a later tap calls again", 2, calls)
    }

    @Test
    fun aSelectedKeyNotInTheListLeavesNoneSelected() {
        val views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"))
        var picked: WeaveSavedView? = null
        compose.setWeaveContent {
            WeaveSavedViews(views = views, selected = "missing", onSelect = { picked = it })
        }
        compose.onNodeWithText("All").assertIsNotSelected()
        compose.onNodeWithText("Tasks").assertIsNotSelected()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Tasks").performClick()
        compose.waitForIdle()
        assertEquals(views[1], picked)
    }

    @Test
    fun saveViewStandsLastIsAButtonNotAChoiceAndActsOncePerDoubleTap() {
        val views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"))
        var saves by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSavedViews(views = views, selected = "a", onSelect = {}, onSaveCurrent = { saves++ })
        }
        val all = compose.onNodeWithText("All").fetchSemanticsNode()
        val save = compose.onNodeWithText("Save view").fetchSemanticsNode()
        assertTrue("Save view is after the last choice", save.boundsInRoot.left > all.boundsInRoot.right)
        save.config.getOrNull(SemanticsProperties.Role)?.let { assertEquals(Role.Button, it) }
        save.config.getOrNull(SemanticsProperties.Role)!!.let { assertEquals(Role.Button, it) }
        assertTrue(save.config.getOrNull(SemanticsProperties.Selected) == null)
        compose.onNodeWithText("Save view").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(1, saves)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Save view").performClick()
        compose.waitForIdle()
        assertEquals(2, saves)
        compose.assertWeaveA11y()
    }

    @Test
    fun renameAndDeleteAreInTheContextMenuAndFrameABadTapOnce() {
        val views = listOf(WeaveSavedView("a", "Overdue"), WeaveSavedView("b", "Week"))
        var renamed: WeaveSavedView? = null
        var deleted: WeaveSavedView? = null
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSavedViews(views = views, selected = null, onSelect = {}, onRename = { renamed = it }, onDelete = { deleted = it })
        }
        compose.onNodeWithText("Overdue").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Rename").assertExists()
        compose.onNodeWithText("Delete").assertExists()
        compose.onNodeWithText("Rename").performClick()
        compose.waitForIdle()
        assertEquals(views[0], renamed)
        compose.onNodeWithText("Rename").assertDoesNotExist()

        compose.onNodeWithText("Week").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(views[1], deleted)
        compose.onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun theScreenReaderGetsTheMenuAsAnActionAndLongPressDoesNotHappenWithoutCallbacks() {
        val views = listOf(WeaveSavedView("a", "Overdue"))
        var renames by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSavedViews(views = views, selected = null, onSelect = {}, onRename = { renames++ })
        }
        val node = compose.onNodeWithText("Overdue").fetchSemanticsNode()
        val actions = node.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertTrue("More options is offered: $actions", actions.any { it.label == "More options" })
        actions.first { it.label == "More options" }.action?.invoke()
        compose.waitForIdle()
        compose.onNodeWithText("Rename").assertExists()
        compose.onNodeWithText("Rename").performClick()
        compose.waitForIdle()
        assertEquals(1, renames)
        compose.onNodeWithText("Rename").assertDoesNotExist()
    }

    @Test
    fun withoutEitherCallbackThereIsNoMenuNoLongPressAndNoAction() {
        val views = listOf(WeaveSavedView("a", "Overdue"))
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSavedViews(views = views, selected = null, onSelect = {})
        }
        val node = compose.onNodeWithText("Overdue").fetchSemanticsNode()
        assertTrue(node.config.getOrNull(SemanticsActions.CustomActions).orEmpty().isEmpty())
        compose.onNodeWithText("Overdue").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Rename").assertDoesNotExist()
        compose.onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun deleteIsShownInTheDangerTone() {
        var danger = androidx.compose.ui.graphics.Color.Unspecified
        val views = listOf(WeaveSavedView("a", "Overdue"))
        compose.setWeaveContent(reduceMotion = true) {
            danger = Weave.colors.danger
            WeaveSavedViews(views = views, selected = null, onSelect = {}, onDelete = {})
        }
        compose.onNodeWithText("Overdue").performTouchInput { longClick() }
        compose.waitForIdle()
        val pixels = compose.onNodeWithText("Delete").captureToImage().toPixelMap()
        var close = 0
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val c = pixels[x, y]
            if (maxOf(abs(c.red - danger.red), abs(c.green - danger.green), abs(c.blue - danger.blue)) < 0.08f) close++
        }
        assertTrue("Delete is drawn in the danger colour ($close pixels)", close > 0)
    }

    @Test
    fun countIsShownBehindTheNameAndSaidOnce() {
        var view: View? = null
        compose.setWeaveContent {
            view = LocalView.current
            WeaveSavedViews(
                views = listOf(WeaveSavedView("a", "Overdue", count = 4)),
                selected = "a",
                onSelect = {},
            )
        }
        val node = compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode()
        assertEquals(listOf("Overdue, 4"), node.config.getOrNull(SemanticsProperties.ContentDescription))
        assertTrue(node.config.getOrNull(SemanticsProperties.Text).orEmpty().none { it.text.isNotBlank() })
        val provider = requireNotNull(view?.accessibilityNodeProvider)
        val info = requireNotNull(provider.createAccessibilityNodeInfo(node.id))
        assertTrue(info.isClickable)
        assertTrue(info.isChecked)
        assertEquals("Overdue, 4", provider.createAccessibilityNodeInfo(node.id + 2_000_000_000)?.contentDescription?.toString())
        compose.assertWeaveA11y()
    }

    @Test
    fun zeroIsShownAndNullIsNot() {
        var count by mutableStateOf<Int?>(0)
        compose.setWeaveContent {
            WeaveSavedViews(
                views = listOf(WeaveSavedView("a", "Overdue", count = count)),
                selected = "a",
                onSelect = {},
            )
        }
        val zeroWidth = compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode().boundsInRoot.width
        compose.runOnIdle { count = null }
        compose.waitForIdle()
        val nullWidth = compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode().boundsInRoot.width
        assertTrue("zero adds a digit", zeroWidth > nullWidth)
    }

    @Test
    fun aSixtyLetterNameEndsInDotsInsideTheChip() {
        val name = "A very long saved view name that should end in dots inside the chip"
        compose.setWeaveContent {
            WeaveSavedViews(
                views = listOf(WeaveSavedView("long", name)),
                selected = "long",
                onSelect = {},
                onRename = {},
                onDelete = {},
            )
        }
        compose.assertWeaveA11y()
        val chip = compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode().boundsInRoot
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("the chip stays on screen: $chip in $root", chip.left >= root.left - 1f && chip.right <= root.right + 1f)
        val text = compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        text.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("the name is cut with an ellipsis", layouts.single().isLineEllipsized(0))
    }

    @Test
    fun noViewsAndNoSaveTakesNoRoom() {
        compose.setWeaveContent {
            Column {
                WeaveSavedViews(
                    views = emptyList(),
                    selected = null,
                    onSelect = {},
                    modifier = Modifier.testTag("views"),
                )
                WeaveText("Below", Modifier.testTag("below"))
            }
        }
        val views = compose.onNodeWithTag("views", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals("no room", 0f, views.height, 0.5f)
        compose.assertWeaveA11y()
        val withSave = compose.onAllNodesWithText("Save view").fetchSemanticsNodes()
        assertTrue(withSave.isEmpty())
    }

    @Test
    fun emptyViewsWithSaveShowsOnlyTheSaveButton() {
        compose.setWeaveContent {
            WeaveSavedViews(views = emptyList(), selected = null, onSelect = {}, onSaveCurrent = {})
        }
        compose.onNodeWithText("Save view").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun equalKeysAndEqualViewsDoNotCrash() {
        val same = WeaveSavedView("k", "Same", count = 1)
        var picked: WeaveSavedView? = null
        compose.setWeaveContent {
            WeaveSavedViews(views = listOf(same, same), selected = null, onSelect = { picked = it })
        }
        assertEquals(listOf("Same, 1"), compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(listOf("Same, 1"), compose.onNodeWithTag("weave-saved-view-1").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription))
        compose.assertWeaveA11y()
        compose.onNodeWithTag("weave-saved-view-1").performClick()
        compose.waitForIdle()
        assertEquals(same, picked)
    }

    @Test
    fun reduceMotionStillSelectsInOneFrame() {
        val views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"))
        var selected by mutableStateOf("a")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSavedViews(views = views, selected = selected, onSelect = { selected = it.key as String })
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { selected = "b" }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Tasks").assertIsSelected()
        compose.onNodeWithText("All").assertIsNotSelected()
    }

    @Test
    fun rightToLeftKeepsTheOrderFromTheRightEdge() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveSavedViews(
                    views = listOf(WeaveSavedView("a", "All"), WeaveSavedView("b", "Tasks"), WeaveSavedView("c", "Notes")),
                    selected = "a",
                    onSelect = {},
                    onSaveCurrent = {},
                )
            }
        }
        val a = compose.onNodeWithText("All").fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithText("Tasks").fetchSemanticsNode().boundsInRoot
        val save = compose.onNodeWithText("Save view").fetchSemanticsNode().boundsInRoot
        assertTrue("first is right of second: $a vs $b", a.left > b.left)
        assertTrue("Save view stands last, left of the views: $save vs $b", save.left < b.left)
    }

    @Test
    fun keyboardFocusIsOnTheChipNotOnlyItsChild() {
        compose.setWeaveContent {
            AsKeyboard {
                WeaveSavedViews(
                    views = listOf(WeaveSavedView("a", "All")),
                    selected = "a",
                    onSelect = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-saved-view-0", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("weave-saved-view-0").fetchSemanticsNode().config
        assertEquals(true, config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun aParentAskingForIntrinsicHeightGetsTheSameHeightAsAnywhereElse() {
        compose.setWeaveContent {
            Column {
                WeaveSavedViews(
                    views = SAVED_VIEWS,
                    selected = "overdue",
                    onSelect = {},
                    modifier = Modifier.testTag("direct"),
                )
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeaveSavedViews(
                        views = SAVED_VIEWS,
                        selected = "overdue",
                        onSelect = {},
                        modifier = Modifier.testTag("inRow"),
                    )
                }
            }
        }
        val direct = compose.onNodeWithTag("direct", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inRow = compose.onNodeWithTag("inRow", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(direct.height, inRow.height, 0.5f)
    }
}
