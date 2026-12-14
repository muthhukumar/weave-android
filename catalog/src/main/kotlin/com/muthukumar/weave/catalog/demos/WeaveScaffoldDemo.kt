package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.*
import kotlinx.coroutines.launch

/** The catalog demo of [WeaveScaffold]. */
@Composable
internal fun WeaveScaffoldDemo() {
    ScreenFrame(Weave.space.space18 * 5) {
        val snackbar = remember { WeaveSnackbarHostState() }
        val scope = rememberCoroutineScope()
        WeaveScaffold(
            topBar = { WeaveTopBar("Today", largeTitle = true) },
            floatingAction = { WeaveFab(Weave.icons.add, "Add", { scope.launch { snackbar.show("Task added", "Undo") } }) },
            snackbarHostState = snackbar,
        ) {
            Column(Modifier.padding(horizontal = Weave.space.screenGutter)) {
                WeaveGroup { item { WeaveListRow("Plan the week") }; item { WeaveListRow("Call the bank") } }
            }
        }
    }
}
