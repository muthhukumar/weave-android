package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

/** Font scales offered in settings; 2.0 is the largest Android allows. */
private val fontScales = listOf(0.85f, 1f, 1.3f, 2f)

/** Human-readable name for a theme mode instead of raw token keys like "geistDark". */
internal fun modeDisplayName(mode: WeaveMode): String = when (mode.key) {
    "geistDark" -> "Dark"
    "geistLight" -> "Light"
    else -> mode.key.replaceFirstChar { it.uppercase() }
}

/** Mode, font scale, reduce motion and haptics. Choosing a mode closes the sheet, then plays the theme reveal. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsSheet(visible: Boolean, onDismiss: () -> Unit, settings: CatalogSettings, changer: CatalogChanger) {
    WeaveSheet(visible, onDismiss, title = "Display") {
        // Every heading and control shares the sheet's left inset edge.
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(top = Weave.space.space2, bottom = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space5),
        ) {
            SettingsSection("Appearance") {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    WeaveChip("System", settings.modeKey == null, { changer.change(onDismiss) { settings.modeKey = null } }, icon = Weave.icons.system)
                    settings.theme.modes.forEach { mode ->
                        WeaveChip(
                            modeDisplayName(mode),
                            mode.key == settings.modeKey,
                            { changer.change(onDismiss) { settings.modeKey = mode.key } },
                            icon = if (mode.isDark) Weave.icons.moon else Weave.icons.sun,
                        )
                    }
                }
            }
            SettingsSection("Font scale") {
                WeaveSegmented(
                    fontScales,
                    settings.fontScale,
                    { settings.fontScale = it },
                    label = { "${it}×" },
                )
            }
            SettingsSection("Feel") {
                WeaveGroup(separator = WeaveGroupSeparator.Divider, dividerInset = Weave.space.space4) {
                    item {
                        WeaveListRow(
                            "Reduce motion",
                            subtitle = "Matches the system animations setting",
                            trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                        )
                    }
                    item {
                        WeaveListRow(
                            "Haptics",
                            subtitle = "Tick feedback on switches, tabs and sliders",
                            trailing = { WeaveSwitch(settings.haptics, { settings.haptics = it }) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveText(title.uppercase(), style = Weave.type.overline, color = Weave.colors.textSecondary)
        content()
    }
}

/** One component in the current theme's every mode, then in the current mode at full width. */
@Composable
internal fun ComponentPage(name: String, settings: CatalogSettings, onBack: () -> Unit) {
    val entry = catalogEntries.first { it.name == name }
    WeaveScaffold(topBar = { WeaveTopBar(entry.name, subtitle = entry.category.name, onBack = onBack) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            SampleFrame { entry.content() }
            WeaveText(
                "EVERY MODE · ${settings.theme.displayName.uppercase()}",
                Modifier.padding(top = Weave.space.space2),
                style = Weave.type.overline,
                color = Weave.colors.textSecondary,
            )
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                // The label stays in the page's mode; only the canvas switches to the shown one.
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                        WeaveIcon(if (mode.isDark) Weave.icons.moon else Weave.icons.sun, null, tint = Weave.colors.textSecondary, size = Weave.size.iconSm)
                        WeaveText(modeDisplayName(mode), style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics) {
                        SampleFrame { entry.content() }
                    }
                }
            }
            WeaveFootnote("Switch mode, font scale, motion and haptics from the settings button on any tab.")
        }
    }
}

/**
 * Where a sample is shown: the mode's page ground inside a hairline frame, so grouped cards (`WeaveGroup`,
 * `WeaveRadioList`) sit on `background` exactly as they would on a screen.
 */
@Composable
internal fun SampleFrame(content: @Composable () -> Unit) {
    WeaveSurface(
        Modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.background,
        border = Weave.colors.border,
    ) {
        Box(Modifier.padding(Weave.space.space4)) { content() }
    }
}
