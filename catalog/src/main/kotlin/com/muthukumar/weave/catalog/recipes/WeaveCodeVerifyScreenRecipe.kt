package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSuccessState
import com.muthukumar.weave.templates.WeaveCodeVerifyScreen
import com.muthukumar.weave.weaveContentWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

/** The right verification code in the recipe; any other six digits show the wrong-code error. */
internal const val recipeVerificationCode: String = "123456"

/** The destination the recipe sent the code to: an Indian mobile number. */
internal const val recipeCodeDestination: String = "98765 43210"

/**
 * Recipe: verifying a one-time code sent to the Indian mobile number [recipeCodeDestination]. The six-digit code is
 * typed into [WeaveCodeVerifyScreen]'s cells; completing the code verifies it without a tap, and "Verify" does the
 * same. The right code is [recipeVerificationCode]; anything else shows the wrong-code error and returns focus to
 * the field so a new code is sent again when it is full, without a tap. "Resend code" starts a new 30-second
 * countdown; the sample starts with the countdown already over so "Resend code" shows at once.
 *
 * After a right code a success state confirms the number and starts over. The fake delay lives in [delayMillis] so
 * tests can shorten it. "Wrong address?" calls [onChangeDestination] and back calls [onBack].
 */
@Composable
internal fun WeaveCodeVerifyScreenRecipe(
    delayMillis: Long = 800L,
    onBack: () -> Unit = {},
    onChangeDestination: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var verified by remember { mutableStateOf(false) }
    var resendAvailableAt by remember { mutableStateOf(Instant.now().minusSeconds(1)) }

    val verify: (String) -> Unit = { value ->
        if (!verifying) {
            error = null
            verifying = true
            scope.launch {
                try {
                    if (delayMillis > 0L) delay(delayMillis)
                    if (value == recipeVerificationCode) {
                        verified = true
                        code = ""
                    } else {
                        error = "That code doesn't match. Check the six digits and try again."
                        code = ""
                    }
                } finally {
                    verifying = false
                }
            }
        }
    }

    if (verified) {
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
                    title = "Number verified",
                    modifier = Modifier.fillMaxWidth(),
                    message = "$recipeCodeDestination is confirmed.",
                    actionText = "Start over",
                    onAction = {
                        verified = false
                        code = ""
                        error = null
                    },
                    celebrate = false,
                )
            }
        }
        return
    }

    WeaveCodeVerifyScreen(
        destination = recipeCodeDestination,
        code = code,
        onCodeChange = {
            code = it
            if (error != null) error = null
        },
        onVerify = verify,
        onResend = {
            code = ""
            error = null
            resendAvailableAt = Instant.now().plusMillis(Weave.timing.resendCooldown)
        },
        resendAvailableAt = resendAvailableAt,
        verifying = verifying,
        error = error,
        onBack = onBack,
        onChangeDestination = onChangeDestination,
    )
}
