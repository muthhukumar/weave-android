package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The boxed field of a form: its look, its trailing slot and its placeholder. */
@RunWith(RobolectricTestRunner::class)
class WeaveTextFieldTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fields() = compose.weaveSnapshot("WeaveTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short")
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters")
            WeaveSearchField("milk", {})
            WeaveSearchField(onClick = {}, placeholder = "Search tasks")
            WeaveTextField("hunter2", {}, label = "Password", visualTransformation = PasswordVisualTransformation(), leadingIcon = Weave.icons.lock, trailing = {
                WeaveIconButton(Weave.icons.visible, "Show password", {}, ground = false)
            })
            WeaveTextField("72", {}, label = "Weight", trailing = { WeaveText("kg") })
        }
    }
    /** A trailing button brings its whole touch target, and the field is no taller for it. */
    @Test
    fun aTrailingButtonDoesNotGrowTheField() {
        var taps = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveTextField("a", {}, Modifier.testTag("plain"))
                    WeaveTextField("b", {}, Modifier.testTag("trailing"), trailing = { WeaveIconButton(Weave.icons.close, "Clear", { taps++ }, ground = false) })
                }
            }
        }
        assertEquals(compose.onNodeWithTag("plain").getBoundsInRoot().height, compose.onNodeWithTag("trailing").getBoundsInRoot().height)
        compose.onNodeWithContentDescription("Clear").performClick()
        assertEquals(1, taps)
    }
    @Test
    fun placeholderLeavesTheMomentTextArrives() {
        var text by mutableStateOf("")
        compose.setContent { NorthstarTheme { WeaveTextField(text, { text = it }, placeholder = "What needs doing?") } }
        compose.onNodeWithText("What needs doing?").assertExists()
        compose.mainClock.autoAdvance = false
        text = "a"
        Snapshot.sendApplyNotifications()
        // Not one frame of fade: the placeholder is gone in the frame the first character lands.
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("What needs doing?").assertDoesNotExist()
    }
}
