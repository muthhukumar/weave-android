package com.muthukumar.weave.components

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

private val LANGUAGES = listOf(
    "English", "தமிழ்", "हिन्दी", "తెలుగు", "ಕನ್ನಡ", "മലയാളം", "বাংলা", "ગુજરાતી", "ਪੰਜਾਬੀ", "मराठी",
    "United Kingdom", "United States", "India", "Singapore", "Malaysia", "Australia", "Canada", "Ireland",
    "New Zealand", "South Africa", "France", "Germany", "Spain", "Italy", "Portugal", "Netherlands", "Sweden",
    "Norway", "Denmark", "Finland", "Poland", "Greece", "Turkey", "Japan", "Korea", "China", "Taiwan",
    "Thailand", "Vietnam", "Indonesia",
)

private val LONG_LABELS = listOf(
    "English", "தமிழ்", "हिन्दी",
    "A very long language name that wraps onto another line at the largest accessible text scale",
    "Trinidadian and Tobagonian English Creole", "Saint Vincent and the Grenadines", "Antigua and Barbuda",
    "Bosnia and Herzegovina", "Central African Republic", "Democratic Republic of the Congo",
    "São Tomé and Príncipe", "North Macedonia", "Papua New Guinea",
)

/** The option sheet reports picks, searches over 12 options, and marks the chosen one once. */
@RunWith(RobolectricTestRunner::class)
class WeaveOptionSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun optionSheetWindow() = compose.weaveWindowSnapshot("WeaveOptionSheet", weaveVariants(TestThemes.all)) {
        WeaveOptionSheet(true, {}, "Language", LANGUAGES.take(12), "தமிழ்", {}, { it })
    }

    /** With more than 12 options the search field sits above the list, and the chosen far-down option opens in view. */
    @Test
    fun optionSheetSearchWindow() = compose.weaveWindowSnapshot(
        "WeaveOptionSheet_search",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        WeaveOptionSheet(true, {}, "Language", LANGUAGES, LANGUAGES[30], {}, { it })
    }

    @Test
    fun optionSheetLongLabelsWindow() = compose.weaveWindowSnapshot(
        "WeaveOptionSheet_long",
        weaveVariants(TestThemes.all, fontScales = listOf(2f)),
    ) {
        WeaveOptionSheet(true, {}, "Language", LONG_LABELS, "தமிழ்", {}, { it })
    }

    @Test
    fun optionSheetReportsThePick() {
        var picked: String? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", { picked = it }, { it })
            }
        }
        compose.onNodeWithText("Tamil").performClick()
        assertEquals("Tamil", picked)
    }

    private fun rootHeight(): Float = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height

    private fun panelHeight(): Float {
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        return rootHeight() - panel.top
    }

    @Test
    fun searchAppearsOnlyWhenThereAreMoreThanTwelveOptions() {
        var options by mutableStateOf(LANGUAGES.take(12))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", options, options.first(), {}, { it }, Modifier.testTag("panel"))
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onNodeWithText("Search").assertDoesNotExist()
        options = LANGUAGES.take(13)
        compose.waitForIdle()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
        compose.onNodeWithText("Search").assertExists()
    }

    @Test
    fun filteringIgnoresCaseSpacesAndUnicodeAndKeepsOrderAndSelection() {
        var selected by mutableStateOf("United Kingdom")
        var picked: String? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(
                    true, {}, "Language", LANGUAGES, selected, { picked = it; selected = it }, { it },
                    Modifier.testTag("panel"),
                )
            }
        }
        compose.waitForIdle()
        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        search.performTextInput("  united  ")
        compose.waitForIdle()
        compose.onAllNodesWithText("English").assertCountEquals(0)
        compose.onAllNodesWithText("United Kingdom").assertCountEquals(1)
        compose.onAllNodesWithText("United States").assertCountEquals(1)
        val uk = compose.onNodeWithText("United Kingdom")
        val us = compose.onNodeWithText("United States")
        uk.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        us.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        assertTrue("order is kept", uk.fetchSemanticsNode().boundsInRoot.top < us.fetchSemanticsNode().boundsInRoot.top)
        us.performClick()
        compose.waitForIdle()
        assertEquals("United States", picked)
        uk.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        us.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNodeWithText("Language").assertExists()

        search.performTextClearance()
        search.performTextInput("  தமிழ்  ")
        compose.waitForIdle()
        compose.onAllNodesWithText("தமிழ்").assertCountEquals(1)
        compose.onAllNodesWithText("English").assertCountEquals(0)
        compose.onAllNodesWithText("United States").assertCountEquals(0)

        search.performTextClearance()
        search.performTextInput("  हिन्दी  ")
        compose.waitForIdle()
        compose.onAllNodesWithText("हिन्दी").assertCountEquals(1)
        compose.onAllNodesWithText("தமிழ்").assertCountEquals(0)
    }

    /** Filtering folds Unicode forms and finds Tamil, Hindi, Indian phone numbers and rupee amounts. */
    @Test
    fun filteringNormalizesUnicodeAndFindsIndianLabels() {
        val labels = listOf(
            "Café", "Cafe\u0301", "தமிழ்", "हिन्दी", "Call 98765 43210", "Total ₹1,200",
            "English", "Hindi", "Tamil", "Kannada", "Malayalam", "Telugu", "Marathi",
        )
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", labels, labels.first(), {}, { it })
            }
        }
        compose.waitForIdle()
        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        search.performTextInput("  cafe\u0301  ")
        compose.waitForIdle()
        compose.onAllNodesWithText("Café").assertCountEquals(1)
        compose.onAllNodesWithText("Cafe\u0301").assertCountEquals(1)
        compose.onAllNodesWithText("English").assertCountEquals(0)

        search.performTextClearance()
        search.performTextInput("98765 43210")
        compose.waitForIdle()
        compose.onAllNodesWithText("Call 98765 43210").assertCountEquals(1)
        compose.onAllNodesWithText("Total ₹1,200").assertCountEquals(0)

        search.performTextClearance()
        search.performTextInput("₹1,2")
        compose.waitForIdle()
        compose.onAllNodesWithText("Total ₹1,200").assertCountEquals(1)
        compose.onAllNodesWithText("Call 98765 43210").assertCountEquals(0)
    }

    @Test
    fun noMatchShowsOneQuietLineAndTheSheetHeightNeverJumps() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", LANGUAGES, LANGUAGES.first(), {}, { it }, Modifier.testTag("panel"))
            }
        }
        compose.waitForIdle()
        val height = panelHeight()
        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        for (text in listOf("z", "zz", "zzzz")) {
            search.performTextInput(text.takeLast(1))
            compose.waitForIdle()
            assertEquals("height at query " + text, height, panelHeight(), 1f)
        }
        compose.onAllNodesWithText("No matches").assertCountEquals(1)
        compose.onAllNodesWithText("English").assertCountEquals(0)
        compose.onAllNodesWithText("No matches").fetchSemanticsNodes().let { assertEquals(1, it.size) }
        search.performTextClearance()
        search.performTextInput("united")
        compose.waitForIdle()
        compose.onAllNodesWithText("No matches").assertCountEquals(0)
        compose.onAllNodesWithText("United Kingdom").assertCountEquals(1)
        assertEquals(height, panelHeight(), 1f)
    }

    @Test
    fun chosenFarDownOpensInViewAndReopeningClearsTheSearch() {
        var selected by mutableStateOf(LANGUAGES[35])
        var visible by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(
                    visible, { visible = false }, "Language", LANGUAGES, selected, { selected = it }, { it },
                    Modifier.testTag("panel"),
                )
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)).assertCountEquals(0)
        val far = compose.onNodeWithText(LANGUAGES[35])
        far.assertExists()
        far.assertIsDisplayed()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        val farBounds = far.fetchSemanticsNode().boundsInRoot
        assertTrue("the chosen option is inside the sheet", farBounds.top >= panel.top && farBounds.bottom <= panel.bottom)

        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        search.performTextInput("united")
        compose.waitForIdle()
        compose.onAllNodesWithText(LANGUAGES[35]).assertCountEquals(0)

        visible = false
        compose.waitForIdle()
        selected = LANGUAGES[38]
        visible = true
        compose.waitForIdle()
        val editable = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.EditableText)?.text
        assertEquals("opening again starts with an empty search", "", editable)
        compose.onNodeWithText("Search").assertExists()
        compose.onNodeWithText(LANGUAGES[38]).assertIsDisplayed()
    }

    @Test
    fun eachOptionIsOneNodeWithRoleAndSelectedSaidOnce() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", {}, { it })
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("English").assertCountEquals(1)
        compose.onAllNodesWithText("Tamil").assertCountEquals(1)
        val english = compose.onNodeWithText("English")
        val tamil = compose.onNodeWithText("Tamil")
        english.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        english.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        tamil.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        tamil.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        english.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))

        val decor = ShadowDialog.getLatestDialog().window!!.decorView
        val composeView = findAccessibilityView(decor)
        val provider = requireNotNull(composeView?.accessibilityNodeProvider) { "the sheet window has no accessibility provider" }
        fun info(text: String, unmerged: Boolean = false): AccessibilityNodeInfo {
            val node = compose.onNodeWithText(text, useUnmergedTree = unmerged).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for " + text + " is not in the tree" }
        }
        val en = info("English")
        val ta = info("Tamil")
        val enLabel = info("English", unmerged = true)
        assertNull("the row does not repeat its label as text or description", en.text)
        assertNull(en.contentDescription)
        assertEquals("English", enLabel.text?.toString())
        assertEquals("the label is said once", null, enLabel.stateDescription)
        assertFalse("the label is not a second control", enLabel.isCheckable)
        assertTrue("the chosen option is a checkable radio", en.isCheckable)
        assertTrue("the chosen option is checked", en.isChecked)
        assertEquals("selected is said once", "Selected", en.stateDescription?.toString())
        assertFalse("the chosen option is not also an Android selected node", en.isSelected)
        assertTrue("the other option is a checkable radio", ta.isCheckable)
        assertFalse("the other option is not checked", ta.isChecked)
        assertEquals("Not selected", ta.stateDescription?.toString())
        assertFalse(ta.isChecked)
        assertTrue("the row can be tapped", ta.isClickable)
        val enBounds = android.graphics.Rect()
        val taBounds = android.graphics.Rect()
        en.getBoundsInScreen(enBounds)
        ta.getBoundsInScreen(taBounds)
        assertTrue("option row is a 48 dp target: " + enBounds.height(), enBounds.height() >= 48)
        assertTrue("rows do not overlap: " + enBounds + " / " + taBounds, enBounds.bottom <= taBounds.top)
    }

    @Test
    fun noMatchesAndLongLabelsPassAccessibilityRules() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", LONG_LABELS, "தமிழ்", {}, { it })
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        search.performTextInput("zzzz")
        compose.waitForIdle()
        compose.onAllNodesWithText("No matches").assertCountEquals(1)
        compose.assertWeaveA11y()
    }

    @Test
    fun largeTextLongLabelsPassAccessibilityRules() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveOptionSheet(true, {}, "Language", LONG_LABELS, LONG_LABELS[3], {}, { it })
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSnapsTheSearchFieldIn() {
        var options by mutableStateOf(LANGUAGES.take(12))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", options, options.first(), {}, { it })
            }
        }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        options = LANGUAGES.take(13)
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
    }

    @Test
    fun aSliderInsideASheetKeepsItsOwnHorizontalDrag() {
        var value by mutableStateOf(0.2f)
        var dismissals = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Filter",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"))
                }
            }
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("slider").performTouchInput {
            down(Offset(width * 0.2f, centerY))
            repeat(8) { moveBy(Offset(width * 0.075f, 0f), 20) }
            up()
        }
        compose.waitForIdle()
        assertTrue("the slider followed the drag: " + value, value > 0.6f)
        val after = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        assertEquals("the sheet did not move", panel.top, after.top, 1f)
        assertEquals(0, dismissals)
    }

    private fun findAccessibilityView(view: View): View? {
        if (view.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView") return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) findAccessibilityView(view.getChildAt(i))?.let { return it }
        }
        return null
    }
}
