package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Badges and avatars. */
@RunWith(RobolectricTestRunner::class)
class WeaveDisplayTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun badgesAndAvatars() = compose.weaveSnapshot("WeaveBadge", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBadge("Pro")
                WeaveBadge("Beta", tone = WeaveTone.Accent)
                WeaveBadge("Limit", tone = WeaveTone.Warning)
                WeaveBadge("3", solid = true)
                WeaveBadge("New", tone = WeaveTone.Accent, solid = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAvatar("Ada Lovelace")
                WeaveAvatar("Grace Hopper")
            }
        }
    }
}
