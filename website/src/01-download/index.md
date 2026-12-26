---
title: Downloads
description: The packages of the remake, how to build it from the sources, and the controls.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Downloads

::: warning Version 2.0.0 is not released yet
Version 2.0.0 is a release candidate. The owner has not released it. The [releases page](https://github.com/b3dgs/lionheart-remake/releases)
holds the releases of the previous remake, up to 1.3.0, until then. This site offers no file.
:::

<img src="/shots/remake-title.png" alt="The main menu of the remake, with the logo of the original">

## Packages

The long build of the repository makes the packages, as artifacts of its runs.

| Package | Content |
|---|---|
| Windows | The application with its own Java runtime |
| Linux | The application with its own Java runtime |
| Android | A debug APK for testing, and an unsigned release bundle (Android 8 and later) |

The release, when it exists, will be on the [releases page](https://github.com/b3dgs/lionheart-remake/releases).

## Build from the sources

You need a JDK 21 or 25 and Maven 3.9. Run these commands from the repository. The first one installs LionEngine from
the revision that the repository pins.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Add `--original` to get the original display: 320 x 240 in a window, the play in 280 x 208, 50 pictures per second.
It forces the option "Original game".

### Android

You need the Android SDK Platform 37.2, Build Tools 36.0.0 and platform-tools, and a device or emulator with API 26 or
later.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

On Windows, use `android/gradlew.bat`.

## Controls

| Action | Keyboard | Gamepad | Touch |
|---|---|---|---|
| Move, kneel, climb | Arrows | Direction pad, left stick | Pad on the left |
| Jump | Space, or Up with the option "1 button" | A | Button |
| Stroke | Left or right Control | X | Button |
| Pause | P | Start | |
| Back to the menu | Escape | Back | |
| Screenshot | F12 | | |

You set the keys and the gamepad buttons of each player in the launcher menu (Options, Controls, Keys). The keys of the
second player are for the modes with two players, still to come. The options are kept in
`options.json` in your user data folder (`~/.local/share/lionheart-remake/` on Linux, `%APPDATA%\lionheart-remake\`
on Windows).
