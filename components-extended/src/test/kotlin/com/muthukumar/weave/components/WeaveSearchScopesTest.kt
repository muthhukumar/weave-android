package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val SCOPES = listOf("All", "Tasks", "Notes")
private val COUNTS: Map<String, Int?> = mapOf("All" to 24, "Tasks" to 12, "Notes" to 3)

@Composable
private fun AsKeyboard(content: @Composable () -> Unit) {
    val input = LocalInputModeManager.current
    LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
    content()
}

/** The search scopes: one-of-many chips with counts, motion when a count changes and bringing a choice into view. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchScopesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun scopes() = compose.weaveSnapshot("WeaveSearchScopes", weaveVariants(TestThemes.all)) {
        WeaveSearchScopes(
            scopes = listOf("All", "Tasks"),
            selected = "Tasks",
            onSelect = {},
            label = { it },
            count = { COUNTS[it] },
        )
    }

    @Test
    fun withoutCounts() = compose.weaveSnapshot("WeaveSearchScopes_withoutCounts", weaveVariants(TestThemes.all)) {
        WeaveSearchScopes(
            scopes = SCOPES,
            selected = "All",
            onSelect = {},
            label = { it },
        )
    }

    @Test
    fun narrow() = compose.weaveSnapshot("WeaveSearchScopes_narrow", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.width(320.dp)) {
            WeaveSearchScopes(
                scopes = listOf("தமிழ் நோட்டுகள்", "हिन्दी किताबें"),
                selected = "தமிழ் நோட்டுகள்",
                onSelect = {},
                label = { it },
                count = { if (it == "தமிழ் நோட்டுகள்") 12 else 3 },
            )
        }
    }

    @Test
    fun focusRing() = compose.weaveKeyboardFocusSnapshot("WeaveSearchScopes_focus", "weave-scope-0") {
        WeaveSearchScopes(
            scopes = SCOPES,
            selected = "All",
            onSelect = {},
            label = { it },
            count = { COUNTS[it] },
        )
    }

    @Test
    fun exactlyOneIsSelectedAndTappingTheSelectedOneDoesNothing() {
        var selected by mutableStateOf("Tasks")
        var calls by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSearchScopes(
                scopes = SCOPES,
                selected = selected,
                onSelect = {
                    calls++
                    selected = it
                },
                label = { it },
                count = { COUNTS[it] },
            )
        }
        compose.onNodeWithContentDescription("Tasks, 12").assertIsSelected()
        compose.onNodeWithContentDescription("All, 24").assertIsNotSelected()
        compose.onNodeWithContentDescription("All, 24").performClick()
        compose.waitForIdle()
        assertEquals(1, calls)
        assertEquals("All", selected)
        compose.onNodeWithContentDescription("All, 24").assertIsSelected()
        compose.onNodeWithContentDescription("Tasks, 12").assertIsNotSelected()
        compose.onNodeWithContentDescription("All, 24").performClick()
        compose.waitForIdle()
        assertEquals("tapping the chosen scope does not call back", 1, calls)
    }

    @Test
    fun aSelectedValueThatIsNotInTheListLeavesNoneSelectedAndDoesNotCrash() {
        var selected by mutableStateOf("Missing")
        var calls by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSearchScopes(
                scopes = SCOPES,
                selected = selected,
                onSelect = {
                    calls++
                    selected = it
                },
                label = { it },
            )
        }
        compose.onNodeWithText("All").assertIsNotSelected()
        compose.onNodeWithText("Tasks").assertIsNotSelected()
        compose.onNodeWithText("Notes").assertIsNotSelected()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Notes").performClick()
        compose.waitForIdle()
        assertEquals(1, calls)
        assertEquals("Notes", selected)
        compose.onNodeWithText("Notes").assertIsSelected()
    }

    @Test
    fun countStandsBehindNameZeroShowsNullDoesNotAndItIsSaidOnce() {
        var view: View? = null
        compose.setWeaveContent {
            view = LocalView.current
            WeaveSearchScopes(
                scopes = listOf("All", "People", "Places"),
                selected = "All",
                onSelect = {},
                label = { it },
                count = { if (it == "All") 24 else if (it == "People") 0 else null },
            )
        }
        compose.onNodeWithText("Places").assertExists()
        val all = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode()
        assertEquals(listOf("All, 24"), all.config.getOrNull(SemanticsProperties.ContentDescription))
        assertTrue(
            "the visible count text is not read a second time",
            all.config.getOrNull(SemanticsProperties.Text).orEmpty().none { it.text.isNotBlank() },
        )
        val people = compose.onNodeWithTag("weave-scope-1").fetchSemanticsNode()
        assertEquals(listOf("People, 0"), people.config.getOrNull(SemanticsProperties.ContentDescription))
        val places = compose.onNodeWithTag("weave-scope-2").fetchSemanticsNode()
        assertNull(places.config.getOrNull(SemanticsProperties.ContentDescription))
        val provider = requireNotNull(view?.accessibilityNodeProvider)
        val info = requireNotNull(provider.createAccessibilityNodeInfo(all.id))
        assertTrue(info.isClickable)
        assertTrue(info.isCheckable)
        assertTrue(info.isChecked)
        val described = provider.createAccessibilityNodeInfo(all.id + 2_000_000_000)
        assertEquals("All, 24", described?.contentDescription?.toString())
        compose.assertWeaveA11y()
    }

    @Test
    fun zeroIsShownWiderThanNoCountAtAll() {
        var zero by mutableStateOf(true)
        compose.setWeaveContent {
            WeaveSearchScopes(
                scopes = listOf("People"),
                selected = "People",
                onSelect = {},
                label = { it },
                count = { if (zero) 0 else null },
            )
        }
        val withZero = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode().boundsInRoot.width
        compose.runOnIdle { zero = false }
        compose.waitForIdle()
        val without = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode().boundsInRoot.width
        assertTrue("a zero count adds its digit: $withZero vs $without", withZero > without)
    }

    @Test
    fun aCountThatChangesGlidesTheOtherChipsInsteadOfJumping() {
        var counts by mutableStateOf(mapOf("All" to 1, "Tasks" to 12, "Notes" to 3))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSearchScopes(
                scopes = SCOPES,
                selected = "Tasks",
                onSelect = {},
                label = { it },
                count = { counts[it] },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val before = leftOf("weave-scope-2")
        compose.runOnIdle { counts = mapOf("All" to 1_000_000, "Tasks" to 12, "Notes" to 3) }
        val lefts = compose.weaveFrames(60) { leftOf("weave-scope-2") }
        assertTrue("the third chip moved through ${lefts.distinct().size} places: $lefts", lefts.distinct().size > 4)
        assertTrue("it moved towards the end: $before -> ${lefts.last()}", lefts.last() > before)
        assertEquals("and came to rest", 1, lefts.takeLast(8).distinct().size)
    }

    @Test
    fun aSelectedScopeChosenFromOutsideIsBroughtIntoView() {
        val scopes = (1..12).map { "Scope $it" }
        var selected by mutableStateOf("Scope 1")
        compose.setWeaveContent {
            WeaveSearchScopes(
                scopes = scopes,
                selected = selected,
                onSelect = { selected = it },
                label = { it },
            )
        }
        compose.waitForIdle()
        val firstBefore = leftOf("weave-scope-0")
        compose.runOnIdle { selected = "Scope 12" }
        compose.waitForIdle()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val last = compose.onNodeWithTag("weave-scope-11").fetchSemanticsNode().boundsInRoot
        assertTrue("the chosen chip is on screen: $last in $root", last.left >= root.left - 1f && last.right <= root.right + 1f)
        val firstAfter = leftOf("weave-scope-0")
        assertTrue("the row scrolled to show it: $firstBefore -> $firstAfter", firstAfter < firstBefore)
    }

    @Test
    fun rightToLeftStartsAtTheRightEdge() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveSearchScopes(
                    scopes = SCOPES,
                    selected = "All",
                    onSelect = {},
                    label = { it },
                    count = { COUNTS[it] },
                )
            }
        }
        val all = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode().boundsInRoot
        val tasks = compose.onNodeWithTag("weave-scope-1").fetchSemanticsNode().boundsInRoot
        val notes = compose.onNodeWithTag("weave-scope-2").fetchSemanticsNode().boundsInRoot
        assertTrue("first is right of second: $all vs $tasks", all.left > tasks.left)
        assertTrue("second is right of third: $tasks vs $notes", tasks.left > notes.left)
    }

    @Test
    fun reduceMotionStillChoosesAndChangesTheCountInOneFrame() {
        var selected by mutableStateOf("All")
        var counts by mutableStateOf(mapOf("All" to 1, "Tasks" to 12, "Notes" to 3))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSearchScopes(
                scopes = SCOPES,
                selected = selected,
                onSelect = { selected = it },
                label = { it },
                count = { counts[it] },
            )
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle {
            selected = "Notes"
            counts = mapOf("All" to 1_000_000, "Tasks" to 12, "Notes" to 3)
        }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("weave-scope-2").assertIsSelected()
        val settled = leftOf("weave-scope-2")
        compose.runOnIdle { }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("no further motion after the first frame", settled, leftOf("weave-scope-2"))
    }

    @Test
    fun keyboardFocusIsOnTheChipNotOnlyItsChild() {
        compose.setWeaveContent {
            AsKeyboard {
                WeaveSearchScopes(scopes = SCOPES, selected = "All", onSelect = {}, label = { it })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-scope-0", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode().config
        assertEquals(true, config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun aParentAskingForIntrinsicHeightGetsTheSameHeightAsAnywhereElse() {
        compose.setWeaveContent {
            Column {
                WeaveSearchScopes(
                    scopes = SCOPES,
                    selected = "All",
                    onSelect = {},
                    label = { it },
                    count = { COUNTS[it] },
                    modifier = Modifier.testTag("direct"),
                )
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeaveSearchScopes(
                        scopes = SCOPES,
                        selected = "All",
                        onSelect = {},
                        label = { it },
                        count = { COUNTS[it] },
                        modifier = Modifier.testTag("inRow"),
                    )
                }
            }
        }
        val direct = compose.onNodeWithTag("direct", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inRow = compose.onNodeWithTag("inRow", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(direct.height, inRow.height, 0.5f)
    }

    private fun leftOf(tag: String): Float =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
}
