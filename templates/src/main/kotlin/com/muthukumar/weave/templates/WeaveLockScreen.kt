package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveHeightClass
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveKeypad
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeavePinDots
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A lock screen: a centred title and subtitle (or error), PIN dots and [WeaveKeypad] with an optional biometric key,
 * or a passphrase [WeavePasswordField] with an "Unlock" button, plus an optional "Forgot?" link.
 *
 * **PIN.** The app owns the PIN: the template only receives [entered] and forwards digits and deletes through
 * [onDigit] and [onBackspace]. Once [entered] reaches [pinLength] the keypad takes no more digits (they are ignored),
 * while delete still works; a digit is never stored or changed by the template. [error] turns the dots to danger and
 * shakes them once through [WeavePinDots]; to show the same error twice the app clears [error] between the two.
 * [subtitle] and [error] share one slot under the title, so the dots and keypad do not move when an error of one
 * line appears or leaves; a longer one wraps and is never cut. A screen reader says the error when it arrives. The biometric key appears only when [onBiometric] is given and is named "Unlock with
 * biometrics"; the template never calls [onBiometric] itself, so the app starts its BiometricPrompt when it chooses.
 *
 * **Passphrase.** With [passphrase] true the screen shows [WeavePasswordField] (label "Passphrase") with [error]
 * under the field, an "Unlock" button that is off while [passphraseValue] is empty, and the keyboard's Done action
 * submits through [onSubmitPassphrase]. Two quick taps on Unlock or repeats of Done call [onSubmitPassphrase] once
 * until the system double-tap time passes or [error] arrives. The passphrase is never stored in saved state, never
 * logged and never put in semantics text by the template; [WeavePasswordField] masks it and keeps it out of
 * accessibility while hidden.
 *
 * **Windows and layout.** On an ordinary window the content is a scrolling reading-width column centred from Medium
 * width on, with the title, status line and controls centred horizontally. On a low window (Compact height, such as
 * a phone in landscape) in PIN mode the title, dots and links sit beside the keypad; keys are never smaller than the
 * 48 dp touch target and nothing is clipped at 200% text. In a right-to-left layout the keypad keeps its left-to-right
 * digit order. "Forgot?" appears only when [onForgot] is given.
 *
 * @param title the lock screen's title, its one heading.
 * @param modifier applied to the screen.
 * @param pinLength the number of PIN digits.
 * @param entered how many PIN digits the app has accepted; clamped by [WeavePinDots].
 * @param onDigit called with a pressed digit while [entered] is below [pinLength]; ignored once the PIN is full.
 * @param onBackspace called by the delete key, also when the PIN is full.
 * @param onBiometric called by the biometric key; null hides the key. The template never calls it on its own.
 * @param biometricIcon the icon on the biometric key, from `Weave.icons`.
 * @param error the wrong-PIN or wrong-passphrase message; null for no error.
 * @param subtitle a hint under the title in PIN mode, sharing its line with [error].
 * @param onForgot called by "Forgot?"; null hides the link.
 * @param passphrase true shows the passphrase field and Unlock button instead of dots and keypad.
 * @param passphraseValue the passphrase text, owned by the app; never saved or logged by the template.
 * @param onPassphraseChange called with the new passphrase text.
 * @param onSubmitPassphrase called by "Unlock" and the keyboard's Done action when the passphrase is not empty.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["lock screen", "pin", "passcode", "biometric", "fingerprint", "passphrase", "unlock", "app lock"],
)
@Composable
public fun WeaveLockScreen(
    title: String,
    modifier: Modifier = Modifier,
    pinLength: Int = 6,
    entered: Int = 0,
    onDigit: (Char) -> Unit = {},
    onBackspace: () -> Unit = {},
    onBiometric: (() -> Unit)? = null,
    biometricIcon: ImageVector = Weave.icons.fingerprint,
    error: String? = null,
    subtitle: String? = null,
    onForgot: (() -> Unit)? = null,
    passphrase: Boolean = false,
    passphraseValue: String = "",
    onPassphraseChange: (String) -> Unit = {},
    onSubmitPassphrase: () -> Unit = {},
) {
    val space = Weave.space
    val scope = rememberCoroutineScope()
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var passphraseLocked by remember { mutableStateOf(false) }
    val latestPassphrase by rememberUpdatedState(passphraseValue)
    val latestOnSubmit by rememberUpdatedState(onSubmitPassphrase)
    val activeError = error?.takeIf { it.isNotBlank() }
    val submitPassphrase: () -> Unit = {
        if (!passphraseLocked && latestPassphrase.isNotEmpty()) {
            passphraseLocked = true
            latestOnSubmit()
            scope.launch {
                delay(doubleTapTime)
                passphraseLocked = false
            }
        }
    }
    LaunchedEffect(activeError) {
        if (activeError != null) passphraseLocked = false
    }
    val compact = Weave.window.height == WeaveHeightClass.Compact

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (!passphrase && compact) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .weaveContentWidth()
                        .padding(horizontal = space.screenGutter, vertical = space.space3),
                    horizontalArrangement = Arrangement.spacedBy(space.space6),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LockTitle(title)
                        PinStatusLine(subtitle = subtitle, error = activeError)
                        WeavePinDots(
                            length = pinLength,
                            filled = entered,
                            modifier = Modifier.padding(top = space.space4),
                            error = activeError != null,
                            label = "PIN",
                        )
                        ForgotLink(onForgot, Modifier.fillMaxWidth().padding(top = space.space2))
                    }
                    Box(
                        Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        PinKeypad(
                            pinLength = pinLength,
                            entered = entered,
                            onDigit = onDigit,
                            onBackspace = onBackspace,
                            onBiometric = onBiometric,
                            biometricIcon = biometricIcon,
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .weaveContentWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = space.screenGutter, vertical = space.sectionGap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(space.space8))
                    LockTitle(title)
                    if (passphrase) {
                        WeaveVisible(
                            value = subtitle?.takeIf { it.isNotBlank() },
                            modifier = Modifier.fillMaxWidth(),
                        ) { text ->
                            WeaveText(
                                text = text,
                                modifier = Modifier.fillMaxWidth().padding(top = space.space2),
                                style = Weave.type.callout,
                                color = Weave.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        WeavePasswordField(
                            value = passphraseValue,
                            onValueChange = onPassphraseChange,
                            modifier = Modifier.fillMaxWidth().padding(top = space.space6),
                            label = "Passphrase",
                            error = activeError,
                            keyboardActions = KeyboardActions(onDone = { submitPassphrase() }),
                        )
                        WeaveButton(
                            text = "Unlock",
                            onClick = submitPassphrase,
                            modifier = Modifier.fillMaxWidth().padding(top = space.space4),
                            enabled = passphraseValue.isNotEmpty(),
                            fullWidth = true,
                            size = WeaveButtonSize.Large,
                        )
                    } else {
                        PinStatusLine(subtitle = subtitle, error = activeError)
                        WeavePinDots(
                            length = pinLength,
                            filled = entered,
                            modifier = Modifier.padding(top = space.space6),
                            error = activeError != null,
                            label = "PIN",
                        )
                        PinKeypad(
                            pinLength = pinLength,
                            entered = entered,
                            onDigit = onDigit,
                            onBackspace = onBackspace,
                            onBiometric = onBiometric,
                            biometricIcon = biometricIcon,
                            modifier = Modifier.padding(top = space.space6),
                        )
                    }
                    ForgotLink(onForgot, Modifier.fillMaxWidth().padding(top = space.space2))
                }
            }
        }
    }
}

@Composable
private fun LockTitle(title: String) {
    WeaveText(
        text = title,
        modifier = Modifier.weaveHeading(),
        style = Weave.type.headline,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun PinStatusLine(subtitle: String?, error: String?) {
    val line = Weave.type.callout
    val lineHeight = with(LocalDensity.current) {
        if (line.lineHeight.isSp) line.lineHeight.toDp() else Weave.space.space4
    }
    val text = error ?: subtitle.orEmpty()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = Weave.space.space2)
            .heightIn(min = lineHeight),
        contentAlignment = Alignment.Center,
    ) {
        WeaveText(
            text = text,
            modifier = Modifier.fillMaxWidth().semantics {
                if (error == null) return@semantics
                liveRegion = LiveRegionMode.Polite
            },
            style = line,
            color = if (error != null) Weave.colors.dangerText else Weave.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PinKeypad(
    pinLength: Int,
    entered: Int,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onBiometric: (() -> Unit)?,
    biometricIcon: ImageVector,
    modifier: Modifier = Modifier,
) {
    WeaveKeypad(
        onDigit = { digit -> if (entered < pinLength) onDigit(digit) },
        onBackspace = onBackspace,
        modifier = modifier,
        leftKey = if (onBiometric != null) {
            {
                WeaveIconButton(
                    icon = biometricIcon,
                    contentDescription = "Unlock with biometrics",
                    onClick = onBiometric,
                    ground = false,
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun ForgotLink(onForgot: (() -> Unit)?, modifier: Modifier = Modifier) {
    WeaveVisible(onForgot, modifier) { forgot ->
        Box(
            Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            WeaveButton(
                text = "Forgot?",
                onClick = forgot,
                kind = WeaveButtonKind.Text,
            )
        }
    }
}

@Preview
@Composable
private fun WeaveLockScreenPreview() {
    WeavePreview {
        WeaveLockScreen(
            title = "Welcome back",
            pinLength = 4,
            entered = 2,
            subtitle = "Enter your PIN",
            onBiometric = {},
            onForgot = {},
        )
    }
}
