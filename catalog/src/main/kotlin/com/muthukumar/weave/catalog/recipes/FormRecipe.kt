package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveDatePicker
import com.muthukumar.weave.components.WeaveDayPicker
import com.muthukumar.weave.components.WeaveDropdownField
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val repeats = listOf("Never", "Daily", "Weekly", "Monthly")

/**
 * Recipe: a form. Validation shown once a field was touched, pickers in sheets and dialogs, a section
 * that appears only for weekly repeats, and a save button that shows progress.
 */
@Composable
internal fun FormRecipe(onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("Never") }
    var repeatOpen by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf<Long?>(null) }
    var dateOpen by remember { mutableStateOf(false) }
    var days by remember { mutableStateOf(setOf(DayOfWeek.MONDAY)) }
    var remind by remember { mutableStateOf(true) }
    var priority by remember { mutableIntStateOf(1) }
    var saving by remember { mutableStateOf(false) }
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    val titleError = "Give the task a title".takeIf { touched && title.isBlank() }
    val dateText = date?.let { DateTimeFormatter.ofPattern("EEE, d MMM").format(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC)) }

    WeaveScaffold(topBar = { WeaveTopBar("New task", onBack = onBack) }, snackbarHostState = snackbar) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
        ) {
            WeaveTextField(title, { title = it; touched = true }, label = "Title", placeholder = "What needs doing?", error = titleError)
            WeaveTextField(notes, { notes = it }, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
            WeaveDropdownField(dateText, { dateOpen = true }, label = "Due", placeholder = "No date")
            WeaveDropdownField(repeat, { repeatOpen = true }, label = "Repeat")
            WeaveVisible(repeat.takeIf { it == "Weekly" }) {
                WeaveDayPicker(days, { days = it })
            }
            WeaveSegmented(listOf("Low", "Normal", "High"), priority, { priority = it })
            WeaveGroup {
                item { WeaveListRow("Remind me", subtitle = "At 9:00 on the due date", trailing = { WeaveSwitch(remind, { remind = it }) }) }
            }
            WeaveButton(
                "Save",
                {
                    touched = true
                    if (title.isNotBlank()) {
                        saving = true
                        scope.launch {
                            delay(1_200)
                            saving = false
                            snackbar.show("Saved “$title”")
                        }
                    }
                },
                loading = saving,
                fullWidth = true,
            )
        }
    }
    WeaveOptionSheet(repeatOpen, { repeatOpen = false }, "Repeat", repeats, repeat, { repeat = it; repeatOpen = false }, { it })
    WeaveDatePicker(dateOpen, { dateOpen = false }, { date = it; dateOpen = false })
}
