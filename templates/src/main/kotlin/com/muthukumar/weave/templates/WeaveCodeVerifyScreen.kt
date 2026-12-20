package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCodeField
import com.muthukumar.weave.components.WeaveCountdownText
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * A one-time code verification screen: a heading, the destination the code was sent to, a [WeaveCodeField], a
 * "Verify" button, a resend countdown and an optional "Wrong address?" link.
 *
 * The screen opens with focus in the code field and the soft keyboard up. When the code becomes full the field's
 * [WeaveCodeField.onComplete] calls [onVerify] once; the "Verify" button is off until the code is full and calls
 * [onVerify] with the code too. While [verifying] is true the field is disabled, the button shows its loading state
 * and neither a second button tap nor a completed code calls [onVerify] again; a new full code after a wrong code
 * calls [onVerify] again without a tap. When [error] arrives (and [verifying] is false) focus returns to the code
 * field so the person can type again. Two quick taps on "Verify" or "Resend code" call [onResend] or [onVerify]
 * once: each locks for the system double-tap time.
 *
 * [destination] is shown whole in a single wrapping sentence ("We sent a 6-digit code to …"); a long address wraps
 * instead of being cut. [resendAvailableAt] in the past shows "Resend code" at once; a future instant shows
 * [WeaveCountdownText]'s countdown. The "Wrong address?" link appears only when [onChangeDestination] is given. A
 * back button appears only when [onBack] is given. The screen has one heading; the destination sentence says what
 * was sent where, and [WeaveCodeField] announces its state and any error.
 *
 * The screen scrolls in a reading-width column centred from Medium width on; the field and the Verify button scroll
 * clear of the keyboard and system bars.
 *
 * @param destination where the code was sent, shown whole and allowed to wrap ("ana@example.in" or "98765 43210").
 * @param code the code, owned by the app.
 * @param onCodeChange called with the cleaned code as the person types, pastes or autofills.
 * @param onVerify called with the full code when the field completes it and when "Verify" is tapped; never called
 *   while [verifying] is true.
 * @param onResend called when "Resend code" is tapped, once per double tap; usually sets a new [resendAvailableAt].
 * @param resendAvailableAt the instant the resend cooldown ends; in the past "Resend code" shows at once.
 * @param modifier applied to the screen.
 * @param length the number of code digits, passed to [WeaveCodeField].
 * @param verifying true while the app is checking the code: the field is disabled, the button loads and no second
 *   call is made.
 * @param error the wrong-code message; passed to [WeaveCodeField] (which shows it and shakes once) and brings focus
 *   back to the field when the app clears [verifying].
 * @param onBack called by the back button; null hides the button.
 * @param onChangeDestination called by "Wrong address?"; null hides the link.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["verification code", "otp", "one time code", "verify", "resend code", "two factor", "sign in"],
)
@Composable
public fun WeaveCodeVerifyScreen(
    destination: String,
    code: String,
    onCodeChange: (String) -> Unit,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    resendAvailableAt: Instant,
    modifier: Modifier = Modifier,
    length: Int = 6,
    verifying: Boolean = false,
    error: String? = null,
    onBack: (() -> Unit)? = null,
    onChangeDestination: (() -> Unit)? = null,
) {
    val space = Weave.space
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val codeFocus = remember { FocusRequester() }
    var verifyLocked by remember { mutableStateOf(false) }
    var resendLocked by remember { mutableStateOf(false) }
    val latestVerifying by rememberUpdatedState(verifying)
    val latestOnVerify by rememberUpdatedState(onVerify)
    val latestOnResend by rememberUpdatedState(onResend)
    val full = code.length >= length

    val verify: (String) -> Unit = { value ->
        if (!latestVerifying && !verifyLocked && value.length >= length) {
            verifyLocked = true
            latestOnVerify(value)
            scope.launch {
                delay(doubleTapTime)
                verifyLocked = false
            }
        }
    }
    val resend: () -> Unit = {
        if (!latestVerifying && !resendLocked) {
            resendLocked = true
            latestOnResend()
            scope.launch {
                delay(doubleTapTime)
                resendLocked = false
            }
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        codeFocus.requestFocus()
        keyboard?.show()
    }
    LaunchedEffect(error, verifying) {
        if (error != null && !verifying) {
            withFrameNanos { }
            codeFocus.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(error) {
        if (error != null) verifyLocked = false
    }
    LaunchedEffect(resendAvailableAt) {
        resendLocked = false
    }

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
            ) {
                WeaveVisible(onBack, Modifier.fillMaxWidth()) { back ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = space.space2),
                    ) {
                        WeaveIconButton(
                            icon = Weave.icons.back,
                            contentDescription = "Back",
                            onClick = back,
                        )
                    }
                }
                WeaveText(
                    text = "Enter the code",
                    modifier = Modifier.weaveHeading(),
                    style = Weave.type.headline,
                )
                WeaveText(
                    text = "We sent a " + length + "-digit code to " + destination + ".",
                    modifier = Modifier.padding(top = space.space2),
                    style = Weave.type.body,
                    color = Weave.colors.textSecondary,
                )
                WeaveCodeField(
                    value = code,
                    onValueChange = onCodeChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = space.space6)
                        .focusRequester(codeFocus)
                        .testTag("code-field"),
                    length = length,
                    onComplete = { verify(it) },
                    error = error,
                    enabled = !verifying,
                )
                WeaveButton(
                    text = "Verify",
                    onClick = { verify(code) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = space.space6),
                    enabled = full,
                    loading = verifying,
                    fullWidth = true,
                    size = WeaveButtonSize.Large,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = space.space4),
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveCountdownText(
                        until = resendAvailableAt,
                        finished = {
                            WeaveButton(
                                text = "Resend code",
                                onClick = resend,
                                kind = WeaveButtonKind.Text,
                                enabled = !verifying,
                            )
                        },
                    )
                }
                WeaveVisible(onChangeDestination, Modifier.fillMaxWidth()) { change ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = space.space2),
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveButton(
                            text = "Wrong address?",
                            onClick = { if (!verifying) change() },
                            kind = WeaveButtonKind.Text,
                            enabled = !verifying,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveCodeVerifyScreenPreview() {
    WeavePreview {
        WeaveCodeVerifyScreen(
            destination = "98765 43210",
            code = "",
            onCodeChange = {},
            onVerify = {},
            onResend = {},
            resendAvailableAt = Instant.EPOCH,
            onChangeDestination = {},
        )
    }
}
