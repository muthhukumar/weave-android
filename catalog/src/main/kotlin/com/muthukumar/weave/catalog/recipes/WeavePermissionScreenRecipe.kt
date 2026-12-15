package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.templates.WeavePermissionScreen
import com.muthukumar.weave.templates.WeavePermissionState

private val permissionStateLabels = listOf("Not asked", "Denied", "Blocked", "Granted")

/**
 * Recipe: the notification permission rationale for Seva with a chooser for all four [WeavePermissionState]s.
 * Allow and Open settings are simulated in the recipe so the catalog and its tests never ask Android for a real
 * permission; a real app would use `rememberLauncherForActivityResult` in `onRequest` and open the system settings
 * page in `onOpenSettings`.
 */
@Composable
internal fun WeavePermissionScreenRecipe() {
    var stateOrdinal by rememberSaveable { mutableIntStateOf(WeavePermissionState.NotAsked.ordinal) }
    val state = WeavePermissionState.entries[stateOrdinal]
    WeaveScaffold(
        topBar = {
            WeaveSurface(Modifier.fillMaxWidth(), ground = Weave.colors.background) {
                Column(
                    Modifier
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space3),
                ) {
                    WeaveSegmented(
                        options = WeavePermissionState.entries,
                        selected = state,
                        onSelect = { stateOrdinal = it.ordinal },
                        label = { permissionStateLabels[it.ordinal] },
                        modifier = Modifier.testTag("permission-state"),
                    )
                }
            }
        },
    ) {
        WeavePermissionScreen(
            title = "Stay on top of your bills",
            message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
            state = state,
            onRequest = { stateOrdinal = WeavePermissionState.Granted.ordinal },
            onOpenSettings = { stateOrdinal = WeavePermissionState.Granted.ordinal },
            onSkip = { stateOrdinal = WeavePermissionState.Denied.ordinal },
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
                WeaveBullet(Weave.icons.wallet, "Budget alerts before you overspend"),
            ),
        )
    }
}
