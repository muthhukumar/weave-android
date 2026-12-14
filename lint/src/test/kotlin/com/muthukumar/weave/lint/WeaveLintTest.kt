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
        import androidx.navigation3.ui.NavDisplay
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

    @Test fun `black is allowed only as the mask of an icon path`() {
        check(app("""
            fun addPath(data: String, fill: androidx.compose.ui.graphics.SolidColor) = Unit
            fun icon() = addPath("M0 0", fill = androidx.compose.ui.graphics.SolidColor(Color.Black))
        """)).expectClean()
        check(app("""
            fun addPath(data: String, fill: androidx.compose.ui.graphics.SolidColor) = Unit
            fun icon() = addPath("M0 0", fill = androidx.compose.ui.graphics.SolidColor(Color.Red))
            val brush = androidx.compose.ui.graphics.SolidColor(Color.Black)
            val ink = Color.Black
        """)).expectErrorCount(3)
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
            .expectContains("enter = Weave.motion.expandCollapse().enter, exit = Weave.motion.expandCollapse().exit")
            .expectContains("transitionSpec = { Weave.motion.fadeThrough() }")
            .expectContains("animateWeaveItem")
    }

    @Test fun `animation APIs with Weave specs are clean`() {
        check(app("""
            fun s(t: Transition<Boolean>) {
                AnimatedVisibility(true, enter = Weave.motion.expandCollapse().enter, exit = Weave.motion.expandCollapse().exit) {}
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
    // region lists and conditional UI

    @Test fun `lazy items need a stable key`() {
        check(app("""
            @Composable fun s(n: Int) {
                LazyColumn {
                    items(n) { Box(Modifier) }
                    item { Box(Modifier) }
                    items(n, key = { it }) { Box(Modifier) }
                }
            }
        """))
            .expectContains("[WeaveListItemMotion]")
            .expectContains("key = { it.id }")
            .expectErrorCount(1) // items without key; item and keyed items are fine
    }

    @Test fun `a segmented control holds at most four options`() {
        check(app("""
            private val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
            private val sizes = listOf(1, 2, 3, 4, 5)
            @Composable fun s() {
                com.muthukumar.weave.WeaveSegmented(listOf("A", "B", "C", "D", "E"), 0, {})
                com.muthukumar.weave.WeaveSegmented(selected = 0, onSelect = {}, options = days)
                com.muthukumar.weave.WeaveSegmented(sizes.map { it.toString() }, 0, {})
            }
        """))
            .expectContains("[WeaveSegmentedOptions]")
            .expectContains("with 5 options")
            .expectContains("Fix: use WeaveChipRow(singleChoice = true)")
            .expectContains("WeaveTabs")
            .expectErrorCount(3)
    }

    @Test fun `four options, and lists only known at run time, are fine`() {
        check(app("""
            private val four = listOf("A", "B", "C", "D")
            @Composable fun s(dynamic: List<String>, more: Array<String>) {
                com.muthukumar.weave.WeaveSegmented(four, 0, {})
                com.muthukumar.weave.WeaveSegmented(dynamic, 0, {})
                com.muthukumar.weave.WeaveSegmented(listOf(*more), 0, {})
                com.muthukumar.weave.WeaveSegmented(four + dynamic, 0, {})
            }
        """)).expectClean()
    }

    @Test fun `lazy grid items need a key too`() {
        check(app("""
            @Composable fun s(n: Int) {
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid { items(n) { Label("x") } }
            }
        """)).expectContains("without key").expectErrorCount(1)
    }

    @Test fun `conditional UI, loops and if-picked values are allowed`() {
        // v2 removed WeaveInstantAppearance and WeaveInstantChange: they forced mechanical over-animation.
        check(app("""
            @Composable fun s(on: Boolean, error: String?, rows: List<String>, a: Color, b: Color) {
                if (on) Box(Modifier) else Label("off")
                error?.let { Label(it) }
                rows.forEach { Label(it) }
                Label(if (on) "On" else "Off")
                Box(Modifier.alpha(if (on) 1f else 0.5f))
            }
        """)).expectClean()
    }

    @Test fun `NavHost without transitions and window Dialog are errors`() {
        check(app("""
            @Composable fun s() {
                NavHost("home") {}
                Dialog({}) {}
            }
        """))
            .expectContains("screenPush(forward = true).targetContentEnter")
            .expectContains("WeaveOverlayWindow, WeaveDialog or WeaveSheet")
            .expectErrorCount(2)
    }

    @Test fun `foundation text fields, window dialogs and popups point to the Weave primitives`() {
        val textField = kotlin("""
            package androidx.compose.foundation.text
            @androidx.compose.runtime.Composable fun BasicTextField(text: String, onValueChange: (String) -> Unit) {}
        """).indented()
        val popup = kotlin("""
            package androidx.compose.ui.window
            @androidx.compose.runtime.Composable fun Popup(onDismissRequest: () -> Unit, content: () -> Unit) {}
        """).indented()
        lint()
            .files(
                *Stubs.all,
                textField,
                popup,
                kotlin(app("""
                    @Composable fun s() {
                        androidx.compose.foundation.text.BasicTextField("x", {})
                        Dialog({}) {}
                        androidx.compose.ui.window.Popup({}) {}
                    }
                """)).indented(),
            )
            .issues(*WeaveIssueRegistry.ISSUES.toTypedArray())
            .allowMissingSdk()
            .skipTestModes(TestMode.SUPPRESSIBLE)
            .run()
            .expectContains("WeaveTextField or WeaveBasicField")
            .expectContains("WeaveOverlayWindow, WeaveDialog or WeaveSheet")
            .expectContains("Use WeavePopup (it animates in and out) instead")
            .expectErrorCount(3)
    }

    @Test fun `NavDisplay names each transition it leaves to Navigation 3`() {
        check(app("""
            @Composable fun s() {
                NavDisplay(listOf("home"), transitionSpec = { Weave.motion.enter() }) { it }
            }
        """))
            .expectContains("without popTransitionSpec and predictivePopTransitionSpec")
            .expectContains("popTransitionSpec = { motion.screenPush(forward = false) }")
            .expectErrorCount(1)
    }

    @Test fun `NavDisplay with all its transitions is clean`() {
        check(app("""
            @Composable fun s() {
                NavDisplay(
                    listOf("home"),
                    transitionSpec = { Weave.motion.enter() },
                    popTransitionSpec = { Weave.motion.enter() },
                    predictivePopTransitionSpec = { Weave.motion.enter() }
                ) { it }
            }
        """)).expectClean()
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
