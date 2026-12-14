package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible

/** One line of the templates list: a kind header or a template row. */
private sealed interface TemplateLine {
    val key: String
    data class Header(val kind: WeaveTemplateKind) : TemplateLine { override val key = "header:${kind.name}" }
    data class Row(val name: String, val first: Boolean, val last: Boolean) : TemplateLine { override val key = name }
}

/** Whether [entry] answers the search box: its name, its kind, or any word from its `@WeaveTemplate` keywords. */
internal fun TemplateEntry.matchesSearch(query: String, keywords: Map<String, List<String>> = weaveComponentKeywords): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return name.contains(q, ignoreCase = true) ||
        kind.name.contains(q, ignoreCase = true) ||
        keywords[name].orEmpty().any { it.contains(q, ignoreCase = true) }
}

/**
 * Every screen template, grouped by kind, with a search field. A template is a whole screen an app fills with
 * data; its recipe shows one filled in.
 *
 * @param onOpen opens the template's page.
 * @param onSettings opens the theme and settings sheet.
 * @param entries the templates to list; the catalog's registry by default.
 */
@Composable
internal fun TemplatesScreen(onOpen: (String) -> Unit, onSettings: () -> Unit, entries: List<TemplateEntry> = templateEntries) {
    var query by rememberSaveable { mutableStateOf("") }
    val motion = Weave.motion
    val found = entries.filter { it.matchesSearch(query) }
    val lines = WeaveTemplateKind.entries.flatMap { kind ->
        val names = found.filter { it.kind == kind }.map { it.name }
        if (names.isEmpty()) {
            emptyList()
        } else {
            listOf(TemplateLine.Header(kind)) +
                names.mapIndexed { i, n -> TemplateLine.Row(n, first = i == 0, last = i == names.lastIndex) }
        }
    }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Templates",
                largeTitle = true,
                subtitle = "${entries.size} screen templates",
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find by screen or what it does") },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4)) {
            items(lines, key = { it.key }, contentType = { it::class }) { line ->
                when (line) {
                    is TemplateLine.Header -> WeaveSectionHeader(line.kind.name, Modifier.animateWeaveItem(this, motion))
                    is TemplateLine.Row -> GroupedRow(line.first, line.last, Modifier.animateWeaveItem(this, motion)) {
                        WeaveListRow(line.name, chevron = true, onClick = { onOpen(line.name) })
                    }
                }
            }
            item(key = "empty", contentType = "empty") {
                // Nothing yet, or nothing that matches: both say what is here and what to do next.
                if (entries.isEmpty()) {
                    WeaveEmptyState(
                        "No templates yet",
                        message = "Slot-based screens land in Weave 0.2; each ships with a recipe that fills it with data.",
                        icon = Weave.icons.folder,
                    )
                } else {
                    WeaveVisible(query.takeIf { lines.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
                        WeaveEmptyState(
                            "No template matches “$it”",
                            message = "Search by screen name, by kind (form, feed, calendar) or by what it is for.",
                            icon = Weave.icons.search,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One template: its recipe running in a phone-sized frame, then the same in every mode of the theme.
 *
 * @param name the template's name, as in the registry.
 * @param settings theme, mode, font scale and reduce motion.
 * @param onBack closes the page.
 */
@Composable
internal fun TemplatePage(name: String, settings: CatalogSettings, onBack: () -> Unit) {
    val entry = templateEntries.first { it.name == name }
    val height = Weave.space.space18 * 7
    WeaveScaffold(topBar = { WeaveTopBar(entry.name, subtitle = "${entry.kind.name} template", onBack = onBack) }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            ScreenFrame(height) { entry.content() }
            WeaveSectionHeader("Every mode of ${settings.theme.displayName}")
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                // The label stays in the page's mode; only the frame switches to the shown one.
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    WeaveText(mode.key, style = Weave.type.overline, color = Weave.colors.textSecondary)
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics) {
                        ScreenFrame(height) { entry.content() }
                    }
                }
            }
            WeaveFootnote(
                "The recipe is catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/${entry.name}Recipe.kt; " +
                    "copy it and replace the sample data.",
            )
        }
    }
}
