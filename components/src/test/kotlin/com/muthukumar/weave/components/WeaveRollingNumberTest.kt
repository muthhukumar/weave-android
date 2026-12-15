package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The rolling number in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveRollingNumberTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rollingNumber() = compose.weaveSnapshot("WeaveRollingNumber", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRollingNumber("1,204")
    }

    /** The roll goes up for more and down for less, also below zero. */
    @Test
    fun theDirectionKnowsTheSign() {
        assertEquals(1204.0, numberOf("1,204"), 0.0)
        assertTrue("a bigger loss is less", numberOf("\u2212\u20b91,400") < numberOf("\u2212\u20b91,200"))
        assertTrue("from a loss to a gain is more", numberOf("\u20b95") > numberOf("-\u20b95"))
        assertEquals("a dash between numbers is no minus", 1014.0, numberOf("10-14"), 0.0)
        assertEquals(0.0, numberOf("\u2013"), 0.0)
    }
}
