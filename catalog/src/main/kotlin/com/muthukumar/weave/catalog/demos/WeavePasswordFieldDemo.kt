package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeavePasswordField

/** The catalog demo of [WeavePasswordField]: show/hide, error, new password and disabled. */
@Composable
internal fun WeavePasswordFieldDemo() {
    var password by remember { mutableStateOf("hunter2") }
    var short by remember { mutableStateOf("abc") }
    var fresh by remember { mutableStateOf("") }
    DemoColumn {
        DemoSection("Password") {
            WeavePasswordField(
                password,
                { password = it },
                placeholder = "Your password",
                helper = "At least 8 characters",
            )
        }
        DemoSection("States") {
            WeavePasswordField(
                short,
                { short = it },
                error = "That password is too short",
            )
            WeavePasswordField(
                "hunter2",
                {},
                enabled = false,
            )
        }
        DemoSection("New password") {
            WeavePasswordField(
                fresh,
                { fresh = it },
                label = "New password",
                placeholder = "Create a password",
                helper = "Use 8 or more characters",
                newPassword = true,
            )
        }
    }
}
