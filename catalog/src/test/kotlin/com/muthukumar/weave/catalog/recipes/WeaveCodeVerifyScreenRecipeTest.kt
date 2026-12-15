package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The code verification recipe: 123456 is right, a wrong code returns focus, resend and links work. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeVerifyScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private val field get() = compose.onNode(hasSetTextAction(), useUnmergedTree = true)

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveCodeVerifyScreenRecipe(delayMillis = 0L) }

    @Test
    fun theRightCode123456VerifiesAndShowsSuccess() {
        compose.setWeaveContent(reduceMotion = true) { WeaveCodeVerifyScreenRecipe(delayMillis = 0L) }
        compose.waitForIdle()
        compose.onNodeWithText("Resend code").assertExists()
        field.performTextInput("123456")
        compose.waitForIdle()
        compose.onNodeWithText("Number verified").assertExists()
        compose.onNodeWithText(recipeCodeDestination + " is confirmed.").assertExists()
        compose.onNodeWithText("Start over").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Enter the code").assertExists()
    }

    @Test
    fun aWrongCodeShowsTheErrorAndANewFullCodeVerifiesWithoutATap() {
        compose.setWeaveContent(reduceMotion = true) { WeaveCodeVerifyScreenRecipe(delayMillis = 0L) }
        compose.waitForIdle()
        field.performTextInput("111111")
        compose.waitForIdle()
        compose.onNodeWithText("That code doesn't match. Check the six digits and try again.").assertExists()
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        assertEquals("the app clears the wrong code", "", field.fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.EditableText)?.text)
        field.performTextInput("123456")
        compose.waitForIdle()
        compose.onNodeWithText("Number verified").assertExists()
    }

    @Test
    fun resendStartsANewCountdownAndCallbacksFire() {
        var backs = 0
        var changes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveCodeVerifyScreenRecipe(delayMillis = 0L, onBack = { backs++ }, onChangeDestination = { changes++ })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Resend code").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Resend code").assertDoesNotExist()
        compose.onNode(androidx.compose.ui.test.hasText("Resend in", substring = true), useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Wrong address?").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
        assertEquals(1, changes)
        compose.assertWeaveA11y()
    }
}
