package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveErrorSummary

/** The catalog demo of [WeaveErrorSummary]: empty, one error, several errors and long errors that wrap. */
@Composable
internal fun WeaveErrorSummaryDemo() {
    DemoColumn {
        DemoSection("One error") {
            WeaveErrorSummary(
                errors = listOf("email" to "Enter your email address"),
                onErrorClick = {},
            )
        }
        DemoSection("Several errors") {
            var errors by remember {
                mutableStateOf(
                    listOf(
                        "name" to "Enter your full name",
                        "phone" to "Enter a 10-digit mobile number",
                        "password" to "Use at least 8 characters",
                    ),
                )
            }
            WeaveErrorSummary(
                errors = errors,
                onErrorClick = { key -> errors = errors.filterNot { it.first == key } },
            )
        }
        DemoSection("Long errors") {
            WeaveErrorSummary(
                errors = listOf(
                    "address" to "Enter the full street address, including the flat number and the landmark, so the courier can find you.",
                    "notes" to "Tell us anything else we should know before the delivery arrives, like a gate code or the best time to call.",
                ),
                onErrorClick = {},
            )
        }
    }
}
