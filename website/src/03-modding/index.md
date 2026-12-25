---
title: How to mod
description: The files of a stage and the steps to make one.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# How to mod

A stage is a plain folder of data files. The game reads it and the editor checks it. No code:
put your files in a folder `data` beside the game, with the paths they have under `game/src/main/resources/`, and start it.
A file there replaces the one of the game, a new file adds to it. On Android the folder is
`Android/data/com.b3dgs.lionheart/files/data`.

The folder `worlds/custom/levels/dusk/` under `game/src/main/resources/` is a complete example. Start from it.

## The files of a stage

| File | Format | Holds |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Theme, level, difficulties, actors, rules (music, hero line) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | The tile layer `ground` and the object layer `objects`: start, checkpoints, exits |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | The objects of the stage (optional) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Sky, colours of the tiles by line, layers, ground, water, and the pictures beside it |
| `playtests/<name>.json` | `lionengine.playtest` | Recorded input from the start to the exit, with what is expected |
| `provenance.json` | `game.provenance` | Author, source, licence and tools of each file of the folder |

A level names its tileset by key, so a new stage can use the tiles of an original world. The colours then come from your
theme. Collision comes from the tile: you never draw it by hand. Marks (`rope`, `climbing`, `damaging`, `deadly`,
`destructible`) are painted over a cell where it must differ.

## The steps

1. Copy the folder of the dusk stage, rename it, and change the keys of `stage.json`.
2. Open `level.json` in the [editor](./01-editor.md). Draw the ground with the brush, or put blocks cut from the original
   maps. Fix the red cells by hand. Place the start, the checkpoints and the exit.
3. Make the theme: copy one of the original and run the generator on it, then change any colour.
4. Write a playtest that ends the stage, and run it.
5. Check the data and the assets.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

A stage played alone starts again at its end. To put it in the game, a story names it in
`stories/<story>/story.json`.
