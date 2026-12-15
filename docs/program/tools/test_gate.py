"""python3 -m unittest discover docs/program/tools   (a throwaway git repo and a fake gradlew; no real build runs)"""
import os, pathlib, shutil, subprocess, sys, tempfile, unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import oneatatime

GATE = pathlib.Path(__file__).with_name("gate.py")
REPORT = "# Done report\nStatus: DONE\nBranch: pkg/T1   Last commit: deadbee (typed by hand)\n\n## Files changed\n"


@unittest.skipIf(sys.platform == "win32" and not shutil.which("bash"), "the fake gradlew is a shell script")
class GateTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory(); self.addCleanup(tmp.cleanup)
        self.root = pathlib.Path(tmp.name) / "repo"; self.root.mkdir(); self.tmp = pathlib.Path(tmp.name)
        self.git("init", "-q", "-b", "weave-0.2")
        self.write("docs/program/briefs/T1.md", "# Files you own (exact paths or globs)\n\n```\nown/*\nreports/T1.md\n```\n")
        self.write("docs/components.md", "old\n"); self.write("own/api/own.api", "old\n")
        self.gradlew("exit 0"); self.commit("base")
        self.git("switch", "-q", "-c", "pkg/T1")
        self.write("own/A.kt", "val a = 1\n"); self.write("reports/T1.md", REPORT); self.commit("work")

    def git(self, *a):
        return subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@users.noreply.github.com", "-c", "commit.gpgsign=false", *a], cwd=self.root, check=True, capture_output=True, text=True).stdout.strip()

    def write(self, path, text):
        p = self.root / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(text, encoding="utf-8", newline="\n")

    def gradlew(self, body):
        self.write("gradlew", "#!/bin/sh\n" + body + "\n"); (self.root / "gradlew").chmod(0o755)
        self.write("gradlew.bat", '@bash "%~dp0gradlew" %*\n')

    def commit(self, message):
        self.git("add", "-A"); self.git("commit", "-q", "-m", message); return self.git("rev-parse", "--short", "HEAD")

    def gate(self, *a):
        path = os.environ["PATH"] if sys.platform == "win32" else "/usr/bin:/bin"
        # Its own temporary folder: these fake builds must not wait for a real one.
        env = {**os.environ, "PATH": path, "TMPDIR": str(self.tmp), "NoDefaultCurrentDirectoryInExePath": "1", "GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@users.noreply.github.com", "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@users.noreply.github.com"}
        r = subprocess.run([sys.executable, str(GATE), "T1", *a], cwd=self.root, env=env, capture_output=True, text=True, encoding="utf-8")
        return r.returncode, r.stdout + r.stderr

    def fails(self, text, *a):
        code, out = self.gate(*a); self.assertEqual(1, code, out); self.assertIn(text, out)

    def test_asks_what_slowed_the_worker_down_when_the_brief_does(self):
        brief = (self.root / "docs/program/briefs/T1.md").read_text()
        self.git("switch", "-q", "weave-0.2"); self.write("docs/program/briefs/T1.md", brief + "\n## What slowed me down\n"); self.commit("brief")
        self.git("switch", "-q", "pkg/T1"); self.git("merge", "-q", "weave-0.2", "-m", "m")
        self.fails("What slowed me down")
        self.write("reports/T1.md", REPORT + "a\n## What slowed me down\n\n## Choices\nb\n"); self.commit("empty"); self.fails("What slowed me down")
        self.write("reports/T1.md", REPORT + "a\n## What slowed me down\nNothing\n"); self.commit("filled")
        code, out = self.gate(); self.assertEqual(0, code, out)

    def test_stamps_the_real_commit_and_verifies(self):
        head = self.git("rev-parse", "--short", "HEAD")
        code, out = self.gate(); self.assertEqual(0, code, out)
        text = (self.root / "reports/T1.md").read_text()
        self.assertIn(f"Last commit: {head}\n", text); self.assertNotIn("deadbee", text); self.assertIn(f"Gate: weaveCheck passed on {head}\n", text)
        self.assertEqual("", self.git("status", "--porcelain"))
        self.assertEqual(0, self.gate("--verify")[0]); self.assertEqual(0, self.gate()[0])

    def test_code_changed_after_the_gate_is_caught(self):
        self.gate(); self.write("own/A.kt", "val a = 2\n"); self.commit("later")
        self.fails("run the gate again", "--verify")

    def test_a_hand_written_report_is_not_enough(self):
        self.fails("no gate stamp", "--verify")

    def test_unowned_uncommitted_probe_and_ignored_tests(self):
        self.write("other/B.kt", "\n"); self.write("own/WeaveProbe.kt", "\n"); self.write("own/T.kt", "    @Ignore\n"); self.commit("bad"); self.write("own/x.txt", "x")
        code, out = self.gate(); self.assertEqual(1, code)
        for s in ("other/B.kt is not owned", "looks like a probe", "own/T.kt adds @Ignore", "uncommitted files: own/x.txt"):
            self.assertIn(s, out)

    def test_a_focus_picture_that_shows_no_focus_is_caught(self):
        self.write("own/snapshots/Field_partly/a.png", "same"); self.write("own/snapshots/Field_focus/a_keyboard.png", "ring"); self.commit("pictures")
        brief = self.root / "docs/program/briefs/T1.md"
        self.git("switch", "-q", "weave-0.2"); self.write("docs/program/briefs/T1.md", brief.read_text().replace("own/*\n", "own/*\nown/**\n")); self.commit("brief")
        self.git("switch", "-q", "pkg/T1"); self.git("merge", "-q", "weave-0.2", "-m", "m")
        code, out = self.gate(); self.assertEqual(0, code, out)
        self.write("own/snapshots/Field_focus/a_keyboard.png", "same"); self.commit("no ring"); self.fails("shows no focus")

    def test_a_failing_build_leaves_no_stamp(self):
        self.gradlew("echo boom; exit 1"); self.git("update-index", "--assume-unchanged", "gradlew")
        self.fails("boom"); self.assertNotIn("Gate:", (self.root / "reports/T1.md").read_text())

    def test_generated_files_are_restored_or_must_be_committed(self):
        self.gradlew('[ "$1" = weaveDocs ] && echo new > docs/components.md; exit 0'); self.git("update-index", "--assume-unchanged", "gradlew")
        code, out = self.gate(); self.assertEqual(0, code, out); self.assertIn("orchestrator will regenerate docs/components.md", out)
        self.assertEqual("old\n", (self.root / "docs/components.md").read_text())
        self.gradlew('[ "$1" = weaveDocs ] && echo new > own/api/own.api; exit 0')
        self.fails("own/api/own.api was stale")

    def test_docs_are_generated_before_the_rules_that_compare_them(self):
        # A new component: the rules fail as long as the generated list doesn't have it.
        self.gradlew('[ "$1" = weaveDocs ] && echo new > docs/components.md; [ "$1" = :architecture:test ] && { grep -q new docs/components.md || exit 1; }; exit 0')
        self.git("update-index", "--assume-unchanged", "gradlew")
        code, out = self.gate(); self.assertEqual(0, code, out)

    def test_blocked_report_and_wrong_branch(self):
        self.write("reports/T1.md", REPORT.replace("DONE", "BLOCKED")); self.commit("blocked"); self.fails("no 'Status: DONE'")
        self.git("switch", "-q", "weave-0.2"); self.fails("not pkg/T1")

    def test_a_private_email_address_is_caught(self):
        self.write("own/A.kt", "val a = 3\n"); self.git("add", "-A")
        self.git("-c", "user.email=someone@example.com", "commit", "-q", "-m", "private")
        self.fails("has a private email address")

    def test_a_second_gate_in_the_same_folder_is_caught(self):
        with open(self.root / ".git/weave-gate.lock", "a+") as held:
            self.assertTrue(oneatatime.try_lock(held))
            self.fails("another gate runs in this worktree")
        self.assertEqual(0, self.gate()[0])

    def test_a_failing_build_may_print_rupees_and_tamil(self):
        self.gradlew("echo '₹1,24,000 தமிழ்'; exit 1"); self.git("update-index", "--assume-unchanged", "gradlew")
        self.fails("₹1,24,000 தமிழ்")


if __name__ == "__main__":
    unittest.main()
