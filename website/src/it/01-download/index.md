---
title: Download
description: I pacchetti del remake, come compilarlo dai sorgenti e i comandi.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Download

::: warning La versione 2.0.0 non è ancora stata pubblicata
La versione 2.0.0 è una release candidate. Il proprietario non l'ha pubblicata. Fino ad allora, la
[pagina delle release](https://github.com/b3dgs/lionheart-remake/releases) contiene le release del remake precedente,
fino alla 1.3.0. Questo sito non offre alcun file.
:::

<img src="/shots/remake-title.png" alt="Il menu principale del remake, con il logo dell'originale">

## Pacchetti

La build lunga del repository crea i pacchetti, come artefatti delle sue esecuzioni.

| Pacchetto | Contenuto |
|---|---|
| Windows | L'applicazione con il proprio runtime Java |
| Linux | L'applicazione con il proprio runtime Java |
| Android | Un APK di debug per i test, e un bundle di release non firmato (Android 8 e successivi) |

La release, quando esisterà, sarà nella [pagina delle release](https://github.com/b3dgs/lionheart-remake/releases).

## Compilare dai sorgenti

Ti servono un JDK 21 o 25 e Maven 3.9. Esegui questi comandi dal repository. Il primo installa LionEngine alla revisione
fissata dal pin del repository.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Aggiungi `--original` per ottenere la visualizzazione originale: 320 x 240 in finestra, il gioco in 280 x 208, 50
immagini al secondo. Impone l'opzione "Gioco originale".

### Android

Ti servono Android SDK Platform 37.2, Build Tools 36.0.0 e platform-tools, e un dispositivo o un emulatore con API 26 o
successiva.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

Su Windows, usa `android/gradlew.bat`.

## Comandi

| Azione | Tastiera | Gamepad | Touch |
|---|---|---|---|
| Muoversi, inginocchiarsi, arrampicarsi | Frecce | Croce direzionale, levetta sinistra | Croce direzionale a sinistra |
| Salto | Space, o Up con l'opzione "1 pulsante" | A | Pulsante |
| Spada | Control sinistro o destro | X | Pulsante |
| Pausa | P | Start | |
| Tornare al menu | Escape | Back | |
| Screenshot | F12 | | |

Imposti i tasti e i pulsanti del gamepad di ogni giocatore nel menu del launcher (Opzioni, Comandi, Tasti). I tasti del
secondo giocatore servono alle modalità a due giocatori, ancora da venire. Le opzioni sono salvate in
`options.json` nella tua cartella dei dati utente (`~/.local/share/lionheart-remake/` su Linux,
`%APPDATA%\lionheart-remake\` su Windows).
