package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveCodeField
import com.muthukumar.weave.components.WeaveText

private const val DEMO_CODE = "123456"

/** The catalog demo of [WeaveCodeField]: a right code of 123456, an error for others, plus secure and disabled states. */
@Composable
internal fun WeaveCodeFieldDemo() {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var verified by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Verification code") {
            WeaveText(
                when {
                    verified -> "Verified"
                    error != null -> "Incorrect code"
                    else -> "Enter the 6-digit code sent to your phone"
                },
                style = Weave.type.callout,
                color = if (error != null) Weave.colors.dangerText else Weave.colors.textSecondary,
            )
            WeaveCodeField(
                value = code,
                onValueChange = {
                    code = it
                    error = null
                    verified = false
                },
                length = 6,
                onComplete = { full ->
                    if (full == DEMO_CODE) {
                        verified = true
                    } else {
                        error = "That code is incorrect"
                    }
                },
                error = error,
                label = "Verification code",
            )
        }
        DemoSection("States") {
            WeaveCodeField("12", {}, secure = true, label = "Secure code")
            WeaveCodeField("123456", {}, enabled = false, label = "Disabled code")
        }
    }
}
