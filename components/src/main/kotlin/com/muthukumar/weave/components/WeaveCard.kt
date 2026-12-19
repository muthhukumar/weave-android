package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A card: content on the surface colour with the theme's container corners, lifted by a border, a
 * shadow or nothing, as the theme's elevation style says. Tappable cards answer with the tonal press wash in the
 * card's shape and scale subtly on the theme's press spring; the travel cap keeps every edge within 3 dp.
 *
 * @param modifier applied to the card.
 * @param onClick makes the card tappable.
 * @param content the card's content; it is padded.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@WeaveChanged("0.3.0", "Tappable cards scale subtly to 0.98 on the bouncy spring with their ripple.")
@WeaveChanged("0.5.0", "Uses the shared tonal press wash and caps press travel at 3 dp.")
@Composable
public fun WeaveCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable BoxScope.() -> Unit = {
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
    }
    val shape = Weave.shapes.container
    val ground = Weave.colors.surface
    if (onClick != null) {
        WeaveSurface(
            WeaveAction.Click(onClick),
            WeaveIndication.TonalRipple,
            modifier,
            shape = shape,
            ground = ground,
            lift = WeaveLift.Raised,
            propagateMinConstraints = true,
            pressScale = 0.98f,
            content = body,
        )
    } else {
        WeaveSurface(modifier, shape = shape, ground = ground, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body)
    }
}

@Preview
@Composable
private fun WeaveCardPreview() {
    WeavePreview { WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Every Sunday") } }
}
