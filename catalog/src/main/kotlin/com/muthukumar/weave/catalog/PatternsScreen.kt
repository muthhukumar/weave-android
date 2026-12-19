package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.catalog.recipes.DetailRecipe
import com.muthukumar.weave.catalog.recipes.FormRecipe
import com.muthukumar.weave.catalog.recipes.ListRecipe
import com.muthukumar.weave.catalog.recipes.SettingsRecipe
import com.muthukumar.weave.catalog.recipes.StatesRecipe
import com.muthukumar.weave.catalog.recipes.TabsSheetsRecipe
import com.muthukumar.weave.catalog.recipes.sampleTasks
import com.muthukumar.weave.components.WeaveAccordion
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCheckbox
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveChipRow
import com.muthukumar.weave.components.WeaveCopyButton
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveDrawer
import com.muthukumar.weave.components.WeaveFullScreenSheet
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSheetPages
import com.muthukumar.weave.components.WeaveStepper
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveThemeReveal
import com.muthukumar.weave.components.WeaveTooltip
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.rememberWeaveScreensState
import com.muthukumar.weave.components.rememberWeaveThemeRevealState
import com.muthukumar.weave.components.weaveGroup
import kotlinx.coroutines.launch

/** A pattern demo or recipe on the Patterns tab. */
@Immutable
internal data class Demo(val name: String, val about: String, val recipe: Boolean, val content: @Composable (onBack: () -> Unit) -> Unit)

internal val demos: List<Demo> = listOf(
    Demo("App shell", "Bottom nav with a sliding pill, side drawer, nav hiding with the keyboard", false) { AppShellDemo(it) },
    Demo("Screen transitions", "Full-width opaque slide push and pop, Back pops first, circular light/dark reveal", false) { TransitionsDemo(it) },
    Demo("Scroll behaviours", "Pinned search, chips scrolling under, a long keyed list", false) { ScrollDemo(it) },
    Demo("Overlays", "Which overlay for what: sheet, menu, dialog, tooltip, full-screen sheet", false) { OverlaysDemo(it) },
    Demo("Micro-interactions", "Press scale, switch thumb, search pill, segmented glide, accordion, Copied ✓", false) { MicroDemo(it) },
    Demo("List", "Search, filter, swipe to delete with undo, empty state, FAB", true) { ListRecipe(it) },
    Demo("Detail", "Overflow menu, meta, stats, prose, confirm before delete", true) { DetailRecipe(it) },
    Demo("Create task", "Full-screen sheet with a form: keyboard, menu, pickers, validation, saving", true) { FormRecipe(it) },
    Demo("Settings", "Grouped rows, switches, option sheet, slider, destructive dialog", true) { SettingsRecipe(it) },
    Demo("States", "Loading skeletons, empty, error with retry, content", true) { StatesRecipe(it) },
    Demo("Tabs + sheets", "Tabs on the X axis, sort sheet, filter sheet with a sub-page", true) { TabsSheetsRecipe(it) },
)

@Composable
internal fun PatternsScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Patterns",
                largeTitle = true,
                subtitle = "Interaction demos and copyable recipes",
                actions = { WeaveIconButton(Weave.icons.settings, "Display and settings", onSettings) },
                scrollBehavior = scroll,
            )
        },
    ) {
        // One flat lazy list (a lazy row per demo): nothing inside a row is composed or animated while scrolling.
        val motion = Weave.motion
        val inset = Weave.space.space4
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space2, bottom = Weave.space.space6),
        ) {
            listOf(false, true).forEach { recipe ->
                val title = if (recipe) "Recipes" else "Interaction"
                val group = demos.filter { it.recipe == recipe }
                item(key = title, contentType = "header") {
                    WeaveSectionHeader(title, Modifier.animateWeaveItem(this, motion))
                }
                weaveGroup(key = title, items = group, itemKey = { it.name }, separator = WeaveGroupSeparator.Divider, dividerInset = inset) { demo ->
                    WeaveListRow(demo.name, subtitle = demo.about, chevron = true, onClick = { onOpen(demo.name) })
                }
            }
        }
    }
}

@Composable
internal fun DemoPage(name: String, onBack: () -> Unit) {
    demos.first { it.name == name }.content(onBack)
}

@Composable
private fun AppShellDemo(onBack: () -> Unit) {
    var drawer by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("today") }
    var note by remember { mutableStateOf("") }
    val items = listOf(
        WeaveNavItem("today", "Today", Weave.icons.check),
        WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
        WeaveNavItem("search", "Search", Weave.icons.search),
    )
    val motion = Weave.motion
    WeaveDrawer(
        drawer,
        { drawer = it },
        drawerContent = {
            Column(Modifier.padding(Weave.space.space4)) {
                WeaveSectionHeader("Projects")
                WeaveForEach(listOf("Home", "Work", "Errands"), key = { it }) { WeaveListRow(it, onClick = { drawer = false }) }
                WeaveListRow("Back to the catalog", onClick = onBack)
            }
        },
    ) {
        WeaveScaffold(
            topBar = {
                WeaveTopBar(items.first { it.key == tab }.label, onBack = onBack, actions = { WeaveIconButton(Weave.icons.menu, "Open projects", { drawer = true }) })
            },
            bottomBar = { WeaveNavBar(items, tab, { tab = it }) },
        ) {
            WeaveTabScreens(tab) { shown ->
                Column(Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveText(items.first { it.key == shown }.label, style = Weave.type.headline)
                    WeaveText("Focus the field: the nav bar steps out of the keyboard's way.", color = Weave.colors.textSecondary)
                    WeaveTextField(note, { note = it }, placeholder = "Type something")
                }
            }
        }
    }
}

@Composable
private fun TransitionsDemo(onBack: () -> Unit) {
    // A real screen stack: system Back pops the detail first, then leaves the demo.
    val screens = rememberWeaveScreensState("list")
    var switched by rememberSaveable { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val reveal = rememberWeaveThemeRevealState()
    val scope = rememberCoroutineScope()
    val theme = Weave.theme
    // Opens in the mode the app is in; the globe switches to the opposite one and back.
    val appMode = Weave.mode
    val mode = if (!switched) appMode else if (appMode.isDark) theme.defaultLight else theme.defaultDark
    WeaveThemeReveal(reveal, Modifier.fillMaxSize()) {
        // The reveal circle shows the switch: colours change at once under it, with no cross-fade.
        WeaveTheme(theme, mode, animateColors = false) {
            // The demo's own mode decides the system bar icons while it is open.
            SystemBarsFollowMode()
            WeaveScaffold(
                topBar = {
                    WeaveTopBar(
                        "Transitions",
                        onBack = { if (!screens.pop()) onBack() },
                        actions = {
                            Box(Modifier.onGloballyPositioned { origin = it.boundsInRoot().center }) {
                                WeaveIconButton(
                                    if (mode.isDark) Weave.icons.sun else Weave.icons.moon,
                                    if (mode.isDark) "Switch to light mode" else "Switch to dark mode",
                                    { scope.launch { reveal.reveal(origin) { switched = !switched } } },
                                )
                            }
                        },
                    )
                },
            ) {
                WeaveScreens(screens, Modifier.fillMaxSize()) { shown ->
                    Column(Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4)) {
                        when (val task = sampleTasks.firstOrNull { it.id.toString() == shown }) {
                            null -> WeaveGroup {
                                sampleTasks.forEach { t ->
                                    item(t.id) { WeaveListRow(t.title, chevron = true, onClick = { screens.push(t.id.toString()) }) }
                                }
                            }
                            else -> {
                                WeaveText(task.title, style = Weave.type.headline)
                                WeaveText("Due ${task.due}", color = Weave.colors.textSecondary)
                                WeaveButton("Back", { screens.pop() }, kind = WeaveButtonKind.Secondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollDemo(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var chip by remember { mutableIntStateOf(0) }
    val chips = listOf("All", "Today", "Flagged", "Done")
    val rows = (1..40).map { "Item $it" }.filter { it.contains(query.trim(), ignoreCase = true) }
    WeaveScaffold(
        topBar = {
            WeaveTopBar("Library", onBack = onBack, search = { WeaveSearchField(query, { query = it }) })
        },
    ) {
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "chips", contentType = "chips") {
                WeaveChipRow(Modifier.animateWeaveItem(this, Weave.motion).padding(vertical = Weave.space.space3)) {
                    WeaveForEach(chips.indices.toList(), key = { it }) { i -> WeaveChip(chips[i], chip == i, { chip = i }) }
                }
            }
            items(rows, key = { it }, contentType = { "row" }) { WeaveListRow(it, Modifier.animateWeaveItem(this, Weave.motion)) }
        }
    }
}

@Composable
private fun OverlaysDemo(onBack: () -> Unit) {
    var sheet by remember { mutableStateOf(false) }
    var pages by remember { mutableStateOf(listOf("Share")) }
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    WeaveScaffold(topBar = { WeaveTopBar("Overlays", onBack = onBack) }) {
        Column(Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveButton("Sheet with a sub-page", { pages = listOf("Share"); sheet = true }, fullWidth = true)
            WeaveButton("Full-screen sheet", { full = true }, kind = WeaveButtonKind.Tonal, fullWidth = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                Box {
                    WeaveButton("Menu", { menu = true }, kind = WeaveButtonKind.Secondary)
                    WeaveMenu(menu, { menu = false }) {
                        WeaveMenuItem("Duplicate", { menu = false }, icon = Weave.icons.copy)
                        WeaveMenuItem("Move to…", { menu = false }, icon = Weave.icons.archive)
                        WeaveMenuItem("Delete", { menu = false }, icon = Weave.icons.delete, danger = true)
                    }
                }
                WeaveButton("Dialog", { dialog = true }, kind = WeaveButtonKind.Secondary)
                WeaveTooltip("Long-press shows this tip") { WeaveIconButton(Weave.icons.info, "About", {}) }
            }
        }
    }
    WeaveSheet(sheet, { sheet = false }, title = pages.last(), onBack = { pages = pages.dropLast(1) }.takeIf { pages.size > 1 }) {
        WeaveSheetPages(pages) { page ->
            when (page) {
                "Share" -> WeaveGroup {
                    item { WeaveListRow("Copy link", onClick = { sheet = false }) }
                    item { WeaveListRow("People with access", value = "3", chevron = true, onClick = { pages = pages + "People" }) }
                }
                else -> WeaveGroup {
                    listOf("Ada", "Grace", "Linus").forEach { name -> item(name) { WeaveListRow(name, value = "Can edit") } }
                }
            }
        }
    }
    // Typing belongs in a full-screen sheet, however short the form is.
    WeaveFullScreenSheet(full, { full = false }, "New project", "Create", { full = false }, actionEnabled = name.isNotBlank()) {
        WeaveTextField(name, { name = it }, label = "Name", placeholder = "Garden")
    }
    WeaveDialog(dialog, { dialog = false }, "Discard changes?", text = "Your edits to this task are lost.", confirmText = "Discard", onConfirm = { dialog = false }, danger = true)
}

@Composable
private fun MicroDemo(onBack: () -> Unit) {
    var on by remember { mutableStateOf(true) }
    var seg by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    var check by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(2) }
    var query by remember { mutableStateOf("") }
    WeaveScaffold(topBar = { WeaveTopBar("Micro-interactions", onBack = onBack) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveButton("Press and hold", {}, fullWidth = true)
            WeaveSearchField(query, { query = it }, placeholder = "Search tasks", collapsible = true)
            WeaveGroup {
                item { WeaveListRow("Switch thumb", trailing = { WeaveSwitch(on, { on = it }) }) }
                item { WeaveListRow("Checkbox", trailing = { WeaveCheckbox(check, { check = it }) }) }
                item { WeaveListRow("Stepper", trailing = { WeaveStepper(count, { count = it }) }) }
            }
            val ranges = listOf("Day", "Week", "Month")
            WeaveSegmented(ranges.indices.toList(), seg, { seg = it }, label = { ranges[it] })
            WeaveAccordion("Accordion chevron", open, { open = it }) { WeaveText("The chevron turns as the body grows.") }
            WeaveCopyButton("weave://share/42", label = "Copy link")
        }
    }
}
