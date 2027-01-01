---
name: game-batch
description: Implement, build and verify a change in this game - a rule, a scene, a screen, a data file, a test, or the pull request that carries it. Gives what to read, the fast build loop, the pitfalls reviews found, the pre-push sequence and the merge. Read it before the first edit of a session. For a pin move or a new engine API use engine-batch, for workflows ci-improvement.
---

# Game batch: checklists and fast loop

Order of the work and what saves time. The rules live in [AGENTS.md](../../../AGENTS.md) and the documents it links; if
this file and a document disagree, the document wins: fix this file in the same pull request. Every step below is a
checklist item: do it, do not restate it in the report.

## 0. What to read (and what not to)

- [ ] The request or the batch block: its files and its acceptance.
- [ ] The section of [docs/game.md](../../../docs/game.md) on the subject: `grep -n "^#" docs/game.md`, then read only
  that section, never the whole file once it is long.
- [ ] What the original does: one precise question to the `spec-reader` agent, or `docs/reference/INDEX.tsv` then the
  lines it names; never a whole spec. What the remake adds: the page of [docs/remake](../../../docs/remake/README.md).
- [ ] The engine API: the [lionengine](../lionengine/SKILL.md) skill. `tasks.md` gives the module, the types and the
  example of a task, `api/<module>.txt` a signature, `areas/` the notes. A method that is not there does not exist.
- [ ] The closest existing class and its test: copy their shape (constants, constructor, Javadoc layout, test names).
- Not needed: the engine repository, the batches already done, a whole log, a whole strings file.

## 1. Session setup

- [ ] `javac -version` (21 or later) and `mvn -v` (3.9).
- [ ] The pin: `git ls-remote https://github.com/b3dgs/lionengine refs/heads/main` against `ENGINE_REF` of
  `scripts/engine.env`. Equal: go on. The engine is ahead: [engine-batch](../engine-batch/SKILL.md) first, in its own commit.
- [ ] `bash scripts/install-engine.sh`: it prints `engine <revision> up to date` in a second when nothing is to do, and
  installs otherwise (several minutes). It refuses to move a checkout that is on a branch or holds changed files:
  give it a folder of its own then, `bash scripts/install-engine.sh .engine` (the folder of the CI, ignored by git).
- [ ] `git status --short`: keep the edits that are not yours.

## 2. Inner loop

The modules are `game`, `desktop`, `editor`, `convert`. The times are orders of magnitude on 4 processors: those of the whole build and of
Android are the steps of the CI runners, the others were measured with another build running.

| Goal | Command | About |
|---|---|---|
| One test class of `game`, offline | `mvn -B -q -o -pl game verify -Dtest='<Class>*' -Dsurefire.failIfNoSpecifiedTests=false` | 25 s |
| The game tests and the launcher | `mvn -B -q -pl desktop -am verify` | most of everything |
| Everything: checkstyle, tests, the JARs | `mvn -B -q verify` | 13 minutes |
| The JARs without tests, to run the game or the editor | `mvn -B -q -DskipTests package` | 30 s |
| The screen test alone (a real window on a virtual display) | `xvfb-run -a mvn -B -q -o -pl desktop -am verify -DscreenTest=true -Dtest='DesktopTest' -Dsurefire.failIfNoSpecifiedTests=false` | 30 s |
| The screen test as the CI runs it | `xvfb-run -a mvn -B -q -DscreenTest=true verify` | as everything |
| Data files and assets (needs the editor JAR) | `python3 -I scripts/check-assets.py` | seconds |
| Converted files equal to their converters | `java -jar convert/target/lionheart-remake-convert.jar all --check` | 8 s |
| Android: compile, lint | `./android/gradlew -q -p android -PengineDir="$PWD/.engine" assembleDebug lintDebug` | 1.5 minutes, more at the first run |
| iOS: what its class library lacks | `./ios/gradlew -q -p ios -PengineDir="$PWD/.engine" iosCheck` | 0.5 minute |
| Web: the page, then run in Chrome | `./web/gradlew -q -p web -PengineDir="$PWD/.engine" webPage` then `python3 -I scripts/check-web.py` | 1.5 minutes |

- With `-q` a successful run prints nothing. Send the output to a file of the scratchpad and read the failing lines
  only: `grep -E "ERROR|FAIL|Tests run:.*(Failures: [1-9]|Errors: [1-9])"`; checkstyle in
  `<module>/target/checkstyle-result.xml` (`grep "<error"`), tests in `<module>/target/surefire-reports/`.
- `-o`, `-Dtest` and `-DskipTests` are for the loop. The check before a push is the whole `mvn -B verify`, no skip flag, which `scripts/check-sonar.py` runs itself.
- Drop `-o` when an artifact is missing; the first test run of a session needs the network for the test provider.
- `-PengineDir` is the engine checkout `install-engine.sh` made (`../lionengine` by default): the Android build
  compiles the Android front-ends of the engine from it.
- A test that measures a time or a frame rate can fail on a busy machine: run it again alone once before reading it as
  a defect, and say so in the report.
- To look at the game: [graphics-improvement](../graphics-improvement/SKILL.md), "Look at it".

## 3. Pitfalls

Each line was a defect a review found in a game of this engine. Check the ones your change touches.

- **State that outlives its owner.** A restart after a death, a change of save slot, a return from the options or
  from a pause builds or resets every object that keeps state: a fight in progress, the things placed in the world, a
  chosen view. The test plays the sequence twice and compares the second start with the first.
- **Saves.** A file that cannot be read is not "no save": tell the player before a new game replaces it. Progress
  kept in memory is written at the checkpoint, at the end of the scene and when the window closes. A failed write
  keeps the progress in memory instead of reading the old file again.
- **Resources of a scene.** A texture, a picture or a sprite sheet a scene loads is released when the scene ends,
  and when its loading throws half way (`try`/`finally`). The test compares the count of live resources of the fake
  backend before the scene and after its close.
- **Asynchronous results.** A handle that failed (`AsyncState.FAILED`) throws when it is read: test the state
  first, log the failure, and leave the screen in a state the player can leave.
- **Nothing allocated per frame.** In the update and render steps: no `new`, no `String.format` nor concatenation,
  no boxing (`List<Integer>`, a map with a number key), no stream, no array copy, no clock read. Build a text when its
  value changes and keep it; keep arrays as fields.
- **Bounds.** `RandomSource.nextInt(min, max)` of the engine includes `max`: no `+ 1`. A count sized for the
  largest view is cut to the current view when the zoom changes.
- **The simulation is the same everywhere.** State changes in the update step only, with the fixed step; what a
  network game or a replay must find again takes its sines from `Angles.sin` and `Angles.cos` of the engine (degrees,
  the same bits on every system, nothing allocated) and its chances from the seeded generator: never `Math.sin`,
  `StrictMath.sin` (it can allocate at each call), the time of the system or `Math.random`.
- **Android.** The activity declares `android:configChanges` for everything that would otherwise restart it (a
  gamepad plugged in, the night mode, the language, a keyboard): a restart loses the game. Keep
  `android:appCategory="game"`. A change of the launch is checked on the emulator, at launch and after Home.
- **Browser.** In a page (TeaVM 0.17.1), a removal inside an `ArrayDeque` (`removeIf`, `Iterator.remove`) skips elements
  or reads null, and no test on a JVM shows it: use an `ArrayList` there; adding and removing at the ends is not reported
  as affected. Remove this line once the pinned engine has the corrected class.
- **Texts.** Every text a player sees is a key of the six strings files, written in the same change, a value as a
  placeholder (`{0}`), never by concatenation. The test of the strings finds a missing key or placeholder.
- **Engine first.** Before writing a helper, look in the pack: interpolation and wrap (`core`), colour mix
  (`Argb`), key labels (`InputCodes`), strings loading and their check (`StringTableLoader`, `StringTable`), saved
  documents (`SavedDocument`), flashes, fades and shakes, particles and precipitation. What the engine has is not
  written again; what it lacks and another game would need too is an engine change request, not a local copy.
- **Checkstyle** fails the build in the first second: a Javadoc block with a summary sentence, `@param`, `@return`
  and `@throws` on every class, method, constructor and field, private ones included; a `package-info.java` in a new
  package; the license header unchanged.

## 4. Pre-push sequence

In this order; each step passes before the next. Push once, when all pass.

- [ ] 1. `mvn -B verify` at the root, no skip flag, only when step 5 cannot run (no Sonar token): the build of
  step 5 is this one, with the analysis after it. Never run both on the same commit.
- [ ] 2. A change of the desktop launcher or of what the first scene shows: the screen test. A change under
  `android/` or of the shared code the launcher calls: the Android build and lint, and
  `python3 scripts/check-android.py` on the emulator when the launch or the first scene changed. A change
  under `web/` or of `game`: the page and `python3 -I scripts/check-web.py`, TeaVM having only a part of the JDK.
- [ ] 3. `python3 -I scripts/check-docs.py`, `python3 -I scripts/check-assets.py --require-editor`, and for a change
  of a script its test (`python3 -I scripts/test_<name>.py`); `java -jar convert/target/lionheart-remake-convert.jar all --check`
  when a converter or a converted file changed.
- [ ] 4. Commit: `fix(game): ...`, signed, as AGENTS.md says in "Commits and pull requests".
- [ ] 5. `python3 -I scripts/check-sonar.py` on the commit (several minutes, in the background): it runs the whole
  `mvn -B verify`, then the analysis. A failed build is told on its last line: fix the tree first. Fix what it
  reports, amend, run it again until it prints no issue beyond those of main. It refuses uncommitted files.
- [ ] 6. The tier the pull request will get: `git diff --no-renames --name-only origin/main... | python3 -I scripts/build-tier.py`.
  Add the label `full-build` when the change is about a system, a JDK or a package and the tier comes out short.

## 5. Documents

- [ ] The rule changed, in the present tense, in the section of `docs/game.md` that states it; no date, no batch name.
- [ ] A screen or an effect of the remake: its page of `docs/remake/` in the same pull request.
- [ ] A design choice the documents do not settle is not taken silently: do the rest and record the question in
  `docs/game.md` with its options.
- [ ] `README.md` when a command, a module or a check changes. Then `python3 -I scripts/check-docs.py`.

## 6. Pull request and merge

- [ ] One branch from `origin/main`, one pull request against `main`, ready for review, with the headings of
  `PULL_REQUEST_TEMPLATE.md` (at the root): opened once, when everything above passes.
- [ ] Its checks are `required` (the build of its tier) and `docs`. Fix a failure on the same branch.
- [ ] The merge is automatic: once both checks pass, `merge-agent-pr.yml` squash-merges the pull request and starts the
  build of main. So open it only when it may land; a draft is not merged, and one made ready merges on its next push or
  when an admin starts the workflow. Watch it until it is merged, and fix a conflict or a failure on the same branch.
- [ ] Where `gh pr` is not available (a cloud session), the same is done with `gh api` on the REST paths.

## 7. Token economy

- Grep before reading; read the lines found, not the file. One read and one script of exact replacements per file.
- Logs go to files; read the failing lines. Never paste a diff or a file into a report.
- Delegate as [docs/agent-workflow.md](../../../docs/agent-workflow.md) routes: checks and sweeps to `docs-checker`,
  tests of a settled design to `test-writer`, a batch block to `batch-sonnet` or `batch-opus`.
- Once the pull request is open, let its events wake the session; do not poll.
- A lesson of the batch goes in one line of section 3, stated as a rule without a date; replace a line that became
  false instead of adding one beside it. Keep this file under 12 KB: every session reads it whole.
