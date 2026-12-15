package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveKeypad
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveKeypad]: plain, with a biometric left key, and disabled. */
@Composable
internal fun WeaveKeypadDemo() {
    var entered by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Tap the fingerprint key") }
    DemoColumn {
        DemoSection("Keypad") {
            WeaveText(
                "Entered: ${entered.ifEmpty { "—" }}",
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
            )
            WeaveKeypad(
                onDigit = { entered = (entered + it).take(8) },
                onBackspace = { entered = entered.dropLast(1) },
                modifier = Modifier.testTag("demo-keypad-main"),
            )
        }
        DemoSection("With a biometric key") {
            WeaveText(message, style = Weave.type.callout, color = Weave.colors.textSecondary)
            WeaveKeypad(
                onDigit = { message = "Digit $it pressed" },
                onBackspace = { message = "Backspace pressed" },
                modifier = Modifier.testTag("demo-keypad-biometric"),
                leftKey = {
                    WeaveIconButton(
                        icon = com.muthukumar.weave.Weave.icons.fingerprint,
                        contentDescription = "Use fingerprint",
                        onClick = { message = "Fingerprint requested" },
                        ground = false,
                    )
                },
            )
        }
        DemoSection("Disabled") {
            WeaveKeypad(
                onDigit = {},
                onBackspace = {},
                modifier = Modifier.testTag("demo-keypad-disabled"),
                enabled = false,
            )
        }
    }
}
