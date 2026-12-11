package com.muthukumar.weave

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0: group items know their position, conditional items included, and draw square inside a group. */
@RunWith(RobolectricTestRunner::class)
class WeaveGroupLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun positionsFollowTheDeclaredItems() {
        var showFirst by mutableStateOf(true)
        var showLast by mutableStateOf(true)
        val seen = mutableMapOf<String, WeaveGroupPosition?>()
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = true) {
                WeaveGroupLayout(separator = WeaveGroupSeparator.Divider) {
                    if (showFirst) item("a") { seen["a"] = LocalGroupPosition.current }
                    item("b") { seen["b"] = LocalGroupPosition.current }
                    item("c") { seen["c"] = LocalGroupPosition.current }
                    if (showLast) item("d") { seen["d"] = LocalGroupPosition.current }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(mapOf("a" to WeaveGroupPosition.Top, "b" to WeaveGroupPosition.Middle, "c" to WeaveGroupPosition.Middle, "d" to WeaveGroupPosition.Bottom), seen)

        showFirst = false
        showLast = false
        seen.clear()
        compose.waitForIdle()
        assertEquals(WeaveGroupPosition.Top, seen["b"])
        assertEquals(WeaveGroupPosition.Bottom, seen["c"])

        showLast = true
        seen.clear()
        compose.waitForIdle()
        assertEquals(WeaveGroupPosition.Middle, seen["c"])
        assertEquals(WeaveGroupPosition.Bottom, seen["d"])
    }

    @Test
    fun singleItemAndItemShape() {
        var single: WeaveGroupPosition? = null
        lateinit var inside: Shape
        lateinit var outside: Shape
        lateinit var control: Shape
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = true) {
                control = Weave.shapes.control
                outside = weaveItemShape()
                WeaveGroupLayout { item { single = LocalGroupPosition.current; inside = weaveItemShape() } }
            }
        }
        compose.waitForIdle()
        assertEquals(WeaveGroupPosition.Single, single)
        assertEquals(RectangleShape, inside)
        assertEquals(control, outside)
    }
}
