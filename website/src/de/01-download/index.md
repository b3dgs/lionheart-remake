---
title: Downloads
description: Die Pakete des Remakes, wie Sie es aus den Quellen bauen, und die Steuerung.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Downloads

::: warning Version 2.0.0 ist noch nicht veröffentlicht
Version 2.0.0 ist ein Release Candidate. Der Eigentümer hat sie noch nicht veröffentlicht. Die
[Releases-Seite](https://github.com/b3dgs/lionheart-remake/releases) enthält bis dahin die Releases des vorherigen
Remakes, bis 1.3.0. Diese Website bietet keine Datei an.
:::

<img src="/shots/remake-title.png" alt="Das Hauptmenü des Remakes mit dem Logo des Originals">

## Pakete

Der lange Build des Repositorys erzeugt die Pakete, als Artefakte seiner Läufe.

| Paket | Inhalt |
|---|---|
| Windows | Die Anwendung mit eigener Java-Runtime |
| Linux | Die Anwendung mit eigener Java-Runtime |
| Android | Ein Debug-APK zum Testen und ein unsigniertes Release-Bundle (Android 8 und neuer) |

Das Release wird, sobald es existiert, auf der [Releases-Seite](https://github.com/b3dgs/lionheart-remake/releases)
stehen.

## Aus den Quellen bauen

Sie brauchen ein JDK 21 oder 25 und Maven 3.9. Führen Sie diese Befehle im Repository aus. Der erste installiert
LionEngine in der Revision, die der Pin des Repositorys festlegt.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Mit `--original` erhalten Sie die Originalanzeige: 320 x 240 im Fenster, das Spiel in 280 x 208, 50 Bilder pro Sekunde.
Sie erzwingt die Option „Originalspiel“.

### Android

Sie brauchen die Android SDK Platform 37.2, die Build Tools 36.0.0 und die platform-tools sowie ein Gerät oder einen
Emulator mit API 26 oder neuer.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

Unter Windows verwenden Sie `android/gradlew.bat`.

## Steuerung

| Aktion | Tastatur | Gamepad | Touch |
|---|---|---|---|
| Bewegen, knien, klettern | Pfeiltasten | Steuerkreuz, linker Stick | Steuerkreuz links |
| Sprung | Space, oder Up mit der Option „1 Knopf“ | A | Button |
| Schwert | Control links oder rechts | X | Button |
| Pause | P | Start | |
| Zurück zum Menü | Escape | Back | |
| Screenshot | F12 | | |

Die Tasten und die Gamepad-Knöpfe jedes Spielers legen Sie im Launcher-Menü fest (Optionen, Steuerung, Tasten). Die
Tasten des zweiten Spielers sind für die Modi mit zwei Spielern, die noch kommen. Die Optionen werden in
`options.json` in Ihrem Benutzerdatenordner gespeichert (`~/.local/share/lionheart-remake/` unter Linux,
`%APPDATA%\lionheart-remake\` unter Windows).
