package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveKeypad
import com.muthukumar.weave.components.WeavePinDots
import com.muthukumar.weave.components.WeaveText

private const val LOCK_PIN = "2468"

/** The catalog demo of [WeavePinDots]: a PIN lock screen with keypad, a wrong PIN that shakes and clears, and Reset. */
@Composable
internal fun WeavePinDotsDemo() {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("PIN lock screen") {
            WeaveText(
                when {
                    unlocked -> "Unlocked"
                    error -> "Wrong PIN. Try again."
                    else -> "Enter your PIN"
                },
                style = Weave.type.callout,
                color = if (error) Weave.colors.dangerText else Weave.colors.textSecondary,
            )
            WeavePinDots(length = 4, filled = pin.length, error = error, label = "PIN")
            WeaveKeypad(
                onDigit = { digit ->
                    if (!unlocked) {
                        error = false
                        val next = pin + digit
                        if (next.length == 4) {
                            if (next == LOCK_PIN) {
                                pin = next
                                unlocked = true
                            } else {
                                pin = ""
                                error = true
                            }
                        } else {
                            pin = next
                        }
                    }
                },
                onBackspace = {
                    if (!unlocked) {
                        error = false
                        pin = pin.dropLast(1)
                    }
                },
                enabled = !unlocked,
            )
            WeaveButton(
                text = "Reset",
                onClick = {
                    pin = ""
                    error = false
                    unlocked = false
                },
                kind = WeaveButtonKind.Secondary,
            )
        }
        DemoSection("States") {
            WeavePinDots(length = 6, filled = 0, label = "Empty PIN")
            WeavePinDots(length = 6, filled = 3, label = "Partly filled PIN")
            WeavePinDots(length = 6, filled = 6, label = "Full PIN")
            WeavePinDots(length = 6, filled = 2, error = true, label = "Wrong PIN")
        }
    }
}
