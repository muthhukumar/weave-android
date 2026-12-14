package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.catalog.REFRESH_DEMO_MS
import com.muthukumar.weave.components.*
import kotlinx.coroutines.delay

/** The catalog demo of [WeavePullToRefresh]. */
@Composable
internal fun WeavePullToRefreshDemo() {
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
}
