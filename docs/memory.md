# Memory

What memory the game takes on each platform, whether it keeps some it should give back, and the least a machine needs.

## The least a machine needs

| Platform | Least | Comfortable | From |
|---|---|---|---|
| Desktop | 1 GB of memory, 64 MB for the graphics card, a Java heap of 48 MB | 2 GB of memory | A process of 270 to 360 MB, of which 32 MB at most of living Java objects |
| Android | Android 8 (API 26), 1 GB of memory, a Java heap of 64 MB by application | 2 GB of memory | 50 MB for the application, 26 MB of them for the living Java objects, and its textures |
| Web page | 2 GB of memory, a browser which runs the page | 4 GB of memory | 540 MB for the processes of the page and of the graphics, of which 240 MB are their own |

The columns "Least" and "Comfortable" are deduced from the measures below with a margin for the system. No machine of that size was tried,
nor a real phone.

## The game itself

Living Java objects after a collection, and textures (4 bytes a pixel, with the index maps and the line palettes), 3 seconds after the start
of a stage. The largest stage of each world, in MB, for one player and for two on a split screen:

| World | Objects | Textures | Objects, two players | Textures, two players |
|---|---|---|---|---|
| Launcher menu | 8 | under 3 | | |
| World 1 (1-3 with its boss) | 26 | 13.0 | 29 | 17.6 |
| World 2 | 21 | 9.7 | 25 | 14.4 |
| World 3 | 23 | 10.9 | 27 | 15.5 |
| World 4 | 22 | 10.0 | 26 | 14.7 |
| World 5 (5-1 with its boss, the largest) | 27 | 15.3 | 31 | 19.7 |
| World 6 (6-1 with its boss) | 24 | 12.7 | 28 | 17.1 |
| World 7 | 21 | 10.3 | 26 | 15.0 |
| World 8 | 21 | 9.3 | 25 | 14.0 |
| Desert | 26 | 15.0 | 31 | 19.6 |
| Underworld | 22 | 11.0 | 26 | 15.7 |
| Introduction | 21 | 12.3 | | |
| Ending | 12 | 5.6 | | |

The Java objects hold a copy of the textures, from which a lost graphics context is made again: most of them are that copy.

The boss parts are loaded with their stage ([game.md](game.md), "Load of the boss parts"). What that changes, from without to with it:

| Stage | Objects | Textures | Longest frame at the switch | Load of the stage |
|---|---|---|---|---|
| 1-3 | 24.0 to 25.6 MB | 12.1 to 13.0 MB | 22 ms to under 6 ms | 346 to 364 ms |
| 5-1 | 21.2 to 25.7 MB | 11.7 to 15.3 MB | 37 ms to under 6 ms | 314 to 324 ms |
| 6-1 | 19.9 to 22.8 MB | 10.3 to 12.7 MB | 30 ms to under 6 ms | 251 to 318 ms |

A step of the play lasts 20 ms: a longer frame is seen. The times are those of a desktop without its graphics card (AWT renderer); a phone is several
times slower.

## By platform

| Platform | At the menu | In 5-1 | Peak |
|---|---|---|---|
| Desktop, default Java options, machine of 16 GB | 247 MB | 332 MB | 357 MB |
| Desktop, `-Xmx32m -XX:+UseSerialGC` | 226 MB | 268 MB | 295 MB |
| Android, emulator of Android 8 (PSS) | 32 MB | 50 MB | 132 MB (resident, with the shared pages of the system) |
| Web, WebAssembly: page + graphics process | 377 MB | 461 MB | 543 MB |
| Web, JavaScript: page + graphics process | 336 MB | 401 MB | 458 MB |

- On the desktop about 100 MB of the process are files shared with others, here those of the software OpenGL. Java takes its first heap from the memory of the
  machine (1/64, 256 MB here), so the process is smaller on a small machine. The whole game starts and plays with a heap of 32 MB, but it is
  then collected whole in 19 to 22 ms, which can be seen: 48 MB is the least without it.
- On Android the emulator does not count the graphics memory: add the textures of the table above.
- In a page, the Java objects take 56 MB in 5-1 (WebAssembly) and 35 MB at the menu; the direct buffers have a fixed 64 MB (`web/build.gradle.kts`).

## Leaks

None is known. What was looked at:

| Check | Result |
|---|---|
| The 41 stages loaded one after the other in one game, 4 rounds | Mean of the objects 21.9, 22.7, 22.6, 22.8 MB; as many textures at each round. The first round is lower: the music read is then kept in memory |
| 60 times from the menu to a stage and back | 6.6 MB of objects at the menu each time (without a renderer, the menu in its small size) |
| 6-1 played from its start for 20 000 steps (7 minutes) | 23 MB of objects, 100 textures, from the first minute to the last |
| 5 times from the menu to 5-1 and back, in a page | 35.3 MB at the menu each time, 55.8 MB in the stage |
| 3 times the same on Android | 9 MB of Java objects at the menu each time |

Tests keep it so: `scene.BossPreloadTest` (a play gives back all its textures, its boss part reached or not), `menu.MenuImageTest` (a picture of a menu is
not kept), `menu.LauncherStoriesTest` (the menu reads its files once, and not in each frame), `panel.PanelReleaseTest`.

In a play almost nothing is allocated between two loads: on the desktop no collection happened in 20 seconds of play.

## How to measure again

- Desktop: `java -Xlog:gc -XX:NativeMemoryTracking=summary -jar desktop/target/lionheart-remake.jar`, then `jcmd <pid> GC.run`, `jcmd <pid> GC.heap_info`,
  `jcmd <pid> GC.class_histogram`, and `VmRSS` and `VmHWM` of `/proc/<pid>/status`. Compare the histograms of two returns to the menu: a class whose count grows
  is a leak. `-XX:StartFlightRecording` then `jfr view allocation-by-site` shows what is allocated in a frame.
- Android: `adb shell dumpsys meminfo com.b3dgs.lionheart`, at the menu and in a stage, several times.
- Web: a heap snapshot of the developer tools at the menu, a stage, the menu again, then the comparison of both, with `?build=js`, whose arrays are seen by the browser.

Not measured: a real graphics card, a sound device (none on the machine of the measures), a real phone, Windows and macOS, the network game.
