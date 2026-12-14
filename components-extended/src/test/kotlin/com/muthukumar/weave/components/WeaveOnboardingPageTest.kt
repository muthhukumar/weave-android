package com.muthukumar.weave.components

import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The onboarding page inside the theme reveal. */
@RunWith(RobolectricTestRunner::class)
class WeaveOnboardingPageTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun patterns() = compose.weaveSnapshot("WeaveOnboardingPage", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveThemeReveal(rememberWeaveThemeRevealState(), Modifier.height(Weave.space.space18 * 5)) {
            WeaveOnboardingPage(
                "Plan your day",
                actionText = "Get started",
                onAction = {},
                bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance"), WeaveBullet(Weave.icons.clock, "Reminders that fit")),
                secondaryText = "Not now",
            )
        }
    }
}
