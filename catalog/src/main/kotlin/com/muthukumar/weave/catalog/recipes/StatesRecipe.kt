package com.muthukumar.weave.catalog.recipes

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import kotlinx.coroutines.delay

/** What a screen that loads data can be showing. */
internal enum class LoadState { Loading, Empty, Error, Content }

/**
 * Recipe: loading, empty, error and content states of one screen. One `AnimatedContent` over the state
 * swaps them with `fadeThrough`; loading shows skeletons shaped like the content; retry goes through
 * loading again.
 */
@Composable
internal fun StatesRecipe(onBack: () -> Unit) {
    var state by remember { mutableStateOf(LoadState.Loading) }
    var retries by remember { mutableIntStateOf(0) }
    val motion = Weave.motion
    LaunchedEffect(retries) {
        if (retries > 0) {
            state = LoadState.Loading
            delay(1_500)
            state = LoadState.Content
        }
    }
    WeaveScaffold(topBar = { WeaveTopBar("Inbox", onBack = onBack) }) {
        Column(Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveSegmented(LoadState.entries.map { it.name }, state.ordinal, { state = LoadState.entries[it] })
            AnimatedContent(state, Modifier.fillMaxWidth(), transitionSpec = { motion.fadeThrough() }, label = "recipe-states") { shown ->
                when (shown) {
                    LoadState.Loading -> TaskRows(loading = true)
                    LoadState.Content -> TaskRows(loading = false)
                    LoadState.Empty -> WeaveEmptyState(
                        "Inbox zero",
                        message = "New tasks you capture land here.",
                        icon = Weave.icons.check,
                        actionText = "Add a task",
                        onAction = {},
                    )
                    LoadState.Error -> WeaveBanner(
                        "Couldn't reach the server. Your changes are saved on this phone.",
                        tone = WeaveTone.Danger,
                        title = "Offline",
                        actionText = "Retry",
                        onAction = { retries++ },
                    )
                }
            }
        }
    }
}

/** The content rows; while [loading] each row is a skeleton of the same size. */
@Composable
private fun TaskRows(loading: Boolean) {
    WeaveGroup {
        WeaveForEach(sampleTasks.take(4), key = { it.id }) { task ->
            WeaveSkeleton(loading, Modifier.fillMaxWidth()) { WeaveListRow(task.title, subtitle = task.due) }
        }
    }
}
