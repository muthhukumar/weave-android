package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveStatus
import com.muthukumar.weave.icon
import com.muthukumar.weave.label
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveStatus in a theme: its word, its glyph and its tone always agree. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusTest {
    @get:Rule val compose = createComposeRule()

    private val glyphs = mutableMapOf<WeaveStatus, ImageVector>()

    @Composable
    private fun RecordGlyphs() {
        for (status in WeaveStatus.entries) glyphs[status] = status.icon
    }

    @Test
    fun everyStatusHasATone() {
        assertEquals(WeaveTone.Neutral, WeaveStatus.Idle.tone)
        assertEquals(WeaveTone.Info, WeaveStatus.Pending.tone)
        assertEquals(WeaveTone.Info, WeaveStatus.Running.tone)
        assertEquals(WeaveTone.Success, WeaveStatus.Success.tone)
        assertEquals(WeaveTone.Warning, WeaveStatus.Warning.tone)
        assertEquals(WeaveTone.Danger, WeaveStatus.Failed.tone)
        assertEquals(WeaveTone.Neutral, WeaveStatus.Cancelled.tone)
        assertEquals(WeaveTone.Warning, WeaveStatus.Blocked.tone)
    }

    @Test
    fun everyStatusHasItsOwnWord() {
        assertEquals(WeaveStatus.entries.size, WeaveStatus.entries.map { it.label }.toSet().size)
        assertEquals("Done", WeaveStatus.Success.label)
    }

    /** The glyphs are the theme's roles, and running shows a refresh arrow rather than a moving spinner. */
    @Test
    fun everyStatusHasItsGlyphAndRunningDoesNotSpin() {
        compose.setWeaveContent { RecordGlyphs() }
        compose.waitForIdle()
        assertEquals(WeaveIcons.Default.clock, glyphs[WeaveStatus.Idle])
        assertEquals(WeaveIcons.Default.pending, glyphs[WeaveStatus.Pending])
        assertEquals(WeaveIcons.Default.refresh, glyphs[WeaveStatus.Running])
        assertEquals(WeaveIcons.Default.success, glyphs[WeaveStatus.Success])
        assertEquals(WeaveIcons.Default.alert, glyphs[WeaveStatus.Warning])
        assertEquals(WeaveIcons.Default.error, glyphs[WeaveStatus.Failed])
        assertEquals(WeaveIcons.Default.close, glyphs[WeaveStatus.Cancelled])
        assertEquals(WeaveIcons.Default.lock, glyphs[WeaveStatus.Blocked])
        assertEquals("every status has its own glyph", WeaveStatus.entries.size, glyphs.values.toSet().size)
    }
}
