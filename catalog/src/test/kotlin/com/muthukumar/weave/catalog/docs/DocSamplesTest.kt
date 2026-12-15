package com.muthukumar.weave.catalog.docs

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveSortDirection
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.components.*
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.templates.WeaveAuthScreen
import com.muthukumar.weave.templates.WeaveDatedListScreen
import com.muthukumar.weave.templates.WeaveLockScreen
import com.muthukumar.weave.templates.WeaveSettingsScreen
import java.io.File
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Keeps the guide pages and their samples together: every Kotlin block in docs/patterns,
 * docs/choosing.md and docs/using-weave.md is compiled code in this file, every Weave name on
 * those pages is a real component, template or foundation name, and every component and
 * template is linked from at least one page.
 */
class DocSamplesTest {

    @Test
    fun everySampleOnThePagesIsCompiledHere() {
        val here = normalize(sourceFile().readText(Charsets.UTF_8))
        var checked = 0
        for (page in guidePages()) {
            for (block in kotlinBlocks(page.readText(Charsets.UTF_8))) {
                checked++
                val first = block.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                assertTrue(
                    "${page.name}: this kotlin block is not compiled in DocSamplesTest.kt: $first",
                    here.contains(normalize(block)),
                )
            }
        }
        assertTrue("no kotlin samples found on the pages", checked > 0)
    }

    @Test
    fun everyWeaveNameOnThePagesExists() {
        val known = HashSet<String>()
        // components.json holds every component and template, and the types their APIs mention.
        known += weaveNamesIn(componentsJson().readText(Charsets.UTF_8))
        for (file in foundationSources()) known += weaveNamesIn(file.readText(Charsets.UTF_8))
        known += MERGING_NOW
        for (page in guidePages()) {
            for (name in weaveNamesIn(page.readText(Charsets.UTF_8))) {
                assertTrue("${page.name}: $name is not a component, template or foundation name", name in known)
            }
        }
    }

    @Test
    fun everyComponentAndTemplateIsLinked() {
        val pages = guidePages().joinToString("\n") { it.readText(Charsets.UTF_8) }
        val missing = componentNames().filterNot { pages.contains(it) }
        assertTrue("not linked from any page: ${missing.joinToString()}", missing.isEmpty())
    }
}

// The four names the brief allows while their packages are merged; remove them when the merge lands.
private val MERGING_NOW = setOf("WeaveSearchBar", "WeaveOnboardingFlow", "WeaveLaunchScreen", "WeavePermissionScreen")

private fun normalize(text: String): String = text.filterNot { it.isWhitespace() }

private fun kotlinBlocks(text: String): List<String> =
    Regex("```kotlin\\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(text).map { it.groupValues[1] }.toList()

private fun weaveNamesIn(text: String): List<String> =
    Regex("\\bWeave[A-Z][A-Za-z0-9]*").findAll(text).map { it.value }.toList()

private fun componentNames(): List<String> =
    Regex("\"name\":\\s*\"(Weave[A-Za-z0-9]+)\"")
        .findAll(componentsJson().readText(Charsets.UTF_8))
        .map { it.groupValues[1] }
        .distinct()
        .toList()

private fun guidePages(): List<File> {
    val docs = repoFile("docs")
    val patternPages = File(docs, "patterns").listFiles { file -> file.isFile && file.extension == "md" }
        .orEmpty()
        .sortedBy { it.name }
    return patternPages + listOf(File(docs, "choosing.md"), File(docs, "using-weave.md"))
}

private fun componentsJson(): File = repoFile("docs/components.json")

private fun foundationSources(): List<File> =
    repoFile("foundation/src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

private fun sourceFile(): File = repoFile("catalog/src/test/kotlin/com/muthukumar/weave/catalog/docs/DocSamplesTest.kt")

private fun repoFile(path: String): File =
    listOf(File(path), File("../$path")).firstOrNull { it.exists() }
        ?: error("$path not found from ${File(".").absolutePath}")

// ---- The samples. One private composable per page; the page holds the same code. ----

/** docs/patterns/app-shell.md */
@Composable
private fun AppShellSample() {
    var tab by remember { mutableStateOf("today") }
    val narrow = Weave.window.width == WeaveWidthClass.Compact
    val destinations = listOf(
        WeaveNavItem("today", "Today", Weave.icons.check),
        WeaveNavItem("inbox", "Inbox", Weave.icons.inbox),
        WeaveNavItem("settings", "Settings", Weave.icons.settings),
    )
    WeaveScaffold(
        topBar = { WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true) },
        bottomBar = { if (narrow) WeaveNavBar(destinations, tab, { tab = it }) },
        navRail = { if (!narrow) WeaveNavRail(destinations, tab, { tab = it }) },
    ) {
        WeaveGroup {
            item { WeaveListRow("Plan the week", subtitle = "Monday", chevron = true, onClick = {}) }
            item { WeaveListRow("Call the bank", subtitle = "Today", chevron = true, onClick = {}) }
        }
    }
}

/** docs/patterns/choosing-an-overlay.md */
@Composable
private fun OverlayChoiceSample() {
    var filtersOpen by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Tasks",
                actions = {
                    WeaveIconButton(Weave.icons.sliders, "Filters", { filtersOpen = true })
                    WeaveIconButton(Weave.icons.add, "New task", { editorOpen = true })
                },
            )
        },
    ) {
        WeaveListRow("Pay the electricity bill", subtitle = "Due today", onClick = { deleteOpen = true })
    }
    WeaveSheet(filtersOpen, { filtersOpen = false }, title = "Filters") {
        WeaveChipRow {
            WeaveChip("Overdue", selected = true, onClick = {})
            WeaveChip("This week", selected = false, onClick = {})
        }
        WeaveButton("Show results", { filtersOpen = false }, fullWidth = true)
    }
    WeaveFullScreenSheet(editorOpen, { editorOpen = false }, "New task", "Save", { editorOpen = false }) {
        WeaveTextField("", {}, label = "Title")
    }
    WeaveDialog(
        deleteOpen,
        { deleteOpen = false },
        "Delete task?",
        text = "This cannot be undone.",
        confirmText = "Delete",
        onConfirm = { deleteOpen = false },
        danger = true,
    )
}

/** docs/patterns/choosing-a-transition.md */
@Composable
private fun TransitionSample() {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf("Address", "Payment", "Review")
    val motion = Weave.motion
    Column {
        WeaveSegmented(steps, steps[step], { step = steps.indexOf(it) }, label = { it })
        AnimatedContent(
            targetState = step,
            transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) },
            label = "checkout-step",
        ) { index ->
            WeaveCard { WeaveText(steps[index], style = Weave.type.title) }
        }
    }
}

/** docs/patterns/selection-mode.md */
@Composable
private fun SelectionModeSample() {
    val messages = remember { listOf("Design review", "Weekly invoice", "Trip to Chennai") }
    val selection = rememberWeaveSelectionState<String>()
    Column {
        WeaveTopBar(
            "Inbox",
            selection = if (selection.active) {
                WeaveTopBarSelection(
                    count = selection.count,
                    onClear = { selection.clear() },
                    actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", { selection.clear() })),
                    onSelectAll = { selection.selectAll(messages) },
                )
            } else {
                null
            },
        )
        messages.forEach { message ->
            WeaveListRow(
                message,
                checked = selection.isSelected(message).takeIf { selection.active },
                onClick = { if (selection.active) selection.toggle(message) else selection.select(message) },
                onLongClick = {
                    selection.enter()
                    selection.select(message)
                },
            )
        }
        if (selection.active) {
            WeaveSelectionBar(
                count = selection.count,
                onClear = { selection.clear() },
                actions = listOf(WeaveIconAction(Weave.icons.delete, "Delete", { selection.clear() })),
            )
        }
    }
}

/** docs/patterns/create-edit-delete-with-undo.md */
@Composable
private fun UndoDeleteSample() {
    var tasks by remember { mutableStateOf(listOf("Pay rent", "Book the cab", "Buy milk")) }
    var deleted by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(deleted) {
        if (deleted != null) {
            delay(Weave.timing.snackbarLong)
            deleted = null
        }
    }
    Column {
        WeaveGroup {
            tasks.forEach { task ->
                item(key = task) {
                    WeaveSwipeActions(
                        endActions = listOf(
                            WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) {
                                tasks = tasks - task
                                deleted = task
                            },
                        ),
                    ) {
                        WeaveListRow(task, onClick = {})
                    }
                }
            }
        }
        WeaveVisible(deleted) { task ->
            WeaveSnackbar(
                message = "Task deleted",
                actionLabel = "Undo",
                onAction = {
                    tasks = tasks + task
                    deleted = null
                },
            )
        }
    }
}

/** docs/patterns/validation.md */
@Composable
private fun ValidationSample() {
    val form = rememberWeaveFormState()
    val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
    val phone = form.field("phone") { if (it.count { ch -> ch.isDigit() } != 10) "Enter a 10-digit mobile number" else null }
    WeaveForm(form) {
        WeaveTextField(
            email.value,
            { email.value = it },
            Modifier.weaveFormField(email),
            label = "Email",
            error = email.error,
        )
        WeaveTextField(
            phone.value,
            { phone.value = it },
            Modifier.weaveFormField(phone),
            label = "Mobile number",
            placeholder = "98765 43210",
            error = phone.error,
        )
        WeaveButton("Save", { form.validateAll() })
    }
}

/** docs/patterns/loading-content-empty-error.md */
@Composable
private fun LoadStatesSample() {
    var state by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading) }
    Column {
        when (val current = state) {
            WeaveLoadState.Idle -> WeaveText("Nothing loaded yet.")
            WeaveLoadState.Loading -> WeaveSkeleton(loading = true) { WeaveListRow("Plan the week") }
            is WeaveLoadState.Error -> WeaveErrorState(
                title = "Couldn't load your tasks",
                message = current.message,
                retryText = "Try again",
                onRetry = { state = WeaveLoadState.Loading },
            )
            WeaveLoadState.End -> WeaveEmptyState(
                title = "No tasks yet",
                message = "Tasks you add show up here.",
                icon = Weave.icons.check,
                actionText = "Add a task",
                onAction = {},
            )
        }
        WeaveButton("Load again", { state = WeaveLoadState.Loading }, kind = WeaveButtonKind.Text)
    }
}

/** docs/patterns/paging.md */
@Composable
private fun PagingSample() {
    val invoices = remember { (1..40).map { "Invoice $it" } }
    var loaded by remember { mutableIntStateOf(8) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(800)
            loaded = (loaded + 8).coerceAtMost(invoices.size)
            loading = false
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(invoices.take(loaded), key = { it }) { invoice ->
            WeaveListRow(invoice, subtitle = "₹1,200", onClick = {})
        }
        item {
            when {
                loaded == invoices.size -> WeaveText(
                    "That's everything.",
                    Modifier.padding(Weave.space.space3),
                    style = Weave.type.caption,
                    color = Weave.colors.textSecondary,
                )
                loading -> WeaveSpinner(Modifier.padding(Weave.space.space3))
                else -> WeaveButton("Load more", { loading = true }, kind = WeaveButtonKind.Secondary, fullWidth = true)
            }
        }
    }
}

/** docs/patterns/pull-to-refresh-and-stale-data.md */
@Composable
private fun PullToRefreshSample() {
    var refreshing by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf(listOf("₹1,240 · Electricity", "₹450 · Groceries")) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(800)
            rows = rows + "₹2,000 · Rent"
            refreshing = false
        }
    }
    WeavePullToRefresh(refreshing, onRefresh = { refreshing = true }) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows, key = { it }) { row -> WeaveListRow(row, onClick = {}) }
        }
    }
}

/** docs/patterns/offline.md */
@Composable
private fun OfflineSample() {
    var online by remember { mutableStateOf(false) }
    var pending by remember { mutableIntStateOf(2) }
    Column {
        if (!online) {
            WeaveBanner(
                message = "Changes are saved on this device and sync when you reconnect.",
                title = "You're offline",
                tone = WeaveTone.Warning,
                actionText = "Retry",
                onAction = { online = true },
            )
        }
        WeaveSyncIndicator(
            state = if (online) WeaveSyncState.Synced else WeaveSyncState.Offline,
            pendingCount = pending,
        )
        WeaveListRow("Pay the electricity bill", value = "₹1,240", onClick = { pending++ })
    }
}

/** docs/patterns/search.md */
@Composable
private fun SearchSample() {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("All") }
    val tasks = remember { listOf("Water the plants", "Water the balcony", "Book the van", "Buy milk") }
    val results = tasks.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    Column {
        WeaveSearchField(query, { query = it }, placeholder = "Search tasks", onSearch = {})
        WeaveSearchScopes(
            scopes = listOf("All", "Tasks", "Notes"),
            selected = scope,
            onSelect = { scope = it },
            label = { it },
            count = { if (it == "All") results.size else null },
        )
        results.forEach { task ->
            WeaveListRow(task, leading = { WeaveIcon(Weave.icons.search, null) }, onClick = {})
        }
        if (results.isEmpty()) {
            WeaveEmptyState(title = "No results", message = "Try a shorter search.", icon = Weave.icons.search)
        }
    }
}

/** docs/patterns/filter-and-sort.md */
@Composable
private fun FilterAndSortSample() {
    var sort by remember { mutableStateOf("Due date") }
    var direction by remember { mutableStateOf(WeaveSortDirection.Ascending) }
    var active by remember { mutableStateOf(setOf("today")) }
    Column {
        WeaveSortControl(
            options = listOf("Due date", "Priority", "Title"),
            selected = sort,
            onSelect = { sort = it },
            direction = direction,
            onDirectionChange = { direction = it },
            label = { it },
        )
        WeaveFilterSummary(
            filters = listOf(WeaveActiveFilter("today", "Due today")),
            onRemove = { active = active - (it.key as String) },
            onClearAll = { active = emptySet() },
            onOpenFilters = {},
        )
        WeaveChipRow(singleChoice = true) {
            listOf("All", "Today", "Overdue").forEach { label ->
                key(label) {
                    WeaveChip(
                        text = label,
                        selected = (label == "Today") == ("today" in active),
                        onClick = { active = if (label == "Today") setOf("today") else emptySet() },
                    )
                }
            }
        }
    }
}

/** docs/patterns/date-grouped-history.md */
@Composable
private fun DatedHistorySample() {
    val today = remember { LocalDate.now() }
    val entries = remember(today) {
        listOf(
            Triple("Swiggy order", today, -485_00L),
            Triple("Salary", today, 65_000_00L),
            Triple("Metro card", today.minusDays(1), -200_00L),
        )
    }
    WeaveDatedListScreen(
        title = "Transactions",
        items = entries,
        key = { it.first },
        date = { it.second },
        onBack = {},
        empty = { WeaveEmptyState(title = "No transactions yet", message = "Payments show up here.", icon = Weave.icons.receipt) },
        item = { entry, _ ->
            WeaveListRow(entry.first, value = WeaveFormat.amount(entry.third, "INR"), onClick = {})
        },
    )
}

/** docs/patterns/auth-and-entry.md */
@Composable
private fun AuthEntrySample() {
    val form = rememberWeaveFormState()
    var mode by remember { mutableStateOf(WeaveAuthMode.SignIn) }
    val email = form.field("email") { if (!it.contains("@")) "Enter a valid email address" else null }
    val password = form.field("password") { if (it.length < 8) "Use at least 8 characters" else null }
    WeaveAuthScreen(
        mode = mode,
        onModeChange = { mode = it },
        form = form,
        onSubmit = { /* send the sign-in request */ },
        title = "Welcome back",
        fields = {
            WeaveTextField(
                email.value,
                { email.value = it },
                Modifier.weaveFormField(email),
                label = "Email",
                error = email.error,
            )
            WeavePasswordField(
                password.value,
                { password.value = it },
                Modifier.weaveFormField(password),
                label = "Password",
                error = password.error,
                newPassword = mode == WeaveAuthMode.SignUp,
            )
        },
    )
}

/** docs/patterns/lock.md */
@Composable
private fun LockSample() {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    WeaveLockScreen(
        title = "Enter your PIN",
        subtitle = "Unlock to see your tasks",
        pinLength = 4,
        entered = pin.length,
        error = error,
        onDigit = { digit ->
            val next = pin + digit
            if (next.length == 4) {
                // The app checks the PIN and unlocks; a wrong one shakes and clears.
                if (next != "2580") error = "Wrong PIN. Try again."
                pin = ""
            } else {
                pin = next
                error = null
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        onBiometric = {},
    )
}

/** docs/patterns/settings.md */
@Composable
private fun SettingsSample() {
    var notifications by remember { mutableStateOf(true) }
    var quietHours by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    WeaveSettingsScreen(title = "Settings", onBack = {}, query = query, onQueryChange = { query = it }) {
        weaveSection(key = "notifications", title = "Notifications") {
            weaveGroup(
                key = "notification-rows",
                items = listOf("notifications", "quiet"),
                itemKey = { it },
            ) { row ->
                when (row) {
                    "notifications" -> WeaveListRow(
                        "Notifications",
                        subtitle = "Reminders and updates",
                        trailing = { WeaveSwitch(notifications, { notifications = it }) },
                    )
                    else -> WeaveListRow(
                        "Quiet hours",
                        subtitle = "Silence at night",
                        trailing = { WeaveSwitch(quietHours, { quietHours = it }) },
                    )
                }
            }
        }
    }
}

/** docs/patterns/notifications.md */
@Composable
private fun NotificationSample() {
    val now = remember { Instant.now() }
    Column {
        WeaveBadgedBox(WeaveBadgeValue.Count(3)) {
            WeaveIcon(Weave.icons.bell, "Notifications")
        }
        WeaveNotificationRow(
            title = "Priya shared the October budget",
            time = now.minusSeconds(300),
            body = "Please check the supplier invoices before Friday.",
            unread = true,
            leading = { WeaveAvatar("Priya Nair") },
            onClick = {},
            actions = {
                WeaveButton("Open", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
            },
            onDismiss = {},
        )
    }
}

/** docs/using-weave.md */
@Composable
private fun FirstScreenSample() {
    var done by remember { mutableStateOf(setOf<Int>()) }
    val tasks = remember { listOf(1 to "Pay the electricity bill", 2 to "Book the cab", 3 to "Buy milk") }
    WeaveScaffold(topBar = { WeaveTopBar("Today", subtitle = "${done.size} of ${tasks.size} done") }) {
        WeaveGroup {
            tasks.forEach { (id, title) ->
                item(key = id) {
                    WeaveListRow(
                        title,
                        checked = id in done,
                        onClick = { done = if (id in done) done - id else done + id },
                    )
                }
            }
        }
    }
}
