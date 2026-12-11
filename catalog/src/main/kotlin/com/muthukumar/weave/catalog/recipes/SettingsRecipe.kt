package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSlider
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTopBar

private val appearances = listOf("System", "Light", "Dark")

/**
 * Recipe: a settings screen. Grouped rows with leading tiles, switches, a choice in an option sheet, a
 * slider, a row that appears with its switch, and a destructive action behind a confirm dialog.
 */
@Composable
internal fun SettingsRecipe(onBack: () -> Unit) {
    var appearance by remember { mutableStateOf("System") }
    var appearanceOpen by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(true) }
    var quiet by remember { mutableStateOf(false) }
    var textSize by remember { mutableFloatStateOf(0.5f) }
    var confirm by remember { mutableStateOf(false) }
    var wipeBackups by remember { mutableStateOf(false) }

    WeaveScaffold(topBar = { WeaveTopBar("Settings", onBack = onBack, largeTitle = true) }) {
        // One horizontal gutter for everything; vertical rhythm comes from the section headers alone.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter)
                .padding(top = Weave.space.space2, bottom = Weave.space.space6),
        ) {
            WeaveGroup {
                item { WeaveListRow("Ada Lovelace", subtitle = "ada@example.com", leading = { WeaveAvatar("Ada Lovelace") }, chevron = true, onClick = {}) }
            }
            WeaveSectionHeader("Appearance")
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Theme",
                        value = appearance,
                        leading = { WeaveIconTile(Weave.icons.settings) },
                        chevron = true,
                        onClick = { appearanceOpen = true },
                    )
                }
                // The label and its slider are one item: one card, no gap between a setting and its control.
                item("text-size") {
                    Column {
                        WeaveListRow("Text size", leading = { WeaveIconTile(Weave.icons.file) })
                        Box(Modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space3)) {
                            WeaveSlider(textSize, { textSize = it })
                        }
                    }
                }
            }
            WeaveSectionHeader("Notifications")
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Reminders",
                        leading = { WeaveIconTile(Weave.icons.clock) },
                        trailing = { WeaveSwitch(notifications, { notifications = it }) },
                    )
                }
                // A conditional item: it and its separator expand in and collapse out with the switch.
                animatedItem(notifications, "quiet") {
                    WeaveListRow("Quiet hours", subtitle = "22:00 – 07:00", trailing = { WeaveSwitch(quiet, { quiet = it }) })
                }
            }
            WeaveSectionHeader("Data")
            WeaveGroup {
                item { WeaveListRow("Export", leading = { WeaveIconTile(Weave.icons.share) }, chevron = true, onClick = {}) }
                item { WeaveListRow("Delete account", leading = { WeaveIconTile(Weave.icons.delete, tint = Weave.colors.danger) }, onClick = { confirm = true }) }
            }
            WeaveFootnote("Version 1.4.0 · Made with Weave", Modifier.padding(top = Weave.space.space4))
        }
    }
    WeaveOptionSheet(appearanceOpen, { appearanceOpen = false }, "Theme", appearances, appearance, { appearance = it; appearanceOpen = false }, { it })
    WeaveDialog(
        confirm,
        { confirm = false },
        "Delete account?",
        text = "Your tasks and settings are removed from every device.",
        confirmText = "Delete",
        onConfirm = { confirm = false },
        danger = true,
        checkboxLabel = "Also delete backups",
        checked = wipeBackups,
        onCheckedChange = { wipeBackups = it },
    )
}
