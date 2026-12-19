package com.muthukumar.weave

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** Layer 0: WeaveSurface's border, colour, content and press contract. */
@RunWith(RobolectricTestRunner::class)
class WeaveSurfaceTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition
    private val light = theme.defaultLight

    @Composable
    private fun Themed(reduce: Boolean = false, content: @Composable () -> Unit) =
        WeaveTheme(theme, mode = light, reduceMotion = reduce, content = content)

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    @Test
    fun aThemeSwitchWithoutColorAnimationShowsTheNewGroundInTheNextFrame() {
        var dark by mutableStateOf(false)
        compose.setContent {
            WeaveTheme(theme, mode = if (dark) theme.defaultDark else light, animateColors = false) {
                // A surface (it animates its own ground) under the theme: it must jump with the switch, not ease.
                WeaveSurface(Modifier.size(24.dp).testTag("ground"), ground = Weave.colors.surface) {}
            }
        }
        compose.mainClock.autoAdvance = false
        dark = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val px = pixels("ground")[12, 12]
        val want = theme.defaultDark.colors.surface
        assertTrue("ground $px, wanted $want", abs(px.red - want.red) < 0.02f && abs(px.green - want.green) < 0.02f && abs(px.blue - want.blue) < 0.02f)
    }

    @Test
    fun explicitBorderReplacesTheRestingBorder() {
        val c = light.colors
        var explicit by mutableStateOf(false)
        compose.setContent {
            Themed {
                WeaveSurface(
                    Modifier.size(120.dp).testTag("s"), ground = c.surface, lift = WeaveLift.Raised,
                    border = if (explicit) c.accent else Color.Unspecified, borderWidth = 2.dp,
                ) {}
            }
        }
        compose.waitForIdle()
        // Template elevation is Borders: at rest the card has a hairline in `border`.
        assertClose("resting edge", c.border, pixels("s")[0, 60])
        explicit = true
        compose.waitForIdle()
        val p = pixels("s")
        assertClose("explicit edge", c.accent, p[0, 60])
        assertClose("inside the explicit border", c.surface, p[3, 60])
        val stray = (0 until p.width).sumOf { x -> (0 until p.height).count { y -> close(c.border, p[x, y]) } }
        assertEquals("pixels still in the resting border colour", 0, stray)
    }

    /** What picking a row up looks like, in each of the three ways a theme separates a surface. */
    @Test
    fun draggingOnABordersThemeDrawsAStrongHairline() {
        val t = theme.copy(style = theme.style.copy(elevation = WeaveElevation.Borders))
        val c = t.defaultLight.colors
        compose.setContent {
            WeaveTheme(t, mode = t.defaultLight, reduceMotion = true) {
                WeaveSurface(Modifier.size(120.dp).testTag("s"), ground = c.surface, lift = WeaveLift.Dragging) {}
            }
        }
        compose.waitForIdle()
        assertClose("dragged edge", c.borderStrong, pixels("s")[0, 60])
        assertClose("inside the dragged edge", c.surface, pixels("s")[3, 60])
    }

    @Test
    fun draggingOnATonalThemeRaisesTheGroundAndAddsAHairline() {
        val t = theme.copy(style = theme.style.copy(elevation = WeaveElevation.Tonal))
        val c = t.defaultLight.colors
        compose.setContent {
            WeaveTheme(t, mode = t.defaultLight, reduceMotion = true) {
                WeaveSurface(Modifier.size(120.dp).testTag("s"), lift = WeaveLift.Dragging) {}
            }
        }
        compose.waitForIdle()
        assertClose("dragged edge", c.border, pixels("s")[0, 60])
        assertClose("the ground is not raised", c.surfaceOverlay, pixels("s")[3, 60])
    }

    /** A row in a group has the plain `surface` ground: picked up, it steps up to the raised tier (dark, where they differ). */
    @Test
    fun draggingOnATonalThemeRaisesAPlainSurfaceGround() {
        val t = theme.copy(style = theme.style.copy(elevation = WeaveElevation.Tonal))
        val c = t.defaultDark.colors
        compose.setContent {
            WeaveTheme(t, mode = t.defaultDark, reduceMotion = true) {
                WeaveSurface(Modifier.size(120.dp).testTag("s"), ground = c.surface, lift = WeaveLift.Dragging) {}
            }
        }
        compose.waitForIdle()
        assertClose("a dragged surface row", c.surfaceOverlay, pixels("s")[60, 60])
    }

    @Test
    fun draggingOnATonalThemeKeepsAGroundThatIsNotPlain() {
        val t = theme.copy(style = theme.style.copy(elevation = WeaveElevation.Tonal))
        val c = t.defaultDark.colors
        compose.setContent {
            WeaveTheme(t, mode = t.defaultDark, reduceMotion = true) {
                WeaveSurface(Modifier.size(120.dp).testTag("a"), ground = c.accentSubtle, lift = WeaveLift.Dragging) {}
            }
        }
        compose.waitForIdle()
        assertClose("a ground of its own", c.accentSubtle, pixels("a")[60, 60])
    }

    @Test
    fun draggingOnAShadowsThemeDrawsNoLine() {
        val t = theme.copy(style = theme.style.copy(elevation = WeaveElevation.Shadows))
        val c = t.defaultLight.colors
        compose.setContent {
            WeaveTheme(t, mode = t.defaultLight, reduceMotion = true) {
                WeaveSurface(Modifier.size(120.dp).testTag("s"), ground = c.surface, lift = WeaveLift.Dragging) {}
            }
        }
        compose.waitForIdle()
        assertClose("a line under shadows", c.surface, pixels("s")[0, 60])
    }

    @Test
    fun transparentEndsFadeAlphaOnlyNeverThroughBlack() {
        val target = light.colors.accent
        var on by mutableStateOf(false)
        val seen = mutableListOf<Color>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed {
                val color by animateWeaveColor(if (on) target else Color.Transparent)
                seen += color
            }
        }
        compose.mainClock.advanceTimeByFrame()
        for (round in 0 until 2) {
            on = !on
            Snapshot.sendApplyNotifications()
            repeat(60) { compose.mainClock.advanceTimeByFrame() }
        }
        val visible = seen.filter { it.alpha > 0.02f }
        assertTrue("the colour never became visible", visible.isNotEmpty())
        visible.forEach { assertTrue("passed through $it (target $target)", sameRgb(it, target)) }
        assertTrue("never reached full colour", visible.any { it.alpha > 0.98f })
    }

    @Test
    fun drivenColoursFollowTheTargetExactly() {
        var on by mutableStateOf(false)
        val seen = mutableListOf<Color>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalWeaveColorDriven provides true) {
                    val color by animateWeaveColor(if (on) light.colors.accent else light.colors.text)
                    seen += color
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        on = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(light.colors.accent, seen.last())
    }

    @Test
    fun noFlashOnFirstComposition() {
        val seen = mutableListOf<Color>()
        compose.mainClock.autoAdvance = false
        compose.setContent { Themed { val c by animateWeaveColor(light.colors.accent); seen += c } }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("first frames: $seen", seen.all { it == light.colors.accent })
    }

    @Test
    fun intrinsicSizeIsTheContents() {
        var surfaceWidth = 0
        var contentWidth = 0
        compose.setContent {
            Themed {
                androidx.compose.foundation.layout.Column(Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max)) {
                    WeaveSurface(Modifier.fillMaxWidth().onSizeChanged { surfaceWidth = it.width }, ground = light.colors.surface) {
                        Box(Modifier.size(73.dp).onSizeChanged { contentWidth = it.width })
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(contentWidth, surfaceWidth)
        assertEquals(73, contentWidth)
    }

    @Test
    fun contentInheritsTheSurfaceInkAndStyle() {
        val c = light.colors
        var root = Color.Unspecified
        var inside = Color.Unspecified
        var style: TextStyle? = null
        compose.setContent {
            Themed {
                root = Weave.contentColor
                WeaveSurface(contentColor = c.onAccent, ground = c.accent, textStyle = Weave.type.title) {
                    inside = Weave.contentColor
                    style = Weave.textStyle
                }
            }
        }
        compose.waitForIdle()
        assertEquals(c.text, root)
        assertEquals(c.onAccent, inside)
        assertEquals(theme.type.title, style)
    }

    /** PressScale shrinks the whole control, its content included, like a physical button. */
    @Test
    fun pressScaleShrinksTheGroundAndItsContentTogether() {
        val c = light.colors
        compose.setContent {
            Themed {
                WeaveSurface(
                    WeaveAction.Click({}), WeaveIndication.PressScale, Modifier.size(200.dp).testTag("s"),
                    ground = c.accent, contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(40.dp).testTag("content")) { WeaveSurface(Modifier.size(40.dp), ground = c.success) {} } }
            }
        }
        compose.waitForIdle()
        val rest = pixels("s")
        val restContent = rest.count(c.success)
        val restBox = rest.boundsOf(c.success) ?: error("no content at rest")
        assertClose("ground edge at rest", c.accent, rest[0, 100])

        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("s").performTouchInput { down(Offset(100f, 100f)) }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val pressed = pixels("s")
        assertTrue("ground edge still painted while pressed: ${pressed[0, 100]}", !close(c.accent, pressed[0, 100]))
        val pressedBox = pressed.boundsOf(c.success) ?: error("content vanished while pressed")
        assertTrue("content width did not shrink: $restBox -> $pressedBox", pressedBox.width < restBox.width)
        assertTrue("content height did not shrink: $restBox -> $pressedBox", pressedBox.height < restBox.height)
        assertTrue("content pixels did not shrink", pressed.count(c.success) < restContent)
        compose.onNodeWithTag("s").performTouchInput { up() }
    }

    /** NoRipple with a press scale still scales, and draws no wash at all. */
    @Test
    fun noRippleWithPressScaleScalesWithoutAWash() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed {
                visuals = rememberPressVisuals(remember { WeaveInteraction(source, WeaveIndication.NoRipple, pressScale = 0.9f) })
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("it did not scale: ${visuals.scale.value}", visuals.scale.value < 0.95f)
        assertEquals("a NoRipple press drew a wash", 0f, visuals.alpha.value)
        runBlocking { source.emit(PressInteraction.Release(press)) }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1f, visuals.scale.value, 0.01f)
    }

    /** TonalRipple with a press scale both washes and shrinks the surface. */
    @Test
    fun tonalRippleWithPressScaleScalesAndWashes() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed {
                visuals = rememberPressVisuals(remember { WeaveInteraction(source, WeaveIndication.TonalRipple, pressScale = 0.94f) })
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("it did not scale: ${visuals.scale.value}", visuals.scale.value < 0.98f)
        assertTrue("no wash was drawn", visuals.alpha.value > 0f)
        runBlocking { source.emit(PressInteraction.Release(press)) }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0f, visuals.alpha.value, 0.001f)
        assertEquals(1f, visuals.scale.value, 0.01f)
    }

    /** NoRipple without an override stays completely still: nothing to remember or collect. */
    @Test
    fun noRippleWithoutAPressScaleDrawsNothing() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed { visuals = rememberPressVisuals(WeaveInteraction(source, WeaveIndication.NoRipple)) }
        }
        compose.mainClock.advanceTimeByFrame()
        runBlocking { source.emit(PressInteraction.Press(Offset.Zero)) }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1f, visuals.scale.value)
        assertEquals(0f, visuals.alpha.value)
    }

    @Test
    fun reduceMotionDisablesScaleAndKeepsTheShortWash() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed(reduce = true) { visuals = rememberPressVisuals(remember { WeaveInteraction(source, WeaveIndication.PressScale) }) }
        }
        compose.mainClock.advanceTimeByFrame()
        runBlocking { source.emit(PressInteraction.Press(Offset.Zero)) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("scaled under reduce motion", 1f, visuals.scale.value)
        }
        assertTrue("wash not shown", visuals.alpha.value > 0f)
    }

    /** A tap that changes the theme gives the pressed row a new motion while its wash fades: the wash still goes. */
    @Test
    fun aCancelledPressNeverRisesToThePeak() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed { visuals = rememberPressVisuals(remember { WeaveInteraction(source, WeaveIndication.TonalRipple) }) }
        }
        compose.mainClock.advanceTimeByFrame()
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val before = visuals.alpha.value
        assertTrue("the wash should have started rising", before > 0f)
        runBlocking { source.emit(PressInteraction.Cancel(press)) }
        var previous = before
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            val now = visuals.alpha.value
            assertTrue("a cancelled press rose after cancel: $previous -> $now", now <= previous + 0.0005f)
            assertTrue("a cancelled press reached the peak: $now", now < Weave.opacity.pressed - 0.002f)
            previous = now
        }
    }

    @Test
    fun theWashFadesWhenTheThemeChangesUnderThePress() {
        val source = MutableInteractionSource()
        lateinit var visuals: PressVisuals
        var reduce by mutableStateOf(false)
        compose.setContent {
            Themed(reduce) { visuals = rememberPressVisuals(WeaveInteraction(source, WeaveIndication.PressScale)) }
        }
        compose.mainClock.autoAdvance = false
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        runBlocking { source.emit(PressInteraction.Release(press)) }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("no wash to begin with", visuals.alpha.value > 0f)
        reduce = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2000)
        assertEquals("the wash is stuck", 0f, visuals.alpha.value)
    }

    /** The wash fills the surface's own rounded outline: a corner pixel of the bounds never changes; a quick tap still shows it. */
    @Test
    fun washStaysInsideTheRoundedShapeAndAQuickTapStillShowsIt() {
        val c = light.colors
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        compose.setContent {
            Themed {
                Box(Modifier.size(120.dp).background(c.background).testTag("frame")) {
                    WeaveSurface(
                        WeaveAction.Click({}), WeaveIndication.TonalRipple,
                        Modifier.size(120.dp).testTag("s"),
                        shape = shape, ground = c.surface, contentColor = c.text,
                    ) {}
                }
            }
        }
        compose.waitForIdle()
        fun frame() = pixels("frame")
        val before = frame()
        assertClose("corner at rest is the page", c.background, before[0, 0])
        val centerBefore = before[60, 60]
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("s").performTouchInput { down(center) }
        repeat(14) { compose.mainClock.advanceTimeByFrame() }
        val held = frame()
        assertClose("the wash paints inside the corner", c.background, held[0, 0])
        assertTrue("the wash is visible at the center", !close(centerBefore, held[60, 60]))
        compose.onNodeWithTag("s").performTouchInput { up() }
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        // A tap that lifts before the wash has reached its peak still reaches the peak first, then fades.
        compose.onNodeWithTag("s").performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("s").performTouchInput { up() }
        var shown = false
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val now = frame()
            if (!close(centerBefore, now[60, 60])) shown = true
        }
        assertTrue("a quick tap never showed the wash", shown)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertClose("the wash faded out", centerBefore, frame()[60, 60])
    }

    /** Under reduce motion a press does not scale the surface: its edge stays exactly where it was. */
    @Test
    fun reduceMotionLeavesThePressedEdgeStill() {
        val c = light.colors
        compose.setContent {
            Themed(reduce = true) {
                Box(Modifier.size(120.dp).background(c.background).testTag("frame")) {
                    WeaveSurface(
                        WeaveAction.Click({}), WeaveIndication.PressScale,
                        Modifier.size(200.dp, 120.dp).testTag("s"),
                        shape = RectangleShape, ground = c.surface, contentColor = c.text,
                    ) {}
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("frame")
        assertClose("the edge at rest", c.surface, before[0, 60])
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("s").performTouchInput { down(center) }
        var moved = false
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val now = pixels("frame")
            if (close(c.background, now[0, 60]) || close(c.background, now[1, 60])) moved = true
        }
        compose.onNodeWithTag("s").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        assertTrue("under reduce motion the pressed surface moved its edge", !moved)
    }

    /** The travel cap: a wide switch does not shrink an edge further than 3 dp. */
    @Test
    fun aPressNeverMovesAnEdgeMoreThanThreeDp() {
        val c = light.colors
        compose.setContent {
            Themed {
                Box(Modifier.size(360.dp, 120.dp).background(c.background).testTag("frame")) {
                    WeaveSurface(
                        WeaveAction.Click({}), WeaveIndication.PressScale,
                        Modifier.size(360.dp, 120.dp).testTag("s"),
                        shape = RectangleShape, ground = c.surface, contentColor = c.text,
                    ) {}
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("frame")
        assertClose("the edge at rest", c.surface, before[0, 60])
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("s").performTouchInput { down(center) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressed = pixels("frame")
        var edge = -1
        for (x in 0 until pressed.width) if (!close(c.background, pressed[x, 60])) { edge = x; break }
        assertTrue("the pressed edge vanished", edge >= 0)
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        val movedDp = edge / density
        assertTrue("the edge moved $movedDp dp, more than 3 dp", movedDp <= 3.05f)
        assertTrue("the press did not shrink the edge at all ($movedDp dp)", movedDp >= 2.5f)
        compose.onNodeWithTag("s").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
    }

    private fun PixelMap.count(color: Color): Int = (0 until width).sumOf { x -> (0 until height).count { y -> close(color, this[x, y]) } }

    private data class Box(val width: Int, val height: Int)

    private fun PixelMap.boundsOf(color: Color): Box? {
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = -1
        var maxY = -1
        for (x in 0 until width) for (y in 0 until height) if (close(color, this[x, y])) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
        return if (maxX < 0) null else Box(maxX - minX + 1, maxY - minY + 1)
    }

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= TOL && abs(a.green - b.green) <= TOL && abs(a.blue - b.blue) <= TOL

    private fun sameRgb(a: Color, b: Color): Boolean = close(a, b)

    private fun assertClose(what: String, expected: Color, actual: Color) = assertTrue("$what: $actual, expected $expected", close(expected, actual))


    private companion object {
        const val TOL = 2.5f / 255f
    }
}
