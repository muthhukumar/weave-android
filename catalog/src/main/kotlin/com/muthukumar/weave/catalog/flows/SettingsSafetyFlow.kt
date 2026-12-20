package com.muthukumar.weave.catalog.flows

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.flows.fake.SettingsRoute
import com.muthukumar.weave.catalog.flows.fake.SettingsSafetyState
import com.muthukumar.weave.catalog.flows.fake.SettingsThemeChoice
import com.muthukumar.weave.catalog.flows.fake.settingsAppName
import com.muthukumar.weave.catalog.flows.fake.settingsAppVersion
import com.muthukumar.weave.catalog.flows.fake.settingsLicences
import com.muthukumar.weave.catalog.flows.fake.settingsProfileName
import com.muthukumar.weave.catalog.flows.fake.settingsProfilePhone
import com.muthukumar.weave.catalog.flows.fake.settingsReleases
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveThemeReveal
import com.muthukumar.weave.components.rememberWeaveThemeRevealState
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.templates.WeaveAboutScreen
import com.muthukumar.weave.templates.WeaveChangelogScreen
import com.muthukumar.weave.templates.WeaveLockScreen
import com.muthukumar.weave.templates.WeaveSettingsScreen
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveItemShape
import kotlinx.coroutines.launch

/** The settings flow's state, kept across rotation and process death by its saver (the PIN being typed is not saved). */
@Composable
internal fun rememberSettingsSafetyState(): SettingsSafetyState =
    rememberSaveable(saver = SettingsSafetyState.Saver) { SettingsSafetyState() }

/**
 * Example flow F10, settings and safety: a searchable [WeaveSettingsScreen] whose Theme choice re-skins the whole
 * flow with a [WeaveThemeReveal], an App lock switch that brings a "Lock now" row, a four-digit [WeaveLockScreen]
 * (PIN 2580 in this example) that covers everything and that Back never pops, then the About and What's new screens.
 *
 * All state lives in one [SettingsSafetyState]; the screens are a stack in [WeaveScreens], so going back lands on
 * the settings at the same scroll place. Copy this file and [com.muthukumar.weave.catalog.flows.fake.SettingsSafetyFlowData]
 * into an app, replace the fake state with real account and licence data, and keep the stack. An app that fills the
 * window also makes the icons of the system bars follow the mode; this one runs in a frame.
 *
 * @param modifier applied to the outer screen.
 * @param state the flow's state; the default is remembered and saved.
 * @param onExit called by the settings screen's Back button at the root of the flow; null hides the button.
 */
@Composable
internal fun SettingsSafetyFlow(
    modifier: Modifier = Modifier,
    state: SettingsSafetyState = rememberSettingsSafetyState(),
    onExit: (() -> Unit)? = null,
) {
    val reveal = rememberWeaveThemeRevealState()
    val scope = rememberCoroutineScope()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var containerTopLeft by remember { mutableStateOf(Offset.Zero) }
    val theme = Weave.theme
    val appMode = Weave.mode
    val mode = when (state.themeChoice) {
        SettingsThemeChoice.System -> appMode
        SettingsThemeChoice.Light -> theme.defaultLight
        SettingsThemeChoice.Dark -> theme.defaultDark
    }
    WeaveThemeReveal(
        reveal,
        modifier
            .fillMaxSize()
            .onGloballyPositioned { containerTopLeft = it.positionInRoot() },
    ) {
        WeaveTheme(theme, mode, reduceMotion = Weave.motion.reduced, animateColors = false) {
            WeaveScreens(
                stack = state.stack,
                modifier = Modifier.fillMaxSize(),
                onBack = { state.goBack() },
            ) { route ->
                when (route) {
                    SettingsRoute.Settings -> SettingsHome(
                        state = state,
                        onExit = onExit,
                        onThemeOrigin = { center -> origin = center - containerTopLeft },
                        onThemeSelected = { choice ->
                            if (choice != state.themeChoice) {
                                scope.launch { reveal.reveal(origin) { state.themeChoice = choice } }
                            }
                        },
                    )
                    SettingsRoute.Lock -> {
                        BackHandler(enabled = state.current == SettingsRoute.Lock) { }
                        WeaveLockScreen(
                            title = "Locked",
                            pinLength = SettingsSafetyState.PIN_LENGTH,
                            entered = state.pinEntered,
                            onDigit = state::onDigit,
                            onBackspace = state::onBackspace,
                            error = state.pinError,
                            subtitle = "Enter your PIN",
                            onForgot = { state.pinError = "In this example the PIN is 2580." },
                        )
                    }
                    SettingsRoute.About -> WeaveAboutScreen(
                        appName = settingsAppName,
                        version = settingsAppVersion,
                        onBack = { state.goBack() },
                        icon = { WeaveIconTile(Weave.icons.sparkles) },
                        links = listOf("What's new" to { state.openChangelog() }),
                        licenses = settingsLicences,
                        footer = "Made in Chennai, India",
                    )
                    SettingsRoute.Changelog -> WeaveChangelogScreen(
                        releases = settingsReleases,
                        onBack = { state.goBack() },
                        current = settingsAppVersion,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHome(
    state: SettingsSafetyState,
    onExit: (() -> Unit)?,
    onThemeOrigin: (Offset) -> Unit,
    onThemeSelected: (SettingsThemeChoice) -> Unit,
) {
    val needle = state.query.trim()
    fun sectionMatches(title: String) = needle.isEmpty() || title.contains(needle, ignoreCase = true)
    fun rowMatches(section: String, row: String) = sectionMatches(section) || row.contains(needle, ignoreCase = true)

    val showAccount = rowMatches("Account", settingsProfileName)
    val showAppearance = rowMatches("Appearance", "Theme")
    val showSecurity = rowMatches("Security", "App lock") || rowMatches("Security", "Lock now")
    val showAbout = rowMatches("About", "About Saanvi") || rowMatches("About", "What's new")
    val anythingShown = showAccount || showAppearance || showSecurity || showAbout

    var themeOpen by rememberSaveable { mutableStateOf(false) }
    val firstTop = Weave.space.space0
    val laterTop = Weave.space.space5

    WeaveSettingsScreen(
        title = "Settings",
        onBack = onExit,
        query = state.query,
        onQueryChange = state::onQueryChange,
    ) {
        if (showAccount) {
            weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                if (rowMatches("Account", settingsProfileName)) {
                    weaveGroup(key = "account-rows", items = listOf("account"), itemKey = { it }) {
                        WeaveListRow(
                            title = settingsProfileName,
                            subtitle = settingsProfilePhone,
                            leading = { WeaveAvatar(settingsProfileName) },
                        )
                    }
                }
            }
        }
        if (showAppearance) {
            weaveSection(key = "appearance", title = "Appearance", topSpace = if (showAccount) laterTop else firstTop) {
                if (rowMatches("Appearance", "Theme")) {
                    weaveGroup(key = "appearance-rows", items = listOf("theme"), itemKey = { it }) {
                        Box(
                            Modifier.onGloballyPositioned { onThemeOrigin(it.boundsInRoot().center) },
                        ) {
                            WeaveListRow(
                                title = "Theme",
                                subtitle = state.themeChoice.label,
                                leading = { WeaveIconTile(Weave.icons.palette) },
                                chevron = true,
                                onClick = { themeOpen = true },
                            )
                        }
                    }
                }
            }
        }
        if (showSecurity) {
            weaveSection(key = "security", title = "Security", topSpace = if (showAccount || showAppearance) laterTop else firstTop) {
                val rows = buildList {
                    if (rowMatches("Security", "App lock")) add("appLock")
                    if (state.appLockOn && rowMatches("Security", "Lock now")) add("lockNow")
                }
                weaveGroup(key = "security-rows", items = rows, itemKey = { it }) { id ->
                    when (id) {
                        "appLock" -> FlowSwitchRow(
                            title = "App lock",
                            subtitle = "Use a PIN to open the app",
                            leading = { WeaveIconTile(Weave.icons.lock) },
                            checked = state.appLockOn,
                            onCheckedChange = state::setAppLock,
                        )
                        else -> WeaveListRow(
                            title = "Lock now",
                            subtitle = "Shows the lock screen now",
                            leading = { WeaveIconTile(Weave.icons.shield) },
                            onClick = state::lockNow,
                        )
                    }
                }
            }
        }
        if (showAbout) {
            weaveSection(key = "about", title = "About", topSpace = if (showAccount || showAppearance || showSecurity) laterTop else firstTop) {
                val rows = buildList {
                    if (rowMatches("About", "About Saanvi")) add("about")
                    if (rowMatches("About", "What's new")) add("changelog")
                }
                weaveGroup(key = "about-rows", items = rows, itemKey = { it }) { id ->
                    when (id) {
                        "about" -> WeaveListRow(
                            title = "About Saanvi",
                            subtitle = "Version $settingsAppVersion · licences",
                            leading = { WeaveIconTile(Weave.icons.info) },
                            chevron = true,
                            onClick = state::openAbout,
                        )
                        else -> WeaveListRow(
                            title = "What's new",
                            subtitle = "Release notes",
                            leading = { WeaveIconTile(Weave.icons.history) },
                            chevron = true,
                            onClick = state::openChangelog,
                        )
                    }
                }
            }
        }
        if (!anythingShown) {
            item(key = "no-results", contentType = "empty") {
                WeaveEmptyState(
                    title = "No settings match",
                    message = "Try another word, or change the search.",
                    icon = Weave.icons.search,
                )
            }
        }
    }
    WeaveOptionSheet(
        visible = themeOpen,
        onDismiss = { themeOpen = false },
        title = "Theme",
        options = SettingsThemeChoice.entries,
        selected = state.themeChoice,
        onSelect = { choice ->
            themeOpen = false
            onThemeSelected(choice)
        },
        label = { it.label },
    )
}

/**
 * A row with a switch that is the whole row: one target for touch, keyboard and TalkBack. A trailing switch in
 * [WeaveListRow] keeps its own tap for direct touches but is hidden from accessibility and keyboard focus; the
 * row's own surface carries the switch role and state. (Same pattern as the settings recipe.)
 */
@Composable
private fun FlowSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val haptics = Weave.haptics
    WeaveSurface(
        action = WeaveAction.Toggle(
            value = checked,
            onValueChange = { on ->
                if (on != checked) {
                    haptics.toggle(on)
                    onCheckedChange(on)
                }
            },
            role = Role.Switch,
        ),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
        shape = weaveItemShape(),
        contentColor = Weave.colors.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        WeaveListRow(
            title = title,
            subtitle = subtitle,
            leading = leading,
            trailing = {
                WeaveSwitch(
                    checked = checked,
                    onCheckedChange = { on -> if (on != checked) onCheckedChange(on) },
                    modifier = Modifier
                        .weaveHidden()
                        .focusProperties { canFocus = false },
                )
            },
        )
    }
}

