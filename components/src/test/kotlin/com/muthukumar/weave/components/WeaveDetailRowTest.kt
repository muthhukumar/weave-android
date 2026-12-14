package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One label and value on its own, outside a group. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun row() = compose.weaveSnapshot("WeaveDetailRow", weaveVariants(TestThemes.all)) {
        WeaveDetailRow("IFSC", "HDFC0000123", mono = true)
    }
}
