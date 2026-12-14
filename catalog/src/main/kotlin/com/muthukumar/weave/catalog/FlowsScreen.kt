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
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

/**
 * The journeys in the catalog's Flows tab, one row each; a flow is a whole task, screen by screen.
 *
 * @param onOpen opens the flow's page.
 * @param onSettings opens the theme and settings sheet.
 * @param entries the flows to list; the catalog's registry by default.
 */
@Composable
internal fun FlowsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit, entries: List<FlowEntry> = flowEntries) {
    val motion = Weave.motion
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Flows",
                largeTitle = true,
                subtitle = "${entries.size} runnable journeys",
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4)) {
            items(entries, key = { it.title }, contentType = { "row" }) { flow ->
                GroupedRow(flow == entries.first(), flow == entries.last(), Modifier.animateWeaveItem(this, motion)) {
                    WeaveListRow(flow.title, subtitle = "Runs with fake, in-memory data", chevron = true, onClick = { onOpen(flow.title) })
                }
            }
            if (entries.isEmpty()) item(key = "empty", contentType = "empty") {
                WeaveEmptyState(
                    "No flows yet",
                    message = "A flow wires several templates into one journey, so a whole task can be walked through.",
                    icon = Weave.icons.forward,
                )
            }
        }
    }
}

/**
 * One flow, running in a phone-sized frame, then the same in every mode of the theme.
 *
 * @param title the flow's title, as in the registry.
 * @param settings theme, mode, font scale and reduce motion.
 * @param onBack closes the page.
 */
@Composable
internal fun FlowPage(title: String, settings: CatalogSettings, onBack: () -> Unit) {
    val flow = flowEntries.first { it.title == title }
    val height = Weave.space.space18 * 7
    WeaveScaffold(topBar = { WeaveTopBar(flow.title, subtitle = "Flow", onBack = onBack) }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            ScreenFrame(height) { flow.content() }
            WeaveSectionHeader("Every mode of ${settings.theme.displayName}")
            WeaveForEach(settings.theme.modes, key = { it.key }) { mode ->
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    WeaveText(mode.key, style = Weave.type.overline, color = Weave.colors.textSecondary)
                    WeaveTheme(settings.theme, mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics) {
                        ScreenFrame(height) { flow.content() }
                    }
                }
            }
            WeaveFootnote("The flow's code is catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows; copy it and replace the fake state.")
        }
    }
}
