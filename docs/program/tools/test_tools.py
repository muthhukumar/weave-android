"""Tests of t.py and libsrc.py: python3 -m unittest discover docs/program/tools   (no Gradle, no network)"""
import io, pathlib, sys, tempfile, unittest, zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import libsrc, t

XML = """<testsuite name="com.x.ATest" tests="2"><testcase name="good"/><testcase name="bad"><failure>java.lang.AssertionError: the width
expected 48
\tat org.junit.Assert.fail(Assert.java:1)
\tat com.x.ATest.bad(ATest.kt:12)</failure></testcase><system-out>size 34
</system-out></testsuite>"""


class Tools(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory(); self.addCleanup(tmp.cleanup); self.root = pathlib.Path(tmp.name)

    def write(self, path, text):
        p = self.root / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(text)

    def test_finds_the_module_and_the_right_task(self):
        self.write("a/src/test/kotlin/x/ATest.kt", "class ATest { }"); self.write("a/build.gradle.kts", 'id("weave.android.library")')
        self.write("themes/b/src/test/kotlin/x/BTest.kt", "class BTest { }"); self.write("themes/b/build.gradle.kts", "alias(libs.plugins.kotlin.jvm)")
        args, results = t.command(["ATest.good", "*BTest"], self.root, record=False)
        self.assertEqual([":a:testDebugUnitTest", "--tests", "*ATest.good", ":themes:b:test", "--tests", "*BTest"], args)
        self.assertEqual(self.root / "a/build/test-results/testDebugUnitTest", results[0])
        with self.assertRaises(SystemExit): t.command(["Missing"], self.root, record=False)

    def test_shows_the_failure_its_line_and_what_was_printed(self):
        self.write("r/TEST-a.xml", XML)
        text, ran, failed = t.summary([self.root / "r"], self.root)
        self.assertEqual((2, 1), (ran, failed))
        for part in ("1 passed, 1 failed", "FAILED bad (ATest.kt:12)", "expected 48", "size 34"): self.assertIn(part, text)
        self.assertNotIn("org.junit", text)

    def test_compile_errors_once_with_short_paths(self):
        line = f"e: file://{self.root}/a/A.kt:1:2 Unresolved"
        self.assertEqual(["a/A.kt:1:2 Unresolved"], t.compile_errors(f"{line}\n{line}\nw: x", self.root))

    def test_versions_as_gradle_resolved_them(self):
        tree = "+--- androidx.compose.ui:ui:1.0 -> 1.2\n|    \\--- androidx.compose.ui:ui-android:1.2\n+--- androidx.compose:compose-bom:9\n+--- junit:junit:4"
        self.assertEqual({("androidx.compose.ui", "ui-android"): "1.2"}, libsrc.versions(tree))

    def test_a_jar_cannot_write_outside_its_folder(self):
        data = io.BytesIO()
        with zipfile.ZipFile(data, "w") as z: z.writestr("../evil.kt", "x"); z.writestr("ok/A.kt", "y"); z.writestr("run.sh", "z")
        libsrc.unpack(data.getvalue(), self.root / "lib")
        self.assertEqual(["lib/ok/A.kt"], [f.relative_to(self.root).as_posix() for f in self.root.rglob("*") if f.is_file()])


if __name__ == "__main__":
    unittest.main()
