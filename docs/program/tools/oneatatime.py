#!/usr/bin/env python3
"""Runs a command while no other one started this way runs on this machine (for a PC without buildq).

  python docs/program/tools/oneatatime.py gradlew.bat :components:testDebugUnitTest

Waits up to 100 seconds for its turn, then prints STILL QUEUED and exits with 75: run the same command again. The lock
belongs to the process, so a killed build never leaves it behind.
"""
import os, pathlib, subprocess, sys, tempfile, time

WAIT_SECONDS = float(os.environ.get("ONEATATIME_WAIT", "100"))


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


def main(argv):
    if not argv:
        sys.exit(__doc__)
    with open(pathlib.Path(tempfile.gettempdir()) / "weave-build.lock", "a+") as f:
        end = time.monotonic() + WAIT_SECONDS
        while not try_lock(f):
            if time.monotonic() > end:
                print("STILL QUEUED: another build is running. Run the same command again.")
                return 75
            time.sleep(1)
        return subprocess.run(argv, shell=sys.platform == "win32").returncode


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
