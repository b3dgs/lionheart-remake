<p align="center"><img src="docs/pictures/lionheart-title.png" alt="Lionheart, the title of the intro" width="384"></p>

# Lionheart Remake

[![Build](https://img.shields.io/github/actions/workflow/status/b3dgs/lionheart-remake/build.yml?branch=main&label=build&logo=github)](https://github.com/b3dgs/lionheart-remake/actions/workflows/build.yml?query=branch%3Amain)
[![Version](https://img.shields.io/badge/dynamic/xml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fb3dgs%2Flionheart-remake%2Fmain%2Fpom.xml&query=%2F*%5Blocal-name%28%29%3D%27project%27%5D%2F*%5Blocal-name%28%29%3D%27version%27%5D&label=version&color=yellow)](https://github.com/b3dgs/lionheart-remake/releases)
[![Java](https://img.shields.io/badge/Java-21%2B-orange?logo=openjdk&logoColor=white)](#quick-start)
[![Platforms](https://img.shields.io/badge/platforms-Windows%20%7C%20Linux%20%7C%20macOS%20%7C%20Android%20%7C%20Web-blue)](#layout)
[![License](https://img.shields.io/github/license/b3dgs/lionheart-remake)](LICENSE)

[![Quality gate](https://img.shields.io/sonar/quality_gate/b3dgs_lionheart-remake?server=https%3A%2F%2Fsonarcloud.io&logo=sonarqubecloud)](https://sonarcloud.io/summary/overall?id=b3dgs_lionheart-remake)
[![Coverage](https://img.shields.io/sonar/coverage/b3dgs_lionheart-remake?server=https%3A%2F%2Fsonarcloud.io&logo=sonarqubecloud)](https://sonarcloud.io/component_measures?id=b3dgs_lionheart-remake&metric=coverage)
[![Tests](https://img.shields.io/sonar/tests/b3dgs_lionheart-remake?server=https%3A%2F%2Fsonarcloud.io&logo=sonarqubecloud)](https://sonarcloud.io/component_measures?id=b3dgs_lionheart-remake&metric=tests)

**[Play in your browser](https://b3dgs.github.io/lionheart-remake/play/)**: nothing to install ([what to know](https://b3dgs.github.io/lionheart-remake/05-play/)).

**Website: [b3dgs.github.io/lionheart-remake](https://b3dgs.github.io/lionheart-remake/)** (the game, downloads, how the
remake works, how to mod and how the original works, in the six languages of the game).

**Presentation: [presentation](presentation/README.md)** (a talk of about 29 minutes on how the remake was made, in English and in French).

A remake of the Amiga game Lionheart (Thalion, 1993) on [LionEngine](https://github.com/b3dgs/lionengine) 11, in Java 21,
with a desktop (OpenGL, AWT as its fallback), an Android and a web launcher. The gameplay follows the original, with a picture as close as possible. The whole
story is played, from the intro to both endings, in four difficulties (beginner, normal, hard, lionhard). What the owner asked for
is in [docs/requirements.md](docs/requirements.md), how the game is made in [docs/game.md](docs/game.md), and what is still to do in
[docs/batches](docs/batches/README.md); the memory it takes and the least a machine needs are in [docs/memory.md](docs/memory.md); the notes of the release candidate are in [docs/release-notes.md](docs/release-notes.md), and what changed in each version in [CHANGELOG.md](CHANGELOG.md).

The previous remake is kept on the branch [`old`](https://github.com/b3dgs/lionheart-remake/tree/old); its releases, up to `v1.3.0`,
stay available. The decoded material of the original is in [original](original/README.md), what the original does in
[docs/reference](docs/reference/README.md).

## Quick start

Install a JDK 21 or 25 and Maven 3.9. Run commands from this repository.
Both builds use LionEngine 11.0.0-SNAPSHOT from the local Maven repository.
The script installs the whole engine from the revision pinned in
[engine.env](scripts/engine.env): it clones or updates the checkout in the
sibling directory `../lionengine` (or the directory given as argument) and
skips the installation when the installed engine is already the pinned one.
It never moves a checkout that is on a branch or holds changed files, where
somebody works: give it another folder then (`bash scripts/install-engine.sh .engine`).

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
java -jar desktop/target/lionheart-remake.jar --debug         # the game with the debug view in a play: keys H E L T B K W F, Tab held to play 20 times faster, the cheat mode in every mode (docs/remake/debug-view.md)
java -jar desktop/target/lionheart-remake.jar --development   # development build: starts on the gallery, plays the test level, with the debug view
java -jar desktop/target/lionheart-remake.jar --original      # original display: 320 x 240 in a window at a whole scale, the play in 280 x 208 as on the Amiga (combinable)
mvn -q -DskipTests package           # builds the editor launcher as well
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py   # checks the game assets
java -jar convert/target/lionheart-remake-convert.jar all --check   # converted files equal to their converters
java -jar editor/target/lionheart-remake-editor.jar pack game/src/main/resources game/src/main/resources game/src/assets/packing/hero.json   # packs the pictures of the hero again, after a change of his sheets
python3 -I scripts/check-sonar.py    # SonarCloud check before the first push of a pull request (AGENTS.md)
```

[scripts/setup-session.sh](scripts/setup-session.sh) is the SessionStart hook of cloud sessions: it prepares the JDK, the proxy and the pinned engine.

A folder `data` beside the jar or the packaged application replaces and adds files of the game without a build
([docs/modding.md](docs/modding.md)).

Once the engine publishes its snapshots, the same build resolves them from
Central's snapshot repository and the install step becomes optional.

## Layout

| Path | Content |
|---|---|
| [pom.xml](pom.xml) | Maven aggregator, child of [b3dgs-parent](https://github.com/b3dgs/b3dgs-parent) |
| [.mvn/maven.config](.mvn/maven.config) | Maven options of every run: 8 tries of a download instead of 3, Maven Central answering 429 to the CI at times (`aether.connector.http.retryHandler.count` is the name Maven 3.9 reads, `aether.transport.http.retryHandler.count` the one of Maven 4) |
| [game](game) | `lionheart-remake-game`: shared game logic and its headless tests |
| [desktop](desktop) | `lionheart-remake-desktop`: desktop launcher (an OpenGL window, or an AWT one where OpenGL is not available or with `--awt`), its display tests and the executable JAR |
| [android](android) | Gradle application: Android launcher, compiled with the sources of `game` |
| [web](web) | Gradle application: the game in a web page, WebAssembly with a JavaScript build for older browsers, compiled with the sources of `game` by [TeaVM](https://teavm.org) |
| [ios](ios) | Gradle application: iOS launcher, compiled with the sources of `game` by [RoboVM](https://github.com/MobiVM/robovm) |
| [editor](editor) | `lionheart-remake-editor`: editor launcher of the game data (validate, serve, playtest), never shipped |
| [convert](convert) | `lionheart-remake-convert`: converters of `original/` to the resources of `game` (`<converter...\|all> [--check]`), never shipped |
| [trailer](trailer/README.md) | The trailer of the game: the recorders that play it without a window, the edit list drawn by `scripts/trailer.py` of the engine, and its tools; the takes, the music and the video are not committed |
| [.claude/skills/lionengine](.claude/skills/lionengine/SKILL.md) | LionEngine agent pack of the pinned revision: what a coding agent reads to use the engine API |

Checkstyle runs in every build with the [b3dgs-buildtools](https://github.com/b3dgs/b3dgs-buildtools)
rules and license header: in the Maven `validate` phase for every module,
and before the Gradle build for `android`, `ios` and `web`. A violation fails the build.

[.mcp.json](.mcp.json) starts the editor agent server (`serve`), which needs the editor jar built first.

## Engine agent pack

Coding agents learn the engine API from the copy of the engine's
`docs/agent-pack` in [.claude/skills/lionengine](.claude/skills/lionengine/SKILL.md),
not from an engine checkout. It lists the tasks with their module, types and
example, the notes of each area and the public signatures of every module.
The copy belongs to the revision pinned in
[engine.env](scripts/engine.env). After changing that revision, refresh the copy. The script downloads only the pack, or reads it
from a checkout at the pinned revision with `--engine`.

```sh
python3 -I scripts/engine-pack.py
python3 -I scripts/engine-pack.py --check --engine ../lionengine
```

The documentation check compares the recorded revision with the pin, and the
build compares every file with the engine it installs.

## Android

Install Android SDK Platform 37.2, Build Tools 36.0.0 and platform-tools.
Set ANDROID_HOME or use android/local.properties. Connect an API 26+ device
or emulator. The engine's Java modules come from the local Maven repository
as above. Its four Android frontends (`platform-android`, `resources-android`, `audio-android` and
`input-android`) are source modules of the engine's Gradle build, so the checkout made by
`scripts/install-engine.sh` is needed as well. Only their Java and icon resources are imported. The game has no storage permission. Its
three network permissions serve the network game only, which opens nothing before the player hosts or joins one
([docs/remake/network.md](docs/remake/network.md), "Android").

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

Use android/gradlew.bat on Windows. Set `-PengineDir=/absolute/path/to/lionengine`
to change the checkout.

## Web

The page needs the checkout made by `scripts/install-engine.sh`, as Android does, and no other tool than the JDK and `ffmpeg`.

```sh
./web/gradlew -p web webPage
python3 -m http.server 8080 -d web/build/web   # then open http://localhost:8080
python3 -I scripts/check-web.py                # runs the page in Chrome: it starts, plays the intro, reaches the first stage and raises no error
```

The folder `web/build/web` is the whole game: any static server gives it, a file opened from the disk does not work.
The browser keeps the options and the saves, for its address. The sound starts at the first key or press, and the full screen is
the one of the browser. The game has no network play in a page, and its songs are rendered by the build, which needs the program `ffmpeg`
with libvorbis: the player of the original modules is a native library. `?build=js` or `?build=wasm` chooses the build. The page is checked in Chrome
only: Safari, a phone and a gamepad are not tried. The website holds the game of main, at [b3dgs.github.io/lionheart-remake/play/](https://b3dgs.github.io/lionheart-remake/play/)
([website.yml](.github/workflows/website.yml)).

## iOS

The application needs the checkout made by `scripts/install-engine.sh` and the songs rendered for the page, since no native library plays
the original modules on iOS. It is built on macOS with Xcode only; any system tells whether the game uses something iOS lacks.

```sh
./ios/gradlew -p ios iosCheck                       # any system
./web/gradlew -p web webSongs
./ios/gradlew -p ios iosSimulatorApp iosPackage     # macOS: the simulator, then ios/build/LionheartRemake-iOS.ipa
python3 -I scripts/check-ios.py                     # macOS: starts the game in the simulator
```

The package is not signed, unless `-Pios.identity=<identity>` names a signature: iOS installs a signed application only. There is no network
play, and the game never ran on a real device.

## Every package of a release

The workflow [release-all.yml](.github/workflows/release-all.yml), started by hand (Actions, release-all, Run workflow), makes the package of
every platform, starts each one on its system and gathers them in one artifact with their checksums: Windows and Linux on
x86-64, 32-bit x86 and ARM64, macOS on Apple silicon and Intel, Android, iOS and web. It publishes nothing. The desktop packages
hold a Java 25 runtime, Java 21 where no later one exists (32-bit x86, BellSoft Liberica). The Android release is signed with the key of the
secrets `KEYSTORE_B64`, `KEYSTORE_ALIAS` and `KEYSTORE_PASS`, one password for the keystore and the key; a build without them is not signed.
GitHub sometimes has no Apple silicon or ARM64 runner: each package can be downloaded from the run as soon as it is made.

## Verify the initial scene

The first scene check is [first-scene-check.json](game/src/test/resources/first-scene-check.json).
- Run `xvfb-run -a mvn -DscreenTest=true verify` on Linux.
  This checks window bounds, every pixel and shutdown on an isolated screen.
- With Python 3, Pillow, adb and a dedicated unlocked emulator, run
  `python3 scripts/check-android.py` after assembling. It installs the APK,
  checks the focused display on launch and after returning from Home, and taps
  a row of the launcher menu, which must take the cursor.
- [GitHub Actions](.github/workflows/build.yml) runs one of two builds, or none. The engine is
  installed once per run and cached by its revision. A pull request that changes only
  documents ([no-build-paths.txt](.github/no-build-paths.txt): what no build step reads)
  starts **no build**: [docs-check.yml](.github/workflows/docs-check.yml) checks it, as it
  checks every pull request. The **short** build, for every other pull request and for
  main after a merge, runs on Linux with JDK 21: compilation, checkstyle,
  headless tests, data checks, the Android compilation, the check of the iOS sources and the web page run in Chrome. Both builds send the
  [SonarCloud analysis](https://sonarcloud.io/summary/overall?id=b3dgs_lionheart-remake)
  from Linux with JDK 21 when the secret `SONAR_TOKEN` is available (not for
  pull requests from forks): a failed quality gate fails the build. The **long** build
  adds JDK 25 on Linux, Windows with JDK 21, the screen test, Android lint and the
  emulator check, and packages the Windows and Linux applications with their own
  minimal Java 25 runtime ([package-desktop.py](scripts/package-desktop.py)) and the Android APK
  and bundle (the debug APK is for testing only) and the web page, in the jobs that built them;
  [check-apk.py](scripts/check-apk.py) refuses a package that holds a file that is
  not shipped. It runs when a path of
  [long-build-paths.txt](.github/long-build-paths.txt) changes, when the pull
  request has the label `full-build`, by hand, for a tag, and daily when main
  changed more than documents since the last long build. macOS is on demand only: run the build
  workflow by hand with the `macos` input now and then, for example before a
  release (its hosted runners are often unavailable). Its application and disk image
  come from the workflow [mac-run.yml](.github/workflows/mac-run.yml), by hand too. The `required` check passes when the
  planned build passed. Require the checks `required` and `docs` on main; the packaging of the
  applications and the APK is in the long build, not in separate workflows.

## Optional workflows

The macOS run and the desktop startup benchmark are manual diagnostics. The macOS run builds and tests the game on a Mac
with Apple silicon and on an Intel one, makes its application and its disk image with their own Java 25 runtime, starts
each launcher and saves a screenshot of it. A hosted Mac has no graphics card: OpenGL runs there on the software
renderer of macOS, so the run says nothing about the speed or the drivers of a real Mac. Nothing is signed.
The benchmark measures time until AWT reports a visible window, sampled at
100 ms intervals. The documentation site workflow checks and builds [website](website) (VitePress)
on a pull request that changes it, and deploys it to GitHub Pages from main (a push, a manual start, or a merge of an
agent pull request). The agent decision packet workflow produces a review artifact without publishing a site or posting
to an issue.

Once the checks `required` and `docs` pass, the merge workflow squash-merges a
same-repository `codex/`, `claude/` or `packet/` branch targeting main, opened by
an account of its list. A pull request of anyone else, of a fork or a draft is
never merged by itself. A repository admin can also start the workflow by hand;
branch updates are manual. The repository must allow workflow writes and squash
merges.

After each merge and once a day, a workflow deletes the branches whose latest commit is the head of a merged pull
request of this repository. It keeps the default branch, the protected ones and those an open pull request uses.
Started by hand with `dry-run`, it only lists them: `gh workflow run delete-merged-branches.yml -f dry-run=true`.

## Credits

Lionheart was made by Thalion Software and published in 1993 for the Amiga. Its authors, as the game names them in its ending:

| Author | Part |
|---|---|
| Erwin Kloibhofer | General programming |
| Michael Bittner | Additional programming, intro, extro, 3D scroller, ideas |
| Henk Nieborg | Graphics, animations, ideas |
| Erik Simon | Concept, game design, some colours |
| Matthias Steinwachs | Composing, music, sound effects |
| Matthias Moerstedt | Sound routine patching |
| Jurie Horneman | Story writing, ideas |
| Dieter Rottermund | Cover illustration |

Testing and help: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha and Reinhardt
Franz. The game shows the first five in its intro and all of them in the credits of both endings
([credits.json](game/src/main/resources/cinematics/extro/credits.json), converted from the original), with
the names and the messages of the remake added ([credits.md](docs/remake/credits.md)).

The remake is written by Byron 3D Games Studio on [LionEngine](https://github.com/b3dgs/lionengine), under the
[GNU General Public License 3](LICENSE). The pictures, levels, sounds and music of [original](original/README.md) are the work
of the authors above; every file of the game names its author, source and licence in the `provenance.json` of its folder.
