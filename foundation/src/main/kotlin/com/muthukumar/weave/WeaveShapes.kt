package com.muthukumar.weave

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape

/** Corner shapes by role. A theme decides how round each role is (one theme is square, Northstar rounded). */
@Immutable
public data class WeaveShapes(
    /** Buttons, fields, small controls. */
    val control: CornerBasedShape,
    /** Cards, tiles, grouped lists. */
    val container: CornerBasedShape,
    /** Top corners of bottom sheets. */
    val sheet: CornerBasedShape,
    /** Dialogs. */
    val dialog: CornerBasedShape,
    /** Chips, pills, badges. */
    val pill: CornerBasedShape,
    /** Selection indicators (tab underline/pill, segmented thumb). */
    val indicator: CornerBasedShape,
    /** Buttons. Defaults to [control]. */
    val button: CornerBasedShape = control,
    /** A true circle, in every theme: avatars, status dots, radios, page dots, timeline nodes. Not a control — those use [pill] or [control]. */
    val round: Shape = CircleShape,
)
