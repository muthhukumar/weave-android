package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveForm, its state, blur rules, order, scrolling focus, the summary's motion, saving and reset. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }
    private val keyboardMode = object : InputModeManager {
        override val inputMode: InputMode = InputMode.Keyboard
        override fun requestInputMode(inputMode: InputMode): Boolean = true
    }
    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }
    private val assertiveLiveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)

    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private fun editables() = compose.onAllNodes(editable, useUnmergedTree = true)

    private fun editableNode(index: Int) = editables()[index].fetchSemanticsNode()

    private fun isFocused(node: androidx.compose.ui.semantics.SemanticsNode): Boolean =
        node.config.getOrNull(SemanticsProperties.Focused) == true

    private fun summaryNodes() = compose.onAllNodes(assertiveLiveRegion, useUnmergedTree = true).fetchSemanticsNodes()

    private fun summaryHeight(): Float = summaryNodes().firstOrNull()?.boundsInRoot?.height ?: 0f

    private fun summaryRow(message: String) = compose.onNode(hasText(message) and hasClickAction())

    private fun summaryRowNodes(message: String) = compose.onAllNodes(hasText(message) and hasClickAction()).fetchSemanticsNodes()

    private fun inlineErrorNode(message: String) =
        compose.onNode(hasText(message) and hasClickAction().not()).fetchSemanticsNode()

    private fun textsUnder(node: androidx.compose.ui.semantics.SemanticsNode): List<String> = buildList {
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            n.config.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
            n.children.forEach(::walk)
        }
        walk(node)
    }

    private fun nodeInfo(view: View?, node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    // region snapshots

    @Composable
    private fun FormSnapshot() {
        val form = rememberWeaveFormState()
        val name = form.field("name") { if (it.isBlank()) "Enter your full name" else null }
        val phone = form.field("phone") { if (it.filter { ch -> ch.isDigit() }.length != 10) "Enter a 10-digit mobile number" else null }
        val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
        WeaveForm(form) {
            WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Full name", placeholder = "Aarav Sharma", error = name.error)
            WeaveTextField(
                phone.value,
                { phone.value = it },
                Modifier.weaveFormField(phone),
                label = "Mobile number",
                placeholder = "98765 43210",
                helper = "We'll send a verification code",
                error = phone.error,
            )
            WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email), label = "Email", placeholder = "you@example.com", error = email.error)
            WeaveButton("Continue", { form.validateAll() }, fullWidth = true, size = WeaveButtonSize.Large)
        }
    }

    @Composable
    private fun FormSummarySnapshot() {
        val form = rememberWeaveFormState()
        val name = form.field("name") { if (it.isBlank()) "Enter your full name" else null }
        val phone = form.field("phone") { if (it.filter { ch -> ch.isDigit() }.length != 10) "Enter a 10-digit mobile number" else null }
        val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
        LaunchedEffect(Unit) { form.validateAll() }
        WeaveForm(form) {
            WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Full name", error = name.error)
            WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "Mobile number", error = phone.error)
            WeaveTextField(email.value, { email.value = it }, Modifier.weaveFormField(email), label = "Email", error = email.error)
            WeaveButton("Continue", { form.validateAll() }, fullWidth = true, size = WeaveButtonSize.Large)
        }
    }

    @Composable
    private fun FormFieldsSnapshot() {
        val form = rememberWeaveFormState()
        val name = form.field("name") { null }
        val phone = form.field("phone") { null }
        val budget = form.field("budget") { null }
        val password = form.field("password") { null }
        WeaveForm(form) {
            WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Full name", error = name.error)
            WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "Mobile number", error = phone.error)
            WeaveTextField(
                budget.value,
                { budget.value = it },
                Modifier.weaveFormField(budget),
                label = "Monthly budget",
                prefix = "₹",
                helper = "Uses Indian grouping",
                error = budget.error,
            )
            WeavePasswordField(password.value, { password.value = it }, Modifier.weaveFormField(password), label = "Password", error = password.error)
            WeaveButton("Continue", { form.validateAll() }, fullWidth = true, size = WeaveButtonSize.Large)
        }
    }

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveForm", weaveVariants(TestThemes.all)) { FormSnapshot() }

    @Test
    fun summarySnapshot() = compose.weaveSnapshot("WeaveForm_summary", weaveVariants(TestThemes.all)) { FormSummarySnapshot() }

    @Test
    fun filledFieldsSnapshot() = compose.weaveSnapshot("WeaveForm_fields", weaveVariants(TestThemes.all)) {
        val form = rememberWeaveFormState()
        val name = form.field("name") { null }
        val phone = form.field("phone") { null }
        val budget = form.field("budget") { null }
        val password = form.field("password") { null }
        name.value = "Aarav Sharma"
        phone.value = "98765 43210"
        budget.value = "2,500"
        password.value = "weavepass"
        WeaveForm(form) {
            WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Full name", error = name.error)
            WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "Mobile number", error = phone.error)
            WeaveTextField(budget.value, { budget.value = it }, Modifier.weaveFormField(budget), label = "Monthly budget", prefix = "₹", error = budget.error)
            WeavePasswordField(password.value, { password.value = it }, Modifier.weaveFormField(password), label = "Password", error = password.error)
        }
    }

    @Test
    fun focusSnapshot() = compose.weaveKeyboardFocusSnapshot("WeaveForm_focus", "form-switch") {
        val form = rememberWeaveFormState()
        val name = form.field("name") { null }
        val notify = form.field("notify") { null }
        WeaveForm(form) {
            WeaveTextField(
                name.value,
                { name.value = it },
                Modifier.weaveFormField(name),
                label = "Full name",
                placeholder = "Aarav Sharma",
                error = name.error,
            )
            WeaveSwitch(true, {}, Modifier.weaveFormField(notify).testTag("form-switch"), label = "Notifications")
        }
    }

    // endregion

    // region saving, reset and blur rules

    @Test
    fun noErrorBeforeFirstBlurThenValidationRunsOnEveryChangeAfterBlur() {
        lateinit var name: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        compose.setWeaveContent(reduceMotion = true) {
            focusManager = LocalFocusManager.current
            val form = rememberWeaveFormState()
            name = form.field("name") { if (it.length < 3) "Use at least 3 letters" else null }
            WeaveForm(form) {
                WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Name", error = name.error)
            }
        }
        compose.waitForIdle()
        assertFalse(name.touched)
        assertNull(name.error)
        // A value changed without ever focusing the field shows nothing.
        compose.runOnUiThread { name.value = "ab" }
        compose.waitForIdle()
        assertFalse(name.touched)
        assertNull(name.error)
        // Typing while focused still shows nothing; leaving the field marks it touched and shows the error.
        editables()[0].performClick().performTextReplacement("a")
        compose.waitForIdle()
        assertFalse(name.touched)
        assertNull(name.error)
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(name.touched)
        assertEquals("Use at least 3 letters", name.error)
        compose.onNodeWithText("Use at least 3 letters").assertExists()
        // After the first blur every change is validated.
        editables()[0].performClick().performTextReplacement("abc")
        compose.waitForIdle()
        assertNull(name.error)
        compose.onNodeWithText("Use at least 3 letters").assertDoesNotExist()
        editables()[0].performTextReplacement("ab")
        compose.waitForIdle()
        assertEquals("Use at least 3 letters", name.error)
        compose.onNodeWithText("Use at least 3 letters").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun goingToTheBackgroundDoesNotMarkAFieldTouched() {
        val owner = TestLifecycleOwner()
        compose.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        lateinit var field: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                focusManager = LocalFocusManager.current
                val form = rememberWeaveFormState()
                field = form.field("name") { if (it.length < 3) "Use at least 3 letters" else null }
                WeaveForm(form) {
                    WeaveTextField(field.value, { field.value = it }, Modifier.weaveFormField(field), label = "Name", error = field.error)
                }
            }
        }
        compose.waitForIdle()
        editables()[0].requestFocus().performTextInput("a")
        compose.waitForIdle()
        assertTrue(isFocused(editableNode(0)))
        compose.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) }
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertFalse("losing focus in the background is not a blur", field.touched)
        assertNull(field.error)
        compose.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START) }
        compose.waitForIdle()
        assertFalse(field.touched)
        // A real blur after coming back does mark it.
        editables()[0].requestFocus()
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(field.touched)
        assertEquals("Use at least 3 letters", field.error)
    }

    @Test
    fun rotationSavesValuesIncludingPasswordTextTouchedAndSubmittedButNotTheOpenSummary() {
        val restoration = StateRestorationTester(compose)
        var form: WeaveFormState? = null
        var name: WeaveFormFieldState? = null
        var phone: WeaveFormFieldState? = null
        var password: WeaveFormFieldState? = null
        lateinit var focusManager: FocusManager
        restoration.setContent {
            NorthstarTheme(reduceMotion = true) {
                focusManager = LocalFocusManager.current
                val f = rememberWeaveFormState()
                val n = f.field("name") { if (it.length < 3) "Use at least 3 letters" else null }
                val p = f.field("phone") { if (it.isBlank()) "Enter your mobile number" else null }
                val pw = f.field("password") { if (it.length < 8) "Use at least 8 characters" else null }
                form = f
                name = n
                phone = p
                password = pw
                WeaveForm(f) {
                    WeaveTextField(n.value, { n.value = it }, Modifier.weaveFormField(n), label = "Name", error = n.error)
                    WeaveTextField(p.value, { p.value = it }, Modifier.weaveFormField(p), label = "Phone", error = p.error)
                    WeavePasswordField(pw.value, { pw.value = it }, Modifier.weaveFormField(pw), label = "Password", error = pw.error)
                }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread {
            name!!.value = "ab"
            phone!!.value = "98765 43210"
            password!!.value = "hunter2"
        }
        editables()[1].performClick()
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(phone!!.touched)
        assertFalse(name!!.touched)
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("ab", name!!.value)
        assertEquals("98765 43210", phone!!.value)
        assertEquals("hunter2", password!!.value)
        assertFalse("an untouched field stays untouched", name!!.touched)
        assertNull(name!!.error)
        assertTrue("a touched field stays touched", phone!!.touched)
        assertNull(phone!!.error)
        assertFalse(form!!.submitted)
        // A failed submit is saved: errors stay visible, the summary waits for the next failed submit.
        compose.runOnIdle { assertFalse(form!!.validateAll()) }
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue(form!!.submitted)
        assertTrue(name!!.touched)
        assertEquals("Use at least 3 letters", name!!.error)
        compose.onNodeWithText("Use at least 3 letters").assertExists()
        compose.onNodeWithText("Fix these to continue").assertDoesNotExist()
    }

    @Test
    fun resetClearsTextTouchedSubmittedAndSummaryWithoutFlashingAnError() {
        lateinit var form: WeaveFormState
        lateinit var name: WeaveFormFieldState
        lateinit var phone: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        compose.setWeaveContent(reduceMotion = true) {
            focusManager = LocalFocusManager.current
            form = rememberWeaveFormState()
            name = form.field("name") { if (it.length < 3) "Use at least 3 letters" else null }
            phone = form.field("phone") { if (it.isBlank()) "Enter your mobile number" else null }
            WeaveForm(form) {
                WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Name", error = name.error)
                WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "Phone", error = phone.error)
                WeaveButton("Continue", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        editables()[0].performClick().performTextInput("a")
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertExists()
        // Field 0 is focused again after the failed submit; reset while it holds focus.
        assertTrue(isFocused(editableNode(0)))
        compose.runOnIdle { form.reset() }
        compose.waitForIdle()
        assertFalse(form.submitted)
        assertFalse(name.touched)
        assertFalse(phone.touched)
        assertNull(name.error)
        assertNull(phone.error)
        assertEquals("", name.value)
        assertEquals("", phone.value)
        assertEquals("", editableNode(0).config[SemanticsProperties.EditableText].text)
        assertEquals("", editableNode(1).config[SemanticsProperties.EditableText].text)
        compose.onNodeWithText("Fix these to continue").assertDoesNotExist()
        compose.onNodeWithText("Use at least 3 letters").assertDoesNotExist()
        // Losing that focus afterwards must not flash the error.
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertFalse(name.touched)
        assertNull(name.error)
        // The next failed submit shows the summary again.
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertExists()
        summaryRow("Use at least 3 letters").assertExists()
        inlineErrorNode("Use at least 3 letters")
        compose.assertWeaveA11y()
    }

    // endregion

    // region focus wiring

    @Test
    fun focusInsideAFieldIsNotABlurAndRequestingFocusLandsOnTheTextInputWithTheKeyboard() {
        lateinit var form: WeaveFormState
        lateinit var password: WeaveFormFieldState
        lateinit var plain: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            focusManager = LocalFocusManager.current
            form = rememberWeaveFormState()
            plain = form.field("name") { if (it.isEmpty()) "Enter your name" else null }
            password = form.field("password") { if (it.length < 8) "Use at least 8 characters" else null }
            WeaveForm(form) {
                WeaveTextField(
                    plain.value,
                    { plain.value = it },
                    Modifier.weaveFormField(plain),
                    label = "Name",
                    error = plain.error,
                    clearable = true,
                )
                WeavePasswordField(
                    password.value,
                    { password.value = it },
                    Modifier.weaveFormField(password),
                    label = "Password",
                    error = password.error,
                )
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread { plain.value = "Aarav" }
        compose.runOnUiThread { password.value = "abc" }
        compose.waitForIdle()
        // Requesting focus through the form field lands on the text input, with an input connection (keyboard).
        compose.runOnIdle { password.focusRequester.requestFocus() }
        compose.waitForIdle()
        assertTrue("the password input has focus", isFocused(editableNode(1)))
        val connection = compose.runOnUiThread { view?.onCreateInputConnection(EditorInfo()) }
        assertNotNull("the focused input opened a keyboard connection", connection)
        // Focusing the show-password button keeps focus inside the same field: not a blur.
        compose.onNodeWithContentDescription("Show password").requestFocus()
        compose.waitForIdle()
        assertFalse("focus inside the password field is not leaving it", password.touched)
        assertNull(password.error)
        // Requesting focus again goes back to the text input, not the eye button.
        compose.runOnUiThread { password.focusRequester.requestFocus() }
        compose.waitForIdle()
        assertTrue(isFocused(editableNode(1)))
        assertFalse(password.touched)
        // The clear button moves focus to itself and back to the text; still no blur.
        compose.runOnUiThread { plain.focusRequester.requestFocus() }
        compose.waitForIdle()
        assertTrue(isFocused(editableNode(0)))
        compose.onNodeWithContentDescription("Clear Name").performClick()
        compose.waitForIdle()
        assertTrue("the text input keeps focus after Clear", isFocused(editableNode(0)))
        assertFalse(plain.touched)
        assertEquals("", plain.value)
        // Leaving the whole field is a blur.
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(plain.touched)
        assertEquals("Enter your name", plain.error)
    }

    @Test
    fun requestFocusWorksForASwitchAndACheckbox() {
        lateinit var switchField: WeaveFormFieldState
        lateinit var checkField: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        var ticked by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalInputModeManager provides keyboardMode) {
                focusManager = LocalFocusManager.current
                val form = rememberWeaveFormState()
                switchField = form.field("notify") { null }
                checkField = form.field("agree") { null }
                WeaveForm(form) {
                    WeaveSwitch(ticked, { ticked = it }, Modifier.weaveFormField(switchField).testTag("switch"), label = "Notifications")
                    WeaveCheckbox(ticked, { ticked = it }, Modifier.weaveFormField(checkField).testTag("check"), label = "Agree to the terms")
                }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread { switchField.focusRequester.requestFocus() }
        compose.waitForIdle()
        compose.onNodeWithTag("switch", useUnmergedTree = true).assertIsFocused()
        assertFalse(switchField.touched)
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(switchField.touched)
        compose.runOnUiThread { checkField.focusRequester.requestFocus() }
        compose.waitForIdle()
        compose.onNodeWithTag("check", useUnmergedTree = true).assertIsFocused()
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertTrue(checkField.touched)
        assertFalse(switchField.touched && checkField.touched.not())
    }

    // endregion

    // region order, newest validate, conditional fields

    @Test
    fun fieldsAndErrorsFollowScreenOrderIncludingALateConditionalFieldThatComesAndGoes() {
        var showMiddle by mutableStateOf(false)
        lateinit var form: WeaveFormState
        lateinit var b: WeaveFormFieldState
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            val a = form.field("a") { if (it.isBlank()) "A is required" else null }
            val c = form.field("c") { if (it.isBlank()) "C is required" else null }
            WeaveForm(form) {
                WeaveTextField(a.value, { a.value = it }, Modifier.weaveFormField(a), label = "First", error = a.error)
                if (showMiddle) {
                    b = form.field("b") { if (it != "ok") "B must be ok" else null }
                    WeaveTextField(b.value, { b.value = it }, Modifier.weaveFormField(b), label = "Middle", error = b.error)
                }
                WeaveTextField(c.value, { c.value = it }, Modifier.weaveFormField(c), label = "Last", error = c.error)
                WeaveButton("Submit", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        assertEquals(listOf("a", "c"), form.fields.map { it.key })
        // The conditional field appears in the middle after its neighbours were already registered.
        compose.runOnUiThread { showMiddle = true }
        compose.waitForIdle()
        assertEquals(listOf("a", "b", "c"), form.fields.map { it.key })
        compose.onNodeWithText("Submit").performClick()
        compose.waitForIdle()
        assertEquals(listOf("a", "b", "c"), form.fields.map { it.key })
        assertEquals(listOf("a", "b", "c"), form.errors.map { it.first })
        assertEquals(listOf("A is required", "B must be ok", "C is required"), form.errors.map { it.second })
        val aBounds = summaryRow("A is required").fetchSemanticsNode().boundsInRoot
        val bBounds = summaryRow("B must be ok").fetchSemanticsNode().boundsInRoot
        val cBounds = summaryRow("C is required").fetchSemanticsNode().boundsInRoot
        assertTrue("summary lists A, then B, then C", aBounds.top < bBounds.top && bBounds.top < cBounds.top)
        // The first invalid field is A, and it is focused (its label is the first field).
        assertTrue("the first invalid field is focused", isFocused(editableNode(0)))
        // Making A valid makes B the first invalid even though B registered later than C.
        editables()[0].performClick().performTextInput("Aarav")
        compose.waitForIdle()
        assertEquals(listOf("b", "c"), form.errors.map { it.first })
        compose.onNodeWithText("Submit").performClick()
        compose.waitForIdle()
        assertTrue("B is now the first invalid field and has focus", isFocused(editableNode(1)))
        assertFalse("C is not focused", isFocused(editableNode(2)))
        // B leaves the screen: it is not in fields or errors and its touched invalid value does not block submit.
        compose.runOnUiThread { b.value = "keep me"; showMiddle = false }
        compose.waitForIdle()
        assertEquals(listOf("a", "c"), form.fields.map { it.key })
        assertEquals(listOf("c"), form.errors.map { it.first })
        editables()[1].performClick().performTextInput("Ok")
        compose.waitForIdle()
        compose.onNodeWithText("Submit").performClick()
        compose.waitForIdle()
        assertTrue("the hidden invalid B no longer blocks the form", form.errors.isEmpty())
        assertTrue(form.validateAll())
        // B comes back with the value it had when it left.
        compose.runOnUiThread { showMiddle = true }
        compose.waitForIdle()
        assertEquals(listOf("a", "b", "c"), form.fields.map { it.key })
        assertEquals("keep me", b.value)
    }

    @Test
    fun newestValidateIsUsedAndCrossFieldErrorsFollowTheOtherField() {
        var minLength by mutableIntStateOf(3)
        lateinit var first: WeaveFormFieldState
        lateinit var confirm: WeaveFormFieldState
        lateinit var form: WeaveFormState
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            first = form.field("first") { if (it.length < minLength) "Too short" else null }
            confirm = form.field("confirm") { if (it != first.value) "Passwords don't match" else null }
            WeaveForm(form) {
                WeaveTextField(first.value, { first.value = it }, Modifier.weaveFormField(first), label = "Password", error = first.error)
                WeaveTextField(confirm.value, { confirm.value = it }, Modifier.weaveFormField(confirm), label = "Repeat password", error = confirm.error)
                WeaveButton("Continue", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        editables()[0].performClick().performTextInput("abc")
        editables()[1].performClick().performTextInput("abc")
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
        assertTrue(form.validateAll())
        assertNull(first.error)
        assertNull(confirm.error)
        // Changing the first field changes the confirm error though confirm's own text did not change.
        editables()[0].performClick().performTextInput("d")
        compose.waitForIdle()
        assertEquals("abcd", first.value)
        assertEquals("Passwords don't match", confirm.error)
        compose.onNodeWithText("Passwords don't match").assertExists()
        // A new validation rule (read through a state inside the newest lambda) takes effect at once.
        compose.runOnUiThread { minLength = 5 }
        compose.waitForIdle()
        assertEquals("Too short", first.error)
        compose.onNodeWithText("Too short").assertExists()
        compose.runOnUiThread { minLength = 3 }
        compose.waitForIdle()
        assertNull(first.error)
        // The same key returns the same holder every recomposition and fields have no duplicates.
        val again = form.field("first") { null }
        assertSame(first, again)
        assertEquals(2, form.fields.size)
        assertEquals(listOf("first", "confirm"), form.fields.map { it.key })
    }

    @Test
    fun validationRunsOnlyForTheChangedVisibleFieldNotForTheOthers() {
        val counts = IntArray(5)
        lateinit var form: WeaveFormState
        lateinit var focusManager: FocusManager
        var unrelated by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            focusManager = LocalFocusManager.current
            form = rememberWeaveFormState()
            val fields = (0 until 5).map { i -> form.field("f$i") { counts[i]++; if (it.isBlank()) "Required" else null } }
            WeaveForm(form) {
                unrelated
                for ((i, field) in fields.withIndex()) {
                    WeaveTextField(field.value, { field.value = it }, Modifier.weaveFormField(field), label = "Field $i", error = field.error)
                }
                WeaveButton("Submit", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        assertEquals(IntArray(5).toList(), counts.toList())
        // Type in field 0 while it has never been left: no validation at all yet.
        editables()[0].requestFocus().performTextInput("a")
        compose.waitForIdle()
        assertEquals(listOf(0, 0, 0, 0, 0), counts.toList())
        // Leaving field 0 touches it and validates only it.
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
        assertEquals(1, counts[0])
        assertEquals(listOf(0, 0, 0, 0), counts.drop(1))
        // Typing in field 0 validates only field 0, once per edit.
        counts.fill(0)
        editables()[0].requestFocus().performTextInput("b")
        compose.waitForIdle()
        assertTrue("field 0 validated", counts[0] in 1..2)
        assertEquals("other fields were not validated: ${counts.toList()}", listOf(0, 0, 0, 0), counts.drop(1))
        // A recomposition for an unrelated reason does not validate anything again.
        counts.fill(0)
        compose.runOnUiThread { unrelated++ }
        compose.waitForIdle()
        assertEquals(listOf(0, 0, 0, 0, 0), counts.toList())
        // Submit touches all five, then typing in field 1 validates only field 1.
        compose.runOnIdle { form.validateAll() }
        compose.waitForIdle()
        counts.fill(0)
        editables()[1].requestFocus().performTextInput("x")
        compose.waitForIdle()
        assertTrue("field 1 validated: ${counts.toList()}", counts[1] > 0)
        for (i in listOf(0, 2, 3, 4)) assertEquals("field $i was not revalidated", 0, counts[i])
        compose.runOnIdle { focusManager.clearFocus() }
        compose.waitForIdle()
    }

    // endregion

    // region validateAll, scroll, focus, haptics

    @Test
    fun summaryIsAnnouncedOnceAssertivelyWithHeadingThenErrorButtons() {
        var view: View? = null
        lateinit var form: WeaveFormState
        lateinit var name: WeaveFormFieldState
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            form = rememberWeaveFormState()
            name = form.field("name") { if (it.isBlank()) "Enter your full name" else null }
            val phone = form.field("phone") { if (it.isBlank()) "Enter your mobile number" else null }
            WeaveForm(form) {
                WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Name", error = name.error)
                WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "Phone", error = phone.error)
                WeaveButton("Submit", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        assertTrue(summaryNodes().isEmpty())
        compose.onNodeWithText("Submit").performClick()
        compose.waitForIdle()
        val title = "Fix these to continue"
        val titleNode = compose.onNodeWithText(title).fetchSemanticsNode()
        assertNotNull("the title is a heading", titleNode.config.getOrNull(SemanticsProperties.Heading))
        assertNull(titleNode.config.getOrNull(SemanticsProperties.LiveRegion))
        val live = summaryNodes()
        assertEquals("one assertive live region", 1, live.size)
        assertEquals(LiveRegionMode.Assertive, live[0].config.getOrNull(SemanticsProperties.LiveRegion))
        assertEquals(
            "title then the errors live inside it",
            listOf(title, "Enter your full name", "Enter your mobile number"),
            textsUnder(live[0]),
        )
        for (message in listOf("Enter your full name", "Enter your mobile number")) {
            val button = summaryRow(message).fetchSemanticsNode()
            assertEquals(Role.Button, button.config.getOrNull(SemanticsProperties.Role))
            assertNull(button.config.getOrNull(SemanticsProperties.LiveRegion))
            assertTrue("at least a touch target high", button.boundsInRoot.height >= 30f)
            val info = nodeInfo(view, button)
            assertTrue(info.isClickable)
            val textNode = compose.onAllNodes(hasText(message), useUnmergedTree = true).fetchSemanticsNodes()
                .first { it.boundsInRoot.top >= button.boundsInRoot.top - 1f && it.boundsInRoot.bottom <= button.boundsInRoot.bottom + 1f }
            assertEquals("the platform reads its message", message, nodeInfo(view, textNode).text?.toString())
        }
        // Changing an error message while typing does not add another live region or make the row live.
        editables()[0].performClick().performTextReplacement("A")
        compose.waitForIdle()
        assertEquals(1, summaryNodes().size)
        assertEquals(LiveRegionMode.Assertive, summaryNodes()[0].config.getOrNull(SemanticsProperties.LiveRegion))
        compose.assertWeaveA11y()
    }

    @Test
    fun validateAllSetsTouchedReturnsAtOnceFocusesFirstErrorAndFitsItBelowTheSummaryAndAboveTheKeyboard() {
        lateinit var form: WeaveFormState
        lateinit var fields: List<WeaveFormFieldState>
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            form = rememberWeaveFormState()
            fields = (1..8).map { index -> form.field("f$index") { if (it.isBlank()) "Field $index is required" else null } }
            Column(Modifier.fillMaxSize().padding(Weave.space.space3)) {
                Column(Modifier.fillMaxWidth().height(520.dp).verticalScroll(rememberScrollState()).testTag("scroll")) {
                    WeaveForm(form) {
                        for ((index, field) in fields.withIndex()) {
                            WeaveTextField(
                                field.value,
                                { field.value = it },
                                Modifier.weaveFormField(field),
                                label = "Field ${index + 1}",
                                helper = "Help for field ${index + 1}",
                                error = field.error,
                            )
                        }
                        WeaveButton("Submit", { form.validateAll() })
                    }
                }
            }
        }
        compose.waitForIdle()
        // Scroll to the bottom so the first invalid field is above what is visible.
        compose.onNodeWithText("Submit").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(fields.all { it.touched })
        assertEquals((1..8).map { "f$it" }, form.errors.map { it.first })
        assertTrue("the first invalid field is focused", isFocused(editableNode(0)))
        val scrollBounds = compose.onNodeWithTag("scroll").fetchSemanticsNode().boundsInRoot
        val summaryBounds = summaryNodes().single().boundsInRoot
        val label = compose.onNodeWithText("Field 1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val error = inlineErrorNode("Field 1 is required").boundsInRoot
        val input = editableNode(0).boundsInRoot
        assertTrue("the summary is above the field: summary ${summaryBounds.bottom}, label ${label.top}", label.top >= summaryBounds.bottom - 1f)
        assertTrue("the label is inside the viewport: ${label.top}..${label.bottom} in ${scrollBounds.top}..${scrollBounds.bottom}", label.top >= scrollBounds.top - 1f && label.bottom <= scrollBounds.bottom + 1f)
        assertTrue("the input is inside the viewport", input.top >= scrollBounds.top - 1f && input.bottom <= scrollBounds.bottom + 1f)
        assertTrue("the error is inside the viewport and above the keyboard edge", error.top >= scrollBounds.top - 1f && error.bottom <= scrollBounds.bottom + 1f)
        assertTrue("the whole field fits: ${label.top}..${error.bottom}", label.top >= scrollBounds.top - 1f && error.bottom <= scrollBounds.bottom + 1f)
        compose.assertWeaveA11y()
    }

    @Test
    fun firstErrorBelowTheVisibleAreaIsScrolledIntoViewAndFocused() {
        lateinit var form: WeaveFormState
        lateinit var fields: List<WeaveFormFieldState>
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            fields = (1..8).map { index ->
                form.field("f$index") { if (index == 8 && it.isBlank()) "Field 8 is required" else null }
            }
            Column(Modifier.fillMaxSize().padding(Weave.space.space3)) {
                Column(Modifier.fillMaxWidth().height(520.dp).verticalScroll(rememberScrollState()).testTag("scroll")) {
                    WeaveForm(form) {
                        for ((index, field) in fields.withIndex()) {
                            WeaveTextField(
                                field.value,
                                { field.value = it },
                                Modifier.weaveFormField(field),
                                label = "Field ${index + 1}",
                                error = field.error,
                            )
                        }
                        WeaveButton("Submit", { form.validateAll() })
                    }
                }
            }
        }
        compose.waitForIdle()
        // Make the earlier fields valid and leave the view at the top.
        compose.runOnUiThread {
            for (index in 0 until 7) fields[index].value = "ok"
        }
        compose.waitForIdle()
        compose.runOnUiThread { assertFalse(form.validateAll()) }
        compose.waitForIdle()
        assertEquals(listOf("f8"), form.errors.map { it.first })
        assertTrue("the last (first invalid) field is focused", isFocused(editableNode(7)))
        val scrollBounds = compose.onNodeWithTag("scroll").fetchSemanticsNode().boundsInRoot
        val summaryBounds = summaryNodes().single().boundsInRoot
        val label = compose.onNodeWithText("Field 8", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val error = inlineErrorNode("Field 8 is required").boundsInRoot
        assertTrue("below the summary", label.top >= summaryBounds.bottom - 1f)
        assertTrue("label visible: ${label.top}..${label.bottom} in ${scrollBounds.top}..${scrollBounds.bottom}", label.top >= scrollBounds.top - 1f && label.bottom <= scrollBounds.bottom + 1f)
        assertTrue("error visible", error.top >= scrollBounds.top - 1f && error.bottom <= scrollBounds.bottom + 1f)
    }

    @Test
    fun hapticsRejectOncePerFailedCallAndValidSubmitIsSilentWithNoFocusChangeOrAnnouncement() {
        lateinit var form: WeaveFormState
        lateinit var first: WeaveFormFieldState
        lateinit var second: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    focusManager = LocalFocusManager.current
                    form = rememberWeaveFormState()
                    first = form.field("first") { if (it.isBlank()) "First is required" else null }
                    second = form.field("second") { if (it.isBlank()) "Second is required" else null }
                    WeaveForm(form) {
                        WeaveTextField(first.value, { first.value = it }, Modifier.weaveFormField(first), label = "First", error = first.error)
                        WeaveTextField(second.value, { second.value = it }, Modifier.weaveFormField(second), label = "Second", error = second.error)
                        WeaveButton("Save", { form.validateAll() })
                        WeaveButton("Other", {})
                    }
                }
            }
        }
        compose.waitForIdle()
        played.clear()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertEquals("one reject haptic for the call, not one per error", listOf(HapticFeedbackType.Reject), played.toList())
        // Two quick taps: at most one haptic per call, one summary, no duplicate errors.
        played.clear()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(played.size in 1..2)
        assertTrue(played.all { it == HapticFeedbackType.Reject })
        assertEquals(1, summaryNodes().size)
        assertEquals(1, compose.onAllNodesWithText("Fix these to continue").fetchSemanticsNodes().size)
        // Valid submit: silent, no focus change, no announcement/summary.
        compose.runOnUiThread {
            first.value = "ok"
            second.value = "ok"
        }
        compose.waitForIdle()
        // Focusing the Other button first gives us a stable focus to check against.
        compose.onNodeWithText("Other").performClick()
        compose.waitForIdle()
        val before = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.id }.toSet()
        played.clear()
        compose.runOnUiThread { assertTrue(form.validateAll()) }
        compose.waitForIdle()
        assertTrue("no haptic on a valid submit: $played", played.isEmpty())
        val after = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.id }.toSet()
        assertEquals("focus did not move", before, after)
        assertTrue("no summary after a valid submit", compose.onAllNodesWithText("Fix these to continue").fetchSemanticsNodes().isEmpty())
        assertTrue("no live region announcement after a valid submit", summaryNodes().isEmpty())
    }

    @Test
    fun formLeavingTheScreenDuringTheSubmitFocusRequestDoesNotCrash() {
        var shown by mutableStateOf(true)
        lateinit var form: WeaveFormState
        lateinit var name: WeaveFormFieldState
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            form = rememberWeaveFormState()
            if (shown) {
                name = form.field("name") { if (it.isBlank()) "Enter your name" else null }
                WeaveForm(form) {
                    WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Name", error = name.error)
                }
            }
        }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(2) { Unit }
        compose.runOnIdle { form.validateAll() }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(1) { Unit }
        // The form leaves while the focus request is waiting for the summary's motion frames.
        compose.runOnIdle { shown = false }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(10) { Unit }
        assertTrue("the field is detached", form.fields.isEmpty())
        compose.runOnUiThread { shown = true }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(20) { Unit }
        assertTrue("the field error is shown again", compose.onAllNodesWithText("Enter your name").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun summaryFalseStillFocusesTheFirstError() {
        lateinit var form: WeaveFormState
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            val first = form.field("first") { if (it.isBlank()) "First is required" else null }
            val second = form.field("second") { if (it.isBlank()) "Second is required" else null }
            WeaveForm(form, summary = false) {
                WeaveTextField(first.value, { first.value = it }, Modifier.weaveFormField(first), label = "First", error = first.error)
                WeaveTextField(second.value, { second.value = it }, Modifier.weaveFormField(second), label = "Second", error = second.error)
                WeaveButton("Save", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        val topBefore = editables()[0].fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue("no summary is drawn", compose.onAllNodesWithText("Fix these to continue").fetchSemanticsNodes().isEmpty())
        assertTrue("no live region is added", summaryNodes().isEmpty())
        assertTrue("the first invalid field is focused", isFocused(editableNode(0)))
        assertEquals("no space is left for a hidden summary above the field", topBefore, editables()[0].fetchSemanticsNode().boundsInRoot.top, 1f)
        compose.onNodeWithText("First is required").assertExists()
        compose.assertWeaveA11y()
    }

    // endregion

    // region summary motion, shrinking, clicks and focus

    @Test
    fun summaryShrinksAndClosesWithoutMovingFocusThenReopensOnlyOnTheNextFailedSubmit() {
        lateinit var form: WeaveFormState
        lateinit var first: WeaveFormFieldState
        lateinit var second: WeaveFormFieldState
        lateinit var focusManager: FocusManager
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            focusManager = LocalFocusManager.current
            form = rememberWeaveFormState()
            first = form.field("first") { if (it.length < 3) "First needs 3 letters" else null }
            second = form.field("second") { if (it.length < 3) "Second needs 3 letters" else null }
            WeaveForm(form) {
                WeaveTextField(first.value, { first.value = it }, Modifier.weaveFormField(first), label = "First", error = first.error)
                WeaveTextField(second.value, { second.value = it }, Modifier.weaveFormField(second), label = "Second", error = second.error)
                WeaveButton("Save", { form.validateAll() })
            }
        }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(4) { Unit }
        // Fail a submit: the summary opens with motion.
        compose.runOnUiThread { form.validateAll() }
        val opening = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("opening takes more than four heights: ${opening.distinct().size}", opening.distinct().size > 4)
        assertTrue(opening.last() > 0f)
        val openHeight = opening.last()
        // Focus the second field, then fix the first: only the summary/rows change; focus stays in the field.
        compose.runOnUiThread { second.focusRequester.requestFocus() }
        compose.weaveFrames(4) { Unit }
        assertTrue("the second field is focused", isFocused(editableNode(1)))
        compose.runOnUiThread { first.value = "Aarav" }
        val shrinking = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("the summary shrinks through more than four heights: ${shrinking.distinct().size}", shrinking.distinct().size > 4)
        assertTrue("it got shorter: $openHeight to ${shrinking.last()}", shrinking.last() < openHeight)
        assertTrue("focus did not move while the summary shrank", isFocused(editableNode(1)))
        assertEquals("the summary keeps only the second error row", 1, summaryRowNodes("Second needs 3 letters").size)
        assertTrue("the fixed first error is gone", compose.onAllNodesWithText("First needs 3 letters").fetchSemanticsNodes().isEmpty())
        // Fix the last error while the field is focused: the summary leaves with its last words, taps do nothing.
        compose.runOnUiThread { second.value = "Aarav" }
        val leaving = compose.weaveFrames(8) { summaryHeight() }
        assertTrue("it is leaving", leaving.last() > 0f)
        assertTrue("the old error is still drawn while leaving", compose.onAllNodesWithText("Second needs 3 letters", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("the leaving summary is hidden from accessibility", summaryNodes().firstOrNull()?.config?.contains(SemanticsProperties.HideFromAccessibility) == true)
        assertTrue("focus stays in the field while the summary closes", isFocused(editableNode(1)))
        val center = summaryNodes().first().boundsInRoot.center
        compose.onRoot().performTouchInput { click(center) }
        compose.weaveFrames(4) { Unit }
        assertTrue("focus is still on the second field, not moved by the dead summary", isFocused(editableNode(1)))
        val closed = compose.weaveFrames(60) { summaryHeight() }
        assertEquals("the summary is gone", 0f, closed.last(), 0.5f)
        assertTrue("focus stayed in the field after closing", isFocused(editableNode(1)))
        // A new error shown by editing does not reopen the summary.
        compose.runOnUiThread { second.value = "ab" }
        compose.weaveFrames(6) { Unit }
        assertTrue("the inline error is visible", compose.onAllNodesWithText("Second needs 3 letters").fetchSemanticsNodes().isNotEmpty())
        assertTrue("the summary did not reopen", compose.onAllNodesWithText("Fix these to continue").fetchSemanticsNodes().isEmpty())
        // The next failed submit brings it back.
        compose.runOnUiThread { form.validateAll() }
        val reopened = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("the summary reopened", reopened.last() > 0f)
    }

    @Test
    fun clickingASummaryErrorScrollsToAndFocusesThatField() {
        lateinit var form: WeaveFormState
        lateinit var fields: List<WeaveFormFieldState>
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            fields = (1..6).map { index -> form.field("f$index") { if (it.isBlank()) "Field $index is required" else null } }
            Column(Modifier.fillMaxSize().padding(Weave.space.space3)) {
                Column(Modifier.fillMaxWidth().height(520.dp).verticalScroll(rememberScrollState()).testTag("scroll")) {
                    WeaveForm(form) {
                        for ((index, field) in fields.withIndex()) {
                            WeaveTextField(field.value, { field.value = it }, Modifier.weaveFormField(field), label = "Field ${index + 1}", error = field.error)
                        }
                        WeaveButton("Submit", { form.validateAll() })
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Submit").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(isFocused(editableNode(0)))
        // Click the last error in the summary.
        summaryRow("Field 6 is required").performClick()
        compose.waitForIdle()
        assertTrue("the clicked error's field is focused", isFocused(editableNode(5)))
        val scrollBounds = compose.onNodeWithTag("scroll").fetchSemanticsNode().boundsInRoot
        val label = compose.onNodeWithText("Field 6", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val error = inlineErrorNode("Field 6 is required").boundsInRoot
        assertTrue("the field is visible below the summary", label.top >= scrollBounds.top - 1f && label.bottom <= scrollBounds.bottom + 1f)
        assertTrue("its error is visible", error.top >= scrollBounds.top - 1f && error.bottom <= scrollBounds.bottom + 1f)
    }

    // endregion

    // region motion, reduce motion, i18n, RTL, parent sizes

    @Test
    fun reduceMotionShowsTheSummaryWithoutAnimationFrames() {
        lateinit var form: WeaveFormState
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            val name = form.field("name") { if (it.isBlank()) "Enter your name" else null }
            WeaveForm(form) {
                WeaveTextField(name.value, { name.value = it }, Modifier.weaveFormField(name), label = "Name", error = name.error)
            }
        }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(2) { Unit }
        compose.runOnUiThread { form.validateAll() }
        val heights = compose.weaveFrames(12) { summaryHeight() }
        assertTrue("it is open", heights.first() > 0f)
        assertEquals("size snaps at once, no multi-frame size motion", 1, heights.distinct().size)
        assertTrue(compose.onAllNodesWithText("Enter your name", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun indianPhoneRupeesTamilAndHindiErrorsDisplayAndPassAccessibility() {
        lateinit var form: WeaveFormState
        compose.setWeaveContent(reduceMotion = true) {
            form = rememberWeaveFormState()
            val phone = form.field("phone") {
                val digits = it.filter { ch -> ch.isDigit() }
                if (digits.length != 10) "சரியான 10 இலக்க எண்ணை உள்ளிடவும்" else null
            }
            val amount = form.field("amount") {
                val digits = it.filter { ch -> ch.isDigit() }
                if (digits.isEmpty() || digits.toLongOrNull() == 0L) "राशि शून्य से अधिक होनी चाहिए" else null
            }
            WeaveForm(form) {
                WeaveTextField(phone.value, { phone.value = it }, Modifier.weaveFormField(phone), label = "கைபேசி எண்", error = phone.error)
                WeaveTextField(amount.value, { amount.value = it }, Modifier.weaveFormField(amount), label = "Amount", prefix = "₹", error = amount.error)
                WeaveButton("Save", { form.validateAll() })
            }
        }
        compose.waitForIdle()
        editables()[0].performClick().performTextInput("98765 43210")
        editables()[1].performClick().performTextInput("₹1,250")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(form.validateAll())
        assertTrue(form.errors.isEmpty())
        editables()[0].performClick().performTextReplacement("9876")
        editables()[1].performClick().performTextReplacement("₹0")
        compose.waitForIdle()
        assertEquals("சரியான 10 இலக்க எண்ணை உள்ளிடவும்", form.errors.first { it.first == "phone" }.second)
        assertEquals("राशि शून्य से अधिक होनी चाहिए", form.errors.first { it.first == "amount" }.second)
        compose.onNodeWithText("சரியான 10 இலக்க எண்ணை உள்ளிடவும்").assertExists()
        compose.onNodeWithText("राशि शून्य से अधिक होनी चाहिए").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftFollowsTheReadingOrderAcrossARowAndFitsEverything() {
        lateinit var form: WeaveFormState
        lateinit var first: WeaveFormFieldState
        lateinit var second: WeaveFormFieldState
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                form = rememberWeaveFormState()
                first = form.field("right") { if (it.isBlank()) "الحقل الأول مطلوب" else null }
                second = form.field("left") { if (it.isBlank()) "الحقل الثاني مطلوب" else null }
                WeaveForm(form) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        WeaveTextField(first.value, { first.value = it }, Modifier.weaveFormField(first).weight(1f), label = "الاسم الطويل جداً", error = first.error)
                        WeaveTextField(second.value, { second.value = it }, Modifier.weaveFormField(second).weight(1f), label = "الهاتف", error = second.error)
                    }
                    WeaveButton("إرسال", { form.validateAll() })
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("إرسال").performClick()
        compose.waitForIdle()
        // In RTL the first child of a Row is on the right, and that is the first field in reading order.
        assertEquals(listOf("right", "left"), form.fields.map { it.key })
        assertEquals(listOf("right", "left"), form.errors.map { it.first })
        assertTrue("the right-hand field is focused first", isFocused(editableNode(0)))
        val rightBounds = editableNode(0).boundsInRoot
        val leftBounds = editableNode(1).boundsInRoot
        assertTrue("first field is on the right in RTL: ${rightBounds.left} vs ${leftBounds.left}", rightBounds.left > leftBounds.left)
        compose.assertWeaveA11y()
    }

    @Test
    fun formAndErrorSummaryAnswerParentIntrinsicSizes() {
        val errors = listOf("email" to "Enter your email address")
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                WeaveErrorSummary(errors, {}, Modifier.testTag("plainSummary"))
                Row(Modifier.height(IntrinsicSize.Min).testTag("summaryRow")) {
                    WeaveErrorSummary(errors, {}, Modifier.fillMaxWidth())
                }
                val formA = rememberWeaveFormState()
                val fieldA = formA.field("name") { null }
                val formB = rememberWeaveFormState()
                val fieldB = formB.field("name") { null }
                WeaveForm(formA, Modifier.testTag("plainForm")) {
                    WeaveTextField(fieldA.value, { fieldA.value = it }, Modifier.weaveFormField(fieldA), label = "Name")
                }
                Row(Modifier.height(IntrinsicSize.Min).testTag("formRow")) {
                    WeaveForm(formB, Modifier.fillMaxWidth()) {
                        WeaveTextField(fieldB.value, { fieldB.value = it }, Modifier.weaveFormField(fieldB), label = "Name")
                    }
                }
            }
        }
        compose.waitForIdle()
        for (pair in listOf("plainSummary" to "summaryRow", "plainForm" to "formRow")) {
            val plain = compose.onNodeWithTag(pair.first).fetchSemanticsNode().size.height
            val row = compose.onNodeWithTag(pair.second).fetchSemanticsNode().size.height
            assertTrue("measured ${pair.first}: $plain", plain > 0)
            assertEquals("${pair.first} vs ${pair.second}", plain, row)
        }
    }

    // endregion
}
