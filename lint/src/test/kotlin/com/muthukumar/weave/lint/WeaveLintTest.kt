package com.muthukumar.weave.lint

import com.android.tools.lint.checks.infrastructure.LintDetectorTest.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintResult
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import com.android.tools.lint.checks.infrastructure.TestMode
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaveLintTest {
    private fun check(source: String): TestLintResult = lint()
        .files(*Stubs.all, kotlin(source).indented())
        .issues(*WeaveIssueRegistry.ISSUES.toTypedArray())
        .allowMissingSdk()
        // Weave issues are non-suppressible by design, so lint's "can it be suppressed" mode does not apply.
        .skipTestModes(TestMode.SUPPRESSIBLE)
        .run()

    private fun app(body: String) = """
        package com.example.app
        import androidx.compose.ui.graphics.Color
        import androidx.compose.ui.unit.dp
        import androidx.compose.ui.unit.sp
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.text.TextStyle
        import androidx.compose.foundation.layout.*
        import androidx.compose.foundation.text.BasicText
        import androidx.compose.foundation.text.Label
        import androidx.compose.foundation.lazy.LazyItemScope
        import androidx.compose.material3.*
        import androidx.compose.animation.*
        import androidx.compose.animation.core.*
        import androidx.compose.foundation.lazy.*
        import androidx.compose.runtime.*
        import androidx.compose.ui.window.Dialog
        import androidx.navigation.compose.NavHost
        import com.muthukumar.weave.Weave
        import com.muthukumar.weave.animateWeaveItem

        $body
    """.trimIndent()

    // region colour

    @Test fun `raw colour calls and named colours are errors`() {
        check(app("""
            val a = Color(0xFF00FF00)
            val b = Color(1, 2, 3)
            val c = Color.Red
        """)).expectErrorCount(3).expectContains("Weave.colors.<role>").expectContains("Color.Red")
    }

    @Test fun `transparent and unspecified are allowed`() {
        check(app("""
            val a = Color.Transparent
            val b = Color.Unspecified
        """)).expectClean()
    }

    // endregion
    // region material

    @Test fun `material components point to their Weave replacement`() {
        check(app("""
            fun screen() {
                Text("hi")
                Button(onClick = {}) {}
                MaterialTheme {}
                BasicText("x")
            }
        """))
            .expectContains("Use WeaveText instead")
            .expectContains("Use WeaveButton instead")
            .expectContains("NorthstarTheme")
            .expectErrorCount(4)
    }

    @Test fun `unmapped material component gets the generic message`() {
        check(app("fun s() { RadioButton(true) }")).expectContains("./gradlew newComponent").expectErrorCount(1)
    }

    @Test fun `lowercase material helpers are not components`() {
        check(app("val s = ButtonDefaults.shape()")).expectClean()
    }

    @Test fun `Weave libraries may build on Material, the catalog may not`() {
        val body = "fun c() { Text(\"x\"); BasicText(\"y\") }\nval s = MaterialTheme.typography\nval r = Color.Red"
        check(app(body).replace("package com.example.app", "package com.muthukumar.weave.components"))
            .expectErrorCount(1).expectContains("[WeaveRawColor]")
        check(app(body).replace("package com.example.app", "package com.muthukumar.weave.catalog"))
            .expectErrorCount(4)
    }

    @Test fun `MaterialTheme reads are errors`() {
        check(app("""
            val a = MaterialTheme.colorScheme.primary
            val b = MaterialTheme.typography
        """)).expectContains("Weave.colors.<role>").expectContains("Weave.type.<role>").expectErrorCount(2)
    }

    // endregion
    // region type and spacing

    @Test fun `TextStyle and fontSize are errors`() {
        check(app("""
            val a = TextStyle()
            fun s(style: TextStyle) = style.copy(lineHeight = 20.sp)
        """)).expectContains("Weave.type.<role>").expectContains("lineHeight =").expectErrorCount(2)
    }

    @Test fun `off-scale padding is a warning naming the nearest step`() {
        check(app("""
            val a = Modifier.padding(10.dp)
            val b = Modifier.padding(horizontal = 13.dp)
            fun s() { Spacer(Modifier.height(6.dp)) }
            val c = Arrangement.spacedBy(18.dp)
        """))
            .expectWarningCount(4)
            .expectContains("nearest step Weave.space.space2 (8dp)")
            .expectContains("Weave.space.space3 (12dp)")
    }

    @Test fun `on-scale and non-spacing dp are fine`() {
        check(app("""
            val a = Modifier.padding(16.dp)
            val b = Modifier.size(48.dp)
            val c = Modifier.padding(Weave.space.rowGap)
            fun s() { Box(Modifier.height(10.dp)) }
        """)).expectClean()
    }

    // endregion
    // region motion

    @Test fun `raw specs, easings and millis literals are errors`() {
        check(app("""
            val a = tween<Float>(300)
            val b = spring<Float>()
            val c = infiniteRepeatable(Weave.motion.snappy<Float>())
            val d = CubicBezierEasing(0.2f, 0f, 0f, 1f)
            val e = FastOutSlowInEasing
            val f = StartOffset(120)
        """))
            .expectErrorCount(6)
            .expectContains("Weave.motion.enter()")
            .expectContains("Weave.motion.snappy()")
            .expectContains("ambientLoop")
            .expectContains("offsetMillis = 120 is a millisecond literal")
    }

    @Test fun `animation APIs without a spec are errors`() {
        check(app("""
            fun s(t: Transition<Boolean>, anim: Animatable) {
                AnimatedVisibility(true) {}
                AnimatedContent(1) {}
                Crossfade(1) {}
                animateFloatAsState(1f)
                Modifier.animateContentSize()
                t.animateFloat { 1f }
            }
            suspend fun m(anim: Animatable) { anim.animateTo(1f) }
            fun LazyItemScope.row() = Modifier.animateItem()
        """))
            .expectErrorCount(8)
            .expectContains("enter = Weave.motion.expand(), exit = Weave.motion.collapse()")
            .expectContains("transitionSpec = { Weave.motion.fadeThrough() }")
            .expectContains("animateWeaveItem")
    }

    @Test fun `animation APIs with Weave specs are clean`() {
        check(app("""
            fun s(t: Transition<Boolean>) {
                AnimatedVisibility(true, enter = Weave.motion.expand(), exit = Weave.motion.collapse()) {}
                AnimatedContent(1, transitionSpec = { Weave.motion.fadeThrough() }) {}
                Crossfade(1, animationSpec = Weave.motion.snappy()) {}
                animateFloatAsState(1f, Weave.motion.snappy())
                Modifier.animateContentSize(Weave.motion.gentle())
                t.animateFloat(transitionSpec = { Weave.motion.snappy() }) { 1f }
            }
            suspend fun m(anim: Animatable) { anim.animateTo(1f, Weave.motion.gentle()) }
        """)).expectClean()
    }

    // endregion
    // region nothing appears instantly

    @Test fun `conditional UI is an error, once per branch`() {
        check(app("""
            @Composable fun s(loading: Boolean, error: String?, state: Int) {
                if (loading) { Box(Modifier); Box(Modifier) } else Box(Modifier)
                error?.let { Box(Modifier) }
                when (state) { 1 -> Box(Modifier); else -> {} }
            }
        """))
            .expectContains("WeaveInstantAppearance")
            .expectContains("Weave.motion.expand()")
            .expectErrorCount(4) // then-branch, else-branch, ?.let, when branch
    }

    @Test fun `conditional UI inside an animated container or lazy item is fine`() {
        check(app("""
            @Composable fun s(loading: Boolean, n: Int) {
                AnimatedVisibility(loading, enter = Weave.motion.expand(), exit = Weave.motion.collapse()) { Box(Modifier) }
                AnimatedContent(loading, transitionSpec = { Weave.motion.fadeThrough() }) { l -> if (l) Box(Modifier) else Box(Modifier) }
                if (loading) LaunchedEffect(Unit) {}
                LazyColumn {
                    items(n, key = { it }) { i -> if (i > 0) Box(Modifier.animateWeaveItem(this, Weave.motion)) }
                }
                Box(if (loading) Modifier else Modifier)
            }
        """)).expectClean()
    }

    @Test fun `loops and early returns that emit UI are errors`() {
        check(app("""
            @Composable fun s(rows: List<String>, data: String?) {
                rows.forEach { Box(Modifier) }
                for (r in rows) Box(Modifier)
                if (data == null) return
                Box(Modifier)
                Box(Modifier)
            }
        """))
            .expectContains("WeaveForEach(items, key = { it.id })")
            .expectContains("early return")
            .expectErrorCount(3) // forEach, for, one early-return report
    }

    @Test fun `values picked by if or when and passed to UI must animate`() {
        check(app("""
            @Composable fun s(on: Boolean, a: Color, b: Color, n: Int) {
                Label(if (on) "On" else "Off")
                Box(Modifier.alpha(if (on) 1f else 0.5f))
                Box(Modifier.background(if (on) a else b))
                Box(Modifier.size(if (on) 24.dp else 16.dp))
                Label("x", color = when (n) { 0 -> a; else -> b })
            }
        """))
            .expectContains("[WeaveInstantChange]")
            .expectContains("AnimatedContent(<state>")
            .expectContains("animateFloatAsState")
            .expectContains("animateColorAsState")
            .expectContains("animateDpAsState")
            .expectErrorCount(5)
    }

    @Test fun `a parameter the component animates itself is fine, others are not`() {
        check(app("""
            @Composable fun s(on: Boolean, a: Color, b: Color) {
                com.muthukumar.weave.WeaveIcon("x", tint = if (on) a else b)
                com.muthukumar.weave.WeaveIcon(if (on) "x" else "y")
            }
        """)).expectContains("switches the value given to WeaveIcon instantly").expectErrorCount(1)
    }

    @Test fun `lazy grid items need a key and animateWeaveItem too`() {
        check(app("""
            @Composable fun s(n: Int) {
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid { items(n) { Label("x") } }
            }
        """)).expectContains("without key").expectContains("animateWeaveItem").expectErrorCount(2)
    }

    @Test fun `keeping a window while its transition runs is fine`() {
        check(app("""
            class Hold { var currentState = false; var targetState = false }
            @Composable fun s(state: Hold, shown: Boolean) {
                if (state.currentState || state.targetState) Box(Modifier) { }
                if (shown) Box(Modifier) { }
            }
        """)).expectErrorCount(1)
    }

    @Test fun `branching inside a content lambda the component animates is fine`() {
        check(app("""
            import com.muthukumar.weave.WeaveSheetPages
            import com.muthukumar.weave.WeavePlainPages
            @Composable fun s(pages: List<String>) {
                WeaveSheetPages(pages) { p -> when (p) { "a" -> Box(Modifier) { }; else -> Label("b") } }
                WeavePlainPages(pages) { p -> when (p) { "a" -> Box(Modifier) { }; else -> Label("b") } }
            }
        """)).expectErrorCount(2) // only the unmarked lambda's two branches
    }

    @Test fun `animated values and non-UI ifs are fine`() {
        check(app("""
            @Composable fun s(on: Boolean, a: Color, b: Color) {
                val c = animateColorAsState(if (on) a else b, Weave.motion.snappy())
                Box(Modifier.background(c))
                val label = if (on) "x" else "y"
                AnimatedContent(on, transitionSpec = { Weave.motion.fadeThrough() }) { s -> Label(if (s) "On" else "Off") }
            }
        """)).expectClean()
    }

    @Test fun `lazy items need a key and animateWeaveItem`() {
        check(app("""
            @Composable fun s(n: Int) {
                LazyColumn {
                    items(n) { Box(Modifier) }
                    item { Box(Modifier) }
                }
            }
        """))
            .expectContains("without key")
            .expectContains("animateWeaveItem(this, Weave.motion)")
            .expectErrorCount(3) // items: key + modifier; item: modifier
    }

    @Test fun `NavHost without transitions and window Dialog are errors`() {
        check(app("""
            @Composable fun s() {
                NavHost("home") {}
                Dialog({}) {}
            }
        """))
            .expectContains("sharedAxis(WeaveAxis.X).targetContentEnter")
            .expectContains("WeaveDialog or WeaveSheet")
            .expectErrorCount(2)
    }

    // endregion
    // region suppression

    @Test fun `suppressing a Weave issue is itself an error and does not hide the issue`() {
        check(app("""
            @Suppress("WeaveRawColor")
            val a = Color.Red
        """))
            .expectContains("WeaveSuppressedCheck")
            .expectContains("WeaveRawColor")
            // Lint itself adds a third: "Issue WeaveRawColor is not allowed to be suppressed".
            .expectContains("is not allowed to be suppressed")
            .expectErrorCount(3)
    }

    @Test fun `noinspection comments do not hide a Weave issue`() {
        check(app("""
            //noinspection WeaveRawColor
            val a = Color.Red
        """)).expectContains("[WeaveRawColor]").expectContains("is not allowed to be suppressed").expectErrorCount(2)
    }

    @Test fun `other suppressions are fine`() {
        check(app("""
            @Suppress("UNUSED_VARIABLE")
            val a = 1
        """)).expectClean()
    }

    // endregion

    @Test fun `every issue is non-suppressible and has a Weave id`() {
        for (issue in WeaveIssueRegistry.ISSUES) {
            assertTrue(issue.id, issue.id.startsWith("Weave"))
            assertTrue(issue.id, issue.suppressNames?.isEmpty() == true)
        }
    }
}
