# Underworld

Status: spec of the world, its tide, its swimmers and its boss. Owner, 2026-12-22: the default of each of the 13 questions is
taken ([Decisions](#decisions)).

Sources: the branch `old` at `46c2eeb`, its files copied in `original/underworld/`. Paths of `old` are under
`assets/src/main/resources/com/b3dgs/lionheart/`, its classes under `java/lionheart-game/src/main/java/com/b3dgs/lionheart/`. No
code is copied. Texts marked "computed" are not written on `old`: they follow from its numbers. Texts marked "meant" are what the
data intends, where the running result was not checked. "On `old`" is the old remake, the rest is the game.

## Scope

- Underworld is a flooded cave: a tide goes up and down, the hero walks above it, rides logs over it, then fights a giant eye.
- It exists only in the old remake, added in its version 1.2.0 (2022-01-29). The original has no tide, no such actor, no text, no
  picture and no music for it. Its tiles, its texts and its boss are not in `original/`.
- Requirement W3: Underworld is added without changing the code of the other worlds. W2: it is a story of its own. W1: a world is
  a folder, code only for a new behaviour. P7: no new move, swimming is linked to no action.
- The three stages are `stage3.xml`, `stage4.xml` and `stage5.xml` of the sets `veteran` and `beginner`. The set `original` of
  `old` has none of them. The names 1, 2 and 3 below are the numbers of the map files: the stages `u-1`, `u-2` and `u-e` of the
  game, in `worlds/underworld/`, made from the set `veteran`, and `u-1-small`, `u-2-small`, `u-e-small` from the set
  `beginner`.
- The code of the other worlds does not change. What the world adds is data, three actor types (102 to 104) with the values of
  their type files, and two optional members: `tide` of the water of a theme and `ending` of a story file.

### Units

The old remake updates 50 times per second (`Constant.RESOLUTION`: 320 x 240 at 50), and its speeds are pixels per update. **A
number of `old` needs no conversion of rate**: it is a number per step of the new remake, in pixels, y upwards from the bottom of
the map.

| On `old` | In the new remake |
|---|---|
| 1 px per update | 1 px per step = 3.125 m/s |
| 1 px per update² | 156.25 m/s² |
| a delay in milliseconds | steps = ms / 20 |
| `tx`, `ty` of an object | the tile that holds the bottom of its picture if it is 16 px high; feet at `16 ty + 16 - height`; middle at `16 tx + 8`, or `16 tx + 16 - width / 2` |
| `tx`, `ty` of a checkpoint | the feet, `16 tx` and `16 ty`, without shift |
| `sh` of a patrol | speed `2 x sh` px per step (`Constant.WALK_SPEED` is 2) |
| speed of an animation | pictures per step: 0.25 is 4 steps per picture |

## Stages

| Stage | Set | Map file | Tiles, w x h | Start (tx, ty) | Checkpoints | Exit | Next |
|---|---|---|---|---|---|---|---|
| 1 | veteran | `veteran/stage1.lvl` | 249 x 40 | 6, 26.5 | 73, 26.5; 173, 26.5 | 243, 26.5 | 2 |
| 1 | beginner | `beginner/stage1.lvl` | 166 x 32 | 5, 18.5 | 73, 18.5; 119, 18.5 | 161, 18.5 | 2 |
| 2 | veteran | `veteran/stage2.lvl` | 128 x 16 | 4, 7 | 81, 7 | 122, 14 | 3 |
| 2 | beginner | `beginner/stage2.lvl` | 64 x 16 | 4, 7 | 29, 7 | 58, 14 | 3 |
| 3 (boss) | veteran | `veteran/stage3.lvl` | 36 x 13 | 20, 0.5 | none | death of the boss | `stage6.xml`, ancient town |
| 3 (boss) | beginner | `beginner/stage3.lvl` | 36 x 13 | 20, 0.5 | none | death of the boss | `stage6.xml`, ancient town |

Rules of the places: a checkpoint counts within 4 tiles, once the hero is right of it; an exit within 2 tiles. No secret exit, no
amulet. In the game the body of the hero (56 pixels standing) meets an area, so the areas are made for his feet
(`LevelFiles.getArea`): an exit is 4 tiles wide and goes from 1.5 to 2 tiles over its place, a checkpoint 4 tiles wide from 0.5
under to 4 over it. The exit of `u-2` thus asks for a jump from the last ledge. `u-e` has no exit: the victory ends it.

Order on `old`: swamp (stage 1), its secret spider cave (stage 2), then Underworld 1, 2, 3, then the ancient town. Underworld is
therefore an episode between two worlds, not a story of its own.

### Objects

| Object | 1 veteran | 1 beginner | 2 veteran | 2 beginner | 3 (both) |
|---|---|---|---|---|---|
| Sea urchin | 27 | 6 | 3 | 2 | |
| Turtle | 1 | 1 | 5 | 1 | made by the boss |
| Fish | 1 | | | | |
| Floater 1 / Floater 2 | | | 10 / 15 | 4 / 5 | 2 of Floater 3, at the death of the boss |
| Talisman (crystal) | 25 | 9 | 8 | 4 | |
| Small potion | 3 | 1 | 1 | 1 | |
| Big potion | 1 | 1 | | | |
| Extra life | 2 | 1 | | 1 | |
| Boss | | | | | 1 |

The octopus (one picture of 64 x 64, a patrol without values, 2 hit points) has its files but no stage places it: not to convert.
No sword, no amulet.

### Tide

Every stage has moving water: a middle level, plus or minus `waterDepth`, along a cosine. The table gives the level in pixels
above the bottom of the map. The place `a` starts at 0, so a stage starts at **high tide**.

| Stage | `waterDepth` | `waterOffset` | `waterDepthSpeed`, radian per step | Raise | Lowest | Highest | Period (computed) |
|---|---|---|---|---|---|---|---|
| 1 veteran | 160 | 64 | 0.004 | 0 | 64 | 384 | 1571 steps, 31.4 s |
| 1 beginner | 110 | 64 | 0.004 | 0 | 64 | 284 | 1571 steps, 31.4 s |
| 2, both | 48 | 32 | 0.013 | 0 | 32 | 128 | 483 steps, 9.7 s |
| 3, both | 24 | -96 | 0.006 | 128 | 32 | 80 | 1047 steps, 20.9 s |

1. Level = cos(`a`) x depth + depth + offset + raise. `a` grows by the speed at each step.
2. `raise` goes from 0 to its value by 0.48 px per step: in stage 3 the arena is dry at first and fills in 267 steps, 5.3 s.
3. When the boss dies the water stops: neither the tide nor the raise moves any more.
4. A restart after a death starts the raise again, not the place in the cosine.
5. `a` is wrapped at 360 although it is in radians: a jump of the level after 90,000 steps (30 minutes) in stage 1. A bug, not
   kept: the game wraps it at a whole turn.

In the game the tide is the optional member `tide` of `water` in a theme file (`theme.ThemeWater.Tide`), moved by
`actor.WaterLine`. A water with a tide has no `shift`: the wave of 64 pixels at most of the original does not move its line.

| Member | Unit | Default | `u-1` | `u-2` | `u-e` |
|---|---|---|---|---|---|
| `line` of the water | The middle of the tide, pixels from the bottom, y down | | -224 | -80 | 72 |
| `tide.depth` | Pixels on both sides of the middle, at least 1 | | 160 | 48 | 24 |
| `tide.speed` | Radians per step, positive | | 0.004 | 0.013 | 0.006 |
| `tide.raise` | Pixels added in the end | 0 | | | 128 |
| `tide.raiseSpeed` | Pixels per step, needed with `raise` | | | | 0.48 |

The line of a step is a whole pixel, rounded. The play steps it before the heroes and the actors; the pictures of the waves go on
as in the other worlds. `WaterLine.stopTide` stops the tide and its raise until the next start of the stage: the boss calls it when
it is beaten. The theme names no `climb`: the water rises by its tide alone.

### Course

Stage 1, veteran. A corridor (floor 423 px high, 424 in the game, never flooded), a valley going down to a floor of 263 px (tile columns 103
to 160), then the corridor again. The valley floor is deadly while the level is over 314: 31 % of the time (computed), so the hero
waits for the tide. An optional cave lies under it, entered by a hole at columns 117 to 120, floors from 55 to 135 px: it holds
eight talismans, two small potions and an extra life. Its lowest floor is deadly 76 % of the time: about 7.5 s of safety per tide.
Urchins sit on the ground and on the ceilings. Fish and turtle swim under the corridor, out of reach.

Stage 1, beginner: the same shape, the valley floor at 199 px, deadly 26 % of the time, no cave under it.

Stage 2: no ground at all but five ledges (veteran: columns 3-4, 34-35, 80-81, 119-120, 122-123) and the logs that float on the
tide. The talismans lie at row 1, under the water: the hero takes them by riding a sinking log down, then leaves it before he
drowns. The needle pillars are decoration: no tile of the world hurts. The exit is an opening of the ceiling, reached by a jump
from the ledge at row 9, columns 122-123 (beginner: 58-59).

Stage 3: one screen and a half. A floor at 7 px with a pit in its middle (columns 12 to 15), slopes on both sides, ledges to
climb. The floor is deadly while the level is over 58: 47 % of the time (computed). The ledges are never deadly: 7-8, 23-24 and
27-28 at row 6, and for beginner also 11-12 at row 4 and 20-21 at row 3. The slopes are dry enough from 17 px up.

### Difficulties

The menu of `old` offers the sets `Original`, `Beginner` and `Veteran`, then a difficulty.

| Difference | Beginner set | Veteran set |
|---|---|---|
| Maps | smaller, see above | larger |
| Tide of stage 1 | ± 110 px | ± 160 px |
| Objects | fewer | more, urchins on the ceilings of the whole valley |
| Boss | the same boss, two ledges more | the same boss |

Within a set, the difficulty changes the hearts and lives of the hero; Lionhard doubles the hit points of every actor (boss: 40).
There is no hard variant of an Underworld stage: normal, hard and Lionhard play the same map and the same objects.

In the game normal, hard and Lionhard play the large maps, beginner the small ones: the stages `u-1-small`, `u-2-small` and
`u-e-small` of the chain `beginner` of `stories/underworld/story.json` ([beginner.md](beginner.md), "The chain"), on the same tileset, with
a theme each for their tide.

## Files

The converter `underworld` (`convert.underworld.UnderworldConverter`) reads `original/underworld/` and writes `worlds/underworld/`. Its
list is `gallery/underworld.json`.

| In `original/underworld/` | From, on `old` | Becomes |
|---|---|---|
| `level/veteran/stage1..3.lvl` | `level/underworld/` | Tile layer of `levels/<stage>/level.json` |
| `level/beginner/stage1..3.lvl` | the same | The same, of the stages `u-1-small`, `u-2-small`, `u-e-small` |
| `level/*/stage1..3.png` | the same | Nothing: read by the test of the reader |
| `level/0.png`, 224 x 1088, 14 columns, 68 rows | the same | `tilesets/u-1.png`, 20 columns, 48 rows, the first cell empty |
| `level/groups.xml`, 143 tiles | the same | `tilesets/u-1.json` ([table](#collision-of-the-tiles)) |
| `stage/veteran/stage3..5.xml` | `stage/story/` | `stage.json`, `placement.json`, places of `level.json`, `tide` of `theme/<stage>.json` |
| `stage/beginner/stage3..5.xml` | the same | The same, of the small stages |
| `entity/*.png`, `effect/*.png` | `entity/underworld/surface/`, `effect/underworld/` | `sprites/<actor>.png` and `.json` ([Actors](#actors)) |
| `entity/*.xml`, `effect/*.xml` | `entity/underworld/`, `effect/underworld/` | Nothing: their numbers are in this document and in the type files |
| `boss/*.png` | `boss/underworld/` | `sprites/pit-boss` and `sprites/aimed-bubble`, `.png` and `.json` ([Boss](#boss)) |
| `boss/*.xml` | the same | Nothing: their numbers are in this document and in the type files |
| `raster/water.png` | `raster/underworld/underworld/` | `fade` and `surface` of the themes ([Colours](#colours)) |
| `pic7.png`, 232 x 168, 31 colours | `sprite/pic7.png` | `theme/loading.png`, 320 x 169, in the middle on black, its colours kept |
| `text/*.txt` | `text/<language>/underworld.txt` | By hand in `strings/<language>.json` ([Texts](#texts)) |

Not copied: the one-colour pictures of the hit flash (the game flashes itself), `water2.png` (the bytes of `water.png`), `sheets.xml`,
the octopus. By hand in `sprites/`: the type files `<actor>-type.json` and `dropping-climber-offsets.json`, with
`provenance-override.json`.

Provenance of every file: author and licence of the old remake (Byron 3D Games Studio, GPL-3.0; the author of each drawing is to be
confirmed), source `branch old, commit 46c2eeb`. Many pictures look redrawn from sprites of the original (urchin, logs, frame of the
loading picture, bubble): `old` says nothing about it.

### Format of a `.lvl`

Big endian. `UnderworldConverterTest#testMaps` decodes the six files and compares them with their picture: no pixel differs.

| Offset | Size | Value |
|---|---|---|
| 0 | 2, 2 | tile width and height, 16 and 16 |
| 4 | 4, 4 | map width and height, tiles |
| 12 | 2, 2 | blocks across and up, 1 and 1 in the six files |
| 16 | 2 | number of tiles of the block |
| 18 | 4 each | tile number (2), x - 128 (1, signed), y - 128 (1, signed); y from the bottom |
| end | 4 | zero, meaning not established |

The number is the place in the sheet, from 0, row by row. A cell without entry is empty. Tile 0 is a real tile, used 21 times in
stage 1 veteran and 14 times in beginner: every number is shifted by 1 (`OldMap`), since 0 is an empty cell in the level files.

### Collision of the tiles

Height from the bottom of the tile, `x` from 0 to 15. On `old` the feet of the hero are on a row of pixels; the floor of the game is
the top of this row, so 7 becomes 8 and 15 the top of the tile. The table is `OldGroups`.

| Group | Tiles | Rule on `old` | Collision of the game, sixteenths |
|---|---|---|---|
| `ground` | 4 | floor at 0 | None of its own; the cell under it gets a floor on its top (marks `FLOOR`, `FLOOR_HALF`) |
| `ground7` | 25 | floor at 7 | Slope from 8 to 8: flat |
| `ground15` | 8 | floor at 15 | Solid side `top` |
| `incline7_1_left`, `incline7_2_left` | 6, 6 | floor at `x - 8`, `x + 8`: 45 degrees over two tiles | Slopes from -8 to 8 and from 8 to 24, cut by the cell |
| `incline7_1_right`, `incline7_2_right` | 6, 7 | floor at `8 - x`, `24 - x`: the same, going down to the right | Slopes from 8 to -8 and from 24 to 8 |
| `horizontal` | 36 | ceiling | Side `bottom` |
| `left_vertical`, `right_vertical` | 20, 19 | walls | Sides `left` and `right`: the left and the right tile of a pillar |
| `left_horizontal`, `right_horizontal` | 4, 2 | ceiling and wall | Sides `left` and `bottom`, `right` and `bottom` |
| `grip` | 0 | climbing edge | None: the world has no edge, no rope, no spike |

A floor of `ground` at the bottom of its own cell let the hero fall into the pillar by its side: he crossed the line of the wall just
over its top, then went down beside the floor. With a floor on the top of the pillar he lands on it.

### Colours

1. Each colour of the old pictures is a colour of 12 bits: only its high digits are kept (`C0C0C0` and `CCCCCC` are `ccc`). The
   tiles, the actors and the boss have 32 colours then, exactly the registers of a theme (`OldColours.getPalette`; the three
   themes have the same `palette`). Every pixel of a tile or of an actor is a register, so the water colours it.
2. Under the water, `fade` is the one step by component that comes closest to the 30 pairs of `water.png`, by the least sum of the
   squares: red - 6, green + 1, blue - 2, the word `5612`. Black stays black (`color` `000`).
3. The waves take the colours that `old` gives under the water to `A07090`, `705070` and `504050`: `486`, `063`, `053`.
4. `flash` is the register of `ccc`, the colour of the pictures of the hit flash of `old`. The sky is black, without layer.
5. Drops of water fall now and then from the ceilings, an ambience of the remake: [themes.md](themes.md), "Drops". They have the
   registers 5 (`007`), 28 (`556`), 30 (`889`) and 22 (`ccc`) of this palette, which the gradation leaves alone.

### Gradation

Owner, 2026-12-26: "add a gradation of the tile colours for Underworld (as Swamp)", "but using adapted color for this theme". The
old remake has none: this one is made for the game, in the member `gradation.foreground` of the six themes
(`convert.underworld.TileGradation`).
It is the list `.FOR` of the original ([colors.md](../reference/formats/colors.md)): a tile has the colours of its line of the map,
wherever the camera is. It belongs to the theme, so every view and the original game show it, whatever the option "Dynamic effects" says.
The sky stays black.

1. The main registers of the tiles of a stage have a colour at each of its places, the lines below. One of the places has the
   palette itself: the stage of the artist. Everywhere a colour is at most one step of 12 bits by component from its colour of the
   palette.
2. The list starts with the first colour of each register, one by line from the line 0. From a place to the next one a register
   goes by steps of one on one component. The steps of all the registers are in turn, at even distances, 8 to 40 lines
   apart: one change on a line, never several registers together, so no stripe.
3. A small map has the same colours, its places at the same part of its height.
4. Under the water the gradation stops: the colours are those of the palette with its fade, as in the other worlds.

| `u-1`, line of 640 | 003 | 005 | 222 | 332 | 442 | 462 | 545 | 694 | 757 | a79 |
|---|---|---|---|---|---|---|---|---|---|---|
| Register | 1 | 3 | 6 | 9 | 11 | 12 | 15 | 17 | 18 | 21 |
| 0, the ceiling: lit moss | `003` | `005` | `222` | `432` | `452` | `562` | `555` | `7a4` | `767` | `a89` |
| 190, the corridor: the palette | `003` | `005` | `222` | `332` | `442` | `462` | `545` | `694` | `757` | `a79` |
| 390, the valley: violet stone | `103` | `105` | `223` | `333` | `443` | `462` | `646` | `694` | `758` | `a7a` |
| 570, the cave: a cold blue green | `013` | `015` | `123` | `233` | `343` | `363` | `446` | `595` | `658` | `98a` |

| `u-2`, line of 256 | 311 | 532 | 974 |
|---|---|---|---|
| Register | 8 | 14 | 20 |
| 40, the ceiling: ochre | `321` | `542` | `983` |
| 130, the middle: the palette | `311` | `532` | `974` |
| 210, over the water: wine red | `412` | `533` | `a65` |

| `u-e`, line of 208 | 223 | 311 | 333 | 532 | 554 | 974 |
|---|---|---|---|---|---|---|
| Register | 7 | 8 | 10 | 14 | 16 | 20 |
| 20, the top: cold and violet | `224` | `212` | `334` | `433` | `555` | `875` |
| 100, the middle: the palette | `223` | `311` | `333` | `532` | `554` | `974` |
| 185, around the pit: the glow of embers | `323` | `411` | `433` | `642` | `654` | `a84` |

The rock over the water is red, never green: the player sees at once where the deadly water starts.

The actors are drawn with the registers of the tiles, so those that share a graded one follow the tiles beside them, as on the
Amiga: the logs in `u-2`, the urchins, the fish, the turtles and the pickups in `u-1`. The registers left alone: `flash`; those of the
drops; the ones that only the boss has, 25 to 31; the orange of the plants (13, 19); three blues of a few plants (2, 4, 5). The
list of `u-e` holds no register of the eye, of its bubbles or of its turtles: they are the same at every height. The hero has his
own colours.

## Actors

Hit points: on `old` a stroke takes 1 with the first sword (2, 3, 4 with the next ones), twice as much for the downward stroke. In
the game it takes 10 x sword, 15 x sword for the downward one. **1 point of `old` is 10 points.** A contact takes 1 heart and the
hero is safe for 2 s on `old`: the rule of the game replaces it.

The actors of a stage file: the same 13 in the three stages (`OldActor.ALL`), then two in `u-e` alone (`OldActor.BOSS`), since a
stage whose actors have a boss with `wholeFight` is its fight:

| Number | On `old` | Type | Sheet in `sprites/` | Box (x, y, width, height), base line |
|---|---|---|---|---|
| 0 | `SeaUrchin` | 27 `climber.DroppingClimber` | `dropping-climber` | 1, 2, 14, 14; 16 |
| 1 | `Turtle` | 102 `swimmer.TideSwimmer` | `tide-swimmer` | 0, 4, 32, 16; 20 |
| 2 | `Fish` | 102 `swimmer.TideSwimmer` | `tide-swimmer-2` | 32, 8, 32, 44; 52 |
| 3, 4 | `Floater1`, `Floater2` | 22 `ground.SinkingPlatform` | `sinking-platform`, `sinking-platform-2` | 8, 9, 32, 7; 10 |
| 5 | `Floater3` | 0 `platform.PathPlatform` | `path-platform` | 8, 9, 32, 7; 10 |
| 6 | `Talisment` | 5 `pickup.Pickup` | `pickup` | 0, 0, 16, 16; 16 |
| 7 | `PotionLittle` | 38 `pickup.Pickup` | `pickup-2` | 0, 0, 16, 16; 16 |
| 8 | `PotionBig` | 39 `pickup.Pickup` | `pickup-3` | 0, 0, 16, 32; 32 |
| 9 | `Life` | 40 `pickup.Pickup` | `pickup-4` | 0, 0, 16, 16; 16 |
| 10 | `ExplodeBig` | 10 `effect.Explosion` | `explosion`, role `explosion-big` | 0, 0, 48, 48; 48 |
| 11 | `ExplodeLittle` | 11 `effect.Explosion` | `explosion-2`, role `explosion-small` | 0, 0, 16, 16; 16 |
| 12 | `Taken` | 11 `effect.Explosion` | `explosion-3`, role `crystal-stars` | 0, 0, 16, 16; 16 |
| 13 | `Boss` | 103 `boss.deep.PitBoss` | `pit-boss` | 4, 16, 24, 64; 80 |
| 14 | `Bubble` | 104 `boss.deep.AimedBubble` | `aimed-bubble` | 4, 3, 8, 8; 16 |

- **Pictures.** A sheet has the cells of its old picture; the first three and the boss have them again, turned to the other side,
  under the others: the picture of the boss looks to the left, the others to the right. A speed of `old` in pictures per step
  becomes the nearest whole number of steps per picture.
- **Records** (`OldObjects`). The top right corner of the picture is the top right corner of the tile `tx`, `ty`; a record is as
  large as the picture. No record for the checkpoints: the level file has them.
- **Removal.** The climbers have `SMALL_WINDOW`. The swimmers have `LARGE_WINDOW`: the tide takes them up to 320 pixels away from
  their record. The boss and what it makes have it too: they stay in the whole arena.

### Sea urchin

Pictures: `SeaUrchin.png`, 16 x 16, 7 columns, 4 rows, box 14 x 14. Closed: 1. Walk on the ground: 2 to 7, 0.23 picture per step.
Walk on the ceiling: 16 to 21. The rows for walls are not used.

1. With a patrol, it walks from its place to `amplitude` px to the right, then back. `offset` shifts its first place.
2. It sticks to a ceiling it touches and walks on it (11 of the 15 patrols of stage 1 veteran).
3. On the ceiling, when the hero is less than 16 px away in x, it drops, then goes on with its patrol on the ground.
4. Without a patrol, it waits, closed. When the hero is within 80 px (straight distance) it hops, with the spider sound (effect
   26, [Music and sounds](#music-and-sounds)), then walks to the hero for ever. A wall makes it hop.
5. Without a patrol and with `follow="false"` it never moves (2 of stage 2 veteran).
6. Its contact hurts. One stroke kills it: small explosion.

| Number | Value |
|---|---|
| Hit points | 1 |
| Speed of a patrol | 0.4 px per step (`sh` 0.2) |
| Speed of the hunt | 1 px per step |
| Amplitudes used | 16 and 32 px (veteran); 16, 32 and 48 px (beginner) |
| Hop | starts at 4.2 px per step, about 38 px high (computed) |
| Gravity, fastest fall | 0.54, 6.6; hunting 0.65, 7.8; dropping from the ceiling 0.45, 5.4 |

In the game: type 27 ([objects-swamp-tower.md](../reference/specs/objects-swamp-tower.md), "Type 27: small spider"). Parameters: speed (16 =
1 px per step), distance of the hunt, half width of the walk, hit points.

| Urchin | Parameters | Record |
|---|---|---|
| With a patrol, 15 in `u-1` | 6, 0, `amplitude / 2`, 10 | Moved right by `amplitude / 2 + offset`: the middle of its walk |
| Without, 12 in `u-1`, 1 in `u-2` | 16, 80, 0, 10 | Its place |
| `follow="false"` without patrol, 2 in `u-2` | 0, 0, 1, 10: it never moves | Its place |

- **Ceiling.** A patrol under a ceiling, or placed in its row (record 43), has the flag 0: it starts on the ceiling. The cells over its
  walk get a floor (marks `FLOOR` and `FLOOR_HALF`), the only thing that the search of a climber finds on a ceiling. Type 27 keeps
  its place 24 pixels under the top of this cell: `dropping-climber-offsets.json` draws it 8 pixels higher, at the ceiling.
- **One exception.** Over the ceiling of the record 48 (column 114) a ledge is 2 rows higher: the search of type 27 starts 3 rows
  over the ceiling and would find it first. This urchin starts on the ground under it. So 10 climbers are on a ceiling, 11 on `old`.
- **Differences with `old`.** Type 27 hunts by the distance in x and at most 32 px of height; a patrol is 0.375 px per step instead
  of 0.4; an urchin that waits shows its first picture of the walk, not the closed one; the closed pictures are those of its drop.

### Turtle

Pictures: `Turtle.png`, 32 x 32, 7 columns, 2 rows, 12 px lower than its place, box 32 x 16. Swim: 1 to 9 and back, 0.25. Turn: 10
to 14, 0.3. Hop: 11. Fall: 4.

1. It floats (meant): its place follows the tide, 12.8 px (height / 2.5) under the level.
2. It swims from its place to `amplitude` px in the direction of its speed, turns (17 steps, computed), and comes back.
3. Every 3 s it hops out of the water, going on in its direction, then falls back and floats again.
4. Its contact hurts. Two strokes kill it: big explosion. A stroke pushes it back, 1 px per step at first.
5. The hero cannot stand on it; a downward stroke bounces on it.

| Number | Value |
|---|---|
| Hit points | 2 |
| Speed | 0.8 px per step (`sh` 0.4), to the left first by default |
| Amplitude | 48 px by default; 80 px in stage 1 veteran, 32 px in stage 2 beginner |
| Hop | every 150 steps, starts at 4.2 px per step, slowed by 0.22 per step: 19 steps, about 38 px (computed) |
| Gravity, fastest fall | 0.1, 3.0 |

In the game: [Tide swimmer](#tide-swimmer), `immersion` 128, `hop` 150.

### Fish

Pictures: `Fish.png`, 96 x 64, 4 columns, 4 rows, 12 px lower than its place, box 32 x 44. Swim: 1 to 6 and back, 0.25. Turn: 7 to
11, 0.3. A sleep, 12 to 15, is never played.

1. It is the turtle without the hop: it floats (meant 25.6 px under the level), swims, turns.
2. One is placed: stage 1 veteran, 35, 20, amplitude 80, 0.8 px per step. Hit points 2, big explosion.

In the game: [Tide swimmer](#tide-swimmer), `immersion` 256, `hop` 0.

### Tide swimmer

Type 102, `actor.swimmer.TideSwimmer`, the first type after those of the original. It hurts by its contact, takes strokes, cannot be
stood on.

| Value | Where | Turtle | Fish |
|---|---|---|---|
| Length of the way, pixels | Parameter 1 | 80 in `u-1`, 48 in `u-2` | 80 |
| Speed, 100 for 1 px per step, negative for the left first | Parameter 2 | 80 in `u-1`, -80 in `u-2` | 80 |
| Hit points | Parameter 3 | 20 | 20 |
| `immersion`: feet under the line of the water, tenths of a pixel | Type file | 128 | 256 |
| `hop`: steps between two hops, 0 for none | Type file | 150 | 0 |

Each step:

1. A stroke pushes it by 1 px in the first step, 0.1 px less in each of the 10 steps of the flash. It ends a hop. At 0 hit points it
   flashes, then a big explosion.
2. Swimming: once `hop` steps have passed since the last hop, it hops. Else, at the end of its way, it turns: 17 steps in place, then
   it swims back.
3. Height: its feet are `immersion` under the line, whatever the line did. Without water it keeps its height.
4. Hop: the speed starts at 4.2 px per step and loses 0.22 at each step: 19 steps, 38 px. Then it falls with 0.1 px per step at each
   step, 3 px at most, until it meets its height in the water. It goes on in its direction all the time.
5. A swimmer created over the water falls into it the same way; one created under the line is at its height in its first step.

### Floaters 1 and 2

Pictures: 48 x 16, 3 pictures played to and fro; `Floater1.png` at 0.2, `Floater2.png` at 0.15. A log, a bunch of logs. Same rule.

1. It floats: its bottom is 6.4 px (16 / 2.5) under the level. The hero stands 7 px over its bottom, on the level line; the floor
   is 32 px wide.
2. While the hero stands on it, it sinks by 0.5 px per step, without limit. Without him, it rises by 1.2 px per step up to its
   place.
3. It carries the hero with the tide. The hero drowns if he stays: about 2 s (computed, 51 px at 0.5 px per step).
4. Out of the screen, it goes back to its place and forgets its sinking.

In the game: type 22 ([objects-swamp-tower.md](../reference/specs/objects-swamp-tower.md), "Type 22: floating platform"), only type files. The
base line 10 puts the top of the picture 10 px over the line of the water, the box 9 px under this top: the hero stands 1 px over the
line. It sinks by 0.5 px per step under him, without limit (B14), and rises by 1 px per step without him, 1.2 on `old`.

### Floater 3

The picture 1 of `Floater1.png`, without animation, neither floating nor sinking. The hero can stand on it. Two are made when the
boss dies, at x 208 and 240, y 4: a bridge over the pit of the arena.

In the game: type 0 with no parameter, so no waypoint: it stays at its place and holds the hero
(`scene.UnderworldStageTest#testBridge`). The boss makes the two when it is beaten.

### Pickups and effects

| On `old` | Effect on `old` | Pictures, speed | In the game |
|---|---|---|---|
| `Talisment` | 1 talisman | 8, 0.3 | type 5 |
| `PotionLittle` | 1 heart | 8, 0.27 | type 38 |
| `PotionBig` | 8 hearts, so all | 8, 0.27 | type 39 |
| `Life` | 1 life | 8, 0.3 | type 40 |
| `ExplodeBig` | 48 x 48, 5 explosion sounds 150 ms apart | 20, 0.48 | type 10 |
| `ExplodeLittle` | 16 x 16, 1 sound | 10, 0.48 | type 11 |
| `Taken` | stars of a pickup | 8, 0.3 | type 11 |

The effects and the sounds are those of the types: 4 sounds for a big explosion, with its small ones.
All are drawn in the colours of the water under its surface.

## Boss

A giant eye with tentacles that comes out of the pit of the arena, shoots bubbles, goes down and lets turtles fall from above. The
stage `u-e` is its fight, from the first step.

Type 103, `actor.boss.deep.PitBoss`. Its places are pixels from the bottom left corner of the map; its feet are its base line. Its
place never moves in x: its middle is at 224. It looks at the hero (parts of `move`: 0 to the left, 1 to the right), 4 steps for
each of its 10 pictures. It is drawn over the bottom of the map only. Its numbers are those of `old`.

| Phase (`PitBoss.Phase`) | Lasts | What it does |
|---|---|---|
| `WAIT` | `wait`: 300 steps, 6 s, once | Hidden in the pit, feet at y -80, while the water rises |
| `RISE` | 144 steps | Shake of the screen, +0.5 px per step (`SPEED`) from y -80 to -8 (`rise`: 72) |
| `ATTACK` | `attack`: 500 steps, 10 s | Sways around y -8 by 4 px (`SWAY`), 4 degrees per step (`SWAY_TURN`, 90 steps); fires its bubbles |
| `DOWN` | 144 steps | Shake, -0.5 px per step to y -80 |
| `HIDDEN` | `hidden`: 150 steps, 3 s | Hidden; its turtles fall; then shake, and `RISE` again |
| `BEATEN` | 5 steps (`LAST_FLASH`) | Flashes, then explodes |

One turn is 938 steps, 18.8 s. A phase starts by its time alone, never by the hit points: the boss does not change as it weakens. The
sway starts again at 0 with each attack, so that each turn is the same; on `old` it went on from where it was.

### Bubbles

Type 104, `actor.boss.deep.AimedBubble`, made by `PitMaker`.

1. The first attack fires four bubbles, 1, 2, 3 and 4 s after the start of the phase (`bubbles`: 50, 100, 150, 200 steps).
2. The next attack fires six: three at 1.0, 1.1, 1.2 s, three at 3.0, 3.1, 3.2 s (`nextBubbles`: 50, 55, 60, 150, 155, 160). Then
   four again, six again, in turn.
3. A bubble starts 30 px above the feet of the boss (`bubbleHeight`), grows in 12 pictures (48 steps), then shows its last three to
   and fro.
4. It turns around its start: 2 degrees per step (`ANGLE`), radius + 0.5 px per step (`WIDENING`), up to 50 px (`RADIUS`). This takes
   101 steps. The ground does not count then.
5. Then it goes straight to the place the hero has at that step (his feet), with a shake and the landing sound. Its faster axis
   goes at 2.5 px per step (`SPEED`), so a diagonal is up to 1.41 times faster. It does not follow him.
6. It bursts on the hero (1 heart, without throwing him), by any stroke from its start on, and in its flight once its middle is in a
   floor, a slope, a wall or a ceiling; the floor it may be in when it leaves its circle counts once it is out of it. Small
   explosion, shake of the screen.

Its box is the one of the contact on `old`, 8 x 8; `old` had one of 12 x 12 for the strokes, the game has a single one.

### Turtles of the boss

The turtle of the other stages ([Tide swimmer](#tide-swimmer)), 48 px to the left first, 20 hit points (`swimmerParams`: 48, -80,
20). One falls at 0, 1 and 2 s after the boss is down (`swimmers`: 0, 50, 100 steps), its feet at y 144 (`swimmerHeight`), into the
water, where it stays. Nothing removes it but the strokes.

- **Three alive at most** (`swimmersAlive`): a turtle whose time comes while three are alive does not fall. The next turn gives back
  those that were beaten.
- **Places** (`swimmerPlaces`): 432, 112 and 304. On `old` they are 208 and 112 px left of the boss and 80 px right of it, so 16, 112
  and 304; 16 is in the wall of the arena, where nobody sees nor strikes a turtle and where it would hold one of the three places for
  ever. The first is put on the other side, 208 px right of the boss.

### Hit points and death

1. 200 hit points (`hits`): 20 strokes of the first sword, 40 in Lionhard, whose strokes take half. Every stroke counts, anywhere on
   its box, in every phase; under the floor it cannot be reached. After a hit it is safe for 15 steps, 300 ms (`SAFE`), and flashes;
   it goes on with its phase.
2. Its contact takes 1 heart.
3. At 0 hit points, in the same step: the tide stops (`WaterLine.stopTide`), two floaters 3 close the pit, their middles at x 208 and
   240, their bottom at y 4 (`bridgePlaces`, `bridgeHeight`), the jingle plays and the hero is safe (`BossPart.win`): no object, no
   water, no pit hurts him any more (requirement P11, `BossSwitch.protect`). The boss flashes for 5 steps, then a big explosion at its
   middle. Its bubbles and its turtles stay and hurt nobody.
4. Once the hero stands he takes his pose for 250 steps, 5 s (`happy`, the wait of `old`), then the stage ends, and the story with it.

After a death of the hero the whole fight starts again (`wholeFight`, as the stage of the last boss of the original): the boss at its
`WAIT`, no bubble, no turtle, the raise of the water. It keeps the hit points it had left (`BossPart.keep`), as the bosses of worlds 1
and 4, also after a continue. On `old` it kept its phase and its turtles too.

## Hero

1. **The old hero never swims.** There is no swimming state, no picture, no key for it. He walks, jumps and strikes in the water
   as on land, at the same speeds.
2. The part of him under the surface is drawn in the colours of the water (`raster/hero/valdyn/`).
3. He drowns when the level is more than 51 px over his feet (his height 55, less 4). He loses all his hearts and a life, sinks by
   0.7 px per step, and starts again at the checkpoint 1 s later.
4. The game does the same at 64 px (`Heroes.setWaterLine`), 13 px later, the rule of the other worlds. No code for this world.
   Effect (computed):

| Place | Deadly at 51 px, as on `old` | Deadly at 64 px |
|---|---|---|
| Valley of stage 1 veteran (263 px) | 31 % of the time | 28 % |
| Lowest floor of the cave (55 px) | 76 % | 73 % |
| Floor of the boss (7 px) | 47 % | 29 % |
| Standing on a log | 2.0 s | 2.6 s |

So "no swimming" costs nothing: the world was made without it. Nothing else is special for the hero. His colours under the water
are those of the fade of the theme.

## Music and sounds

| Where | On `old` | In the game |
|---|---|---|
| Stages 1 and 2 | `music/secret.sc68`, the music of the secret stage | `music/underworld.sa`, song 0. Already converted from `original/music/underworld.mus` |
| Boss | `music/boss.sc68` | `1-e` song 0, the boss music of worlds 1 and 4: `music` of `u-e` |
| Victory | the jingle of a boss | `1-e` song 2: `victoryMusic` and `victorySong` of `u-e` |

The members are `rules` of the stage files. The song of the stages goes on from `u-1` to `u-2`.

Sounds of `old`: `MONSTER_SPIDER` an urchin starts to hunt; `MONSTER_HURT` a hit on an actor or a bubble; `BOSS3_HURT` a hit on
the boss; `projectile_flower` a bubble is made; `MONSTER_LAND` a bubble leaves to the hero; `monster_frog` a turtle of the boss is
made; explosions 1 to 3 at random; `ITEM_TAKEN`, `ITEM_POTIONLITTLE`, `ITEM_POTIONBIG` the pickups. The game plays the
effects of the types, all in `sounds/`: none is new. The remake adds one, the drops that fall from the ceilings, a sound of the ambience
([sound.md](sound.md), "Sounds of the ambience"): the only effect of the module of sounds `underworld`, read from it in every stage of
the world.

The module `underworld` holds no instrument of an effect of the play. In `u-1`, `u-2` and their small maps the effects of the play are
those of the module of sounds `2-x`, which the module names in `music/music.json` ([sound.md](sound.md), "Effects of a stage"): the
strokes, the wounds and the death of the hero, the water, the pickups (0, 3, 4), a hit (7), an explosion (12), and the hop of the urchin
(26), which only this module has ([Decisions](#decisions)). `u-e` plays `1-e`, with its effects.

The sounds of the boss are effects of the module `1-e`, values of its type files:

| Value | Effect | When | On `old` |
|---|---|---|---|
| `hitSound` | 25, "metal dragon is hit" | A hit on the boss | `BOSS3_HURT` |
| `bubbleSound` | 24, "grenade thrown" | A bubble is made | `projectile_flower`, which `1-e` does not have |
| `aimSound` | 10, "big enemies land" | A bubble leaves to the hero | `MONSTER_LAND` |
| `swimmerSound` | 8, "enemies jump" | A turtle falls | `monster_frog` |

## Texts

One text per language, shown with `sprite/pic7.png` before stage 1. The file is `text/<language>/underworld.txt`. Stages 2 and 3
have none.

| Language | Text | Lines | Longest line | Characters |
|---|---|---|---|---|
| en | Valdyn, thinking leave the swamps, / find in front of himself an underworld. / His Journey seems to be longer than expected... | 3 | 47 | 122 |
| fr | Valdyn, pensant quitter les marais, / se retrouve face à un monde souterrain. / Son voyage sera plus long qu'il ne l'aurait imaginé... | 3 | 54 | 130 |
| de | Valdyn, der daran denkt die / Sümpfe zu verlassen, findet / vor sich eine Unterwelt. | 3 | 27 | 80 |
| es | Valdyn deseando salir del pantano y ahora / encuentra frente a él un inframundo. / Al parecer su viaje será más largo de / lo que pensó... | 4 | 41 | 132 |
| it | Pensieroso, Valdyn lascia le paludi, ma davanti / a sé vede un mondo sotterraneo. Il suo viaggio / sembra essere più lungo di quanto immaginasse... | 3 | 48 | 143 |
| pt | Valdyn, achando que saía do pântano, / encontra um túnel para o submundo. Sua / jornada parece mais longa que o esperado... | 3 | 43 | 119 |

In the game: `story.world.9` of `strings/<language>.json`, 9 being the number `rules.world` of the stages; `world.9` the title of the world
and `launcher.story.underworld` the one of the story: "Underworld", "Monde souterrain", "Unterwelt", "Inframundo", "Mondo
sotterraneo" ("Sotterraneo" in the launcher menu, where the first is too wide), "Submundo". Only `u-1` has a loading picture.

**For the review of the owner**, the texts that changed (question 13):

| Language | Text of the game | Why |
|---|---|---|
| en | Valdyn thought he was leaving the swamps, / but an underworld opened before him. / His journey would be longer than expected... | Mistakes of the old text |
| es | Valdyn, deseando salir del pantano, / encuentra frente a él un inframundo. / Su viaje será más largo de lo que pensó... | Four lines, three fit |
| fr | the first two lines, then: Son voyage sera plus long que prévu... | A line of 54 characters, shortened |
| it | Valdyn, pensieroso, lascia le paludi, / ma davanti a sé vede un mondo sotterraneo. / Il viaggio sarà più lungo del previsto... | The three lines were wider than the frame of 320 pixels |

## Story set

`stories/underworld/story.json`, second in `stories/stories.json`: `u-1`, `u-2`, then `u-e`, the four difficulties of the original
story. The link `boss-victory` of `u-e` ends it. Its member `cheats` gives the keys F1 to F3 of the cheat mode to the three stages. Its
member `"ending": false` (`stage.StoryFile`, `true` by default) goes back to the launcher menu at the end of the story, without the
ending of the game. The save is
`saves/underworld-<difficulty>.json`.

## Tests

| Test | Rule |
|---|---|
| `convert.underworld.UnderworldConverterTest` | The six maps against their pictures; collision of each group; places; a record of each kind; floors of the ceilings and of the pillars; colours; themes; gradation (registers, steps of one, one change on a line, distance to the palette); refusals; same bytes |
| `view.UnderworldGradationTest` | The gradation on the screen: the colours of each line at each height of the camera, the palette with its fade under the water, the registers left alone, the pixels of `u-1` at three heights of the camera, the same tiles in other colours in its cave |
| `actor.WaterLineTideTest` | The level at given steps for the three stages, limits, restart, stop, no tide |
| `theme.ThemeWaterTest` | The members of the tide and their refusals |
| `actor.swimmer.TideSwimmerTest` | Tide, way, turn, hop, fall, strokes, no water |
| `scene.UnderworldStageTest` | Load of the three stages in both levels, tide in play, objects by type, walks of the climbers, exits, bridge, story set, frames at high and low tide |
| `scene.UnderworldStoryTest` | The end of the story set: the launcher menu, where `third-cave` plays the ending |
| `scene.UnderworldPlaytestTest` | The playtests `stage-u-1.json` and `stage-u-2.json`, from the start to the exit |
| `scene.StageEffectsTest` | A stroke of the hero heard in `u-1`, `u-2` and their small maps, with its sample of `2-x`; the hop of the urchin of `u-1` heard; in `u-e`, the sample of `1-e` |
| `actor.boss.deep.PitBossTest` | The steps and the heights of each phase, the shakes, the bubbles by attack, the turtles and their three places, the look, the strokes that beat it and those that do not, the end, the points kept |
| `actor.boss.deep.AimedBubbleTest` | Growth, circle, flight, what bursts a bubble |
| `scene.UnderworldBossTest` | The fight in play: its start, a death of the hero, the victory under the water, in the pit and on a ledge, the victory of a dying hero, the bridge, the ends of the bubbles in the arena, the effects in the module of the music |
| `scene.UnderworldBossPlaytestTest` | The playtest `stage-u-e.json`: the boss beaten by 20 strokes in its first attack, no heart lost |
| `scene.UnderworldBossStoryTest` | The whole story set, from the launcher menu to the launcher menu, with its songs |
| `scene.UnderworldBossFramesTest` | The frames of the fight, nothing drawn under the map |

The pictures of the stages at low and high tide are in [pictures/underworld/](../pictures/underworld/README.md).

## To be defined

| Point | Choice taken |
|---|---|
| Tones of the gradation: the owner asked for colours of this theme, without naming them | Those of [Gradation](#gradation), at most one step by component from the palette |
| A green glow on the rock beside the water | None: it would hide where the water starts |
| Colours of the waves: `old` draws none | Three colours of its water |
| Urchin of the record 48, which type 27 cannot hold on its ceiling | On the ground under it |
| Picture of an urchin that waits | The first of its walk |
| Place of the first turtle of the boss: 16 on `old`, in the wall | 432, its mirror |
| Phase of the boss after a death of the hero: kept on `old`, with the turtles | The fight from its start, the hit points kept |
| Pose of the end: 200 steps for most bosses, a wait of 5 s on `old` | 250 steps |
| Sound of a new bubble: the one of `old` is not in the module `1-e` | Effect 24 |
| Strength of the boss: 20 strokes fit in its first attack, before the floor floods (the playtest of `u-e` ends in 1075 steps) | The numbers of `old`, to tune after the owner's play |
| Loading picture of `u-1` when the launcher starts at `u-1`: its text speaks of the swamps, which the story set does not have | Shown as on `old` |

## Decisions

Owner, 2026-12-22: the default of each one.

1. The tide needs optional members in the shared water code, and the story needs one entry in the shared menu. Is this accepted
   under W3, since no other world uses them? **Default: yes.**
2. Swimming: the old hero never swam, he walks in the water and drowns when it is too deep. Keep exactly this, and drown at 64 px
   as in the other worlds instead of 51? **Default: yes, 64 px, one rule for the hero everywhere.**
3. Difficulties: `old` has a large set (veteran) and a small one (beginner). **Default: the large maps for normal, hard and
   Lionhard, without hard differences; the small maps for beginner.**
4. Story: on `old` these stages come between the swamp and the ancient town. In the menu, a story `Underworld` of its own, of
   three stages, that ends after the boss with a return to the menu and no ending? **Default: yes, second in the list, after the
   original story.**
5. Names: world folder `underworld` or `world-9`; stages `u-1`, `u-2`, `u-e` or `9-1`, `9-2`, `9-e`? **Default: folder
   `underworld`, stages `u-1`, `u-2`, `u-e`, number 9 only for the keys of the texts.**
6. Music of the boss: `1-e` as the bosses of worlds 1 and 4, or `underworld` through the fight? **Default: `1-e`, then its
   jingle.**
7. Numbers: keep those of `old`, then tune after your play? **Default: kept, but for the values an existing behaviour already
   gives (logs rise at 1 px per step, urchins walk at 0.375); hit points x 10.**
8. The boss: 20 hits with the first sword, no change as it weakens, turtles that add up at each turn, and it keeps its lost points
   after a death of the hero. **Default: 200 points, kept as it is, points kept too (as bosses 1 and 4), but at most
   three turtles alive.**
9. The boss dies at once, then 5 s. **Default: the rules of the other bosses: the hero is safe from the victory (P11), his pose,
   then the end.**
10. Water colours: the green of `old` (30 exact pairs of colours) or the way of the other worlds (a colour and a fade)? **Default:
    the fade that comes closest, so no code for the drawing.**
11. The octopus is drawn but placed nowhere. **Default: left out.**
12. Who drew the pictures, and are they free to publish under the licence of the repository? **Default: the entry says "old
    remake, branch old, author to be confirmed".**
13. The English text has mistakes and the Spanish one has a line too many. **Default: the English of [Texts](#texts), the Spanish
    shortened, both for your review.**

Owner, 2026-12-26: the effects of the play of `u-1`, `u-2` and their small maps are **those of the module of sounds `2-x`**, not those of
`8-x`, the secret stage whose music the world played on `old` ([sound.md](sound.md), "Effects of a stage").
