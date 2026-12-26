# Making a stage

A stage of the remake is a plain folder of data files (requirement E5), read by the game and checked by the editor
([editor.md](editor.md)). It needs no code and no build: the game reads your files from its data folder
([below](#playing-your-files)). `worlds/custom/levels/dusk/` under `game/src/main/resources/` is a complete example.

## Playing your files

The game looks for a folder named `data` when it starts, and reads it before the files of its package:

- a file there replaces the packaged file of the same path (texts, pictures, sounds, music, levels, themes, worlds);
- a new file adds to them; a list that names files, such as `stories/stories.json`, is replaced by your copy to name a new one;
- without the folder, or with an empty one, nothing changes.

| System | Where the folder is |
|---|---|
| Windows package | `data` beside `LionheartRemake.exe` |
| Linux package | `data`, at the root of the application, beside `bin` and `lib` |
| Jar (`java -jar`) | `data` beside the jar, whatever the folder you start it from |
| Android | `Android/data/com.b3dgs.lionheart/files/data` of the shared storage; recent systems hide it from file managers, copy to it from a computer (USB or `adb push`) |

The paths in the folder are those of `game/src/main/resources/`, which are also those inside the jar (a jar is a zip
archive). Names are compared with their case. A link that leaves the folder is not followed.

For example, to change a text on Linux, copy `strings/en.json` of the package to `data/strings/en.json`, change a
value and start the game. The whole file replaces the packaged one, so keep all its keys.

A file `<name>-override.<ext>` is read instead of `<name>.<ext>`. Your files come first: your `stage.json` wins over a
packaged `stage-override.json`, and your `stage-override.json` wins over both.

The log tells the folder used when the game starts (`Data folder ...`). A broken file of the folder is refused as a
packaged one would be, with its name. Remove the folder to play the game as released.

## The files

| File | Format | Holds |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` 1 | The theme, the level, the difficulties, the actors, the rules (music, hero line) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` 1 | The tile layer `ground` over a tileset, the object layer `objects` with an entry (the start), checkpoints and exits |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` 1 | The objects of the stage (optional) |
| `worlds/<world>/levels/<stage>/waves.json` | `lionheart.waves` 1 | The waves of an arena, named by the member `arena` of its stage file ([battle](remake/battle.md)) |
| `worlds/<world>/levels/<stage>/supply.json` | `lionheart.supply` 1 | What comes from time to time in an arena, named by the member `arena` of its stage file ([versus](remake/versus.md)) |
| `hero/colors.json` | `lionheart.hero-colors` 1 | The colours of the clothes of each player ([versus](remake/versus.md)) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` 1 | Sky, colours of the tiles by line, registers, layers, ground, water; its pictures beside it |
| `playtests/<name>.json` | `lionengine.playtest` 1 | Input of a run from the start to the exit, with what is expected; its `level` is a stage file, or the level or the differences of one of its difficulties (`.../1-1/hard/level.json`, `.../1-2/hard.json`) |
| `provenance.json` | `game.provenance` 1 | Author, source, licence and tools of each file of the folder |

A level names its tileset by key: a new stage can use the tileset of an original world (`worlds/world-1/tilesets/1-1.json`);
the colours of its tiles then come from the theme of the stage. The collision comes from the tile, never drawn by hand (E3);
the marks (`rope`, `climbing`, `damaging`, `deadly`, `destructible`) are painted over a cell where it must differ.

## Steps

The steps work in `game/src/main/resources/` of the sources; copy the finished files to the data folder to play them in a released game.

1. Copy the folder of the dusk stage and rename it; change the keys of `stage.json`.
2. Open `level.json` in the editor: draw the ground with the `Brush` (floors, slopes and the ground under them), or put `Block`s cut
   from the original maps; fix the red cells by hand. Place the entry (`Entry`), the checkpoints and the exit (`Exit`, its level and entry).
3. Make the theme: copy a theme of the original and run the generator on it (`editor.theme.ThemeTool`, [editor.md](editor.md), "The themes"), then change any colour.
4. Write a playtest that ends the stage and run it: `java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources`.
5. Check: `java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources`, then `StageChecks` for a missing start
   and the pairs of tiles never seen, and `python3 -I scripts/check-assets.py --require-editor` for the names and the provenance.

A stage played alone starts again at its end. To put it in the game, a story names it (`stories/<story>/story.json`, `lionheart.story` 1).
The `passage` of a story link is optional: `cut`, `fade` or `seamless`; without it the stage ends as in the original.

`themeChange` of `stage.json` (`theme`, `from`, optional `to`, in cells) slides the colours to another theme in a part of the stage:
[themes.md](remake/themes.md), "Slide between two themes".
