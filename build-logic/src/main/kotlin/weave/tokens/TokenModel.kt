package weave.tokens

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** An sRGB colour with alpha, components 0..1. */
data class Rgba(val r: Double, val g: Double, val b: Double, val a: Double = 1.0) {
    /** `0xAARRGGBB` for Compose's `Color(Long)`. */
    fun argbLiteral(): String {
        fun c(v: Double) = (v.coerceIn(0.0, 1.0) * 255).roundToInt().toString(16).padStart(2, '0').uppercase()
        return "0x${c(a)}${c(r)}${c(g)}${c(b)}"
    }

    fun over(ground: Rgba): Rgba = Rgba(
        r * a + ground.r * (1 - a), g * a + ground.g * (1 - a), b * a + ground.b * (1 - a), 1.0,
    )

    fun mix(toward: Rgba, amount: Double): Rgba = Rgba(
        r + (toward.r - r) * amount, g + (toward.g - g) * amount, b + (toward.b - b) * amount, a + (toward.a - a) * amount,
    )

    fun luminance(): Double {
        fun lin(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    fun hex(): String {
        fun c(v: Double) = (v.coerceIn(0.0, 1.0) * 255).roundToInt().toString(16).padStart(2, '0').uppercase()
        return "#${c(r)}${c(g)}${c(b)}" + if (a < 1.0) " @ ${"%.2f".format(a)}" else ""
    }

    companion object {
        val Black = Rgba(0.0, 0.0, 0.0)
        val White = Rgba(1.0, 1.0, 1.0)

        fun contrast(x: Rgba, y: Rgba): Double {
            val l1 = x.luminance()
            val l2 = y.luminance()
            return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        }

        /** "#RRGGBB", or "#RRGGBB" with a separate alpha. Returns null when the text is not a colour. */
        fun parse(hex: String, alpha: Double = 1.0): Rgba? {
            val m = Regex("^#([0-9a-fA-F]{6})$").matchEntire(hex.trim()) ?: return null
            val v = m.groupValues[1].toLong(16)
            return Rgba(((v shr 16) and 0xFF) / 255.0, ((v shr 8) and 0xFF) / 255.0, (v and 0xFF) / 255.0, alpha)
        }
    }
}

data class Mode(val key: String, val dark: Boolean)

data class FontDef(val key: String, val resource: String?, val system: String?, val variable: Boolean, val weights: List<Int>, val italicResource: String?)

data class TypeStyle(
    val font: String,
    val size: Double,
    val lineHeight: Double,
    val weight: Int,
    val tracking: Double,
    val italic: Boolean,
    val tabular: Boolean,
)

data class Easing(val x1: Double, val y1: Double, val x2: Double, val y2: Double)
data class SpringDef(val damping: Double, val stiffness: Double)

data class MotionDef(
    val durations: Map<String, Int>,
    val easings: Map<String, Easing>,
    val springs: Map<String, SpringDef>,
    val pressScale: Double,
)

/** A fully validated theme: every optional role resolved, every mode complete. */
data class ThemeModel(
    val name: String,
    val displayName: String,
    val modes: List<Mode>,
    val defaultDark: String,
    val defaultLight: String,
    val fonts: List<FontDef>,
    /** role -> mode -> colour, for every role in [TokenSpec.allColors]. */
    val colors: Map<String, Map<String, Rgba>>,
    /** 8 entries, each mode -> colour. */
    val palette: List<Map<String, Rgba>>,
    val type: Map<String, TypeStyle>,
    /** role -> dp, or -1 for fully rounded ("full"). */
    val shapes: Map<String, Double>,
    val space: Map<String, Double>,
    val size: Map<String, Double>,
    val motion: MotionDef,
    val elevation: String,
    /** "default" or "custom" ([TokenSpec.iconSets]). */
    val icons: String,
    /** extra colour name -> mode -> colour. */
    val extraColors: Map<String, Map<String, Rgba>>,
    /** "upper" or "sentence" ([TokenSpec.headerCases]). */
    val headerCase: String = "upper",
    /** Nav bar shows labels under icons. */
    val navLabels: Boolean = true,
)

class TokenException(val errors: List<String>) : RuntimeException(errors.joinToString("\n"))
