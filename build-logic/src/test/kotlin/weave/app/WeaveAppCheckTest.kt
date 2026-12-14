package weave.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WeaveAppCheckTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun file(path: String, text: String): File =
        File(tmp.root, path).apply { parentFile.mkdirs(); writeText(text.trimIndent()) }

    @Test fun `lint xml override of a Weave issue is found`() {
        file("app/lint.xml", """
            <lint>
                <issue id="WeaveRawColor" severity="ignore" />
                <issue id="UnusedResources" severity="ignore" />
            </lint>
        """)
        val v = WeaveAppCheck.scan(tmp.root)
        assertEquals(1, v.size)
        assertEquals(2, v.single().line)
    }

    @Test fun `id all is found because it switches Weave off too`() {
        file("lint.xml", """<lint><issue id="all" severity="ignore" /></lint>""")
        assertEquals(1, WeaveAppCheck.scan(tmp.root).size)
    }

    @Test fun `baseline entries are found`() {
        file("app/lint-baseline.xml", """
            <issues format="6">
                <issue
                    id="WeaveDefaultMotion" message="x">
                </issue>
                <issue id="WeaveOffScaleDp" message="y"/>
            </issues>
        """)
        // Lint writes `<issue` and `id=` on separate lines; both entries are found.
        assertEquals(1, WeaveAppCheck.scan(tmp.root).count { it.text.contains("WeaveOffScaleDp") })
        assertEquals(1, WeaveAppCheck.scan(tmp.root).count { it.text.contains("WeaveDefaultMotion") })
    }

    @Test fun `gradle disable is found`() {
        file("app/build.gradle.kts", """
            android {
                lint { disable += "WeaveMaterialComponent" }
            }
        """)
        assertEquals(1, WeaveAppCheck.scan(tmp.root).size)
    }

    @Test fun `checkOnly is found because it switches off every other rule`() {
        file("app/build.gradle.kts", """android { lint { checkOnly += "NewApi" } }""")
        assertEquals(1, WeaveAppCheck.scan(tmp.root).size)
    }

    @Test fun `other Weave names in Gradle files are fine`() {
        file("build-logic/build.gradle.kts", """
            register("weaveApp") { implementationClass = "WeaveAppPlugin" }
            lint { error += "WeaveOffScaleDp" }
        """)
        assertTrue(WeaveAppCheck.scan(tmp.root).isEmpty())
    }

    @Test fun `build dirs and unrelated files are ignored`() {
        file("app/build/intermediates/lint.xml", """<lint><issue id="WeaveRawColor" severity="ignore" /></lint>""")
        file("app/src/main/res/values/strings.xml", """<resources><string name="a">Weave</string></resources>""")
        file("app/build.gradle.kts", """dependencies { implementation("com.muthukumar.weave:weave-components:0.1.0") }""")
        assertTrue(WeaveAppCheck.scan(tmp.root).isEmpty())
    }

    @Test fun `app code in a Weave package is found, but not in the Weave repo`() {
        file("app/src/main/kotlin/Sneaky.kt", "package com.muthukumar.weave.components\n\nfun x() {}")
        file("app/src/main/kotlin/Fine.kt", "package com.muthukumar.northstar\n")
        assertEquals(1, WeaveAppCheck.scan(tmp.root).size)
        assertTrue(WeaveAppCheck.scan(tmp.root, weaveRepo = true).isEmpty())
    }

    @Test fun `message names a nested file with forward slashes`() {
        file("app/lint.xml", """<lint><issue id="WeaveRawColor" severity="ignore" /></lint>""")
        val msg = WeaveAppCheck.message(WeaveAppCheck.scan(tmp.root), tmp.root)
        assertTrue(msg, msg.contains("app/lint.xml:1"))
    }

    @Test fun `message names the file and the fix`() {
        file("lint.xml", """<lint><issue id="WeaveRawColor" severity="ignore" /></lint>""")
        val msg = WeaveAppCheck.message(WeaveAppCheck.scan(tmp.root), tmp.root)
        assertTrue(msg, msg.contains("lint.xml:1"))
        assertTrue(msg, msg.contains("Fix:"))
    }
}
