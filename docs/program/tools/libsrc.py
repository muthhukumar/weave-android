#!/usr/bin/env python3
"""The source code of the Compose libraries this project uses, unpacked, so nobody has to decompile a jar.

  python3 docs/program/tools/libsrc.py "fun Modifier.semantics"   find a text (regular expression) in all of it, with file and line
  python3 docs/program/tools/libsrc.py --where                     print the folders

The first run asks Gradle for the exact versions and downloads their official source jars from Google's and Maven's repositories into
~/.cache/weave-sources. Afterwards it needs no network and no Gradle until gradle/libs.versions.toml changes.
"""
import concurrent.futures, hashlib, io, os, pathlib, re, shutil, subprocess, sys, urllib.error, urllib.request, zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import oneatatime

HOME = pathlib.Path.home() / ".cache/weave-sources"
REPOS = ["https://dl.google.com/android/maven2", "https://repo1.maven.org/maven2"]
GROUPS = re.compile(r"androidx\.compose\.|androidx\.activity$|androidx\.navigationevent$|io\.github\.takahirom\.roborazzi$")
MAX_HITS = 60


def versions(dependencies):
    """{(group, artifact): version} of the libraries we want, from the text of Gradle's `dependencies` task."""
    out = {}
    for group, artifact, asked, used in re.findall(r"--- ([\w.-]+):([\w.-]+)(?::([\w.-]+))?(?: -> ([\w.-]+))?", dependencies):
        if GROUPS.match(group) and (used or asked) and not artifact.endswith("-bom"):
            out[group, artifact] = used or asked
    # "ui" and "ui-android" hold the same files; one hit for each is enough.
    return {k: v for k, v in out.items() if (k[0], k[1] + "-android") not in out}


def unpack(data, folder):
    """Unpacks only Kotlin and Java files, and only below [folder]."""
    shutil.rmtree(folder, ignore_errors=True)
    base = folder.resolve()
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for n in z.namelist():
            to = (base / n).resolve()
            if n.endswith((".kt", ".java")) and base in to.parents:
                to.parent.mkdir(parents=True, exist_ok=True)
                to.write_bytes(z.read(n))


def fetch(item):
    (group, artifact), version = item
    folder = HOME / f"{artifact}-{version}"
    if folder.exists():
        return folder
    for repo in REPOS:
        try:
            with urllib.request.urlopen(f"{repo}/{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}-sources.jar", timeout=60) as r:
                unpack(r.read(), folder)
            return folder if folder.exists() else None
        except urllib.error.HTTPError:
            continue
    return None


def folders(root):
    key = hashlib.sha256((root / "gradle/libs.versions.toml").read_bytes()).hexdigest()[:12]
    index = HOME / f"index-{key}.txt"
    if not index.exists():
        wrapper = [sys.executable, str(pathlib.Path(__file__).with_name("oneatatime.py")), "gradlew.bat"] if sys.platform == "win32" else ["./gradlew"]
        r = subprocess.run([*wrapper, "-q", ":components:dependencies", "--configuration", "debugUnitTestRuntimeClasspath"], cwd=root,
                           capture_output=True, text=True, encoding="utf-8", errors="replace", env={**os.environ, "ONEATATIME_WAIT": "7200"})
        found = versions(r.stdout)
        if not found:
            sys.exit("libsrc: Gradle named no Compose library.\n" + (r.stderr or r.stdout)[-1500:])
        HOME.mkdir(parents=True, exist_ok=True)
        with concurrent.futures.ThreadPoolExecutor(6) as pool:
            got = sorted({str(f) for f in pool.map(fetch, found.items()) if f})
        if not got:
            sys.exit("libsrc: no source jar could be downloaded. Fix: check the network")
        index.write_text("\n".join(got), encoding="utf-8")
    return [pathlib.Path(l) for l in index.read_text(encoding="utf-8").splitlines()]


def search(pattern, where):
    find, hits, total = re.compile(pattern), [], 0
    for folder in where:
        for f in sorted(folder.rglob("*")):
            if f.suffix in (".kt", ".java"):
                for i, line in enumerate(f.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
                    if find.search(line):
                        total += 1
                        if len(hits) < MAX_HITS:
                            hits.append(f"{f}:{i}: {line.strip()[:180]}")
    return hits, total


def main(argv):
    if len(argv) != 1:
        sys.exit(__doc__)
    root = pathlib.Path(subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True, encoding="utf-8").stdout.strip())
    where = folders(root)
    if argv[0] == "--where":
        return print("\n".join(map(str, where)))
    hits, total = search(argv[0], where)
    print("\n".join(hits) or f"nothing matches {argv[0]!r}")
    if total > len(hits):
        print(f"… {total - len(hits)} more; make the pattern narrower")


if __name__ == "__main__":
    oneatatime.utf8_output()
    main(sys.argv[1:])
