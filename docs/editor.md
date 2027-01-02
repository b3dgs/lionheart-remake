# The editor of Lionheart

The editor is the desktop editor of LionEngine with the extension of the game (`editor` module, requirement E1).
Build it with `mvn -q -DskipTests package`, then run `java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources`
from the root (a window with a display, else a command: `validate`, `playtest`, `render`, `serve`, `help`...).

## What the extension gives

| Part | What | Where |
|---|---|---|
| Formats | World, stage, theme, choices of a theme, actor type, placement, differences of a hard level, moves, strokes, difficulty, story, list of the story sets, options, save, best times, sounds, music, hero frames, gallery lists, places of the blocks of the random levels, the three formats of the cinematics | `Editor.register` |
| Marks of the cells | `rope`, `climbing`, `damaging`, `deadly`, `destructible`, then the floors and the walls of the original kept ([levels.md](levels.md)), by bit of `core.Marks`: the tool `Marks` of the level tab paints them | `Editor.MARK_NAMES` |
| Start levels | The level of the first stage of the story, and the dusk stage: `View > Stage map` starts there | `Editor.startLevel` |
| Checks of a stage | `validate` and the problems panel read each level a stage file plays, with the links of its exits (exit to nowhere). `StageChecks` lists a level without entry (missing start) and the cells whose pair of tiles was never seen in the original maps of its tileset, or in its catalogue `brush/catalogue.json` for a tileset drawn for the remake (unknown pair) | `StageChecks` |
| Check of the routes | `ReachCheck` lists each checkpoint and each exit of a stage with the steps of a route of the real hero, or no route found (below) | `ReachCheck`, `StageRoutes` |
| Play | The playtest hook plays any stage file alone; a script ends when the stage ends by its exit | `PlayScenePlaytest` |
| Brush measure | The table below and the pictures the command writes | `BrushMeasure` |
| Line tool | A line of ground drawn as a polyline, its ends and its fill written with columns learnt from the maps, and the cut of what has no solution | `LineBrush`, `LineCut`, `LineMeasure` |
| Dusk stage | A short stage drawn with the brush, its theme from the generator | `DuskStage` |
| Themes | A theme made from an hour, warm or cold, a contrast, inside the limits of the Amiga (below) | `theme.ThemeTool`, `theme.ThemeInspector`, `theme.AmigaLimits` |
| Tools of the window | `Ground brush`, `Decorations`, `Move` and `Checkpoints` of LionEngine, `Objects` of the game, in the tool strip of a level ([below](#the-tools-of-the-window)) | `Editor.getTools`, `ground.KeptFloors`, `object.ObjectTool` |
| Theme editor | The sky, the colours and the background of a theme, with its live picture ([below](#the-theme-editor)) | `scenery.ThemeEditor`, `scenery.ThemePreview` |
| Names and icons | Each format has a name and an icon in the file tree and the tabs | `GameFormats` |
| Stages that meet | The two stages of the passage without interruption, and the check of their edges (below) | `MeetStages`, `SeamChecks` |
| Random blocks | The blocks of the random levels cut from the maps of the swamp (below) | `RandomBlocks`, `RandomBlocksTable`, `RandomBlocksPicture` |

Commands (from the root, after the package):

```
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.BrushMeasure game/src/main/resources <pictures folder>
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.StageChecks game/src/main/resources worlds/custom/levels/dusk/stage.json
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.ReachCheck game/src/main/resources worlds/custom/levels/dusk/stage.json [levels]
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.DuskStage game/src/main/resources
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.theme.ThemeTool game/src/main/resources worlds/custom/theme/dusk.json [options]
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.RandomBlocks game/src/main/resources
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.RandomBlocksPicture game/src/main/resources docs/pictures/random/blocks.png
java -jar editor/target/lionheart-remake-editor.jar playtest game/src/main/resources/playtests/stage-dusk.json game/src/main/resources
```

## The check of the routes

`ReachCheck` (E4) searches with the real hero (docs/levels.md, "Can this place be reached") a route to each checkpoint, by its order,
then to each exit, in the levels of a difficulty (`normal` by default). The hero starts where the game puts him: at the start or at the
restart of a checkpoint of a lower order, the nearest first, then the one just before. A checkpoint without route does not stop the
check. A route may cost hit points, never a life. A line for each place, as soon as it is known:

```
checkpoint-hole: reached from start in 340 steps, 0 hit points lost
high: no route found from low within 12000 tries, nearest place 12.5, 5.2 in 36 steps
```

No route found is a warning, not a proof. It takes seconds to a minute (measures in docs/levels.md), more for places without route
(up to 12,000 tries for each start). It is a command: the extension of the editor has no hook for a task that runs apart from
its window. Not made for a boss, a duelist who bars the way (2-1), the ride (5-1) or the flight (6-1).

## The blocks of the random levels

`RandomBlocks` (E7) writes `worlds/random/blocks.json` and `places.json` from the table `RandomBlocksTable`: for each block a stage of the
swamp, a rectangle, the row of the ground on its left and on its right. To add a block, add its line, run the tool, then its route
([levels.md](levels.md), "The random levels"). The blocks and the joiner are in [remake/random-levels.md](remake/random-levels.md). For each line, in order:

1. The rectangle is cut, cells and marks. A row under the map is sky.
2. Under a floor of the flat ground whose cells go down to the bottom of the rectangle or of the map (a trunk, a ground that the map ends),
   the ground of the pattern takes their place.
3. The creepers that a side of the rectangle cuts are taken away, plain grass at their feet.
4. Every other group of cells that a side cuts is taken away, but the ground of the entry and of the exit.
5. The pattern of the flat ground, 11 columns, continues the ground on both sides: the fewest columns whose pairs of tiles beside the cut were
   seen in the maps (`DuskStage.LEARNT`). A line for which there are none is refused.
6. The pickups of the rectangle follow: crystals, both potions, extra lives; no sword, no amulet, nothing attached to another object.

`RandomBlocksTest` proves the committed files and that no pair of tiles was never seen, in the blocks, around them and at each seam.

## The brush, the blocks and the assistant (E2)

The three levels of E2 are tools of the engine window (level tab of a `lionengine.level` file):

- `Block`: blocks of cells and marks cut from a level, kept in a `lionengine.blocks` file, put with one click.
- `Brush`: the palette lists the classes of the tileset (`empty`, `empty, sides 100` for a floor, the slopes with their two heights,
  the marks); a drag paints a class, the release fills the painted cells with tiles whose pairs were seen in every level of the project
  with that tileset. The cells where nothing fits are reported in red and listed under the palette.
- Assistant (tiles offered by their neighbours, best first, red pair, "accept" teaches it): in the engine window, below the brush palette, the tiles seen next to the cell under the pointer, `Put`,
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
right, the area in yellow, the cells without a solution in red) are written by the command above into its pictures folder, not
kept in the repository.

What the pictures show: the floors and slopes come back in their place and the cells next to the kept ones fit well; inside the area
the `empty` class lets the brush put a ground picture in the air or the sky inside the ground, since both are `empty` for the collision.

## The line tool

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
| `LineEdges` | The joins judged by the pixels of the edges (next section) |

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
| 1-1 | 12 | 1081 | 430 | 185 | 7 | 1 of 27 | 83.9 % (17898) | 1 of 100 | 100.0 % (68) | 100.0 % (15261) |
| 1-e | - | 0 | - | - | - | - | - | - | - | - |
| 2-1 | - | 0 | - | - | - | - | - | - | - | - |
| 3-1 | 0 | 1316 | 521 | 290 | 7 | 1 of 27 | 56.3 % (12149) | 2 of 100 | 100.0 % (107) | 100.0 % (8958) |
| 4-1 | 15 | 273 | 150 | 0 | 7 | 0 of 27 | 66.4 % (19972) | 0 of 100 | - | - |
| 5-1 | - | 0 | - | - | - | - | - | - | - | - |
| 5-e | 0 | 292 | 161 | 59 | 5 | 1 of 11 | 82.4 % (4769) | 1 of 100 | 100.0 % (11) | 100.0 % (5888) |
| 6-1 | - | 0 | - | - | - | - | - | - | - | - |
| 6-e | - | 0 | - | - | - | - | - | - | - | - |
| 7-1 | - | 0 | - | - | - | - | - | - | - | - |
| 7-2 | 0 | 2 | 2 | 1 | 1 | 0 of 1 | 0.0 % (12730) | 0 of 100 | - | - |
| 8-1 | 0 | 211 | 86 | 26 | 7 | 1 of 27 | 70.3 % (6087) | 2 of 100 | 100.0 % (49) | 100.0 % (4020) |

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

## The joins judged by the edges

Idea 7, asked by the owner: a pair of values side by side (or one over the other) fits when it was seen in the maps,
or when the pixels of its touching edges agree. `LineEdges` reads the tiles from the picture of the tileset the line
tool already draws (`BrushPictures.sheet`); the distance of a pair is the mean, over the 16 touching pixel pairs (the
right column of the left tile against the left column of the right one; the top row of the lower tile against the
bottom row of the upper one), of the RGB distance over its largest value, `0` for two transparent pixels and `1` for a
transparent one against an opaque one (the sky of the swamp, tile 12, is transparent); the orientation of a value is
applied. The threshold of each direction is learnt from the pairs seen: the least distance that accepts 96 % of the
seen joins, each pair counted as many times as the maps hold it (`LineEdges.QUANTILE`).

`LineSet.withEdges(edges)` gives the same columns judged so: the solver chooses the columns with the fewest pairs that
do not fit, a cell is reported when one of its four pairs does not fit, and the cut removes a join of kinds only when no
column pair of that join fits by seen or by edges (the proof is unchanged: every line it allows is drawn with every
pair fitting). `LineDrawn.isJoinedByEdges` tells a drawn cell whose pairs all fit, one of them by its edges only.
Both judges stay: `LineMeasure.Joins.SEEN` (the set as learnt) and `Joins.EDGES`, the default
(`Joins.DEFAULT`) since it keeps the gentle slopes of the swamp.

The measure, same seeds as that of the line tool (100 random lines per tileset, seed 1993), the most frequent fill, judged by the edges;
the table of the line tool above is the same measure judged by the pairs seen only. Its command prints both tables,
then the joins of kinds kept and the choice of the threshold below, and writes the pictures of both. "Pairs by edges only": the pairs of the values
seen in the maps that were never seen and that the edges accept (the pairs seen in brackets). "Cells by edges only": the
drawn cells of the new lines after the cut joined by edges only.

| Tiles | Threshold side, over | Pairs by edges only, side | Pairs by edges only, over | Kept | Joins kept | Solved before | Lines kept | Solved after, same lines | Solved after, new lines | Cells by edges only, new lines |
|---|---|---|---|---|---|---|---|---|---|---|
| 1-1 | 0.313, 0.161 | 325310 (seen 3121) | 171691 (seen 2638) | 385 | 11 of 27 | 97.8 % (18836) | 24 of 100 | 100.0 % (3153) | 100.0 % (16018) | 65.0 % (10404) |
| 1-e | 0.000, 0.000 | 3899 (seen 375) | 3742 (seen 382) | - | - | - | - | - | - | - |
| 2-1 | 0.140, 0.127 | 131855 (seen 1820) | 110345 (seen 1616) | - | - | - | - | - | - | - |
| 3-1 | 0.153, 0.217 | 261473 (seen 3557) | 521508 (seen 3674) | 399 | 1 of 27 | 85.6 % (12985) | 2 of 100 | 100.0 % (121) | 100.0 % (10131) | 30.7 % (3111) |
| 4-1 | 0.113, 0.091 | 68847 (seen 1234) | 41827 (seen 1035) | 0 | 0 of 27 | 78.3 % (19842) | 0 of 100 | - | - | - |
| 5-1 | 0.313, 1.000 | 19344 (seen 437) | 77488 (seen 353) | - | - | - | - | - | - | - |
| 5-e | 1.000, 0.307 | 169717 (seen 852) | 71210 (seen 966) | 161 | 11 of 11 | 100.0 % (10495) | 100 of 100 | 100.0 % (10495) | 100.0 % (10947) | 92.4 % (10110) |
| 6-1 | 0.108, 0.096 | 102333 (seen 885) | 85020 (seen 830) | - | - | - | - | - | - | - |
| 6-e | 0.097, 0.104 | 821 (seen 117) | 814 (seen 117) | - | - | - | - | - | - | - |
| 7-1 | 0.293, 0.250 | 131952 (seen 615) | 115354 (seen 595) | - | - | - | - | - | - | - |
| 7-2 | 0.160, 0.140 | 199081 (seen 582) | 167028 (seen 591) | 2 | 1 of 1 | 100.0 % (12730) | 100 of 100 | 100.0 % (12730) | 100.0 % (13100) | 100.0 % (13100) |
| 8-1 | 0.152, 0.190 | 120366 (seen 943) | 165332 (seen 960) | 82 | 11 of 27 | 99.5 % (7316) | 21 of 100 | 100.0 % (1212) | 100.0 % (7556) | 75.2 % (5681) |

The joins of kinds kept (a gentle slope is two kinds, `a` the half that starts on a whole cell; `1:2` one row per two
columns, `2:1` two rows per column):

- 1-1, the swamp: floor > floor, floor > up a, up a > up b, up b > up a, up b > floor, up b > down a, floor > down a,
  down a > down b, down b > down a, down b > floor, down b > up a. Every gentle slope, up and down, after a floor or
  after each other; 10 of the 11 joins are kept by edges only (the pairs seen keep floor > floor alone). The steep
  slopes (2:1) are still cut, at any threshold measured: their columns meet the floor with whole cells of ground against
  the transparent sky.
- 8-1 keeps its gentle slopes too (11 of 27, its steep 1:1 slopes cut); 5-e keeps all of its 11 joins, its side
  threshold being 1 (more than 4 % of its seen joins are at the largest distance, so every pair is accepted);
  3-1 and 7-2 keep floor > floor; 4-1 keeps nothing (no column of its fill beside the sky, as with the pairs seen).
- Solved before the cut: the swamp from 83.9 % to 97.8 % of the drawn cells, 3-1 from 56.3 to 85.6 %, 4-1 from 66.4
  to 78.3 %, 5-e from 82.4 to 100 %, 7-2 from 0 to 100 %, 8-1 from 70.3 to 99.5 %.

The choice of the threshold, measured on the swamp (`LineMeasure.sweepTable`, printed by the command above): the share of the
seen joins accepted, counted as the maps hold them.

| Share | Threshold side, over | Pairs by edges only, side | Joins kept | Solved before | Lines kept | Cells by edges only, new lines |
|---|---|---|---|---|---|---|
| 0.90 | 1-1 | 0.130, 0.077 | 130460 (seen 3121) | 36529 (seen 2638) | 241 | 1 of 27 | 92.9 % (18569) | 1 of 100 | 100.0 % (69) | 100.0 % (15092) | 21.5 % (3247) |
| 0.95 | 1-1 | 0.261, 0.129 | 285709 (seen 3121) | 117705 (seen 2638) | 350 | 7 of 27 | 97.2 % (18886) | 8 of 100 | 100.0 % (826) | 100.0 % (15178) | 56.8 % (8619) |
| 0.96 | 1-1 | 0.313, 0.161 | 325310 (seen 3121) | 171691 (seen 2638) | 385 | 11 of 27 | 97.8 % (18836) | 24 of 100 | 100.0 % (3153) | 100.0 % (16018) | 65.0 % (10404) |
| 0.97 | 1-1 | 0.375, 0.188 | 363625 (seen 3121) | 215733 (seen 2638) | 387 | 11 of 27 | 98.5 % (18722) | 24 of 100 | 100.0 % (3180) | 100.0 % (15988) | 68.2 % (10906) |
| 0.99 | 1-1 | 0.952, 0.375 | 704601 (seen 3121) | 393875 (seen 2638) | 401 | 11 of 27 | 99.3 % (18774) | 24 of 100 | 100.0 % (3076) | 100.0 % (15873) | 88.0 % (13968) |

96 % is the least share (by 1 %) that keeps the gentle slopes up and down of the swamp, so the strictest that does. The
distance is weak: at that threshold it accepts about a third of all the pairs of the values of the swamp (325310 of
about 666700 side by side), because the transparent sky, the black inside and the dark roots match many tiles. Counted
once each instead of as the maps hold them, 95 % of the distinct seen pairs gives a side threshold of 0.857 (81 % of
random pairs accepted); a prediction of the next pixel from the two last ones (gradient) or the share of equal pixels
did not separate the seen pairs from random ones better (explored, not kept).

The pictures `swamp-line-edges-1.png` (sky fill) and `swamp-line-edges-2.png` (inside fill): on the left the line of
the pictures of the line tool (a floor, a gentle slope up, a steep slope up, a gentle slope down, a steep slope down) drawn before the
cut, judged by the edges; on the right `LineMeasure.PICTURE_EDGES` (the same line with gentle slopes only: a floor, two
gentle slopes up, two down) drawn with what the cut of the edges keeps (before the cut for the inside fill, which still
keeps nothing). The cells joined by edges only are framed in yellow, the cells reported in red. Running the measure twice
writes the same bytes (`LineMeasureTest`).

TO BE DEFINED: the share of the threshold (96 %, the least that keeps the slopes of the swamp; one threshold per
tileset and direction), a transparent pixel against an opaque one counted as the largest distance, and whether the
owner finds the seams of the right halves acceptable.

## The dusk stage

`worlds/custom/levels/dusk/`: 80 x 24 cells, a floor, a slope up, a hole of 3 cells, a slope down, a checkpoint and an exit back to its
start. The shape is drawn as classes (`DuskStage.shape`): the floor and the slopes, `empty` under them, the sky kept as the most frequent
tile of the swamp, the hole kept. The brush learnt the four maps of the swamp; of the seeds 1 to 60 none leaves every cell solved, the
seed 40 leaves the fewest, 59 cells (38 cells with a pair never seen, `StageChecks`). A cell without a solution keeps a tile of its class,
so the collision is the one drawn: only the picture shows a seam. Seen from a blank level, the brush reports more where the shape is
freer: the flat floor alone 0 cells, one slope about 30, a hole about 20; painting the air above the floor as `empty` too doubles them.

Its theme is `worlds/custom/theme/dusk.json` (next section).
`playtests/stage-dusk.json` ends it: right held, one jump over the hole, the exit at step 558.

## The themes

The generator (T3, package `editor.theme`) makes a theme from a base theme and a few choices, with the theme generator of the engine
(`ThemeGenerator`). `worlds/custom/theme/` holds the four it made from 1-1, any stage file can name them:

| Theme | Hour | Warmth | Contrast | Look |
|---|---|---|---|---|
| `day` | `day` | 0 | 0.55 | Bright and clear, blue sky, white horizon, the sun |
| `dawn` | `dawn` | 0 | 0.5 | Violet to a warm and pale horizon |
| `dusk` | `dusk` | 0 | 0.5 | Violet to an orange horizon |
| `cold` | `day` | -0.8 | 0.3 | Pale blue, low contrast, a pale sun, snow |

- The choices are kept beside the theme, `choices/<theme>.json` (format `lionheart.theme-choices`): the same choices give the same bytes
  (tested). The game never reads them.

| Choice | Option | Value |
|---|---|---|
| Hour | `--hour` | `dawn`, `day`, `dusk`: the top and the horizon of the sky, the light, the shade (`Hour`) |
| Warm or cold | `--warmth` | -1 (cold) to 1 (warm): every colour goes to one cold or warm colour, half way at most |
| Contrast | `--contrast` | 0 to 1: the colours of the base go to the light and to the shade, half way at most |
| Limits | `--limits` | `on` (default) or `off`: the limits of the Amiga |
| Ambience | `--ambience` | `none` (default), `snow`, `embers`, `dust`, `sand`, `leaves`, `fog`, `rain`, `drops`, `wisps`, `fireflies` or `wind`: the ambience of the theme ([remake/themes.md](remake/themes.md)), its tones being the registers of the tiles of the base nearest to its usual colours; `none` leaves out the one of the base |
| Base | `--base` | Theme file recoloured, `worlds/world-1/theme/1-1.json` by default |

- Command: `ThemeTool <data folder> <theme file> [options]`. Without option, the theme is made again from its kept choices. A theme that is
  not there is made and its choices kept.
- Window: open `choices/<theme>.json`, set the choices, press `Make the theme`. The theme is made from the choices shown; save the file to
  keep them.
- Each colour can then be changed in the [theme editor](#the-theme-editor) or by hand in the theme file. A file that is not the one its choices gave was changed by hand: the command
  refuses and names it (`--force` writes over it), the window asks.
- Limits of the Amiga (`AmigaLimits`): 4,096 colours, and one colour change per line in each list of the gradation. The mean of the two
  colours of the sky is not checked: it is what the eye sees of two colours shown in turn. A theme out of the limits is not written, each
  line and colour in excess is named. A theme inside them has `"colorDepth": 4`, so the
  colours that the game computes stay inside too. `ThemeTool <data folder> <theme file> --check` checks a theme changed by hand.
- Colours: the lists go from the light at their top to the shade at their last line; the registers, layers, ground and water take the middle.
  The sky goes evenly from its top to its horizon, at the entry where the sky of the base falls to the colours seen through its ground (224 in
  1-1); those are recoloured as the rest. The hour `day` has the sun; dawn and dusk keep the moon of the base, its colours
  taken from the sky, twice as far under it as in the base.
- Sun: `worlds/custom/theme/sun.png`, drawn by `theme.SunPicture <data folder>`, the same bytes each time (tested).
- Pictures: the game finds the index of a pixel by its colour, `keys` of a layer or of the ground, else `colors`. The layers and the ground
  get the colours of the base as `keys`, their pictures are copies: every colour can be changed by hand without a picture.

## The stages that meet

`MeetStages` writes `meet-1` and `meet-2` of the custom world, one ground cut in two, the last columns of the first being the
first columns of the second. `StageChecks <data> stories/custom/story.json` names the first cell where two stages joined by a
`seamless` link differ (`SeamChecks`, [remake/passage.md](remake/passage.md)); the editor runs the same check when it validates
a story file.

## Objects drawn with their frame

The level tab of the editor, toggle `Game` on, seen under xvfb at 1280 x 800,
the level view only (the file tree and the problems hidden, the panels beside the view pushed aside). Before: the data of the records
only; after: the default frame of each actor type under its data. The pictures are in
[pictures/editor-frames](pictures/editor-frames/README.md).

| Stage | Before | After |
|---|---|---|
| 1-1 | [before-1-1.png](pictures/editor-frames/before-1-1.png) | [after-1-1.png](pictures/editor-frames/after-1-1.png) |
| 3-1 | [before-3-1.png](pictures/editor-frames/before-3-1.png) | [after-3-1.png](pictures/editor-frames/after-3-1.png) |
| 1-e | [before-1-e.png](pictures/editor-frames/before-1-e.png) | [after-1-e.png](pictures/editor-frames/after-1-e.png) |

## The tools of the window

A level opens with five tools at the top of its tool strip. All but `Objects` are tools of LionEngine, which learn from the maps of the
game: the game gives them only what it alone knows (`Editor.getTools`: the floors its cells keep by their marks, the levels that are no
models, the height where the hero comes back). Each one shows its own palette at the right and
says at the bottom what the mouse does. Undo and redo cover them all, whatever the file they write; saving the level saves
the files of its stage they changed.

| Tool | Key | What it does | What it writes |
|---|---|---|---|
| Ground brush | D | Draws the ground, the clouds or the ride with the mouse, the tiles chosen alone | The `ground` layer of the level |
| Decorations | T | Puts a tree, a plant, a spike on a ground that takes it, and takes it away | The `ground` layer of the level |
| Move | V | Takes a whole ground, or a decoration, to drag it or to remove it | The `ground` layer of the level |
| Objects | J | Places, moves, copies, edits and removes the objects | The placement file of the level |
| Checkpoints | C | Adds, moves, orders and removes the checkpoints and the start | The stage and the level files |

**Ground brush.** The palette shows the styles of ground of the tileset, each with a picture drawn by the brush itself and the slopes it
has. They are learnt from every map of the original with this tileset, nothing is set by hand. The levels made for the remake (`custom`,
`test`, `arena`, `training`, the catalogue of the brush) are drawn on but teach nothing.

- The tiles are clean: a spike, a plant or a tree is a decoration, never a part of a ground.
- A style draws only the slopes that the maps repeat for it, a line being one slope from an end to the other:

  | Slope | For a tile up | Where |
  |---|---|---|
  | `2x y` | two columns | the gentle slope of most grounds, the lianas of world 1 to the left |
  | `x y` | one column | worlds 3 and 4, the underworld, the lianas of world 1 to the right |
  | `x 2y` | half a column | the slide of world 1, which the hero goes down by itself |

- Drag sideways for a floor, up or down for a slope: the line follows the pointer on the nearest slope the style has, and ends where the
  maps end it. Where the pointer is near none of them the line is red, and releasing the button changes nothing: the line below the
  view names the slopes of the style. There is no slope between two of them, and no line mixes two slopes.
- The ropes of a tileset are one choice, the last of the list: drag sideways for a level liana, up or down for a hanging one, and
  the nearest the maps have is drawn. Ropes meet and replace ropes only, and pass behind the grounds.
- A line that starts or ends on a ground of its style joins it, and up to three of its columns change when the join needs it. Two slopes
  meet only if the maps make them meet. An end in the open gets the edge of the style, a steep slope a short floor with its edge. A ground
  met within four tiles over or six under the line is replaced. A trunk, too steep to be walked, is covered and never cut.
- The result is shown before the button is released; Escape gives it up.
- `Fill down to the next ground` makes a solid ground with its sides; without it the ground hangs.
- `Erase`, or Ctrl held, takes the ground near the line away and gives new ends to what is left. `Another look` draws the last line
  with other tiles.
- The line under the view counts the joins the original maps never show. They are where to look first, and `Another look` may have
  fewer.
- 6-1 and 5-1 have no ground to walk on but a skyline: drag along the top wanted, and the clouds, or the trees, rocks and bushes of the
  ride, follow the hand with pieces that always join. The ride keeps the height it has in the original. Clouds join at many heights and a cloud does not
  come back at once, but none is taller than those of the original: its tiles hold no more.

**Decorations.** The palette shows what the maps put on their grounds, each alone and once: in the swamp the very small tree,
the medium one and the big one leaning to the left or to the right. What has its own drawing for a slope is there once for each slope
and for the flat, as far as the maps show it: no map has the big tree leaning to the right on a flat ground. A stump of a
slope of the swamp is one object, though its side is drawn in the tile of the slope. Choose one and click a ground: it stands on the
nearest place whose ground has the shape of its foot (flat, or the same slope) and has room for it, anywhere but at the ends of the
ground. It never changes the ground. Its border is red where none does, and the click changes nothing.
Ctrl and a click takes one away and leaves a clean ground.

**Move.** Click a ground to take it from its left border to its right one, with what stands on it, or a decoration to take it alone (Ctrl
takes the ground under it). Drag it: its border is green where it fits, red where it would touch or cover something it does not join,
and there it goes back to its place. Delete removes it. A ground joined to another one has no end of its own: erase a piece between them
first. Grounds and decorations are found again from the tiles each time a level is opened, those of the original too: the level holds tiles
only, as the game reads them.

| Tileset | What is learnt |
|---|---|
| 1-1, 3-1, 5-e, 8-1 | Floors, slopes and decorations |
| 4-1, desert | One ground with its slopes, and decorations |
| u-1 | Floors and the slope `x y`, no decoration |
| 2-1, 7-1 | Floors only: the backgrounds painted in the tiles hide what stands on them |
| 5-1, 6-1 | A skyline. 5-1 (the ride) and 5-e (the ship) are two tilesets and never mix |
| 7-2, 6-e | Nothing: the tools say so. 7-2 is the place of a boss |

Places where an original map is cut in the open, as at the start of 3-3 or on the ship, teach nothing: a ground drawn there again gets
its real border. The corners of the filled grounds hold most of the joins never seen.

**Objects.** The palette lists the types of objects of the stage by group, with their picture, and a field to search them. Choose one and
click to place it. Click an object to select it, drag it to move it, hold Ctrl while dragging to copy it, press Delete to remove
it. The form of the selected object holds its position and the parameters its type reads, with their names and units; its
handles in the view move what a parameter places, such as the ends of a path. The names, groups and parameters are in
`editor/src/main/resources/com/b3dgs/lionheart/editor/object/kinds.json`. The objects that others make are hidden until
`Show the parts other objects make` is set.

**Checkpoints.** The list follows the order of the stage, the start first. `Add checkpoints` then a click adds one. Drag a checkpoint to
move it with the point where the hero comes back, or this point alone; it stays in the level. `Sort by distance` puts them in the order of the route.

`GroundsTest` holds what each tileset teaches. `EverythingTest` opens every file of the game with its view, then uses each tool at random on every level; `ThemeEditorTest` does the
same with the form of each theme in each stage it is offered. Nothing may fail, and no change offered may be refused. A failure names
the last gestures.

## The theme editor

A theme file opens as a picture of the game with the theme, which follows each change while the mouse moves, and three tabs. `Shown in`
chooses the stage of the picture, `Along` and `Height` the place of the camera. The stages offered are those made of the same tiles as the
stages that use the theme (`ThemeStages`): the colours of a theme mean nothing on other tiles. The random stage has no level until it is
played, so it is not offered. A stage that cannot be opened leaves the picture as it is.

- **Sky**: the copper colours as a vertical bar. Drag a handle to move a colour, double click the bar to add one; the line, the red, green and blue
  and the hexadecimal value are beside it. `Start from` takes the sky of another theme, `Colours of the Amiga` keeps the 4,096 of the
  machine.
- **Colours**: the colours of the pictures of the background and of the water. A colour that leaves the palette takes its entry of `shift`
  and `objects` with it, and the colour chosen is the one shown.
- **Background**: the ambience, the water, the ground in perspective, the layers and the moon or sun, from the nearest to the farthest, with
  their picture. `Add`, `Remove`, `Nearer` and `Farther` change the list; the settings of the chosen one are under it. A
  layer added from a picture already used is a copy of this layer with its colours.

A theme converted from the original may be converted again. `Keep as my version` writes the changes in `<name>-override.json` beside it, which
the game reads instead of the file of the original.

![The objects and their palette](pictures/editor-tools/objects.png)

![A liana drawn over a ground, one choice for all of them](pictures/editor-tools/ground.png)

![Trees, a stump and spikes of the swamp on a floor and on a slope](pictures/editor-tools/decorations.png)

![A ground that does not fit where it is dragged](pictures/editor-tools/parts.png)

![Clouds drawn in 6-1](pictures/editor-tools/clouds.png)

![The sky of 4-1](pictures/editor-tools/sky.png)

## Known missing

| What (E4) | State |
|---|---|
| Drawing of what a type does (path, reach, generator) | Drawing partial (`editor.PlacementDrawing`, toggle `Game` of the level tab): for the stage file beside the level shown (or in the folder above, for the level of a difficulty), each record of its placement file is drawn with the default frame of its actor type under its data (`editor.ActorFrame`: the first frame of `idle`, else of the first of `stand`, `move`, `walk`, `fly` the sheet has, else the cell 0 of the sheet through the first animation that shows it; its pivot at the start; never mirrored, as the game draws no actor mirrored and a record has no facing; a type without type file or sheet keeps the data only; pictures below, "Objects drawn with their frame"), its creation area (grey), its start, the top left of the area, with the name of its actor type file or its record number (yellow), a line to its attached record (cyan), and the path of a linear platform, type 0 (green). The reach of a shooter and the area of a generator are TO BE DEFINED per type, with their parameters. |
| Play from the cursor | Done (`editor.CursorPlay`, `Game > Play from cursor`, F5 in the level tab): the stage beside the level, as edited, alone in a window of the original frame three times, 50 frames per second, the keys of the default options, without sound, the hero of the first player at the cell under the pointer (the middle of its bottom); a death restarts at the farthest checkpoint or the start of the stage. Closing the window goes back to the editor. A level without a stage beside it is refused under the view |
| Checks: object without ground | TO BE DEFINED with the move of the placements into the level |
| Stage map | Drawn from the exits of the levels, which the converter writes from the story file: the map follows the story (1-1 exits to 2-1, the secret exit of 4-1 to 8-1) |
| Brush palette | Done in the engine (b3dgs/lionengine#1390): the palettes keep one width whatever the tool, and a wider palette scrolls |

## Ideas to go further, not coded

1. Classes of look, not only of collision: a mark of the tileset for the tiles of the sky, one for the inside of the ground, so that
   `empty` splits into air, inside and decoration. The engine already makes a class per mark; the converter would write them.
2. Pairs weighted by their count: a frequent pair first, a rare decoration last (today any value whose pairs were seen).
3. Patterns of 2 x 2 or 3 x 3 cells, as the overlapping model of wave function collapse: a slope keeps its grass, a root its trunk.
4. A larger search: more undo before a cell is reported, or a fill that starts from the most constrained cell.
5. Blocks first, brush at the joins: the measure shows the brush is good when the cells around are original, and poor in open sky.
6. The assistant of E2 in the engine window, so that "accept" teaches a pair and the red cells can be fixed by hand (done: "The brush,
   the blocks and the assistant").
7. For the line tool: pairs judged by the pixels of their touching edges as well as seen (done: the gentle
   slopes of the swamp fit, not the steep ones); a column split into a band under the line and a body, chained apart;
   slopes put as blocks cut from the maps; a cut that keeps a join after a least run of floor.
