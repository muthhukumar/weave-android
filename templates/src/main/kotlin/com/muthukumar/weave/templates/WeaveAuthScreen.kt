package com.muthukumar.weave.templates

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveForm
import com.muthukumar.weave.components.WeaveFormState
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSuccessState
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The four steps of an authentication flow. */
public enum class WeaveAuthMode {
    /** Email and current password, with the mode links "Forgot password?" and "Create an account". */
    SignIn,

    /** Email and a new password, with the mode link "Sign in instead". */
    SignUp,

    /** Email only, with the mode link "Back to sign in". */
    ForgotPassword,

    /** The confirmation after [ForgotPassword]: a success state with a "Back to sign in" action. */
    ResetSent,
}

/**
 * One way to continue without a password, such as "Continue with work email".
 *
 * @param key a stable key for the provider, used to keep its button identity across recompositions.
 * @param label the button's words, for example "Continue with work email".
 * @param icon the app's own painter drawn untinted before the label; null draws no icon. Keep trademarks and logos
 *   in the app, not in the template.
 */
@Immutable
public data class WeaveAuthProvider(
    val key: Any,
    val label: String,
    val icon: Painter? = null,
)

/**
 * A sign-in, sign-up, forgot-password or reset-sent screen: an optional brand slot, a title for the mode, an error
 * banner, the app's fields inside a [WeaveForm], a primary submit button, optional provider buttons, the mode links
 * and an optional legal slot.
 *
 * The template puts finished parts together and adds no look of its own. It never owns a field: build the fields
 * in [fields] for the [WeaveAuthMode] it is given, register each with [WeaveFormState.field] and wire it with
 * `Modifier.weaveFormField(field)`. The recipe shows autofill: pass `ContentType.Username` for the e-mail field,
 * a [WeavePasswordField] with `newPassword = false` for the current password in [WeaveAuthMode.SignIn] and
 * `newPassword = true` for the new password in [WeaveAuthMode.SignUp]. On [WeaveAuthMode.SignUp] it also shows
 * [WeavePasswordStrength].
 *
 * **Submitting.** The button first runs [WeaveFormState.validateAll] and only calls [onSubmit] when the form is
 * valid; a failed submit opens the form's error summary and focuses the first wrong field without calling
 * [onSubmit]. Two quick taps call [onSubmit] once: a second tap within the system double-tap time does
 * nothing, nor does a tap while [submitting]. While [submitting] is true the button shows its loading state, the fields cannot
 * be focused or tapped but stay on screen with their text, and the mode links and provider buttons are disabled.
 * The text the app sets meanwhile stays as the app set it.
 *
 * **Changing mode.** The fields of the new mode come with [com.muthukumar.weave.WeaveMotion.fadeThrough]; the outgoing
 * mode leaves first. The app keeps the e-mail; the template never carries field text between modes, and a field that
 * has left the screen is forgotten by [WeaveFormState], so it no longer blocks the next submit and its old error
 * does not stand in the new mode. System Back is handled only in [WeaveAuthMode.ForgotPassword] and
 * [WeaveAuthMode.ResetSent], where it goes to [WeaveAuthMode.SignIn]; [WeaveAuthMode.SignIn] and
 * [WeaveAuthMode.SignUp] leave Back to the app.
 *
 * **Reset sent.** [WeaveAuthMode.ResetSent] shows [WeaveSuccessState] with the resolved title, a confirmation line
 * and a "Back to sign in" action, without fields, providers or legal text. It does not offer an "Open email app"
 * action because the template has no callback for one.
 *
 * **Error.** [error] is a danger [WeaveBanner] above the fields. It opens and closes with motion and its message is a
 * polite live region, so a screen reader announces it once; the page scrolls to it when it is out of sight. The app clears it; the template never hides or clears it
 * on its own. No provider buttons are shown in [WeaveAuthMode.ForgotPassword] or [WeaveAuthMode.ResetSent].
 *
 * The whole screen scrolls in a reading-width column centred from Medium width on; the focused field and the submit
 * button scroll clear of the keyboard and system bars.
 *
 * @param mode which step of the flow is showing.
 * @param onModeChange called when the person picks a mode link or Back leaves ForgotPassword or ResetSent; pass the
 *   new mode to this template.
 * @param form the form state from [rememberWeaveFormState]; the fields are built in [fields].
 * @param onSubmit called by the submit button after [form] validated, once; usually starts the work and sets
 *   [submitting] true. Never called while [submitting] is true or for [WeaveAuthMode.ResetSent].
 * @param modifier applied to the screen.
 * @param title the heading for this mode, or null for the default ("Welcome back", "Create your account",
 *   "Reset password", "Check your email").
 * @param brand an optional brand mark or wordmark shown above the mode's content.
 * @param submitting true while the app is submitting: the button loads, the fields and links cannot be used and
 *   their text stays.
 * @param error a server or flow error shown as a banner above the fields; null hides the banner.
 * @param providers the password-free alternatives shown in SignIn and SignUp, in order.
 * @param onProvider called with the chosen provider when its button is tapped; disabled while [submitting].
 * @param fields the fields for the current mode, in screen order, built with [WeaveForm]'s rules.
 * @param legal optional fine print shown under the mode links in the form modes; null hides it.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["sign in", "sign up", "login", "register", "forgot password", "reset password", "authentication", "account"],
)
@Composable
public fun WeaveAuthScreen(
    mode: WeaveAuthMode,
    onModeChange: (WeaveAuthMode) -> Unit,
    form: WeaveFormState,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    brand: (@Composable () -> Unit)? = null,
    submitting: Boolean = false,
    error: String? = null,
    providers: List<WeaveAuthProvider> = emptyList(),
    onProvider: (WeaveAuthProvider) -> Unit = {},
    fields: @Composable ColumnScope.(WeaveAuthMode) -> Unit,
    legal: (@Composable () -> Unit)? = null,
) {
    val motion = Weave.motion
    val space = Weave.space
    val scope = rememberCoroutineScope()
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val focusManager = LocalFocusManager.current
    val latestSubmitting by rememberUpdatedState(submitting)
    val latestOnSubmit by rememberUpdatedState(onSubmit)
    var submitLocked by remember { mutableStateOf(false) }
    var fieldFocused by remember { mutableStateOf(false) }

    val submit: () -> Unit = {
        if (!latestSubmitting && !submitLocked && form.validateAll()) {
            submitLocked = true
            latestOnSubmit()
            scope.launch {
                delay(doubleTapTime)
                submitLocked = false
            }
        }
    }
    LaunchedEffect(submitting) {
        if (submitting) focusManager.clearFocus(force = true)
    }
    LaunchedEffect(submitting, fieldFocused) {
        if (submitting && fieldFocused) focusManager.clearFocus(force = true)
    }
    LaunchedEffect(mode) {
        submitLocked = false
    }
    val canGoBack = !submitting && (mode == WeaveAuthMode.ForgotPassword || mode == WeaveAuthMode.ResetSent)
    BackHandler(enabled = canGoBack) { onModeChange(WeaveAuthMode.SignIn) }

    // Each mode keeps the title it was shown with, so a page that fades out doesn't take the next page's words.
    val titles = remember { mutableMapOf<WeaveAuthMode, String>() }
    titles[mode] = title ?: defaultAuthTitle(mode)

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .weaveContentWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = space.screenGutter, vertical = space.sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (brand != null) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = space.space6),
                        contentAlignment = Alignment.Center,
                    ) { brand() }
                }
                AnimatedContent(
                    targetState = mode,
                    modifier = Modifier.fillMaxWidth(),
                    transitionSpec = { motion.fadeThrough() },
                    label = "weave-auth-mode",
                ) { shown ->
                    Box(Modifier.fillMaxWidth().weaveHidden(shown != mode)) {
                        AuthModeContent(
                            mode = shown,
                            title = titles[shown] ?: defaultAuthTitle(shown),
                            form = form,
                            submitting = submitting,
                            error = error,
                            providers = providers,
                            onProvider = onProvider,
                            onModeChange = onModeChange,
                            onFieldFocusChanged = { fieldFocused = it },
                            onSubmit = submit,
                            fields = fields,
                            legal = legal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModeContent(
    mode: WeaveAuthMode,
    title: String,
    form: WeaveFormState,
    submitting: Boolean,
    error: String?,
    providers: List<WeaveAuthProvider>,
    onProvider: (WeaveAuthProvider) -> Unit,
    onModeChange: (WeaveAuthMode) -> Unit,
    onFieldFocusChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    fields: @Composable ColumnScope.(WeaveAuthMode) -> Unit,
    legal: (@Composable () -> Unit)?,
) {
    val space = Weave.space
    if (mode == WeaveAuthMode.ResetSent) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WeaveSuccessState(
                title = title,
                modifier = Modifier.fillMaxWidth(),
                message = "We sent a password reset link to your email. Open it to choose a new password.",
                actionText = "Back to sign in",
                onAction = { if (!submitting) onModeChange(WeaveAuthMode.SignIn) },
                celebrate = false,
            )
        }
        return
    }
    val message = error?.takeIf { it.isNotBlank() }
    val banner = remember { BringIntoViewRequester() }
    // The button is under the fields: in a low window or with large text the banner opens above what is on screen.
    LaunchedEffect(message) { if (message != null) banner.bringIntoView() }
    Column(Modifier.fillMaxWidth()) {
        WeaveText(
            text = title,
            modifier = Modifier.weaveHeading(),
            style = Weave.type.headline,
        )
        WeaveVisible(
            value = message,
            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(banner),
        ) { message ->
            WeaveBanner(
                message = message,
                modifier = Modifier.padding(top = space.space4),
                tone = WeaveTone.Danger,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = space.space6),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weaveHidden(submitting)
                    .focusGroup()
                    .focusProperties { onEnter = { if (submitting) cancelFocusChange() } }
                    .onFocusChanged { onFieldFocusChanged(it.hasFocus) },
            ) {
                WeaveForm(form, Modifier.fillMaxWidth()) { fields(mode) }
            }
            if (submitting) {
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
            }
        }
        WeaveButton(
            text = authSubmitLabel(mode),
            onClick = onSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = space.space4),
            kind = WeaveButtonKind.Primary,
            loading = submitting,
            fullWidth = true,
        )
        if (mode == WeaveAuthMode.SignIn || mode == WeaveAuthMode.SignUp) {
            WeaveVisible(
                value = providers.takeIf { it.isNotEmpty() },
                modifier = Modifier.fillMaxWidth(),
            ) { list ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = space.space4),
                    verticalArrangement = Arrangement.spacedBy(space.space2),
                ) {
                    for (provider in list) {
                        key(provider.key) {
                            ProviderButton(
                                provider = provider,
                                enabled = !submitting,
                                onClick = { if (!submitting) onProvider(provider) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = space.space2),
            horizontalArrangement = Arrangement.spacedBy(space.space2, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(space.space1),
        ) {
            when (mode) {
                WeaveAuthMode.SignIn -> {
                    WeaveButton(
                        text = "Forgot password?",
                        onClick = { if (!submitting) onModeChange(WeaveAuthMode.ForgotPassword) },
                        kind = WeaveButtonKind.Text,
                        enabled = !submitting,
                    )
                    WeaveButton(
                        text = "Create an account",
                        onClick = { if (!submitting) onModeChange(WeaveAuthMode.SignUp) },
                        kind = WeaveButtonKind.Text,
                        enabled = !submitting,
                    )
                }
                WeaveAuthMode.SignUp -> WeaveButton(
                    text = "Sign in instead",
                    onClick = { if (!submitting) onModeChange(WeaveAuthMode.SignIn) },
                    kind = WeaveButtonKind.Text,
                    enabled = !submitting,
                )
                WeaveAuthMode.ForgotPassword -> WeaveButton(
                    text = "Back to sign in",
                    onClick = { if (!submitting) onModeChange(WeaveAuthMode.SignIn) },
                    kind = WeaveButtonKind.Text,
                    enabled = !submitting,
                )
                WeaveAuthMode.ResetSent -> Unit
            }
        }
        if (legal != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = space.space4),
            ) { legal() }
        }
    }
}

/** A [WeaveButton] look with a provider painter: outlined, full width, the painter untinted before the label. */
@Composable
private fun ProviderButton(
    provider: WeaveAuthProvider,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Weave.colors
    val space = Weave.space
    WeaveSurface(
        action = WeaveAction.Click({ if (enabled) onClick() }),
        indication = WeaveIndication.PressScale,
        modifier = modifier
            .fillMaxWidth()
            .sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin),
        enabled = enabled,
        shape = Weave.shapes.button,
        ground = Color.Transparent,
        contentColor = if (enabled) c.text else c.textDisabled,
        border = c.border,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = space.space5, vertical = space.space2),
            horizontalArrangement = Arrangement.spacedBy(space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            provider.icon?.let { painter ->
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.size(Weave.size.iconSm),
                )
            }
            WeaveText(
                text = provider.label,
                style = Weave.type.label,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun defaultAuthTitle(mode: WeaveAuthMode): String = when (mode) {
    WeaveAuthMode.SignIn -> "Welcome back"
    WeaveAuthMode.SignUp -> "Create your account"
    WeaveAuthMode.ForgotPassword -> "Reset password"
    WeaveAuthMode.ResetSent -> "Check your email"
}

private fun authSubmitLabel(mode: WeaveAuthMode): String = when (mode) {
    WeaveAuthMode.SignIn -> "Sign in"
    WeaveAuthMode.SignUp -> "Create account"
    WeaveAuthMode.ForgotPassword -> "Send reset link"
    WeaveAuthMode.ResetSent -> ""
}

@Preview
@Composable
private fun WeaveAuthScreenPreview() {
    WeavePreview {
        val form = rememberWeaveFormState()
        val email = form.field("preview-email") { if (it.isBlank()) "Enter your email" else null }
        val password = form.field("preview-password") { if (it.isEmpty()) "Enter your password" else null }
        WeaveAuthScreen(
            mode = WeaveAuthMode.SignIn,
            onModeChange = {},
            form = form,
            onSubmit = {},
            fields = {
                WeaveTextField(
                    email.value,
                    { email.value = it },
                    Modifier.weaveFormField(email),
                    label = "Email",
                    contentType = ContentType.Username,
                    error = email.error,
                )
                WeavePasswordField(
                    password.value,
                    { password.value = it },
                    Modifier.weaveFormField(password),
                    error = password.error,
                )
            },
        )
    }
}
