package com.muthukumar.weave

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The multi-select state: what counts as "in selection mode", and what survives rotation. */
@RunWith(RobolectricTestRunner::class)
class WeaveSelectionStateTest {
    @get:Rule val compose = createComposeRule()

    private fun state(vararg keys: String) = WeaveSelectionState(keys.toSet())

    @Test
    fun selectingAndDeselectingKeepsTheCountRight() {
        val state = state()
        assertEquals(0, state.count)
        assertFalse(state.active)

        state.select("a")
        state.select("b")
        state.select("b")
        assertEquals(setOf("a", "b"), state.selected)
        assertEquals(2, state.count)
        assertTrue(state.isSelected("a"))
        assertTrue(state.active)

        state.deselect("a")
        assertEquals(setOf("b"), state.selected)
        state.deselect("missing")
        assertEquals(setOf("b"), state.selected)
    }

    @Test
    fun toggleFlipsOneKeyAndLeavesTheRest() {
        val state = state("a")
        state.toggle("b")
        assertEquals(setOf("a", "b"), state.selected)
        state.toggle("a")
        assertEquals(setOf("b"), state.selected)
    }

    @Test
    fun selectingEveryKeyAddsThemAll() {
        val state = state()
        state.selectAll(listOf("a", "b", "c"))
        assertEquals(setOf("a", "b", "c"), state.selected)
        state.selectAll(listOf("c", "d"))
        assertEquals(setOf("a", "b", "c", "d"), state.selected)
        state.selectAll(emptyList())
        assertEquals(4, state.count)
    }

    /** A long press on a row starts the mode: deselecting the last row leaves it, because it was never entered. */
    @Test
    fun deselectingTheLastRowLeavesAModeStartedByARow() {
        val state = state()
        state.toggle("a")
        assertTrue(state.active)
        state.toggle("a")
        assertEquals(0, state.count)
        assertFalse(state.active)
    }

    /** "Select" in a toolbar enters the mode with nothing selected; the user asked for it, so it stays. */
    @Test
    fun deselectingTheLastRowKeepsAModeThatWasEntered() {
        val state = state()
        state.enter()
        assertTrue(state.active)
        assertEquals(0, state.count)

        state.select("a")
        state.deselect("a")
        assertEquals(0, state.count)
        assertTrue("the mode was entered explicitly", state.active)
    }

    @Test
    fun clearEmptiesAndLeavesTheMode() {
        val state = state("a")
        state.enter()
        state.clear()
        assertEquals(0, state.count)
        assertFalse(state.active)
    }

    @Test
    fun anInitialSelectionIsAlreadyOn() {
        val state = state("a", "b")
        assertEquals(2, state.count)
        assertTrue(state.active)
        assertTrue(state.isSelected("b"))
    }

    @Test
    fun theSameStateSurvivesRecomposition() {
        var tick by mutableIntStateOf(0)
        var latest: WeaveSelectionState<String>? = null
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                tick.hashCode()
                latest = rememberWeaveSelectionState(setOf("a"))
            }
        }
        compose.runOnIdle { latest!!.select("b") }
        val before = latest
        compose.runOnIdle { tick++ }
        compose.waitForIdle()
        assertSame(before, latest)
        assertEquals(setOf("a", "b"), latest!!.selected)
    }

    @Test
    fun keysThatFitInABundleSurviveRotation() {
        val tester = StateRestorationTester(compose)
        var latest: WeaveSelectionState<String>? = null
        tester.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                latest = rememberWeaveSelectionState(setOf("a"))
            }
        }
        compose.runOnIdle {
            latest!!.select("b")
            latest!!.enter()
        }
        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertEquals(setOf("a", "b"), latest!!.selected)
            assertTrue("the mode was entered explicitly", latest!!.active)
        }
    }

    /** A key Weave cannot store in a Bundle starts the screen again instead of throwing. */
    @Test
    fun keysThatDoNotFitInABundleStartAgain() {
        val tester = StateRestorationTester(compose)
        var latest: WeaveSelectionState<Opaque>? = null
        tester.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                latest = rememberWeaveSelectionState()
            }
        }
        compose.runOnIdle {
            latest!!.select(Opaque(2))
            latest!!.enter()
        }
        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertEquals(emptySet<Opaque>(), latest!!.selected)
            assertFalse("nothing was saved, so the mode starts off", latest!!.active)
        }
    }

    /** Not Parcelable, not Serializable: exactly the key Weave cannot put in a Bundle. */
    private class Opaque(private val id: Int) {
        override fun equals(other: Any?): Boolean = other is Opaque && other.id == id
        override fun hashCode(): Int = id
        override fun toString(): String = "Opaque($id)"
    }
}
