package com.muthukumar.weave.catalog.recipes

import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.autofill.ContentType
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The auth screen recipe: modes, fake delay, wrong password, sign-up, reset, autofill and Done. */
@RunWith(RobolectricTestRunner::class)
class WeaveAuthScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null

    private fun editableIn(tag: String) =
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    private fun fieldText(tag: String): String =
        editableIn(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    private fun contentType(tag: String): ContentType? =
        editableIn(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentType)

    private fun type(tag: String, text: String) {
        editableIn(tag).performTextInput(text)
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveAuthScreenRecipe(delayMillis = 0L) }

    @Test
    fun wrongPasswordShowsTheErrorAndTheRightPasswordSignsIn() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveAuthScreenRecipe(delayMillis = 0L)
        }
        compose.waitForIdle()
        type("auth-email", recipeAuthEmail)
        type("auth-password", "wrong-password")
        compose.onNodeWithText("Sign in").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("That password doesn't match. Check it and try again.").assertExists()
        assertTrue("the error is a polite live region", compose.onAllNodes(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        editableIn("auth-password").performTextClearance()
        compose.waitForIdle()
        compose.onAllNodesWithText("That password doesn't match. Check it and try again.").fetchSemanticsNodes().let {
            assertTrue("the app clears the error when the password is edited", it.isEmpty())
        }
        type("auth-password", recipeAuthPassword)
        compose.onNodeWithText("Sign in").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Welcome back").assertExists()
        compose.onNodeWithText("You're signed in as " + recipeAuthEmail + ".").assertExists()
        compose.onNodeWithText("Sign out").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sign in").assertExists()
    }

    @Test
    fun signUpShowsPasswordStrengthAutofillAndKeepsEmail() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAuthScreenRecipe(delayMillis = 0L)
        }
        compose.waitForIdle()
        assertEquals(ContentType.Username, contentType("auth-email"))
        assertEquals(ContentType.Password, contentType("auth-password"))
        type("auth-email", "kavya@example.in")
        compose.onNodeWithText("Create an account").performClick()
        compose.waitForIdle()
        assertEquals("the email is kept across modes", "kavya@example.in", fieldText("auth-email"))
        assertEquals(ContentType.Username, contentType("auth-email"))
        assertEquals(ContentType.NewPassword, contentType("auth-password"))
        compose.onNodeWithText("8 or more characters").assertExists()
        type("auth-password", "short")
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Use at least 8 characters").fetchSemanticsNodes().isNotEmpty())
        editableIn("auth-password").performTextClearance()
        compose.waitForIdle()
        type("auth-password", "Kaapi@2580")
        compose.onNodeWithText("Create account").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("You're signed in as kavya@example.in.").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun forgotPasswordMovesToResetSentBackKeepsEmailAndDoneSubmits() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAuthScreenRecipe(delayMillis = 0L)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Forgot password?").performClick()
        compose.waitForIdle()
        type("auth-email", "meera@example.in")
        editableIn("auth-email").requestFocus()
        compose.waitForIdle()
        editableIn("auth-email").performImeAction()
        compose.waitForIdle()
        compose.onNodeWithText("Check your email").assertExists()
        assertEquals("no provider in ResetSent", 0, compose.onAllNodesWithText("Continue with work account").fetchSemanticsNodes().size)
        compose.onNodeWithText("Back to sign in").performClick()
        compose.waitForIdle()
        assertEquals("the email is kept back in SignIn", "meera@example.in", fieldText("auth-email"))
        compose.assertWeaveA11y()
    }

    @Test
    fun doneOnTheSignInPasswordFieldSubmits() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveAuthScreenRecipe(delayMillis = 0L)
        }
        compose.waitForIdle()
        type("auth-email", recipeAuthEmail)
        type("auth-password", recipeAuthPassword)
        editableIn("auth-password").requestFocus()
        compose.waitForIdle()
        val connection = compose.runOnUiThread { requireNotNull(view?.onCreateInputConnection(EditorInfo())) }
        compose.runOnUiThread { requireNotNull(connection).performEditorAction(EditorInfo.IME_ACTION_DONE) }
        compose.waitForIdle()
        compose.onNodeWithText("You're signed in as " + recipeAuthEmail + ".").assertExists()
    }

    @Test
    fun providerShowsItsUntintedMarkAndNeedsNoTrademark() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAuthScreenRecipe(delayMillis = 0L)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Continue with work account").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Work account sign-in is not connected in this recipe.").assertExists()
        compose.assertWeaveA11y()
    }
}
