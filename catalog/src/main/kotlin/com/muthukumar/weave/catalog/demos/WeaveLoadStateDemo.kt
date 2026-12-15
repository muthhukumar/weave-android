package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.weaveLoadState

/** The test tag of the paging demo list. */
internal const val LOAD_STATE_PAGING_TAG = "weave-load-state-paging"

/** The catalog demo of `weaveLoadState`: every footer state, and a list that pages itself on scroll. */
@Composable
internal fun WeaveLoadStateDemo() {
    DemoColumn {
        DemoSection("Footer states") {
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 5)) {
                item { WeaveFootnote("Loading: a centred spinner that says Loading once.") }
                weaveLoadState(WeaveLoadState.Loading, onRetry = {}, key = "demo-loading")
                item { WeaveFootnote("Error: the message and a Retry text button.") }
                weaveLoadState(WeaveLoadState.Error("Couldn't load more. Check your connection."), onRetry = {}, key = "demo-error")
                item { WeaveFootnote("End: a quiet line that is not announced again.") }
                weaveLoadState(WeaveLoadState.End, onRetry = {}, key = "demo-end")
                item { WeaveFootnote("Idle: takes no room at all.") }
                weaveLoadState(WeaveLoadState.Idle, onRetry = {}, key = "demo-idle")
            }
        }
        DemoSection("Paging a list") {
            PagingDemo()
        }
    }
}

@Composable
private fun PagingDemo() {
    var items by remember { mutableStateOf((1..6).toList()) }
    var load by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle) }
    var attempt by remember { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    LaunchedEffect(list) {
        snapshotFlow {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            Triple(last, items.size, load)
        }.collect { (last, count, state) ->
            if (state == WeaveLoadState.Idle && last >= count - 1) load = WeaveLoadState.Loading
        }
    }
    LaunchedEffect(load, attempt) {
        if (load != WeaveLoadState.Loading) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        if (attempt == 0) {
            load = WeaveLoadState.Error("Couldn't load more. Check your connection.")
        } else {
            items = items + ((items.size + 1)..(items.size + 6)).toList()
            load = WeaveLoadState.End
        }
    }
    LazyColumn(
        Modifier.fillMaxWidth().height(Weave.space.space18 * 2).testTag(LOAD_STATE_PAGING_TAG),
        state = list,
    ) {
        items(items, key = { it }) { number ->
            WeaveText("Task ${number}", Modifier.fillMaxWidth().padding(Weave.space.space3))
        }
        weaveLoadState(load, onRetry = {
            attempt += 1
            load = WeaveLoadState.Loading
        })
    }
}
