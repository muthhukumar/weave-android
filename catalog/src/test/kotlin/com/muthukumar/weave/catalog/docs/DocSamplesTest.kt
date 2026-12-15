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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveSortDirection
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.components.*
import com.muthukumar.weave.components.WeaveSearchBar
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.templates.WeaveAuthScreen
import com.muthukumar.weave.templates.WeaveDatedListScreen
import com.muthukumar.weave.templates.WeaveLaunchScreen
import com.muthukumar.weave.templates.WeaveLockScreen
import com.muthukumar.weave.templates.WeaveOnboardingFlow
import com.muthukumar.weave.templates.WeaveOnboardingStep
import com.muthukumar.weave.templates.WeavePermissionScreen
import com.muthukumar.weave.templates.WeavePermissionState
import com.muthukumar.weave.templates.WeaveSettingsScreen
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import java.io.File
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Keeps the guide pages and their samples together: every Kotlin block in docs/patterns,
 * docs/choosing.md and docs/using-weave.md is compiled code in this file, every Weave name on
 * those pages is a real component, template or foundation name, every component and template is
 * linked from at least one page, and every sample is rendered and used the way a person would.
 */
@RunWith(RobolectricTestRunner::class)
class DocSamplesTest {

    @get:Rule val compose = createComposeRule()

    // ---- The pages and the code ----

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
        for (file in moduleSources("foundation")) known += weaveNamesIn(file.readText(Charsets.UTF_8))
        // Lower-case helpers (weaveGroup, weaveLoadState, weaveFormField …) are functions, not components.
        for (module in listOf("components", "components-extended", "components-data", "templates")) {
            for (file in moduleSources(module)) known += declaredWeaveFunctions(file.readText(Charsets.UTF_8))
        }
        known += KNOWN_API_TYPES.keys
        for (page in guidePages()) {
            for (name in weaveNamesIn(page.readText(Charsets.UTF_8))) {
                assertTrue("${page.name}: $name is not a component, template or foundation name", name in known)
            }
        }
    }

    @Test
    fun everyComponentAndTemplateIsLinked() {
        val pages = guidePages().joinToString("\n") { it.readText(Charsets.UTF_8) }
        val missing = componentNames().filterNot { name -> wholeWord(name).containsMatchIn(pages) }
        assertTrue("not linked from any page: ${missing.joinToString()}", missing.isEmpty())
    }

    // ---- Every sample is rendered ----

    @Test fun appShellSampleRenders() = renders("Plan the week") { AppShellSample() }

    @Test fun overlayChoiceSampleRenders() = renders("Pay the electricity bill") { OverlayChoiceSample() }

    @Test fun transitionSampleRenders() = renders("Payment") { TransitionSample() }

    @Test fun selectionModeSampleRenders() = renders("Design review") { SelectionModeSample() }

    @Test fun undoDeleteSampleRenders() = renders("Pay rent") { UndoDeleteSample() }

    @Test fun validationSampleRenders() = renders("Save") { ValidationSample() }

    @Test fun loadStatesSampleRenders() = renders("Load again") { LoadStatesSample() }

    @Test fun pagingSampleRenders() = renders("8 of 40 shown") { PagingSample() }

    @Test fun pullToRefreshSampleRenders() = renders("₹1,240 · Electricity") { PullToRefreshSample() }

    @Test fun offlineSampleRenders() = renders("You're offline") { OfflineSample() }

    @Test fun searchSampleRenders() = renders("Water the plants") { SearchSample() }

    @Test
    fun searchBarSampleOpensFindsAndCloses() {
        renders("Search notes") { SearchBarSample() }
        compose.onNodeWithText("Search notes").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("chai")
        compose.waitForIdle()
        compose.onNodeWithText("Tamil class notes").assertDoesNotExist()
        compose.onNodeWithText("Chai near Jayanagar").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Chai near Jayanagar").assertDoesNotExist()
    }

    @Test
    fun aForgottenPasswordNeedsOnlyTheEmail() {
        renders("Welcome back") { AuthEntrySample() }
        compose.onNodeWithText("Forgot password?").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("ananya@example.in")
        compose.onNodeWithText("Send reset link").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Check your email").assertExists()
    }

    @Test fun filterAndSortSampleRenders() = renders("All") { FilterAndSortSample() }

    @Test fun datedHistorySampleRenders() = renders("Swiggy order") { DatedHistorySample() }

    @Test fun authEntrySampleRenders() = renders("Welcome back") { AuthEntrySample() }

    @Test fun lockSampleRenders() = renders("Enter your PIN") { LockSample() }

    @Test fun settingsSampleRenders() = renders("Quiet hours") { SettingsSample() }

    @Test fun notificationSampleRenders() = renders("Priya shared the October budget") { NotificationSample() }

    @Test fun onboardingSampleRenders() = renders("Track every rupee") { OnboardingSample() }

    @Test fun launchSampleRenders() = renders("Seva") { LaunchSample() }

    @Test fun permissionSampleRenders() = renders("Stay on top of your bills") { PermissionSample() }

    @Test fun firstScreenSampleRenders() = renders("Pay the electricity bill") { FirstScreenSample() }

    // ---- The stateful samples, used twice like a person would ----

    @Test
    fun pullToRefreshAddsARowOnEveryRefresh() {
        compose.setWeaveContent(reduceMotion = true) { PullToRefreshSample() }
        compose.onAllNodesWithText("₹2,000 · Rent").assertCountEquals(0)
        pullDown()
        compose.mainClock.advanceTimeBy(1_200)
        compose.onAllNodesWithText("₹2,000 · Rent").assertCountEquals(1)
        pullDown()
        compose.mainClock.advanceTimeBy(1_200)
        compose.onAllNodesWithText("₹2,000 · Rent").assertCountEquals(2)
    }

    @Test
    fun loadMoreAddsAPageTwice() {
        compose.setWeaveContent(reduceMotion = true) { PagingSample() }
        compose.onNodeWithText("8 of 40 shown").assertExists()
        compose.onNodeWithText("Load more").performClick()
        compose.mainClock.advanceTimeBy(1_200)
        compose.onNodeWithText("16 of 40 shown").assertExists()
        compose.onNodeWithText("Load more").performClick()
        compose.mainClock.advanceTimeBy(1_200)
        compose.onNodeWithText("24 of 40 shown").assertExists()
        repeat(2) {
            compose.onNodeWithText("Load more").performClick()
            compose.mainClock.advanceTimeBy(1_200)
        }
        compose.onNodeWithText("40 of 40 shown").assertExists()
        // The list has ended, so there is nothing more to ask for.
        compose.onNodeWithText("Load more").assertIsNotEnabled()
    }

    @Test
    fun oneFilterChipIsSelectedInEveryState() {
        compose.setWeaveContent(reduceMotion = true) { FilterAndSortSample() }
        compose.onNodeWithText("Today").assertIsSelected()
        // Removing the filter from the summary is the same state as the chip row: All becomes the only choice.
        compose.onNodeWithText("Due today").performClick()
        compose.onNodeWithText("Due today").assertDoesNotExist()
        compose.onNodeWithText("All").assertIsSelected()
        compose.onNodeWithText("Overdue").performClick()
        compose.onNodeWithText("Overdue").assertIsSelected()
        compose.onNodeWithText("All").assertIsNotSelected()
        compose.onNodeWithText("Today").assertIsNotSelected()
    }

    @Test
    fun aTapOpensUnlessSelectingAndClearLeavesTwice() {
        compose.setWeaveContent(reduceMotion = true) { SelectionModeSample() }
        compose.onNodeWithText("Trip to Chennai").performClick()
        compose.onNodeWithText("Opened Trip to Chennai").assertExists()
        compose.onNodeWithText("Design review").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("Clear selection").assertExists()
        compose.onNodeWithContentDescription("Clear selection").performClick()
        compose.onNodeWithContentDescription("Clear selection").assertDoesNotExist()
        compose.onNodeWithText("Weekly invoice").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("Clear selection").assertExists()
        // While selecting, a tap picks the row instead of opening it.
        compose.onNodeWithText("Design review").performClick()
        compose.onNodeWithText("Opened Design review").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear selection").performClick()
        compose.onNodeWithContentDescription("Clear selection").assertDoesNotExist()
    }

    @Test
    fun deleteAndUndoTwicePutsEachRowBackInPlace() {
        // A snackbar times out on the same clock the test drives, so the clock is held still.
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { UndoDeleteSample() }
        compose.waitForIdle()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val payTop = topOf("Pay rent")
        swipeRowLeft("Pay rent")
        clickWhenSettled("Undo")
        waitForText("Pay rent")
        assertEquals("Pay rent comes back where it was", payTop, topOf("Pay rent"), 1f)
        waitForGone("Undo")
        val cabTop = topOf("Book the cab")
        swipeRowLeft("Book the cab")
        clickWhenSettled("Undo")
        waitForText("Book the cab")
        assertEquals("Book the cab comes back where it was", cabTop, topOf("Book the cab"), 1f)
    }

    @Test
    fun aWideWindowShowsTheSelectionInTheTopBarOnly() {
        compose.setWeaveContent(WeaveTestWidth.Tablet, reduceMotion = true) { SelectionModeSample() }
        repeat(2) {
            compose.onNodeWithText("Design review").performTouchInput { longClick() }
            compose.onNodeWithContentDescription("Archive").assertExists()
            compose.onNodeWithContentDescription("Delete").assertDoesNotExist()
            compose.onNodeWithContentDescription("Clear selection").performClick()
            compose.onNodeWithContentDescription("Archive").assertDoesNotExist()
        }
    }

    @Test
    fun offlineCountsWhatIsPendingUntilItSyncs() {
        compose.setWeaveContent(reduceMotion = true) { OfflineSample() }
        compose.onNodeWithText("2 pending").assertExists()
        repeat(2) { compose.onNodeWithText("Pay the electricity bill").performClick() }
        compose.onNodeWithText("4 pending").assertExists()
        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithText("Synced").assertExists()
    }

    @Test
    fun aWrongPinSaysSoTwiceAndTypingClearsIt() {
        compose.setWeaveContent(reduceMotion = true) { LockSample() }
        repeat(2) {
            repeat(4) { compose.onNodeWithText("1").performClick() }
            compose.onNodeWithText("Wrong PIN. Try again.").assertExists()
            compose.onNodeWithText("2").performClick()
            compose.onNodeWithText("Wrong PIN. Try again.").assertDoesNotExist()
            compose.onNodeWithContentDescription("Delete").performClick()
        }
    }

    // ---- Test helpers ----

    private fun renders(visible: String, sample: @Composable () -> Unit) {
        compose.setWeaveContent(reduceMotion = true) { sample() }
        compose.onNodeWithText(visible).assertExists()
        compose.assertWeaveA11y()
    }

    private fun pullDown() {
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown(top, bottom, 600) }
    }

    /** A slow drag to the left edge, past the swipe threshold; a fast fling is not the same gesture. */
    private fun swipeRowLeft(text: String) {
        compose.onNodeWithText(text).performTouchInput {
            down(Offset(width * 0.9f, height / 2f))
            val steps = 8
            repeat(steps) { index ->
                // Well past the row's threshold: the text node is narrow, the row it sits in is not.
                moveTo(Offset(width * 0.9f - 1500f * (index + 1) / steps, height / 2f), delayMillis = 8)
            }
            up()
        }
    }

    /** Waits for [text], lets its enter animation finish, then clicks it. */
    private fun clickWhenSettled(text: String) {
        waitForText(text)
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText(text).performClick()
    }

    private fun waitForText(text: String) {
        var left = 120
        while (left > 0) {
            if (compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) return
            compose.mainClock.advanceTimeByFrame()
            left--
        }
        compose.onNodeWithText(text).assertExists()
    }

    private fun waitForGone(text: String) {
        var left = 120
        while (left > 0) {
            if (compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) return
            compose.mainClock.advanceTimeByFrame()
            left--
        }
        compose.onNodeWithText(text).assertDoesNotExist()
    }

    private fun topOf(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top
}

// Public API types that docs/components.json does not name, each with why it is real.
private val KNOWN_API_TYPES = mapOf(
    "WeaveSnackbarResult" to "the result of WeaveSnackbarHostState.show(), an enum in the components module",
)

private fun normalize(text: String): String = text.filterNot { it.isWhitespace() }

private fun wholeWord(name: String): Regex = Regex("(?<![A-Za-z0-9])" + Regex.escape(name) + "(?![A-Za-z0-9])")

private fun kotlinBlocks(text: String): List<String> =
    Regex("```kotlin\\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(text).map { it.groupValues[1] }.toList()

/** Every Weave name in text, upper or lower case (WeaveButton, weaveGroup). */
private fun weaveNamesIn(text: String): List<String> =
    Regex("\\b[Ww]eave[A-Z][A-Za-z0-9]*").findAll(text).map { it.value }.toList()

/** The lower-case weave functions a source file declares (weaveGroup, weaveLoadState …). */
private fun declaredWeaveFunctions(text: String): List<String> =
    Regex("\\bfun\\s+((?:[A-Za-z0-9_.<>]+\\.)?weave[A-Z][A-Za-z0-9]*)").findAll(text)
        .map { it.groupValues[1].substringAfterLast('.') }
        .toList()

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

private fun moduleSources(module: String): List<File> =
    repoFile("$module/src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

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
    var title by remember { mutableStateOf("") }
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
        WeaveTextField(title, { title = it }, label = "Title")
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
    val compact = Weave.window.width == WeaveWidthClass.Compact
    var opened by remember { mutableStateOf<String?>(null) }
    Column {
        WeaveTopBar(
            "Inbox",
            selection = if (!compact && selection.active) {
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
                onClick = { if (selection.active) selection.toggle(message) else opened = message },
                onLongClick = {
                    selection.enter()
                    selection.select(message)
                },
            )
        }
        WeaveText(
            opened?.let { "Opened $it" } ?: "Tap a row to open it; long-press to select.",
            Modifier.padding(Weave.space.space2),
            style = Weave.type.caption,
            color = Weave.colors.textSecondary,
        )
        if (compact && selection.active) {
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
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    WeaveScaffold(snackbarHostState = snackbar) {
        WeaveGroup {
            tasks.forEach { task ->
                item(key = task) {
                    WeaveSwipeActions(
                        endActions = listOf(
                            WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) {
                                val index = tasks.indexOf(task)
                                tasks = tasks - task
                                scope.launch {
                                    if (snackbar.show("Task deleted", "Undo") == WeaveSnackbarResult.ActionPerformed) {
                                        tasks = tasks.toMutableList().apply { add(index.coerceAtMost(size), task) }
                                    }
                                }
                            },
                        ),
                    ) {
                        WeaveListRow(task, onClick = {})
                    }
                }
            }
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
    val tasks = remember { emptyList<String>() }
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
            WeaveLoadState.End -> if (tasks.isEmpty()) {
                WeaveEmptyState(
                    title = "No tasks yet",
                    message = "Tasks you add show up here.",
                    icon = Weave.icons.check,
                    actionText = "Add a task",
                    onAction = {},
                )
            } else {
                WeaveText("You're all caught up")
            }
        }
        WeaveButton("Load again", { state = WeaveLoadState.Loading }, kind = WeaveButtonKind.Text)
    }
}

/** docs/patterns/paging.md */
@Composable
private fun PagingSample() {
    val invoices = remember { (1..40).map { "Invoice $it" } }
    var loaded by remember { mutableIntStateOf(8) }
    var state by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle) }
    LaunchedEffect(state) {
        if (state == WeaveLoadState.Loading) {
            delay(800)
            loaded = (loaded + 8).coerceAtMost(invoices.size)
            state = if (loaded == invoices.size) WeaveLoadState.End else WeaveLoadState.Idle
        }
    }
    Column(Modifier.fillMaxSize()) {
        WeaveText(
            "$loaded of ${invoices.size} shown",
            Modifier.padding(Weave.space.space2),
            style = Weave.type.caption,
            color = Weave.colors.textSecondary,
        )
        // In a real screen the list calls this when its end comes into view.
        WeaveButton(
            "Load more",
            { state = WeaveLoadState.Loading },
            kind = WeaveButtonKind.Secondary,
            enabled = state == WeaveLoadState.Idle,
        )
        LazyColumn(Modifier.fillMaxSize()) {
            items(invoices.take(loaded), key = { it }) { invoice ->
                WeaveListRow(invoice, subtitle = "₹1,200", onClick = {})
            }
            weaveLoadState(state, onRetry = { state = WeaveLoadState.Loading })
        }
    }
}

/** docs/patterns/pull-to-refresh-and-stale-data.md */
@Composable
private fun PullToRefreshSample() {
    var refreshing by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf(3) }
    var rows by remember { mutableStateOf(listOf(1 to "₹1,240 · Electricity", 2 to "₹450 · Groceries")) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(800)
            rows = rows + (nextId to "₹2,000 · Rent")
            nextId++
            refreshing = false
        }
    }
    WeavePullToRefresh(refreshing, onRefresh = { refreshing = true }) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows, key = { it.first }) { (_, text) -> WeaveListRow(text, onClick = {}) }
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
        // Offline has no count: the count belongs to Pending, Weave's word for queued changes.
        WeaveSyncIndicator(
            state = if (online) WeaveSyncState.Synced else WeaveSyncState.Pending,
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
            modifier = Modifier.padding(vertical = Weave.space.space3),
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
private fun SearchBarSample() {
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    val notes = remember { listOf("Tamil class notes", "Water the plants", "Chai near Jayanagar") }
    WeaveSearchBar(
        query = query,
        onQueryChange = { query = it },
        expanded = open,
        onExpandedChange = { open = it },
        onSearch = {},
        placeholder = "Search notes",
    ) {
        notes.filter { it.contains(query, ignoreCase = true) }.forEach { note ->
            WeaveListRow(note, onClick = { open = false })
        }
    }
}

@Composable
private fun FilterAndSortSample() {
    val choices = listOf(
        Triple("today", "Today", "Due today"),
        Triple("high", "High", "High priority"),
        Triple("overdue", "Overdue", "Past due"),
    )
    var active by remember { mutableStateOf<String?>("today") }
    var sort by remember { mutableStateOf("Due date") }
    var direction by remember { mutableStateOf(WeaveSortDirection.Ascending) }
    val chosen = choices.firstOrNull { it.first == active }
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
            filters = listOfNotNull(chosen?.let { WeaveActiveFilter(it.first, it.third) }),
            onRemove = { active = null },
            onClearAll = { active = null },
            onOpenFilters = {},
        )
        WeaveChipRow(Modifier.padding(top = Weave.space.space4), singleChoice = true) {
            key("all") { WeaveChip("All", selected = active == null, onClick = { active = null }) }
            choices.forEach { (choice, chip, _) ->
                key(choice) { WeaveChip(chip, selected = active == choice, onClick = { active = choice }) }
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
    val password = form.field("password") {
        when {
            it.isEmpty() -> "Enter your password"
            mode == WeaveAuthMode.SignUp && it.length < 8 -> "Use at least 8 characters"
            else -> null
        }
    }
    WeaveAuthScreen(
        mode = mode,
        onModeChange = { mode = it },
        form = form,
        onSubmit = {
            // Send the request for this mode here. A reset link ends on its own page and never signs anybody in.
            if (mode == WeaveAuthMode.ForgotPassword) mode = WeaveAuthMode.ResetSent
        },
        fields = { shown ->
            WeaveTextField(
                email.value,
                { email.value = it },
                Modifier.weaveFormField(email),
                label = "Email",
                error = email.error,
            )
            // A forgotten password needs only the e-mail.
            if (shown != WeaveAuthMode.ForgotPassword) {
                WeavePasswordField(
                    password.value,
                    { password.value = it },
                    Modifier.weaveFormField(password),
                    label = "Password",
                    error = password.error,
                    newPassword = shown == WeaveAuthMode.SignUp,
                )
            }
        },
    )
}

/** docs/patterns/auth-and-entry.md */
@Composable
private fun OnboardingSample() {
    WeaveOnboardingFlow(
        steps = listOf(
            WeaveOnboardingStep(
                title = "Track every rupee",
                bullets = listOf(WeaveBullet(Weave.icons.receipt, "Add a bill in seconds")),
                message = "See where your money goes each month.",
            ),
            WeaveOnboardingStep(
                title = "Plan your month",
                bullets = listOf(WeaveBullet(Weave.icons.chartPie, "Set a budget for groceries")),
            ),
        ),
        onFinish = {},
    )
}

/** docs/patterns/auth-and-entry.md */
@Composable
private fun LaunchSample() {
    WeaveLaunchScreen(
        ready = false, // true once the app has loaded what its first screen needs
        brand = { WeaveText("Seva", style = Weave.type.display) },
        content = { WeaveText("Home") },
    )
}

/** docs/patterns/auth-and-entry.md */
@Composable
private fun PermissionSample() {
    WeavePermissionScreen(
        title = "Stay on top of your bills",
        message = "Allow Seva to send reminders for bills like ₹1,240 due Friday.",
        state = WeavePermissionState.NotAsked,
        onRequest = {},
        onOpenSettings = {},
        onSkip = {},
        bullets = listOf(WeaveBullet(Weave.icons.bell, "Due-date reminders")),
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
                        trailing = { WeaveSwitch(notifications, { notifications = it }, label = "Notifications") },
                    )
                    else -> WeaveListRow(
                        "Quiet hours",
                        subtitle = "Silence at night",
                        trailing = { WeaveSwitch(quietHours, { quietHours = it }, label = "Quiet hours") },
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
