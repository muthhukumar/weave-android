package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSwitch

/** The catalog demo of [WeaveSwitch]: on, off and disabled, standalone with an accessibility label. */
@Composable
internal fun WeaveSwitchDemo() {
    var notifications by remember { mutableStateOf(true) }
    var sounds by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Switches") {
            WeaveSwitch(notifications, { notifications = it }, label = "Notifications")
            WeaveSwitch(sounds, { sounds = it }, label = "Sounds")
        }
        DemoSection("States") {
            WeaveSwitch(true, {}, label = "On")
            WeaveSwitch(false, {}, label = "Off")
            WeaveSwitch(true, {}, label = "Sync", enabled = false)
            WeaveSwitch(false, {}, label = "Send me a notification for every message in every channel")
        }
    }
}
