# Validation

A form is kind when it says what is wrong next to the field, and again at the top
when the list is long. Weave does the focus, the summary and the motion; you write the rules.

## When

- Use it before saving a form, or when a field leaves focus and already has text.
- Use it for a field the server rejects (an email already taken) too.
- Don't show an error while a field is still empty and untouched: that shouts at
  someone who has not started.

## Anatomy

```
┌──────────────────────────────────┐
│ Fix these to continue            │  error summary (after a failed submit)
│ • Enter your email address      │
│ • Enter a 10-digit number       │
├──────────────────────────────────┤
│ Email                            │
│ ┌──────────────────────────────┐ │
│ │ ananya@                       │ │  field with a danger border
│ └──────────────────────────────┘ │
│ Enter a valid email address      │  error line, under the field
│                                  │
│ Mobile number                    │
│ ┌──────────────────────────────┐ │
│ │ 98765 43210                  │ │
│ └──────────────────────────────┘ │
│                                  │
│ [ Save ]                         │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveForm` | Holds the fields and shows the error summary after a failed submit. |
| `rememberWeaveFormState` | The form's state: fields, errors, submit attempt. |
| `WeaveTextField` | A field with `error`, `success`, `helper` and a counter. |
| `WeaveErrorSummary` | The danger block listing every error; each line jumps to its field. |
| `WeavePasswordField` | A masked field with show/hide and an error line. |
| `WeavePasswordStrength` | The meter under a new password with its hints. |
| `WeaveCodeField` | A one-time code with an error state for a wrong code. |
| `WeaveDropdownField` | A picker showing the current choice; it opens a menu or an option sheet. |
| `WeaveCheckbox` | A required agreement, with `error` when it was not ticked. |
| `WeaveErrorState` | A whole screen that failed, with a retry. |

## Sample

```kotlin
@Composable
private fun ValidationSample() {
    val form = rememberWeaveFormState()
    val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
    val phone = form.field("phone") { if (it.count { ch -> ch.isDigit() } != 10) "Enter a 10-digit mobile number" else null }
    WeaveForm(form) {
        WeaveTextField(
            email.value,
            { email.value = it },
            Modifier.weaveFormField(email),
            label = "Email",
            error = email.error,
        )
        WeaveTextField(
            phone.value,
            { phone.value = it },
            Modifier.weaveFormField(phone),
            label = "Mobile number",
            placeholder = "98765 43210",
            error = phone.error,
        )
        WeaveButton("Save", { form.validateAll() })
    }
}
```

## Do / Don't

- Do put `Modifier.weaveFormField(field)` on the field's outermost element: it is what
  lets the summary bring that field into view and focus it.
- Do write one sentence per rule, in the words of the person: "Enter a 10-digit
  mobile number", not "phone invalid".
- Do keep the text the person typed when the save fails.
- Don't clear every error on every keystroke by hand: once a field is touched or the
  form submitted, changing its value re-validates it.
- Don't open a dialog for a form error: the summary and the field lines are enough.

## Templates

[WeaveFormScreen](templates/WeaveFormScreen.md) for a full create/edit form ·
[WeaveAuthScreen](templates/WeaveAuthScreen.md) for sign in and sign up ·
[WeaveCodeVerifyScreen](templates/WeaveCodeVerifyScreen.md) for a wrong code.
