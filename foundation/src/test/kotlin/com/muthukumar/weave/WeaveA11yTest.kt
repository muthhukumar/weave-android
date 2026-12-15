package com.muthukumar.weave

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0: the accessibility modifiers, read off the semantics tree a screen reader gets. */
@RunWith(RobolectricTestRunner::class)
class WeaveA11yTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition

    @Composable
    private fun Themed(content: @Composable () -> Unit) = WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true, content = content)

    @Test
    fun aHeadingIsAHeading() {
        compose.setContent { Themed { BasicText("Today", Modifier.testTag("h").weaveHeading()) } }
        compose.onNodeWithTag("h").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun aLiveRegionIsPoliteUnlessItBlocks() {
        compose.setContent {
            Themed {
                Column {
                    BasicText("Saved", Modifier.testTag("polite").weaveLiveRegion())
                    BasicText("That deadline has passed", Modifier.testTag("assertive").weaveLiveRegion(assertive = true))
                }
            }
        }
        compose.onNodeWithTag("polite").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, androidx.compose.ui.semantics.LiveRegionMode.Polite))
        compose.onNodeWithTag("assertive").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, androidx.compose.ui.semantics.LiveRegionMode.Assertive))
    }

    @Test
    fun aStateDescriptionReplacesTheWordsAfterTheLabel() {
        compose.setContent { Themed { BasicText("Due", Modifier.testTag("d").weaveStateDescription("Tomorrow at 9:00")) } }
        compose.onNodeWithTag("d").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Tomorrow at 9:00"))
    }

    @Test
    fun actionsAddToTheOnesAlreadyOnTheNode() {
        var first = 0
        var second = 0
        compose.setContent {
            Themed {
                BasicText(
                    "Task",
                    Modifier.testTag("t")
                        .weaveA11yActions(listOf(WeaveA11yAction("Mark as read") { first++ }))
                        .weaveA11yActions(listOf(WeaveA11yAction("Move up") { second++ })),
                )
            }
        }
        val actions = compose.onNodeWithTag("t").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(setOf("Mark as read", "Move up"), actions.map { it.label }.toSet())
        assertEquals("both sets are on the node", 2, actions.size)
        actions[0].action()
        actions[1].action()
        assertEquals(1, first)
        assertEquals(1, second)
    }

    @Test
    fun noActionsAddNothing() {
        compose.setContent { Themed { BasicText("Task", Modifier.testTag("t").weaveA11yActions(emptyList())) } }
        compose.onNodeWithTag("t").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
    }

    @Test
    fun hiddenTakesTheSubtreeOutOfAccessibility() {
        compose.setContent {
            Themed {
                Column {
                    BasicText("Covered", Modifier.testTag("covered").weaveHidden())
                    BasicText("Save", Modifier.testTag("save"))
                }
            }
        }
        compose.onNodeWithTag("covered").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility))
        compose.onNodeWithTag("save").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
    }

    /** Compose passes "hidden" on to the children only from a node that merges them: ask Android, not the property. */
    @Test
    fun androidIsNotOfferedAnythingInsideAHiddenSubtree() {
        var hidden by mutableStateOf(false)
        compose.setContent {
            Themed {
                Box(Modifier.weaveHidden(hidden)) {
                    Column {
                        BasicText("Plain", Modifier.padding(bottom = 60.dp).testTag("plain")) // clear of the button's touch area
                        Box(Modifier.clickable { }.testTag("button")) { BasicText("Delete", Modifier.testTag("label")) }
                    }
                }
            }
        }
        fun offered() = listOf("plain", "button", "label").filter { tag ->
            val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            val view = (node.root as ViewRootForTest).view
            view.accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)?.isVisibleToUser == true
        }
        assertEquals(listOf("plain", "button", "label"), offered())
        hidden = true
        compose.waitForIdle()
        assertEquals(emptyList<String>(), offered())
        hidden = false
        compose.waitForIdle()
        assertEquals(listOf("plain", "button", "label"), offered())
    }

    /** Shown again, it is the same node in the same place: nothing it remembered is lost and nothing moved. */
    @Test
    fun showingAHiddenSubtreeAgainKeepsItsStateAndItsLayout() {
        var hidden by mutableStateOf(false)
        var value by mutableStateOf(0)
        var width = 0
        compose.setContent {
            Themed {
                Box(Modifier.weaveHidden(hidden).onSizeChanged { width = it.width }.testTag("covered")) {
                    BasicText("Count $value", Modifier.clickable { value++ }.testTag("count"))
                }
            }
        }
        compose.waitForIdle()
        val shownWidth = width
        assertEquals(0, value)
        compose.onNodeWithTag("count").performClick()
        assertEquals(1, value)
        hidden = true
        compose.waitForIdle()
        compose.onNodeWithTag("covered").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility))
        assertEquals("hidden changed the layout", shownWidth, width)
        hidden = false
        compose.waitForIdle()
        compose.onNodeWithTag("covered").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
        assertEquals("showing it again reset the content", 1, value)
        assertEquals(shownWidth, width)
        compose.onNodeWithTag("count").performClick()
        assertEquals("the content was rebuilt", 2, value)
    }

    @Test
    fun aHiddenSubtreeKeepsWhatItRemembers() {
        var hidden by mutableStateOf(false)
        var value by mutableStateOf(0)
        compose.setContent {
            Themed {
                Column(Modifier.weaveHidden(hidden)) {
                    BasicText("Count $value", Modifier.clickable { value++ }.testTag("count"))
                    Box(Modifier.size(24.dp))
                }
            }
        }
        compose.onNodeWithTag("count").performClick()
        assertEquals(1, value)
        hidden = true
        compose.waitForIdle()
        hidden = false
        compose.waitForIdle()
        compose.onNodeWithTag("count").performClick()
        assertEquals("showing it again rebuilt the content", 2, value)
    }
}
