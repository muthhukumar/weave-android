package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.rememberWeaveScrollBehavior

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
 * @param onSettings opens the display and settings sheet.
 * @param entries the templates to list; the catalog's registry by default.
 */
@Composable
internal fun TemplatesScreen(onOpen: (String) -> Unit, onSettings: () -> Unit, entries: List<TemplateEntry> = templateEntries) {
    var query by rememberSaveable { mutableStateOf("") }
    val motion = Weave.motion
    val found = entries.filter { it.matchesSearch(query) }
    val firstTop = Weave.space.space0
    val laterTop = Weave.space.space5
    val firstVisibleKind = WeaveTemplateKind.entries.firstOrNull { kind -> found.any { it.kind == kind } }
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Templates",
                largeTitle = true,
                subtitle = "${entries.size} screen templates",
                actions = { WeaveIconButton(Weave.icons.settings, "Display and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find by screen or what it does") },
                scrollBehavior = scroll,
            )
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space2, bottom = Weave.space.space6),
        ) {
            WeaveTemplateKind.entries.forEach { kind ->
                val names = found.filter { it.kind == kind }.map { it.name }
                if (names.isNotEmpty()) {
                    item(key = "header:${kind.name}", contentType = "header") {
                        WeaveSectionHeader(
                            kind.name,
                            Modifier.animateWeaveItem(this, motion),
                            topSpace = if (kind == firstVisibleKind) firstTop else laterTop,
                        )
                    }
                    weaveGroup(key = kind.name, items = names, itemKey = { it }, separator = WeaveGroupSeparator.Divider) { name ->
                        WeaveListRow(name, chevron = true, onClick = { onOpen(name) })
                    }
                }
            }
            item(key = "empty", contentType = "empty") {
                if (entries.isEmpty()) {
                    WeaveEmptyState(
                        "No templates yet",
                        message = "Slot-based screens land in Weave 0.2; each ships with a recipe that fills it with data.",
                        icon = Weave.icons.folder,
                    )
                } else {
                    WeaveVisible(query.takeIf { found.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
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
            WeaveText(
                "EVERY MODE · ${settings.theme.displayName.uppercase()}",
                Modifier.padding(top = Weave.space.space2),
                style = Weave.type.overline,
                color = Weave.colors.textSecondary,
            )
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                        WeaveIcon(if (mode.isDark) Weave.icons.moon else Weave.icons.sun, null, tint = Weave.colors.textSecondary, size = Weave.size.iconSm)
                        WeaveText(modeDisplayName(mode), style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics) {
                        ScreenFrame(height) { entry.content() }
                    }
                }
            }
            WeaveFootnote("Copy the recipe for ${entry.name} and replace the sample data.")
        }
    }
}
