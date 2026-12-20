package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveMarkdown
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveStat
import com.muthukumar.weave.components.WeaveStatRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

/**
 * Recipe: a detail screen. Back and an overflow menu in the top bar, a title with meta chips, stats,
 * prose, and actions; the destructive one confirms in a dialog.
 */
@Composable
internal fun DetailRecipe(onBack: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Project",
                onBack = onBack,
                actions = {
                    Box {
                        WeaveIconButton(Weave.icons.more, "More", { menu = true })
                        WeaveMenu(menu, { menu = false }) {
                            WeaveMenuItem("Rename", { menu = false }, icon = Weave.icons.edit)
                            WeaveMenuItem("Share", { menu = false }, icon = Weave.icons.share)
                            WeaveMenuItem("Archive", { menu = false }, icon = Weave.icons.archive)
                            WeaveMenuItem("Delete", { menu = false; confirmDelete = true }, icon = Weave.icons.delete, danger = true)
                        }
                    }
                },
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
            ) {
                WeaveText("Kitchen renovation", style = Weave.type.headline)
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveMetaChip("Due Jan 30", icon = Weave.icons.calendar)
                    WeaveMetaChip("Home", icon = Weave.icons.pin)
                }
                WeaveStatRow(listOf(WeaveStat("Tasks", "18"), WeaveStat("Done", "11"), WeaveStat("Budget", "62%")))
            }
            Column {
                WeaveSectionHeader("Notes")
                WeaveMarkdown(
                    "Waiting on the **countertop quote** before ordering cabinets.\n\n" +
                        "- Measure the window wall again\n- Pick tiles with *matte* finish\n- Ask about `induction` wiring",
                    Modifier.padding(horizontal = Weave.space.screenGutter),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                WeaveButton("Edit", {}, Modifier.weight(1f), icon = Weave.icons.edit)
                WeaveButton("Delete", { confirmDelete = true }, Modifier.weight(1f), kind = WeaveButtonKind.Danger)
            }
        }
    }
    WeaveDialog(
        confirmDelete,
        { confirmDelete = false },
        "Delete project?",
        text = "Its 18 tasks are deleted too. This can't be undone.",
        confirmText = "Delete",
        onConfirm = { confirmDelete = false; onBack() },
        danger = true,
    )
}
