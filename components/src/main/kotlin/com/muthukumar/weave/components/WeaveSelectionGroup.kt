package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.muthukumar.weave.WeaveSelection
import com.muthukumar.weave.rememberWeaveSelection

/**
 * One-of-many members that each say only whether they are selected (menu items, chips in a single-choice
 * row) sharing one [WeaveSelection]: the member that says so owns it, and ownership hands over single-owner.
 */
@Stable
internal class SelectionGroup(val owner: MutableState<Any?>, val selection: WeaveSelection<Any>)

@Composable
internal fun rememberSelectionGroup(): SelectionGroup {
    val owner = remember { mutableStateOf<Any?>(null) }
    val selection = rememberWeaveSelection(owner.value)
    return remember(selection) { SelectionGroup(owner, selection) }
}

/** Registers this member (call once per member); returns its key for [color]. */
@Composable
internal fun SelectionGroup.member(selected: Boolean): Any {
    val key = remember { Any() }
    SideEffect {
        if (selected) owner.value = key else if (owner.value == key) owner.value = null
    }
    DisposableEffect(key) { onDispose { if (owner.value == key) owner.value = null } }
    return key
}

/** The member [key]'s colour, [off] → [on] as it owns the selection. Draw it inside `LocalWeaveColorDriven provides true`. */
internal fun SelectionGroup.color(key: Any, on: Color, off: Color): Color = selection.color(key, on, off)
