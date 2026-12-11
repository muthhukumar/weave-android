package com.muthukumar.weave.testing

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillMode
import com.muthukumar.weave.theme.quill.QuillTheme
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
        var quill: Color? = null
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.Daylight) { ns = Weave.colors.background }
            TideTheme(mode = TideMode.Pool) { tide = Weave.colors.background }
            QuillTheme(mode = QuillMode.Light) { quill = Weave.colors.background }
        }
        compose.waitForIdle()
        assertEquals(NorthstarTheme.Daylight.colors.background, ns)
        assertEquals(TideTheme.Pool.colors.background, tide)
        assertEquals(QuillTheme.Light.colors.background, quill)
    }

    @Test
    fun reduceMotionSnapsMovementAndShortensEffects() {
        var reduced: List<Any>? = null
        var normal: List<Any>? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { reduced = listOf(Weave.motion.snappy<Float>(), Weave.motion.enter<Float>(), Weave.motion.color<Float>()) }
            NorthstarTheme(reduceMotion = false) { normal = listOf(Weave.motion.snappy<Float>(), Weave.motion.enter<Float>(), Weave.motion.color<Float>()) }
        }
        compose.waitForIdle()
        // Spatial springs snap: zero travel.
        assertTrue(reduced!![0] is SnapSpec<*>)
        // Effects become a short fade: never an instant cut.
        for (spec in reduced!!.drop(1)) {
            assertTrue(spec is TweenSpec<*>)
            assertTrue((spec as TweenSpec<*>).durationMillis >= 60)
        }
        // Normally effects are springs that never overshoot.
        assertTrue(normal!!.all { it is SpringSpec<*> })
        for (spec in normal!!.drop(1)) assertEquals(1f, (spec as SpringSpec<*>).dampingRatio)
    }

    @Test
    fun everyThemeDefinesEveryModeCompletely() {
        val defs: List<WeaveThemeDefinition> = listOf(NorthstarTheme.definition, TideTheme.definition, QuillTheme.definition)
        for (d in defs) {
            assertTrue(d.name, d.modes.any { it.isDark } && d.modes.any { !it.isDark })
            for (m in d.modes) assertEquals("${d.name}/${m.key} palette", 8, m.colors.palette.size)
        }
    }

    @Test
    fun everyThemeProvidesEveryIconRole() {
        val seen = mutableMapOf<String, WeaveIcons>()
        compose.setContent {
            NorthstarTheme { seen["northstar"] = Weave.icons }
            TideTheme { seen["tide"] = Weave.icons }
            QuillTheme { seen["quill"] = Weave.icons }
        }
        compose.waitForIdle()
        assertEquals(setOf("northstar", "tide", "quill"), seen.keys)
        val roles = WeaveIcons::class.java.declaredFields.filter { it.type.name.endsWith("ImageVector") }
        assertEquals(36, roles.size)
        for ((theme, icons) in seen) {
            for (f in roles) {
                f.isAccessible = true
                val v = f.get(icons) as androidx.compose.ui.graphics.vector.ImageVector
                assertTrue("$theme ${f.name} has no paths", v.root.size > 0)
            }
        }
    }
}
