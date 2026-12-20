package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.catalog.recipes.WeaveListScreenRecipe
import com.muthukumar.weave.components.WeaveEmptyState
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

/** Whether [entry] answers the search box: its name, or any word from its `@WeaveComponent` keywords. */
internal fun CatalogEntry.matchesSearch(query: String, keywords: Map<String, List<String>> = weaveComponentKeywords): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return name.contains(q, ignoreCase = true) || keywords[name].orEmpty().any { it.contains(q, ignoreCase = true) }
}

/**
 * Every component, grouped by category, with a search field. One flat lazy list (a lazy row per
 * component), so nothing inside a row is composed or animated while scrolling.
 */
@Composable
internal fun ComponentsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val motion = Weave.motion
    val found = catalogEntries.filter { it.matchesSearch(query) }
    val firstVisibleCategory = WeaveCategory.entries.firstOrNull { category -> found.any { it.category == category } }
    val firstTop = Weave.space.space0
    val laterTop = Weave.space.space5
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Components",
                largeTitle = true,
                subtitle = "${catalogEntries.size} in Weave",
                actions = { WeaveIconButton(Weave.icons.settings, "Display and settings", onSettings) },
                search = { WeaveSearchField(query, { query = it }, placeholder = "Find by name or what it does") },
                scrollBehavior = scroll,
            )
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space2, bottom = Weave.space.space6),
        ) {
            if (query.isBlank()) {
                item(key = "home-screen", contentType = "home") {
                    Column(
                        Modifier.fillMaxWidth().animateWeaveItem(this, motion),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
                    ) {
                        WeaveSectionHeader("A real screen", topSpace = firstTop)
                        WeaveText(
                            "A finished screen assembled from Weave parts, live above the component families below.",
                            Modifier.fillMaxWidth().padding(start = Weave.space.space4),
                            style = Weave.type.callout,
                            color = Weave.colors.textSecondary,
                        )
                        ScreenFrame(Weave.space.space18 * 6) {
                            Box(Modifier.fillMaxSize().testTag("home-preview")) {
                                WeaveListScreenRecipe()
                                // The preview is one real composed screen, not a second scrollable screen inside the
                                // list: this sibling takes touches before the recipe does, without consuming them,
                                // so a drag over the preview scrolls the Components list around it.
                                Box(
                                    Modifier.matchParentSize().pointerInput(Unit) {
                                        awaitPointerEventScope { while (true) awaitPointerEvent() }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            WeaveCategory.entries.forEach { category ->
                val names = found.filter { it.category == category }.map { it.name }
                if (names.isNotEmpty()) {
                    item(key = "header:${category.name}", contentType = "header") {
                        WeaveSectionHeader(
                            category.name,
                            Modifier.animateWeaveItem(this, motion),
                            topSpace = if (query.isBlank() || category != firstVisibleCategory) laterTop else firstTop,
                        )
                    }
                    weaveGroup(key = category.name, items = names, itemKey = { it }, separator = WeaveGroupSeparator.Divider) { name ->
                        WeaveListRow(name, chevron = true, onClick = { onOpen(name) })
                    }
                }
            }
            item(key = "empty", contentType = "empty") {
                WeaveVisible(query.takeIf { found.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
                    WeaveEmptyState(
                        "No component matches “$it”",
                        message = "Names start with Weave, e.g. WeaveButton. You can also search by what it is for.",
                        icon = Weave.icons.search,
                    )
                }
            }
        }
    }
}
