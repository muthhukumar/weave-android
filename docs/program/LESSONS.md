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

| What happened | Cost | Fix | State |
|---|---|---|---|
| The Gradle daemon died with every failed build in OpenCode's shell | a cold start each time | `oneatatime.py` starts it apart; four failing runs in a row (65, 15, 27, 14 s) kept one daemon | fixed |
| A message typed into the worker's session in the desktop app started a second loop on the same files (W2-15) | unclear, changed files under the first loop | Never type there. Check for an active run before a start | habit |
| Waiting with `sleep` in a loop | unclear | Builds in the foreground, long command timeout (30 min) | fixed |
| The full check run twice | one full check there takes 14 min | Only the gate | fixed |
| `gate.py` crashed on Tamil and Hindi text in a diff | one failed gate | UTF-8 everywhere in the tools | fixed |
| Paths with `\` broke the checks | — | WIN-1: 13 files, 6 tests | fixed |
| Needs JDK 17 to build and 21 for the tests | first baseline failed | Both installed | fixed |
| 388 MB of free memory while only configuring | builds impossible at first | 14.7 GB after a graphics memory change; heap 2.5 GB; one build at a time | fixed |
| A stray quote in the system PATH | — | Only the owner can fix it | **unknown** |
| Pictures recorded there differ by 1 colour step in 4 to 7 pixels | — | Record on the Mac only; after a merge record again | habit |
| The worker's git address | — | `git config --worktree` with the no-reply address; the gate refuses a private one | fixed |
| The PC may sleep | stops the run | Its session keeps it awake; tell it before a package | habit |

`libsrc.py` there: 92 s and 27 MB the first time, 3 s afterwards. `Sheet.java` and `prove.py` work there too.
*The Ally's own list has been asked for and will be added here.*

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
- `../weave-program/` (briefs' sources, reviews, logs, scripts) is in no Git repository, so it has no backup. **Open.**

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

Undecided until W4-02 (max) and W2-07 (default) are reviewed. Count per 1,000 lines, not per package.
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

## 11. Open ideas, best first

1. Put `../weave-program/` into a private Git repository (backup, and the PC could read it).
2. `t.py` stops a test after a time limit and says which one hung.
3. The gate lists words that `weaveProbe` finds cut or squeezed in the package's own pictures or demos.
4. Lint for `place(` in place of `placeRelative(`, and for several buttons in a plain `Row`.
5. Measure Claude's usage per accepted package, since that is the scarce thing.
6. Fewer component rules: drop those a check now covers.
7. A toolchain resolver in `build-logic`.
8. A skill from this file when 0.2 is finished.
