package fixtures.alpha

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/** Every form of a literal alpha: each one must be reported. */
fun graphicsLayerLiteral(progress: Float): Modifier = Modifier.graphicsLayer { alpha = 0.5f }

fun copyLiteral(color: Color): Color = color.copy(alpha = 0.25f)

fun modifierLiteral(): Modifier = Modifier.alpha(0.3f)

fun expression(modifier: Modifier, x: Float): Modifier = Modifier.graphicsLayer { alpha = 1f - 0.4f * x }

fun multiLine(modifier: Modifier): Modifier = modifier.alpha(
    0.4f,
)

// A comment: alpha = 0.5f is not code.
val explains = "alpha = 0.5f is a string"

fun stateDriven(modifier: Modifier, progress: Float): Modifier = Modifier.graphicsLayer { alpha = progress }

fun fullyTransparent(color: Color): Color = color.copy(alpha = 0f)

fun fullyOpaque(modifier: Modifier): Modifier = Modifier.graphicsLayer { alpha = 1f }
