# Desert, a new world

New art for an extra world of the remake, in the manner of the swamp (world 1) and of the volcano (world 4), with three themes
as the three stages of the swamp: **dusk**, **day**, **dawn**. Everything here is drawn by
[tools/Desert.java](Desert.java); no picture of the original is in the tiles, the scenery, the layers or the
monsters. The original was looked at for its shapes and its rules. The hero and the panel of the previews do come from it.

```powershell
java tools/Desert.java build    # writes this folder, except the video and this file
java tools/Desert.java verify   # draws again, compares, checks the rules below
```

![The three themes](themes.png)

`preview.mp4`: the hero crosses the first stage, a third of the way in each theme, 25 s, 852x480, 50 pictures per second, no sound.

The boss of this world, a giant of bones, has its own document: [BOSS.md](BOSS.md).

## What was taken from the two worlds

| Part | Swamp | Volcano | Desert |
|---|---|---|---|
| Ground | Thin lit crust with a fringe of moss, big bulbs, roots, then the dark | Flat plate, cells of rock that glow | Crust of sand with a fringe, big bulbs smooth or cracked among small stones, dry roots, then the dark |
| Slopes | 30 degrees | None | 30 degrees |
| Islands | Hang, with roots under them | Blunt cones | Blunt cones with hanging roots |
| Plants | Tendrils that end in a curl, palm trees, cones | None | Dead thorny vines with the same curls, a dead tree whose last shoots curl, cones of hard earth |
| Rocks | None | Needles of broken rock | Needles of broken rock, piles of stones, an arch |
| Mountains | Peaks that curl as a wave, 7 colours | The same shape, far and near layers | Peaks of banded sandstone that curl, far and near layers, 7 colours |
| Sky | Six bands of heaped clouds | Stars | Six bands of heaped clouds |
| Plain | Marsh: ripples, each line with its width | Lava: cracked cells, same rule | Dry cracked earth, same rule |
| Liquid | Water | Lava | Quicksand |

## Three themes, one set of pictures

As in the swamp, a theme changes no picture: only the three lists of colours and a few values.

| Theme | Sky | Rock and sand | In the sky |
|---|---|---|---|
| `dusk` | Violet to orange | Orange with violet shadows | Crescent of moon |
| `day` | Deep blue, warm at the horizon | Yellow with brown shadows | Sun |
| `dawn` | Pale violet and blue to yellow | Pink and grey | Sun |

Each folder `dusk/`, `day/`, `dawn/` holds:

| File | Content |
|---|---|
| `lists.tsv` | `FOR-1`, `FOR-2` and `FOR-boss`, the lists of the tiles of the two stages and of the place of the boss, and `BCK`, in the columns of `original/colors/lists.tsv`: entry, colour number, value |
| `sky.tsv` | The sky, in the columns of `original/colors/sky.tsv`: two colours per entry, shown in turn |
| `theme.tsv` | Picture and offsets of the sun or moon; the four sets of colours of the tiles, `tiles_0` at the top of a map to `tiles_3` at its bottom; colours of the clouds before their first entry; sets written at the first line of the mountains and of the plain; colours of the waves, of the quicksand, fade |
| `preview.png`, `preview-arch.png`, `preview-bones.png` | Views of 426x240 of the first stage, enlarged 3 times |
| `stage-1.png`, `stage-2.png` | The whole stages with layers and monsters, 1792x320 and 2048x448 |
| `stage-boss.png`, `preview-boss.png` | The place of the boss, 576x256, and a view of the fight |

The lists have the form of the game ([formats/colors.md](../../docs/reference/formats/colors.md), [formats/copper.md](../../docs/reference/formats/copper.md)):
one entry sets one colour, the colours in turn, so a line differs from the one above by one colour.

| List | Entries | Entry `k` is for | Colours |
|---|---|---|---|
| `FOR` | Height of the map + 32: 352, 480, and 288 for the boss. The first 32 are empty | The line `k - 16` of the map | 1 to 6, tiles and monsters. 7 is black |
| `BCK` | 384. The first 32 are empty | The line `k - 192` of the background, 0 being the top of the mountains | 9 to 11 for the clouds and the plain, 9 to 15 for the mountains |
| `SKY` | 352 | The line `k - 160` of the background | 0 |

`BCK` and `SKY` are 32 entries longer than in the swamp, because the plain is 128 lines high and not 96: enough for a view of
240 lines. The first 352 and 320 entries have the meaning of the game.

**`FOR` of a new stage.** A stage of another height needs its own list, as in the game. It comes from the four sets of
`theme.tsv`: with `H` the height of the map in lines, the entry `k` (from 32 on) sets the colour `(k - 32) mod 6 + 1`; its value
is taken at `a = 3 x min(max(k - 16, 0), H - 1) / (H - 1)`, between the sets `i = min(2, floor(a))` and `i + 1`: each component is
`floor(c[i] + (c[i + 1] - c[i]) x (a - i) + 0.5)`.

## Shared pictures

All pictures have a palette: the number of a pixel is its colour number, 0 is transparent. The colours stored in the files are
those of the day, to look at them; the game applies the lists.

| File | Content |
|---|---|
| `tiles.png`, `tiles.tsv` | The set: 1186 tiles of 16x16, 20 per row, in the order of their numbers; kind, place and usual ground of each one |
| `pieces.tsv`, `pieces/` | The 25 pieces: size in cells and tile of each cell; each piece as a picture |
| `catalogue.png`, `catalogue.tsv`, `catalogue-ground.tsv` | A map of 135x58 cells that shows every tile next to its neighbours |
| `stage-1.tsv`, `stage-2.tsv`, `stage-boss.tsv` | Tile of each cell of the two stages, 112x20 and 128x28, and of the place of the boss, 36x16 |
| `stage-1-ground.tsv`, `stage-2-ground.tsv`, `stage-boss-ground.tsv` | Ground of each cell, the byte of a `.MAP` in hexadecimal, see below |
| `stage-1-objects.tsv`, `stage-2-objects.tsv`, `stage-boss-objects.tsv` | Start, checkpoint, monsters and end of each stage: [Objects of the stages](#objects-of-the-stages) |
| `loading.png` | Picture for the loading of the world: 320x169 and 31 colours after the black, as those of the six worlds of the game. Their golden frame, taken from `original/pictures` (the part that is the same in the six), and in its opening a painting of its own, as theirs: not a view of the game. The hero from behind on a rock, the sun going down behind an arch, the ribs of a giant in the sand, table mountains far away. The opening has the shape given by the owner on 2026-12-24, 152x104 at 83, 38, kept in the program. Its colours are its own: no list applies |
| `boss/` | Parts, animations and moves of the boss: [BOSS.md](BOSS.md) |
| `monsters/` | One strip per animation, looking left |
| `layers/clouds.png` | 768x128, 3 colours, six bands |
| `layers/mountains_far.png`, `mountains_near.png` | 768x51 and 768x13, 7 colours |
| `layers/plain.png` | 768x128, 3 colours |
| `layers/sun.png`, `moon.png` | 32x32, 3 colours |
| `layers/waves.png` | Surface of the quicksand: 7 pictures of 32x16 one under the other, as `sprites/waves.png`, 3 colours |
| `layers/bubble.png` | 8 pictures of 16x16 in the colours of the waves |

## Layers

With `L` the line of the top of the mountains on the screen (`bergePos`) and `x` the position of the view:

| Layer | Lines | Horizontal position | As |
|---|---|---|---|
| Sun or moon | 32 lines, behind everything | Fixed, 45 pixels right of the middle of the view | The moon |
| Clouds | Up to 128 lines above `L` | Six bands of 33, 29, 21, 19, 13 and 13 lines from the top, each with the speed and the first position of the swamp (1.5 to 1/3 pixel per frame), modulo 256 | Swamp |
| Far mountains | `L`, 51 lines | `x / 8` modulo 256 | Volcano |
| Near mountains | `L + 51`, 13 lines | `x / 4` modulo 256 | Volcano |
| Plain | `L + 64`, 128 lines | Line `n` slides by `(161 + 4 n) x d / 256` with `d = (x / 2)` modulo 128 | Marsh and lava |

A layer repeats every 256 pixels and its picture holds three periods, so that a view of 426 fits. The plain is 768 wide for the
same reason. The mountains and the plain have no hole from the line 30 of the mountains on.

**Sun and moon.** The moon of the game has three colours, each one the sky 22, 32 and 39 lines lower: it is the sky shifted
down. The sun and the moon of the desert work the same way with other distances, in `theme.tsv`: 130, 100 and 70 lines for the
colours 1, 2 and 3 of the sun, 130, 100 and 36 for the moon. From its entry 192 the sky is behind the mountains and the plain
and is never seen; these entries hold the colours of the body. So the sun is white hot when the view is low and takes the
colours of the horizon when the view climbs, and its ring always melts in the sky.

**Quicksand.** It is the water of the game with other values:

| Value | Desert | As |
|---|---|---|
| Line | Height of the map - 48 | Swamp |
| Rise and fall | 2 lines, a turn in 256 frames | Volcano |
| Under the surface | The lists stop; colour 0 becomes `quicksand`; the second playfield disappears; the other colours take the fade `7233`: -2, -3, -3 | Volcano |
| Waves | 16 lines from 8 above the surface, shown one frame in two, a new picture every 8 frames | Volcano |
| Wobble | None | Volcano |

The bubbles are an extra: nothing like them is in the water of the game. Sound when the hero sinks: effect 9, as in the water.

## The tile set

A stage is made of tiles only: one layer, as in the game. The set has two parts.

**Ground**, tiles 1 to 771. The picture of the ground repeats every 12 cells and goes black 8 cells under a flat surface, so
the tile of a cell follows from its place: `phase` is its column modulo 12, `row` counts the cells from the surface of its
column, 0 for the cell that holds the surface.

| Kind | Tile | Rows | Ground of the row 0 | Where |
|---|---|---|---|---|
| `flat` | 1 + 12 `row` + `phase` | 0 to 7 | `20` | Under a flat surface |
| `fill` | 97 | | | Black: every cell deeper than the rows of its kind |
| `cliff-left` | 98 + 12 `row` + `phase` | 0 to 7 | `20`, then `08` | First column of a flat land whose left side is free |
| `cliff-right` | 194 + 12 `row` + `phase` | 0 to 7 | `20`, then `04` | Last column of a flat land whose right side is free |
| `rise` | 290 + 108 `half` + 12 `row` + `phase` | 0 to 8 | `09` for the half 0, `29` for the half 1 | Slope that rises to the right; `half` is 0 for its cells 1, 3, 5... and 1 for the cells 2, 4, 6... |
| `fall` | 506 + 108 `half` + 12 `row` + `phase` | 0 to 8 | `21` for the half 0, `01` for the half 1 | Slope that falls to the right, same halves |
| `wall-left`, `wall-right` | 722, 723 | | `08`, `04` | Under a cliff, deeper than its 8 rows |
| `ceiling` | 724 + `phase` | | `10` | Last row of a ground that hangs |
| `ceiling-left`, `ceiling-right` | 736 + `phase`, 748 + `phase` | | `10` | The same under a cliff |
| `thorn` | 760 + `phase` | 0 | `420` | A `flat` tile of the row 0 with sprouts: the ground under thorns, which hurts |

**Pieces**, tiles 772 to 1185: scenery and floating stones, each a block of cells placed as a whole, in `pieces.tsv`. A cell of
a piece that holds nothing has the tile 0 and leaves what is there.

| Pieces | Cells |
|---|---|
| `tree` 9x10, `arch` 12x8, `hoodoo` 4x10, `ruins` 9x7, `bones` 11x4 | Big ones |
| `spire` 7x7, `spire-small` 4x4, `mound` 3x3, `mound-small` 2x2 | Rocks and cones |
| `vine-a` 4x5, `vine-b` 4x4, `vine-c` 5x7, `vine-d` 4x6, `cactus` 4x5, `cactus-big` 4x5 | Plants |
| `rocks-a` 4x2, `rocks-b` 2x1, `grass-a` 3x1, `grass-b` 3x1, `grass-c` 3x2 | Small ones |
| `thorns` 3x2 | Stands on three `thorn` tiles |
| `stone-2`, `stone-3`, `stone-4`, `stone-6`, 3 rows each | Floating stones; their first row is ground, `20` |

The ground of a cell is the usual one of its tile, column `ground` of `tiles.tsv`: the byte of
[formats/map.md](../../docs/reference/formats/map.md) in hexadecimal, with the flag of the tile as a third digit (`4`: damaging). Only the
walls at both ends of a map are added: `04` in the first column, `08` in the last one.

## Building a stage

`stage-2` was made this way to try the set: a climb, stones as stairs, a ground that hangs with a way under it, thorns in that
way, stairs down, a hill. Its 30 pieces and 9 lands are a few lines in the program (`SECOND`).

1. Everything is on the cells. A flat land has its surface on the first line of a row.
2. A slope goes up or down by one row for two cells, over any even number of cells. Slopes and flat lands follow each other
   freely, a peak or a hollow included: no tile is needed for the joints.
3. A free side, a cliff, is only at an end of a flat land. A land with two free sides is at least 2 cells wide.
4. Under each column: 8 rows of its kind, 9 under a slope, then `fill`, or `wall-left` and `wall-right` under a cliff.
5. A ground that hangs ends with a row of `ceiling`, at least 9 rows under its surface, 10 under a slope.
6. A piece of scenery stands on flat ground: its last row is the row above the surface. Pieces may share their empty cells,
   not the others. A floating stone is placed anywhere in the air.
7. Thorns: groups of 3 cells on flat ground. The 3 `flat` tiles of the surface become `thorn` tiles, and a piece `thorns`
   stands on them.
8. The quicksand is 48 lines above the bottom of the map, whatever is drawn there.

`catalogue.tsv` holds every tile with its neighbours, for a tool that learns which tiles go together: 12 lands with two free
sides, one at each phase; a line of slopes with both halves at each phase; every piece on a flat land.

The lands are drawn by the program and the tiles are cut from them. `verify` builds each stage twice, from the tiles and
straight from its lands and pieces, and the two pictures must be the same; it also searches the ground of each column as the
game does and compares it with the picture.

## Monsters

Sizes are those of a picture. The times were chosen for the previews and the behaviours are proposals; nothing here was played.

| Monster | Size | Animations (pictures, ticks each at 50 Hz) | Proposal |
|---|---|---|---|
| Scorpion | 96x64, feet at line 61 | walk (8, 6), strike (6, 6) | Walks to and fro; strikes with the tail when the hero is in front. Hit on picture 4 |
| Worm | 80x80, sand at line 76 | rise (6, 8), sway (8, 8) | Hidden in the sand, rises when the hero comes near, goes back with `rise` reversed |
| Scarab | 48x32, feet at line 26 | walk (8, 4) | Small and quick, one hit |
| Vulture | 96x80 | fly (8, 5) | Flies in waves, dives |

There are no pictures for hurt and death: use the flash and the explosion of the original, see [specs/objects.md](../../docs/reference/specs/objects.md).

### Objects of the stages

`stage-1-objects.tsv`, `stage-2-objects.tsv` and `stage-boss-objects.tsv` are a proposal, from the left to the right: 10, 11 and 2
objects. Nothing was played; the monsters of the pictures of the stages are those of the previews, not these.

| Column | Content |
|---|---|
| `object` | `start`, `checkpoint`, `exit`, `scorpion`, `worm`, `scarab`, `vulture`, `boss` |
| `x` | Middle of the object, in pixels from the left of the map |
| `y` | First line of the ground under it, from the top of the map: its feet are on the line above. For a vulture, the middle line of its flight |
| `from`, `to` | Ends of the walk of a scorpion or a scarab, as `x` |
| `next` | Stage that an exit leads to |

The first stage ends in the second, the second in the place of the boss, and the death of the boss ends the world. The boss
comes out of the sand at its `x` when the stage starts.

## Rules checked by `verify`

- every file of the folder is written again and is the same; nothing else is in the folder but this file and the video;
- tiles, scenery and monsters use 7 colours; clouds, plain, sun, moon, waves and bubbles 3; mountains 7; the loading picture 31;
- at most 16 pictures per animation of a monster and per part of the boss, sizes that are multiples of 16;
- the layers repeat every 256 pixels; mountains without hole from their line 30, plain without hole;
- in each theme one colour at most changes from a line to the next, except at the first line of the mountains and of the plain;
- `tiles.png` is the set, at most 2047 tiles: the number of a tile has 11 bits in a `.MAP`;
- each stage built from the tiles is, pixel for pixel, the picture drawn straight from its lands and pieces;
- the files of each stage give its cells back, and the ground of every cell is the usual one of its tile, but for the walls at
  both ends of the map;
- the ground of the cells is the ground that is drawn, in every column;
- the catalogue shows every tile;
- each stage has one start and one end; an object stands on flat ground that does not hurt, with two free cells above it, along
  its whole walk; a vulture has free cells around it;
- the fight of the video ends, and the boss stays on its table whatever the hero does ([BOSS.md](BOSS.md), "The place");
- the rules of "Building a stage" hold: the program stops on a land off the cells, a slope of another angle, a cliff on a
  slope, a hanging ground that is too thin, two pieces in the same cell, thorns that are not on flat ground.

## Different from the game, on purpose

- A layer repeats every 256 pixels and is 768 wide; the swamp repeats every 160 in pictures of 480.
- Far and near mountains as the volcano, but in 7 colours as the swamp.
- The plain and the two lists that colour it are 32 lines longer.
- The sun takes the sky further down than the moon of the game, and each theme names its picture.
- The memory of the machine was not looked at.

## Review of 2026-12-22

The first version was one theme. What was wrong against the game, and is corrected:

| Was | Now |
|---|---|
| Ground made of courses of cut stones, as a wall | Crust, bulbs, stones and roots, as the ground of the swamp |
| Slopes drawn as curves, 96 pixels long | Slopes of 30 degrees on the cells, the ground byte of each cell given |
| Second floating stone half a cell off the grid | On the grid: found by the new check |
| Realistic table mountains, flat streaks of dust | Peaks that curl and heaped clouds, as both worlds |
| Sun of 48 pixels with its own list and an edge mixed with the sky | 32 pixels, 3 colours taken from the sky, as the moon |
| Mud: 8 pictures of 64x20 in 4 colours, 24 lines above the bottom, colours multiplied | Quicksand: 7 pictures of 32x16 in 3 colours, 48 lines, fade in the form of the game |
| Plain computed for each view, its picture not usable | A picture that slides as the marsh |
| One file of colours in its own form, several colours changing on the same line in the background | `FOR`, `BCK` and `SKY` in the form of the game, one colour per line |
| Pictures in true colours | Pictures with a palette, the pixel is the colour number |
| Scenery: no plant of the kind of the game | Vines and curls of the swamp, needles of the volcano |
| 620 tiles cut from one drawn level, scenery and ground mixed in the same tiles: no other stage could be made | A set of 1186 tiles whose numbers follow a rule, pieces apart from the ground, undersides and walls added, a second stage built with it |
| Cliffs that lean up to 45 pixels into the ground, ground that never ends | Cliffs inside their first cell, ground black after 8 cells |

## Known weak points

- Monsters and boss have the colours of the ground, as in the swamp, so they stand out less than the hero: accepted by the owner
  on 2026-12-22.
- The ground repeats every 192 pixels, 12 cells: there is one picture of each place, no variants.
- Only slopes of 30 degrees are drawn; the game also has 45 and 60 degrees.
- Scenery stands on flat ground only, and two pieces cannot cross: the game has one layer of tiles.
- A ground that hangs is at least 9 cells thick; thinner ones are the floating stones.
- The music, music/desert.txt, was checked by measure only: nobody has listened to it yet.
