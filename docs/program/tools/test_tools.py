"""Tests of t.py and libsrc.py: python3 -m unittest discover docs/program/tools   (no Gradle, no network)"""
import io, os, pathlib, subprocess, sys, tempfile, unittest, zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import libsrc, oneatatime, prove, t

XML = """<testsuite name="com.x.ATest" tests="2"><testcase name="good"/><testcase name="bad"><failure>java.lang.AssertionError: the width
expected 48
\tat org.junit.Assert.fail(Assert.java:1)
\tat com.x.ATest.bad(ATest.kt:12)</failure></testcase><system-out>size 34
</system-out></testsuite>"""


class Tools(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory(); self.addCleanup(tmp.cleanup); self.root = pathlib.Path(tmp.name)

    def write(self, path, text):
        p = self.root / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(text, encoding="utf-8")

    def test_finds_the_module_and_the_right_task(self):
        self.write("a/src/test/kotlin/x/ATest.kt", "class ATest { }"); self.write("a/build.gradle.kts", 'id("weave.android.library")')
        self.write("themes/b/src/test/kotlin/x/BTest.kt", "class BTest { }"); self.write("themes/b/build.gradle.kts", "alias(libs.plugins.kotlin.jvm)")
        args, results = t.command(["ATest.good", "*BTest"], self.root, record=False)
        self.assertEqual([":a:testDebugUnitTest", "--tests", "*ATest.good", ":themes:b:test", "--tests", "*BTest"], args)
        self.assertEqual(self.root / "a/build/test-results/testDebugUnitTest", results[0])
        with self.assertRaises(SystemExit): t.command(["Missing"], self.root, record=False)
        # Neither module has pictures here, so there is nothing to record and the tests just run.
        self.assertEqual(args, t.command(["ATest.good", "*BTest"], self.root, record=True)[0])
        self.write("a/build.gradle.kts", "alias(libs.plugins.roborazzi)")
        self.assertIn(":a:recordRoborazziDebug", t.command(["ATest.good"], self.root, record=True)[0])

    def test_shows_the_failure_its_line_and_what_was_printed(self):
        self.write("r/TEST-a.xml", XML)
        text, ran, failed = t.summary([self.root / "r"], self.root)
        self.assertEqual((2, 1), (ran, failed))
        for part in ("1 passed, 1 failed", "FAILED bad (ATest.kt:12)", "expected 48", "size 34"): self.assertIn(part, text)
        self.assertNotIn("org.junit", text)

    def test_compile_errors_once_with_short_paths(self):
        # What Kotlin prints: file:///home/x/A.kt and file:///C:/Users/x/A.kt.
        line = f"e: file:///{self.root.as_posix().lstrip('/')}/a/A.kt:1:2 Unresolved"
        self.assertEqual(["a/A.kt:1:2 Unresolved"], t.compile_errors(f"{line}\n{line}\nw: x", self.root))

    def test_versions_as_gradle_resolved_them(self):
        tree = "+--- androidx.compose.ui:ui:1.0 -> 1.2\n|    \\--- androidx.compose.ui:ui-android:1.2\n+--- androidx.compose:compose-bom:9\n+--- junit:junit:4"
        self.assertEqual({("androidx.compose.ui", "ui-android"): "1.2"}, libsrc.versions(tree))

    def test_a_jar_cannot_write_outside_its_folder(self):
        data = io.BytesIO()
        with zipfile.ZipFile(data, "w") as z: z.writestr("../evil.kt", "x"); z.writestr("ok/A.kt", "y"); z.writestr("run.sh", "z")
        libsrc.unpack(data.getvalue(), self.root / "lib")
        self.assertEqual(["lib/ok/A.kt"], [f.relative_to(self.root).as_posix() for f in self.root.rglob("*") if f.is_file()])

    def test_every_tool_prints_rupees_to_an_old_windows_pipe(self):
        here = pathlib.Path(__file__).parent
        code = f"import sys; sys.path.insert(0, {str(here)!r}); import oneatatime; oneatatime.utf8_output(); print('₹ தமிழ் …')"
        r = subprocess.run([sys.executable, "-c", code], capture_output=True, env={**os.environ, "PYTHONIOENCODING": "cp1252", "PYTHONUTF8": "0"})
        self.assertEqual((0, "₹ தமிழ் …"), (r.returncode, r.stdout.decode("utf-8").strip()), r.stderr)
        for tool in ("gate.py", "libsrc.py", "prove.py", "t.py"):
            self.assertIn("oneatatime.utf8_output()", (here / tool).read_text(encoding="utf-8"), tool)

    def test_a_script_in_the_folder_gets_its_full_path(self):
        self.write("gradlew.bat", "")
        self.assertEqual([str((self.root / "gradlew.bat").resolve()), "x"], oneatatime.located(["gradlew.bat", "x"], self.root))
        self.assertEqual(["git", "x"], oneatatime.located(["git", "x"], self.root))

    def test_only_a_living_daemon_counts(self):
        self.write("daemon-12.out.log", ""); self.write("daemon-34.out.log", ""); self.write("registry.bin", "")
        self.assertEqual({34}, oneatatime.running_daemons(self.root, {34, 56}))

    def test_prove_breaks_the_code_for_the_test_only(self):
        self.write("A.kt", "fun a() = 1\n"); seen = []
        def run(failed, ran=1, errors=()):
            def fake(tests, root):
                seen.append((tests, (root / "A.kt").read_text())); return "", ran, failed, True, errors
            return fake
        (block,) = prove.blocks("### ATest.one\nA.kt\n<<<\n= 1\n===\n= 2\n>>>\n")
        self.assertIn("CAUGHT     ATest.one", prove.prove(block, self.root, run(1))[1])
        self.assertEqual((["ATest.one"], "fun a() = 2\n"), seen[0])
        self.assertIn("NOT CAUGHT", prove.prove(block, self.root, run(0))[1])
        self.assertIn("does not compile", prove.prove(block, self.root, run(0, 0, ["e"]))[1])
        self.assertIn("0 times", prove.prove(("T", "A.kt", "zzz", ""), self.root, run(1))[1])
        def stopped(*_): raise KeyboardInterrupt
        with self.assertRaises(KeyboardInterrupt): prove.prove(block, self.root, stopped)
        self.assertEqual("fun a() = 1\n", (self.root / "A.kt").read_text())
        with self.assertRaises(SystemExit): prove.blocks("### half\nA.kt\n")


if __name__ == "__main__":
    unittest.main()
