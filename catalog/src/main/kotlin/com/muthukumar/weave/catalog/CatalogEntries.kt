package com.muthukumar.weave.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.*
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveRollingNumber
import com.muthukumar.weave.components.WeaveSnackbarHostState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
// weave:catalog-imports (newComponent adds imports above this line)

/** One component in the catalog app. */
internal class CatalogEntry(val name: String, val category: WeaveCategory, val content: @Composable () -> Unit)

/** A button that opens an overlay demo; [overlay] gets whether it is open and how to close it. */
@Composable
private fun OverlayDemo(label: String, overlay: @Composable (open: Boolean, close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    WeaveButton(label, { open = true }, kind = WeaveButtonKind.Secondary)
    overlay(open) { open = false }
}

/**
 * A small phone screen for screen-level demos (scaffold, bars, drawer): the screen's own ground, rounded,
 * with the device's system bars taken out so the demo is not padded by the real status bar.
 */
@Composable
private fun ScreenFrame(height: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .consumeWindowInsets(WindowInsets.systemBars)
            .clip(Weave.shapes.container)
            .background(Weave.colors.background)
            .border(Dp.Hairline, Weave.colors.border, Weave.shapes.container),
    ) { content() }
}

/** A menu-like card to show menu items on, as they sit inside a [WeaveMenu]. */
@Composable
private fun MenuCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .width(Weave.space.space18 * 3)
            .clip(Weave.shapes.container)
            .background(Weave.colors.surfaceOverlay)
            .border(Dp.Hairline, Weave.colors.border, Weave.shapes.container)
            .padding(Weave.space.space1),
        content = content,
    )
}

/** How long the pull-to-refresh demo pretends to load. */
private const val REFRESH_DEMO_MS = 1_200L

/** Every Weave component. `./gradlew newComponent` adds entries; the Phase 4 browser is built on this list. */
internal val catalogEntries: List<CatalogEntry> = listOf(
    CatalogEntry("WeaveText", WeaveCategory.Text) { WeaveText("The quick brown fox", style = Weave.type.title) },
    CatalogEntry("WeaveRollingNumber", WeaveCategory.Text) {
        var count by remember { mutableIntStateOf(1198) }
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            WeaveRollingNumber("%,d".format(count))
            WeaveButton("Add 3", { count += 3 }, kind = WeaveButtonKind.Secondary)
        }
    },
    CatalogEntry("WeaveIcon", WeaveCategory.Display) { WeaveIcon(Weave.icons.search, contentDescription = "Search") },
    CatalogEntry("WeaveDivider", WeaveCategory.Layout) { WeaveDivider() },
    CatalogEntry("WeaveImage", WeaveCategory.Display) {
        WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.rowComfortable * 2))
    },
    CatalogEntry("WeaveVisible", WeaveCategory.Layout) { WeaveVisible("Shown while the value is set") { WeaveText(it) } },
    // Actions
    CatalogEntry("WeaveButton", WeaveCategory.Actions) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
            WeaveButton("Save", {})
            WeaveButton("Small", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small)
            WeaveButton("Add", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small, icon = Weave.icons.add)
            WeaveButton("Empty", {}, kind = WeaveButtonKind.DangerText, size = WeaveButtonSize.Small)
        }
    },
    CatalogEntry("WeaveIconButton", WeaveCategory.Actions) { WeaveIconButton(Weave.icons.close, "Close", {}) },
    CatalogEntry("WeaveIconButtonPair", WeaveCategory.Actions) {
        WeaveIconButtonPair(WeaveIconAction(Weave.icons.thumbsUp, "Good") {}, WeaveIconAction(Weave.icons.thumbsDown, "Bad") {})
    },
    CatalogEntry("WeaveFab", WeaveCategory.Actions) { WeaveFab(Weave.icons.add, "New task", {}, text = "New task") },
    CatalogEntry("WeaveCopyButton", WeaveCategory.Actions) { WeaveCopyButton("npm install") },
    // Feedback
    CatalogEntry("WeaveProgressBar", WeaveCategory.Feedback) { WeaveProgressBar(0.6f) },
    CatalogEntry("WeaveProgressRing", WeaveCategory.Feedback) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressRing(0.42f)
            WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
        }
    },
    CatalogEntry("WeaveSpinner", WeaveCategory.Feedback) { WeaveSpinner() },
    CatalogEntry("WeaveSkeleton", WeaveCategory.Feedback) { WeaveSkeleton(loading = true) { WeaveText("Loading title") } },
    CatalogEntry("WeaveThinking", WeaveCategory.Feedback) { WeaveThinking(verbs = listOf("Thinking", "Reading files", "Writing")) },
    CatalogEntry("WeaveEmptyState", WeaveCategory.Feedback) { WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check) },
    CatalogEntry("WeaveBanner", WeaveCategory.Feedback) { WeaveBanner("You're offline.", tone = WeaveTone.Warning, onDismiss = {}) },
    CatalogEntry("WeaveSnackbar", WeaveCategory.Feedback) { WeaveSnackbar("Task deleted", actionLabel = "Undo") },
    CatalogEntry("WeaveSnackbarHost", WeaveCategory.Feedback) { WeaveSnackbarHost(remember { WeaveSnackbarHostState() }) },
    CatalogEntry("WeaveTooltip", WeaveCategory.Feedback) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTooltip("Pin to top") { WeaveIconButton(Weave.icons.pin, "Pin", {}) }
            WeaveText("Long-press the pin", style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
    },
    // Lists & layout
    CatalogEntry("WeaveListRow", WeaveCategory.Layout) {
        var priority by remember { mutableStateOf("Must") }
        Column {
            WeaveListRow("Notifications", subtitle = "Daily at 9:00", chevron = true, onClick = {})
            WeaveListRow("Add deadline", quiet = true, chevron = true, onClick = {})
            listOf("Must", "Should").forEach { WeaveListRow(it, selected = priority == it, onClick = { priority = it }) }
        }
    },
    CatalogEntry("WeaveGroup", WeaveCategory.Layout) { WeaveGroup { item { WeaveListRow("Account", chevron = true) }; item { WeaveListRow("Appearance", value = "System") } } },
    CatalogEntry("WeaveDetailGroup", WeaveCategory.Layout) {
        WeaveDetailGroup {
            row("Issuer", "HDFC Bank")
            row("Account number", "•••• 9012", mono = true)
            row("IFSC", "HDFC0000123", mono = true)
        }
    },
    CatalogEntry("WeaveDetailRow", WeaveCategory.Layout) { WeaveDetailRow("Expiry", "08/29", mono = true) },
    CatalogEntry("WeaveSectionHeader", WeaveCategory.Layout) {
        Column {
            WeaveSectionHeader("Recent", actionText = "See all", onAction = {}, trailing = { WeaveText("12") })
            WeaveSectionHeader("3 from earlier", color = Weave.colors.danger)
            WeaveSectionHeader("Tap to open", onClick = {})
        }
    },
    CatalogEntry("WeaveFootnote", WeaveCategory.Layout) { WeaveFootnote("Notifications arrive at most once an hour.") },
    CatalogEntry("WeaveCard", WeaveCategory.Layout) { WeaveCard { WeaveText("Weekly review", style = Weave.type.title) } },
    CatalogEntry("WeaveThumbnailCard", WeaveCategory.Layout) { WeaveThumbnailCard("Plan", meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) } },
    CatalogEntry("WeaveAccordion", WeaveCategory.Layout) {
        var open by remember { mutableStateOf(false) }
        WeaveAccordion("Week 1", open, { open = it }, progress = 0.5f) { WeaveText("Read chapter 1") }
    },
    CatalogEntry("WeaveDisclosureRow", WeaveCategory.Layout) {
        var open by remember { mutableStateOf(false) }
        WeaveDisclosureRow("Ran 4 commands", open, { open = it }) { WeaveInlineCode("git status") }
    },
    CatalogEntry("WeaveStatRow", WeaveCategory.Display) { WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d"))) },
    CatalogEntry("WeaveMetaChip", WeaveCategory.Display) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
            WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.danger)
        }
    },
    CatalogEntry("WeaveCanvas", WeaveCategory.Layout) {
        // The panel sits on the app's background, under a screen's header.
        ScreenFrame(Weave.space.space18 * 3) {
            Column(Modifier.fillMaxSize().padding(top = Weave.space.space8)) {
                WeaveCanvas(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        WeaveText("Panel content", style = Weave.type.titleSmall)
                        WeaveText("Scrolls inside the rounded panel.", style = Weave.type.callout, color = Weave.colors.textSecondary)
                    }
                }
            }
        }
    },
    CatalogEntry("WeaveSwipeActions", WeaveCategory.Layout) {
        WeaveSwipeActions(endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") {}) { WeaveListRow("Swipe me") }
    },
    CatalogEntry("WeaveReorderableList", WeaveCategory.Layout) {
        var items by remember { mutableStateOf(listOf("One", "Two", "Three")) }
        WeaveReorderableList(items, { it }, { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } }, Modifier.height(Weave.space.space18 * 3)) { item, _ ->
            WeaveListRow(item)
        }
    },
    CatalogEntry("WeavePullToRefresh", WeaveCategory.Layout) {
        var refreshing by remember { mutableStateOf(false) }
        var round by remember { mutableIntStateOf(1) }
        LaunchedEffect(refreshing) {
            if (refreshing) {
                delay(REFRESH_DEMO_MS)
                round++
                refreshing = false
            }
        }
        WeavePullToRefresh(refreshing, onRefresh = { refreshing = true }, Modifier.height(Weave.space.space18 * 3)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(listOf("Pull down to refresh", "Refreshed $round×", "Third row"), key = { it }, contentType = { "row" }) { row ->
                    WeaveListRow(row, Modifier.animateWeaveItem(this, Weave.motion))
                }
            }
        }
    },
    // Display
    CatalogEntry("WeaveBadge", WeaveCategory.Display) { WeaveBadge("Beta", tone = WeaveTone.Accent) },
    CatalogEntry("WeaveAvatar", WeaveCategory.Display) { WeaveAvatar("Ada Lovelace") },
    CatalogEntry("WeaveIconTile", WeaveCategory.Display) { WeaveIconTile(Weave.icons.calendar) },
    CatalogEntry("WeaveInlineCode", WeaveCategory.Text) { WeaveInlineCode("weaveCheck") },
    CatalogEntry("WeaveLink", WeaveCategory.Text) { WeaveLink("Learn more", {}, external = true) },
    CatalogEntry("WeaveCodeBlock", WeaveCategory.Text) { WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin") },
    CatalogEntry("WeaveMarkdown", WeaveCategory.Text) { WeaveMarkdown("## Plan\nShip **wave 1**.\n- icons\n- buttons") },
    CatalogEntry("WeaveCarousel", WeaveCategory.Display) { WeaveCarousel(rememberPagerState { 3 }) { WeaveCard { WeaveText("Card ${it + 1}") } } },
    CatalogEntry("WeavePageDots", WeaveCategory.Display) { WeavePageDots(count = 4, current = 1) },
    // Inputs
    CatalogEntry("WeaveTextField", WeaveCategory.Inputs) {
        var text by remember { mutableStateOf("") }
        WeaveTextField(text, { text = it }, label = "Title", placeholder = "What needs doing?", error = "At least 3 letters".takeIf { text.length in 1..2 })
    },
    CatalogEntry("WeaveInlineTextField", WeaveCategory.Inputs) {
        var title by remember { mutableStateOf("Water the plants") }
        var notes by remember { mutableStateOf("") }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveInlineTextField(title, { title = it }, placeholder = "Title", style = Weave.type.headline, singleLine = false)
            WeaveInlineTextField(notes, { notes = it }, placeholder = "Notes", singleLine = false, minLines = 3)
        }
    },
    CatalogEntry("WeaveSearchField", WeaveCategory.Inputs) {
        var q by remember { mutableStateOf("") }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSearchField(q, { q = it }, collapsible = true)
            WeaveSearchField(q, { q = it }, placeholder = "Type here")
            WeaveSearchField(onClick = {}, placeholder = "Opens a search screen")
        }
    },
    CatalogEntry("WeaveSwitch", WeaveCategory.Inputs) {
        var on by remember { mutableStateOf(true) }
        WeaveSwitch(on, { on = it })
    },
    CatalogEntry("WeaveCheckbox", WeaveCategory.Inputs) {
        var on by remember { mutableStateOf(false) }
        WeaveCheckbox(on, { on = it }, label = "Don't ask again")
    },
    CatalogEntry("WeaveRadioList", WeaveCategory.Inputs) {
        var pick by remember { mutableStateOf("System") }
        WeaveRadioList(listOf("Light", "Dark", "System"), pick, { pick = it }, { it })
    },
    CatalogEntry("WeaveChip", WeaveCategory.Inputs) {
        var on by remember { mutableStateOf(false) }
        WeaveChip("Today", on, { on = !on })
    },
    CatalogEntry("WeaveChipRow", WeaveCategory.Inputs) {
        // Single choice: tapping a chip hands the selection over (one owner, never two lit at once).
        var picked by remember { mutableIntStateOf(0) }
        WeaveChipRow(singleChoice = true) {
            listOf("All", "Open", "Done", "Flagged").forEachIndexed { i, label -> WeaveChip(label, picked == i, { picked = i }) }
        }
    },
    CatalogEntry("WeaveSegmented", WeaveCategory.Inputs) {
        var i by remember { mutableIntStateOf(0) }
        WeaveSegmented(listOf("Day", "Week", "Month"), i, { i = it })
    },
    CatalogEntry("WeaveSlider", WeaveCategory.Inputs) {
        var v by remember { mutableFloatStateOf(0.4f) }
        WeaveSlider(v, { v = it })
    },
    CatalogEntry("WeaveStepper", WeaveCategory.Inputs) {
        var n by remember { mutableIntStateOf(3) }
        WeaveStepper(n, { n = it })
    },
    CatalogEntry("WeaveDropdownField", WeaveCategory.Inputs) {
        var repeat by remember { mutableStateOf("Weekly") }
        var open by remember { mutableStateOf(false) }
        Box {
            WeaveDropdownField(repeat, { open = true }, label = "Repeat")
            WeaveMenu(open, { open = false }, matchAnchorWidth = true) {
                listOf("Never", "Daily", "Weekly", "Monthly").forEach { WeaveMenuItem(it, { repeat = it; open = false }, selected = it == repeat) }
            }
        }
    },
    CatalogEntry("WeaveDayPicker", WeaveCategory.Inputs) {
        var days by remember { mutableStateOf(setOf(DayOfWeek.MONDAY)) }
        WeaveDayPicker(days, { days = it })
    },
    CatalogEntry("WeaveSwatchPicker", WeaveCategory.Inputs) {
        var i by remember { mutableIntStateOf(0) }
        WeaveSwatchPicker(listOf(WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)), WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent))), i, { i = it })
    },
    CatalogEntry("WeaveDatePicker", WeaveCategory.Inputs) { OverlayDemo("Pick a date") { open, close -> WeaveDatePicker(open, close, { close() }) } },
    CatalogEntry("WeaveTimePicker", WeaveCategory.Inputs) { OverlayDemo("Pick a time") { open, close -> WeaveTimePicker(open, close, { _, _ -> close() }) } },
    CatalogEntry("WeaveComposer", WeaveCategory.Inputs) {
        var text by remember { mutableStateOf("") }
        WeaveComposer(text, { text = it }, { text = "" }, onVoice = {}, onAdd = {})
    },
    // Overlays
    CatalogEntry("WeaveSheet", WeaveCategory.Overlays) { OverlayDemo("Open sheet") { open, close -> WeaveSheet(open, close, title = "Sort by") { WeaveText("Due date") } } },
    CatalogEntry("WeaveSheetPages", WeaveCategory.Overlays) {
        var stack by remember { mutableStateOf(listOf("Settings")) }
        WeaveSheetPages(stack) { page -> WeaveListRow(page, chevron = stack.size == 1, onClick = { stack = if (stack.size == 1) stack + "Theme" else listOf("Settings") }) }
    },
    CatalogEntry("WeaveFullScreenSheet", WeaveCategory.Overlays) {
        OverlayDemo("New task") { open, close ->
            var title by remember { mutableStateOf("") }
            WeaveFullScreenSheet(
                open, close, "New task", "Create", close, actionEnabled = title.isNotBlank(),
                bottomBar = { WeaveButton("Save & new", { title = "" }, kind = WeaveButtonKind.Secondary, enabled = title.isNotBlank(), fullWidth = true) },
            ) {
                WeaveInlineTextField(title, { title = it }, placeholder = "What needs doing?", style = Weave.type.title, singleLine = false)
            }
        }
    },
    CatalogEntry("WeaveOptionSheet", WeaveCategory.Overlays) {
        OverlayDemo("Choose language") { open, close ->
            var language by remember { mutableStateOf("English") }
            WeaveOptionSheet(open, close, "Language", listOf("English", "Tamil"), language, { language = it; close() }, { it })
        }
    },
    CatalogEntry("WeaveDialog", WeaveCategory.Overlays) {
        OverlayDemo("Delete project") { open, close -> WeaveDialog(open, close, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = close, danger = true) }
    },
    CatalogEntry("WeaveMenu", WeaveCategory.Overlays) {
        var open by remember { mutableStateOf(false) }
        Box {
            WeaveIconButton(Weave.icons.more, "More", { open = true })
            WeaveMenu(open, { open = false }) { WeaveMenuItem("Rename", { open = false }, icon = Weave.icons.edit) }
        }
    },
    CatalogEntry("WeaveMenuItem", WeaveCategory.Overlays) {
        MenuCard {
            WeaveMenuItem("Last opened", {}, icon = Weave.icons.clock, selected = true)
            WeaveMenuItem("Last edited", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
        }
    },
    // Navigation
    CatalogEntry("WeaveTopBar", WeaveCategory.Navigation) {
        ScreenFrame(Weave.space.space18 * 2) {
            WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
        }
    },
    CatalogEntry("WeaveNavBar", WeaveCategory.Navigation) {
        var i by remember { mutableIntStateOf(0) }
        ScreenFrame(Weave.space.space18 + Weave.space.space4) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                WeaveNavBar(
                    listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming", WeaveNavBadge.Count(3)), WeaveNavItem(Weave.icons.search, "Search")),
                    i,
                    { i = it },
                )
            }
        }
    },
    CatalogEntry("WeaveTabs", WeaveCategory.Navigation) {
        var i by remember { mutableIntStateOf(0) }
        WeaveTabs(listOf("Open", "Done"), i, { i = it })
    },
    CatalogEntry("WeaveDrawer", WeaveCategory.Navigation) {
        var open by remember { mutableStateOf(false) }
        ScreenFrame(Weave.space.space18 * 5) {
            WeaveDrawer(
                open,
                { open = it },
                {
                    WeaveText("Projects", style = Weave.type.titleSmall, modifier = Modifier.padding(bottom = Weave.space.space2))
                    WeaveListRow("Inbox", onClick = { open = false })
                    WeaveListRow("Work", onClick = { open = false })
                    WeaveListRow("Home", onClick = { open = false })
                },
            ) {
                Column(Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveIconButton(Weave.icons.menu, "Open drawer", { open = true })
                    WeaveText("Inbox", style = Weave.type.headline)
                    WeaveText("Tap the menu button: the drawer slides in and pushes this screen aside.", color = Weave.colors.textSecondary)
                }
            }
        }
    },
    CatalogEntry("WeaveScaffold", WeaveCategory.Navigation) {
        ScreenFrame(Weave.space.space18 * 5) {
            val snackbar = remember { WeaveSnackbarHostState() }
            val scope = rememberCoroutineScope()
            WeaveScaffold(
                topBar = { WeaveTopBar("Today", largeTitle = true) },
                floatingAction = { WeaveFab(Weave.icons.add, "Add", { scope.launch { snackbar.show("Task added", "Undo") } }) },
                snackbarHostState = snackbar,
            ) {
                Column(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                    WeaveGroup { item { WeaveListRow("Plan the week") }; item { WeaveListRow("Call the bank") } }
                }
            }
        }
    },
    // Data
    CatalogEntry("WeaveLineChart", WeaveCategory.Display) { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)))) },
    CatalogEntry("WeaveBarChart", WeaveCategory.Display) { WeaveBarChart(listOf(3f, 5f, 2f), listOf("M", "T", "W")) },
    CatalogEntry("WeaveStackedBar", WeaveCategory.Display) { WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f))) },
    CatalogEntry("WeaveSparkline", WeaveCategory.Display) {
        WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 7f, 6f, 9f), Modifier.fillMaxWidth().height(Weave.space.space10))
    },
    CatalogEntry("WeaveHeatmap", WeaveCategory.Display) { WeaveHeatmap(List(28) { (it % 5) / 4f }, columns = 7) },
    CatalogEntry("WeaveCalendarMonth", WeaveCategory.Display) {
        var day by remember { mutableStateOf(LocalDate.now()) }
        WeaveCalendarMonth(YearMonth.from(day), selected = day, onSelect = { day = it })
    },
    // Patterns
    CatalogEntry("WeaveOnboardingPage", WeaveCategory.Layout) {
        WeaveOnboardingPage("Plan your day", "Get started", {}, Modifier.height(Weave.space.space18 * 6), bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance")))
    },
    CatalogEntry("WeaveThemeReveal", WeaveCategory.Layout) { WeaveThemeReveal(rememberWeaveThemeRevealState()) { WeaveText("Theme switches grow from the tap") } },
    // weave:catalog-entries (newComponent adds entries above this line)
)
