#!/usr/bin/env python3
"""Run tests and get a short, complete answer: compile errors, failures with their messages, and what the tests printed.

  python3 docs/program/tools/t.py WeaveButtonTest                       one class (the module is found by itself)
  python3 docs/program/tools/t.py WeaveButtonTest.aDoubleTapSavesOnce   one test
  python3 docs/program/tools/t.py WeaveButtonTest WeaveButtonDemoTest   several, also from several modules
  python3 docs/program/tools/t.py --record WeaveButtonTest              record their pictures
  python3 docs/program/tools/t.py --record WeaveButtonTest.focusState   record one test's pictures only (much faster)

Use println(...) in a test to look at a value: it is shown below the result. Old results are removed first, so what you see is
always from this run. The whole Gradle log is in build/t.log. It waits for its turn by itself; never wrap it in anything.
"""
import os, pathlib, re, shutil, subprocess, sys
import xml.etree.ElementTree as ET

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import oneatatime

MAX_ERRORS, MAX_PRINTED, MAX_MESSAGE = 15, 80, 12


def modules_of(pattern, root):
    """{module folder} with a test class that matches the class part of [pattern] ("Class", "Class.test", "*Class*")."""
    name = pattern.split(".")[0].strip("*")
    files = [f for f in root.glob("**/src/test/**/*.kt") if "build" not in f.relative_to(root).parts]
    hits = [f for f in files if re.search(rf"\bclass \w*{re.escape(name)}", f.read_text(encoding="utf-8"))] if name else []
    return {f.relative_to(root).parts[: f.relative_to(root).parts.index("src")] for f in hits}


def command(patterns, root, record):
    """Gradle's arguments, and the folders its results go to. Exits with a message when a pattern matches nothing."""
    by_module = {}
    for p in patterns:
        found = modules_of(p, root)
        if not found:
            sys.exit(f"t: no test class matches {p!r}. Fix: check the name; give the class, or Class.test")
        for m in found:
            by_module.setdefault(m, []).append(p)
    args, results = [], []
    for m, ps in sorted(by_module.items()):
        gradle = root.joinpath(*m, "build.gradle.kts").read_text(encoding="utf-8")
        jvm, pictures = "kotlin.jvm" in gradle, "roborazzi" in gradle  # a module without pictures has no record task
        test = "test" if jvm else "testDebugUnitTest"
        args.append(":" + ":".join(m) + ":" + ("recordRoborazziDebug" if record and pictures else test))
        for p in ps:
            args += ["--tests", "*" + p.lstrip("*")]
        results.append(root.joinpath(*m, "build", "test-results", test))
    return args, results


def compile_errors(log, root):
    out, folder = [], pathlib.Path(root).as_posix()
    for line in log.splitlines():
        if line.startswith("e: "):
            line = line[3:].replace(f"file:///{folder.lstrip('/')}/", "").replace(str(root) + os.sep, "")
            if line not in out:
                out.append(line)
    return out


def summary(results, root):
    """(text, tests run, failures) from the XML files in the folders [results]."""
    lines, printed, ran, failed = [], [], 0, 0
    for folder in results:
        for f in sorted(folder.glob("*.xml")):
            suite = ET.parse(f).getroot()
            cases = suite.findall("testcase")
            bad = [c for c in cases if c.find("failure") is not None or c.find("error") is not None]
            ran, failed = ran + len(cases), failed + len(bad)
            lines.append(f"{suite.get('name').split('.')[-1]}: {len(cases) - len(bad)} passed, {len(bad)} failed")
            for c in bad:
                text = next(x for x in (c.find("failure"), c.find("error")) if x is not None).text or ""
                message = re.split(r"\n\s+at ", text)[0].splitlines()
                where = re.search(rf"\(({re.escape(suite.get('name').split('.')[-1])}\.kt:\d+)\)", text)
                lines.append(f"  FAILED {c.get('name')}" + (f" ({where[1]})" if where else ""))
                lines += ["    " + l for l in message[:MAX_MESSAGE]]
            out = (suite.findtext("system-out") or "").strip().splitlines()
            printed += out
    if printed:
        lines += ["printed:"] + ["  " + l for l in printed[:MAX_PRINTED]]
        if len(printed) > MAX_PRINTED:
            lines.append(f"  … {len(printed) - MAX_PRINTED} more lines in the XML files under build/test-results")
    return "\n".join(lines), ran, failed


def run_tests(patterns, root, record=False):
    """(answer as text, tests run, failures, Gradle succeeded, compile errors)"""
    args, results = command(patterns, root, record)
    for folder in results:
        shutil.rmtree(folder, ignore_errors=True)
    run = ["./gradlew", *args, "--console=plain"]
    if sys.platform == "win32":
        run = [sys.executable, str(pathlib.Path(__file__).with_name("oneatatime.py")), "gradlew.bat", *run[1:]]
    elif shutil.which("buildq"):
        run = ["buildq", *run]
    for _ in range(40):
        r = subprocess.run(run, cwd=root, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace",
                           env={**os.environ, "ONEATATIME_WAIT": "7200"})
        if r.returncode != 75:  # 75: still queued, ask again
            break
    (root / "build").mkdir(exist_ok=True)
    (root / "build/t.log").write_text(r.stdout, encoding="utf-8")
    errors = compile_errors(r.stdout, root)
    text, ran, failed = summary(results, root)
    tail = "\n".join(r.stdout.splitlines()[-25:])
    if errors:
        text = f"DOES NOT COMPILE, {len(errors)} errors; no test ran\n" + "\n".join("  " + e for e in errors[:MAX_ERRORS])
    elif not ran:
        text = "NO TEST RAN:\n" + tail
    elif r.returncode and not failed:
        text += "\nThe tests passed but the build failed:\n" + tail
    return text, ran, failed, r.returncode == 0, errors


def repository():
    return pathlib.Path(subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True, encoding="utf-8").stdout.strip())


def main(argv):
    patterns = [a for a in argv if not a.startswith("--")]
    if not patterns or set(argv) - set(patterns) - {"--record"}:
        sys.exit(__doc__)
    text, ran, failed, ok, _ = run_tests(patterns, repository(), "--record" in argv)
    print(text)
    return 0 if ok and ran and not failed else 1


if __name__ == "__main__":
    oneatatime.utf8_output()
    sys.exit(main(sys.argv[1:]))
