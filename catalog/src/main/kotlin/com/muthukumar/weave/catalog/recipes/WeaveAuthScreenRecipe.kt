package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeavePasswordStrength
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSuccessState
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveEstimateStrength
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.templates.WeaveAuthProvider
import com.muthukumar.weave.templates.WeaveAuthScreen
import com.muthukumar.weave.weaveContentWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The sample account the recipe signs in with; the e-mail is Indian and the password carries Indian words. */
internal const val recipeAuthEmail: String = "ananya@example.in"

/** The sample account's password; anything else shows the wrong-password error. */
internal const val recipeAuthPassword: String = "Saanvi@2580"

private val recipeEmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

private fun recipeEmailError(text: String): String? = when {
    text.isBlank() -> "Enter your email"
    !recipeEmailPattern.matches(text.trim()) -> "Enter a valid email address"
    else -> null
}

private fun recipeSignUpHints(password: String): List<String> = buildList {
    if (password.length < 8) add("8 or more characters")
    if (password.none { it.isDigit() }) add("A number")
    if (password.none { it.isUpperCase() }) add("An uppercase letter")
}

/** A plain coloured dot as the provider's app mark; not a trademark or a logo. */
private class RecipeProviderMarkPainter(private val color: Color) : Painter() {
    override val intrinsicSize: Size = Size(24f, 24f)

    override fun DrawScope.onDraw() {
        drawCircle(color = color)
    }
}

/**
 * Recipe: an authentication flow. Sign in with the sample account [recipeAuthEmail] and [recipeAuthPassword], create
 * an account, or send a password reset link that moves to the ResetSent success state.
 *
 * The fake delay lives in [delayMillis] so tests can shorten it. A wrong password shows the error banner after the
 * delay; the app clears the banner when the person edits or changes mode. Sign-up shows the e-mail field, a new
 * password field and [WeavePasswordStrength]. The e-mail is kept when the mode changes. Autofill is wired through
 * the fields: e-mail as `ContentType.Username`, the current password in SignIn through [WeavePasswordField]'s
 * default password type, and the new password in SignUp with `newPassword = true`. The keyboard's Done action on
 * the last field validates and submits just like the button.
 *
 * The sample copy uses Indian English: the e-mail domain example.in, plans priced in ₹ and the phone number
 * 98765 43210. No provider uses a trademark; the single provider shows a plain app mark painter untinted.
 */
@Composable
internal fun WeaveAuthScreenRecipe(delayMillis: Long = 800L) {
    val form = rememberWeaveFormState()
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf(WeaveAuthMode.SignIn) }
    var emailText by rememberSaveable { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var signedInAs by rememberSaveable { mutableStateOf<String?>(null) }

    val signInEmail = form.field("signin-email") { recipeEmailError(it) }
    val signUpEmail = form.field("signup-email") { recipeEmailError(it) }
    val forgotEmail = form.field("forgot-email") { recipeEmailError(it) }
    val signInPassword = form.field("signin-password") { if (it.isEmpty()) "Enter your password" else null }
    val signUpPassword = form.field("signup-password") { if (it.length < 8) "Use at least 8 characters" else null }

    LaunchedEffect(mode) {
        when (mode) {
            WeaveAuthMode.SignIn -> signInEmail.value = emailText
            WeaveAuthMode.SignUp -> signUpEmail.value = emailText
            WeaveAuthMode.ForgotPassword -> forgotEmail.value = emailText
            WeaveAuthMode.ResetSent -> Unit
        }
    }

    val send: () -> Unit = {
        if (!submitting) {
            val sentMode = mode
            val email = when (sentMode) {
                WeaveAuthMode.SignIn -> signInEmail.value
                WeaveAuthMode.SignUp -> signUpEmail.value
                WeaveAuthMode.ForgotPassword -> forgotEmail.value
                WeaveAuthMode.ResetSent -> ""
            }.trim()
            val password = when (sentMode) {
                WeaveAuthMode.SignIn -> signInPassword.value
                WeaveAuthMode.SignUp -> signUpPassword.value
                else -> ""
            }
            error = null
            submitting = true
            scope.launch {
                try {
                    if (delayMillis > 0L) delay(delayMillis)
                    when (sentMode) {
                        WeaveAuthMode.SignIn -> {
                            if (email.equals(recipeAuthEmail, ignoreCase = true) && password == recipeAuthPassword) {
                                signedInAs = email
                            } else if (email.equals(recipeAuthEmail, ignoreCase = true)) {
                                error = "That password doesn't match. Check it and try again."
                            } else {
                                error = "No account for that email. Check the address or create an account."
                            }
                        }
                        WeaveAuthMode.SignUp -> signedInAs = email
                        WeaveAuthMode.ForgotPassword -> mode = WeaveAuthMode.ResetSent
                        WeaveAuthMode.ResetSent -> Unit
                    }
                } finally {
                    submitting = false
                }
            }
        }
    }

    val account = signedInAs
    if (account != null) {
        WeaveScaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .weaveContentWidth()
                    .padding(horizontal = Weave.space.screenGutter),
                contentAlignment = Alignment.Center,
            ) {
                WeaveSuccessState(
                    title = "Welcome back",
                    modifier = Modifier.fillMaxWidth(),
                    message = "You're signed in as $account.",
                    actionText = "Sign out",
                    onAction = {
                        signedInAs = null
                        error = null
                        emailText = ""
                        mode = WeaveAuthMode.SignIn
                        form.reset()
                    },
                    celebrate = false,
                )
            }
        }
        return
    }

    val markColor = Weave.colors.accent
    val mark = remember(markColor) { RecipeProviderMarkPainter(markColor) }
    val providers = remember(mark) {
        listOf(
            WeaveAuthProvider(key = "app-mark", label = "Continue with work account", icon = mark),
        )
    }

    WeaveAuthScreen(
        mode = mode,
        onModeChange = { next ->
            if (!submitting) {
                error = null
                mode = next
            }
        },
        form = form,
        onSubmit = send,
        submitting = submitting,
        error = error,
        providers = providers,
        onProvider = { provider ->
            if (!submitting) {
                error = null
                if (provider.key == "app-mark") {
                    error = "Work account sign-in is not connected in this recipe."
                }
            }
        },
        brand = {
            WeaveText(
                text = "Saanvi",
                style = Weave.type.title,
                color = Weave.colors.accentText,
            )
        },
        legal = {
            WeaveText(
                text = "By continuing you agree to the Terms and Privacy Policy. Plans from ₹99 a month. Help: 98765 43210.",
                modifier = Modifier.fillMaxWidth(),
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        },
        fields = { shownMode ->
            when (shownMode) {
                WeaveAuthMode.SignIn -> {
                    WeaveTextField(
                        value = signInEmail.value,
                        onValueChange = { signInEmail.value = it; emailText = it; error = null },
                        modifier = Modifier.weaveFormField(signInEmail).testTag("auth-email"),
                        label = "Email",
                        placeholder = "you@example.in",
                        contentType = ContentType.Username,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        error = signInEmail.error,
                    )
                    WeavePasswordField(
                        value = signInPassword.value,
                        onValueChange = { signInPassword.value = it; error = null },
                        modifier = Modifier.weaveFormField(signInPassword).testTag("auth-password"),
                        label = "Password",
                        error = signInPassword.error,
                        newPassword = false,
                        keyboardActions = KeyboardActions(onDone = { if (!submitting && form.validateAll()) send() }),
                    )
                }
                WeaveAuthMode.SignUp -> {
                    WeaveTextField(
                        value = signUpEmail.value,
                        onValueChange = { signUpEmail.value = it; emailText = it; error = null },
                        modifier = Modifier.weaveFormField(signUpEmail).testTag("auth-email"),
                        label = "Email",
                        placeholder = "you@example.in",
                        contentType = ContentType.Username,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        error = signUpEmail.error,
                    )
                    WeavePasswordField(
                        value = signUpPassword.value,
                        onValueChange = { signUpPassword.value = it; error = null },
                        modifier = Modifier.weaveFormField(signUpPassword).testTag("auth-password"),
                        label = "New password",
                        placeholder = "At least 8 characters",
                        error = signUpPassword.error,
                        newPassword = true,
                        keyboardActions = KeyboardActions(onDone = { if (!submitting && form.validateAll()) send() }),
                    )
                    WeavePasswordStrength(
                        strength = weaveEstimateStrength(signUpPassword.value),
                        hints = recipeSignUpHints(signUpPassword.value),
                    )
                }
                WeaveAuthMode.ForgotPassword -> {
                    WeaveTextField(
                        value = forgotEmail.value,
                        onValueChange = { forgotEmail.value = it; emailText = it; error = null },
                        modifier = Modifier.weaveFormField(forgotEmail).testTag("auth-email"),
                        label = "Email",
                        placeholder = "you@example.in",
                        contentType = ContentType.Username,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (!submitting && form.validateAll()) send() }),
                        error = forgotEmail.error,
                    )
                }
                WeaveAuthMode.ResetSent -> Unit
            }
        },
    )
}
