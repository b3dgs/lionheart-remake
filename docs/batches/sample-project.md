# S: sample-project ready as the base of a real game

Read on 2026-12-17 at `590e7383`, without running it: the CI was green. The base is good: shared logic, desktop and Android launchers, agent pack of the
engine, strict style. What follows is missing to start a game developed by agents. Keep it generic: nothing about Lionheart in this repository.

Orchestrator: Opus, high. S1 first, then S2 and S3 in parallel, then S4. One branch, one pull request.

## Points to ask the owner first, in one round

1. Merging: `merge-agent-pr.yml` asks for an approved review. The owner cannot approve a pull request opened with their own account. Recommended: the
   manual start of the workflow by the owner of the repository is the approval. Keep the checks and the matching commit.
2. Protection of `main`: which checks are required after the change of S1 (recommended: `required` and `docs`).

## S1: engine pin, builds

Model: Sonnet. Effort: medium (known edits in the CI). Depends on: nothing.

Files you may edit: `.github/**`, `pom.xml`, `android/**`, `game/pom.xml`, `desktop/pom.xml`, `scripts/**`, `.claude/skills/lionengine/**` (by the script only), `README.md`.

- Pin the engine to the last commit of its `main` with a green build. Today: `f5debb1d`, before the playtest bots and the last editor phase. Refresh the
  pack with `scripts/engine-pack.py`. `android/build.gradle.kts` still speaks of a "rewrite/v11 checkout": say `main`.
- One list of engine modules, read by the action, the README command and the setup script. Today only runtime, render-awt and render-opengl are
  installed, and a game needs input, audio, level, tilemap, traits, composition, debug, ui and the editor. Install the whole engine if its time is fine
  once cached, and say in the report how long it takes.
- Cache the installed engine by its revision (`~/.m2/repository/com/b3dgs/lionengine`, and `.engine` for Android), shared by all the jobs. Today each of
  the 7 jobs builds the engine again.
- Two builds. Short, for each pull request: Linux, JDK 21, compile, style, headless tests, data checks, and the Android compilation without emulator.
  Long, when the platform or the build files change, with the label `full-build`, on demand, for a tag, and once a day if `main` changed since the last
  one: the matrix of today, the emulator, the packages. The job `required` accepts both.
- `docs-check` runs on pull requests and on `main`, not twice for one push.
- `check-docs.py` reads with `encoding="utf-8"`, for Windows.
- Packages of the long build: Windows and Linux applications with their own Java (`jpackage`), Android APK.

Acceptance: a pull request that changes one line of `game` runs the short build only, with the engine from the cache. Long build green by hand.

## S2: what agents need

Model: Sonnet. Effort: medium. Depends on: S1.

Files you may edit: `AGENTS.md`, `*/AGENTS.md`, `.claude/**` except the engine pack, `.agents/**`, `docs/agent-workflow.md`, `docs/templates/**`, `docs/batches/**`, `scripts/setup-session.sh`, `scripts/dispatch-check.py`.

- `.claude/agents/`: `docs-checker` (haiku, low), `test-writer` (sonnet, medium), adapted from the engine, and `batch-sonnet` (sonnet, medium) and
  `batch-opus` (opus, high), which do one batch block: their text is the shared header of an orchestration run.
- `docs/agent-workflow.md`, one page: model routing, parallel rules with declared files and one worktree per subagent, one orchestrator, one branch, one
  pull request, short reports, long output in a file. `docs/templates/`: batch and orchestration run. Take them from the engine and make them shorter.
- `scripts/dispatch-check.py` from the engine, without what only the engine has (decision and question numbers). It reads several blocks of one file,
  and declared files written on the line of "Files you may edit", separated by commas.
- `scripts/setup-session.sh` and a `SessionStart` hook in `.claude/settings.json`, for cloud sessions only (`CLAUDE_CODE_REMOTE`): JDK 21, Maven behind
  the proxy as in the setup page of the engine-batch skill of the engine, engine installed at the pinned revision, nothing to do when it is there.
  It prints 3 lines at most.
- `AGENTS.md`: the path for a missing capability (issue with the template "Engine change request" of `b3dgs/lionengine`), the model routing, token
  rules: exact files to read, search before reading, no whole log. Keep it under 100 lines.
- `docs/batches/README.md`: an empty table of batches and state.

Acceptance: a new cloud session runs `mvn -B verify` without any manual step. `dispatch-check.py` finds an overlap made on purpose, in a test.

## S3: what a game needs

Model: Opus. Effort: high (the structure copied by every game). Depends on: S1.

Files you may edit: `game/**`, `desktop/src/**`, `android/src/**`, `docs/game.md`, `docs/decisions/**`, `scripts/check-android.py`, `scripts/rename-project.py`, `scripts/check-assets.py`.

- `scripts/rename-project.py <name> <package> <title>`: does step 1 of "Make it your own" everywhere: Maven, Gradle, packages, main class, workflows, badge,
  application id, checks. Then the build passes.
- Update rate as one constant of `Game`, used by the loop and the tests, with a test at 50.
- The black frame checks of the desktop and Android tests become one named first scene check, in one place, easy to replace.
- A strings file per language (English, French, Spanish, German, Portuguese, Italian) with one text, the test of keys, placeholders and font characters.
- `scripts/check-assets.py`: each asset has its `provenance.json` entry, names, size limits. Data files checked by the `validate` command of the editor.
- The launcher of the editor for this game, in a module `editor` that is never shipped, and `.mcp.json` for the agent server of the editor.
- One playtest script run by a test, if the loop of the game is 60 steps per second: the bots of the engine run at 1/60 s only today.

Acceptance: in a copy, rename then long build green on desktop and Android.

## S4: proof

Model: Haiku. Effort: low, with `docs-checker`. Depends on: S2, S3.

- README, AGENTS and the workflows say the same thing. Every command of the README was run.
- Delete what the new parts replace. Update the table of S1 to S4 in `docs/batches/README.md`.
