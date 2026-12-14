package com.muthukumar.weave

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    @Test
    fun aToggleIsACheckboxThatReportsItsState() {
        var checked by mutableStateOf(false)
        compose.setContent { Themed { Tappable(WeaveAction.Toggle(checked, { checked = it }, Role.Switch), Modifier.testTag("t")) } }
        compose.onNodeWithTag("t").assertIsOff().performClick().assertIsOn()
    }
}
