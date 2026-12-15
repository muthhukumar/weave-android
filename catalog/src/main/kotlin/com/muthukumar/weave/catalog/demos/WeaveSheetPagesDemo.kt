package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSheetPages]: a drill-in stack inside one sheet whose header title follows the page. */
@Composable
internal fun WeaveSheetPagesDemo() {
    var theme by remember { mutableStateOf("System") }
    var notifications by remember { mutableStateOf(true) }
    DemoColumn {
        DemoSection("Drill-in pages") {
            OverlayDemo("Open settings pages") { open, close ->
                var pages by remember { mutableStateOf(listOf("Settings")) }
                WeaveSheet(
                    open, close, title = pages.last(),
                    onBack = ({ pages = pages.dropLast(1) }.takeIf { pages.size > 1 }),
                ) {
                    WeaveSheetPages(pages) { page ->
                        Column(Modifier.fillMaxWidth()) {
                            when (page) {
                                "Settings" -> {
                                    WeaveListRow("Choose theme", subtitle = theme, chevron = true, onClick = { pages = pages + "Theme" })
                                    WeaveListRow("Notifications", subtitle = if (notifications) "On" else "Off", chevron = true, onClick = { pages = pages + "Notifications" })
                                }
                                "Theme" -> WeaveRadioList(listOf("Light", "Dark", "System"), theme, { theme = it }, { it })
                                else -> WeaveListRow("Task reminders", trailing = { WeaveSwitch(notifications, { notifications = it }) })
                            }
                        }
                    }
                }
            }
        }
    }
}
