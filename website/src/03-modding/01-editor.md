---
title: The editor
description: What the desktop editor of the game gives you.
---

<!-- Sources: docs/editor.md -->

# The editor

The editor is the desktop editor of LionEngine with the extension of the game. Build it and start it from the root of the
repository:

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Without a window, the same jar runs commands: `validate`, `playtest`, `render`, `serve` and `help`.

| Part | What it does |
|---|---|
| Formats | Knows every data file of the game: world, stage, theme, actor type, placement, and more |
| Marks of the cells | Paints `rope`, `climbing`, `damaging`, `deadly` and `destructible` |
| Checks of a stage | Reports a missing start, an exit to nowhere, pairs of tiles never seen in the original maps |
| Play | Plays any stage file alone; a script ends when the stage ends by its exit |
| Brush | Draws ground, with an assistant that learns from the maps |
| Line tool | Draws a line of ground as a polyline, its ends and fill learnt from the maps |
| Dusk stage | A short stage drawn with the brush, with a theme from the generator |

Back to [How to mod](./index.md).
