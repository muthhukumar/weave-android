package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.catalog.recipes.WeaveAboutScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveAuthScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveChangelogScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveCodeVerifyScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveDatedListScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveDetailScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveFormScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveLaunchScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveListScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveLockScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveOnboardingFlowRecipe
import com.muthukumar.weave.catalog.recipes.WeavePermissionScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveProfileScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveSearchScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveSettingsScreenRecipe
import com.muthukumar.weave.catalog.recipes.WeaveStatusScreenRecipe
// weave:template-imports (newComponent --tier=templates adds imports above this line)

/** One screen template in the catalog: its name, the shape of the screen, and the recipe that shows it with data. */
internal class TemplateEntry(val name: String, val kind: WeaveTemplateKind, val content: @Composable () -> Unit)

/**
 * Every Weave screen template. `./gradlew newComponent --tier=templates` adds entries above the marker;
 * the Templates tab and docs/index.md are built from this list and each template's `@WeaveTemplate`.
 */
internal val templateEntries: List<TemplateEntry> = listOf(
    TemplateEntry("WeaveListScreen", WeaveTemplateKind.Collection) { WeaveListScreenRecipe() },
    TemplateEntry("WeaveDatedListScreen", WeaveTemplateKind.Collection) { WeaveDatedListScreenRecipe() },
    TemplateEntry("WeaveDetailScreen", WeaveTemplateKind.Detail) { WeaveDetailScreenRecipe() },
    TemplateEntry("WeaveProfileScreen", WeaveTemplateKind.Detail) { WeaveProfileScreenRecipe() },
    TemplateEntry("WeaveSettingsScreen", WeaveTemplateKind.Settings) { WeaveSettingsScreenRecipe() },
    TemplateEntry("WeaveAboutScreen", WeaveTemplateKind.Settings) { WeaveAboutScreenRecipe() },
    TemplateEntry("WeaveChangelogScreen", WeaveTemplateKind.Settings) { WeaveChangelogScreenRecipe() },
    TemplateEntry("WeaveFormScreen", WeaveTemplateKind.Form) { WeaveFormScreenRecipe() },
    TemplateEntry("WeaveOnboardingFlow", WeaveTemplateKind.Entry) { WeaveOnboardingFlowRecipe() },
    TemplateEntry("WeaveLaunchScreen", WeaveTemplateKind.Entry) { WeaveLaunchScreenRecipe() },
    TemplateEntry("WeavePermissionScreen", WeaveTemplateKind.Entry) { WeavePermissionScreenRecipe() },
    TemplateEntry("WeaveAuthScreen", WeaveTemplateKind.Entry) { WeaveAuthScreenRecipe() },
    TemplateEntry("WeaveCodeVerifyScreen", WeaveTemplateKind.Entry) { WeaveCodeVerifyScreenRecipe() },
    TemplateEntry("WeaveLockScreen", WeaveTemplateKind.Entry) { WeaveLockScreenRecipe() },
    TemplateEntry("WeaveStatusScreen", WeaveTemplateKind.Status) { WeaveStatusScreenRecipe() },
    TemplateEntry("WeaveSearchScreen", WeaveTemplateKind.Search) { WeaveSearchScreenRecipe() },
    // weave:template-entries (newComponent adds entries above this line)
)
