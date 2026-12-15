package weave.tokens

import groovy.json.JsonSlurper
import java.io.File

/** A path as text with `/` separators on every OS: a [File] path uses `\` on Windows. */
internal val String.invariantSeparatorsPath: String get() = replace('\\', '/')

/**
 * Reads and validates `tokens/<theme>.tokens.json`. Collects every problem instead of stopping at the
 * first, and phrases each one as "where: what is wrong. Fix: what to do".
 */
class TokenParser(source: String) {
    /** [source] with `/` separators, so messages and the file-name check read the same on Windows. */
    private val sourcePath: String = source.invariantSeparatorsPath

    private val errors = mutableListOf<String>()

    private fun err(path: String, message: String, fix: String) {
        errors += "$sourcePath › $path: $message\n    Fix: $fix"
    }

    fun parse(text: String): ThemeModel {
        val root = runCatching { JsonSlurper().parseText(text) }.getOrElse {
            throw TokenException(listOf("$sourcePath: not valid JSON (${it.message}).\n    Fix: correct the JSON syntax."))
        } as? Map<*, *> ?: throw TokenException(listOf("$sourcePath: the top level must be a JSON object."))

        unknownKeys("(top level)", root, TokenSpec.topLevelKeys)

        val name = str(root, "name", "(top level)") ?: "invalid"
        if (!Regex("^[a-z][a-z0-9]*$").matches(name)) {
            err("name", "\"$name\" must be lower-case letters and digits, starting with a letter", "use the app name, e.g. \"northstar\"")
        }
        if (sourcePath.substringAfterLast('/').removeSuffix(".tokens.json") != name && sourcePath.endsWith(".tokens.json")) {
            err("name", "\"$name\" does not match the file name", "name the file tokens/$name.tokens.json")
        }
        val displayName = str(root, "displayName", "(top level)") ?: name

        val modes = parseModes(root)
        val modeKeys = modes.map { it.key }
        val (defDark, defLight) = parseDefaults(root, modes)
        val fonts = parseFonts(root)
        val colors = parseColors(root, modeKeys)
        val palette = parsePalette(root, modeKeys)
        val type = parseType(root, fonts.map { it.key })
        val shapes = parseDpMap(root, "shape", TokenSpec.requiredShapeRoles, allowFull = true, optional = TokenSpec.derivedShapeRoles.map { it.first })
        for ((role, from) in TokenSpec.derivedShapeRoles) if (role !in shapes) shapes[role] = shapes[from] ?: 0.0
        val space = parseDpMap(root, "space", TokenSpec.spaceRoles, allowFull = false)
        val size = parseDpMap(root, "size", TokenSpec.sizeRoles, allowFull = false)
        size["touchMin"]?.let { touch ->
            if (touch < 48) err("size.touchMin", "$touch dp is below the 48dp touch target minimum", "set touchMin to 48 or more")
            for (row in listOf("rowCompact", "rowComfortable")) {
                size[row]?.let { if (it < touch) err("size.$row", "$it dp is smaller than touchMin ($touch dp); rows are tappable", "set $row to at least $touch") }
            }
        }
        val motion = parseMotion(root)
        val style = parseStyle(root)
        val extras = parseExtras(root, modeKeys)

        // Colour checks need every role in every mode; they report alongside other errors so one fix pass sees all.
        if (TokenSpec.allColors.all { it in colors } && modes.isNotEmpty()) {
            checkContrast(colors, modes)
            checkSurfaces(colors, modes, style.elevation)
        }
        if (errors.isNotEmpty()) throw TokenException(errors.toList())

        return ThemeModel(
            name, displayName, modes, defDark, defLight, fonts, colors, palette, type, shapes, space, size,
            motion, style.elevation, style.icons, extras, style.headerCase, style.navLabels,
        )
    }

    // region sections

    private fun parseModes(root: Map<*, *>): List<Mode> {
        val m = obj(root, "modes", "(top level)") ?: return emptyList()
        if (m.isEmpty()) err("modes", "no modes defined", "define at least one dark and one light mode, e.g. {\"dark\": {\"dark\": true}, \"light\": {\"dark\": false}}")
        return m.mapNotNull { (k, v) ->
            val key = k.toString()
            if (!Regex("^[a-z][A-Za-z0-9]*$").matches(key)) err("modes.$key", "mode names are lowerCamelCase", "rename to e.g. \"night\" or \"geistDark\"")
            val dark = (v as? Map<*, *>)?.get("dark") as? Boolean
            if (dark == null) { err("modes.$key", "missing \"dark\": true/false", "add \"dark\": true for a dark mode, false for a light one"); null } else Mode(key, dark)
        }.also { list ->
            if (list.none { it.dark }) err("modes", "no dark mode", "add a mode with \"dark\": true")
            if (list.none { !it.dark }) err("modes", "no light mode", "add a mode with \"dark\": false")
        }
    }

    private fun parseDefaults(root: Map<*, *>, modes: List<Mode>): Pair<String, String> {
        val d = obj(root, "defaultModes", "(top level)") ?: return "" to ""
        unknownKeys("defaultModes", d, setOf("dark", "light"))
        fun pick(which: String, dark: Boolean): String {
            val v = d[which] as? String
            val mode = modes.firstOrNull { it.key == v }
            when {
                v == null -> err("defaultModes.$which", "missing", "set it to one of ${modes.filter { it.dark == dark }.map { it.key }}")
                mode == null -> err("defaultModes.$which", "\"$v\" is not a mode", "use one of ${modes.map { it.key }}")
                mode.dark != dark -> err("defaultModes.$which", "\"$v\" is a ${if (mode.dark) "dark" else "light"} mode", "pick a ${if (dark) "dark" else "light"} mode")
            }
            return v ?: ""
        }
        return pick("dark", true) to pick("light", false)
    }

    private fun parseFonts(root: Map<*, *>): List<FontDef> {
        val f = obj(root, "fonts", "(top level)") ?: return emptyList()
        return f.map { (k, v) ->
            val key = k.toString()
            val o = v as? Map<*, *> ?: emptyMap<Any, Any>()
            unknownKeys("fonts.$key", o, setOf("resource", "italicResource", "system", "variable", "weights"))
            val resource = o["resource"] as? String
            val system = o["system"] as? String
            if ((resource == null) == (system == null)) {
                err("fonts.$key", "set exactly one of \"resource\" (a file in the theme's res/font) or \"system\"", "e.g. {\"resource\": \"geist_variable\", \"variable\": true} or {\"system\": \"serif\"}")
            }
            if (system != null && system !in listOf("sans", "serif", "mono")) err("fonts.$key.system", "\"$system\" is not a system family", "use sans, serif or mono")
            val weights = (o["weights"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: listOf(400, 500, 600, 700)
            FontDef(key, resource, system, o["variable"] == true, weights, o["italicResource"] as? String)
        }
    }

    private fun parseColors(root: Map<*, *>, modes: List<String>): Map<String, Map<String, Rgba>> {
        val c = obj(root, "color", "(top level)") ?: return emptyMap()
        unknownKeys("color", c, TokenSpec.allColors.toSet())
        val out = linkedMapOf<String, Map<String, Rgba>>()
        for (role in TokenSpec.requiredColors) {
            if (c[role] == null) {
                err("color.$role", "required colour role is missing", "add \"$role\": { ${modes.joinToString { "\"$it\": \"#RRGGBB\"" }} }")
                continue
            }
            out[role] = colorByMode("color.$role", c[role], modes)
        }
        if (errors.isNotEmpty()) return out
        for ((role, d) in TokenSpec.derivedColors) {
            out[role] = if (c[role] != null) colorByMode("color.$role", c[role], modes) else modes.associateWith { m -> derive(d, out, m) }
        }
        return out
    }

    private fun derive(d: Derivation, c: Map<String, Map<String, Rgba>>, mode: String): Rgba = when (d) {
        is Derivation.Copy -> c.getValue(d.from).getValue(mode)
        is Derivation.Mix -> {
            val ground = c.getValue("background").getValue(mode)
            c.getValue(d.base).getValue(mode).over(ground).mix(c.getValue(d.toward).getValue(mode).over(ground), d.amount)
        }
        is Derivation.Alpha -> c.getValue(d.from).getValue(mode).copy(a = d.alpha)
        is Derivation.BestContrast -> {
            val on = c.getValue(d.on).getValue(mode)
            if (Rgba.contrast(Rgba.White, on) >= Rgba.contrast(Rgba.Black, on)) Rgba.White else Rgba.Black
        }
        is Derivation.ContrastMix -> {
            val bg = c.getValue("background").getValue(mode)
            fun on(role: String) = c.getValue(role).getValue(mode).over(bg)
            val from = on(d.base)
            val toward = on(d.toward)
            val grounds = d.grounds.map { on(it) }
            // 0, 0.05 … 1.0: the last step is `toward` itself. If nothing passes, the role keeps the last
            // step and the contrast rule reports it (the theme then sets the role explicitly).
            (0..20).map { it * 0.05 }.map { from.mix(toward, it) }
                .firstOrNull { candidate -> grounds.all { Rgba.contrast(candidate, it) >= d.min - 1e-9 } }
                ?: from.mix(toward, 1.0)
        }
    }

    private fun parsePalette(root: Map<*, *>, modes: List<String>): List<Map<String, Rgba>> {
        val p = root["palette"] as? List<*>
        if (p == null) {
            err("palette", "missing", "add \"palette\": a list of ${TokenSpec.PALETTE_SIZE} colours, each { ${modes.joinToString { "\"$it\": \"#RRGGBB\"" }} }")
            return emptyList()
        }
        if (p.size != TokenSpec.PALETTE_SIZE) err("palette", "has ${p.size} entries", "use exactly ${TokenSpec.PALETTE_SIZE} (tags, projects, chart series)")
        return p.mapIndexed { i, v -> colorByMode("palette[$i]", v, modes) }
    }

    private fun parseType(root: Map<*, *>, fontKeys: List<String>): Map<String, TypeStyle> {
        val t = obj(root, "type", "(top level)") ?: return emptyMap()
        unknownKeys("type", t, TokenSpec.typeRoles.toSet())
        val out = linkedMapOf<String, TypeStyle>()
        for (role in TokenSpec.typeRoles) {
            val o = t[role] as? Map<*, *>
            val copyOf = TokenSpec.derivedTypeRoles.firstOrNull { it.first == role }?.second
            if (o == null && copyOf != null) {
                out[copyOf]?.let { out[role] = it }
                continue
            }
            if (o == null) {
                err("type.$role", "required type role is missing", "add \"$role\": {\"font\": \"${fontKeys.firstOrNull() ?: "sans"}\", \"size\": 15, \"lineHeight\": 22, \"weight\": 400}")
                continue
            }
            val p = "type.$role"
            unknownKeys(p, o, setOf("font", "size", "lineHeight", "weight", "tracking", "italic", "tabular"))
            val font = o["font"] as? String
            if (font == null || font !in fontKeys) err("$p.font", "\"$font\" is not a font in \"fonts\"", "use one of $fontKeys")
            val size = num(o, "size", p) ?: 0.0
            val lh = num(o, "lineHeight", p) ?: 0.0
            if (size !in 8.0..120.0) err("$p.size", "$size sp is out of range", "use 8–120 sp")
            if (lh < size) err("$p.lineHeight", "$lh is smaller than size $size", "lineHeight must be at least the font size")
            val weight = (o["weight"] as? Number)?.toInt() ?: 400
            if (weight !in 100..900 || weight % 100 != 0) err("$p.weight", "$weight is not a font weight", "use 100, 200 … 900")
            val tabular = o["tabular"] == true
            if (role in TokenSpec.tabularTypeRoles && !tabular) {
                err(
                    "$p.tabular",
                    "does not enable tabular figures; its digits change width as the value changes",
                    "add \"tabular\": true (tnum): $role shows numbers that must line up and not jump",
                )
            }
            out[role] = TypeStyle(font ?: "", size, lh, weight, (o["tracking"] as? Number)?.toDouble() ?: 0.0, o["italic"] == true, tabular)
        }
        return out
    }

    private fun parseDpMap(
        root: Map<*, *>,
        key: String,
        roles: List<String>,
        allowFull: Boolean,
        optional: List<String> = emptyList(),
    ): MutableMap<String, Double> {
        val o = obj(root, key, "(top level)") ?: return linkedMapOf()
        unknownKeys(key, o, (roles + optional).toSet())
        val out = linkedMapOf<String, Double>()
        for (r in roles + optional) {
            val v = o[r]
            when {
                v == null && r in optional -> Unit
                v == null -> err("$key.$r", "required value is missing", "add \"$r\": <dp>${if (allowFull) " or \"full\"" else ""}")
                allowFull && v == "full" -> out[r] = -1.0
                v is Number && v.toDouble() >= 0 -> out[r] = v.toDouble()
                else -> err("$key.$r", "\"$v\" is not a dp value", "use a number of dp${if (allowFull) " or \"full\"" else ""}")
            }
        }
        return out
    }

    private fun parseMotion(root: Map<*, *>): MotionDef {
        val m = obj(root, "motion", "(top level)") ?: return MotionDef(emptyMap(), emptyMap(), emptyMap(), 1.0)
        unknownKeys("motion", m, setOf("durations", "easing", "springs", "pressScale"))
        val d = obj(m, "durations", "motion") ?: emptyMap<Any, Any>()
        unknownKeys("motion.durations", d, TokenSpec.durations.toSet())
        val durations = TokenSpec.durations.associateWith { k ->
            val v = (d[k] as? Number)?.toInt()
            if (v == null || v !in 0..2000) err("motion.durations.$k", "\"${d[k]}\" is not a duration", "use milliseconds, 0–2000")
            v ?: 0
        }
        // Under reduce motion every appearance is an `instant` fade; 0 would make things pop in.
        if (durations.getValue("instant") in 0 until 60) {
            err("motion.durations.instant", "${durations.getValue("instant")} ms makes reduce-motion fades instant cuts", "use at least 60 (nothing may appear instantly)")
        }
        val ordered = TokenSpec.durations.map { durations.getValue(it) }
        if (ordered != ordered.sorted()) err("motion.durations", "durations must grow: instant ≤ fast ≤ base ≤ slow ≤ deliberate", "reorder the values")
        val e = obj(m, "easing", "motion") ?: emptyMap<Any, Any>()
        unknownKeys("motion.easing", e, TokenSpec.easings.toSet())
        val easings = TokenSpec.easings.associateWith { k ->
            val l = (e[k] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
            if (l == null || l.size != 4 || l[0] !in 0.0..1.0 || l[2] !in 0.0..1.0) {
                err("motion.easing.$k", "must be a cubic-bezier [x1, y1, x2, y2] with x1, x2 in 0..1", "e.g. [0.2, 0, 0, 1]")
                Easing(0.0, 0.0, 1.0, 1.0)
            } else Easing(l[0], l[1], l[2], l[3])
        }
        val s = obj(m, "springs", "motion") ?: emptyMap<Any, Any>()
        unknownKeys("motion.springs", s, TokenSpec.springs.toSet())
        val springs = TokenSpec.spatialSprings.associateWith { k ->
            val o = s[k] as? Map<*, *>
            unknownKeys("motion.springs.$k", o ?: emptyMap<Any, Any>(), setOf("damping", "stiffness"))
            val damping = (o?.get("damping") as? Number)?.toDouble()
            val stiffness = (o?.get("stiffness") as? Number)?.toDouble()
            if (damping == null || damping <= 0 || stiffness == null || stiffness <= 0) {
                err("motion.springs.$k", "needs positive \"damping\" and \"stiffness\"", "e.g. {\"damping\": 0.9, \"stiffness\": 700}")
                SpringDef(1.0, 400.0)
            } else SpringDef(damping, stiffness)
        } + TokenSpec.effectsSprings.associateWith { k ->
            val o = s[k] as? Map<*, *>
            unknownKeys("motion.springs.$k", o ?: emptyMap<Any, Any>(), setOf("stiffness"))
            val stiffness = (o?.get("stiffness") as? Number)?.toDouble()
            if (stiffness == null || stiffness <= 0) {
                err("motion.springs.$k", "needs a positive \"stiffness\" (effects springs have no damping: it is always 1.0)", "e.g. {\"stiffness\": 700}")
                SpringDef(1.0, 700.0)
            } else {
                val range = TokenSpec.effectsStiffness
                if (stiffness !in range) {
                    val ms = (4.74 / kotlin.math.sqrt(stiffness) * 1000).toInt()
                    err(
                        "motion.springs.$k",
                        "stiffness ${stiffness.toInt()} settles in about $ms ms; fades must settle in 75–260 ms",
                        "use a stiffness between ${range.start.toInt()} (slowest) and ${range.endInclusive.toInt()} (quickest), e.g. 1600",
                    )
                }
                SpringDef(1.0, stiffness)
            }
        }
        val press = (m["pressScale"] as? Number)?.toDouble()
        if (press == null || press !in 0.85..1.0) err("motion.pressScale", "\"${m["pressScale"]}\" is out of range", "use 0.85–1.0 (1.0 = no press scale)")
        return MotionDef(durations, easings, springs, press ?: 1.0)
    }

    private data class StyleDef(val elevation: String, val icons: String, val headerCase: String, val navLabels: Boolean)

    private fun parseStyle(root: Map<*, *>): StyleDef {
        val s = obj(root, "style", "(top level)") ?: return StyleDef("borders", "default", "upper", true)
        unknownKeys("style", s, setOf("elevation", "icons", "headerCase", "navLabels"))
        val e = s["elevation"] as? String
        if (e !in TokenSpec.elevationStyles) err("style.elevation", "\"$e\" is not an elevation style", "use one of ${TokenSpec.elevationStyles}")
        val i = s["icons"] ?: "default"
        if (i !in TokenSpec.iconSets) {
            err("style.icons", "\"$i\" is not an icon set", "use \"default\" (Weave's icons) or \"custom\" (define <App>Icons in the theme module)")
        }
        val h = s["headerCase"] ?: "upper"
        if (h !in TokenSpec.headerCases) err("style.headerCase", "\"$h\" is not a header case", "use one of ${TokenSpec.headerCases}")
        val n = s["navLabels"] ?: true
        if (n !is Boolean) err("style.navLabels", "\"$n\" is not true or false", "use true (icon and label) or false (icon only)")
        return StyleDef(e ?: "borders", i as? String ?: "default", h as? String ?: "upper", n as? Boolean ?: true)
    }

    private fun parseExtras(root: Map<*, *>, modes: List<String>): Map<String, Map<String, Rgba>> {
        val x = root["extras"] as? Map<*, *> ?: return emptyMap()
        unknownKeys("extras", x, setOf("color"))
        val c = x["color"] as? Map<*, *> ?: return emptyMap()
        return c.entries.associate { (k, v) ->
            val key = k.toString()
            if (key in TokenSpec.allColors) err("extras.color.$key", "\"$key\" is a core role", "set it under \"color\" instead, or rename the extra")
            key to colorByMode("extras.color.$key", v, modes)
        }
    }

    // endregion

    private fun checkContrast(colors: Map<String, Map<String, Rgba>>, modes: List<Mode>) {
        for (mode in modes) {
            val bg = colors.getValue("background").getValue(mode.key)
            for ((fg, ground, min) in TokenSpec.contrastRules) {
                val g = colors.getValue(ground).getValue(mode.key).over(bg)
                val f = colors.getValue(fg).getValue(mode.key).over(g)
                val ratio = Rgba.contrast(f, g)
                if (ratio < min - 1e-9) {
                    val optional = TokenSpec.derivedColors.any { it.first == fg }
                    err(
                        "color.$fg (${mode.key})",
                        "contrast ${"%.2f".format(ratio)}:1 on $ground ${g.hex()} is below $min:1 (${f.hex()})",
                        "make $fg ${if (mode.dark) "lighter" else "darker"} in mode \"${mode.key}\" (or adjust $ground)" +
                            if (optional) "; $fg is derived when the theme leaves it out, so set \"$fg\" in the theme to override it" else "",
                    )
                }
            }
        }
    }

    /**
     * Adjacent-surface separation, so light mode never collapses into one flat blob, dark elevation never
     * inverts, and controls and skeletons are always visible (SPEC › Token Validator Rules).
     * - `tonal`/`shadows`: each surface tier differs from the one below by [TokenSpec.TIER_MIN]; in dark
     *   modes a higher tier is never darker than the one below.
     * - `borders`: `surface` may match `background` only if `border` separates from both by
     *   [TokenSpec.BORDER_MIN]; `surfaceRaised` must still differ from `surface` by [TokenSpec.TIER_MIN].
     * - Every theme: `controlGround` differs from `background` and `surface` by [TokenSpec.TIER_MIN];
     *   `skeleton` (composited over `surface`, where placeholders are drawn) by [TokenSpec.SKELETON_MIN].
     * - Every theme: `sheetGround` differs from `surface` (the rows grouped on a sheet) by [TokenSpec.TIER_MIN],
     *   unless under `borders` the `border` separates both by [TokenSpec.BORDER_MIN].
     */
    private fun checkSurfaces(colors: Map<String, Map<String, Rgba>>, modes: List<Mode>, elevation: String) {
        for (mode in modes) {
            val bg = colors.getValue("background").getValue(mode.key)
            fun c(role: String) = colors.getValue(role).getValue(mode.key).over(bg)
            val m = "mode \"${mode.key}\" (${if (mode.dark) "dark" else "light"})"
            fun separate(lower: String, a: Rgba, upper: String, b: Rgba, min: Double, fix: String) {
                val ratio = Rgba.contrast(a, b)
                if (ratio < min - 1e-9) {
                    err(
                        "color.$upper ($m)",
                        "$upper ${b.hex()} vs $lower ${a.hex()}: contrast ${"%.3f".format(ratio)}:1 is below $min:1, so they read as one ground",
                        fix,
                    )
                }
            }
            val away = if (mode.dark) "lighter" else "darker"
            val tiers = TokenSpec.surfaceTiers
            if (elevation == "borders") {
                val s = c("surface")
                if (Rgba.contrast(bg, s) < TokenSpec.TIER_MIN - 1e-9) {
                    val border = c("border")
                    for ((role, ground) in listOf("background" to bg, "surface" to s)) {
                        separate(
                            role, ground, "border", border, TokenSpec.BORDER_MIN,
                            "surface matches background, so under elevation \"borders\" the border is all that separates them: " +
                                "make border $away in $m, or set surface apart from background by ${TokenSpec.TIER_MIN}:1",
                        )
                    }
                }
                separate(
                    "surface", s, "surfaceRaised", c("surfaceRaised"), TokenSpec.TIER_MIN,
                    "make surfaceRaised $away than surface in $m so grouped and selected rows don't merge into one flat blob",
                )
            } else {
                for ((lower, upper) in tiers.zipWithNext()) {
                    val a = c(lower)
                    val b = c(upper)
                    separate(
                        lower, a, upper, b, TokenSpec.TIER_MIN,
                        "under elevation \"$elevation\" layers are told apart by tone alone: make $upper ${if (mode.dark) "lighter" else "lighter or darker"} " +
                            "than $lower in $m (or switch the theme to elevation \"borders\")",
                    )
                    if (mode.dark && b.luminance() < a.luminance() - 1e-9) {
                        err(
                            "color.$upper ($m)",
                            "$upper ${b.hex()} is darker than $lower ${a.hex()}: dark elevation is inverted (higher layers must be lighter or equal)",
                            "make $upper at least as light as $lower in $m",
                        )
                    }
                }
            }
            val control = c("controlGround")
            for (role in listOf("background", "surface", "sheetGround")) {
                separate(
                    role, c(role), "controlGround", control, TokenSpec.TIER_MIN,
                    "make controlGround $away than $role in $m (or set it explicitly; it defaults to surfaceRaised) so round buttons and fields show on it",
                )
            }
            val sheet = c("sheetGround")
            val surface = c("surface")
            val bordered = elevation == "borders" &&
                Rgba.contrast(c("border"), sheet) >= TokenSpec.BORDER_MIN - 1e-9 &&
                Rgba.contrast(c("border"), surface) >= TokenSpec.BORDER_MIN - 1e-9
            if (!bordered) {
                separate(
                    "surface", surface, "sheetGround", sheet, TokenSpec.TIER_MIN,
                    "set sheetGround apart from surface in $m so grouped rows show on sheets (it defaults to background; " +
                        "set \"sheetGround\" in the theme to override)",
                )
            }
            val skeleton = colors.getValue("skeleton").getValue(mode.key).over(c("surface"))
            for (role in listOf("background", "surface")) {
                separate(
                    role, c(role), "skeleton", skeleton, TokenSpec.SKELETON_MIN,
                    "make skeleton $away than $role in $m so loading placeholders stay visible (it defaults to 17% text over surface; " +
                        "set \"skeleton\" in the theme to override)",
                )
            }
        }
    }

    private fun colorByMode(path: String, v: Any?, modes: List<String>): Map<String, Rgba> {
        val o = v as? Map<*, *>
        if (o == null) {
            err(path, "must be an object of mode → colour", "{ ${modes.joinToString { "\"$it\": \"#RRGGBB\"" }} }")
            return emptyMap()
        }
        unknownKeys(path, o, modes.toSet())
        return modes.associateWith { m ->
            val raw = o[m]
            val parsed = when (raw) {
                is String -> Rgba.parse(raw)
                is Map<*, *> -> {
                    unknownKeys("$path.$m", raw, setOf("hex", "alpha"))
                    val a = (raw["alpha"] as? Number)?.toDouble()
                    if (a == null || a !in 0.0..1.0) null else (raw["hex"] as? String)?.let { Rgba.parse(it, a) }
                }
                else -> null
            }
            if (parsed == null) {
                err("$path.$m", if (raw == null) "missing in mode \"$m\"" else "\"$raw\" is not a colour", "use \"#RRGGBB\", or {\"hex\": \"#RRGGBB\", \"alpha\": 0.7} for translucent")
            }
            parsed ?: Rgba.Black
        }
    }

    private fun unknownKeys(path: String, o: Map<*, *>, allowed: Set<String>) {
        for (k in o.keys) {
            val key = k.toString()
            if (key !in allowed) {
                val near = allowed.minByOrNull { distance(it.lowercase(), key.lowercase()) }
                err("$path.$key", "unknown key", if (near != null && distance(near.lowercase(), key.lowercase()) <= 3) "did you mean \"$near\"?" else "remove it; allowed keys: ${allowed.sorted()}")
            }
        }
    }

    private fun obj(o: Map<*, *>, key: String, at: String): Map<*, *>? {
        val v = o[key]
        if (v !is Map<*, *>) { err(if (at == "(top level)") key else "$at.$key", "missing or not an object", "add \"$key\": { … } — see tokens/_template.tokens.json"); return null }
        return v
    }

    private fun str(o: Map<*, *>, key: String, at: String): String? {
        val v = o[key] as? String
        if (v == null) err(if (at == "(top level)") key else "$at.$key", "missing or not a string", "add \"$key\": \"…\"")
        return v
    }

    private fun num(o: Map<*, *>, key: String, at: String): Double? {
        val v = (o[key] as? Number)?.toDouble()
        if (v == null) err("$at.$key", "missing or not a number", "add \"$key\": <number>")
        return v
    }

    private fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        }
        return d[a.length][b.length]
    }

    companion object {
        fun parseFile(file: File): ThemeModel = TokenParser(file.invariantSeparatorsPath).parse(file.readText())
    }
}
