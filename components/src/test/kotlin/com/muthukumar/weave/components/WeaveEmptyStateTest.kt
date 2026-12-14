package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The empty state in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveEmptyStateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun emptyState() = compose.weaveSnapshot("WeaveEmptyState", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {})
    }
}
