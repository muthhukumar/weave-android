package weave.tokens

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class TokenParserTest {
    private val tokensDir = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { it.resolve("tokens") }.first { it.resolve("template.tokens.json").exists() }

    private fun template(): MutableMap<String, Any?> {
        @Suppress("UNCHECKED_CAST")
        return JsonSlurper().parseText(tokensDir.resolve("template.tokens.json").readText()) as MutableMap<String, Any?>
    }

    private fun errorsFor(edit: (MutableMap<String, Any?>) -> Unit): List<String> {
        val t = template()
        edit(t)
        return try {
            TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(t))
            emptyList()
        } catch (e: TokenException) {
            e.errors
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun MutableMap<String, Any?>.obj(key: String) = this[key] as MutableMap<String, Any?>

    @Test
    fun everyThemeInTokensIsValid() {
        val files = tokensDir.listFiles { f -> f.name.endsWith(".tokens.json") }!!.sorted()
        assertTrue("expected token files", files.size >= 4)
        for (f in files) {
            try {
                TokenParser("tokens/${f.name}").parse(f.readText())
            } catch (e: TokenException) {
                fail("${f.name} is invalid:\n" + e.errors.joinToString("\n"))
            }
        }
    }

    @Test
    fun derivesOptionalRoles() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        assertEquals(TokenSpec.allColors.toSet(), m.colors.keys)
        // controlGround is left out of the template, so it copies surfaceRaised.
        assertEquals(m.colors.getValue("surfaceRaised"), m.colors.getValue("controlGround"))
        assertEquals(0.30, m.colors.getValue("selection").getValue("dark").a, 1e-9)
    }

    @Test
    fun missingRequiredColourIsReportedWithFix() {
        val e = errorsFor { it.obj("color").remove("danger") }
        assertTrue(e.joinToString(), e.any { "color.danger" in it && "required colour role is missing" in it && "Fix:" in it })
    }

    @Test
    fun lowContrastIsReported() {
        val e = errorsFor { (it.obj("color").obj("textTertiary"))["dark"] = "#303033" }
        assertTrue(e.joinToString(), e.any { "color.textTertiary (dark)" in it && "below 4.5:1" in it })
    }

    @Test
    fun unknownKeySuggestsNearestName() {
        val e = errorsFor { it.obj("color")["backgrond"] = it.obj("color")["background"] }
        assertTrue(e.joinToString(), e.any { "color.backgrond" in it && "did you mean \"background\"" in it })
    }

    @Test
    fun touchTargetsAreEnforced() {
        val e = errorsFor { it.obj("size")["rowCompact"] = 40 }
        assertTrue(e.joinToString(), e.any { "size.rowCompact" in it && "smaller than touchMin" in it })
    }

    @Test
    fun motionDurationsMustGrow() {
        val e = errorsFor { it.obj("motion").obj("durations")["fast"] = 500 }
        assertTrue(e.joinToString(), e.any { "durations must grow" in it })
    }

    @Test
    fun effectsSpringsCannotOvershoot() {
        // enter and color take only stiffness: damping is fixed at 1.0, so a theme cannot make them bounce.
        val e = errorsFor { it.obj("motion").obj("springs").obj("enter")["damping"] = 0.6 }
        assertTrue(e.joinToString(), e.any { "motion.springs.enter" in it && "damping" in it })
    }

    @Test
    fun removedMotionTokensAreRejected() {
        val e = errorsFor { it.obj("motion").obj("springs")["bouncy"] = mapOf("damping" to 0.6, "stiffness" to 500) }
        assertTrue(e.joinToString(), e.any { "bouncy" in it })
    }

    @Test
    fun effectsSpringsSettleInAReasonableTime() {
        val slow = errorsFor { it.obj("motion").obj("springs").obj("color")["stiffness"] = 120 }
        assertTrue(slow.joinToString(), slow.any { "motion.springs.color" in it && "75–260 ms" in it })
        assertTrue(errorsFor { it.obj("motion").obj("springs").obj("enter")["stiffness"] = 3800 }.isEmpty())
        val fast = errorsFor { it.obj("motion").obj("springs").obj("enter")["stiffness"] = 5000 }
        assertTrue(fast.joinToString(), fast.any { "motion.springs.enter" in it })
    }

    // region adjacent surfaces

    private fun MutableMap<String, Any?>.color(role: String, mode: String, hex: String) {
        val c = obj("color")
        val byMode = (c[role] as? MutableMap<String, Any?>) ?: mutableMapOf<String, Any?>().also { c[role] = it }
        byMode[mode] = hex
    }

    @Test
    fun templatePassesTheSurfaceChecks() {
        assertTrue(errorsFor { }.joinToString("\n"), errorsFor { }.isEmpty())
    }

    @Test
    fun collapsedLightSurfacesFailUnderTonalElevation() {
        val e = errorsFor {
            it.obj("style")["elevation"] = "tonal"
            it.color("surface", "light", "#FAFAF9") // same as background
        }
        assertTrue(e.joinToString("\n"), e.any { "color.surface (mode \"light\"" in it && "below 1.06:1" in it && "#FAFAF9" in it })
    }

    @Test
    fun invertedDarkElevationFails() {
        val e = errorsFor {
            it.obj("style")["elevation"] = "shadows"
            it.color("surfaceRaised", "dark", "#08080A") // darker than surface #18181B
        }
        assertTrue(e.joinToString("\n"), e.any { "dark elevation is inverted" in it && "surfaceRaised #08080A" in it })
    }

    @Test
    fun bordersThemeMayMatchSurfaceToBackgroundWithAClearBorder() {
        val ok = errorsFor { it.color("surface", "light", "#FAFAF9") }
        assertTrue(ok.joinToString("\n"), ok.isEmpty())
        val weak = errorsFor {
            it.color("surface", "light", "#FAFAF9")
            it.color("border", "light", "#EEEEEC")
        }
        assertTrue(weak.joinToString("\n"), weak.any { "color.border (mode \"light\"" in it && "below 1.3:1" in it })
    }

    @Test
    fun bordersThemeStillNeedsARaisedTier() {
        val e = errorsFor { it.color("surfaceRaised", "light", "#FFFFFF") }
        assertTrue(e.joinToString("\n"), e.any { "surfaceRaised #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun invisibleControlGroundFails() {
        val e = errorsFor { it.color("controlGround", "light", "#FFFFFF"); it.color("controlGround", "dark", "#202024") }
        assertTrue(e.joinToString("\n"), e.any { "controlGround #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun invisibleSkeletonFails() {
        val e = errorsFor { it.color("skeleton", "light", "#FFFFFF"); it.color("skeleton", "dark", "#31313A") }
        assertTrue(e.joinToString("\n"), e.any { "color.skeleton (mode \"light\"" in it && "skeleton #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun sheetGroundMatchingSurfaceFailsUnlessTheBorderSeparatesThem() {
        // Under "borders" a strong border is enough on its own…
        val ok = errorsFor { it.color("sheetGround", "light", "#FFFFFF"); it.color("sheetGround", "dark", "#101012") }
        assertTrue(ok.joinToString("\n"), ok.none { "color.sheetGround" in it })
        // …a faint one is not: grouped rows would vanish into the sheet.
        val e = errorsFor { it.color("sheetGround", "light", "#FFFFFF"); it.color("sheetGround", "dark", "#101012"); it.color("border", "light", "#FAFAFA") }
        assertTrue(e.joinToString("\n"), e.any { "color.sheetGround (mode \"light\"" in it && "sheetGround #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun sheetGroundDefaultsToBackground() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        assertEquals(m.colors.getValue("background"), m.colors.getValue("sheetGround"))
    }

    @Test
    fun skeletonIsDerivedFromTextAndSurface() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        val c = m.colors
        val expected = c.getValue("surface").getValue("light").mix(c.getValue("text").getValue("light"), 0.17)
        assertEquals(expected, c.getValue("skeleton").getValue("light"))
    }

    // endregion

    // region colour roles

    private fun theme(name: String): ThemeModel =
        TokenParser("tokens/$name.tokens.json").parse(tokensDir.resolve("$name.tokens.json").readText())

    @Test
    fun everyThemeResolvesEveryColourRoleInEveryMode() {
        for (file in tokensDir.listFiles { f -> f.name.endsWith(".tokens.json") }!!.sorted()) {
            val m = TokenParser("tokens/${file.name}").parse(file.readText())
            assertEquals(TokenSpec.allColors.toSet(), m.colors.keys)
            for (mode in m.modes) {
                val missing = TokenSpec.allColors.filter { mode.key !in m.colors.getValue(it) }
                assertTrue("${file.name} ${mode.key} is missing $missing", missing.isEmpty())
            }
        }
    }

    @Test
    fun codeChartAndTrendRolesDeriveFromTheRolesTheyCopy() {
        val m = theme("template")
        for (mode in m.modes) {
            val c = m.colors.mapValues { it.value.getValue(mode.key) }
            val bg = c.getValue("background")
            for ((role, from) in listOf(
                "chartGrid" to "divider",
                "chartAxis" to "textTertiary",
                "codeInline" to "accentText",
                "codeInlineGround" to "accentSubtle",
                "diffAddedGround" to "successSubtle",
                "diffRemovedGround" to "dangerSubtle",
                "syntaxKeyword" to "accentText",
                "syntaxString" to "successText",
                "syntaxNumber" to "warningText",
                "syntaxComment" to "textTertiary",
                "syntaxType" to "infoText",
                "syntaxFunction" to "text",
                "trendUp" to "successText",
                "trendDown" to "dangerText",
            )) {
                assertEquals("$role copies $from in ${mode.key}", c.getValue(from), c.getValue(role))
            }
            assertEquals(
                "highlight is warning 24% over background in ${mode.key}",
                bg.over(bg).mix(c.getValue("warning").over(bg), 0.24),
                c.getValue("highlight"),
            )
        }
    }

    @Test
    fun statusInkIsTheFirstMixThatReadsOnEveryGroundInEveryThemeAndMode() {
        for (file in tokensDir.listFiles { f -> f.name.endsWith(".tokens.json") }!!.sorted()) {
            val text = file.readText()
            val m = TokenParser("tokens/${file.name}").parse(text)
            @Suppress("UNCHECKED_CAST")
            val setInTheme = ((JsonSlurper().parseText(text) as Map<String, Any?>)["color"] as Map<String, Any?>).keys
            for (mode in m.modes) {
                val c = m.colors.mapValues { it.value.getValue(mode.key) }
                val bg = c.getValue("background")
                val toward = c.getValue("text").over(bg)
                for (status in TokenSpec.statusRoles) {
                    val role = "${status}Text"
                    // A theme may set the role explicitly (Quill's light mode does, to reach surfaceRaised).
                    if (role in setInTheme) continue
                    val from = c.getValue(status).over(bg)
                    val grounds = listOf("${status}Subtle", "background", "surface", "surfaceOverlay").map { c.getValue(it).over(bg) }
                    val steps = (0..20).map { from.mix(toward, it * 0.05) }
                    val value = c.getValue(role)
                    val at = steps.indexOfFirst { it == value }
                    val where = "${file.name} ${mode.key} $role"
                    assertTrue("$where is on the 5% mix grid (0–100%)", at >= 0)
                    for (ground in grounds) {
                        val ratio = Rgba.contrast(value, ground)
                        assertTrue("$where is ${"%.2f".format(ratio)}:1 on a ground, below 4.5:1", ratio >= 4.5 - 1e-9)
                    }
                    if (at > 0) {
                        assertTrue(
                            "$where takes step $at, but step ${at - 1} already passes everywhere, so it is not the first",
                            grounds.any { Rgba.contrast(steps[at - 1], it) < 4.5 - 1e-9 },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun statusInkBelowTheRuleIsReported() {
        // The template's own danger does not reach 4.5:1 on its dangerSubtle ground: the derivation mixes it
        // toward text, and a theme that pins it back to the raw status colour must be told.
        val e = errorsFor {
            it.color("dangerText", "light", "#C0362C")
            it.color("dangerText", "dark", "#FF6B5E")
        }
        assertTrue(e.joinToString(), e.any { "color.dangerText (light)" in it && "dangerSubtle" in it && "below 4.5:1" in it && "Fix:" in it })
    }

    @Test
    fun borderStrongOnBothSurfacesIsAReportedRule() {
        val e = errorsFor {
            it.color("borderStrong", "light", "#DDDDDA")
            it.color("borderStrong", "dark", "#202024")
        }
        assertTrue(e.joinToString(), e.any { "color.borderStrong (light)" in it && "on surface " in it && "below 3.0:1" in it })
        assertTrue(e.joinToString(), e.any { "color.borderStrong (light)" in it && "on surfaceRaised " in it && "below 3.0:1" in it })
    }

    @Test
    fun textOnHighlightIsAReportedRule() {
        val e = errorsFor {
            it.color("highlight", "light", "#555555")
            it.color("highlight", "dark", "#AAAAAA")
        }
        assertTrue(e.joinToString(), e.any { "color.text (light)" in it && "on highlight " in it && "below 4.5:1" in it })
    }

    @Test
    fun syntaxColoursOnRaisedSurfacesAreAReportedRule() {
        val e = errorsFor {
            it.color("syntaxString", "light", "#7FD3A8")
            it.color("syntaxString", "dark", "#0A3A1E")
        }
        assertTrue(e.joinToString(), e.any { "color.syntaxString (light)" in it && "on surfaceRaised " in it && "below 4.5:1" in it })
    }

    @Test
    fun focusRingOnSurfaceIsAReportedRule() {
        val e = errorsFor {
            it.color("focusRing", "light", "#FFFFFF")
            it.color("focusRing", "dark", "#202024")
        }
        assertTrue(e.joinToString(), e.any { "color.focusRing (light)" in it && "on surface " in it && "below 3.0:1" in it })
    }

    @Test
    fun accentPressedIsNoLongerAColourRole() {
        val e = errorsFor { it.obj("color")["accentPressed"] = it.obj("color")["accent"] }
        assertTrue(e.joinToString(), e.any { "color.accentPressed" in it && "unknown key" in it })
        assertTrue("accentPressed is gone from the contract", "accentPressed" !in TokenSpec.allColors)
        val code = KotlinGenerator(theme("tide"), "com.muthukumar.weave.theme.tide", "tokens/tide.tokens.json").generate()
        assertTrue("the generated theme has no accentPressed", "accentPressed" !in code)
        for (role in listOf("dangerText", "infoText", "highlight", "chartGrid", "codeInlineGround", "diffRemovedGround", "syntaxFunction", "trendDown")) {
            assertTrue("the generated theme sets $role", code.contains("$role = Color("))
        }
    }

    // endregion

    // region type and space additions (P0-05)

    @Test
    fun figureIsTheKpiRoleOfEveryTheme() {
        val expected = mapOf(
            "northstar" to TypeStyle("sans", 24.0, 30.0, 600, -0.4, false, true),
            "tide" to TypeStyle("serif", 28.0, 32.0, 400, 0.0, false, true),
            "quill" to TypeStyle("sans", 24.0, 30.0, 600, -0.3, false, true),
            "template" to TypeStyle("sans", 24.0, 30.0, 600, 0.0, false, true),
        )
        for ((name, style) in expected) {
            assertEquals("$name figure", style, theme(name).type.getValue("figure"))
        }
    }

    @Test
    fun everyThemeSetsCardInset() {
        val expected = mapOf("northstar" to 16.0, "tide" to 20.0, "quill" to 16.0, "template" to 16.0)
        for ((name, dp) in expected) assertEquals("$name space.cardInset", dp, theme(name).space.getValue("cardInset"), 1e-9)
    }

    @Test
    fun figureLinesAreInTheGeneratedTheme() {
        val code = KotlinGenerator(theme("template"), "com.example", "tokens/template.tokens.json").generate()
        assertTrue(code, code.contains("figure = TextStyle("))
        assertTrue(code, code.contains("cardInset = 16.dp"))
    }

    @Test
    fun tabularFiguresAreRequiredOnFiguresNumbersAndCode() {
        // figure, numeral, mono and code are read as numbers and IDs: proportional digits make them jump.
        for (role in TokenSpec.tabularTypeRoles) {
            val failing = errorsFor { it.obj("type").obj(role).remove("tabular") }
            assertTrue(
                "$role: " + failing.joinToString(),
                failing.any { "type.$role.tabular" in it && "tabular figures" in it && "Fix:" in it },
            )
            val passing = errorsFor { it.obj("type").obj(role)["tabular"] = true }
            assertTrue("$role was reported with tabular on: " + passing.joinToString(), passing.isEmpty())
        }
    }

    @Test
    fun everyThemeButProportionalNorthstarNumeralsEnablesTabularFigures() {
        // The exception is one role in one theme, and it says why; every other role/theme pair is tabular.
        for (file in tokensDir.listFiles { f -> f.name.endsWith(".tokens.json") }!!.sorted()) {
            val m = TokenParser("tokens/${file.name}").parse(file.readText())
            for (role in TokenSpec.tabularTypeRoles) {
                val on = m.type.getValue(role).tabular
                val excepted = "${m.name}/$role" in TokenSpec.tabularExceptions
                assertTrue("${file.name} $role: tabular=$on, excepted=$excepted", on != excepted)
            }
        }
        assertEquals(setOf("northstar/numeral"), TokenSpec.tabularExceptions)
        // …and a theme that is not excepted is reported even when it is the only one breaking the rule.
        val e = errorsFor { it.obj("type").obj("numeral").remove("tabular") }
        assertTrue(e.joinToString(), e.any { "type.numeral.tabular" in it })
    }

    // endregion

    @Test
    fun instantDurationCannotBeACut() {
        val errors = errorsFor { it.obj("motion").obj("durations")["instant"] = 0 }
        assertTrue(errors.toString(), errors.any { "motion.durations.instant" in it && "at least 60" in it })
    }

    @Test
    fun generatorEmitsThemeApi() {
        val m = TokenParser("tokens/tide.tokens.json").parse(tokensDir.resolve("tide.tokens.json").readText())
        val code = KotlinGenerator(m, "com.muthukumar.weave.theme.tide", "tokens/tide.tokens.json").generate()
        assertTrue(code.contains("public enum class TideMode { System, Pool, Foam }"))
        assertTrue(code.contains("public fun TideTheme("))
        assertTrue(code.contains("public data class TideExtraColors("))
        assertTrue(code.contains("public fun extrasOf(mode: WeaveMode): TideExtraColors"))
    }

    @Test
    fun customIconsAreWiredToTheThemeModule() {
        val t = template()
        t.obj("style")["icons"] = "custom"
        val m = TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(t))
        val code = KotlinGenerator(m, "com.example", "tokens/template.tokens.json").generate()
        assertTrue(code, code.contains("icons = TemplateIcons,"))
        val default = KotlinGenerator(template().let { TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(it)) }, "com.example", "x").generate()
        assertTrue(!default.contains("icons ="))
    }

    @Test
    fun unknownIconSetIsReportedWithFix() {
        val e = errorsFor { it.obj("style")["icons"] = "material" }
        assertTrue(e.joinToString(), e.any { "style.icons" in it && "Fix:" in it && "custom" in it })
    }
}
