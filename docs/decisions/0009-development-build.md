# 0009 Development build

Context: the gallery (G01b, G05), the test level and the debug view (G11) are for a developer, on desktop and Android. The debug view
is also wanted in the game as the player plays it (owner, 2026-12-25).

Decision: the launcher tells the game (`scene.DeveloperMode` of `scene.Launch`, given to `Game.start`), the game never reads a platform. Desktop: the argument `--development`
(`java -jar desktop/target/lionheart-remake.jar --development`). Android: a debuggable APK started with the boolean extra `development`
(`adb shell am start -n com.b3dgs.lionheart/.android.GameActivity --ez development true`). A development build starts on the gallery; back leaves it for the game.

Debug view alone: the argument `--debug` on desktop, the boolean extra `debug` on Android (a debuggable APK too). The game starts on the
launcher menu and plays the story as for a player; only the debug view and its keys are added. With both, the development build wins: it
has the debug view already.

The debug view has eight families, each switched by a key ([debug-view.md](../remake/debug-view.md)).

Consequences: one jar and one debug APK serve both uses; a normal launch, the screen test and the emulator check are unchanged.
