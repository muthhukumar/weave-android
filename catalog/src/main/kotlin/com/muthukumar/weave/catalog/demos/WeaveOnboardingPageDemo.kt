package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveOnboardingPage]. */
@Composable
internal fun WeaveOnboardingPageDemo() {
    WeaveOnboardingPage("Plan your day", "Get started", {}, Modifier.height(Weave.space.space18 * 6), bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance")))
}
