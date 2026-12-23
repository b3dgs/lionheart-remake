---
title: Cómo hacer mods
description: Los archivos de un nivel y los pasos para crear uno.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# Cómo hacer mods

Un nivel es una simple carpeta de archivos de datos. El juego la lee y el editor la comprueba. Sin código:
compile el juego de nuevo para jugar con sus archivos.

La carpeta `worlds/custom/levels/dusk/` dentro de `game/src/main/resources/` es un ejemplo completo. Empiece por ella.

## Los archivos de un nivel

| Archivo | Formato | Contiene |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Tema, nivel, dificultades, actores, reglas (música, línea del héroe) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | La capa de baldosas `ground` y la capa de objetos `objects`: inicio, puntos de control, salidas |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | Los objetos del nivel (opcional) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Cielo, colores de las baldosas por línea, capas, suelo, agua y las imágenes que lo acompañan |
| `playtests/<name>.json` | `lionengine.playtest` | Entrada grabada desde el inicio hasta la salida, con lo que se espera |
| `provenance.json` | `game.provenance` | Autor, fuente, licencia y herramientas de cada archivo de la carpeta |

Un nivel nombra su conjunto de baldosas por clave, así que un nivel nuevo puede usar las baldosas de un mundo original. Los
colores vienen entonces de su tema. La colisión viene de la baldosa: nunca se dibuja a mano. Las marcas (`rope`,
`climbing`, `damaging`, `deadly`, `destructible`) se pintan sobre una celda donde deba ser distinta.

## Los pasos

1. Copie la carpeta del nivel del crepúsculo, cámbiele el nombre y cambie las claves de `stage.json`.
2. Abra `level.json` en el [editor](./01-editor.md). Dibuje el suelo con el pincel, o coloque bloques recortados de los
   mapas originales. Corrija a mano las celdas rojas. Coloque el inicio, los puntos de control y la salida.
3. Cree el tema: copie uno de los originales, ejecute el generador sobre él y después cambie cualquier color.
4. Escriba una prueba de juego que termine el nivel y ejecútela.
5. Compruebe los datos y los recursos.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

Un nivel jugado por separado vuelve a empezar al llegar a su final. Para incluirlo en el juego, una historia lo nombra en
`stories/<story>/story.json`.
