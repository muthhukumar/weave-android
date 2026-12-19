package com.muthukumar.weave.components

import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowWindowManagerImpl
import kotlin.math.abs
import kotlin.math.roundToInt

/** The menu card lines up with the real trigger's visible edge: a button's ground or a flat icon button's circle. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuAlignmentTest {
    @get:Rule val compose = createComposeRule()

    private data class PxRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

    private fun popupWindowOffset(): IntOffset {
        val wm = RuntimeEnvironment.getApplication().getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val popup = (shadowOf(wm) as ShadowWindowManagerImpl).views.last { it.javaClass.simpleName == "PopupLayout" }
        val params = popup.layoutParams as WindowManager.LayoutParams
        return IntOffset(params.x, params.y)
    }

    /** The painted card's screen rectangle in pixels: pixels with any opacity inside the popup window. */
    private fun cardRect(): PxRect {
        val map: PixelMap = compose.onNode(isPopup()).captureToImage().toPixelMap()
        val outside = map[0, 0]
        var minX = map.width; var minY = map.height; var maxX = -1; var maxY = -1
        for (y in 0 until map.height) for (x in 0 until map.width) {
            val p = map[x, y]
            val changed = abs(p.red - outside.red) + abs(p.green - outside.green) + abs(p.blue - outside.blue) + abs(p.alpha - outside.alpha)
            if (changed > 0.03f) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertTrue("the popup painted a card", maxX >= minX && maxY >= minY)
        val offset = popupWindowOffset()
        return PxRect(offset.x + minX.toFloat(), offset.y + minY.toFloat(), offset.x + maxX + 1f, offset.y + maxY + 1f)
    }

    /** The real painted pixels of [tag]'s trigger that differ from the page ground, in screen pixels. */
    private fun visibleTriggerPixels(tag: String, page: PixelMap, pageBounds: androidx.compose.ui.unit.DpRect, density: Float): PxRect {
        val bounds = compose.onNodeWithTag(tag).getBoundsInRoot()
        val left = ((bounds.left.value - pageBounds.left.value) * density).roundToInt().coerceIn(0, page.width)
        val top = ((bounds.top.value - pageBounds.top.value) * density).roundToInt().coerceIn(0, page.height)
        val right = ((bounds.right.value - pageBounds.left.value) * density).roundToInt().coerceIn(0, page.width)
        val bottom = ((bounds.bottom.value - pageBounds.top.value) * density).roundToInt().coerceIn(0, page.height)
        val ground = page[0, 0]
        var minX = right; var minY = bottom; var maxX = left - 1; var maxY = top - 1
        for (y in top until bottom) for (x in left until right) {
            val p = page[x, y]
            val changed = abs(p.red - ground.red) + abs(p.green - ground.green) + abs(p.blue - ground.blue) + abs(p.alpha - ground.alpha)
            if (changed > 0.06f) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertTrue("the trigger painted its ground", maxX >= minX && maxY >= minY)
        return PxRect(
            pageBounds.left.value * density + minX,
            pageBounds.top.value * density + minY,
            pageBounds.left.value * density + maxX + 1f,
            pageBounds.top.value * density + maxY + 1f,
        )
    }

    @Test
    fun aRealButtonGroundLinesUpWithCardBelow() {
        var inset = Dp.Hairline
        var gap = Dp.Hairline
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                inset = (Weave.size.touchMin - Weave.size.controlMd) / 2
                gap = Weave.space.space1
                Box(Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4).testTag("page")) {
                    Box {
                        WeaveButton("Open", {}, Modifier.testTag("trigger"))
                        WeaveMenu(
                            expanded = true,
                            onDismiss = {},
                            anchorInset = PaddingValues(vertical = inset),
                        ) { WeaveMenuItem("Rename", {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("trigger").fetchSemanticsNode().layoutInfo.density.density
        val pageNode = compose.onNodeWithTag("page")
        val page = pageNode.captureToImage().toPixelMap()
        val pageBounds = pageNode.getBoundsInRoot()
        val triggerPx = (compose.onNodeWithTag("trigger").fetchSemanticsNode().size.height).toFloat()
        val ground = visibleTriggerPixels("trigger", page, pageBounds, density)
        assertEquals("a real medium button's ground is 44dp high inside its 48dp target", 44f * density, ground.bottom - ground.top, 2f)
        assertEquals("painted target is the touch target", 48f * density, triggerPx, 1f)
        val card = cardRect()
        assertEquals("the card's top is space1 below the button's visible ground", gap.value * density, card.top - ground.bottom, 2.5f)
        assertEquals("the card's start edge lines up with the ground's start edge", ground.left, card.left, 2.5f)
    }

    @Test
    fun aRealButtonGroundLinesUpWithCardAboveAtTheEnd() {
        var inset = Dp.Hairline
        var gap = Dp.Hairline
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                inset = (Weave.size.touchMin - Weave.size.controlMd) / 2
                gap = Weave.space.space1
                Box(Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4).testTag("page")) {
                    Box(Modifier.align(Alignment.BottomEnd)) {
                        WeaveButton("Open", {}, Modifier.testTag("trigger"))
                        WeaveMenu(
                            expanded = true,
                            onDismiss = {},
                            alignment = Alignment.End,
                            anchorInset = PaddingValues(vertical = inset),
                        ) { WeaveMenuItem("Rename", {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("trigger").fetchSemanticsNode().layoutInfo.density.density
        val pageNode = compose.onNodeWithTag("page")
        val page = pageNode.captureToImage().toPixelMap()
        val pageBounds = pageNode.getBoundsInRoot()
        val ground = visibleTriggerPixels("trigger", page, pageBounds, density)
        val card = cardRect()
        assertEquals("above, the card's bottom is space1 from the ground's top", gap.value * density, ground.top - card.bottom, 2.5f)
        assertEquals("at the end, the card's end edge lines up with the ground's end edge", ground.right, card.right, 2.5f)
    }

    @Test
    fun aRealFlatIconButtonCircleLinesUpInRightToLeft() {
        var inset = Dp.Hairline
        var gap = Dp.Hairline
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                inset = (Weave.size.touchMin - Weave.size.controlMd) / 2
                gap = Weave.space.space1
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4).testTag("page")) {
                        Box {
                            WeaveIconButton(Weave.icons.more, "More", {}, Modifier.testTag("trigger"))
                            WeaveMenu(
                                expanded = true,
                                onDismiss = {},
                                anchorInset = PaddingValues(inset),
                            ) { WeaveMenuItem("Rename", {}) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("trigger").fetchSemanticsNode().layoutInfo.density.density
        val bounds = compose.onNodeWithTag("trigger").getBoundsInRoot()
        val touchPx = bounds.width.value * density
        assertEquals("the flat icon button's touch target is 48dp", 48f * density, touchPx, 1f)
        // The flat icon button's visible circle is its 44dp control circle inside the 48dp target.
        val circle = PxRect(
            (bounds.left.value + inset.value) * density,
            (bounds.top.value + inset.value) * density,
            (bounds.right.value - inset.value) * density,
            (bounds.bottom.value - inset.value) * density,
        )
        val card = cardRect()
        assertEquals("the card starts space1 below the circle", gap.value * density, card.top - circle.bottom, 2.5f)
        assertEquals("in RTL start, the card's right edge lines up with the circle's right edge", circle.right, card.right, 2.5f)
    }
}
