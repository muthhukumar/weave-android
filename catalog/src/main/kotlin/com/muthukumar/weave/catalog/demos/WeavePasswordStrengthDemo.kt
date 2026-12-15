package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeavePasswordStrength
import com.muthukumar.weave.components.WeaveStrength
import com.muthukumar.weave.components.weaveEstimateStrength

/** The catalog demo of [WeavePasswordStrength]: a password field whose hints go away as its rules are met. */
@Composable
internal fun WeavePasswordStrengthDemo() {
    var password by remember { mutableStateOf("Saffron") }
    val hints = buildList {
        if (password.length < 8) add("Use 8 or more characters")
        if (password.none { it.isDigit() }) add("Add a number")
        if (password.none { !it.isLetterOrDigit() && !it.isWhitespace() }) add("Add a symbol")
    }
    DemoColumn {
        DemoSection("Password field") {
            WeavePasswordField(
                password,
                { password = it },
                label = "Create a password",
                placeholder = "At least 8 characters",
                newPassword = true,
            )
            Spacer(Modifier.height(Weave.space.space2))
            WeavePasswordStrength(
                weaveEstimateStrength(password),
                Modifier.fillMaxWidth(),
                hints = hints,
            )
        }
        DemoSection("Strength levels") {
            for (strength in WeaveStrength.entries) {
                WeavePasswordStrength(strength, Modifier.fillMaxWidth())
            }
        }
    }
}
