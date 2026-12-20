package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveBottomActionBar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveMarkdown
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.templates.WeaveDetailScreen
import com.muthukumar.weave.templates.WeaveScreenStatus

/**
 * Recipe: an expense detail screen. A hero with a meta line, a detail group, Markdown notes, a sticky bottom action
 * bar and a delete confirmation opened from the overflow menu.
 */
@Composable
internal fun WeaveDetailScreenRecipe(onBack: () -> Unit = {}) {
    var confirmDelete by remember { mutableStateOf(false) }
    var paid by remember { mutableStateOf(false) }
    WeaveDetailScreen(
        title = "Diwali home renovation",
        onBack = onBack,
        status = WeaveScreenStatus.Content,
        hero = {
            WeaveHeroHeader(
                title = "Diwali home renovation",
                subtitle = "Kumar Traders · ₹18,500",
                leading = {
                    WeaveIconTile(Weave.icons.receipt)
                },
                meta = {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                        WeaveMetaChip("Due 18 Dec", icon = Weave.icons.calendar)
                        WeaveMetaChip("Home", icon = Weave.icons.tag)
                    }
                },
            )
        },
        actions = {
            WeaveIconButton(Weave.icons.edit, "Edit", {}, enabled = !paid)
        },
        menu = { dismiss ->
            WeaveMenuItem("Rename", onClick = { dismiss() }, icon = Weave.icons.edit)
            WeaveMenuItem("Share", onClick = { dismiss() }, icon = Weave.icons.share)
            WeaveMenuItem(
                "Delete",
                onClick = {
                    dismiss()
                    confirmDelete = true
                },
                icon = Weave.icons.delete,
                danger = true,
            )
        },
        bottomBar = {
            WeaveBottomActionBar(
                leading = {
                    Column {
                        WeaveText("Balance", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        WeaveAmountText(minor = if (paid) 0L else 1_850_000L, currency = "INR")
                    }
                },
                actions = {
                    WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary, enabled = !paid)
                    WeaveButton(
                        text = if (paid) "Paid" else "Mark paid",
                        onClick = { paid = true },
                        enabled = !paid,
                    )
                },
            )
        },
        skeleton = {
            WeaveSkeleton(loading = true, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.sectionGap)) {
                    WeaveHeroHeader(title = "Diwali home renovation", subtitle = "Kumar Traders · ₹18,500")
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveSectionHeader("Details")
                        WeaveDetailGroup {
                            row("Paid to", "कुमार ट्रेडर्स · Kumar Traders")
                            row("Amount", "₹18,500", emphasis = true)
                        }
                    }
                    WeaveMarkdown("Waiting on the **countertop quote**.", Modifier.padding(horizontal = Weave.space.screenGutter))
                }
            }
        },
        content = {
            item(key = "details", contentType = "details") {
                Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                    WeaveSectionHeader("Details")
                    WeaveDetailGroup {
                        row("Paid to", "कुमार ट्रेडर्स · Kumar Traders")
                        row("Category", "Diwali preparation")
                        row("Method", "UPI · HDFC ••9012", mono = true)
                        row("Amount", "₹18,500", emphasis = true)
                    }
                }
            }
            item(key = "notes", contentType = "notes") {
                Column(Modifier.fillMaxWidth()) {
                    WeaveSectionHeader("Notes")
                    WeaveMarkdown(
                        "Waiting on the **countertop quote** before ordering cabinets.\n\n" +
                            "- Measure the window wall again\n- Pick tiles with *matte* finish\n- Ask about `induction` wiring",
                        Modifier.padding(horizontal = Weave.space.screenGutter),
                    )
                }
            }
        },
    )
    WeaveDialog(
        visible = confirmDelete,
        onDismiss = { confirmDelete = false },
        title = "Delete expense?",
        text = "This removes the expense and its notes from your ledger. This can't be undone.",
        confirmText = "Delete",
        onConfirm = {
            confirmDelete = false
            onBack()
        },
        danger = true,
    )
}
