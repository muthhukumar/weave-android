#!/usr/bin/env python3
"""Shows that tests fail when the code is wrong: breaks the code, runs the test, puts the code back. One line per break.

  python3 docs/program/tools/prove.py breaks.txt

breaks.txt holds any number of blocks (keep the file outside the repository):

  ### WeaveButtonTest.aDoubleTapSavesOnce
  components/src/main/kotlin/com/muthukumar/weave/components/WeaveButton.kt
  <<<
  if (!acted) {
  ===
  if (true) {
  >>>

The text between <<< and === must be in the file exactly once. The file is always put back as it was, also after Ctrl+C. Prove the
tests of the hard behaviour (timing, late callers, double taps, gestures), about ten at most, once, when the code is finished.
"""
import pathlib, re, sys

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import oneatatime, t

BLOCK = re.compile(r"^### *(\S+)[ \t]*\n(\S+)[ \t]*\n<<<\n(.*?)\n===\n(.*?)\n?>>>[ \t]*$", re.S | re.M)


def blocks(text):
    found = BLOCK.findall(text)
    if not found or len(found) != len(re.findall(r"^### ", text, re.M)):
        sys.exit(f"prove: {len(found)} of {len(re.findall(r'^### ', text, re.M))} blocks can be read. Fix: follow the form below\n{__doc__}")
    return found


def prove(block, root, run=t.run_tests):
    test, path, old, new = block
    file = root / path
    before = file.read_bytes()
    text = before.decode("utf-8").replace("\r\n", "\n")
    if text.count(old) != 1:
        return False, f"BAD BLOCK  {test}: the text is {text.count(old)} times in {path}"
    try:
        file.write_text(text.replace(old, new), encoding="utf-8", newline="\n")
        answer, ran, failed, _, errors = run([test], root)
    finally:
        file.write_bytes(before)
    if errors:
        return False, f"BAD BLOCK  {test}: the broken code does not compile: {errors[0]}"
    if not ran:
        return False, f"BAD BLOCK  {test}: no test ran\n{answer}"
    return (True, f"CAUGHT     {test}") if failed else (False, f"NOT CAUGHT {test}: it passes with the code broken. Fix the test")


def main(argv):
    if len(argv) != 1 or argv[0] in ("-h", "--help"):
        sys.exit(__doc__)
    root, good = t.repository(), True
    for block in blocks(pathlib.Path(argv[0]).read_text(encoding="utf-8").replace("\r\n", "\n")):
        ok, line = prove(block, root)
        good = good and ok
        print(line, flush=True)
    return 0 if good else 1


if __name__ == "__main__":
    oneatatime.utf8_output()
    sys.exit(main(sys.argv[1:]))
