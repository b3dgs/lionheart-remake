---
title: Descargas
description: Los paquetes del remake, cómo compilarlo desde el código fuente y los controles.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Descargas

::: warning La versión 2.0.0 todavía no está publicada
La versión 2.0.0 es una release candidate. El propietario no la ha publicado. Hasta entonces, la
[página de releases](https://github.com/b3dgs/lionheart-remake/releases) contiene las releases del remake anterior,
hasta la 1.3.0. Este sitio no ofrece ningún archivo.
:::

<img src="/shots/remake-title.png" alt="El menú principal del remake, con el logotipo del original">

## Paquetes

El build largo del repositorio crea los paquetes, como artefactos de sus ejecuciones.

| Paquete | Contenido |
|---|---|
| Windows | La aplicación con su propio runtime de Java |
| Linux | La aplicación con su propio runtime de Java |
| Android | Un APK de debug para pruebas y un bundle de release sin firmar (Android 8 y posteriores) |

La release, cuando exista, estará en la [página de releases](https://github.com/b3dgs/lionheart-remake/releases).

## Compilar desde el código fuente

Necesita un JDK 21 o 25 y Maven 3.9. Ejecute estos comandos desde el repositorio. El primero instala LionEngine en la
revisión fijada por el pin del repositorio.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Añada `--original` para obtener la pantalla original: 320 x 240 en una ventana, el juego en 280 x 208, 50 imágenes por
segundo. Impone la opción «Juego original».

### Android

Necesita Android SDK Platform 37.2, Build Tools 36.0.0 y platform-tools, y un dispositivo o emulador con API 26 o
posterior.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

En Windows, use `android/gradlew.bat`.

## Controles

| Acción | Teclado | Mando | Táctil |
|---|---|---|---|
| Moverse, arrodillarse, trepar | Flechas | Cruceta, stick izquierdo | Cruceta a la izquierda |
| Salto | Space, o Up con la opción «1 botón» | A | Botón |
| Espada | Control izquierdo o derecho | X | Botón |
| Pausa | P | Start | |
| Volver al menú | Escape | Back | |
| Captura de pantalla | F12 | | |

Las teclas y los botones del mando de cada jugador se configuran en el menú del launcher (Opciones, Controles, Teclas).
Las teclas del segundo jugador son para los modos de dos jugadores, que aún están por llegar. Las opciones se
guardan en `options.json`, en su carpeta de datos de usuario (`~/.local/share/lionheart-remake/` en Linux,
`%APPDATA%\lionheart-remake\` en Windows).
