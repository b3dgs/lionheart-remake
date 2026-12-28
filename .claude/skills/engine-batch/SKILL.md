---
name: engine-batch
description: Move the pinned LionEngine revision, use an engine capability the game does not use yet, or ask the engine for one it lacks. Gives the order of a pin move (pin, install, pack, build files, build), what breaks when it is done out of order, and how to raise an engine change request.
---

# Engine pin and engine capabilities

The engine is read through the [lionengine](../lionengine/SKILL.md) skill, the agent pack of the pinned revision.
Never clone or browse the engine to learn its API, never edit the pack or an engine checkout from a game task.

## Move the pin

- [ ] 1. Read the head: `git ls-remote https://github.com/b3dgs/lionengine refs/heads/main`. Only a commit of `main`
  is pinned: a branch of a pull request can go away.
- [ ] 2. Set `ENGINE_REF` in `scripts/engine.env`. The engine version (`11.0.0-SNAPSHOT`) is also in `pom.xml`,
  `android/build.gradle.kts` and `web/build.gradle.kts`: change the four together when it changes.
- [ ] 3. `bash scripts/install-engine.sh`: it moves the checkout `../lionengine` to the pin and installs the
  modules. It refuses a checkout that is on a branch or has changed files (somebody works in it): give it a folder of
  its own, `bash scripts/install-engine.sh .engine`, and pass that folder to Gradle (`-PengineDir="$PWD/.engine"`).
- [ ] 4. `python3 -I scripts/engine-pack.py` replaces the pack by the one of the new revision; commit it with the
  pin. `python3 -I scripts/engine-pack.py --check --engine <folder>` compares every file, as the build does.
- [ ] 5. `mvn -B -q verify`, then the Android build and the web page. An API the engine changed is followed here, before the task
  itself: read its new signature in `api/<module>.txt` and its note in `areas/`.
- [ ] 6. One commit for the move alone: `build(engine): pin <short revision>`. Say in the report that the pin moved,
  or that a move could not be absorbed and why.

What goes wrong:

- A plain `mvn install` in an engine checkout replaces the snapshots of the pin in `~/.m2`: the game then builds
  against another engine without a word. `install-engine.sh` sees it (a JAR newer than its stamp) and installs again.
  To build an engine change and a game in the same session, give the engine its own local repository
  (`mvn -Dmaven.repo.local=<folder> ...`) so that the pinned snapshots stay.
- The pack and the pin disagree: `check-docs.py` fails on `ENGINE-REVISION`, the build on a file of the pack.
- A pin of an engine revision whose CI is red: read the checks of that commit first.

## Use a capability the game does not use yet

- [ ] Find the task in `tasks.md` of the pack: it names the module, the types and the compiled example.
- [ ] Add the module to the `pom.xml` of the game module that uses it (and to `android/build.gradle.kts` and `web/build.gradle.kts` when the
  shared code uses it). Platform modules (a window, a renderer, an input adapter, an audio backend) only in the
  launchers, never in `game`.
- [ ] Copy the structure of the example; read its file in the engine checkout only when the pack names it and its
  notes fall short.
- [ ] Replace the code of the game that did the same thing by hand, in the same change, with its test kept green.

## The engine lacks it

- [ ] Do not work around it first. Open an issue in `b3dgs/lionengine` with the template "Engine change request":
  the need, the code of the game that triggers it, the pinned revision, the workaround considered.
- [ ] A workaround is written only when the owner asks for one, marked in the code with the link of the issue.
- [ ] The same helper written in two games is such a request: the engine takes it, then each game removes its copy
  when its pin reaches the revision that has it.
