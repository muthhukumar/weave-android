package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveForm
import com.muthukumar.weave.components.WeavePasswordField
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField

/** The catalog demo of [WeaveForm]: a sign-up form with a password pair and a conditional field in the middle. */
@Composable
internal fun WeaveFormDemo() {
    val form = rememberWeaveFormState()
    var forWork by remember { mutableStateOf(false) }
    val name = form.field("name") { if (it.isBlank()) "Enter your full name" else null }
    val phone = form.field("phone") {
        val digits = it.filter { ch -> ch.isDigit() }
        if (digits.length != 10) "Enter a 10-digit mobile number" else null
    }
    val company = form.field("company") { if (it.isBlank()) "Enter your company name" else null }
    val email = form.field("email") {
        if (!it.contains("@") || !it.substringAfter("@").contains(".")) "Enter a valid email address" else null
    }
    val password = form.field("password") { if (it.length < 8) "Use at least 8 characters" else null }
    val confirm = form.field("confirm") { if (it != password.value) "Passwords don't match" else null }
    DemoColumn {
        DemoSection("Sign up") {
            WeaveForm(form) {
                WeaveTextField(
                    name.value,
                    { name.value = it },
                    Modifier.weaveFormField(name),
                    label = "Full name",
                    placeholder = "Aarav Sharma",
                    error = name.error,
                )
                WeaveTextField(
                    phone.value,
                    { phone.value = it },
                    Modifier.weaveFormField(phone),
                    label = "Mobile number",
                    placeholder = "98765 43210",
                    helper = "We'll text a code to this number",
                    error = phone.error,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeaveSwitch(forWork, { forWork = it }, label = "Signing up for work")
                    WeaveText("Signing up for work", style = Weave.type.body)
                }
                WeaveVisible(if (forWork) company else null) { field ->
                    WeaveTextField(
                        field.value,
                        { field.value = it },
                        Modifier.weaveFormField(field),
                        label = "Company name",
                        placeholder = "Weave Labs",
                        helper = "Shown on your invoices",
                        error = field.error,
                    )
                }
                WeaveTextField(
                    email.value,
                    { email.value = it },
                    Modifier.weaveFormField(email),
                    label = "Email",
                    placeholder = "you@example.com",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    error = email.error,
                )
                WeavePasswordField(
                    password.value,
                    { password.value = it },
                    Modifier.weaveFormField(password),
                    label = "Password",
                    helper = "At least 8 characters",
                    error = password.error,
                    newPassword = true,
                )
                WeavePasswordField(
                    confirm.value,
                    { confirm.value = it },
                    Modifier.weaveFormField(confirm),
                    label = "Repeat password",
                    error = confirm.error,
                    newPassword = true,
                )
                WeaveButton(
                    "Create account",
                    { form.validateAll() },
                    Modifier.fillMaxWidth(),
                    size = WeaveButtonSize.Large,
                )
            }
        }
        DemoSection("Without the summary") {
            val quietForm = rememberWeaveFormState()
            val code = quietForm.field("code") { if (it.isBlank()) "Enter the code we emailed you" else null }
            WeaveForm(quietForm, summary = false) {
                WeaveTextField(
                    code.value,
                    { code.value = it },
                    Modifier.weaveFormField(code),
                    label = "Invite code",
                    placeholder = "WEAVE-2026",
                    error = code.error,
                )
                WeaveButton("Join", { quietForm.validateAll() }, kind = WeaveButtonKind.Secondary)
            }
        }
    }
}
