#!/usr/bin/env python3
"""Runs a command while no other one started this way runs on this machine (for a PC without buildq).

  python docs/program/tools/oneatatime.py gradlew.bat :components:testDebugUnitTest

Waits up to 100 seconds for its turn, then prints STILL QUEUED and exits with 75: run the same command again. The lock
belongs to the process, so a killed build never leaves it behind.

On Windows it also starts the Gradle daemon outside the caller's shell when none runs: OpenCode ends everything a failed command started,
so a red test used to take the daemon with it and the next build started cold.
"""
import os, pathlib, re, shutil, subprocess, sys, tempfile, time

WAIT_SECONDS = float(os.environ.get("ONEATATIME_WAIT", "100"))


def utf8_output():
    """₹, Tamil and "…" must not stop a tool on Windows, where a pipe gets the old code page."""
    for s in (sys.stdout, sys.stderr):
        if hasattr(s, "reconfigure"):
            s.reconfigure(encoding="utf-8", errors="replace")


def try_lock(f):
    try:
        if sys.platform == "win32":
            import msvcrt
            f.seek(0)
            msvcrt.locking(f.fileno(), msvcrt.LK_NBLCK, 1)
        else:
            import fcntl
            fcntl.flock(f, fcntl.LOCK_EX | fcntl.LOCK_NB)
        return True
    except OSError:
        return False


def located(argv, folder="."):
    """[argv] with the full path of a script that lies in [folder]: Windows may be told not to look in the current folder."""
    here = pathlib.Path(folder, argv[0]).resolve()
    return [str(here), *argv[1:]] if here.is_file() else list(argv)


def running_daemons(logs, pids):
    """The ids in [pids] that wrote one of Gradle's daemon logs in the folder [logs]."""
    return {int(m[1]) for f in logs.glob("daemon-*.out.log") if (m := re.fullmatch(r"daemon-(\d+)\.out\.log", f.name))} & set(pids)


def java_pids():
    r = subprocess.run(["tasklist", "/FI", "IMAGENAME eq java.exe", "/FO", "CSV", "/NH"], capture_output=True, text=True, errors="replace")
    return {int(p) for p in re.findall(r'^"java\.exe","(\d+)"', r.stdout, re.M | re.I)}


def start_daemon(gradlew, seconds=120):
    """Best effort: without it the build only starts slower. Windows itself starts the process, so it belongs to no shell."""
    root = pathlib.Path(gradlew).parent
    wrapper = root / "gradle/wrapper/gradle-wrapper.properties"
    version = re.search(r"gradle-([\w.-]+?)-(?:bin|all)\.zip", wrapper.read_text(encoding="utf-8")) if wrapper.exists() else None
    if not version:
        return
    logs = pathlib.Path(os.environ.get("GRADLE_USER_HOME") or pathlib.Path.home() / ".gradle") / "daemon" / version[1]
    if running_daemons(logs, java_pids()):
        return
    # An empty project with this repository's memory settings: its daemon fits the real build, and it is ready in seconds.
    empty = pathlib.Path(tempfile.gettempdir()) / "weave-daemon"
    empty.mkdir(exist_ok=True)
    (empty / "settings.gradle.kts").write_text("", encoding="utf-8")
    if (root / "gradle.properties").exists():
        shutil.copy(root / "gradle.properties", empty)
    line = f'cmd.exe /c ""{gradlew}" -p "{empty}" help -q"'
    script = ("$s = New-CimInstance -ClassName Win32_ProcessStartup -ClientOnly -Property @{ShowWindow = [uint16]0}; "
              "(Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments "
              "@{CommandLine = $env:WEAVE_LINE; CurrentDirectory = $env:WEAVE_DIR; ProcessStartupInformation = $s}).ProcessId")
    r = subprocess.run(["powershell", "-NoProfile", "-Command", script], capture_output=True, text=True, errors="replace",
                       env={**os.environ, "WEAVE_LINE": line, "WEAVE_DIR": str(empty)})
    if not r.stdout.strip().isdigit():
        return print("oneatatime: could not start the Gradle daemon by itself; the build starts it", flush=True)
    pid, end = r.stdout.strip(), time.monotonic() + seconds
    while time.monotonic() < end:
        alive = subprocess.run(["tasklist", "/FI", f"PID eq {pid}", "/FO", "CSV", "/NH"], capture_output=True, text=True, errors="replace")
        if f'"{pid}"' not in alive.stdout:
            return
        time.sleep(0.5)


def main(argv):
    if not argv:
        sys.exit(__doc__)
    argv = located(argv)
    with open(pathlib.Path(tempfile.gettempdir()) / "weave-build.lock", "a+") as f:
        end = time.monotonic() + WAIT_SECONDS
        while not try_lock(f):
            if time.monotonic() > end:
                print("STILL QUEUED: another build is running. Run the same command again.")
                return 75
            time.sleep(1)
        if sys.platform == "win32" and pathlib.Path(argv[0]).name.lower() == "gradlew.bat":
            try:
                start_daemon(argv[0])
            except OSError as e:
                print(f"oneatatime: the Gradle daemon was not started first ({e})", flush=True)
        return subprocess.run(argv, shell=sys.platform == "win32").returncode


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
