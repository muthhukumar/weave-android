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

/** The push drawer over a screen. */
@RunWith(RobolectricTestRunner::class)
class WeaveDrawerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun drawer() = compose.weaveSnapshot("WeaveDrawer", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }, modifier = Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content", Modifier) }
        }
    }
}
