# iOS

Keep the iOS launcher here, over the one of the engine. The sources of `game` are compiled ahead of time by RoboVM, whose class
library is the one of Android 12: `iosCheck` fails, on any system, on a class or a method it lacks, and the game then uses
another one. `Stream.toList()` is the one exception, rewritten by the task `gameSources`.
No native library of sc68 exists for iOS: the songs are the packs of `web/` (`webSongs`), read by `SongPackDecoder`. There is no network play.
The application itself needs macOS with Xcode: [release-all.yml](../.github/workflows/release-all.yml) makes it, starts it in the simulator
(`scripts/check-ios.py`) and keeps the picture.
Check a change with `./ios/gradlew -p ios iosCheck`.
