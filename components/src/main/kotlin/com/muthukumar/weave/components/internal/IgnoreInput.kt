package com.muthukumar.weave.components.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** While [ignored], takes every touch before anything inside sees it. Asked at each touch, not at each composition. */
internal fun Modifier.ignoreInputWhen(key: Any, ignored: () -> Boolean): Modifier = pointerInput(key) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).let { e -> if (ignored()) e.changes.forEach { it.consume() } }
    }
}
