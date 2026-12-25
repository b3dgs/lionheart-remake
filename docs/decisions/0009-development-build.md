# 0009 Development build

Context: the gallery (G01b, G05) and the debug view (G11) exist in development builds only, on desktop and Android.

Decision: the launcher tells the game (`development` of `scene.Launch`, given to `Game.start`), the game never reads a platform. Desktop: the argument `--development`
(`java -jar desktop/target/lionheart-remake.jar --development`). Android: a debuggable APK started with the boolean extra `development`
(`adb shell am start -n com.b3dgs.lionheart/.android.GameActivity --ez development true`). A development build starts on the gallery; back leaves it for the game.

The debug view has eight families, each switched by a key ([debug-view.md](../remake/debug-view.md)).

Consequences: one jar and one debug APK serve both uses; a normal launch, the screen test and the emulator check are unchanged.
