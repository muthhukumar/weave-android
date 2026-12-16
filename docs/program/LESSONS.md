# Lessons from the Weave 0.2 program

Every problem, optimization and useful fact from running cheap workers (DeepSeek, Muse Ember, SubQ Savant) under Claude, on the Mac and the Windows PC ("the Ally").
Kept on the owner's wish (2026-12-15). It is meant to become a reusable skill later, so write each entry so that it helps in another project too.

**How to keep it up to date**
- After every review, and whenever something costs more than about five minutes: add or change an entry. `lab.py score <ID>` refuses until the package's ID stands in section 10.
- One entry: what happened · what it cost · cause · what fixed it · state. **Open** entries are collected in section 11.
- Numbers are measured unless "about" or "estimate" stands beside them. Don't turn a guess into a fact.
- Change an entry when it stops being true. No keys, names of people, or addresses in here.

More detail: `reports/` (workers' own words) here; `../weave-program/` on the Mac has `reviews/`, `NOTES.md`, `DEEPSEEK-1214.md`, `prompt-lab/` and the worker log.

---

## 1. What made the biggest difference

| Change | Before | After | Sure? |
|---|---|---|---|
| Worker tools, better briefs, default thinking (15 Dec) | 137 and 147 min for an M package | 66 min for an M package (W4-03), pauses included | One package; three things changed at once |
| Two workers on the Mac in place of 4 to 6 | M and L packages 45 to 145 min, about 49 of 144 min in the build queue on average | queue 0 to 2 min | Measured |
| No full check by the reviewer while workers build | one check took 13 min and held four workers up | 3 to 8 min | Measured |
| Reviewer fixes small faults at merge, in place of sending them back | 5 of 11 foundation packages needed a second round | no second round since | Measured |
| Upgraded DeepSeek at max, against the old one at default | 3.9 serious faults per 1,000 lines | 2.0 (four packages) | Model and thinking changed together |
| A whole-brief prompt with numbered notes per package | — | most notes are followed; faults sit where no note was | Judgement |

The bottleneck is seldom the model's speed. In order: waiting for builds, many small test builds, searching, doing a thing by hand that a script could do.

## 2. Where workers lose time, and what fixed it

| What happened | Cost | Fix | State |
|---|---|---|---|
| Long reading and thinking before the first build | 21 to 27 min (W2-01, W1-04) | Rule 24: read in a few big reads, compile a first version early | fixed |
| Many tiny probe tests, output cut off or no answer | 41 builds, 22 min, 11 without an answer (W2-01) | `t.py`: finds the module, waits its turn, prints failures with their line | fixed |
| Finding out what is on the screen in a test | part of the above | `weaveProbe()` (words, place, lines, what Android says), `weaveFrames(n) { }` for motion | fixed |
| Breaking the code by hand to prove tests | 20 to 35 min; about 50 builds in W2-02 | `prove.py breaks.txt`, about ten, once, at the end | fixed |
| Building picture overviews with own scripts | 15 to 25 min (workers' estimate) | `Sheet.java <Name>`, `--changed` for old beside new | fixed |
| Looking into library jars, decompiling | 39 lookups, 19 min (W1-04); 12 and 6 (W2-01) | `libsrc.py "<regex>"`: sources unpacked once | fixed |
| Full check run by the worker, then again by the gate | 4 to 18 min a package; the brief asked for it | The gate is the only full check | fixed |
| Finding known test facts again | 5 to 25 min each | Rule 28 in the component notes: add every new one there | fixed, grows |
| A test of its own looped for ever | 13 min (W1-04) | Nothing automatic yet; `t.py` should stop after a time limit | **open** |
| A generic key that only crashes at runtime (`WeaveTabPager`) | 20 min (W4-03) | Said in the KDoc: keys must fit in a `Bundle` | fixed |
| A needed part lacks an option, so the worker builds a private copy | 30 min (W4-03) | `WeaveTopBar(titleAlpha)`. Before a dispatch, check that the parts can do what the brief asks | fixed, habit |
| Test pixels taken for dp | 25 min (W4-03) | Rule 28 | fixed |
| Writing state while composing: "Compose did not get idle" | 15 min (W4-03) | Rule 28 | fixed |
| Size of a picture cell not said | 10 min (W4-03) | Rule 28: 328 x 608 dp usable | fixed |
| Many rewrites of its own without a stop | 255 min for an S package (W1-07) | Ask for a first whole version, then a list of faults | judgement |

**Ask the worker.** Two workers named the same losses the logs showed. Every report now has "What slowed me down"; the gate refuses a report without it. Read it first and fix the causes before the next dispatch.
| Back in a module without the Back library; the worker built its own through Android's window | 35 min (W4-02) | The module has it now. Before a dispatch, check the libraries the brief needs | fixed, habit |
| A contract name was taken by a private class elsewhere | part of 4 builds (W2-07) | Search the code for new names when writing a brief | habit |
| The first gate failed on unused imports after the long steps | 5 min (W2-07) | `gate.py` runs the quick architecture rules first | fixed |
| `Sheet.java` deleted the other component's overviews | seconds, twice | It clears only its own | fixed |
| `t.py --record` failed when a catalog test was among the names | one lost run | It records only where a module has pictures | fixed |
| A switch refused focus, a text field crashed at the test's end, the focus picture showed another field's error | 8, 5 and 6 min (W2-07) | Rule 28 | fixed |
| A new gate step ran before the docs were generated: each package with a new component fails once | 15 min (W4-04), caught for two running workers | Order fixed, with a test. Try a change to a shared tool on a case with a NEW component before workers get it | fixed |
| Error pictures: the fields weren't attached when the test validated | 25 min (W4-04) | Wait until `form.fields` isn't empty; in rule 28 | fixed |
| The package text put `title` before `modifier`; the architecture rule forbids that | first gate failed: 5.5 min (m), the worker guessed 15 (W4-05) | Check a brief's signatures against the rules; run `t.py WeaveArchitectureTest` before the first gate (35 s). In rule 28 | fixed |
| Bounds in dp under a forced window size were wrong; a dialog's field wasn't found by its label; "Connect" right after "Disconnect" was ignored | one run each (W4-05) | Rule 28: raw pixels from `boundsInRoot`; the label is hint text; wait out the double tap | fixed |
| `onLongClick` played a second haptic | one try (W4-05) | Rule 28: Compose plays its own long-press haptic. It belongs in the KDoc of `WeaveAction` too | half fixed |
| Workers can't measure time: their minutes are about two to three times the real ones | — | Minutes come from the log; the report asks only for tries (changed 15 Dec) | fixed |
| `WeaveEqualWidthRow` can't be measured by a parent that asks for its size; the worker wrote its own | two tries (W1-09) | Give it intrinsic sizes in foundation | **open** |
| An old test broke, so the worker wrote a private copy of a library helper to keep it green | two tries (W1-05) | The test was wrong. Say in the brief: when an old test stands in the way, report it, don't build around it. In rule 28 | fixed |
| Six pictures named "focus" showed no ring, and the report said they did | found by the PC's reviewer (W1-44) | It was a real bug in every text field: an interaction source forgets a focus that came before anyone listened. Fields now use `onFocusChanged`; an architecture rule forbids the old way; the gate fails when a focus picture equals one without focus | fixed |
| The first gate on the PC rejected files of merged packages | 3 min (W1-44) | `origin/weave-0.2` was older than the package's base. `git fetch origin` before each start | fixed |
| 13 of 23 `t.py` calls failed, six or more by compile errors | about 11 min, estimated (W1-44) | Tests and code written in large pieces. Say in the brief: compile early, one file at a time | fixed |
| `t.py --record Class` records all pictures of the class | about 10 min (W1-05) | `--record Class.test` records one test; now in the help | fixed |
| A hint that came later popped in, so the worker built its own list with motion | 2 tries (W1-46) | `WeaveForEach` does exactly that and wasn't in the brief. Name the part in the notes | fixed |
| After a change of the lifecycle with a stopped clock, the effect is cancelled only with the next frame | 2 tries (W1-46) | In rule 28 | fixed |
| A chip with a count wasn't possible, so the worker drew it by hand in two files, with its own touch target and size rules, about 100 lines twice | 3 tries (W2-24) | `WeaveChip(count)`; `WeaveChipRow` answers for its natural size. Before a dispatch, check that the parts can do what the brief asks (second time after W4-03) | fixed |
| 38 to 57 small test runs a package | 17 to 20 min each package, plus the thinking between them (m: W1-05, W1-09, W2-24). W1-46 needed 15 runs and 40 min in all | Whole first version, compile, then all tests together and fixes in batches | proposed to the owner 15 Dec |
| A fix to the fields changed their focus pictures, and the orchestrator didn't re-record them: W4-08's final check failed on 24 pictures that weren't its own | about 10 min of the worker and a BLOCKED report | After a change to a shared part, run and re-record ALL picture tests of that part before the next brief is cut from that commit | rule for the orchestrator |
| An announcement on a box of 0 dp: no test noticed that Android never offers it (W4-07, and W4-04 before it) | two faults | `assertWeaveA11y` fails on a live region without a size | fixed |
| Two workers: "the brief is cut off when I read it" (88 KB in one read) | 2 tries each | the brief's first line says to read it in parts of 300 lines | fixed |
| Back, tapped only at rest and with reduce motion (W4-07) | one real fault: Back in the middle of a page turn left the app | rule 28: press Back and tap once in the middle of every transition | in the notes |
| I merged a new accessibility rule after running only the tests near it (W4-07); the next worker's gate failed on three tests elsewhere | 1 worker ended BLOCKED, though its own work was done | a new rule in a shared check needs the full check before the next worktree is cut | habit |
| The catalog had no picture plugin, so `t.py --record` wrote nothing and said nothing (W5-04) | 4 tries and a workaround in two tests | the plugin is applied in `catalog/build.gradle.kts` | fixed |
| W5-05 (guide, PC): two samples broke when used, though all compiled | a fix round | samples are rendered and tapped twice by a test, not only compiled | in the fix round |
| W5-05: six false sentences in spite of a table of checked claims; the worker had chosen which claims to check | a fix round | every sentence with "only", "already", "never", "always" or "keeps" needs a source line | in the fix round; put it in every brief that writes docs |
| W5-05: a rewrite dropped true install steps | part of the fix round | when a page is rewritten, the report lists each removed paragraph and why | for the next doc package |
| PC: first Gradle run silent for 5.5 min; a long heredoc lost its end; the brief says `python3`, Windows has `python` | some minutes | say so in the PC brief; write files with the write tool | note for PC briefs |
| The optimised release build was broken for days and no check noticed: one private class name in two modules, same package | would have hit every app at the 0.2 release | architecture rule "no two modules declare the same class"; a full check before a merge now also runs `:catalog:assembleRelease` | fixed |
| A test of a dialog or popup with a still clock passed without the window ever opening (my own, W3-07) | false comfort for two tests | after each frame also `waitForIdle()`, and assert once that the window is really there | in the notes |
| Tests pressed Back on the activity while a form (a window of its own) was open (W5-01) | hid a needless second "Discard?" dialog and a wrong "library fault" in the report | Back goes to the top window: `ShadowDialog.getShownDialogs().last { it.isShowing }` as in `WeaveFormScreenTest` | in the notes |
| Generated docs went stale after the reviewer edited a guide page (W5-01) | one full check, 6 min | run `weaveDocs` after every edit under `docs/`, before the check | known |
| W5-05: the install code on a page threw when a variable was unset, though the gate passed | would have broken the first app that copied it | `text` blocks are never compiled: take them from the app template, or run them once in a throwaway Gradle build | found by the PC's reviewer, fixed |
| W5-05: 3 of 21 samples failed accessibility, one could never send a password reset, one had a field that took no text | a review round | every sample test calls `assertWeaveA11y`; a sample with modes is tapped through every mode | done for the guide |
| W5-05: snackbar tests and swipes took about 8 runs | about 6 min | hold the test clock while a snackbar shows; swipe the row, well past the width of its text | known facts |
| `python3` in a brief doesn't exist on the PC | small, at every command | briefs for the PC say `python` | for the next PC package |
| A picture of a focused field showed the cursor or not by how many themes were drawn before it: removing Tide changed five | Blink off in the picture helpers (`LocalCursorBlinkEnabled`); a test with its own `setContent` must set it too. Look at re-recorded pictures: a green check only says they match themselves | | |
| Pictures of the dated list held the real weekday ("Sunday"): recorded on 15 Dec, they failed on 16 Dec and stopped the 0.2.0 release check | one full check, 4.5 min | Give a picture a fixed day (`LocalDatedListToday`, `LocalWeaveToday`). A green check on the day of recording proves nothing about tomorrow | fixed; no automatic check yet |
| `didOverflowWidth` is true for a whole, centred one-line label | Compare the line's own width with the room it had | | |

## 3. Builds and queue

- One Gradle build nearly fills the Mac. `buildq` gives two slots for all projects; "STILL QUEUED" (exit 75) means: run the same command again. `buildq stats` shows the waiting.
- A worker's small test build takes 8 to 12 s when nobody waits. Slow builds were a queue problem, not a "too many modules" problem.
- Half of a package's time was building and waiting with 4 to 6 workers, so a faster model alone would have changed little.
- Put several edits into one run. Run only your own tests while working.
- The picture check let 1 % of the pixels differ. It hid a header 4 px too high and icons 1 px off, and led workers to "pictures unchanged". Now exact on the Mac; other machines keep 1 % because text renders a little differently there.
- `build-logic` has no toolchain resolver, so a machine without JDK 17 fails instead of downloading it. **Open.**

## 4. Shell and environment

| What happened | Fix | State |
|---|---|---|
| `ls` was `eza`; it hung 10 min when standard input was a socket | Removed. Scripts and agents use `/bin/ls` | fixed |
| `cd` was `zoxide`: a wrong path silently jumped into another project with exit 0 | Normal `cd`; `z` and `zi` stay for people | fixed |
| `cat` was `bat` | Normal `cat`; no failure had been seen | fixed |
| Java, Android and tool paths only in the interactive shell | One file, `~/.config/shell-env.zsh`, read by every zsh | fixed |
| Keys from `secrets.env` in every terminal, so in every worker too | `with-secrets COMMAND`; terminals don't load them. One key still comes from a login job for desktop apps | mostly fixed |
| An environment file that every shell reads puts its folders before a virtualenv's | Guard variable: child shells keep the PATH they were given | fixed |
| zsh: `--include=*.kt` without quotes, empty globs: "no matches found" | Quote patterns | habit |
| The wrong `git` editor waits for ever | Agents already get `GIT_EDITOR=true` | no problem |

Agents inherit a person's shell comforts. Aliases that replace a standard command are the dangerous ones: they change output, wait for a terminal or succeed wrongly.
Claude sessions load the interactive shell; OpenCode's workers don't. After a change, open sessions keep the old setup until restarted.

## 5. Windows PC (the Ally)

From the PC's own Claude session, which read its transcripts and the OpenCode and Gradle logs (14 and 15 Dec). (m) measured, (e) estimate, (g) guess.
What a worker there must know stands in `WINDOWS.md`; this is the history.

**Setup**

| What happened | Cost | Cause and fix | State |
|---|---|---|---|
| Every Gradle test process crashed at start ("Could not find or load main class Files\Git\cmd") | one lost run, 6.9 min (m), and a workaround on each run | stray `"` after the dotnet entry in the system PATH; the owner removed it, and the whole dotnet entry went with it | fixed; dotnet entry still missing, harmless for Weave |
| Programs already running keep the old PATH | about 5 min (e) | OpenCode's background service survives closing the app. Ask the service with a small probe in place of restarting things | fixed |
| Needs JDK 17 to build and 21 for the tests | first baseline failed | both installed | fixed |
| "copy local.properties", but there is none | checked again in two setups | the PC uses `ANDROID_HOME` | fixed in `WINDOWS.md` |
| 388 MB free while only configuring | no builds at first | 14.7 GB after a graphics memory change. Heap 2560 MB, 2 workers, not parallel, Kotlin in-process, in the user's `gradle.properties`. Lowest free since: 3.4 GB (m) | works |
| Sleep | none seen | a background process asks Windows to stay awake. It can't stop the lid or the power button | works |
| GitHub refused a push, two commits had the private address | one refused push, about 5 min of rewriting (e) | no-reply address per worktree; the gate refuses a private one | fixed in worktrees; the PC's main checkout has the private address again, **open** |
| Path tests compared text with `/` | WIN-1: 10 min, 1 round | `invariantSeparatorsPath` | fixed |
| Pictures differ by 1 colour step in 4 to 7 pixels | — | record on the Mac only | habit |
| Line endings, long paths, file locks, disk | nothing seen | `core.autocrlf=false` in the clone, short worktree names | no problem |

**Gradle**

| What happened | Cost | Cause and fix | State |
|---|---|---|---|
| Daemon gone after a failed build | 20 times, about 9 min (e) | OpenCode ends every process a failed command started, detached ones too. `oneatatime.py` starts the daemon through WMI (breaking out of the job is refused). Failing builds 38 to 42 s before, 10 to 12 s after (m) | fixed in the tools; a direct `gradlew.bat` that starts the daemon and then fails still loses it |
| Cold against warm | 14.3 s and 3.7 s for a trivial build (m); first build of a new worktree 3.5 to 4.5 min (m) | a new worktree pays once | **open**: build it once while the worker reads |
| Full checks | 14.2 and 15.8 min; gates 4 to 12 min, 27 s when nothing changed (m) | — | reference |
| Building and waiting | 64 of 91 min, 62 of 95, 51 of 123 (m) | many small runs of 30 s to 4 min | partly fixed (`t.py`) |
| Two workers wait for each other | 6 queued answers, about 10 min (m) | one build at a time is right for this PC | works |
| First gate failed on the catalog's lint | 3.8 min and the fix (m) | run `:catalog:lintDebug` with the demo tests | **open** idea |
| A check "passed" from the build cache | one more run | `--rerun` when the run itself is the proof | known |

**Shell**

- `gradlew.bat` "not recognized" (9 times): the worker inherited a setting from Claude Code's shell. The tools use the full path; by hand `.\gradlew.bat`.
- Python on Windows reads and prints cp1252: Tamil, Hindi and "₹" crashed the gate and scripts. `PYTHONUTF8=1`, and UTF-8 in the tools.
- PowerShell misreads a Python one-liner with nested quotes: put it in a file. No `/bin/ls`, `magick` or `ffmpeg`.
- Git Bash rewrites API paths such as `/api/session/active`: `MSYS_NO_PATHCONV=1`.

**OpenCode**

- Two loops in one session (W2-15): 78 min side by side, 195 of 454 steps from the second, 18 failed edits after it began and none before (m). The worker ran with `--standalone` on a server of its own, the app uses the background service
  and didn't know it was running, so a typed "Continue" began another. Now: background service, and a look at `GET /api/session/active` before a start. What a typed message does now is untested.
- Both loops ran the final gate at once. `gate.py` refuses a second one in the same worktree.
- `POST /api/shell` runs a command in OpenCode's shell without a model: test tools and environment that way before a worker needs them.
- The end of `opencode run` doesn't prove that the session is idle. Ask the active list before continuing after an overload.

**Workers there**

- Polling with `sleep`: 30 commands, 15.8 min, mostly beside a running build (m). Forbidden since; none in W2-07 so far.
- One test in four calls in a row over 11 min: ask several questions in one probe.
- "0 of the first 15 builds passed" looked alarming but was intended: tests first, and probes that fail to print values.
- Guessed file paths: 2 and 4 times. Exact paths in the brief help.
- A note with two readings was read the other way (`max` with or without the "+N" tile). Put numbers in the example: "9 people, max 4: 4 faces and +5".
- Only about five rows fit on a picture at 200 %.
- W4-05 against W2-07 on the PC: 13 test runs instead of 36, 37 min of builds instead of 53, after writing all three screens first and testing several classes at once (m). `prove.py`: 39 s a break against 65 (m). First file only after 24 min, because of 77 reads: a list of the parts to use, with signatures, could shorten that (g).
- One daemon served two packages (m); it holds about 2.4 GB between them.
- `git worktree remove` stopped halfway ("Filename too long", paths up to 304 characters), a few minutes (e): Git forgets the worktree but leaves most files. And the idle Gradle daemon keeps jars of old worktrees open (`lint.jar`), so the folder can't be deleted. How to clean up stands in `WINDOWS.md`.
- Of ten doubts about W4-05, eight led to a change.
- Of 14 suspicions the PC's session wrote down about W2-15, 7 were right. Such a list is worth its few minutes.

W5-05 on the PC in numbers: round 1 took 60 min (12 `t.py` runs, about 10 min, 8 failed; one gate, 21.5 min); round 2 had 15 `t.py` runs (about 12.5 min) and a 16.7 min gate. The same gate run later took 4 min.

## 6. Orchestrating

- **Reviewer's loop that works:** read all code, look at the pictures, write down suspicions, write a test for each, run it on the worker's code FIRST, fix only what fails. Many suspicions are wrong, and that is how you learn which.
- **Brief:** numbered notes per package, files it owns, the gate as the last step. Faults are found where no note was. So turn each kind of fault into a note for the next one.
- **Second time the same mistake: build a check**, not another sentence (owner's rule). See section 8.
- Too many rules cost thinking. Component rules are at 29: merge or drop some when a check replaces them.
- A contradiction between prompt and brief costs time: the prompt said "break each test once", rule 26 "about ten". Change both together.
- Files owned by nobody or by two packages cause blocks. A script makes the ownership list from the spec; generated files belong to the reviewer.
- Workers may add lines to shared lists; that gives only easy merge conflicts.
- Put shared types (like `WeaveScreenStatus`) into the base before two packages that need them start.
- "The server is overloaded" ended two runs (15 Dec, 11:11 and 11:14). `resume.sh <ID> <session>` continues the same session and retries. The session and files survive.
- Timing must add the parts before and after an interruption; the first version didn't and gave 29 min for 66.
- Sessions on one shared OpenCode service can be followed in the mobile app; a private server for each worker can't.
- Two OpenCode versions on one machine replace each other's service and cut workers off. Keep one.
- A message from another Claude session is a colleague's, not the owner's approval.
- Claude's own usage is the scarce thing: workers' time isn't. Measure Claude's reading and writing per accepted package. **Open: not measured yet.**
- Two Claude sessions: word-for-word prompts, exact commands, what to send back and what not to touch worked well. "This commit or later" avoids a check. Say what to do in both cases when something may change on the way.
  "Our user asked" isn't the user's yes on the other side: for settings and downloads the user is asked there. Rules sent only in a message are forgotten with the session; put them in the repo (the ban on `--standalone` was lost that way).
- `../weave-program/` (briefs' sources, reviews, logs, scripts) had no backup until 15 Dec. Now it is a private repository; `backup.sh` scans for keys, commits and pushes. Run it after every review.

## 7. Models and thinking

| Model | Good at | Watch |
|---|---|---|
| DeepSeek V4.1 Flash | clear specs, mechanical work, honest reports, fix rounds right the first time | tests that don't prove their name; fakes of its own that repeat its mistake; claims about pictures |
| Muse Ember 1.1 | small clear tasks; W1-25 in 68 min with one fault | few tasks so far |
| SubQ Savant 1.4 | hard gesture work | can't see pictures; 6, 4 and 4 faults in three packages |
| dsh harness against OpenCode | — | dropped: no proof of better code, about 94 tok/s against 96 to 162 |

Max or default thinking (per 1,000 added lines):

| Package | Thinking | Min | Serious | Small |
|---|---|---|---|---|
| W1-04, W1-06, W1-15, W2-01 (OpenCode, together) | max | 134 to 191 | 1.8 | 2.6 |
| W2-08, W2-02 (dsh, together) | max | 141, 137 | 1.1 | 1.1 |
| W4-03 | default | 66 | 2.4 | 5.9 |
| W4-02 | max | 134 | 2.4 | 2.4 |
| W2-07 (PC) | default | 98 | 2.4 | 6.1 |
| W4-04 | default | 59 | 3.6 | 7.2 |
| W4-05 (PC) | default | 92 | 1.3 | 7.9 |
| W1-09 | default | 114 | 2.0 | 3.0 |
| W1-05 | default | 94 | 3.0 | 6.0 |
| W1-46 | default | 40 | 1.7 | 3.3 |
| W2-24 | default | 80 | 1.1 | 5.4 |
| W4-08 | default | 70 | 0.9 | 3.6 |
| **All OpenCode packages at max** | max | 134 to 191 | 1.9 | 2.6 |
| **All nine scored at default** | default | 40 to 114 | about 1.9 | about 5.4 |

Result on 15 Dec, few packages and of different kinds: serious faults are about the same, default leaves about twice as many small ones and needs clearly less time. The review finds both kinds, so default stays. Count per 1,000 lines, not per package.
Prompt variants (friendly, strict, examples and so on): under five tasks each, so no result yet.

## 8. Mistakes that came back, and the check that stops them

| Mistake | Seen in | Check |
|---|---|---|
| Wrong final commit, code changed after the checks | P0-02, P0-03 | `gate.py` stamps the commit |
| `BoxWithConstraints` in a component crashes under intrinsic measuring | W1-04, W2-08 | architecture rule |
| Unused import only used in KDoc reported as unused | reviewer's own rule | rule accepts `[Name.member]` |
| A double tap undoes itself | W2-15, W1-14, W1-15 | rule 29; no automatic check. **Open** |
| A row squeezes its last button | W2-02, W1-02, W1-14 | rule 29; no automatic check. **Open**: a lint for buttons in a plain `Row`? |
| "Looks fine" about a picture that shows a fault | W1-19, W1-08, W1-06, W1-18, W4-03 | rule 28; no automatic check. **Open**: the gate could report cut words from `weaveProbe` |
| Not mirrored right to left | W1-36, W1-11, W1-17, W1-07 | rule 14; no automatic check. **Open**: lint for `place(` in components |
| Caller's `modifier` on an inner element or applied twice | P0-09, W1-07 | brief note; no automatic check |
| A test name that claims more than it tests | P0-02, P0-03, W1-14, W1-36 | no reliable check; the reviewer probes |
| KDoc that isn't true | W1-08, W1-18, W1-12, W2-20 | rule 18 |

## 9. What to test that workers forget

Large text (200 %) on 320 dp. A header or text taller than the window. A drag that starts on every part of the screen. A finger that interrupts an animation, and one that comes back.
Two quick taps. A caller that answers late, refuses, or never answers. Very large input (24,000 letters, 100,000 characters). A parent that asks for intrinsic size. Right to left.
Uneven content: one long and one short label. Rotation while something is half scrolled. The phone asleep for an hour. Held keys. Nested clickable things. Keyboard focus on every button.
Indian phone numbers, rupee amounts, Tamil and Hindi vowel signs. What Android's accessibility node says, not what Compose's tree says. Old and new words both read during a cross-fade.
The caller's own list keys against the component's. A control that is still visible but hidden from TalkBack.

Ask Android what it offers (`isVisibleToUser`, or `weaveProbe`: NOT OFFERED): a property in Compose's tree proves nothing. `weaveHidden` hid one node and not its children, in the whole library, until 15 Dec.

Test traps: a fake with the wrong sign hid a dead feature (P0-11); `contains(Focused)` is true for an unfocused node; "screenshots unchanged" says nothing about a state without a screenshot;
a test run that finds no test looks like a pass (use full names); a node that isn't placed is still in Compose's test tree.

## 10. Log by package

One line each; details in the reviews. Faults are serious + small.

| Package | Worker | Min | Faults | What it taught |
|---|---|---|---|---|
| P0-01 to P0-11 | DeepSeek, old | 20 to 90 | 0 to 10 | exact briefs give clean results (P0-04, P0-05); fakes hide faults (P0-11) |
| W1-01, W1-02 | DeepSeek, old | 45, 47 | 2, 1 | hard cuts where motion was expected |
| W1-07, W1-08 | DeepSeek, old | 255, 145 | 7, 10 | gestures and late callers need notes |
| W1-11, W1-12, W1-14 | DeepSeek, old | 83, 131, 44 | 3, 3, 2 | test uneven content |
| W1-17, W1-19, W1-35, W1-36 | DeepSeek, old | 119, 72, 57, 70 | 6, 4, 0, 6 | Indian text and numbers; quadratic scans |
| W1-25, W1-18, W2-20, WIN-1 | Muse Ember | 68, 91, 95, 10 | 1, 4, 5, 0 | good on small clear tasks; PC can carry packages |
| W1-10, W1-16, W1-34 | Savant | 172, 123, 94 | 6, 4, 4 | check its pictures yourself |
| W1-04, W1-06, W1-15 | DeepSeek 1214, max | 191, 134, 160 | 3, 2, 8 | large input, intrinsic size, keyboard insets |
| W2-08, W2-02 | DeepSeek 1214, max, dsh | 141, 137 | 1, 3 | same crash twice became a rule |
| W2-01 | DeepSeek 1214, max | 147 | 2 | its second pass found 4 of its own faults; 41 probe builds |
| W2-15 | DeepSeek 1214, max, PC | 123 | 5 | two loops in one session; double tap undoes itself |
| WIN-2 | the PC's Claude session | — | 0 | daemon kept alive, UTF-8, address check |
| W4-03 | DeepSeek 1214, default | 66 | 7, 1 more found later | half the time; header ignored drags; hero controls hidden from TalkBack (found while changing the title) |

| W4-02 | DeepSeek 1214, max | 134 | 6 | the brief's wording ("only after Loading") made a fault: write the purpose, not only the rule; a module without a needed library can't be fixed by the worker |
| W2-07 | DeepSeek 1214, default, PC | 98 | 7 | restore state twice in tests; the PC session's list of doubts was right in most points; check contract names against the code |
| W4-04 | DeepSeek 1214, default | 59 | 3 | a guard that undoes changes can't tell the app's own change from an unwanted one; a helper that many trust (`weaveHidden`) had never been checked against Android |
| W4-05 | DeepSeek 1214, default, PC | 92 | 7 | three screens with one setup share one fault: put shared setup into one function. A part's fault (`WeaveSegmented` at 200 %) was hidden by swapping the part in the picture: show it and report it |
| W1-09 | DeepSeek 1214, default | 114 | 5 | a part that takes over a duty (insets) from its callers must be tested with them, and inside itself; test a "hidden" thing by what the neighbours get, not only by where it is |
| W1-05 | DeepSeek 1214, default | 94 | 3 | between typing and the next composition a callback sees old text: test "commit a word and press the key" without a frame between. Its own second look found four real faults |
| W1-44 | DeepSeek 1214, default, PC | 100 | 5 | a focus set at the start isn't shown; a full code replaced by another; a hidden live region is silent; a chain of springs waits at each stop. The reviewer on the PC found all of these by reading |
| W1-46 | DeepSeek 1214, default | 40 | 3 | try small inputs on an estimate ("Ab1!" was Good); "typing on never makes it weaker" needs a doubled password as a test |
| W2-24 | DeepSeek 1214, default | 80 | 6 | key rows by what stays the same, not by the whole item: a new count took the focus away; `bringIntoView` scrolls the page as well; `weight` in a row that scrolls gives nothing; a dp gap between words doesn't grow with the text |
| W4-08 | DeepSeek 1214, default | 70 | 5 | `loading` alone, never with `enabled = false`: it greys the button and hides the spinner; a page in `AnimatedContent` gets the values of ITS state, not of the new one; an error above the fields must be scrolled to; a status line for errors wraps, is live, and is never cut |
| W4-09 | Muse Ember 1.1, max | 21 | 3 | a minimum height taken from `onSizeChanged` comes one frame late: the page jumps; take it while measuring. `delay` stands still while the phone sleeps: read the wall clock at least every second. Slots belong to the page that shows them, like its words |
| W4-07 | DeepSeek 1214, default (PC) | 135 | 8 | Back and the dots go by the page that is headed for; a saved "already shown" must not outlive the process; Android can refuse a permission without any dialog; the PC's Claude found the two worst faults itself with a throwaway test |
| W1-Z | Muse Ember 1.1, max | 14 | 0 | a clean-up with a compiler as guide is ideal for Ember; name the exact function in the brief (`LazyListScope.weaveGroup`, not "Modifier.weaveGroup") |
| W5-04 | Muse Ember 1.1, max | 36 | 6 (+3 in older parts) | flows find faults that single screens don't: Back swipe over a lock, edits during a sync, rotation in the middle of work; a worker's remark about another part (Markdown links) was right, so check each one |
| W3-07 | SubQ Savant 1.4, max | 121 | 4 | close in the first frames after opening is the test that finds stuck windows; its own list of troubles with windows (bounds across windows, `absoluteOffset`, several roots) is worth reading before the next overlay |
| W5-01 | Muse Ember 1.1, max | 48 | 7 | look at what leaves: a screen that reads "the open item" turns into something else once it is gone; empty the list and rotate; walk every mode of a template (forgot password), not only the main one |
| W5-05 | SubQ Savant 1.4, max (PC) | 54 (round 2) | 4 (+7 by the PC's reviewer) | a second reader on the other machine found the broken install code; a length cap must leave out pages with several samples |
| W4-06 | Muse Ember 1.1, max | 43 | 8 (+1 in WeaveListScreen) | a page under the keyboard: scroll its last row clear of it; paging: the last page, rows before their loadState, a new search while a page is on its way; a live region that gets the same words says nothing |

## 11. Open ideas, best first

1. ~~Put `../weave-program/` into a private Git repository~~ Done 15 Dec.
2. `t.py` stops a test after a time limit and says which one hung.
3. The gate lists words that `weaveProbe` finds cut or squeezed in the package's own pictures or demos.
4. Lint for `place(` in place of `placeRelative(`, and for several buttons in a plain `Row`.
5. Measure Claude's usage per accepted package, since that is the scarce thing.
6. Fewer component rules: drop those a check now covers.
7. A toolchain resolver in `build-logic`.
8. Start scripts for the PC are in the repo (`pc-start.sh`, `pc-resume.sh`): active session check, start, overload. They don't make the worktree or set the address, and going on after an overload has never run for real.
9. Build a new worktree once while the worker reads its brief: hides up to 3.5 to 4.5 min on the PC (guess).
10. ~~Gradle's configuration cache~~ It is on.
11. An antivirus exclusion on the PC might speed builds up (guess). It lowers protection, so only the owner decides.
12. A skill from this file when 0.2 is finished.
13. Merge finished work into the next one before judging it: three of W4-05's tests caught W1-09's scaffold.
14. Library faults seen from W4-05: `WeaveMarkdown` links have no role or name for TalkBack, `WeaveSegmented` cuts its labels at 200 %, `WeaveListRow` has no switch for the whole row.
- `WeaveButton` has no slot for an app's own picture before the label (W4-08 drew the provider button itself), and cuts its label at 200 %.
- `WeaveAuthScreen` has no callback for "Open email app" after a reset.
- Testing Done on a password field: `performImeAction()` refuses it; focus the field and send `EditorInfo.IME_ACTION_DONE` through the view's input connection. A field's label is HintText, not Text (W4-08, 40 min together).
- `WeaveCountdownText`'s test clock is internal to `components`, and it has no `onFinished`: a template can't picture a running countdown (W4-09).
- `prove.py`: rerun only the breaks that weren't caught (W4-07 ran all three times, 18 min). `gate.py`: check that the picture sets a report names exist.
- Texts that are fixed English in templates: "Skip", "Page 2 of 3", the denied and granted sentences of `WeavePermissionScreen`, the titles of `WeaveAuthScreen`'s links. Parameters would be needed for other languages (W4-07, W4-08).
- A picture may be cut at the edge of something that scrolls; ask for one scrolled to the end instead of shorter sample text.
- `t.py --record` should fail when no picture was written.
- `WeaveSyncIndicator`: at 200 % text "Sync failed · Retry" is cut before "Retry". `WeaveListScreen`'s offline banner has no place for "Updated 12m ago". `WeaveListRow` has no way to make the whole row a switch, so two places copy the same 40 lines. `WeaveSettingsScreen`'s search is as wide as a tablet while its rows aren't (W5-04).
- `components.json` misses public types that aren't components (`WeaveSnackbarResult`): a worker can't know that they exist (W5-05).
- The app template (`android-app-template`) is behind: its README and the comment at the top of `settings.gradle.kts` say to put the token in `~/.gradle/gradle.properties`, which the code below warns against; `weaveVersion` is 0.1.0; the local build doesn't substitute the new `templates` module. To fix when 0.2 is released; needs the user's yes.
- `WeaveSearchField` (read-only): a way to show a filled value; the closed `WeaveSearchBar` shows the query in placeholder grey. A chosen `WeaveChip` on a raised ground (popover, dark Northstar) has the colour of the ground and only its text tells it is chosen (W3-07).
- The catalog's bottom bar cut "Components" and "Templates" on a phone: now "Parts" and "Screens" (owner). `WeaveNavBar` with five tabs has room for about eight letters each.
- An Undo snackbar covers the bottom action bar of the next screen for its eight seconds (records flow, W5-01).
- `onNodeWithText` finds a highlighted suggestion row twice (the row and its text): use the `weave-suggestion-N` and `weave-scope-N` tags (W4-06).
- Grouped loading rows are solid blocks over the whole row (list and search screens): the owner may want lines of text instead.
- Show an app's own theme over every component: the catalog shows only Northstar and Quill, so a theme made with `newTheme` can be judged only in its app.
