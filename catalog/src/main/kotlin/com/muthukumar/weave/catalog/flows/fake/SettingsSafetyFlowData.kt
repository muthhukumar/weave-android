package com.muthukumar.weave.catalog.flows.fake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import com.muthukumar.weave.templates.WeaveLicense
import com.muthukumar.weave.templates.WeaveRelease
import java.time.LocalDate

/** The PIN that opens the settings flow's lock screen. */
internal const val settingsLockPin: String = "2580"

/** The profile shown in the settings flow's account row. */
internal const val settingsProfileName: String = "Ananya Iyer"

/** The phone number shown under the profile name. */
internal const val settingsProfilePhone: String = "98765 43210"

/** The app name on the about screen. */
internal const val settingsAppName: String = "Saanvi"

/** The version on the about screen and in the changelog's installed badge. */
internal const val settingsAppVersion: String = "2.4.0"

/** Every screen in the settings flow, root first. */
internal enum class SettingsRoute {
    Settings,
    Lock,
    About,
    Changelog,
}

/** The theme choice in the settings flow: the device setting, or a forced mode. */
internal enum class SettingsThemeChoice(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

/** The open-source licences on the about screen. */
internal val settingsLicences: List<WeaveLicense> = listOf(
    WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org"),
    WeaveLicense("Jetpack Compose", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    WeaveLicense("Weave", "Apache 2.0"),
    WeaveLicense("Kotlinx Coroutines", "Apache 2.0"),
)

/** The releases on the changelog screen, newest first. */
internal val settingsReleases: List<WeaveRelease> = listOf(
    WeaveRelease(
        version = "2.4.0",
        date = LocalDate.of(2026, 11, 18),
        highlights = listOf(
            "Notes sync when you reconnect, even after a day offline.",
            "Tamil and Hindi voice entry for new notes.",
            "Electricity bills in ₹ show the due date at a glance.",
        ),
        markdown = "Small fixes and performance work.",
    ),
    WeaveRelease(
        version = "2.3.0",
        date = LocalDate.of(2026, 10, 2),
        highlights = listOf(
            "Monthly budget alerts in ₹1,000 steps.",
            "A calmer lock screen with a four-digit PIN.",
        ),
    ),
)

/**
 * Everything the settings flow remembers, in one small holder with plain functions: no ViewModel and no library,
 * so the file can be copied into an app as it is. The navigation stack, the search text, the theme choice and the
 * app-lock switch survive rotation and process death (see [Saver]); the PIN being typed does not — after a process
 * restore the lock screen starts with empty dots, which is the safe side to err on.
 */
@Stable
internal class SettingsSafetyState {
    var stack: List<SettingsRoute> by mutableStateOf(listOf(SettingsRoute.Settings))

    /** The screen on top. */
    val current: SettingsRoute get() = stack.last()

    var query: String by mutableStateOf("")

    var themeChoice: SettingsThemeChoice by mutableStateOf(SettingsThemeChoice.System)

    var appLockOn: Boolean by mutableStateOf(false)

    var pinBuffer: String by mutableStateOf("")

    var pinError: String? by mutableStateOf(null)

    /** How many PIN digits are filled in. */
    val pinEntered: Int get() = pinBuffer.length

    private var lockLatch: Boolean = false

    fun openAbout() {
        if (current != SettingsRoute.About) stack = stack + SettingsRoute.About
    }

    fun openChangelog() {
        if (current != SettingsRoute.Changelog) stack = stack + SettingsRoute.Changelog
    }

    /** Locks now: a second tap while the lock is already up (or coming up) does nothing. */
    fun lockNow() {
        if (lockLatch || current == SettingsRoute.Lock) return
        lockLatch = true
        stack = stack + SettingsRoute.Lock
    }

    /**
     * Goes back one screen; false when there is nowhere to go. The lock screen never pops this way: Back on it
     * does nothing, and only the right PIN leaves it.
     */
    fun goBack(): Boolean {
        if (stack.size <= 1 || current == SettingsRoute.Lock) return false
        stack = stack.dropLast(1)
        return true
    }

    fun onQueryChange(value: String) {
        query = value
    }

    fun setAppLock(on: Boolean) {
        appLockOn = on
        if (!on) {
            pinError = null
        }
    }

    /** Adds one PIN digit. A full PIN opens the flow on [settingsLockPin] and shows the error on any other. */
    fun onDigit(digit: Char) {
        if (pinBuffer.length >= PIN_LENGTH) return
        pinError = null
        val next = pinBuffer + digit
        pinBuffer = next
        if (next.length == PIN_LENGTH) {
            if (next == settingsLockPin) {
                unlock()
            } else {
                pinError = WRONG_PIN
                pinBuffer = ""
            }
        }
    }

    fun onBackspace() {
        pinError = null
        if (pinBuffer.isNotEmpty()) pinBuffer = pinBuffer.dropLast(1)
    }

    /** Leaves the lock screen with the right PIN: the settings are behind it at the same scroll place. */
    fun unlock() {
        if (current != SettingsRoute.Lock) return
        pinBuffer = ""
        pinError = null
        lockLatch = false
        stack = stack.dropLast(1)
    }

    internal companion object {
        const val PIN_LENGTH: Int = 4
        const val WRONG_PIN: String = "Wrong PIN. Try again."

        /** Saves the stack, search, theme and switch; the PIN being typed is never saved. */
        val Saver: Saver<SettingsSafetyState, Any> = Saver(
            save = { state ->
                ArrayList<Any>(
                    listOf(
                        ArrayList(state.stack.map { it.name }),
                        state.query,
                        state.themeChoice.name,
                        state.appLockOn,
                    ),
                )
            },
            restore = { saved ->
                val parts = saved as List<*>
                SettingsSafetyState().apply {
                    stack = (parts[0] as List<*>).mapNotNull { entry ->
                        (entry as? String)?.let { name -> SettingsRoute.entries.firstOrNull { it.name == name } }
                    }.ifEmpty { listOf(SettingsRoute.Settings) }
                    query = parts.getOrNull(1) as? String ?: ""
                    themeChoice = (parts.getOrNull(2) as? String)?.let { name ->
                        SettingsThemeChoice.entries.firstOrNull { it.name == name }
                    } ?: SettingsThemeChoice.System
                    appLockOn = parts.getOrNull(3) as? Boolean ?: false
                    // A restored lock screen must not look unlocked: keep the latch held while it is on top.
                    lockLatch = current == SettingsRoute.Lock
                }
            },
        )
    }
}
