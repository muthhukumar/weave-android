package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSuccessState
import com.muthukumar.weave.templates.WeaveLockScreen
import com.muthukumar.weave.weaveContentWidth

/** The PIN that unlocks the recipe. */
internal const val recipeLockPin: String = "2580"

/** The passphrase that unlocks the recipe. */
internal const val recipeLockPassphrase: String = "Mango@2580"

/**
 * Recipe: a lock screen with the four-digit PIN [recipeLockPin] (dots and keypad, with a biometric key and a
 * "Forgot?" link) and a switch above it to the passphrase mode, where the passphrase is [recipeLockPassphrase].
 *
 * The app owns the PIN: this recipe keeps the digits it accepted and passes only the count to [WeaveLockScreen].
 * When four digits are typed a wrong PIN shows "Wrong PIN. Try again." and clears the dots; a right one shows a
 * short unlocked state. Typing clears the error so the same wrong PIN shakes again. The passphrase text is held in
 * plain `remember`, not saved state, and is cleared after each try; a wrong one shows its error under the field.
 * The switch changes between PIN and passphrase and clears the entry and error in between. The biometric key shows
 * a message that the app would start its BiometricPrompt; the template never starts it itself.
 */
@Composable
internal fun WeaveLockScreenRecipe(onUnlocked: () -> Unit = {}) {
    val pinLength = 4
    var entered by remember { mutableStateOf(0) }
    var pinBuffer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var unlocked by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf(false) }
    var passphraseValue by remember { mutableStateOf("") }

    fun togglePassphrase() {
        passphrase = !passphrase
        entered = 0
        pinBuffer = ""
        passphraseValue = ""
        error = null
    }

    if (unlocked) {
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
                    title = "Unlocked",
                    modifier = Modifier.fillMaxWidth(),
                    message = "Welcome back, Ananya.",
                    actionText = "Lock again",
                    onAction = {
                        unlocked = false
                        passphrase = false
                        error = null
                        entered = 0
                        pinBuffer = ""
                        passphraseValue = ""
                    },
                    celebrate = false,
                )
            }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space1),
            contentAlignment = Alignment.CenterEnd,
        ) {
            WeaveButton(
                text = if (passphrase) "Use PIN" else "Use passphrase",
                onClick = { togglePassphrase() },
                kind = WeaveButtonKind.Text,
            )
        }
        WeaveLockScreen(
            title = "Locked",
            modifier = Modifier.weight(1f),
            pinLength = pinLength,
            entered = entered,
            onDigit = { digit ->
                if (entered < pinLength && !unlocked) {
                    error = null
                    val next = pinBuffer + digit
                    pinBuffer = next
                    entered = next.length
                    if (next.length == pinLength) {
                        if (next == recipeLockPin) {
                            unlocked = true
                            onUnlocked()
                            pinBuffer = ""
                            entered = 0
                        } else {
                            error = "Wrong PIN. Try again."
                            pinBuffer = ""
                            entered = 0
                        }
                    }
                }
            },
            onBackspace = {
                error = null
                if (pinBuffer.isNotEmpty()) {
                    pinBuffer = pinBuffer.dropLast(1)
                    entered = pinBuffer.length
                }
            },
            onBiometric = {
                error = "Biometric unlock is started by the app; this recipe uses the PIN or passphrase."
            },
            error = error,
            subtitle = if (passphrase) "Enter your passphrase" else "Enter your PIN",
            onForgot = {
                error = "Use your passphrase to unlock, or reset it from the sign-in screen."
            },
            passphrase = passphrase,
            passphraseValue = passphraseValue,
            onPassphraseChange = {
                passphraseValue = it
                error = null
            },
            onSubmitPassphrase = {
                if (passphraseValue.isNotEmpty()) {
                    if (passphraseValue == recipeLockPassphrase) {
                        unlocked = true
                        passphraseValue = ""
                        onUnlocked()
                    } else {
                        error = "That passphrase doesn't match. Try again."
                        passphraseValue = ""
                    }
                }
            },
        )
    }
}
