package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveCanvas
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveRadioList
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveTopBarState

/** Font scales offered in settings; 2.0 is the largest Android allows. */
private val fontScales = listOf(0.85f, 1f, 1.3f, 2f)

/** Theme, mode, font scale and reduce motion. Theme and mode changes play the theme reveal. */
@Composable
internal fun SettingsSheet(visible: Boolean, onDismiss: () -> Unit, settings: CatalogSettings, changer: CatalogChanger) {
    WeaveSheet(visible, onDismiss, title = "Show in") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSectionHeader("Theme")
            WeaveGroup {
                WeaveRadioList(
                    catalogThemes.indices.toList(),
                    settings.themeIndex,
                    { i -> changer.change { settings.themeIndex = i; settings.modeKey = null } },
                    { catalogThemes[it].displayName },
                )
            }
            WeaveSectionHeader("Mode")
            val modes = listOf<String?>(null) + settings.theme.modes.map { it.key }
            WeaveSegmented(
                modes.map { key -> key?.replaceFirstChar { it.uppercase() } ?: "System" },
                modes.indexOf(settings.modeKey).coerceAtLeast(0),
                { i -> changer.change { settings.modeKey = modes[i] } },
            )
            WeaveSectionHeader("Font scale")
            WeaveSegmented(
                fontScales.map { "${it}×" },
                fontScales.indexOf(settings.fontScale).coerceAtLeast(0),
                { settings.fontScale = fontScales[it] },
            )
            WeaveGroup {
                WeaveListRow(
                    "Reduce motion",
                    subtitle = "Every motion as it plays with the system setting on",
                    trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                )
            }
        }
    }
}

/** Every component, grouped by category, with a search field. */
@Composable
internal fun ComponentsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val bar = rememberWeaveTopBarState()
    val groups = WeaveCategory.entries.map { category ->
        category to catalogEntries.filter { it.category == category && it.name.contains(query.trim(), ignoreCase = true) }
    }.filter { it.second.isNotEmpty() }
    WeaveScaffold(
        Modifier.nestedScroll(bar.nestedScrollConnection),
        topBar = {
            WeaveTopBar(
                "Components",
                subtitle = "${catalogEntries.size} in Weave",
                state = bar,
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find a component") },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Weave.space.space4)) {
            items(groups, key = { it.first }) { (category, entries) ->
                Column(Modifier.animateWeaveItem(this, Weave.motion)) {
                    WeaveSectionHeader(category.name)
                    WeaveGroup {
                        WeaveForEach(entries, key = { it.name }) { entry ->
                            WeaveListRow(entry.name, chevron = true, onClick = { onOpen(entry.name) })
                        }
                    }
                }
            }
            item(key = "empty") {
                WeaveVisible(query.takeIf { groups.isEmpty() }, Modifier.animateWeaveItem(this, Weave.motion)) {
                    WeaveEmptyState("No component matches “$it”", message = "Names start with Weave, e.g. WeaveButton.", icon = Weave.icons.search)
                }
            }
        }
    }
}

/** One component in the current theme's every mode, then in the current mode at full width. */
@Composable
internal fun ComponentPage(name: String, settings: CatalogSettings, onBack: () -> Unit) {
    val entry = catalogEntries.first { it.name == name }
    WeaveScaffold(topBar = { WeaveTopBar(entry.name, subtitle = entry.category.name, onBack = onBack) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveCanvas(Modifier.fillMaxWidth()) { Box(Modifier.padding(Weave.space.space4)) { entry.content() } }
            WeaveSectionHeader("Every mode of ${settings.theme.displayName}")
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                // The label stays in the page's mode; only the canvas switches to the shown one.
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    WeaveText(mode.key, style = Weave.type.overline, color = Weave.colors.textSecondary)
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion) {
                        WeaveCanvas(Modifier.fillMaxWidth()) { Box(Modifier.padding(Weave.space.space4)) { entry.content() } }
                    }
                }
            }
            WeaveFootnote("Switch theme, font scale and reduce motion from the settings button on the Components tab.")
        }
    }
}
