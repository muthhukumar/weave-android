#!/usr/bin/env python3
"""Last step of every work package. A package is DONE only when this passes.

  ./gradlew weaveDocs weaveAbiUpdate && ./gradlew weaveCheck   (first, so the gate itself is quick)
  python3 docs/program/tools/gate.py P0-04                     (worker: check, stamp the report, commit it)
  python3 docs/program/tools/gate.py P0-04 --verify            (reviewer: is the stamp true for this branch?)

Checks: right branch, nothing uncommitted, only owned files changed (the list in docs/program/briefs/<ID>.md), no probe files, no
@Ignore, report says DONE, and weaveCheck passes on the final code. It writes the commit into the report, so nobody types it by hand.
"""
import fnmatch, os, pathlib, re, shutil, subprocess, sys

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import oneatatime

GENERATED = ["docs/components.md", "docs/components.json", "docs/index.md", "*/api/*.api"]
# Lists every package may add its own line to: the catalog test needs a new component's entry. Only added lines are allowed.
ADD_ONLY = [f"catalog/src/main/kotlin/com/muthukumar/weave/catalog/{n}Entries.kt" for n in ("Catalog", "Template", "Flow")]


def git(*a, check=True):
    r = subprocess.run(["git", *a], capture_output=True, text=True, encoding="utf-8")
    if check and r.returncode:
        sys.exit(f"gate: git {' '.join(a)} failed: {r.stderr.strip()}")
    return r.stdout.rstrip("\n")


def fail(problems):
    print("GATE FAILED\n" + "\n".join(f"  - {p}" for p in problems))
    sys.exit(1)


def same_picture(focused):
    """A picture of the same component without focus that is the same to the byte, or None."""
    component = focused.parent.name.split("_focus")[0]
    data = focused.read_bytes()
    for folder in focused.parent.parent.glob(f"{component}*"):
        if "_focus" in folder.name or not (folder.name == component or folder.name.startswith(component + "_")):
            continue
        for other in folder.glob("*.png"):
            if other.stat().st_size == len(data) and other.read_bytes() == data:
                return other.as_posix()
    return None


def owned_by(path, patterns):
    return any(fnmatch.fnmatchcase(path, p) for p in patterns)


def uncommitted():
    return [line[3:] for line in git("status", "--porcelain", "-uall").splitlines()]


def gradle(*tasks):
    cmd = ["./gradlew", *tasks, "--console=plain"]
    if sys.platform == "win32":
        # One build at a time on a PC too: its memory fits only one. Wait for as long as it takes.
        cmd = [sys.executable, str(pathlib.Path(__file__).with_name("oneatatime.py")), "gradlew.bat", *cmd[1:]]
    elif shutil.which("buildq"):
        cmd = ["buildq", *cmd]  # take turns with other agents' builds on this machine
    print("gate: " + " ".join(cmd), flush=True)
    env = {**os.environ, "ONEATATIME_WAIT": "7200"}
    r = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace", env=env)
    if r.returncode:
        print("\n".join(r.stdout.splitlines()[-60:]))
    return r.returncode == 0


def main(argv):
    verify = "--verify" in argv
    ids = [a for a in argv if not a.startswith("--")]
    if len(ids) != 1:
        sys.exit(__doc__)
    pid = ids[0]
    root = pathlib.Path(git("rev-parse", "--show-toplevel"))
    os.chdir(root)
    report, brief = pathlib.Path(f"reports/{pid}.md"), pathlib.Path(f"docs/program/briefs/{pid}.md")
    if git("branch", "--show-current") != f"pkg/{pid}":
        fail([f"this branch is not pkg/{pid}. Fix: switch to it"])
    if not brief.exists():
        fail([f"{brief} is missing. Fix: ask the orchestrator for the brief"])
    owned = re.search(r"# Files you own.*?```\n(.*?)```", brief.read_text(encoding="utf-8"), re.S)
    if not owned:
        fail([f"{brief} has no list of owned files. Fix: ask the orchestrator"])
    patterns = owned[1].split()
    # The newest shared commit of either copy: the local branch can be ahead of GitHub, or behind it.
    bases = [git("merge-base", r, "HEAD") for r in ("origin/weave-0.2", "weave-0.2") if git("rev-parse", "-q", "--verify", r, check=False)]
    if not bases:
        fail(["there is no weave-0.2 branch here. Fix: git fetch origin"])
    base = max(bases, key=lambda b: int(git("rev-list", "--count", b)))

    problems = []
    for line in git("log", "--format=%h %ae %ce", f"{base}..HEAD").splitlines():
        commit, *emails = line.split(" ")
        if not all(e.endswith("@users.noreply.github.com") for e in emails):
            problems.append(f"{commit} has a private email address. Fix: git config extensions.worktreeConfig true; git config --worktree "
                            f"user.email <the no-reply address of {base[:9]}>; then git rebase {base[:9]} --exec 'git commit --amend --no-edit --reset-author'")
    if uncommitted():
        problems.append("uncommitted files: " + ", ".join(uncommitted()[:8]) + ". Fix: commit or delete them")
    changed = git("diff", "--name-only", "--no-renames", base, "HEAD").splitlines()
    for path in changed:
        if path in ADD_ONLY and not owned_by(path, patterns):
            removed = git("diff", "--numstat", base, "HEAD", "--", path).split()[1]
            if removed != "0":
                problems.append(f"{path} changes or removes {removed} lines. Fix: only add your own import and entry lines")
        elif not owned_by(path, patterns):
            problems.append(f"{path} is not owned by {pid}. Fix: git restore --source={base[:9]} -- '{path}', and put it in the report as a shared-file request")
        if re.search(r"Probe\w*\.(kt|md)$", path) and pathlib.Path(path).exists():
            problems.append(f"{path} looks like a probe. Fix: delete it and its registry line")
    for path in git("diff", "--name-only", "--diff-filter=AM", base, "HEAD", "--", "*_focus*/*.png").splitlines():
        twin = same_picture(pathlib.Path(path))
        if twin:
            problems.append(f"{path} is the same picture as {twin}, so it shows no focus. Fix: find out why the ring is missing; "
                            "the component may not show it")
    path = None
    for line in git("diff", "-U0", "--no-renames", base, "HEAD", "--", "*.kt").splitlines():
        if line.startswith("+++ "):
            path = line[6:]
        elif re.match(r"\+\s*@(org\.junit\.)?Ignore\b", line):
            problems.append(f"{path} adds @Ignore. Fix: make the test pass, or report BLOCKED")
    code = git("log", "-1", "--format=%h", f"{base}..HEAD", "--", ".", f":(exclude){report.as_posix()}")
    if not code:
        problems.append("the branch changes nothing except the report. Fix: commit the work")
    text = report.read_text(encoding="utf-8") if report.exists() else ""
    if not text:
        problems.append(f"{report.as_posix()} is missing. Fix: write the done report (C17)")
    elif not re.search(r"^Status: DONE\s*$", text, re.M):
        problems.append(f"{report.as_posix()} has no 'Status: DONE' line. Fix: finish the work; a BLOCKED report does not need the gate")
    slowed = re.search(r"^## What slowed me down\s*\n(.*?)(?=^## |\Z)", text, re.S | re.M)
    if text and "## What slowed me down" in brief.read_text(encoding="utf-8") and not (slowed and slowed[1].strip()):
        problems.append(f"{report.as_posix()} has no filled '## What slowed me down' section. Fix: write it as the brief says; 'Nothing' is an answer")
    if verify and text:
        stamp = re.search(r"^Gate: weaveCheck passed on (\w+)\s*$", text, re.M)
        if not stamp:
            problems.append("the report has no gate stamp. Fix: run the gate without --verify")
        elif code and git("rev-parse", "-q", "--verify", stamp[1], check=False) != git("rev-parse", code):
            problems.append(f"the gate passed on {stamp[1]}, but the code's last commit is {code}. Fix: run the gate again")
    if problems:
        fail(problems)
    if verify:
        print(f"GATE VERIFIED: the stamp is for {code}, the last code commit")
        return

    # Two gates in one folder undo each other's generated files.
    lock = open(pathlib.Path(git("rev-parse", "--absolute-git-dir")) / "weave-gate.lock", "a+")
    if not oneatatime.try_lock(lock):
        fail(["another gate runs in this worktree. Fix: wait for it. If you did not start it, a second worker is in this folder: stop and report it"])
    # The quick rules (unused imports and the like) before the long check; after the docs, because they compare them with the code.
    ok = gradle("weaveDocs", "weaveAbiUpdate") and gradle(":architecture:test") and gradle("weaveCheck")
    stale = [p for p in uncommitted() if owned_by(p, GENERATED)]
    mine = [p for p in stale if owned_by(p, patterns)]
    theirs = [p for p in stale if p not in mine]
    if theirs:
        git("restore", "--", *theirs)
        print("gate: the orchestrator will regenerate " + ", ".join(theirs))
    if not ok:
        fail(["a Gradle step failed; its last lines are above. Fix the cause, commit, and run the gate again"])
    if mine:
        fail([f"{p} was stale and is now regenerated. Fix: commit it and run the gate again" for p in mine])
    if uncommitted():
        fail(["the build left files behind: " + ", ".join(uncommitted()[:8]) + ". Fix: commit or delete them"])

    text = re.sub(r"^Gate: .*\n", "", text, flags=re.M)
    text = re.sub(r"Last commit:.*", f"Last commit: {code}", text, count=1)
    text = re.sub(r"^(Status: DONE)\s*$", rf"\1\nGate: weaveCheck passed on {code}", text, count=1, flags=re.M)
    report.write_text(text, encoding="utf-8", newline="\n")
    git("add", "--", report.as_posix())
    if git("diff", "--cached", "--name-only"):
        git("commit", "-q", "-m", f"docs({pid}): gate passed on {code}")
    print(f"GATE PASSED: stamped {code} into {report.as_posix()}")


if __name__ == "__main__":
    oneatatime.utf8_output()
    main(sys.argv[1:])
