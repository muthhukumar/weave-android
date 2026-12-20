package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveConnectionRow
import com.muthukumar.weave.components.WeaveConnectionState
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.templates.WeaveSettingsScreen
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveItemShape

private val themeModes = listOf("System", "Light", "Dark")

/**
 * Recipe: a settings screen for Ananya Iyer. An account row, the appearance control, notification switches with
 * dependent rows that disable when notifications are off, data connections and import/export, and a danger zone
 * whose "Delete account" row opens a danger dialog that only accepts a typed DELETE. Search filters sections and rows
 * by their titles and shows an empty state when nothing matches. Copy this file and replace the sample data.
 */
@Composable
internal fun WeaveSettingsScreenRecipe(
    onBack: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var appearance by rememberSaveable { mutableStateOf("System") }
    var notifications by rememberSaveable { mutableStateOf(true) }
    var quietHours by rememberSaveable { mutableStateOf(false) }
    var dailySummary by rememberSaveable { mutableStateOf(true) }
    var driveConnected by rememberSaveable { mutableStateOf(true) }
    var upiConnected by rememberSaveable { mutableStateOf(false) }
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var acted by rememberSaveable { mutableStateOf(false) }

    val needle = query.trim()
    fun sectionMatches(title: String) = needle.isEmpty() || title.contains(needle, ignoreCase = true)
    fun rowMatches(section: String, row: String) = sectionMatches(section) || row.contains(needle, ignoreCase = true)

    val showAccount = rowMatches("Account", "Ananya Iyer")
    val showAppearance = rowMatches("Appearance", "Theme")
    val showNotifications = rowMatches("Notifications", "Notifications") ||
        rowMatches("Notifications", "Quiet hours") ||
        rowMatches("Notifications", "Daily summary")
    val showData = rowMatches("Data", "Google Drive") ||
        rowMatches("Data", "UPI payment alerts") ||
        rowMatches("Data", "Import from file") ||
        rowMatches("Data", "Export data")
    val showDanger = rowMatches("Danger zone", "Delete account")
    val anythingShown = showAccount || showAppearance || showNotifications || showData || showDanger

    val driveIcon: @Composable () -> Unit = { WeaveIconTile(Weave.icons.cloud) }
    val upiIcon: @Composable () -> Unit = { WeaveIconTile(Weave.icons.wallet) }
    val systemIcon = Weave.icons.system
    val sunIcon = Weave.icons.sun
    val moonIcon = Weave.icons.moon
    val firstTop = Weave.space.space0
    val laterTop = Weave.space.space5

    WeaveSettingsScreen(
        title = "Settings",
        onBack = onBack,
        query = query,
        onQueryChange = { query = it },
    ) {
        if (showAccount) {
            weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                if (rowMatches("Account", "Ananya Iyer")) {
                    weaveGroup(key = "account-rows", items = listOf("account"), itemKey = { it }) {
                        WeaveListRow(
                            title = "Ananya Iyer",
                            subtitle = "98765 43210",
                            leading = { WeaveAvatar("Ananya Iyer") },
                            chevron = true,
                            onClick = {},
                        )
                    }
                }
            }
        }
        if (showAppearance) {
            weaveSection(key = "appearance", title = "Appearance", topSpace = if (showAccount) laterTop else firstTop) {
                if (rowMatches("Appearance", "Theme")) {
                    weaveGroup(key = "appearance-rows", items = listOf("theme"), itemKey = { it }) {
                        WeaveListRow(
                            title = "Theme",
                            subtitle = "System, light or dark",
                            leading = { WeaveIconTile(Weave.icons.palette) },
                            control = {
                                WeaveSegmented(
                                    options = themeModes,
                                    selected = appearance,
                                    onSelect = { appearance = it },
                                    label = { it },
                                    icon = { mode ->
                                        when (mode) {
                                            "Light" -> sunIcon
                                            "Dark" -> moonIcon
                                            else -> systemIcon
                                        }
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
        if (showNotifications) {
            weaveSection(key = "notifications", title = "Notifications", topSpace = if (showAccount || showAppearance) laterTop else firstTop) {
                val rows = buildList {
                    if (rowMatches("Notifications", "Notifications")) add("master")
                    if (rowMatches("Notifications", "Quiet hours")) add("quiet")
                    if (rowMatches("Notifications", "Daily summary")) add("summary")
                }
                weaveGroup(key = "notification-rows", items = rows, itemKey = { it }) { id ->
                    when (id) {
                        "master" -> SwitchRow(
                            title = "Notifications",
                            subtitle = "Order updates, offers and reminders",
                            leading = { WeaveIconTile(Weave.icons.bell) },
                            checked = notifications,
                            onCheckedChange = { notifications = it },
                        )
                        "quiet" -> SwitchRow(
                            title = "Quiet hours",
                            subtitle = "22:00 – 07:00",
                            leading = { WeaveIconTile(Weave.icons.clock) },
                            checked = quietHours,
                            onCheckedChange = { quietHours = it },
                            enabled = notifications,
                        )
                        else -> SwitchRow(
                            title = "Daily summary",
                            subtitle = "A morning recap at 8:00",
                            leading = { WeaveIconTile(Weave.icons.mail) },
                            checked = dailySummary,
                            onCheckedChange = { dailySummary = it },
                            enabled = notifications,
                        )
                    }
                }
            }
        }
        if (showData) {
            weaveSection(key = "data", title = "Data", topSpace = if (showAccount || showAppearance || showNotifications) laterTop else firstTop) {
                val rows = buildList {
                    if (rowMatches("Data", "Google Drive")) add("drive")
                    if (rowMatches("Data", "UPI payment alerts")) add("upi")
                    if (rowMatches("Data", "Import from file")) add("import")
                    if (rowMatches("Data", "Export data")) add("export")
                }
                weaveGroup(key = "data-rows", items = rows, itemKey = { it }) { id ->
                    when (id) {
                        "drive" -> WeaveConnectionRow(
                            name = "Google Drive",
                            state = if (driveConnected) WeaveConnectionState.Connected else WeaveConnectionState.Disconnected,
                            onAction = { driveConnected = !driveConnected },
                            icon = driveIcon,
                            detail = if (driveConnected) "Backups on" else "Not connected",
                        )
                        "upi" -> WeaveConnectionRow(
                            name = "UPI payment alerts",
                            state = if (upiConnected) WeaveConnectionState.Connected else WeaveConnectionState.NeedsAttention,
                            onAction = { upiConnected = true },
                            icon = upiIcon,
                            detail = if (upiConnected) "Alerts on" else "Reconnect to get alerts",
                        )
                        "import" -> WeaveListRow(
                            title = "Import from file",
                            subtitle = "Restore a backup from this phone",
                            leading = { WeaveIconTile(Weave.icons.upload) },
                            chevron = true,
                            onClick = {},
                        )
                        else -> WeaveListRow(
                            title = "Export data",
                            subtitle = "Download a copy of your orders",
                            leading = { WeaveIconTile(Weave.icons.download) },
                            chevron = true,
                            onClick = {},
                        )
                    }
                }
            }
        }
        if (showDanger) {
            weaveSection(
                key = "danger",
                title = "Danger zone",
                topSpace = if (showAccount || showAppearance || showNotifications || showData) laterTop else firstTop,
            ) {
                if (rowMatches("Danger zone", "Delete account")) {
                    weaveGroup(key = "danger-rows", items = listOf("delete"), itemKey = { it }) {
                        WeaveListRow(
                            title = "Delete account",
                            subtitle = "Removes orders, addresses and saved cards",
                            leading = { WeaveIconTile(Weave.icons.delete, tint = Weave.colors.danger) },
                            onClick = {
                                typed = ""
                                acted = false
                                deleteOpen = true
                            },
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

    WeaveDialog(
        visible = deleteOpen,
        onDismiss = {
            deleteOpen = false
        },
        title = "Delete account?",
        text = "This removes Ananya's account, orders and saved addresses from every device. This can't be undone.",
        confirmText = "Delete",
        onConfirm = {
            if (!acted) {
                acted = true
                deleteOpen = false
                onDeleteAccount()
            }
        },
        danger = true,
        confirmEnabled = typed.trim().equals("DELETE", ignoreCase = true),
        content = {
            WeaveTextField(
                value = typed,
                onValueChange = { typed = it },
                label = "Type DELETE to confirm",
                singleLine = true,
            )
        },
    )
}

/**
 * A row with a switch that is the whole row: one target for touch, keyboard and TalkBack. [WeaveListRow]'s trailing
 * switch keeps its own tap for direct touches but is hidden from accessibility and keyboard focus; the row's own
 * surface carries the toggle role and state. Shared-file request: move this into [WeaveListRow] itself.
 */
@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val haptics = Weave.haptics
    WeaveSurface(
        action = WeaveAction.Toggle(
            value = checked,
            onValueChange = { on ->
                if (enabled && on != checked) {
                    haptics.toggle(on)
                    onCheckedChange(on)
                }
            },
            role = Role.Switch,
        ),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
        enabled = enabled,
        shape = weaveItemShape(),
        contentColor = Weave.colors.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        WeaveListRow(
            title = title,
            subtitle = subtitle,
            leading = leading,
            enabled = enabled,
            trailing = {
                WeaveSwitch(
                    checked = checked,
                    onCheckedChange = { on -> if (enabled && on != checked) onCheckedChange(on) },
                    modifier = Modifier
                        .weaveHidden()
                        .focusProperties { canFocus = false },
                    enabled = enabled,
                )
            },
        )
    }
}
