package com.muthukumar.weave.components

import android.content.Context
import android.content.ContextWrapper
import android.text.InputType
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeavePasswordField: the masked/plain switch, its semantics, copy, focus, lifecycle and rotation. */
@RunWith(RobolectricTestRunner::class)
class WeavePasswordFieldTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null
    private var clipboard: ClipboardManager? = null

    private fun setField(content: @Composable () -> Unit) {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            clipboard = LocalClipboardManager.current
            content()
        }
    }

    private val editable = androidx.compose.ui.test.SemanticsMatcher("has editable text") {
        it.config.contains(SemanticsProperties.EditableText)
    }

    private fun fieldNode() = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()

    private fun fieldConfig() = fieldNode().config

    private fun nodeInfo(): AccessibilityNodeInfo {
        val node = fieldNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
    }

    private fun select(range: TextRange) {
        val node = fieldNode()
        compose.runOnUiThread { node.config[SemanticsActions.SetSelection].action!!(range.start, range.end, false) }
        compose.waitForIdle()
    }

    @Test
    fun passwordIsMaskedAndNeverInSemanticsWhileHidden() {
        setField { WeavePasswordField("hunter2", {}) }
        compose.waitForIdle()
        val info = nodeInfo()
        assertFalse("the plain password is nowhere on the node", info.text.toString().contains("hunter2"))
        assertTrue("the masked text is present", info.text.isNotEmpty())
        assertTrue("the platform is told it is a password", info.isPassword)
        assertEquals("Password", info.hintText.toString())
        assertNull(info.contentDescription)
        compose.assertWeaveA11y()
    }

    @Test
    fun hiddenPasswordCannotBeCopied() {
        setField { WeavePasswordField("hunter2", {}) }
        compose.waitForIdle()
        val clip = requireNotNull(clipboard)
        compose.runOnUiThread { clip.setText(AnnotatedString("before")) }
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performClick()
        select(TextRange(0, 7))
        assertEquals(TextRange(0, 7), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertFalse("a hidden password offers no copy action", fieldConfig().contains(SemanticsActions.CopyText))
        assertFalse("a hidden password offers no cut action", fieldConfig().contains(SemanticsActions.CutText))
        assertEquals("the clipboard is untouched", "before", clip.getText()?.text)
        assertFalse(fieldNode().config[SemanticsProperties.EditableText].text.contains("hunter2"))
    }

    @Test
    fun showAndHideKeepsTextCursorSelectionFocusAndHeight() {
        var value by mutableStateOf("hunter2")
        setField { WeavePasswordField(value, { value = it }, helper = "At least 8 characters") }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performClick()
        select(TextRange(1, 4))
        val hiddenHeight = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height.value
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertExists()
        assertEquals("the text is unchanged", "hunter2", value)
        assertEquals("the selection is unchanged", TextRange(1, 4), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertTrue("the field keeps focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertEquals("the field is the same height", hiddenHeight, compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height.value, 1f)
        assertEquals("the plain text is shown", "hunter2", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).assertExists()
        assertEquals("hunter2", value)
        assertEquals(TextRange(1, 4), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertTrue(fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertEquals(hiddenHeight, compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height.value, 1f)
        assertFalse("the plain password is masked again", fieldConfig()[SemanticsProperties.EditableText].text.contains("hunter2"))
        assertTrue("hidden again, the password node is back", nodeInfo().isPassword)
        compose.assertWeaveA11y()
    }

    @Test
    fun keyboardStaysThePasswordTypeInBothStates() {
        setField { WeavePasswordField("hunter2", {}) }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performClick()
        fun variation(): Int {
            val attrs = EditorInfo()
            val connection = compose.runOnUiThread { view?.onCreateInputConnection(attrs) }
            assertNotNull("the field has an input connection", connection)
            return attrs.inputType and InputType.TYPE_MASK_VARIATION
        }
        assertEquals("hidden password keyboard type", InputType.TYPE_TEXT_VARIATION_PASSWORD, variation())
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals("shown password keyboard type stays password", InputType.TYPE_TEXT_VARIATION_PASSWORD, variation())
    }

    private class TestLifecycleOwner : LifecycleOwner {
        val registry: LifecycleRegistry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private class TestLifecycleContext(base: Context, private val owner: LifecycleOwner) : ContextWrapper(base), LifecycleOwner {
        override val lifecycle: Lifecycle get() = owner.lifecycle
    }

    @Test
    fun backgroundMasksAnOpenPassword() {
        var owner: TestLifecycleOwner? = null
        compose.setWeaveContent(reduceMotion = true) {
            val base = LocalContext.current
            val testOwner = remember { TestLifecycleOwner() }
            owner = testOwner
            view = LocalView.current
            CompositionLocalProvider(LocalContext provides TestLifecycleContext(base, testOwner)) {
                WeavePasswordField("hunter2", {})
            }
        }
        compose.waitForIdle()
        val registry = requireNotNull(owner).registry
        compose.runOnUiThread {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertExists()
        compose.runOnUiThread { registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertDoesNotExist()
        assertFalse(nodeInfo().text.toString().contains("hunter2"))
        compose.assertWeaveA11y()
    }

    @Test
    fun rotationDoesNotKeepAnOpenPassword() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeavePasswordField("hunter2", {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertDoesNotExist()
        assertFalse(nodeInfo().text.toString().contains("hunter2"))
    }

    @Test
    fun leavingTheScreenMasksAnOpenPassword() {
        var onScreen by mutableStateOf(true)
        var value by mutableStateOf("hunter2")
        setField {
            if (onScreen) {
                WeavePasswordField(value, { value = it })
            } else {
                WeaveText("Elsewhere")
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertExists()
        onScreen = false
        compose.waitForIdle()
        compose.onNodeWithText("Elsewhere", useUnmergedTree = true).assertExists()
        onScreen = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertDoesNotExist()
        assertEquals("the text is kept by the caller", "hunter2", value)
        assertTrue(nodeInfo().isPassword)
        assertFalse(nodeInfo().text.toString().contains("hunter2"))
        compose.assertWeaveA11y()
    }

    @Test
    fun shownPasswordFieldSnapshot() {
        var variant by mutableStateOf(weaveVariants(TestThemes.all).first())
        setField {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, variant.fontScale)) {
                WeaveTheme(variant.theme, mode = variant.mode, reduceMotion = true) {
                    key(variant) {
                        Box(
                            Modifier.testTag(PASSWORD_STATE_TAG).background(Weave.colors.background).padding(Weave.space.space4),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                                WeavePasswordField("hunter2", {}, label = "Password", helper = "At least 8 characters")
                                WeavePasswordField("correct horse", {}, label = "Passphrase", error = "Too easy to guess")
                            }
                        }
                    }
                }
            }
        }
        for (next in weaveVariants(TestThemes.all)) {
            variant = next
            compose.waitForIdle()
            repeat(2) {
                compose.onAllNodesWithContentDescription("Show password", useUnmergedTree = true)[0].performClick()
                compose.waitForIdle()
            }
            compose.onNodeWithTag(PASSWORD_STATE_TAG).captureRoboImage(
                "src/test/snapshots/WeavePasswordField/shown_${next.id}.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

    @Test
    fun eyeButtonSaysWhatItWillDoIs48AndIsDisabledWithTheField() {
        var enabled by mutableStateOf(true)
        setField { WeavePasswordField("hunter2", {}, enabled = enabled) }
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag(PASSWORD_EYE_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("48dp", 48f, bounds.width.value, 1f)
        assertEquals("48dp", 48f, bounds.height.value, 1f)
        enabled = false
        compose.waitForIdle()
        compose.onNodeWithTag(PASSWORD_EYE_TAG, useUnmergedTree = true).assertIsNotEnabled()
        assertFalse(nodeInfo().isEnabled)
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show password", useUnmergedTree = true).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun contentTypeIsPasswordOrNewPassword() {
        var newPassword by mutableStateOf(false)
        setField { WeavePasswordField("hunter2", {}, newPassword = newPassword) }
        compose.waitForIdle()
        assertEquals(ContentType.Password, fieldConfig().getOrNull(SemanticsProperties.ContentType))
        newPassword = true
        compose.waitForIdle()
        assertEquals(ContentType.NewPassword, fieldConfig().getOrNull(SemanticsProperties.ContentType))
    }

    @Test
    fun editingWorksThroughARealInputConnectionWhileHidden() {
        var value by mutableStateOf("")
        setField { WeavePasswordField(value, { value = it }, placeholder = "Password") }
        compose.onNode(hasSetTextAction(), useUnmergedTree = true).performClick()
        compose.waitForIdle()
        val connection = compose.runOnUiThread { requireNotNull(view?.onCreateInputConnection(EditorInfo())) }
        compose.runOnUiThread { connection.commitText("hunter2", 1) }
        compose.waitForIdle()
        assertEquals("hunter2", value)
        assertFalse(nodeInfo().text.toString().contains("hunter2"))
    }

    @Test
    fun passwordField() = compose.weaveSnapshot("WeavePasswordField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeavePasswordField("hunter2", {}, label = "Password", helper = "At least 8 characters")
            WeavePasswordField("", {}, label = "New password", placeholder = "Create a password", helper = "Use 8 or more characters", newPassword = true)
        }
    }

    @Test
    fun states() = compose.weaveStateSnapshot("WeavePasswordField", "states") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeavePasswordField("abc", {}, label = "Password", error = "That password is too short")
            WeavePasswordField("hunter2", {}, label = "Old password", enabled = false)
            WeavePasswordField("", {}, label = "New password", placeholder = "Create a password", newPassword = true)
        }
    }

    @Test
    fun focus() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        var seen by mutableStateOf(InputMode.Touch)
        val requester = FocusRequester()
        compose.setContent {
            val inputMode = LocalInputModeManager.current
            val now = inputMode.inputMode
            LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
            SideEffect { seen = now }
            // Without this the cursor shows or not by how many themes came before.
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                WeaveTheme(theme, mode = mode, reduceMotion = true) {
                    Box(
                        Modifier.testTag(PASSWORD_STATE_TAG).background(Weave.colors.background).padding(Weave.space.space4),
                    ) {
                        WeavePasswordField("hunter2", {}, Modifier.focusRequester(requester), label = "Password")
                    }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            compose.runOnIdle { requester.requestFocus() }
            compose.waitForIdle()
            assertEquals("keyboard input mode", InputMode.Keyboard, seen)
            assertTrue(
                "the password field is focused",
                compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true,
            )
            compose.onNodeWithTag(PASSWORD_STATE_TAG).captureRoboImage(
                "src/test/snapshots/WeavePasswordField/focus_${t.name}_${m.key}_keyboard.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

}

/** The tag of the box whose password pictures are captured. */
private const val PASSWORD_STATE_TAG = "weave-password-state"
