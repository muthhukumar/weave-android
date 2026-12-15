package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.templates.WeaveOnboardingFlow
import com.muthukumar.weave.templates.WeaveOnboardingStep
import com.muthukumar.weave.templates.WeavePermissionScreen
import com.muthukumar.weave.templates.WeavePermissionState

@Composable
private fun BudgetIllustration(icon: ImageVector) {
    WeaveSurface(
        Modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.accentSubtle,
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.padding(Weave.space.space6)) {
            WeaveIcon(icon, contentDescription = null, tint = Weave.colors.accent, size = Weave.size.iconXl)
        }
    }
}

/**
 * Recipe: a three-page onboarding for an Indian household budget, followed by the notification permission. The
 * WhatsApp/UPI-era copy uses rupees, an Indian name and a Hindi bill reminder. Finishing or skipping onboarding shows
 * the permission rationale; Allow is simulated so the catalog and its tests never ask Android for a real permission.
 */
@Composable
internal fun WeaveOnboardingFlowRecipe() {
    var stage by rememberSaveable { mutableIntStateOf(0) }
    var permissionOrdinal by rememberSaveable { mutableIntStateOf(WeavePermissionState.NotAsked.ordinal) }
    val permission = WeavePermissionState.entries[permissionOrdinal]
    val steps = listOf(
        WeaveOnboardingStep(
            title = "Know where every rupee goes",
            message = "Track your household budget in one place, from sabzi to school fees.",
            illustration = { BudgetIllustration(Weave.icons.wallet) },
            bullets = listOf(
                WeaveBullet(Weave.icons.receipt, "Add a bill in seconds"),
                WeaveBullet(Weave.icons.wallet, "See ₹18,500 left for the month"),
                WeaveBullet(Weave.icons.users, "Share the budget with family"),
            ),
        ),
        WeaveOnboardingStep(
            title = "Plan the month together",
            message = "Set limits for groceries, rent and savings before the month begins.",
            illustration = { BudgetIllustration(Weave.icons.chartPie) },
            bullets = listOf(
                WeaveBullet(Weave.icons.chartPie, "Budgets for each category"),
                WeaveBullet(Weave.icons.target, "Savings goals like ₹50,000"),
                WeaveBullet(Weave.icons.receipt, "दवाई और बिजली बिल का हिसाब"),
            ),
        ),
        WeaveOnboardingStep(
            title = "Never miss a due date",
            message = "Get a nudge before rent, electricity and EMIs are due.",
            illustration = { BudgetIllustration(Weave.icons.bell) },
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Reminders two days before"),
                WeaveBullet(Weave.icons.calendar, "EMI and bill dates in one list"),
            ),
        ),
    )
    LaunchedEffect(permission) {
        if (permission == WeavePermissionState.Granted) stage = 2
    }
    if (stage == 0) {
        WeaveOnboardingFlow(
            steps = steps,
            onFinish = { stage = 1 },
        )
    } else if (stage == 1) {
        WeavePermissionScreen(
            title = "Stay on top of your bills",
            message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
            state = permission,
            onRequest = { permissionOrdinal = WeavePermissionState.Granted.ordinal },
            onOpenSettings = { permissionOrdinal = WeavePermissionState.Granted.ordinal },
            onSkip = { stage = 2 },
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
                WeaveBullet(Weave.icons.wallet, "Budget alerts before you overspend"),
            ),
        )
    } else {
        WeaveScaffold {
            WeaveEmptyState(
                title = "You're ready to budget",
                modifier = Modifier.fillMaxSize(),
                message = "Track every rupee for your household, from sabzi to school fees.",
                icon = Weave.icons.check,
            )
        }
    }
}
