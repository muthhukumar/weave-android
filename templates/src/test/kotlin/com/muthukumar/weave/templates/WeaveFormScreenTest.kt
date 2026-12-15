package com.muthukumar.weave.templates

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveFieldState
import com.muthukumar.weave.components.WeaveFormState
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** WeaveFormScreen: pictures, save and close guards, saving, discard dialog, saved state, focus, sizes and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val discardPane = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Discard changes?")
    private val focused = SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)
    private val formPane = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "New expense")

    private fun editableIn(tag: String) = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    private fun dialogWindowCount(): Int = compose.onAllNodes(isDialog(), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun latestDialog(): ComponentDialog =
        ShadowDialog.getShownDialogs().lastOrNull { it.isShowing } as? ComponentDialog
            ?: ShadowDialog.getLatestDialog() as ComponentDialog

    private fun pressBack() {
        compose.runOnUiThread { latestDialog().onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun dialogTitleCount(title: String): Int =
        compose.onAllNodes(
            SemanticsMatcher("dialog pane") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size

    private fun nodeInfo(view: View, node: SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    private fun composeViewIn(view: View): View? {
        if (view.accessibilityNodeProvider != null) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                composeViewIn(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun dialogComposeView(): View = requireNotNull(composeViewIn(latestDialog().window!!.decorView)) { "no ComposeView in the dialog" }

    @Composable
    private fun ExpenseForm(
        form: WeaveFormState,
        title: WeaveFieldState,
        amount: WeaveFieldState,
        notes: WeaveFieldState,
        tall: Boolean = false,
    ) {
        WeaveTextField(
            title.value,
            { title.value = it },
            Modifier.weaveFormField(title).testTag("expense-title"),
            label = "Title",
            placeholder = "What was it for?",
            error = title.error,
        )
        WeaveTextField(
            amount.value,
            { amount.value = it },
            Modifier.weaveFormField(amount).testTag("expense-amount"),
            label = "Amount",
            placeholder = "1,240",
            prefix = "₹",
            error = amount.error,
        )
        WeaveTextField(
            notes.value,
            { notes.value = it },
            Modifier.weaveFormField(notes).testTag("expense-notes"),
            label = "Notes",
            placeholder = "Optional",
            singleLine = false,
            minLines = if (tall) 1 else 3,
            error = notes.error,
        )
        if (tall) {
            for (index in 1..10) {
                WeaveTextField(
                    "",
                    {},
                    Modifier.fillMaxWidth().testTag("extra-$index"),
                    label = "Extra field $index",
                    helper = "Filler to make the form taller than the window",
                )
            }
        }
    }

    @Composable
    private fun FormVisual(
        visible: Boolean = true,
        saving: Boolean = false,
        dirty: Boolean = false,
        validate: Boolean = false,
        prefilled: Boolean = false,
        titleText: String = "",
        saveText: String = "Save",
        discardTitle: String = "Discard changes?",
        tall: Boolean = false,
        onSave: () -> Unit = {},
        onDismiss: () -> Unit = {},
        openDiscardOnBack: Boolean = false,
    ) {
        val form = rememberWeaveFormState()
        val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
        val amount = form.field("amount") { if (it.filter { ch -> ch.isDigit() }.isEmpty()) "Enter the amount in rupees" else null }
        val notes = form.field("notes") { null }
        val fontScale = LocalDensity.current.fontScale
        val schemeKey = com.muthukumar.weave.Weave.colors.background
        LaunchedEffect(fontScale, schemeKey) {
            if (prefilled) {
                title.value = titleText.ifBlank { "Diwali sweets" }
                amount.value = "1,240"
                notes.value = "Paid ₹1,240 on 98765 43210 — sweets and savouries"
            }
            if (validate) {
                withFrameNanos { }
                while (form.fields.isEmpty()) withFrameNanos { }
                withFrameNanos { }
                form.validateAll()
            }
        }
        if (openDiscardOnBack) {
            LaunchedEffect(Unit) {
                repeat(4) { withFrameNanos { } }
                (ShadowDialog.getLatestDialog() as? ComponentDialog)?.onBackPressedDispatcher?.onBackPressed()
            }
        }
        WeaveFormScreen(
            visible = visible,
            title = "New expense",
            form = form,
            onSave = onSave,
            onDismiss = onDismiss,
            saveText = saveText,
            saving = saving,
            dirty = dirty,
            discardTitle = discardTitle,
        ) {
            ExpenseForm(form, title, amount, notes, tall)
        }
    }

    // region snapshots

    @Test
    fun normalSnapshot() = compose.weaveWindowSnapshot("WeaveFormScreen", weaveVariants(TestThemes.all), window = formPane) {
        FormVisual(prefilled = true, dirty = true)
    }

    @Test
    fun errorsSnapshot() = compose.weaveWindowSnapshot("WeaveFormScreen_errors", weaveVariants(TestThemes.all), window = formPane) {
        FormVisual(validate = true)
    }

    @Test
    fun savingSnapshot() = compose.weaveWindowSnapshot("WeaveFormScreen_saving", weaveVariants(TestThemes.all), window = formPane) {
        FormVisual(prefilled = true, saving = true, dirty = true)
    }

    @Test
    fun dialogSnapshot() = compose.weaveWindowSnapshot("WeaveFormScreen_dialog", weaveVariants(TestThemes.all), window = discardPane) {
        FormVisual(prefilled = true, dirty = true, openDiscardOnBack = true)
    }

    @Test
    fun sizesSnapshot() = compose.weaveWindowSnapshot(
        "WeaveFormScreen_sizes",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
        window = formPane,
    ) {
        FormVisual(prefilled = true, dirty = true)
    }

    @Config(qualifiers = "w320dp-h608dp-mdpi")
    @Test
    fun narrowSnapshot() = compose.weaveWindowSnapshot(
        "WeaveFormScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
        window = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Create a new expense for the office"),
    ) {
        val form = rememberWeaveFormState()
        val title = form.field("title") { null }
        LaunchedEffect(Unit) { title.value = "Sweets" }
        WeaveFormScreen(
            visible = true,
            title = "Create a new expense for the office",
            form = form,
            onSave = {},
            onDismiss = {},
            saveText = "Save",
        ) {
            WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
        }
    }

    // endregion

    // region opening, closing and saving

    @Test
    fun visibleFalseFromTheStartComposesNothingAndTakesNoFocus() {
        var composed = 0
        compose.setWeaveContent(reduceMotion = true) {
            val form = rememberWeaveFormState()
            val title = form.field("title") { null }
            WeaveFormScreen(visible = false, title = "Hidden form", form = form, onSave = {}, onDismiss = {}) {
                composed++
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("hidden-title"), label = "Title")
            }
        }
        compose.waitForIdle()
        assertEquals("nothing in the form is composed", 0, composed)
        assertEquals("no dialog window", 0, compose.onAllNodes(isDialog()).fetchSemanticsNodes().size)
        assertEquals("nothing takes focus", 0, compose.onAllNodes(focused, useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun saveValidatesFirstAndCallsOnSaveOnlyWhenValid() {
        var saves = 0
        compose.setWeaveContent(reduceMotion = true) {
            val form = rememberWeaveFormState()
            val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
            val amount = form.field("amount") { if (it.filter { ch -> ch.isDigit() }.isEmpty()) "Enter the amount in rupees" else null }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = { saves++ }, onDismiss = {}) {
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title", error = title.error)
                WeaveTextField(amount.value, { amount.value = it }, Modifier.weaveFormField(amount).testTag("amount"), label = "Amount", error = amount.error)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertEquals("invalid: onSave is not called", 0, saves)
        compose.onNodeWithText("Fix these to continue").assertExists()
        assertTrue(compose.onAllNodesWithText("Give the expense a name").fetchSemanticsNodes().size >= 2)
        assertTrue(compose.onAllNodesWithText("Enter the amount in rupees").fetchSemanticsNodes().size >= 2)
        editableIn("title").performTextInput("Diwali sweets")
        editableIn("amount").performTextInput("1240")
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertDoesNotExist()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertEquals("valid: onSave is called once", 1, saves)

    }

    @Test
    fun twoQuickTapsOnSaveCallOnceEvenWhenSavingArrivesAfter200Ms() {
        compose.mainClock.autoAdvance = false
        var saves = 0
        var requests by mutableStateOf(0)
        var saving by mutableStateOf(false)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { null }
                LaunchedEffect(requests) {
                    if (requests == 0) return@LaunchedEffect
                    delay(200)
                    saving = true
                }
                WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = { saves++; requests++ }, onDismiss = {}, saving = saving) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
                }
            }
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Save").performClick()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps call onSave once", 1, saves)
        compose.mainClock.advanceTimeBy(250)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("saving arrived late", saving)
        assertEquals(1, saves)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun saveWorksAgainAfterAFailedSaveAndWhenTheCallerNeverSetsSaving() {
        compose.mainClock.autoAdvance = false
        var saves = 0
        var requests by mutableStateOf(0)
        var saving by mutableStateOf(false)
        var failNext by mutableStateOf(false)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { null }
                LaunchedEffect(requests) {
                    if (requests == 0 || !failNext) return@LaunchedEffect
                    delay(120)
                    saving = true
                    delay(120)
                    saving = false
                }
                WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = { saves++; requests++ }, onDismiss = {}, saving = saving) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
                }
            }
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        failNext = true
        compose.onNodeWithText("Save").performClick()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1, saves)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertFalse("the failed save ended", saving)
        failNext = false
        compose.onNodeWithText("Save").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("Save works again after a failed save", 2, saves)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Save").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps still act once", 3, saves)
        compose.mainClock.advanceTimeBy(400)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Save").performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("Save works again when saving is never set", 4, saves)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun saveButtonSaysLoadingAndSavingIsAnnouncedOnce() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            val form = rememberWeaveFormState()
            val title = form.field("title") { null }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = {}, onDismiss = {}, saving = true, dirty = true) {
                view = LocalView.current
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title")
            }
        }
        compose.waitForIdle()
        val live = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("one live region while saving", 1, live.size)
        assertEquals(LiveRegionMode.Polite, live.single().config[SemanticsProperties.LiveRegion])
        assertEquals(1, compose.onAllNodesWithContentDescription("Saving", useUnmergedTree = true).fetchSemanticsNodes().size)
        val saveNode = compose.onNode(hasClickAction() and hasText("Save")).fetchSemanticsNode()
        assertEquals("the Save button is loading", "Loading", nodeInfo(view!!, saveNode).stateDescription?.toString())
        assertFalse("the loading button is disabled", nodeInfo(view!!, saveNode).isEnabled)
        val closeInfo = nodeInfo(view!!, compose.onNodeWithContentDescription("Close").fetchSemanticsNode())
        assertTrue("the close button is still there and clickable", closeInfo.isClickable)
        assertTrue("the close button is enabled", closeInfo.isEnabled)
        compose.assertWeaveA11y()
    }

    @Test
    fun savingBlocksCloseBackFieldsAndEditingButKeepsTextAndFocusLeaves() {
        var view: View? = null
        var dismissed = 0
        var saves = 0
        var titleField: WeaveFieldState? = null
        var saving by mutableStateOf(false)
        var dirty by mutableStateOf(true)
        compose.setWeaveContent(reduceMotion = true) {
            val inputMode = LocalInputModeManager.current
            LaunchedEffect(Unit) { inputMode.requestInputMode(InputMode.Keyboard) }
            val form = rememberWeaveFormState()
            val title = form.field("title") { null }
            titleField = title
            LaunchedEffect(Unit) { title.value = "Diwali sweets" }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = { saves++ }, onDismiss = { dismissed++ }, saving = saving, dirty = dirty) {
                view = LocalView.current
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title")
            }
        }
        compose.waitForIdle()
        editableIn("title").requestFocus()
        compose.waitForIdle()
        assertTrue("the field starts focused", editableIn("title").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        compose.runOnIdle { saving = true }
        compose.waitForIdle()
        assertFalse("saving takes focus away", editableIn("title").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        compose.onNode(hasClickAction() and hasText("Save")).performClick()
        compose.waitForIdle()
        assertEquals("Save does not call onSave while saving", 0, saves)
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        assertEquals("X does not close while saving", 0, dismissed)
        assertEquals("no discard dialog while saving", 0, dialogTitleCount("Discard changes?"))
        pressBack()
        assertEquals("Back does not close while saving", 0, dismissed)
        assertEquals(0, dialogTitleCount("Discard changes?"))
        compose.runOnIdle { dirty = false }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        assertEquals("X does not close a clean form while saving", 0, dismissed)
        pressBack()
        assertEquals("Back does not close a clean form while saving", 0, dismissed)
        compose.runOnIdle { dirty = true }
        compose.waitForIdle()
        compose.runOnIdle { titleField!!.focusRequester.requestFocus() }
        compose.waitForIdle()
        assertFalse("focus cannot stay in the field while saving", editableIn("title").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        // A test's text input goes past focus, touch and TalkBack; WeaveFormScreenReviewTest asks what Android offers.
        assertEquals("the text stays", "Diwali sweets", titleField!!.value)
        assertTrue(compose.onAllNodesWithText("Diwali sweets", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        compose.runOnIdle { saving = false }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        assertEquals("after saving, closing asks before discarding", 1, dialogTitleCount("Discard changes?"))
    }

    @Test
    fun dirtyFalseClosesImmediatelyWithXAndBackOnce() {
        compose.mainClock.autoAdvance = false
        var dismissed = 0
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { null }
                WeaveFormScreen(
                    visible = true,
                    title = "New expense",
                    form = form,
                    onSave = {},
                    onDismiss = { dismissed++ },
                    dirty = false,
                ) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val close = compose.onNodeWithContentDescription("Close")
        close.performClick()
        close.performClick()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps on X call onDismiss once", 1, dismissed)
        // After the double-tap lock a refused close can be tried again.
        compose.mainClock.advanceTimeBy(400)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        close.performClick()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a later tap closes again", 2, dismissed)
        compose.mainClock.advanceTimeBy(400)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnUiThread { latestDialog().onBackPressedDispatcher.onBackPressed() }
        compose.runOnUiThread { latestDialog().onBackPressedDispatcher.onBackPressed() }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick Backs call onDismiss once", 3, dismissed)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun dirtyTrueAsksBeforeDiscardingAndCancelReturnsToTheFormWithFocusAndText() {
        var dismissed = 0
        compose.setWeaveContent(reduceMotion = true) {
            val inputMode = LocalInputModeManager.current
            LaunchedEffect(Unit) { inputMode.requestInputMode(InputMode.Keyboard) }
            val form = rememberWeaveFormState()
            val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
            val amount = form.field("amount") { null }
            LaunchedEffect(Unit) {
                title.value = "Diwali sweets"
                amount.value = "1,240"
            }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = {}, onDismiss = { dismissed++ }, dirty = true) {
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title", error = title.error)
                WeaveTextField(amount.value, { amount.value = it }, Modifier.weaveFormField(amount).testTag("amount"), label = "Amount", error = amount.error)
            }
        }
        compose.waitForIdle()
        editableIn("amount").requestFocus()
        compose.waitForIdle()
        assertTrue(editableIn("amount").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNodeWithText("Cancel").assertExists()
        compose.onNodeWithText("Discard").assertExists()
        assertEquals("nothing is dismissed yet", 0, dismissed)
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Discard changes?").assertDoesNotExist()
        assertEquals(0, dismissed)
        assertEquals("the text stayed", "1,240", editableIn("amount").fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text)
        assertTrue("focus returned to the same field", editableIn("amount").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        val discard = compose.onNodeWithText("Discard")
        discard.performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("Discard calls onDismiss once", 1, dismissed)
        compose.assertWeaveA11y()
    }

    @Test
    fun backInsideTheDialogClosesOnlyTheDialog() {
        var dismissed = 0
        compose.setWeaveContent(reduceMotion = true) {
            val form = rememberWeaveFormState()
            val title = form.field("title") { null }
            LaunchedEffect(Unit) { title.value = "Diwali sweets" }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = {}, onDismiss = { dismissed++ }, dirty = true) {
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
            }
        }
        compose.waitForIdle()
        pressBack()
        compose.onNodeWithText("Discard changes?").assertExists()
        pressBack()
        compose.onNodeWithText("Discard changes?").assertDoesNotExist()
        compose.onNodeWithText("New expense").assertExists()
        assertEquals("Back in the dialog never dismisses the form", 0, dismissed)
        pressBack()
        compose.onNodeWithText("Discard changes?").assertExists()
        assertEquals(0, dismissed)
    }

    @Test
    fun dirtyFalseSavingTrueAndVisibleFalseWhileDialogOpenLeaveCalmlyAndCallNothingTwice() {
        var dismissed = 0
        var dirty by mutableStateOf(true)
        var saving by mutableStateOf(false)
        var visible by mutableStateOf(true)
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = false) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { null }
                LaunchedEffect(Unit) { title.value = "Diwali sweets" }
                WeaveFormScreen(visible = visible, title = "New expense", form = form, onSave = {}, onDismiss = { dismissed++ }, saving = saving, dirty = dirty) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2_000)
        fun openDialog() {
            compose.mainClock.autoAdvance = true
            compose.onNodeWithContentDescription("Close").performClick()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(2_000)
            assertEquals(2, dialogWindowCount())
            compose.mainClock.autoAdvance = false
        }
        openDialog()
        compose.runOnIdle { dirty = false }
        val leaving = compose.weaveFrames(40) { dialogWindowCount() }
        assertTrue("the dialog stays on screen for frames while leaving: " + leaving.take(10), leaving.take(10).count { it == 2 } >= 2)
        assertEquals("it leaves", 1, leaving.last())
        assertEquals(0, dismissed)
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { dirty = true }
        compose.waitForIdle()
        assertEquals("no dialog came back by itself", 1, dialogWindowCount())
        openDialog()
        compose.runOnIdle { saving = true }
        val leavingForSaving = compose.weaveFrames(40) { dialogWindowCount() }
        assertTrue("dialog leaves calmly for saving", leavingForSaving.take(10).count { it == 2 } >= 2)
        assertEquals(1, leavingForSaving.last())
        assertEquals(0, dismissed)
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { saving = false }
        compose.waitForIdle()
        openDialog()
        compose.runOnIdle { visible = false }
        val leavingForVisible = compose.weaveFrames(60) { dialogWindowCount() }
        assertTrue("dialog leaves calmly when the sheet closes", leavingForVisible.take(10).count { it == 2 } >= 1)
        assertEquals(0, leavingForVisible.last())
        assertEquals("closing was the caller's, not a second callback", 0, dismissed)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun closingKeepsTheContentAsItWasAndTheSheetPlaysItsExit() {
        compose.mainClock.autoAdvance = false
        var visible by mutableStateOf(true)
        var titleField: WeaveFieldState? = null
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = false) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
                titleField = title
                LaunchedEffect(Unit) { title.value = "Diwali sweets" }
                WeaveFormScreen(visible = visible, title = "New expense", form = form, onSave = {}, onDismiss = { visible = false }, dirty = false) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title", error = title.error)
                }
            }
        }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { visible = false }
        val present = compose.weaveFrames(40) {
            Triple(
                compose.onAllNodesWithText("Diwali sweets", useUnmergedTree = true).fetchSemanticsNodes().size,
                titleField!!.value,
                titleField!!.error,
            )
        }
        assertTrue("the content stays for frames while the sheet closes", present.take(8).count { it.first > 0 } >= 2)
        assertTrue("the text never resets while closing", present.all { it.second == "Diwali sweets" })
        assertTrue("no error appears while closing", present.all { it.third == null })
        assertEquals("the sheet is gone at the end", 0, present.last().first)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun rotationTwiceRestoresTextHiddenFieldsAndTheOpenDialog() {
        val restoration = StateRestorationTester(compose)
        var showExtra by mutableStateOf(true)
        var titleField: WeaveFieldState? = null
        var extraField: WeaveFieldState? = null
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                var visible by rememberSaveable { mutableStateOf(true) }
                var dirty by rememberSaveable { mutableStateOf(true) }
                val form = rememberWeaveFormState()
                val title = form.field("title") { null }
                val extra = form.field("extra") { null }
                titleField = title
                extraField = extra
                LaunchedEffect(Unit) { title.value = "Diwali sweets" }
                WeaveFormScreen(
                    visible = visible,
                    title = "New expense",
                    form = form,
                    onSave = {},
                    onDismiss = { visible = false },
                    dirty = dirty,
                ) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title")
                    if (showExtra) {
                        WeaveTextField(extra.value, { extra.value = it }, Modifier.weaveFormField(extra).testTag("extra"), label = "Extra")
                    }
                }
            }
        }
        compose.waitForIdle()
        editableIn("extra").performTextInput("98765 43210")
        compose.waitForIdle()
        compose.runOnIdle { showExtra = false }
        compose.waitForIdle()
        compose.onNodeWithTag("extra").assertDoesNotExist()
        pressBack()
        compose.onNodeWithText("Discard changes?").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("title survives the first restore", "Diwali sweets", titleField!!.value)
        assertEquals("the dialog is still open after the first restore", 1, dialogTitleCount("Discard changes?"))
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("title survives the second restore", "Diwali sweets", titleField!!.value)
        assertEquals("the dialog is still open after the second restore", 1, dialogTitleCount("Discard changes?"))
        compose.runOnIdle { showExtra = true }
        compose.waitForIdle()
        assertEquals("the hidden field's text is still there", "98765 43210", extraField!!.value)
        assertEquals("98765 43210", editableIn("extra").fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text)
        compose.runOnIdle { showExtra = false }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.runOnIdle { showExtra = true }
        compose.waitForIdle()
        assertEquals("a hidden field saved again survives a third restore", "98765 43210", extraField!!.value)
        compose.assertWeaveA11y()
    }

    // endregion

    // region sizes, errors in view and a11y

    @Config(qualifiers = "w320dp-h608dp-mdpi")
    @Test
    fun titleAndSaveStayWholeAt200PercentOn320dpInEveryTheme() {
        var theme by mutableStateOf(TestThemes.all.first())
        var titleLayout: TextLayoutResult? = null
        var saveLayout: TextLayoutResult? = null
        compose.setContent {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    val form = rememberWeaveFormState()
                    val title = form.field("title") { null }
                    WeaveFormScreen(
                        visible = true,
                        title = "Create a new expense for the office",
                        form = form,
                        onSave = {},
                        onDismiss = {},
                        saveText = "Save",
                    ) {
                        WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
                    }
                }
            }
        }
        for (t in TestThemes.all) {
            theme = t
            compose.waitForIdle()
            val titleNode = compose.onNode(hasText("Create a new expense for the office"), useUnmergedTree = true).fetchSemanticsNode()
            val saveNode = compose.onNode(hasText("Save"), useUnmergedTree = true).fetchSemanticsNode()
            val titleResults = mutableListOf<TextLayoutResult>()
            titleNode.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(titleResults)
            val saveResults = mutableListOf<TextLayoutResult>()
            saveNode.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(saveResults)
            titleLayout = titleResults.firstOrNull()
            saveLayout = saveResults.firstOrNull()
            assertEquals("theme " + t.name + ": the title is one line", 1, titleLayout!!.lineCount)
            assertNotNull("theme " + t.name + ": Save has a layout", saveLayout)
            assertEquals("theme " + t.name + ": Save is one line", 1, saveLayout!!.lineCount)
            assertFalse("theme " + t.name + ": Save is never cut with dots", saveLayout.isLineEllipsized(0))
            val titleBounds = titleNode.boundsInRoot
            val saveBounds = saveNode.boundsInRoot
            assertTrue("theme " + t.name + ": title has width", titleBounds.width > 0f)
            assertTrue("theme " + t.name + ": Save has width", saveBounds.width > 0f)
            assertFalse("theme " + t.name + ": title and Save do not overlap", titleBounds.overlaps(saveBounds))
            compose.assertWeaveA11y()
        }
    }

    @Config(qualifiers = "w891dp-h411dp-mdpi")
    @Test
    fun landscapePhoneWithKeyboardShowsTheFirstErrorFullyUnderTheSummaryAboveTheKeyboard() {
        var titleField: WeaveFieldState? = null
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
                val amount = form.field("amount") { null }
                val notes = form.field("notes") { null }
                titleField = title
                WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = {}, onDismiss = {}) {
                    WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title).testTag("title"), label = "Title", error = title.error)
                    WeaveTextField(amount.value, { amount.value = it }, Modifier.weaveFormField(amount).testTag("amount"), label = "Amount", error = amount.error)
                    WeaveTextField(notes.value, { notes.value = it }, Modifier.weaveFormField(notes).testTag("notes"), label = "Notes", singleLine = false, minLines = 1, error = notes.error)
                    for (index in 1..10) {
                        val field = form.field("extra$index") { null }
                        WeaveTextField(field.value, { field.value = it }, Modifier.weaveFormField(field).testTag("extra$index"), label = "Extra field $index")
                    }
                }
            }
        }
        compose.waitForIdle()
        val dialog = latestDialog()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 180))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(dialog.window!!.decorView, insets)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(titleField!!.touched)
        compose.onNodeWithText("Fix these to continue").assertExists()
        val summary = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val fieldBounds = compose.onNodeWithTag("title").fetchSemanticsNode().boundsInRoot
        val keyboardTop = dialog.window!!.decorView.height - 180f
        val scrolls = compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes()
        assertTrue("the summary is fully on screen: $summary top $keyboardTop", summary.top >= 0f && summary.bottom <= keyboardTop + 2f)
        assertTrue("the first field is fully below the summary: ${fieldBounds.top}..${fieldBounds.bottom} vs ${summary.bottom}", fieldBounds.top >= summary.bottom - 1f)
        assertTrue("the first field and its error are above the keyboard: ${fieldBounds.bottom} vs $keyboardTop", fieldBounds.bottom <= keyboardTop + 2f)
        assertTrue("a tall form scrolls", scrolls.isNotEmpty())
        compose.assertWeaveA11y()
    }

    @Test
    fun allStatesPassAccessibilityAndAndroidSaysThemOnce() {
        var view: View? = null
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val form = rememberWeaveFormState()
            val title = form.field("title") { if (it.isBlank()) "Give the expense a name" else null }
            val amount = form.field("amount") { null }
            LaunchedEffect(Unit) {
                title.value = "Diwali sweets"
                amount.value = "1,240"
            }
            WeaveFormScreen(visible = true, title = "New expense", form = form, onSave = {}, onDismiss = {}, dirty = true) {
                view = LocalView.current
                density = LocalDensity.current.density
                WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title", error = title.error)
                WeaveTextField(amount.value, { amount.value = it }, Modifier.weaveFormField(amount), label = "Amount", error = amount.error)
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val paneTitles = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("one pane title", 1, paneTitles.size)
        assertEquals("New expense", paneTitles.single().config[SemanticsProperties.PaneTitle])
        val heading = compose.onNode(hasText("New expense") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading), useUnmergedTree = true)
            .fetchSemanticsNode()
        assertEquals("the sheet title is a heading once", "New expense", nodeInfo(view!!, heading).text?.toString())
        val closeNode = compose.onNodeWithContentDescription("Close").fetchSemanticsNode()
        val closeInfo = nodeInfo(view!!, closeNode)
        assertTrue("Close is clickable and enabled", closeInfo.isClickable && closeInfo.isEnabled)
        val saveNode = compose.onNode(hasClickAction() and hasText("Save")).fetchSemanticsNode()
        val saveInfo = nodeInfo(view!!, saveNode)
        assertTrue("Save is clickable and enabled", saveInfo.isClickable && saveInfo.isEnabled)
        val closeBounds = closeNode.boundsInRoot
        val saveBounds = saveNode.boundsInRoot
        assertTrue("Close has a 48dp target: " + closeBounds, closeBounds.width >= 48f * density - 1f && closeBounds.height >= 48f * density - 1f)
        assertTrue("Save has a 48dp target: " + saveBounds, saveBounds.width >= 48f * density - 1f && saveBounds.height >= 48f * density - 1f)
        assertFalse("Close and Save targets do not overlap", closeBounds.overlaps(saveBounds))
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val discardView = dialogComposeView()
        val discardHeading = compose.onNode(hasText("Discard changes?") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading), useUnmergedTree = true)
            .fetchSemanticsNode()
        assertEquals("Discard changes?", nodeInfo(discardView, discardHeading).text?.toString())
        val discardButton = compose.onNode(hasText("Discard") and hasClickAction()).fetchSemanticsNode()
        assertTrue("Discard is clickable", nodeInfo(discardView, discardButton).isClickable)
    }


    // endregion
}