package com.muthukumar.weave.catalog

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveChipRow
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

/** Font scales offered in settings; 2.0 is the largest Android allows. */
private val fontScales = listOf(0.85f, 1f, 1.3f, 2f)

/** Theme, mode, font scale and reduce motion. Choosing a theme or mode closes the sheet, then plays the theme reveal. */
@Composable
internal fun SettingsSheet(visible: Boolean, onDismiss: () -> Unit, settings: CatalogSettings, changer: CatalogChanger) {
    WeaveSheet(visible, onDismiss, title = "Show in") {
        // One rhythm: the section header brings its own gap above and sits close to its control.
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Weave.space.space4)) {
            SettingsSection("Theme") {
                WeaveRadioList(
                    catalogThemes.indices.toList(),
                    settings.themeIndex,
                    { i -> changer.change(onDismiss) { settings.themeIndex = i; settings.modeKey = null } },
                    { catalogThemes[it].displayName },
                )
            }
            SettingsSection("Mode") {
                val modes = listOf<String?>(null) + settings.theme.modes.map { it.key }
                // Up to five modes: more than a segmented control's four, and chips keep every name whole at 2.0×.
                WeaveChipRow(singleChoice = true) {
                    modes.forEach { key ->
                        WeaveChip(key?.replaceFirstChar { it.uppercase() } ?: "System", key == settings.modeKey, { changer.change(onDismiss) { settings.modeKey = key } })
                    }
                }
            }
            SettingsSection("Font scale") {
                WeaveSegmented(
                    fontScales.map { "${it}×" },
                    fontScales.indexOf(settings.fontScale).coerceAtLeast(0),
                    { settings.fontScale = fontScales[it] },
                )
            }
            SettingsSection("Feel") {
                WeaveGroup {
                    item {
                        WeaveListRow(
                            "Reduce motion",
                            subtitle = "Every motion as it plays with the system setting on",
                            trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                        )
                    }
                    item {
                        WeaveListRow(
                            "Haptics",
                            subtitle = "Switches, tabs, chips and sliders answer with a tick",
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
    Column {
        WeaveSectionHeader(title)
        content()
    }
}

/** A row of a flat lazy list drawn as part of a group: the group's ground, rounded at its first and last row. */
@Composable
internal fun GroupedRow(first: Boolean, last: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val corners = Weave.shapes.container
    val shape = corners.copy(
        topStart = if (first) corners.topStart else ZeroCornerSize,
        topEnd = if (first) corners.topEnd else ZeroCornerSize,
        bottomStart = if (last) corners.bottomStart else ZeroCornerSize,
        bottomEnd = if (last) corners.bottomEnd else ZeroCornerSize,
    )
    val gap = if (last) Weave.space.space0 else Weave.space.space05
    Box(modifier.fillMaxWidth().padding(bottom = gap).clip(shape).background(Weave.colors.surface)) { content() }
}

/** One line of the components list: a category header or a component row. */
private sealed interface ComponentLine {
    val key: String
    data class Header(val category: WeaveCategory) : ComponentLine { override val key = "header:${category.name}" }
    data class Row(val name: String, val first: Boolean, val last: Boolean) : ComponentLine { override val key = name }
}

/**
 * Every component, grouped by category, with a search field. One flat lazy list (a lazy row per
 * component), so nothing inside a row is composed or animated while scrolling.
 */
@Composable
internal fun ComponentsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val motion = Weave.motion
    val lines = WeaveCategory.entries.flatMap { category ->
        val names = catalogEntries.filter { it.category == category && it.name.contains(query.trim(), ignoreCase = true) }.map { it.name }
        if (names.isEmpty()) {
            emptyList()
        } else {
            listOf(ComponentLine.Header(category)) +
                names.mapIndexed { i, n -> ComponentLine.Row(n, first = i == 0, last = i == names.lastIndex) }
        }
    }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Components",
                largeTitle = true,
                subtitle = "${catalogEntries.size} in Weave",
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find a component") },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4)) {
            items(lines, key = { it.key }, contentType = { it::class }) { line ->
                when (line) {
                    is ComponentLine.Header -> WeaveSectionHeader(line.category.name, Modifier.animateWeaveItem(this, motion))
                    is ComponentLine.Row -> GroupedRow(line.first, line.last, Modifier.animateWeaveItem(this, motion)) {
                        WeaveListRow(line.name, chevron = true, onClick = { onOpen(line.name) })
                    }
                }
            }
            item(key = "empty", contentType = "empty") {
                WeaveVisible(query.takeIf { lines.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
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
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            SampleFrame { entry.content() }
            WeaveSectionHeader("Every mode of ${settings.theme.displayName}")
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                // The label stays in the page's mode; only the canvas switches to the shown one.
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    WeaveText(mode.key, style = Weave.type.overline, color = Weave.colors.textSecondary)
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics) {
                        SampleFrame { entry.content() }
                    }
                }
            }
            WeaveFootnote("Switch theme, font scale and reduce motion from the settings button on the Components tab.")
        }
    }
}

/**
 * Where a sample is shown: the mode's page ground inside a hairline frame, so grouped cards (`WeaveGroup`,
 * `WeaveRadioList`) sit on `background` exactly as they would on a screen.
 */
@Composable
private fun SampleFrame(content: @Composable () -> Unit) {
    WeaveSurface(
        Modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.background,
        border = Weave.colors.border,
    ) {
        Box(Modifier.padding(Weave.space.space4)) { content() }
    }
}
