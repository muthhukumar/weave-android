package com.muthukumar.weave

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0: what each [WeaveAction] means to a finger, a mouse and a screen reader. */
@RunWith(RobolectricTestRunner::class)
class WeaveInteractiveTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition

    @Composable
    private fun Themed(content: @Composable () -> Unit) = WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true, content = content)

    /** A tap target big enough never to need its touch bounds extended. */
    @Composable
    private fun Tappable(action: WeaveAction, modifier: Modifier = Modifier, enabled: Boolean = true) {
        val source = remember { MutableInteractionSource() }
        Box(modifier.size(120.dp).weaveInteractive(action, source, enabled), contentAlignment = Alignment.Center) {}
    }

    @Test
    fun aLongPressFiresTheLongClickAndNotTheClick() {
        var clicks = 0
        var longs = 0
        compose.setContent { Themed { Tappable(WeaveAction.Click({ clicks++ }, onLongClick = { longs++ }), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("long presses", 1, longs)
        assertEquals("clicks", 0, clicks)
    }

    @Test
    fun aSecondaryClickFiresTheLongClickOnceAndNeverTheClick() {
        var clicks = 0
        var longs = 0
        compose.setContent { Themed { Tappable(WeaveAction.Click({ clicks++ }, onLongClick = { longs++ }), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").performMouseInput { rightClick() }
        compose.waitForIdle()
        assertEquals("the secondary click is the long press", 1, longs)
        assertEquals("a secondary click is not a click", 0, clicks)
        compose.onNodeWithTag("t").performMouseInput { click() }
        compose.waitForIdle()
        assertEquals("a primary click is unchanged", 1, clicks)
        assertEquals("a primary click is not a long press", 1, longs)
    }

    @Test
    fun aSecondaryClickWithoutALongClickDoesNothingNew() {
        var clicks = 0
        compose.setContent { Themed { Tappable(WeaveAction.Click({ clicks++ }), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").performMouseInput { rightClick() }
        compose.waitForIdle()
        assertEquals("a secondary click has nothing to open", 0, clicks)
        compose.onNodeWithTag("t").performMouseInput { click() }
        compose.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun aDisabledControlIgnoresEveryPress() {
        var clicks = 0
        var longs = 0
        compose.setContent {
            Themed { Tappable(WeaveAction.Click({ clicks++ }, onLongClick = { longs++ }), Modifier.testTag("t"), enabled = false) }
        }
        compose.onNodeWithTag("t").performTouchInput { longClick() }
        compose.onNodeWithTag("t").performMouseInput { rightClick() }
        compose.onNodeWithTag("t").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(0, clicks)
        assertEquals(0, longs)
        compose.onNodeWithTag("t").assertIsNotEnabled()
    }

    @Test
    fun talkBackStillOffersTheLongPress() {
        var longs = 0
        compose.setContent { Themed { Tappable(WeaveAction.Click({}, onLongClick = { longs++ }), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        compose.onNodeWithTag("t").performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        assertEquals(1, longs)
    }

    /** A click with no double click must not wait for a second tap: the callback is there on the next frame. */
    @Test
    fun aClickWithoutADoubleClickIsNotHeldBack() {
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent { Themed { Tappable(WeaveAction.Click({ clicks++ }), Modifier.testTag("t")) } }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("t").performTouchInput { down(center); up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the tap waited for a second one", 1, clicks)
    }

    @Test
    fun aClickWithADoubleClickWaitsToSeeWhetherItIsOne() {
        var singles = 0
        var doubles = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed { Tappable(WeaveAction.Click({ singles++ }, onDoubleClick = { doubles++ }), Modifier.testTag("t")) }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("t").performTouchInput { down(center); up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a single tap cannot be known yet", 0, singles)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1, singles)
        assertEquals(0, doubles)
        compose.onNodeWithTag("t").performTouchInput { doubleClick() }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("a double tap is not also a click", 1, singles)
        assertEquals(1, doubles)
    }

    /** A focus shape adds drawing, never a second copy of the caller's own modifiers. */
    @Test
    fun aFocusShapeDoesNotApplyTheCallersModifiersTwice() {
        var shape by mutableStateOf<androidx.compose.ui.graphics.Shape?>(null)
        var measured = 0
        compose.setContent {
            Themed {
                Box(Modifier.testTag("outer").onSizeChanged { measured = it.width }) {
                    val source = remember { MutableInteractionSource() }
                    Box(Modifier.padding(10.dp).weaveInteractive(WeaveAction.Click({}), source, focusShape = shape).size(50.dp)) {}
                }
            }
        }
        compose.waitForIdle()
        assertEquals("without a focus shape", 70, measured)
        shape = androidx.compose.ui.graphics.RectangleShape
        compose.waitForIdle()
        assertEquals("with a focus shape", 70, measured)
    }

    /**
     * The secondary click covers exactly the area of the tap, whatever the caller's own modifiers do: a point the tap
     * answers opens a menu, and a point outside the surface does neither.
     */
    @Test
    fun aSecondaryClickCoversTheSameAreaAsTheTap() {
        var longs = 0
        var clicks = 0
        compose.setContent {
            Themed {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.padding(20.dp).weaveInteractive(WeaveAction.Click({ clicks++ }, onLongClick = { longs++ }), source).size(60.dp).testTag("t")) {}
            }
        }
        fun tapsOn(point: Offset): Boolean {
            val before = clicks
            compose.onNodeWithTag("t").performTouchInput { click(point) }
            compose.waitForIdle()
            return clicks > before
        }
        fun opensOn(point: Offset): Boolean {
            val before = longs
            compose.onNodeWithTag("t").performMouseInput { rightClick(point) }
            compose.waitForIdle()
            return longs > before
        }
        val middle = Offset(30f, 30f)
        assertTrue("the tap answers nothing on the target", tapsOn(middle))
        for (point in listOf(Offset(2f, 2f), middle, Offset(58f, 58f))) {
            assertEquals("the tap and the right click differ at $point", tapsOn(point), opensOn(point))
        }
    }

    /** The action under the pointer wins, as it does for a tap: the inner one, once, and the outer one not at all. */
    @Test
    fun theInnermostActionTakesTheSecondaryClick() {
        var inner = 0
        var outer = 0
        var outerClicks = 0
        compose.setContent {
            Themed {
                val outside = remember { MutableInteractionSource() }
                val inside = remember { MutableInteractionSource() }
                Box(Modifier.size(120.dp).weaveInteractive(WeaveAction.Click({ outerClicks++ }, onLongClick = { outer++ }), outside)) {
                    Box(Modifier.size(60.dp).weaveInteractive(WeaveAction.Click({}, onLongClick = { inner++ }), inside).testTag("inner")) {}
                }
            }
        }
        compose.onNodeWithTag("inner").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        assertEquals("the inner action's long press", 1, inner)
        assertEquals("the outer action fired too", 0, outer)
        assertEquals("the outer button clicked", 0, outerClicks)
    }

    @Test
    fun anOuterClickWithoutALongClickLeavesTheSecondaryClickToTheInner() {
        var inner = 0
        var outerClicks = 0
        compose.setContent {
            Themed {
                val outside = remember { MutableInteractionSource() }
                val inside = remember { MutableInteractionSource() }
                Box(Modifier.size(120.dp).weaveInteractive(WeaveAction.Click({ outerClicks++ }), outside)) {
                    Box(Modifier.size(60.dp).weaveInteractive(WeaveAction.Click({}, onLongClick = { inner++ }), inside).testTag("inner")) {}
                }
            }
        }
        compose.onNodeWithTag("inner").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        assertEquals("the inner action's long press", 1, inner)
        assertEquals("the outer button clicked", 0, outerClicks)
    }

    @Test
    fun aSecondaryClickReleasedOutsideDoesNothing() {
        var longs = 0
        compose.setContent {
            Themed {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.size(80.dp).weaveInteractive(WeaveAction.Click({}, onLongClick = { longs++ }), source).testTag("t")) {}
            }
        }
        compose.onNodeWithTag("t").performMouseInput {
            press(MouseButton.Secondary)
            moveTo(Offset(-40f, -40f))
            release(MouseButton.Secondary)
        }
        compose.waitForIdle()
        assertEquals("a press released outside opened the menu", 0, longs)
    }

    @Test
    fun aTriStateIsACheckboxWithItsMixedState() {
        var clicks = 0
        compose.setContent {
            Themed { Tappable(WeaveAction.TriState(ToggleableState.Indeterminate, { clicks++ }), Modifier.testTag("t")) }
        }
        compose.onNodeWithTag("t")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
        compose.onNodeWithTag("t").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun anExpandIsAButtonThatSaysWhetherItIsOpen() {
        var expanded by mutableStateOf(false)
        var opens = 0
        compose.setContent {
            Themed {
                Tappable(
                    WeaveAction.Expand(expanded, { opens++; expanded = it }),
                    Modifier.testTag("t"),
                )
            }
        }
        compose.onNodeWithTag("t")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
        compose.onNodeWithTag("t").performClick()
        compose.waitForIdle()
        assertEquals(1, opens)
        compose.onNodeWithTag("t").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        compose.onNodeWithTag("t").performSemanticsAction(SemanticsActions.Collapse) { it() }
        assertEquals(2, opens)
    }

    @Test
    fun aSelectByRoleReadsItsRoleAndItsSelectedStateOnce() {
        compose.setContent {
            Themed {
                Column {
                    Tappable(WeaveAction.Select(true, {}, WeaveSelectRole.Option), Modifier.testTag("option"))
                    Tappable(WeaveAction.Select(false, {}, WeaveSelectRole.Tab), Modifier.testTag("tab"))
                    Tappable(WeaveAction.Select(true, {}, WeaveSelectRole.Radio), Modifier.testTag("radio"))
                    Tappable(WeaveAction.Select(false, {}, Role.Button), Modifier.testTag("role"))
                }
            }
        }
        compose.onNodeWithTag("option")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
            // Selected is said once, by the state itself: no second state description on top of it.
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        compose.onNodeWithTag("tab").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        compose.onNodeWithTag("radio")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        compose.onNodeWithTag("role").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    /** Disabled, an Expand says whether it is open but offers nothing that could open it. */
    @Test
    fun aDisabledExpandOffersNoExpandAction() {
        var opens = 0
        compose.setContent {
            Themed { Tappable(WeaveAction.Expand(false, { opens++; }), Modifier.testTag("t"), enabled = false) }
        }
        compose.onNodeWithTag("t")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
        compose.onNodeWithTag("t").assertIsNotEnabled()
        assertEquals("a disabled control opened", 0, opens)
    }

    @Test
    fun aToggleIsACheckboxThatReportsItsState() {
        var checked by mutableStateOf(false)
        compose.setContent { Themed { Tappable(WeaveAction.Toggle(checked, { checked = it }, Role.Switch), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").assertIsOff().performClick().assertIsOn()
    }

    /** The caller's own padding is not part of the target: a right click there opens nothing. */
    @Test
    fun aSecondaryClickInTheCallersPaddingDoesNothing() {
        var longs = 0
        compose.setContent {
            Themed {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.testTag("outer")) {
                    Box(Modifier.padding(20.dp).weaveInteractive(WeaveAction.Click({}, onLongClick = { longs++ }), source).size(60.dp)) {}
                }
            }
        }
        compose.onNodeWithTag("outer").performMouseInput { rightClick(Offset(5f, 5f)) }
        compose.waitForIdle()
        assertEquals(0, longs)
    }

    /** A row that grows after its first right click answers on the part it gained. */
    @Test
    fun aSecondaryClickFollowsTheSizeOfTheControl() {
        var longs = 0
        var height by mutableStateOf(60.dp)
        compose.setContent {
            Themed {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.weaveInteractive(WeaveAction.Click({}, onLongClick = { longs++ }), source).size(60.dp, height).testTag("t")) {}
            }
        }
        compose.onNodeWithTag("t").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        assertEquals(1, longs)
        height = 200.dp
        compose.waitForIdle()
        compose.onNodeWithTag("t").performMouseInput { rightClick(bottomCenter - Offset(0f, 10f)) }
        compose.waitForIdle()
        assertEquals("the part the row gained ignores the right click", 2, longs)
    }
}
