package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

private val DEMO_LANGUAGES = listOf(
    "English", "Tamil", "Hindi", "Telugu", "Kannada", "Malayalam", "Bengali", "Gujarati", "Punjabi", "Marathi",
    "Urdu", "Odia", "Assamese", "Sanskrit", "Konkani", "Kashmiri", "Sindhi", "Nepali", "French", "German",
    "Spanish", "Italian", "Portuguese", "Dutch", "Swedish", "Norwegian", "Danish", "Finnish", "Polish", "Greek",
    "Turkish", "Japanese", "Korean", "Chinese", "Thai", "Vietnamese", "Indonesian", "Malay", "Swahili", "Arabic",
)

/** The catalog demo of [WeaveOptionSheet]: 40 languages, the search field, and a chosen option far down in view. */
@Composable
internal fun WeaveOptionSheetDemo() {
    var language by remember { mutableStateOf("Swahili") }
    DemoColumn {
        DemoSection("Search and choose") {
            WeaveText("Selected: " + language, style = Weave.type.callout, color = Weave.colors.textSecondary)
            OverlayDemo("Choose language") { open, close ->
                WeaveOptionSheet(open, close, "Language", DEMO_LANGUAGES, language, { language = it; close() }, { it })
            }
        }
    }
}
