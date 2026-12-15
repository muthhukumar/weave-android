# Working on Windows

For a worker, and for the session that starts it, on the Windows PC. Why each rule exists: `LESSONS.md`, section 5.

**Worker**
- Build and test only through `docs/program/tools/t.py`, `oneatatime.py` or `gate.py`, with `python`. A direct `gradlew.bat` call that starts the Gradle daemon and then fails takes the daemon down with it.
- Run builds in the foreground with a command timeout of at least 30 minutes. Never wait with `sleep`.
- Only the gate runs `weaveDocs` and the full `weaveCheck`.
- The first build in a new worktree takes 3 to 5 minutes. That is normal.
- The shell may be PowerShell: use `Get-ChildItem`, not `/bin/ls`, and put longer Python into a file, not into `python -c "…"`.
- For a Python script of your own set `PYTHONUTF8=1`, or Tamil, Hindi and "₹" crash it.
- `magick` and `ffmpeg` aren't installed: `java docs/program/tools/Sheet.java` makes the picture overviews.
- New pictures are only for looking and for the gate. They are recorded again on the Mac.

**Whoever starts the worker**
- `git fetch`, then a worktree with a short name from `origin/weave-0.2`. No `local.properties`: `ANDROID_HOME` is set.
- Set the GitHub no-reply address with `git config --worktree user.email …`. The gate refuses a private one.
  A fresh clone needs `git config extensions.worktreeConfig true` first.
- Start on OpenCode's background service, never with `--standalone`, and only when `opencode api GET /api/session/active` shows no run in that worktree.
  From Git Bash put `MSYS_NO_PATHCONV=1` in front, or the path gets changed.
- The background service keeps the PATH and variables from its own start, and closing the app doesn't restart it. After a change to either, check them with a small probe through the service.
- Nobody types into the worker's session while it runs: that can start a second loop on the same files.
- "The inference service is overloaded": wait, check that the session is idle, continue the same session with the same model.
- Keep the PC awake. The lid and the power button still put it to sleep.

## Removing an old worktree

Only between packages, never while a worker builds. First check that the worktree is clean and its last commit is on origin.

1. Stop the idle Gradle daemon you started: it keeps jars of old worktrees open. The next build starts cold.
2. `git worktree remove <folder>`. "Filename too long" means that Git has forgotten the worktree but left files behind.
3. Look at what is left and check that it has no links. Then delete exactly that folder through a `\\?\` path.
