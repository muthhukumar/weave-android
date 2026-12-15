package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.muthukumar.weave.components.WeaveFormState
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.testing.weaveProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Faults found in the review of W4-04. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormScreenReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var form: WeaveFormState
    private var visible by mutableStateOf(true)
    private var saving by mutableStateOf(false)

    private fun show(more: @Composable ColumnScope.() -> Unit = {}) = compose.setWeaveContent(reduceMotion = true) {
        form = rememberWeaveFormState()
        WeaveFormScreen(visible, "New task", form, onSave = { saving = true }, onDismiss = { visible = false }, saving = saving) {
            val title = form.field("title") { null }
            WeaveTextField(title.value, { title.value = it }, Modifier.weaveFormField(title), label = "Title")
            more()
        }
    }

    /** The app saves, and when the answer comes it tidies the text: that text is the app's, not an edit to undo. */
    @Test
    fun textTheAppSetsWhileSavingStays() {
        show()
        compose.runOnIdle { form.field("title") { null }.value = " milk " }
        compose.runOnIdle { saving = true }
        compose.waitForIdle()
        compose.runOnIdle { form.field("title") { null }.value = "milk" }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals("milk", form.field("title") { null }.value) }
    }

    @Test
    fun aResetWhileSavingStaysAReset() {
        show()
        compose.runOnIdle { form.field("title") { null }.value = "milk" }
        compose.runOnIdle { saving = true }
        compose.waitForIdle()
        compose.runOnIdle { form.reset() }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals("", form.field("title") { null }.value) }
    }

    /** TalkBack taps by action, past anything that only swallows touches. */
    @Test
    fun whileSavingTalkBackIsNotOfferedTheFields() {
        show { WeaveSwitch(true, {}, label = "Remind me") }
        compose.waitForIdle()
        fun offered() = compose.weaveProbe().lines().filter { "Android:" in it && "NOT OFFERED" !in it && ("Remind me" in it || "toggle=" in it || "Title" in it) }
        assertTrue("offered before", offered().isNotEmpty())
        compose.runOnIdle { saving = true }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), offered())
        compose.runOnIdle { saving = false }
        compose.waitForIdle()
        assertTrue("and again afterwards", offered().isNotEmpty())
    }
}
