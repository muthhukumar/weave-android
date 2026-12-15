package com.muthukumar.weave.templates

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSearchScopes
import com.muthukumar.weave.components.WeaveSearchSuggestions
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveLoadState
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * A whole search page: a field at the top, recent searches and live suggestions while typing, and scopes over the
 * results once a search is made. Use it for a screen that is the search page itself; for a field that opens over
 * another page use `WeaveSearchBar` instead.
 *
 * The template puts finished parts together — `WeaveScaffold`, `WeaveSearchField`, `WeaveSearchSuggestions`,
 * `WeaveSearchScopes`, `WeaveSkeleton`, `WeaveEmptyState`, `WeaveErrorState` and the `weaveLoadState` footer — and
 * owns the layout, the scroll and the state plumbing between them; the app owns the query, the suggestions, the
 * filtering and what one result row looks like. Unlike the fold-out search bar it is a page in the app's navigation:
 * its back arrow and system Back leave the page at once (the first system Back may only close the keyboard, as
 * Android does), and what was here — scroll place included — is still here on return.
 *
 * **When are results shown?** There is no "submitted" flag in the signature. The template remembers (saved across a
 * rotation) the text that was last searched, set by the keyboard's search key and by a tap on a suggestion of kind
 * [WeaveSuggestionKind.Recent] or [WeaveSuggestionKind.Suggestion] (its text). The pages are:
 *
 * | Situation | Page shown |
 * |---|---|
 * | The screen first appears empty | Recents and suggestions, field focused with the keyboard up |
 * | The screen first appears with a query and with results, or with a [status] other than [WeaveScreenStatus.Content] | Scopes and results (a link into a search) |
 * | [query] is the last searched text | Scopes and results |
 * | [query] is any other text, including a cleared field | Suggestions (the recents to show in a cleared field are the app's [suggestions] for an empty query) |
 * | A suggestion of kind [WeaveSuggestionKind.Result] is tapped | Nothing changes: only [onSuggestion] is called |
 *
 * A tap on a recent or suggestion also calls [onQueryChange] with its text, before [onSuggestion], keeps the
 * field focused and hides the keyboard. To show results the app then searches that text and sets [results]
 * and [status]; the template shows a result only while [query] still equals the last searched text, so a late answer
 * to an earlier search never appears under a newer one — the app keeps [status] at [WeaveScreenStatus.Loading]
 * until the answer to the current search is ready.
 *
 * **Field and keyboard.** On an empty first appearance the field takes the focus and the keyboard comes up, once;
 * after a rotation it is not focused again. The keyboard's search key submits the text as it is at that moment
 * and hides the keyboard; [onSearch] is then called once with it. With nothing typed [onSearch] is called too, like in
 * [WeaveSearchField], but the recents stay.
 * Scrolling the results hides the keyboard. The field never moves and does not lose its focus while the pages below
 * it change.
 *
 * **Results states.** While [status] is [WeaveScreenStatus.Loading] the page shows skeleton rows shaped like
 * results under one "Loading" announcement; [WeaveScreenStatus.Error] shows [WeaveErrorState] with a retry calling
 * [onRetry]; [WeaveScreenStatus.Offline] keeps the loaded results under an offline banner, or an offline error
 * state when there are none; [WeaveScreenStatus.Content] (and [WeaveScreenStatus.Empty]) with no results shows
 * [noResultsTitle] and a message naming the searched words, with a "Show all" action — calling
 * `onScopeChange(scopes.first())` — only while a scope other than the first is chosen. "No results" is never shown
 * while the status is still loading, and never before a search. Changes between the suggestions, skeleton, results,
 * empty and error pages cross-fade with `fadeThrough`; the page that leaves keeps its own content, is hidden from
 * screen readers and cannot be tapped.
 *
 * **Scopes and paging.** The scopes stand under the field, do not scroll away and show only in the results pages.
 * Choosing another scope keeps the query and starts the list at the top; another search also starts at the top,
 * while more pages and leaving and coming back keep the place. [scope] may be null (none chosen). [loadState] and
 * [onLoadMore] behave as in [WeaveListScreen]: one call per page near the end, again only when that page has come
 * ([loadState] left [WeaveLoadState.Idle] and is back, or there are more rows) or for another search, with the footer retry calling [onLoadMore] again. Row keys that repeat do
 * not crash: [resultKey] values are made unique inside the list.
 *
 * **Screen reader.** Once per search the number of results ([scopeCount] of the chosen scope, else the rows loaded) is announced politely
 * ("12 results", "1 result"), or the
 * [noResultsTitle] when there are none, never while typing and never again when a further page arrives.
 *
 * @param query the current search text.
 * @param onQueryChange called with the new text; also called with a tapped recent's or suggestion's text, and never
 *   for a tapped result.
 * @param onSearch called once with the text as it is when the keyboard's search key is pressed.
 * @param modifier applied to the outer screen.
 * @param onBack when given, shows the back arrow and is called by it and by system Back at once, also from the
 *   results; null shows no arrow and leaves system Back untouched. Two quick presses act once.
 * @param suggestions the rows shown while typing: recents for an empty query, live suggestions otherwise, and
 *   result rows the app offers as suggestions.
 * @param onSuggestion called with the tapped suggestion or result row.
 * @param onRemoveRecent called by a recent row's remove button; null hides it.
 * @param onClearRecents called by the Recents heading's Clear action; null hides it.
 * @param scopes the scope choices shown under the field in the results pages, in order.
 * @param scope the chosen scope by value; null with scopes given means none is chosen.
 * @param onScopeChange called with the tapped scope when it is not already chosen.
 * @param scopeLabel the visible name of a scope.
 * @param scopeCount how many results a scope has in all, shown after its name and announced; null shows none.
 * @param results the rows of the current search, already filtered and ordered by the app for [scope].
 * @param resultKey a stable key for a result; repeats are made unique inside the list.
 * @param status what the search is doing: loading, content, empty, error or offline.
 * @param onRetry called by the error and offline error states' retry button.
 * @param loadState the state of the next page, shown by the paging footer.
 * @param onLoadMore asked once when the end comes near, and again when that page has come;
 *   also the footer Retry action.
 * @param noResultsTitle the heading shown in the results pages when nothing matches.
 * @param noResultsMessage advice after the line that names the searched words ("Nothing matches “chai”."); null shows
 *   that line alone.
 * @param result one result row; highlighting the matched words (for example with `WeaveHighlightedText` against
 *   [query]) is the row's own work.
 */
@WeaveTemplate(
    WeaveTemplateKind.Search,
    since = "0.2.0",
    keywords = ["search screen", "search page", "search", "suggestions", "recents", "scopes", "results", "find"],
)
@Composable
public fun <S, T : Any> WeaveSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    suggestions: List<WeaveSuggestion> = emptyList(),
    onSuggestion: (WeaveSuggestion) -> Unit = {},
    onRemoveRecent: ((WeaveSuggestion) -> Unit)? = null,
    onClearRecents: (() -> Unit)? = null,
    scopes: List<S> = emptyList(),
    scope: S? = null,
    onScopeChange: (S) -> Unit = {},
    scopeLabel: (S) -> String = { it.toString() },
    scopeCount: (S) -> Int? = { null },
    results: List<T> = emptyList(),
    resultKey: (T) -> Any = { it },
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle,
    onLoadMore: () -> Unit = {},
    noResultsTitle: String = "No results",
    noResultsMessage: String? = "Try different words or fewer filters.",
    result: @Composable LazyItemScope.(T) -> Unit,
) {
    val motion = Weave.motion
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val fieldFocus = remember { FocusRequester() }
    val backGate = rememberSearchTapGate()

    // The text last searched, saved across a rotation. A screen that first appears with a query and results, or
    // with any status other than Content, starts as if that query had just been searched (a link into a search).
    val startsWithResults = query.isNotBlank() && (results.isNotEmpty() || status != WeaveScreenStatus.Content)
    var searchedText by rememberSaveable { mutableStateOf(if (startsWithResults) query else "") }
    var hasSearched by rememberSaveable { mutableStateOf(startsWithResults) }
    var searches by rememberSaveable { mutableStateOf(0) }
    val showingResults = hasSearched && query == searchedText

    // Rows with keys made unique inside the list, recomputed when a list the app changes in place changes.
    val rows by remember(results, resultKey) {
        derivedStateOf { uniqueRows(results, resultKey) }
    }

    fun submit(text: String) {
        searchedText = text
        hasSearched = true
        searches++
    }

    val handleSuggestion: (WeaveSuggestion) -> Unit = { suggestion ->
        if (suggestion.kind != WeaveSuggestionKind.Result) {
            submit(suggestion.text)
            onQueryChange(suggestion.text)
            fieldFocus.requestFocus()
            keyboard?.hide() // the results need the room
        }
        onSuggestion(suggestion)
    }
    val submitSearch: (String) -> Unit = { text ->
        if (text.isNotBlank()) submit(text) // nothing typed is no search: the recents stay
        onSearch(text)
    }

    // Focus and keyboard once, when the page opens empty; after a rotation the saved flag stops a second request.
    var focusGiven by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!focusGiven && !startsWithResults && query.isEmpty()) {
            focusGiven = true
            withFrameNanos { }
            fieldFocus.requestFocus()
            keyboard?.show()
        }
    }

    // Paging, as in WeaveListScreen: once per page near the end, and again only when that page has come.
    var pagingArmed by remember { mutableStateOf(loadState == WeaveLoadState.Idle) }
    val latestLoadState by rememberUpdatedState(loadState)

    // Another search and another scope start at the top, with paging of their own; a rotation restarts these effects
    // with the remembered values already current, so the place is kept.
    val seenSearch = remember { arrayOf(searchedText to searches) }
    LaunchedEffect(searchedText, searches) {
        val now = searchedText to searches
        if (seenSearch[0] != now) {
            seenSearch[0] = now
            listState.scrollToItem(0)
            pagingArmed = latestLoadState == WeaveLoadState.Idle
        }
    }
    val seenScope = remember { arrayOf<Any?>(scope) }
    LaunchedEffect(scope) {
        if (seenScope[0] != scope) {
            seenScope[0] = scope
            listState.scrollToItem(0)
            pagingArmed = latestLoadState == WeaveLoadState.Idle
        }
    }

    // Scrolling the results hides the keyboard.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.distinctUntilChanged().collect { scrolling ->
            if (scrolling) keyboard?.hide()
        }
    }

    // The page below the field. Each page carries the content it was shown with, so the page that leaves keeps its
    // own words while it fades; the kind alone decides when a transition runs.
    val page: SearchPage<S, T> = when {
        !showingResults -> SearchSuggestionsPage(query, suggestions.toList())
        status == WeaveScreenStatus.Loading -> SearchLoadingPage
        status == WeaveScreenStatus.Error -> SearchErrorPage
        status == WeaveScreenStatus.Offline && rows.isEmpty() -> SearchOfflineErrorPage
        rows.isNotEmpty() -> SearchResultsPage(rows)
        else -> SearchNoResultsPage(
            searched = searchedText,
            showAllTo = if (scopes.isNotEmpty() && scope != null && scope != scopes.first()) scopes.first() else null,
            hasShowAll = scopes.isNotEmpty() && scope != null && scope != scopes.first(),
        )
    }
    val onResultsList = page.kind == SearchPageKind.Results

    // The page has come when loadState left Idle and is back, or when the list grew: a page that is there at once can
    // go through Loading between two frames, where nothing sees it. Never while a page loads, nor after the last one.
    var seenLoadState by remember { mutableStateOf(loadState) }
    var sizeAtCall by remember { mutableIntStateOf(rows.size) }
    LaunchedEffect(loadState, rows.size) {
        if (loadState != WeaveLoadState.Idle) {
            pagingArmed = false
        } else if (seenLoadState != WeaveLoadState.Idle || rows.size > sizeAtCall) {
            pagingArmed = true
        }
        seenLoadState = loadState
    }
    val latestLoadMore by rememberUpdatedState(onLoadMore)
    val latestRowsSize by rememberUpdatedState(rows.size)
    LaunchedEffect(listState, onResultsList, status, pagingArmed) {
        if (!onResultsList || status != WeaveScreenStatus.Content || !pagingArmed) {
            return@LaunchedEffect
        }
        snapshotFlow { listState.nearEnd() }.distinctUntilChanged().collect { near ->
            if (near && pagingArmed) {
                pagingArmed = false
                sizeAtCall = latestRowsSize
                latestLoadMore()
            }
        }
    }

    // The count is announced once per search, never while typing and not again for a further page or a rotation.
    var announcement by remember { mutableStateOf("") }
    var announcedFor by rememberSaveable { mutableStateOf("") }
    val found = scope?.let(scopeCount) ?: rows.size
    val announceText = when (page.kind) {
        SearchPageKind.Results -> if (found == 1) "1 result" else "${WeaveFormat.number(found.toDouble())} results"
        SearchPageKind.NoResults -> noResultsTitle
        else -> ""
    }
    LaunchedEffect(showingResults, page.kind, searchedText, scope, searches, status) {
        if (!showingResults) {
            announcement = ""
            announcedFor = ""
        } else if (announceText.isNotEmpty() && page.kind != SearchPageKind.Loading) {
            val key = "$searches|$searchedText|$scope|${page.kind}"
            if (key != announcedFor) {
                // A screen reader speaks when the words change, so the same number needs a moment of nothing between.
                if (announcement.isNotEmpty()) {
                    announcement = ""
                    withFrameNanos { }
                    withFrameNanos { }
                }
                announcement = announceText
                announcedFor = key
            }
        }
    }

    if (onBack != null) {
        val latestBack by rememberUpdatedState(onBack)
        BackHandler { backGate { latestBack() } }
    }

    val density = LocalDensity.current
    val safeBottom = with(density) { WindowInsets.safeDrawing.getBottom(density).toDp() }

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0), // the screen pads its own lists for the bars
        modifier = modifier,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                if (onBack != null) {
                    WeaveIconButton(
                        icon = Weave.icons.back,
                        contentDescription = "Back",
                        onClick = { backGate { onBack() } },
                        modifier = Modifier.testTag(SEARCH_BACK_TAG),
                        ground = false,
                    )
                }
                WeaveSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(fieldFocus).testTag(SEARCH_FIELD_TAG),
                    onSearch = submitSearch,
                )
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            SearchScopesChrome(
                visible = showingResults && scopes.isNotEmpty(),
                scopes = scopes,
                scope = scope,
                onScopeChange = onScopeChange,
                scopeLabel = scopeLabel,
                scopeCount = scopeCount,
            )
            OfflineBannerChrome(show = showingResults && status == WeaveScreenStatus.Offline && rows.isNotEmpty())
            // The announcement keeps its node (and a small size) across searches, so a new count is said once.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Weave.space.space1)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = announcement
                    }
                    .testTag(SEARCH_ANNOUNCE_TAG),
            )
            AnimatedContent(
                targetState = page,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                transitionSpec = { motion.fadeThrough() },
                contentKey = { it.kind },
                label = "weave-search-page",
            ) { shown ->
                val leaving = shown.kind != page.kind
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weaveHidden(leaving)
                        .then(if (leaving) Modifier.blockTouches() else Modifier),
                ) {
                    when (shown) {
                        is SearchSuggestionsPage -> SuggestionsHere(
                            query = shown.query,
                            suggestions = shown.suggestions,
                            onSelect = { suggestion -> if (!leaving) handleSuggestion(suggestion) },
                            onRemoveRecent = onRemoveRecent?.let { remove ->
                                { suggestion -> if (!leaving) remove(suggestion) }
                            },
                            onClearRecents = onClearRecents?.let { clear ->
                                { if (!leaving) clear() }
                            },
                            safeBottom = safeBottom,
                        )
                        SearchLoadingPage -> LoadingHere()
                        SearchErrorPage -> StateHere(safeBottom) { ErrorHere { if (!leaving) onRetry() } }
                        SearchOfflineErrorPage -> StateHere(safeBottom) { OfflineErrorHere { if (!leaving) onRetry() } }
                        is SearchResultsPage -> ResultsHere(
                            rows = shown.rows,
                            listState = listState,
                            loadState = loadState,
                            onLoadMore = onLoadMore,
                            safeBottom = safeBottom,
                            result = result,
                        )
                        is SearchNoResultsPage -> StateHere(safeBottom) {
                            NoResultsHere(
                                searched = shown.searched,
                                title = noResultsTitle,
                                message = noResultsMessage,
                                showAllTo = shown.showAllTo,
                                hasShowAll = shown.hasShowAll,
                                onScopeChange = { chosen -> if (!leaving) onScopeChange(chosen) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The back arrow's test tag. */
internal const val SEARCH_BACK_TAG = "weave-search-back"

/** The field's test tag. */
internal const val SEARCH_FIELD_TAG = "weave-search-field"

/** The polite announcement's test tag; its content description is the announcement. */
internal const val SEARCH_ANNOUNCE_TAG = "weave-search-announce"

/** What the area under the field shows; the kind alone decides when pages cross-fade. */
private enum class SearchPageKind { Suggestions, Loading, Error, OfflineError, Results, NoResults }

/** One page of the search screen with the content it was shown with. */
private sealed interface SearchPage<out S, out T : Any> {
    val kind: SearchPageKind
}

/** Typing or recents, with the query and rows of that moment. */
@Immutable
private data class SearchSuggestionsPage(
    val query: String,
    val suggestions: List<WeaveSuggestion>,
) : SearchPage<Nothing, Nothing> {
    override val kind: SearchPageKind = SearchPageKind.Suggestions
}

/** The skeleton rows of a loading search. */
private data object SearchLoadingPage : SearchPage<Nothing, Nothing> {
    override val kind: SearchPageKind = SearchPageKind.Loading
}

/** A failed search with retry. */
private data object SearchErrorPage : SearchPage<Nothing, Nothing> {
    override val kind: SearchPageKind = SearchPageKind.Error
}

/** Offline with nothing saved to show. */
private data object SearchOfflineErrorPage : SearchPage<Nothing, Nothing> {
    override val kind: SearchPageKind = SearchPageKind.OfflineError
}

/** Loaded results, made unique by [uniqueRows]. */
@Immutable
private data class SearchResultsPage<T : Any>(val rows: List<SearchRow<T>>) : SearchPage<Nothing, T> {
    override val kind: SearchPageKind = SearchPageKind.Results
}

/** No matches, with the searched words and the scope "Show all" returns to, if any. */
@Immutable
private data class SearchNoResultsPage<S>(
    val searched: String,
    val showAllTo: S?,
    val hasShowAll: Boolean,
) : SearchPage<S, Nothing> {
    override val kind: SearchPageKind = SearchPageKind.NoResults
}

/** One result and the key it is shown under inside the list. */
@Immutable
private data class SearchRow<T : Any>(val item: T, val uniqueKey: Any)

/** [results] with every [resultKey] made unique inside the list by its occurrence, in order. */
private fun <T : Any> uniqueRows(results: List<T>, resultKey: (T) -> Any): List<SearchRow<T>> {
    val counts = HashMap<Any, Int>()
    return results.map { item ->
        val key = resultKey(item)
        val occurrence = counts[key] ?: 0
        counts[key] = occurrence + 1
        SearchRow(item, key to occurrence)
    }
}

/** True while the last visible row is within three rows of the end. */
private fun LazyListState.nearEnd(): Boolean {
    val info = layoutInfo
    if (info.totalItemsCount == 0) return false
    val last = info.visibleItemsInfo.lastOrNull()?.index ?: return false
    return last >= info.totalItemsCount - 3
}

/** A marked sentinel that is no scope, for a null [scope]: no chip is chosen. */
private val NoChosenScope = Any()

/** The scope row under the field: fixed while the results scroll, shown only with results, animated in and out. */
@Composable
private fun <S> SearchScopesChrome(
    visible: Boolean,
    scopes: List<S>,
    scope: S?,
    onScopeChange: (S) -> Unit,
    scopeLabel: (S) -> String,
    scopeCount: (S) -> Int?,
) {
    WeaveVisible(if (visible) true else null) {
        @Suppress("UNCHECKED_CAST")
        val selected: S = scope ?: (NoChosenScope as S)
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .weaveContentWidth()
                .padding(bottom = Weave.space.space2),
        ) {
            WeaveSearchScopes(
                scopes = scopes,
                selected = selected,
                onSelect = onScopeChange,
                label = scopeLabel,
                modifier = Modifier.fillMaxWidth(),
                count = scopeCount,
            )
        }
    }
}

/** The offline warning above the saved results. */
@Composable
private fun OfflineBannerChrome(show: Boolean) {
    WeaveVisible(if (show) true else null) {
        WeaveBanner(
            message = "Showing saved results.",
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .weaveContentWidth()
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space1),
            tone = WeaveTone.Warning,
            title = "You're offline",
        )
    }
}

/** Recents and live suggestions in the screen's own scroll. */
@Composable
private fun SuggestionsHere(
    query: String,
    suggestions: List<WeaveSuggestion>,
    onSelect: (WeaveSuggestion) -> Unit,
    onRemoveRecent: ((WeaveSuggestion) -> Unit)?,
    onClearRecents: (() -> Unit)?,
    safeBottom: Dp,
) {
    Column(
        Modifier
            .fillMaxSize()
            .weaveContentWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)
            .padding(bottom = safeBottom), // the keyboard stands over this page: its last row scrolls clear of it
    ) {
        WeaveSearchSuggestions(
            query = query,
            suggestions = suggestions,
            onSelect = onSelect,
            onRemoveRecent = onRemoveRecent,
            onClearRecents = onClearRecents,
        )
    }
}

/** The loading rows, shaped like results, under one "Loading" announcement. */
@Composable
private fun LoadingHere() {
    Box(
        Modifier
            .fillMaxSize()
            .weaveContentWidth()
            .clearAndSetSemantics { contentDescription = "Loading" },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2),
        ) {
            WeaveGroup {
                repeat(SKELETON_ROWS) { index ->
                    item(index) {
                        WeaveSkeleton(
                            loading = true,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
                        ) {
                            WeaveListRow("A result of usual length", subtitle = "What it is")
                        }
                    }
                }
            }
        }
    }
}

/** A full-page state that scrolls in a short window and centres in a tall one. */
@Composable
private fun StateHere(safeBottom: Dp, content: @Composable () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().weaveContentWidth(),
        contentPadding = PaddingValues(top = Weave.space.space2, bottom = safeBottom + Weave.space.space2),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "weave-search-state", contentType = "state") { content() }
    }
}

/** A failed search offers to try again. */
@Composable
private fun ErrorHere(onRetry: () -> Unit) {
    WeaveErrorState(
        title = "Couldn't load",
        message = "Check your connection and try again.",
        onRetry = onRetry,
    )
}

/** Offline with nothing saved offers to try again. */
@Composable
private fun OfflineErrorHere(onRetry: () -> Unit) {
    WeaveErrorState(
        title = "You're offline",
        message = "Connect to the internet and try again.",
        onRetry = onRetry,
        icon = Weave.icons.cloudOff,
    )
}

/** Nothing matched: the heading, the searched words in the message, and "Show all" away from the first scope. */
@Composable
private fun <S> NoResultsHere(
    searched: String,
    title: String,
    message: String?,
    showAllTo: S?,
    hasShowAll: Boolean,
    onScopeChange: (S) -> Unit,
) {
    val shownMessage = listOfNotNull("Nothing matches “$searched”.", message).joinToString(" ")
    WeaveEmptyState(
        title = title,
        message = shownMessage,
        icon = Weave.icons.search,
        actionText = if (hasShowAll) "Show all" else null,
        onAction = if (hasShowAll && showAllTo != null) {
            { onScopeChange(showAllTo) }
        } else {
            null
        },
    )
}

/** The results list in its group card, with the paging footer. */
@Composable
private fun <T : Any> ResultsHere(
    rows: List<SearchRow<T>>,
    listState: LazyListState,
    loadState: WeaveLoadState,
    onLoadMore: () -> Unit,
    safeBottom: Dp,
    result: @Composable LazyItemScope.(T) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().weaveContentWidth(),
        contentPadding = PaddingValues(
            start = Weave.space.screenGutter,
            end = Weave.space.screenGutter,
            top = Weave.space.space2,
            bottom = safeBottom + Weave.space.space2,
        ),
    ) {
        weaveGroup(
            key = "weave-search-results",
            items = rows,
            itemKey = { it.uniqueKey },
        ) { row ->
            result(row.item)
        }
        weaveLoadState(
            state = loadState,
            onRetry = onLoadMore,
            key = "weave-search-load-state",
        )
    }
}

/** Swallows every touch: a page that is leaving cannot be tapped. */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            // Initial pass: what the leaving page's own controls do in the main pass sees consumed changes.
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
        }
    }
}

/** Runs an action once for a quick double tap: the second within the double-tap time is ignored. */
@Composable
private fun rememberSearchTapGate(): (() -> Unit) -> Unit {
    var acted by remember { mutableStateOf(false) }
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(acted, timeout) {
        if (acted) {
            delay(timeout)
            acted = false
        }
    }
    return { action ->
        if (!acted) {
            acted = true
            action()
        }
    }
}

/** How many skeleton rows a loading search shows. */
private const val SKELETON_ROWS = 8

@Preview
@Composable
private fun WeaveSearchScreenPreview() {
    WeavePreview {
        WeaveSearchScreen(
            query = "",
            onQueryChange = {},
            onSearch = {},
            onBack = {},
            suggestions = listOf(
                WeaveSuggestion("r1", "pay electricity bill", WeaveSuggestionKind.Recent),
                WeaveSuggestion("r2", "call Amma", WeaveSuggestionKind.Recent),
            ),
            onRemoveRecent = {},
            onClearRecents = {},
            scopes = listOf("All"),
            scope = "All",
            results = listOf("Pay electricity bill"),
            result = { },
        )
    }
}