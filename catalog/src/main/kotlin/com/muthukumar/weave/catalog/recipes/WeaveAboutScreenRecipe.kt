package com.muthukumar.weave.catalog.recipes

import android.content.ClipData
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.templates.WeaveAboutScreen
import com.muthukumar.weave.templates.WeaveLicense
import kotlinx.coroutines.launch

private const val ABOUT_VERSION = "2.4.0 (240)"

private val aboutLicenses = listOf(
    WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/"),
    WeaveLicense("AndroidX", "Apache 2.0", "https://developer.android.com/jetpack/androidx"),
    WeaveLicense("Coil", "Apache 2.0", "https://coil-kt.github.io/coil/"),
    WeaveLicense("Kotlinx Coroutines", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    WeaveLicense("Material Icons", "Apache 2.0"),
)

/**
 * Recipe: the about screen for Seva, a shopping and UPI app. An app icon, the name and a copyable version, links to
 * the website, privacy policy and terms, five open-source licences (one with no link) and a footer. Copy this file
 * and replace the sample data.
 */
@Composable
internal fun WeaveAboutScreenRecipe(onBack: () -> Unit = {}) {
    val links = remember {
        listOf(
            "Website" to {},
            "Privacy policy" to {},
            "Terms of use" to {},
        )
    }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    WeaveAboutScreen(
        appName = "Seva",
        version = ABOUT_VERSION,
        onBack = onBack,
        icon = {
            WeaveSurface(
                Modifier.size(Weave.size.avatarXl),
                shape = Weave.shapes.control,
                ground = Weave.colors.accentSubtle,
                contentAlignment = Alignment.Center,
            ) {
                WeaveIcon(
                    Weave.icons.sparkles,
                    contentDescription = null,
                    tint = Weave.colors.accent,
                    size = Weave.size.iconXl,
                )
            }
        },
        links = links,
        licenses = aboutLicenses,
        onCopyVersion = {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Version", ABOUT_VERSION)))
            }
        },
        footer = "Made in Chennai, India · © 2026 Seva Labs",
    )
}
