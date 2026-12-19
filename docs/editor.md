# The editor of Lionheart

The editor is the desktop editor of LionEngine with the extension of the game (`editor` module, requirement E1).
Build it with `mvn -q -DskipTests package`, then run `java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources`
from the root (a window with a display, else a command: `validate`, `playtest`, `render`, `serve`, `help`).

## What the extension gives (batch G14)

| Part | What | Where |
|---|---|---|
| Formats | World, stage, theme, actor type, placement, moves, strokes, difficulty, story, options, save, sounds, music, hero frames, gallery lists | `Editor.register` |
| Marks of the cells | `rope`, `climbing`, `damaging`, `deadly`, `destructible`, by bit of `core.Marks`: the tool `Marks` of the level tab paints them | `Editor.MARK_NAMES` |
| Start levels | The level of the first stage of the story, and the dusk stage: `View > Stage map` starts there | `Editor.startLevel` |
| Checks of a stage | `validate` and the problems panel read each level a stage file plays, with the links of its exits (exit to nowhere). `StageChecks` lists a level without entry (missing start) and the cells whose pair of tiles was never seen in the original maps of its tileset (unknown pair) | `StageChecks` |
| Play | The playtest hook plays any stage file alone; a script ends when the stage ends by its exit | `PlayScenePlaytest` |
| Brush measure | The table and pictures below | `BrushMeasure` |
| Dusk stage | A short stage drawn with the brush, its theme from the generator | `DuskStage`, `DuskTheme` |

Commands (from the root, after the package):

```
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.BrushMeasure game/src/main/resources <pictures folder>
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.StageChecks game/src/main/resources worlds/custom/levels/dusk/stage.json
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.DuskStage game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar playtest game/src/main/resources/playtests/stage-dusk.json game/src/main/resources
```

## The brush, the blocks and the assistant (E2)

The three levels of E2 are tools of the engine window (level tab of a `lionengine.level` file, engine revision 03771d01):

- `Block`: blocks of cells and marks cut from a level, kept in a `lionengine.blocks` file, put with one click.
- `Brush`: the palette lists the classes of the tileset (`empty`, `empty, sides 100` for a floor, the slopes with their two heights,
  the marks); a drag paints a class, the release fills the painted cells with tiles whose pairs were seen in every level of the project
  with that tileset. The cells where nothing fits are reported in red and listed under the palette.
- Assistant (tiles offered by their neighbours, best first, red pair, "accept" teaches it): in the engine window since 03771d01
  (engine #1387, ADR-0447 of the engine): below the brush palette, the tiles seen next to the cell under the pointer, `Put`,
  `Accept` and the toggle `Unseen pairs`; headless, `LevelBrush.suggest`, `isSeen`, `getUnseen` and `accept`. Nothing to register.

The classes of a tileset are its collisions: in Lionheart only the floors, slopes, ropes and marked cells collide, so one class,
`empty`, holds the sky, the backdrops, the inside of the ground and every decoration (24,024 of the 24,768 cells of 1-1).

## Measure of the brush

`BrushMeasure`, seed 1993: for each tileset of the original worlds, 20 areas of 24 x 16 cells drawn at random among its maps (at least
25 % of each area not the most frequent tile), each area erased and painted again with the classes of its tiles, the cells around kept.
The pairs are learnt from all the maps of the tileset ("all maps", the area itself seen, as `one_choice` of tiling.tsv), then from the
maps of the other stages only, the stage and its hard version left out together ("other stages", as a new stage is made). "No solution"
is the share of the painted cells the brush reports; "same tile", the cells that got the tile of the original again.

| Tiles | Maps | Cells | No solution, all maps | Same tile, all maps | No solution, other stages | Same tile, other stages |
|---|---|---|---|---|---|---|
| 1-1 | 1-1h 1-1 1-2 1-3 | 7680 | 0.0 % (0) | 69.6 % (5345) | 21.0 % (1609) | 51.7 % (3967) |
| 1-e | 1-e | 7680 | 0.0 % (0) | 76.1 % (5842) | - | - |
| 2-1 | 2-1h 2-1 2-2h 2-2 | 7680 | 0.0 % (0) | 72.9 % (5597) | 27.3 % (2096) | 50.7 % (3891) |
| 3-1 | 3-1h 3-1 3-2h 3-2 3-3 | 7680 | 0.0 % (0) | 67.1 % (5155) | 17.5 % (1341) | 48.8 % (3751) |
| 4-1 | 4-1 | 7680 | 0.0 % (0) | 84.2 % (6466) | - | - |
| 5-1 | 5-1 | 7680 | 0.0 % (0) | 71.5 % (5490) | - | - |
| 5-e | 5-e | 7680 | 0.0 % (0) | 79.5 % (6108) | - | - |
| 6-1 | 6-1 | 7680 | 0.0 % (0) | 99.8 % (7664) | - | - |
| 6-e | 6-e | 7680 | 0.0 % (0) | 100.0 % (7680) | - | - |
| 7-1 | 7-1 | 7680 | 0.0 % (0) | 97.8 % (7510) | - | - |
| 7-2 | 7-2 | 7680 | 0.0 % (0) | 100.0 % (7680) | - | - |
| 8-1 | 8-1 | 7680 | 0.0 % (0) | 78.9 % (6056) | - | - |

"-": one stage only, nothing left to learn from. In the swamp, 18 of the 1,609 cells have a class no other stage has a tile of.
`BrushMeasureTest` keeps the numbers of the swamp. The pictures (`swamp-area-1.png` to `-6.png`, before on the left, after on the
right, the area in yellow, the cells without a solution in red) are written by the command above, not kept in the repository.

What the pictures show: the floors and slopes come back in their place and the cells next to the kept ones fit well; inside the area
the `empty` class lets the brush put a ground picture in the air or the sky inside the ground, since both are `empty` for the collision.

## The dusk stage

`worlds/custom/levels/dusk/`: 80 x 24 cells, a floor, a slope up, a hole of 3 cells, a slope down, a checkpoint and an exit back to its
start. The shape is drawn as classes (`DuskStage.shape`): the floor and the slopes, `empty` under them, the sky kept as the most frequent
tile of the swamp, the hole kept. The brush learnt the four maps of the swamp; of the seeds 1 to 60 none leaves every cell solved, the
seed 40 leaves the fewest, 59 cells (38 cells with a pair never seen, `StageChecks`). A cell without a solution keeps a tile of its class,
so the collision is the one drawn: only the picture shows a seam. Seen from a blank level, the brush reports more where the shape is
freer: the flat floor alone 0 cells, one slope about 30, a hole about 20; painting the air above the floor as `empty` too doubles them.

Its theme `worlds/custom/theme/dusk.json` is the one of 1-1 recoloured by the theme generator of the engine (`ThemeGenerator`, sky
`#221144` to `#EE7733`, light `#FFAA66`, shade `#332255`, contrast 0.5, 4 bits per component, the Amiga limits on, T3): every colour of
1-1 is a source colour, the lists of colour changes take the generated value at their line, the rest the value at the middle; the sky
is a stop every 8 entries from the top to the horizon colour; the moon of 1-1 is kept, its colours taken from the sky. Its pictures are
copies of those of 1-1, coloured by the theme.
`playtests/stage-dusk.json` ends it: right held, one jump over the hole, the exit at step 558.

## Known missing

| What (E4) | State |
|---|---|
| Objects placed from a list with their picture; drawing of what a type does (path, reach, generator) | Not done. The objects of a stage are in its placement file, not in the object layer of its level (docs/game.md, "Objects of a level"), and the drawings of a game over the level view are in the engine since 03771d01 (`EditorRegistry.getLevelHooks().addDrawing`, engine #1389): not registered by the launcher yet, with the move of the placements |
| Play from the cursor | Not done. The engine gives `Game > Play from cursor` (F5) since 03771d01 (`EditorRegistry.getLevelHooks().setPlayFrom`, a `PlayStart` with the level, its resources as edited and the point in meters, engine #1388): the launcher does not give the hook yet |
| Checks: object without ground | TO BE DEFINED with the move of the placements into the level |
| Stage map | Drawn from the exits of the levels: the exits of the original name their target by the number of the stage in the script (1-1 exits to 2-1 in the map), and the story file links the stages. The map does not follow the story |
| Brush palette | At a window 1280 pixels wide, choosing `Brush` widens the palette over the level view (the view is hidden); seen under xvfb |

## Ideas to go further, not coded

1. Classes of look, not only of collision: a mark of the tileset for the tiles of the sky, one for the inside of the ground, so that
   `empty` splits into air, inside and decoration. The engine already makes a class per mark; the converter would write them.
2. Pairs weighted by their count: a frequent pair first, a rare decoration last (today any value whose pairs were seen).
3. Patterns of 2 x 2 or 3 x 3 cells, as the overlapping model of wave function collapse: a slope keeps its grass, a root its trunk.
4. A larger search: more undo before a cell is reported, or a fill that starts from the most constrained cell.
5. Blocks first, brush at the joins: the measure shows the brush is good when the cells around are original, and poor in open sky.
6. The assistant of E2 in the engine window, so that "accept" teaches a pair and the red cells can be fixed by hand.
