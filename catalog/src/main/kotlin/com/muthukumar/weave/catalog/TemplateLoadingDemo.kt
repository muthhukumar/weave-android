package com.muthukumar.weave.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.recipes.RecipeTask
import com.muthukumar.weave.catalog.recipes.sampleTasks
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveHeroStat
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.templates.WeaveDetailScreen
import com.muthukumar.weave.templates.WeaveListScreen
import com.muthukumar.weave.templates.WeaveProfileScreen
import com.muthukumar.weave.templates.WeaveScreenStatus
import kotlinx.coroutines.delay

/** The eight rows the list skeleton shows, so the loaded card keeps the same height. */
private val loadingDemoTasks = sampleTasks + listOf(
    RecipeTask(7, "Send rent receipt", "Next week"),
    RecipeTask(8, "Book eye check-up", "Next month"),
)

/**
 * Interaction demo for the template loading states: each screen starts on its skeleton and settles into the same
 * layout with content a moment later, so any jump between them is easy to see.
 */
@Composable
internal fun TemplateLoadingDemo(onBack: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    val showing = open
    if (showing == null) {
        WeaveScaffold(topBar = { WeaveTopBar("Loading to content", onBack = onBack) }) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                WeaveText("Each template shows its skeleton, then the same layout with data.", color = Weave.colors.textSecondary)
                WeaveButton("List", { open = "List" }, Modifier.fillMaxWidth(), fullWidth = true, size = WeaveButtonSize.Large)
                WeaveButton("Detail", { open = "Detail" }, Modifier.fillMaxWidth(), kind = WeaveButtonKind.Secondary, fullWidth = true, size = WeaveButtonSize.Large)
                WeaveButton("Profile", { open = "Profile" }, Modifier.fillMaxWidth(), kind = WeaveButtonKind.Secondary, fullWidth = true, size = WeaveButtonSize.Large)
                WeaveButton("Empty list", { open = "Empty" }, Modifier.fillMaxWidth(), kind = WeaveButtonKind.Secondary, fullWidth = true, size = WeaveButtonSize.Large)
            }
        }
        return
    }
    var status by remember(showing) { mutableStateOf(WeaveScreenStatus.Loading) }
    LaunchedEffect(showing) {
        if (showing == null || showing == "Empty") return@LaunchedEffect
        status = WeaveScreenStatus.Loading
        delay(1_200)
        status = WeaveScreenStatus.Content
    }
    val close = { open = null }
    when (showing) {
        "Empty" -> WeaveListScreen(
            title = "Tasks",
            items = emptyList<Int>(),
            key = { it },
            status = WeaveScreenStatus.Empty,
            onRetry = {},
            onBack = close,
            empty = {
                WeaveEmptyState(
                    "No tasks yet",
                    message = "Add a task to start your day.",
                    icon = Weave.icons.check,
                    actionText = "Add a task",
                    onAction = {},
                )
            },
            item = { _, _ -> },
        )
        "List" -> WeaveListScreen(
            title = "Tasks",
            items = loadingDemoTasks,
            key = { it.id },
            status = status,
            onRetry = {},
            onBack = close,
            item = { task, _ -> WeaveListRow(task.title, subtitle = task.due, onClick = {}) },
        )
        "Detail" -> WeaveDetailScreen(
            title = "Diwali home renovation",
            status = status,
            onRetry = {},
            onBack = close,
            hero = {
                WeaveHeroHeader(
                    title = "Diwali home renovation",
                    subtitle = "Kumar Traders · ₹18,500",
                )
            },
            content = {
                item(key = "details") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveSectionHeader("Details")
                        WeaveDetailGroup {
                            row("Paid to", "Kumar Traders")
                            row("Category", "Diwali preparation")
                            row("Amount", "₹18,500")
                        }
                    }
                }
                item(key = "notes") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveText("The countertop quote is still pending. Measure the window wall again before ordering cabinets, and pick tiles with a matte finish.", style = Weave.type.body)
                    }
                }
                item(key = "extra") {
                    WeaveDetailGroup(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                        row("Method", "UPI · HDFC ••9012", mono = true)
                    }
                }
            },
        )
        else -> WeaveProfileScreen(
            name = "Ananya Iyer",
            onBack = close,
            header = {
                WeaveHeroHeader(
                    title = "Ananya Iyer",
                    subtitle = "Food writer · Chennai",
                    leading = { WeaveAvatar("Ananya Iyer", size = WeaveAvatarSize.Xl) },
                    media = {
                        WeaveSurface(
                            Modifier.fillMaxSize(),
                            ground = Weave.colors.accentSubtle,
                            contentAlignment = Alignment.Center,
                        ) {
                            WeaveIcon(Weave.icons.photo, contentDescription = null, tint = Weave.colors.accentText, size = Weave.size.iconXl)
                        }
                    },
                    meta = { WeaveMetaChip("Chennai, Tamil Nadu", icon = Weave.icons.mapPin) },
                    stats = listOf(
                        WeaveHeroStat("Posts", "128"),
                        WeaveHeroStat("Followers", "12.4K"),
                        WeaveHeroStat("Following", "312"),
                    ),
                    actions = {
                        WeaveButton("Follow", {}, kind = WeaveButtonKind.Secondary)
                        WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                    },
                )
            },
            tabs = listOf("Posts", "Likes"),
            selectedTab = "Posts",
            onTabSelect = {},
            tab = { WeaveTab(it) },
            status = status,
            onRetry = {},
            page = {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                ) {
                    WeaveGroup {
                        item { WeaveListRow("Tried the new filter coffee", subtitle = "2h · Chennai") }
                        item { WeaveListRow("Kodai trip notes", subtitle = "Yesterday") }
                    }
                    WeaveText("Tried the new filter coffee at Mylapore — ₹120 well spent. The hills were misty and the soup was worth the drive.", style = Weave.type.body)
                    WeaveGroup {
                        item { WeaveListRow("Liked by Divya", subtitle = "கொடைக்கானல் பயணம்") }
                        item { WeaveListRow("Liked by Arjun", subtitle = "Filter coffee at Mylapore") }
                    }
                }
            },
        )
    }
}
