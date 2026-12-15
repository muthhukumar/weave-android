package com.muthukumar.weave.catalog.recipes

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.components.WeaveBarChart
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveRadioList
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSheetPages
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveTabs
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

private val sorts = listOf("Due date", "Title", "Recently added")
private val projects = listOf("Home", "Work", "Errands")

/**
 * Recipe: tabs and sheets. Tabs slide on the X axis; Sort is a one-choice option sheet; Filter is a
 * sheet that drills into a sub-page and back.
 */
@Composable
internal fun TabsSheetsRecipe(onBack: () -> Unit) {
    val tabLabels = listOf("Overview", "Tasks")
    var tab by remember { mutableIntStateOf(0) }
    var sort by remember { mutableStateOf(sorts.first()) }
    var sortOpen by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var filterPages by remember { mutableStateOf(listOf("Filter")) }
    var project by remember { mutableStateOf(projects.first()) }
    val motion = Weave.motion

    WeaveScaffold(topBar = { WeaveTopBar("Review", onBack = onBack) }) {
        Column(Modifier.fillMaxSize()) {
            WeaveTabs(tabLabels.indices.toList(), tab, { tab = it }, tab = { WeaveTab(tabLabels[it]) })
            AnimatedContent(
                tab,
                transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) },
                label = "recipe-tabs",
            ) { shown ->
                Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    when (shown) {
                        0 -> WeaveCard {
                            WeaveText("Done this week", style = Weave.type.title)
                            WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f, 1f, 2f), listOf("M", "T", "W", "T", "F", "S", "S"))
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                                WeaveButton("Sort: $sort", { sortOpen = true }, kind = WeaveButtonKind.Secondary, icon = Weave.icons.sort)
                                WeaveButton("Filter", { filterPages = listOf("Filter"); filterOpen = true }, kind = WeaveButtonKind.Secondary)
                            }
                            WeaveGroup {
                                sampleTasks.filter { !it.done }.forEach { task -> item(task.id) { WeaveListRow(task.title, subtitle = task.due) } }
                            }
                        }
                    }
                }
            }
        }
    }
    WeaveOptionSheet(sortOpen, { sortOpen = false }, "Sort by", sorts, sort, { sort = it; sortOpen = false }, { it })
    WeaveSheet(
        filterOpen,
        { filterOpen = false },
        title = filterPages.last(),
        onBack = { filterPages = filterPages.dropLast(1) }.takeIf { filterPages.size > 1 },
    ) {
        WeaveSheetPages(filterPages) { page ->
            when (page) {
                "Filter" -> WeaveGroup {
                    item { WeaveListRow("Project", value = project, chevron = true, onClick = { filterPages = filterPages + "Project" }) }
                    item { WeaveListRow("Show done", chevron = true, onClick = {}) }
                }
                else -> WeaveRadioList(projects, project, { project = it; filterPages = filterPages.dropLast(1) }, { it })
            }
        }
    }
}
