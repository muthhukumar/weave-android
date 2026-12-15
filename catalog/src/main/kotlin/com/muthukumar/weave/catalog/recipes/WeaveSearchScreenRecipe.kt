package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveHighlightedText
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.templates.WeaveScreenStatus
import com.muthukumar.weave.templates.WeaveSearchScreen
import com.muthukumar.weave.weaveItemShape
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One thing the search recipe can find: a task, a note or a person. */
@Immutable
internal data class RecipeSearchHit(
    val id: Int,
    val kind: String,
    val title: String,
    val subtitle: String,
)

internal val recipeSearchHits: List<RecipeSearchHit> = listOf(
    RecipeSearchHit(1, "Tasks", "Pay TNEB electricity bill", "Today · ₹1,240"),
    RecipeSearchHit(2, "Tasks", "Recharge Jio — 98765 43210", "Tomorrow · ₹299"),
    RecipeSearchHit(3, "Tasks", "Book passport office appointment", "Sat · Documents ready"),
    RecipeSearchHit(4, "Tasks", "दवाई लेनी है", "Today · 6:00 PM"),
    RecipeSearchHit(5, "Tasks", "Call Amma about Sunday lunch", "Tomorrow"),
    RecipeSearchHit(6, "Tasks", "Renew Metro card", "Sun · ₹200"),
    RecipeSearchHit(7, "Tasks", "Pay maid salary for December", "Mon · ₹8,000"),
    RecipeSearchHit(8, "Tasks", "Book cab to airport at 4 AM", "Fri"),
    RecipeSearchHit(9, "Notes", "Tamil class notes — verb tables", "Edited yesterday"),
    RecipeSearchHit(10, "Notes", "हिन्दी व्याकरण के नोट्स", "Edited Mon"),
    RecipeSearchHit(11, "Notes", "Chai tapri near Jayanagar — best prices", "Saved notes"),
    RecipeSearchHit(12, "Notes", "Trip plan: Mahabalipuram weekend", "2 people editing"),
    RecipeSearchHit(13, "Notes", "Recipe: pongal, tomato rasam, payasam", "Family · ₹450 ingredients"),
    RecipeSearchHit(14, "Notes", "Ideas for the apartment buyers meetup", "Last week"),
    RecipeSearchHit(15, "People", "Suresh Rao", "Plumber · Hindi speaking · 800 m"),
    RecipeSearchHit(16, "People", "Priya Nair", "Neighbour · Jayanagar"),
    RecipeSearchHit(17, "People", "Amma", "Family · 98765 43210"),
    RecipeSearchHit(18, "People", "Arun Kumar (electrician)", "₹500 visit charge"),
    RecipeSearchHit(19, "People", "Meena Joseph", "Tamil teacher"),
    RecipeSearchHit(20, "People", "Ravi Shankar", "Accountant · ₹1,200/month retainer"),
)

/** The scopes of the search recipe, in order; "All" is first. */
internal val recipeSearchScopes: List<String> = listOf("All", "Tasks", "Notes", "People")

/** How many results one page of the search recipe holds. */
private const val PAGE_SIZE = 6

/** The words whose first search fails, so the error and its retry can be tried. */
private const val FAILING_FIRST = "passport"

/**
 * Recipe: universal search over tasks, notes and people. Recents can be removed and cleared, typing gives live
 * suggestions, a search shows scopes with counts and two pages of highlighted results, and the first search for
 * "passport" fails and works on retry. Copy this file and replace the sample data.
 *
 * @param delayMillis how long a search and a page take; the recipe test sets it to zero.
 * @param onBack called when the search page leaves.
 */
@Composable
internal fun WeaveSearchScreenRecipe(delayMillis: Long = 300, onBack: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf<String?>("All") }
    var status by remember { mutableStateOf(WeaveScreenStatus.Content) }
    var results by remember { mutableStateOf<List<RecipeSearchHit>>(emptyList()) }
    var loadState by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle) }
    var allMatches by remember { mutableStateOf<List<RecipeSearchHit>>(emptyList()) }
    var opened by remember { mutableStateOf<String?>(null) }
    val recents = remember { mutableStateListOf("pay electricity bill", "tamil class notes", "Suresh Rao") }
    val failedOnce = remember { mutableSetOf<String>() }
    val jobs = rememberCoroutineScope()
    val running = remember { arrayOfNulls<Job>(1) }

    fun matches(text: String, inScope: String?): List<RecipeSearchHit> {
        val words = text.trim()
        return recipeSearchHits.filter { hit ->
            (inScope == null || inScope == "All" || hit.kind == inScope) &&
                (words.isEmpty() || hit.title.contains(words, ignoreCase = true) || hit.subtitle.contains(words, ignoreCase = true))
        }
    }

    fun search(text: String) {
        searched = text
        status = WeaveScreenStatus.Loading
        loadState = WeaveLoadState.Idle
        // An answer to the search before this one must not land under it.
        running[0]?.cancel()
        running[0] = jobs.launch {
            if (delayMillis > 0) delay(delayMillis)
            if (text.trim().equals(FAILING_FIRST, ignoreCase = true) && failedOnce.add(text.trim().lowercase())) {
                status = WeaveScreenStatus.Error
                return@launch
            }
            allMatches = matches(text, scope)
            results = allMatches.take(PAGE_SIZE)
            status = WeaveScreenStatus.Content
            loadState = if (allMatches.size > PAGE_SIZE) WeaveLoadState.Idle else WeaveLoadState.End
        }
    }

    fun loadMore() {
        if (loadState != WeaveLoadState.Idle || status != WeaveScreenStatus.Content) return
        loadState = WeaveLoadState.Loading
        running[0] = jobs.launch {
            if (delayMillis > 0) delay(delayMillis)
            results = allMatches.take(results.size + PAGE_SIZE)
            loadState = if (results.size >= allMatches.size) WeaveLoadState.End else WeaveLoadState.Idle
        }
    }

    val suggestions = when {
        query.isBlank() -> recents.map { text ->
            WeaveSuggestion(text, text, kind = WeaveSuggestionKind.Recent)
        }
        else -> matches(query, "All").take(PAGE_SIZE).map { hit ->
            WeaveSuggestion(
                key = "hit-${hit.id}",
                text = hit.title,
                kind = if (hit.kind == "People") {
                    WeaveSuggestionKind.Result
                } else {
                    WeaveSuggestionKind.Suggestion
                },
                subtitle = "${hit.kind} · ${hit.subtitle}",
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        WeaveSearchScreen(
            query = query,
            onQueryChange = { query = it },
            onSearch = { text ->
                if (text.isNotBlank() && text !in recents) {
                    recents.add(0, text)
                    while (recents.size > 5) recents.removeAt(recents.lastIndex)
                }
                search(text)
            },
            modifier = Modifier.fillMaxSize(),
            onBack = onBack,
            suggestions = suggestions,
            onSuggestion = { suggestion ->
                when (suggestion.kind) {
                    WeaveSuggestionKind.Result -> opened = suggestion.text
                    else -> search(suggestion.text)
                }
            },
            onRemoveRecent = { recents.remove(it.text) },
            onClearRecents = { recents.clear() },
            scopes = recipeSearchScopes,
            scope = scope,
            onScopeChange = { chosen ->
                running[0]?.cancel()
                scope = chosen
                allMatches = matches(searched, chosen)
                results = allMatches.take(PAGE_SIZE)
                loadState = if (allMatches.size > PAGE_SIZE) WeaveLoadState.Idle else WeaveLoadState.End
                status = WeaveScreenStatus.Content
            },
            scopeLabel = { it },
            scopeCount = { name -> matches(searched, name).size },
            results = results,
            resultKey = { it.id },
            status = status,
            onRetry = { search(searched) },
            loadState = loadState,
            onLoadMore = { loadMore() },
            result = { hit ->
                WeaveSurface(
                    WeaveAction.Click({ opened = hit.title }),
                    WeaveIndication.TonalRipple,
                    Modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight).testTag("recipe-hit-${hit.id}"),
                    shape = weaveItemShape(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                    ) {
                        Column(Modifier.weight(1f)) {
                            WeaveHighlightedText(text = hit.title, query = query)
                            WeaveText("${hit.kind} · ${hit.subtitle}", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        }
                    }
                }
            },
        )
        WeaveVisible(opened) { title ->
            WeaveText(
                "Opened $title",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Weave.space.space4)
                    .testTag("recipe-opened"),
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
            )
        }
    }
}