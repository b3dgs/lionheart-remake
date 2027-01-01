# Working on Lionheart Remake

Lionheart Remake is a remake of the Amiga game Lionheart (Thalion, 1993) on LionEngine 11, with Java 21 and four launchers (desktop, Android, iOS, web).
The old remake lives on the branch `old`; it is never a reference for the code.

## Read first

1. [docs/game.md](docs/game.md): the game, its rules of code and its open points.
2. [docs/reference/README.md](docs/reference/README.md): what the original does. Read it before any spec, never a whole spec.
3. [docs/remake/README.md](docs/remake/README.md): what the remake adds where the original does nothing, kept apart from the
   specs of the original. A change of a screen or an effect of the remake changes its document in the same pull request.
4. [docs/batches/README.md](docs/batches/README.md): what is still to do, one batch per session.
5. [README.md](README.md) for the build.

Keep code, identifiers, comments, commits and documentation in English. Follow the
nearest AGENTS.md as well. Claude Code imports this file through CLAUDE.md.
Other tools can follow the same Markdown checklists directly.

## Engine contract

Use Java 21 and LionEngine 11.0.0-SNAPSHOT, at the revision pinned in
[scripts/engine.env](scripts/engine.env). `bash scripts/install-engine.sh` installs it. Everything about the engine API is in
the [lionengine](.claude/skills/lionengine/SKILL.md) skill, the agent pack of
that revision: rules, tasks with their module, types and example, notes by
area, public signatures and the guide. Read it before any code that calls the
engine. Do not clone or browse the engine repository to learn its API. Read one
engine example file only when the pack names it and its notes fall short.
Use only what the pack lists and avoid APIs from older releases. Never edit the
pack or an engine checkout. When upgrading, change the pin in
scripts/engine.env, and the engine version in pom.xml, android/build.gradle.kts, ios/build.gradle.kts and web/build.gradle.kts when it
changes, then run `python3 -I scripts/engine-pack.py` in the same change. The build fails while the pack and the pin disagree.

At the start of a task, check the pin: compare `ENGINE_REF` of scripts/engine.env with the head of the engine,
`git ls-remote https://github.com/b3dgs/lionengine refs/heads/main`. It is a read: write nothing on the engine side.
When the engine is ahead, move the pin first, in its own commit (scripts/engine.env, `bash scripts/install-engine.sh`,
`python3 -I scripts/engine-pack.py`), build, and follow an API change of the engine before the task itself. Say in the
report whether the pin moved, and report a move the task cannot absorb instead of staying behind silently.
When several branches run in parallel, one of them owns the pin move and the others take it from `main`
([docs/agent-workflow.md](docs/agent-workflow.md#landing-parallel-branches)).

If the engine lacks a capability the game needs, open an issue in `b3dgs/lionengine`
with its template "Engine change request": a reproducer, the engine revision, what the
game needs and the workaround considered. Do not work around it before reporting it.

## Layout and style

The Maven modules are game (shared logic), desktop (OpenGL launcher, AWT as its fallback), editor
(editor launcher of the game data, never shipped) and convert (converters of original/ to the resources of game, never shipped). The android, ios and web Gradle builds compile the sources of game with their own launcher, ios with RoboVM, web with TeaVM for a browser. Keep sources in
src/main/java and tests in src/test/java of the module they belong to, each module in its
own package tree, a package-info.java in each package ([docs/architecture.md](docs/architecture.md)). Several packages over one: never one package for a whole module. A new class goes to the package of its subject; a package that mixes subjects is split in the change that adds to it. Checkstyle fails every build: write a
Javadoc block with a summary sentence, @param, @return and @throws on each class,
method, constructor and field, as the existing sources do, and keep the license
header unchanged.

## Workflow

1. Read the relevant design requirement and inspect the working tree. Preserve
   unrelated edits. Record unresolved design choices in docs/game.md.
2. Keep state in the shared update step. Use seconds, meters, Y up, degrees,
   seeded randomness and action-based input. Convert to pixels when rendering.
3. For new assets of the game use lowercase hyphenated names and record author, source,
   SPDX license and generation tools in provenance.json. Keep player text in
   localized strings files and test matching keys and placeholders.
   The files under `original/` are exempt from this naming rule: they are the material of the original, never edited, never put in a
   package (the converters read them, the game never does).
4. Run Maven verification and the display check for desktop changes. Build,
   lint and launch the APK for Android changes. Shared changes need both, and the
   page of web/ checked in a browser (`scripts/check-web.py`).
   Report commands, actual results, skipped checks and remaining risks.
5. For a new game, replace the sample identity and design, then adapt the
   tests with the initial scene. Keep a headless test for each game rule.
6. A defect fix comes with the test that failed before it. A build that compiles is not a proof that it works.
7. Never say that a check ran when it did not, never use a skip flag to make a change pass, and never choose silently a
   value the documents leave open: report it.
8. A document states the present, without a date, a batch name or an account of what was done: git keeps the history.
   Documents that disagree, with each other or with a tested behavior, are a defect: fix it in the same pull request or
   report it.

## Commits and pull requests

The convention of lionengine: commit messages and pull request titles follow
[Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/), `<type>(<scope>): <description>`. A pull request
is squash-merged, so its title becomes the commit message of main.

- Type: `feat`, `fix`, `docs`, `test`, `refactor`, `perf`, `build` (Maven, Gradle, dependencies, scripts of the build),
  `ci` (workflows), `chore` (anything else that changes no behavior) or `revert` (the body names the commit).
- Scope, optional: the module (`game`, `desktop`, `editor`, `convert`, `android`) or the area (`agents`, `engine`); none for several.
- Description: English, imperative, lower case first letter, no final period, 72 characters at most for the whole line.
- A change that breaks a data file or a save takes `!` before the colon and a footer `BREAKING CHANGE: <what changes>`.
- Identifiers of requirements or decisions go in a footer `Refs:`, next to the attribution lines of the session.
- One commit, one type, signed: main refuses an unsigned commit. Never mix a functional change and a mass reformatting.
- One branch from `origin/main` and one pull request into main, opened once, when every step is done and checked.

## Checks and merges

A pull request that changes only documents (the paths of [no-build-paths.txt](.github/no-build-paths.txt), which
no build step reads) starts no build: [docs-check.yml](.github/workflows/docs-check.yml) checks it, as every pull request.
Every other pull request runs the short build of [build.yml](.github/workflows/build.yml) (Linux, JDK 21), and so does
main after a merge. The long build (Linux with JDK 21 and 25, Windows with JDK 21, the screen test, Android lint, emulator
check and packages) runs when a path of [long-build-paths.txt](.github/long-build-paths.txt) changes, when the pull request
has the label `full-build`, by hand, for a tag, and daily when main changed more than documents. macOS runs only
when the workflow is started by hand with the `macos` input: do it now and then, before a release. Require the checks
`required` and `docs`. Once both pass, [merge-agent-pr.yml](.github/workflows/merge-agent-pr.yml)
squash-merges the pull request of an agent by itself (never one of someone else, of a fork or a draft). The merge then starts
the build and the docs check of main itself, since a push of the workflow token starts no workflow. A merge which changes the site
(website/ or its check) also starts [website.yml](.github/workflows/website.yml), which deploys it.

When branches of several sessions target main at once, they land one at a time: a finished branch says it is ready and
holds its pull request until the coordinator gives it the turn
([docs/agent-workflow.md](docs/agent-workflow.md#landing-parallel-branches)).

Before the first push of a pull request that changes more than documentation, commit, run `python3 -I scripts/check-sonar.py`,
as lionengine does, and fix what it reports: the build of `mvn -B verify` (run the check instead of the plain
command, which stays the check when no token is available), then a SonarCloud analysis of the committed tree on the
branch `precheck/<branch>`, compared with the open issues of main, then deleted (uncommitted lines get no issue, so the
check refuses them). It needs `SONAR_TOKEN`, or the
token the proxy of a cloud session injects for sonarcloud.io; report a blocked analysis apart from a clean one.
The build workflow sends the analysis of each build from Linux with JDK 21 when the secret `SONAR_TOKEN` is
available, and a failed quality gate fails the build.

## Agents and tokens

Route each batch to a model by its kind, as in [docs/agent-workflow.md](docs/agent-workflow.md):
docs and checks to Haiku (`docs-checker`), tests and mechanical steps to Sonnet
(`test-writer`, `batch-sonnet`), design, rendering and cross-module work to Opus (`batch-opus`).
Read exact files and search before reading. Never read a whole log: send it to a file
and grep the failing lines. Keep reports short, with commands and results.

## Skills

- [game-batch](.claude/skills/game-batch/SKILL.md) for any change of the game: what to read, the fast build loop,
  the pitfalls reviews found, the pre-push sequence. Read it before the first edit of a session.
- [lionengine](.claude/skills/lionengine/SKILL.md) for the engine API.
- [engine-batch](.claude/skills/engine-batch/SKILL.md) to move the pin, use a new engine capability or ask for one.
- [project-orchestration](.claude/skills/project-orchestration/SKILL.md) for a request larger than one batch.
- [showcase-creation](.claude/skills/showcase-creation/SKILL.md) for a new scene, or a new game from this repository.
- [graphics-improvement](.claude/skills/graphics-improvement/SKILL.md) for rendering, with captures before and after.
- [ci-improvement](.claude/skills/ci-improvement/SKILL.md) for the workflows and a failed run.
