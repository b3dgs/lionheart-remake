# Making a stage

A stage of the remake is a plain folder of data files (requirement E5), read by the game and checked by the editor
([editor.md](editor.md)). It needs no code. The game reads the files of its package only, so build it again to play a new or
changed file (requirement G7 asks for more: [review of G24](batches/review-g24.md), "For the owner"). `worlds/custom/levels/dusk/` under `game/src/main/resources/` is a complete example, made in batch G14.

## The files

| File | Format | Holds |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` 1 | The theme, the level, the difficulties, the actors, the rules (music, hero line) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` 1 | The tile layer `ground` over a tileset, the object layer `objects` with an entry (the start), checkpoints and exits |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` 1 | The objects of the stage (optional) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` 1 | Sky, colours of the tiles by line, registers, layers, ground, water; its pictures beside it |
| `playtests/<name>.json` | `lionengine.playtest` 1 | Input of a run from the start to the exit, with what is expected |
| `provenance.json` | `game.provenance` 1 | Author, source, licence and tools of each file of the folder |

A level names its tileset by key: a new stage can use the tileset of an original world (`worlds/world-1/tilesets/1-1.json`);
the colours of its tiles then come from the theme of the stage. The collision comes from the tile, never drawn by hand (E3);
the marks (`rope`, `climbing`, `damaging`, `deadly`, `destructible`) are painted over a cell where it must differ.

## Steps

1. Copy the folder of the dusk stage and rename it; change the keys of `stage.json`.
2. Open `level.json` in the editor: draw the ground with the `Brush` (floors, slopes and the ground under them), or put `Block`s cut
   from the original maps; fix the red cells by hand. Place the entry (`Entry`), the checkpoints and the exit (`Exit`, its level and entry).
3. Make the theme: copy a theme of the original and run the generator on it (`DuskTheme` does it for a dusk), then change any colour.
4. Write a playtest that ends the stage and run it: `java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources`.
5. Check: `java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources`, then `StageChecks` for a missing start
   and the pairs of tiles never seen, and `python3 -I scripts/check-assets.py --require-editor` for the names and the provenance.

A stage played alone starts again at its end. To put it in the game, a story names it (`stories/<story>/story.json`, `lionheart.story` 1).
