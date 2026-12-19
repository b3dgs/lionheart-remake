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
| Line tool | A line of ground drawn as a polyline, its ends and its fill written with columns learnt from the maps, and the cut of what has no solution (batch F6) | `LineBrush`, `LineCut`, `LineMeasure` |
| Dusk stage | A short stage drawn with the brush, its theme from the generator | `DuskStage`, `DuskTheme` |

Commands (from the root, after the package):

```
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.BrushMeasure game/src/main/resources <pictures folder>
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.StageChecks game/src/main/resources worlds/custom/levels/dusk/stage.json
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.DuskStage game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar playtest game/src/main/resources/playtests/stage-dusk.json game/src/main/resources
```

## The brush, the blocks and the assistant (E2)

The three levels of E2 are tools of the engine window (level tab of a `lionengine.level` file, engine revision 05a11d31):

- `Block`: blocks of cells and marks cut from a level, kept in a `lionengine.blocks` file, put with one click.
- `Brush`: the palette lists the classes of the tileset (`empty`, `empty, sides 100` for a floor, the slopes with their two heights,
  the marks); a drag paints a class, the release fills the painted cells with tiles whose pairs were seen in every level of the project
  with that tileset. The cells where nothing fits are reported in red and listed under the palette.
- Assistant (tiles offered by their neighbours, best first, red pair, "accept" teaches it): not in the engine window at this revision.
  The counts it needs are there (`TileAdjacency.getCount`). An engine change request, not written yet.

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

## The line tool (batch F6)

How the stages are made, as the converted maps show it: a line of ground is a run of surface cells, floors and slopes
without marks, the only cells that collide. Under each one the values go down to a fill, a value whose pairs with itself
were seen both ways (in the swamp the sky under its floating grounds, tile 12, or the black inside of a ground, tile 13);
above it they go up to the sky (grass, a stem, at most 4 cells). These values form a column, learnt whole; the column
beside the first and the last of a line, from the sky to the same fill, is its end. The swamp has 7 kinds of columns: the
floor, the two halves of the gentle slope up and down (a row per two cells), the steep slope up and down (two rows per
cell, two surface cells); it has no slope of one row per cell without the rope mark.

| Class | What |
|---|---|
| `Line` | A polyline of points on the edges of the cells, the heights on half cells: `Line.of(1, 14, 6, 14, 10, 16, 14, 16)` |
| `LineSet` | The columns learnt from the maps of a tileset, by fill, kind and part (line, left end, right end), their pairs from the `TileAdjacency` of the engine |
| `LineBrush` | Draws a line: a left end, a column per column of the line, a right end, then the fill down to the bottom of the area. It chooses exactly (dynamic programming along the chain) the columns with the fewest unseen pairs, the sky of the set taken around the line, a seeded draw among the best weighted by their counts. The cells come out as `LevelEdits.Cell`, as from `LevelBrush.paint` |
| `LineCut` | The cut, below |
| `LineMeasure` | The table and pictures below |

The cut explores every line at once, by length: the columns that can be at the last place of the lines of the same kinds
form a set; a line fails when the set of its next kind is empty, or when it could end there (on a whole cell) and no
column of the set fits a right end with the sky beside it. The shortest line that fails loses its last join of kinds (its
first kind if it has one column), and the exploration starts again. What is left is proven: every line the cut allows has
a solution with every pair seen on a blank map of the sky of the set, its lowest point at least 12 rows above the bottom
of the area, and the tool finds it. The columns kept are those of the sets reached.

`LineMeasure`, seed 1993: for each tileset, the most frequent fill, 100 random lines (8 to 40 columns; segments a floor of
1 to 6 columns or a slope of the tileset of 1 to 3 steps; within 8 rows of the start), each drawn on a blank map of the
most frequent value down to its bottom, before the cut; then the same lines when the cut allows them, and 100 new lines
drawn by the same walk with what the cut allows. The drawn cells are the cells of the columns learnt written (not the fill
under them) and the surface cells of a column without any column (no class for its slope, too deep for the area);
"solved", the drawn cells with all four pairs seen.

```
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.LineMeasure game/src/main/resources docs/pictures/brush
```

| Tiles | Fill | Columns seen | Distinct | Kept | Kinds | Joins kept | Solved before | Lines kept | Solved after, same lines | Solved after, new lines |
|---|---|---|---|---|---|---|---|---|---|---|
| 1-1 | 12 | 1088 | 434 | 185 | 7 | 1 of 27 | 83.9 % (17942) | 1 of 100 | 100.0 % (69) | 100.0 % (15315) |
| 1-e | - | 0 | - | - | - | - | - | - | - | - |
| 2-1 | - | 0 | - | - | - | - | - | - | - | - |
| 3-1 | 0 | 1318 | 522 | 291 | 7 | 1 of 27 | 56.1 % (12096) | 2 of 100 | 100.0 % (112) | 100.0 % (8598) |
| 4-1 | 15 | 277 | 151 | 0 | 7 | 0 of 27 | 67.7 % (19807) | 0 of 100 | - | - |
| 5-1 | - | 0 | - | - | - | - | - | - | - | - |
| 5-e | 0 | 301 | 162 | 59 | 5 | 1 of 11 | 82.5 % (4156) | 1 of 100 | 100.0 % (13) | 100.0 % (5914) |
| 6-1 | - | 0 | - | - | - | - | - | - | - | - |
| 6-e | - | 0 | - | - | - | - | - | - | - | - |
| 7-1 | - | 0 | - | - | - | - | - | - | - | - |
| 7-2 | 0 | 2 | 2 | 1 | 1 | 0 of 1 | 0.0 % (12730) | 0 of 100 | - | - |
| 8-1 | 0 | 223 | 86 | 26 | 7 | 1 of 27 | 70.5 % (6104) | 2 of 100 | 100.0 % (61) | 100.0 % (4164) |

- Swamp: before the cut, 83.9 % of the drawn cells have a solution; the seams are at the joins of the slopes. The cut keeps
  one join, floor after floor: the lines it cut first are floor then steep slope (up and down: no column pair fits), a
  gentle slope from the start of a line (up and down), then floor, floor and a gentle slope (up and down). After it, the
  swamp draws flat lines only, of any length, every cell solved (1 of the 100 lines left, and 100 new flat lines). Its
  slopes fit only where they were painted: in the model, 959 of the 996 pairs of neighbour columns of the maps fit, but a
  column fits few columns other than its own neighbours.
- The inside fill of the swamp (13) and the fill of 4-1 (15) keep nothing: no column of them has the sky beside it, so no
  line can start or end.
- 3-1, 5-e and 8-1 reduce to one join too. 2-1 and 7-1 have no column that reaches the sky within 4 cells above and a fill
  within 12 cells under; 7-2 has two columns that do not fit each other.

The pictures `swamp-line-1.png` (sky fill) and `swamp-line-2.png` (inside fill): on the left the same line (a floor, a
gentle slope up, a steep slope up, a gentle slope down, a steep slope down) drawn before the cut, the cells with an unseen
pair framed in red; on the right a floor from the same start to the same end, drawn with what the cut keeps (before the
cut for the inside fill, which keeps nothing: its right end against the sky is red).

What would move to the engine with the brush assistant (b3dgs/lionengine#1387, not used here): the reading of the columns
along the lines of the maps (it needs only `TileClasses`, `TileAdjacency` and the maps), the cells of a polyline from the
slopes of the classes, the chain solver and the cut, as a line fill of `tilemap` next to `TileFill`, and the line as a tool
of the level tab next to `Brush`. The game would keep the measure.

TO BE DEFINED: the cut by the last join of the shortest failing line (another order keeps other joins), the limits of a
column (4 cells above, 12 under), the sky taken around the line by the choice.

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
| Objects placed from a list with their picture; drawing of what a type does (path, reach, generator) | Not done. The objects of a stage are in its placement file, not in the object layer of its level (docs/game.md, "Objects of a level"), and the window has no drawing hook for a game over the level view: engine change request to write, with the move of the placements |
| Play from the cursor | Not done. The window has no command that starts the game of a launcher at a point of the level (the playtest hook gets a level and a seed only): engine change request to write |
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
7. For the line tool: pairs judged by the pixels of their touching edges as well as seen, so that the slopes of the swamp
   fit more than their own neighbours; a column split into a band under the line and a body, chained apart; slopes put as
   blocks cut from the maps; a cut that keeps a join after a least run of floor.
