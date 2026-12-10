package com.muthukumar.weave.testing

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.parcel.ParcelMode
import com.muthukumar.weave.theme.parcel.ParcelTheme
import com.muthukumar.weave.theme.tide.TideMode
import com.muthukumar.weave.theme.tide.TideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeRuntimeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun readingWeaveOutsideAThemeFailsWithTheFix() {
        val error = runCatching {
            compose.setContent { Weave.colors }
            compose.waitForIdle()
        }.exceptionOrNull()
        val message = generateSequence(error) { it.cause }.mapNotNull { it.message }.joinToString(" | ")
        assertTrue(message, message.contains("Wrap the UI in your app's theme"))
    }

    @Test
    fun eachThemeAppliesItsChosenMode() {
        var ns: Color? = null
        var tide: Color? = null
        var parcel: Color? = null
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.Daylight) { ns = Weave.colors.background }
            TideTheme(mode = TideMode.Pool) { tide = Weave.colors.background }
            ParcelTheme(mode = ParcelMode.Paper) { parcel = Weave.colors.background }
        }
        compose.waitForIdle()
        assertEquals(NorthstarTheme.Daylight.colors.background, ns)
        assertEquals(TideTheme.Pool.colors.background, tide)
        assertEquals(ParcelTheme.Paper.colors.background, parcel)
    }

    @Test
    fun reduceMotionSnapsMovementButKeepsDrag() {
        var reduced: Pair<Any, Any>? = null
        var normal: Any? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { reduced = Weave.motion.enter<Float>() to Weave.motion.drag<Float>() }
            NorthstarTheme(reduceMotion = false) { normal = Weave.motion.snappy<Float>() }
        }
        compose.waitForIdle()
        assertTrue(reduced!!.first is SnapSpec<*>)
        assertTrue(reduced!!.second is SpringSpec<*>)
        assertTrue(normal is SpringSpec<*>)
    }

    @Test
    fun everyThemeDefinesEveryModeCompletely() {
        val defs: List<WeaveThemeDefinition> = listOf(NorthstarTheme.definition, TideTheme.definition, ParcelTheme.definition)
        for (d in defs) {
            assertTrue(d.name, d.modes.any { it.isDark } && d.modes.any { !it.isDark })
            for (m in d.modes) assertEquals("${d.name}/${m.key} palette", 8, m.colors.palette.size)
        }
    }
}
