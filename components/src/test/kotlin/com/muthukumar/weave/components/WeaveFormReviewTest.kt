package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveFrames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Faults found in the review of W2-07. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormReviewTest {
    @get:Rule val compose = createComposeRule()

    private fun top(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun aFixedErrorInTheMiddleClosesWhereItStood() {
        compose.mainClock.autoAdvance = false
        var errors by mutableStateOf(listOf("a" to "First", "b" to "Second", "c" to "Third"))
        compose.setWeaveContent(TestThemes.default) { WeaveErrorSummary(errors, {}) }
        compose.mainClock.advanceTimeBy(1000)
        errors = listOf("a" to "First", "c" to "Third")
        val order = compose.weaveFrames(3) { top("Second") < top("Third") }
        assertTrue("it stays above its neighbour: $order", order.all { it })
    }

    @Test
    fun aNewErrorOpensWithMotion() {
        compose.mainClock.autoAdvance = false
        var errors by mutableStateOf(listOf("a" to "First", "c" to "Third"))
        compose.setWeaveContent(TestThemes.default) { WeaveErrorSummary(errors, {}) }
        compose.mainClock.advanceTimeBy(1000)
        errors = listOf("a" to "First", "b" to "Second", "c" to "Third")
        val tops = compose.weaveFrames(30) { top("Third") }
        assertTrue("it opens step by step: $tops", tops.distinct().size > 4)
    }

    @Test
    fun aHiddenFieldKeepsItsTextThroughTwoRotations() {
        val restoration = StateRestorationTester(compose)
        lateinit var form: WeaveFormState
        var shown by mutableStateOf(true)
        restoration.setContent {
            WeaveTheme(TestThemes.default) {
                form = rememberWeaveFormState()
                WeaveForm(form) {
                    if (shown) {
                        val gst = form.field("gst") { null }
                        WeaveTextField(gst.value, { gst.value = it }, Modifier.weaveFormField(gst), label = "GST")
                    }
                }
            }
        }
        compose.runOnIdle { form.field("gst") { null }.value = "33ABCDE" }
        compose.runOnIdle { shown = false }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { shown = true }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals("33ABCDE", form.field("gst") { null }.value) }
    }

    @Test
    fun resetAlsoForgetsAFieldThatWasHiddenWhenTheScreenCameBack() {
        val restoration = StateRestorationTester(compose)
        lateinit var form: WeaveFormState
        var shown by mutableStateOf(true)
        restoration.setContent {
            WeaveTheme(TestThemes.default) {
                form = rememberWeaveFormState()
                WeaveForm(form) { if (shown) { val gst = form.field("gst") { null }; WeaveTextField(gst.value, { gst.value = it }, Modifier.weaveFormField(gst), label = "GST") } }
            }
        }
        compose.runOnIdle { form.field("gst") { null }.value = "33ABCDE" }
        compose.runOnIdle { shown = false }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { form.reset() }
        compose.runOnIdle { assertEquals("", form.field("gst") { null }.value) }
    }

    @Test
    fun aFormThatComesBackDoesNotTakeTheFocusAgain() {
        lateinit var form: WeaveFormState
        var shown by mutableStateOf(true)
        compose.setWeaveContent(TestThemes.default, reduceMotion = true) {
            form = rememberWeaveFormState()
            Column {
                WeaveTextField("", {}, Modifier.testTag("other"), label = "Other")
                if (shown) WeaveForm(form) { val f = form.field("name") { "Enter your name" }; WeaveTextField(f.value, { f.value = it }, Modifier.weaveFormField(f), label = "Name", error = f.error) }
            }
        }
        compose.runOnIdle { form.validateAll() }
        compose.waitForIdle()
        compose.runOnIdle { shown = false }
        compose.onNode(hasSetTextAction()).requestFocus()
        compose.runOnIdle { shown = true }
        compose.waitForIdle()
        assertTrue("the other field keeps the focus", compose.onAllNodes(hasSetTextAction())[0].fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Focused])
    }

    @Test
    fun aFieldThatAppearsAfterScrollingStillHasItsPlaceInTheOrder() {
        lateinit var form: WeaveFormState
        var shown by mutableStateOf(false)
        compose.setWeaveContent(TestThemes.default, reduceMotion = true) {
            form = rememberWeaveFormState()
            Box(Modifier.height(300.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    WeaveForm(form) {
                        Column { repeat(4) { i -> val f = form.field("a$i") { null }; Box(Modifier.weaveFormField(f).height(100.dp).width(80.dp)) } }
                        Column { if (shown) { val f = form.field("new") { null }; Box(Modifier.weaveFormField(f).height(100.dp).width(80.dp)) } }
                        Column { repeat(4) { i -> val f = form.field("b$i") { null }; Box(Modifier.weaveFormField(f).testTag("b$i").height(100.dp).width(80.dp)) } }
                    }
                }
            }
        }
        compose.onNodeWithTag("b3").performScrollTo()
        compose.runOnIdle { shown = true }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(listOf("a0", "a1", "a2", "a3", "new", "b0", "b1", "b2", "b3"), form.fields.map { it.key }) }
    }

    @Test
    fun aFieldThatAppearsAfterAFailedSubmitDoesNotStartWithAnError() {
        lateinit var form: WeaveFormState
        var shown by mutableStateOf(false)
        compose.setWeaveContent(TestThemes.default, reduceMotion = true) {
            form = rememberWeaveFormState()
            WeaveForm(form) {
                val f = form.field("name") { "Enter your name" }
                Box(Modifier.weaveFormField(f).height(40.dp).width(80.dp))
                if (shown) { val g = form.field("gst") { "Enter the number" }; Box(Modifier.weaveFormField(g).height(40.dp).width(80.dp)) }
            }
        }
        compose.runOnIdle { form.validateAll() }
        compose.runOnIdle { shown = true }
        compose.waitForIdle()
        compose.runOnIdle { assertNull(form.field("gst") { "Enter the number" }.error); assertTrue(!form.validateAll()) }
        compose.runOnIdle { assertEquals("Enter the number", form.field("gst") { "Enter the number" }.error) }
    }

    @Test
    fun submittingWhileAFingerScrollsStillFocusesTheFirstError() {
        lateinit var form: WeaveFormState
        compose.setWeaveContent(TestThemes.default, reduceMotion = false) {
            form = rememberWeaveFormState()
            Box(Modifier.height(300.dp)) {
                Column(Modifier.testTag("scroll").verticalScroll(rememberScrollState())) {
                    WeaveForm(form, summary = false) {
                        val f = form.field("name") { "Enter your name" }
                        WeaveTextField(f.value, { f.value = it }, Modifier.weaveFormField(f), label = "Name", error = f.error)
                        Box(Modifier.testTag("end").height(1200.dp).width(80.dp))
                    }
                }
            }
        }
        compose.onNodeWithTag("scroll").performTouchInput { down(Offset(centerX, height * 0.9f)); repeat(12) { moveBy(Offset(0f, -height * 0.06f), 16) } }
        compose.runOnUiThread { form.validateAll() }
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("scroll").performTouchInput { repeat(6) { moveBy(Offset(0f, -6f), 16) }; up() }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }
}
