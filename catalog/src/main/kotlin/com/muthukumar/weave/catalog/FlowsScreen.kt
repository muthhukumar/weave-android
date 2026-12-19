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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.rememberWeaveScrollBehavior

private fun flowSubtitle(title: String): String = when (title) {
    "F1 Records CRUD" -> "Create, inspect, edit, and delete records end to end"
    "F2 Entry" -> "Sign in, verify code, and unlock a workspace"
    "F10 Settings and safety" -> "Preferences, toggles, option sheets, and destructive alerts"
    "F11 Offline and sync" -> "Cached data, offline warning banner, and retry"
    else -> "Interactive multi-screen journey"
}

/**
 * The journeys in the catalog's Flows tab, one row each; a flow is a whole task, screen by screen.
 *
 * @param onOpen opens the flow's page.
 * @param onSettings opens the display and settings sheet.
 * @param entries the flows to list; the catalog's registry by default.
 */
@Composable
internal fun FlowsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit, entries: List<FlowEntry> = flowEntries) {
    val listState = rememberLazyListState()
    val inset = Weave.space.space4
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Flows",
                largeTitle = true,
                subtitle = "${entries.size} runnable journeys",
                actions = { WeaveIconButton(Weave.icons.settings, "Display and settings", onSettings) },
                scrollBehavior = scroll,
            )
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space2, bottom = Weave.space.space6),
        ) {
            weaveGroup(key = "flows", items = entries, itemKey = { it.title }, separator = WeaveGroupSeparator.Divider, dividerInset = inset) { flow ->
                WeaveListRow(flow.title, subtitle = flowSubtitle(flow.title), chevron = true, onClick = { onOpen(flow.title) })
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
                        ScreenFrame(height) { flow.content() }
                    }
                }
            }
            WeaveFootnote("Built from Weave templates with in-memory sample state.")
        }
    }
}
