package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.components.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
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

/** Every Weave component. `./gradlew newComponent` adds entries; the Phase 4 browser is built on this list. */
internal val catalogEntries: List<CatalogEntry> = listOf(
    CatalogEntry("WeaveText", WeaveCategory.Text) { WeaveText("The quick brown fox", style = Weave.type.title) },
    CatalogEntry("WeaveIcon", WeaveCategory.Display) { WeaveIcon(Weave.icons.search, contentDescription = "Search") },
    CatalogEntry("WeaveDivider", WeaveCategory.Layout) { WeaveDivider() },
    CatalogEntry("WeaveImage", WeaveCategory.Display) {
        WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.rowComfortable * 2))
    },
    CatalogEntry("WeaveVisible", WeaveCategory.Layout) { WeaveVisible("Shown while the value is set") { WeaveText(it) } },
    // Actions
    CatalogEntry("WeaveButton", WeaveCategory.Actions) { WeaveButton("Save", {}) },
    CatalogEntry("WeaveIconButton", WeaveCategory.Actions) { WeaveIconButton(Weave.icons.close, "Close", {}) },
    CatalogEntry("WeaveIconButtonPair", WeaveCategory.Actions) {
        WeaveIconButtonPair(WeaveIconAction(Weave.icons.thumbsUp, "Good") {}, WeaveIconAction(Weave.icons.thumbsDown, "Bad") {})
    },
    CatalogEntry("WeaveFab", WeaveCategory.Actions) { WeaveFab(Weave.icons.add, "New task", {}, text = "New task") },
    CatalogEntry("WeaveCopyButton", WeaveCategory.Actions) { WeaveCopyButton("npm install") },
    // Feedback
    CatalogEntry("WeaveProgressBar", WeaveCategory.Feedback) { WeaveProgressBar(0.6f) },
    CatalogEntry("WeaveProgressRing", WeaveCategory.Feedback) { WeaveProgressRing(0.42f) },
    CatalogEntry("WeaveSpinner", WeaveCategory.Feedback) { WeaveSpinner() },
    CatalogEntry("WeaveSkeleton", WeaveCategory.Feedback) { WeaveSkeleton(loading = true) { WeaveText("Loading title") } },
    CatalogEntry("WeaveThinking", WeaveCategory.Feedback) { WeaveThinking(verbs = listOf("Thinking", "Reading files", "Writing")) },
    CatalogEntry("WeaveEmptyState", WeaveCategory.Feedback) { WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check) },
    CatalogEntry("WeaveBanner", WeaveCategory.Feedback) { WeaveBanner("You're offline.", tone = WeaveTone.Warning, onDismiss = {}) },
    CatalogEntry("WeaveSnackbar", WeaveCategory.Feedback) { WeaveSnackbar("Task deleted", actionLabel = "Undo") },
    CatalogEntry("WeaveSnackbarHost", WeaveCategory.Feedback) { WeaveSnackbarHost(remember { WeaveSnackbarHostState() }) },
    CatalogEntry("WeaveTooltip", WeaveCategory.Feedback) { WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") } },
    // Lists & layout
    CatalogEntry("WeaveListRow", WeaveCategory.Layout) { WeaveListRow("Notifications", subtitle = "Daily at 9:00", chevron = true, onClick = {}) },
    CatalogEntry("WeaveGroup", WeaveCategory.Layout) { WeaveGroup { WeaveListRow("Account", chevron = true); WeaveListRow("Appearance", value = "System") } },
    CatalogEntry("WeaveSectionHeader", WeaveCategory.Layout) { WeaveSectionHeader("Recent", actionText = "See all", onAction = {}) },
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
    CatalogEntry("WeaveMetaChip", WeaveCategory.Display) { WeaveMetaChip("Dec 11", icon = Weave.icons.calendar) },
    CatalogEntry("WeaveCanvas", WeaveCategory.Layout) { WeaveCanvas { WeaveText("Panel content") } },
    CatalogEntry("WeaveSwipeActions", WeaveCategory.Layout) {
        WeaveSwipeActions(endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") {}) { WeaveListRow("Swipe me") }
    },
    CatalogEntry("WeaveReorderableList", WeaveCategory.Layout) {
        var items by remember { mutableStateOf(listOf("One", "Two", "Three")) }
        WeaveReorderableList(items, { it }, { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } }, Modifier.height(Weave.space.space18 * 3)) { item, _ ->
            WeaveListRow(item)
        }
    },
    CatalogEntry("WeavePullToRefresh", WeaveCategory.Layout) { WeavePullToRefresh(refreshing = false, onRefresh = {}) { WeaveText("Pull me") } },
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
    CatalogEntry("WeaveSearchField", WeaveCategory.Inputs) {
        var q by remember { mutableStateOf("") }
        WeaveSearchField(q, { q = it }, collapsible = true)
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
    CatalogEntry("WeaveChipRow", WeaveCategory.Inputs) { WeaveChipRow { WeaveChip("All", true, {}); WeaveChip("Open", false, {}) } },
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
    CatalogEntry("WeaveDropdownField", WeaveCategory.Inputs) { WeaveDropdownField("Weekly", {}, label = "Repeat") },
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
    CatalogEntry("WeaveOptionSheet", WeaveCategory.Overlays) {
        OverlayDemo("Choose language") { open, close -> WeaveOptionSheet(open, close, "Language", listOf("English", "Tamil"), "English", { close() }, { it }) }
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
    CatalogEntry("WeaveMenuItem", WeaveCategory.Overlays) { WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true) },
    // Navigation
    CatalogEntry("WeaveTopBar", WeaveCategory.Navigation) { WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}) },
    CatalogEntry("WeaveNavBar", WeaveCategory.Navigation) {
        var i by remember { mutableIntStateOf(0) }
        WeaveNavBar(listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming")), i, { i = it })
    },
    CatalogEntry("WeaveTabs", WeaveCategory.Navigation) {
        var i by remember { mutableIntStateOf(0) }
        WeaveTabs(listOf("Open", "Done"), i, { i = it })
    },
    CatalogEntry("WeaveDrawer", WeaveCategory.Navigation) {
        var open by remember { mutableStateOf(false) }
        WeaveDrawer(open, { open = it }, { WeaveText("Projects") }, Modifier.height(Weave.space.space18 * 4)) { WeaveButton("Open drawer", { open = true }) }
    },
    CatalogEntry("WeaveScaffold", WeaveCategory.Navigation) {
        WeaveScaffold(Modifier.height(Weave.space.space18 * 4), topBar = { WeaveTopBar("Today") }) { WeaveText("Content") }
    },
    // Data
    CatalogEntry("WeaveLineChart", WeaveCategory.Display) { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)))) },
    CatalogEntry("WeaveBarChart", WeaveCategory.Display) { WeaveBarChart(listOf(3f, 5f, 2f), listOf("M", "T", "W")) },
    CatalogEntry("WeaveStackedBar", WeaveCategory.Display) { WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f))) },
    CatalogEntry("WeaveSparkline", WeaveCategory.Display) { WeaveSparkline(listOf(1f, 3f, 2f, 5f)) },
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
