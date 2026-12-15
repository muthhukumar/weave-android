package com.muthukumar.weave.catalog.flows.fake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.templates.WeavePermissionState
import java.time.Instant

/** The code that opens the entry flow in this example; any other six digits are wrong. */
internal const val entryVerificationCode: String = "246810"

/** Every screen in the entry flow, root first. */
internal enum class EntryRoute {
    Onboarding,
    Auth,
    Code,
    Permission,
    Home,
}

private val entryEmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** The sign-up name's error: blank or all spaces (a pasted blank) is no name at all. */
internal fun entryNameError(text: String): String? = if (text.isBlank()) "Enter your name" else null

/** The e-mail's error, read on the trimmed words, so pasted surrounding spaces never fail a good address. */
internal fun entryEmailError(text: String): String? = when {
    text.isBlank() -> "Enter your email"
    !entryEmailPattern.matches(text.trim()) -> "Enter a valid email address"
    else -> null
}

/** The sign-up password's error. */
internal fun entryPasswordError(text: String): String? =
    if (text.length < 8) "Use at least 8 characters" else null

/** The hints under the sign-up strength meter for this password. */
internal fun entryPasswordHints(password: String): List<String> = buildList {
    if (password.length < 8) add("8 or more characters")
    if (password.none { it.isDigit() }) add("A number")
    if (password.none { it.isUpperCase() }) add("An uppercase letter")
}

/**
 * Everything the entry flow remembers, in one small holder with plain functions: no ViewModel and no library, so
 * the file can be copied into an app as it is. The stack, the launch hand-off, the name and e-mail being typed,
 * the auth step, the permission answer and the resend moment survive rotation and process death (see [saver]);
 * the half-typed code does not, and the password is never in here — after a process restore the code cells start empty, and a code or
 * a sign-up that was on its way is asked for again by its effect, so nothing waits forever.
 *
 * Back is the holder's call, screen by screen: before any code was sent it steps back (onboarding's own pages
 * step back inside their screen first), and after that — code sent, verified, signed in — it never pops: the code
 * screen is left by typing the code or by "Wrong address?", the permission screen by answering it, and home is a
 * new root with the sign-up behind it unreachable.
 *
 * The permission is never asked for: [permissionRequest] walks the fake answers NotAsked, then Denied, then
 * DeniedForever, and [permissionOpenSettings] answers Granted, as coming back from Settings would. A real app
 * puts its launcher and settings intent behind these same two functions.
 */
@Stable
internal class EntryFlowState(
    private val now: () -> Instant = { Instant.now() },
) {
    var stack: List<EntryRoute> by mutableStateOf(listOf(EntryRoute.Onboarding))

    /** The screen on top. */
    val current: EntryRoute get() = stack.last()

    /** True once the app's first data is ready and the brand hands over to the first screen. */
    var launchReady: Boolean by mutableStateOf(false)

    var authMode: WeaveAuthMode by mutableStateOf(WeaveAuthMode.SignUp)

    /** The name being typed; kept when stepping back and returning, cleared nowhere a person can see. */
    var name: String by mutableStateOf("")

    /** The e-mail being typed, trimmed at the ends; kept like [name]. The password is never kept here. */
    var email: String by mutableStateOf("")

    /** True while a sign-up submit runs; a second ask does nothing. */
    var submitting: Boolean by mutableStateOf(false)

    /** The code being typed, digits only. */
    var code: String by mutableStateOf("")

    /** The wrong-code words, or null when the last code was right or none was tried. */
    var codeError: String? by mutableStateOf(null)

    /** True while a typed code is being checked; a second check does nothing. */
    var verifying: Boolean by mutableStateOf(false)

    /** When "Resend code" is next allowed; in the past it shows at once. */
    var resendAvailableAt: Instant by mutableStateOf(Instant.ofEpochMilli(0L))

    /** Where the fake permission request stands. */
    var permissionState: WeavePermissionState by mutableStateOf(WeavePermissionState.NotAsked)

    private var pendingName: String = ""
    private var pendingEmail: String = ""
    private var pendingCode: String = ""

    /**
     * Goes back one screen where going back is allowed; false where it is not (code sent onwards, and at the
     * root). The caller clears the password field before calling this when leaving the auth screen.
     */
    fun goBack(): Boolean {
        if (stack.size <= 1) return false
        if (current == EntryRoute.Code || current == EntryRoute.Permission || current == EntryRoute.Home) return false
        submitting = false // left behind: its answer must not open the code screen later
        stack = stack.dropLast(1)
        return true
    }

    /** Leaves onboarding (Finish on the last page, or Skip on any page) for the sign-up. */
    fun finishOnboarding() {
        if (current == EntryRoute.Onboarding) stack = stack + EntryRoute.Auth
    }

    /**
     * Asks to submit the sign-up with these words, captured now. Secrets are not passed: the password stays in
     * its field in the screen. A second ask while one runs does nothing.
     */
    fun requestSubmit(name: String, email: String) {
        if (submitting || current != EntryRoute.Auth) return
        pendingName = name.trim()
        pendingEmail = email.trim()
        submitting = true
    }

    /**
     * Ends the running submit: the name and e-mail are kept and the code screen opens with a fresh countdown. A
     * forgotten password only gets its link; that never signs anybody in.
     */
    fun finishSubmit(resendCooldownMillis: Long = 30_000L) {
        if (!submitting) return
        submitting = false
        name = pendingName
        email = pendingEmail
        pendingName = ""
        pendingEmail = ""
        if (authMode == WeaveAuthMode.ForgotPassword) {
            authMode = WeaveAuthMode.ResetSent
            return
        }
        code = ""
        codeError = null
        verifying = false
        resendAvailableAt = resendInstant(resendCooldownMillis)
        if (current == EntryRoute.Auth) stack = stack + EntryRoute.Code
    }

    /** Keeps the typed code to digits (pasted spaces and dashes never land) and at most six. */
    fun onCodeChange(value: String) {
        code = value.filter { it.isDigit() }.take(CODE_LENGTH)
        if (codeError != null && code.isNotEmpty()) codeError = null
    }

    /** Asks to check a full code; a second ask while one runs does nothing. */
    fun requestVerify(value: String) {
        if (verifying || current != EntryRoute.Code) return
        pendingCode = value.filter { it.isDigit() }.take(CODE_LENGTH)
        if (pendingCode.length < CODE_LENGTH) return
        code = pendingCode
        verifying = true
    }

    /** Ends the running check: the right code opens the permission screen, a wrong one shows its error. */
    fun finishVerify() {
        if (!verifying) return
        verifying = false
        val tried = pendingCode
        pendingCode = ""
        if (tried == entryVerificationCode) {
            code = ""
            codeError = null
            if (current == EntryRoute.Code) stack = stack + EntryRoute.Permission
        } else {
            code = ""
            codeError = "That code doesn't match. Check the six digits and try again."
        }
    }

    /** "Resend code": a fresh code starts a new countdown; refused while a check runs. */
    fun resendCode(resendCooldownMillis: Long = 30_000L) {
        if (current != EntryRoute.Code || verifying) return
        code = ""
        codeError = null
        resendAvailableAt = resendInstant(resendCooldownMillis)
    }

    /** "Wrong address?" on the code screen: back to the auth screen, whose typed name and e-mail are still there. */
    fun wrongAddress() {
        if (current != EntryRoute.Code || verifying) return
        code = ""
        codeError = null
        stack = stack.dropLast(1)
    }

    /** The fake permission answer to Allow: denied once, then denied forever. */
    fun permissionRequest() {
        permissionState = when (permissionState) {
            WeavePermissionState.NotAsked -> WeavePermissionState.Denied
            WeavePermissionState.Denied -> WeavePermissionState.DeniedForever
            WeavePermissionState.DeniedForever, WeavePermissionState.Granted -> permissionState
        }
    }

    /** The fake answer to Open settings: coming back with the permission on. */
    fun permissionOpenSettings() {
        if (permissionState == WeavePermissionState.DeniedForever) {
            permissionState = WeavePermissionState.Granted
        }
    }

    /** "Not now" on the permission screen: into the app anyway, as a new root. */
    fun skipPermission() {
        if (current == EntryRoute.Permission) enterHome()
    }

    /** Signed in: home becomes the only root, so Back can never return to sign-up, code or onboarding. */
    fun enterHome() {
        stack = listOf(EntryRoute.Home)
    }

    private fun resendInstant(cooldownMillis: Long): Instant =
        if (cooldownMillis <= 0L) now().minusMillis(1L) else now().plusMillis(cooldownMillis)

    internal companion object {
        /** How many digits the verification code has. */
        const val CODE_LENGTH: Int = 6

        /**
         * Saves the stack, launch hand-off, auth step, name and e-mail, a running submit or check (with the words
         * they captured), the resend moment and the permission answer. [now] is the clock of the restored state.
         * The half-typed code isn't saved. The password isn't in this state; the form on the screen saves its own text.
         */
        fun saver(now: () -> Instant): Saver<EntryFlowState, Any> = Saver(
            save = { state ->
                ArrayList<Any>(
                    listOf(
                        ArrayList(state.stack.map { it.name }),
                        state.launchReady,
                        state.authMode.name,
                        state.name,
                        state.email,
                        state.submitting,
                        state.pendingName,
                        state.pendingEmail,
                        state.verifying,
                        state.pendingCode,
                        state.resendAvailableAt.toEpochMilli(),
                        state.permissionState.name,
                    ),
                )
            },
            restore = { saved ->
                val parts = saved as List<*>
                EntryFlowState(now).apply {
                    stack = (parts.getOrNull(0) as? List<*>)?.mapNotNull { entry ->
                        (entry as? String)?.let { name -> EntryRoute.entries.firstOrNull { it.name == name } }
                    }?.ifEmpty { listOf(EntryRoute.Onboarding) } ?: listOf(EntryRoute.Onboarding)
                    if (EntryRoute.Home in stack) stack = listOf(EntryRoute.Home)
                    launchReady = parts.getOrNull(1) as? Boolean ?: false
                    authMode = (parts.getOrNull(2) as? String)?.let { name ->
                        WeaveAuthMode.entries.firstOrNull { it.name == name }
                    } ?: WeaveAuthMode.SignUp
                    name = parts.getOrNull(3) as? String ?: ""
                    email = parts.getOrNull(4) as? String ?: ""
                    submitting = parts.getOrNull(5) as? Boolean ?: false
                    pendingName = parts.getOrNull(6) as? String ?: ""
                    pendingEmail = parts.getOrNull(7) as? String ?: ""
                    verifying = parts.getOrNull(8) as? Boolean ?: false
                    pendingCode = parts.getOrNull(9) as? String ?: ""
                    resendAvailableAt = (parts.getOrNull(10) as? Long)?.let { Instant.ofEpochMilli(it) }
                        ?: Instant.ofEpochMilli(0L)
                    permissionState = (parts.getOrNull(11) as? String)?.let { name ->
                        WeavePermissionState.entries.firstOrNull { it.name == name }
                    } ?: WeavePermissionState.NotAsked
                }
            },
        )
    }
}