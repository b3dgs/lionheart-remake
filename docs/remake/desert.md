# Desert

Status: built and tested, not played: the world, its tiles, its stages, its themes, its quicksand with its waves and bubbles, its
music, its story set, its four monsters and the giant of bones. Owner, 2026-12-24: the answers of [Decisions](#decisions).

Sources: `original/desert/`, drawn for the remake by `original/desert/Desert.java` (another repository; not built here and not
ported). Its two documents hold the pictures and the rules the drawing follows: [README.md](../../original/desert/README.md) (tiles,
layers, themes, quicksand, building a stage, monsters, objects) and [BOSS.md](../../original/desert/BOSS.md) (the boss). This page
holds what the game makes of them and every number the remake chooses. Nothing of the Desert was played before the remake: every
rule is a proposal, to tune after the play of the owner.

## Scope

- Requirement W5: a new world drawn for the remake, added as Underworld without changing the code of the other worlds. W2: a story
  set of its own. W1: a world is a folder, code only for a new behaviour.
- Two stages and the place of the boss: `d-1`, `d-2`, `d-e`, in `worlds/desert/`, written by the converter `desert`
  (`convert.desert.DesertConverter`) from `original/desert/`. Every difficulty plays the same maps.
- Three themes over one set of pictures, as the three stages of the swamp: `dawn`, `day`, `dusk`. Each stage has a theme file in
  each of them; its stage file names one ([Themes](#themes)).
- Quicksand: the water of a theme with the values of the lava of world 4.
- What the world adds to the code: optional members of data files, `sword` of a story file ([Story set](#story-set)), `waves` and
  `bubbles` of the water of a theme ([Quicksand](#quicksand)), the bubbles of a surface (`view.SurfaceBubbles`), and the table
  of the songs read from the module of the Desert by the sound converter ([Music and sounds](#music-and-sounds)). No class of
  another world changes; no name of this world in the code of the game (G1).

## Stages

Sizes in cells of 16 x 16. `x` and `y` of `original/desert/stage-*-objects.tsv` are pixels: `x` the middle, `y` the first line of the
ground from the top of the map. In the game a place is in meters, 1 m a cell, Y up: the middle `x / 16`, the feet
`height - y / 16`.

| Stage | Map | Cells | Start (middle, feet) | Checkpoint (middle, feet) | Exit (middle, feet) | Next | Theme |
|---|---|---|---|---|---|---|---|
| `d-1` | `stage-1.tsv` | 112 x 20 | 2.5, 6 | 45.5, 6 | 110.5, 6 | `d-2` | `dawn` |
| `d-2` | `stage-2.tsv` | 128 x 28 | 2.5, 6 | 94.5, 9 | 126.5, 5 | `d-e` | `day` |
| `d-e` | `stage-boss.tsv` | 36 x 16 | 9.5, 4 | none | death of the boss | end of the story set | `dusk` |

Rules of the places, as those of Underworld (`convert.desert.StageFiles`): the entry is 1 m left of the middle and 46 pixels over
the feet, the hero is put on the floor under it. The area of a checkpoint is 4 m wide around its middle, from 0.5 m under to 4 m over
its feet minus the body of the hero (56 pixels); its restart is the entry of the same place. The area of an exit is 4 m wide around
its middle, cut at the edge of the map, from 1.5 to 2 m over the feet: the body of a hero standing there meets it. The exits of
`d-1` and `d-2` are 24 pixels from the right end of the map, so their area is 3.5 m wide.

The monsters of the files of objects (`scarab`, `scorpion`, `worm`, `vulture`) are the records of `placement.json`, in the order of
the file ([Actors](#actors)): 7 in `d-1`, 8 in `d-2`. The placement file of `d-e` holds the record of the `boss` alone ([Boss](#boss)).

## Files

The converter `desert` reads `original/desert/` and writes `worlds/desert/`, the same bytes at each run. Its list is
`gallery/desert.json`.

| In `original/desert/` | Becomes |
|---|---|
| `tiles.png` | `tilesets/desert.png`, the same picture: 1,186 tiles of 16 x 16, 20 per row, 60 rows, the tile 0 empty, 7 colours and the transparent 0 |
| `tiles.tsv` | `tilesets/desert.json`: the collision of each tile from its column `ground` ([Collision of the tiles](#collision-of-the-tiles)) |
| `stage-1.tsv`, `stage-2.tsv`, `stage-boss.tsv` | Tile layer `ground` of `levels/d-1`, `d-2`, `d-e`: the tile 0 is an empty cell (`.`) |
| `stage-*-ground.tsv` | Nothing: the test compares the collision of each cell with it. The cells of the first and of the last column add the walls `04` and `08` to the ground of their tile: marks `WALL_RIGHT` and `WALL_LEFT` of the layer, as the ends of the maps of the original |
| `stage-*-objects.tsv` | Entry, checkpoint and exit of `level.json`; the records of the monsters in `placement.json` ([Actors](#actors)) |
| (the table of the converter) | `stage.json`: theme, level, the difficulties `normal` and `hard` on the same level, rules ([Music and sounds](#music-and-sounds)), the set of actors and the two explosions ([Actors](#actors)) |
| `pieces.tsv` | `brush/blocks.json` (`lionengine.blocks`): the 25 pieces, named `<kind>-<piece>` (`scenery-tree`, `stone-stone-2`), the tile 0 of a piece an empty cell |
| `catalogue.tsv`, `catalogue-ground.tsv` | `brush/catalogue.json`, a level of 135 x 58 cells with every tile beside its neighbours, for the brush of the editor, which learns the pairs of tiles of every level of its tileset ([editor.md](../editor.md), "The brush, the blocks and the assistant") |
| `dawn/`, `day/`, `dusk/`: `lists.tsv`, `sky.tsv`, `theme.tsv` | `theme/<stage>-<theme>.json`, nine files ([Themes](#themes)) |
| `layers/clouds.png`, `mountains_far.png`, `mountains_near.png`, `plain.png` | `theme/<theme>-clouds.png`, `-mountains-far.png`, `-mountains-near.png`, `-plain.png`: the same pixels with the colours of the theme, so that each pixel finds its index |
| `layers/sun.png`, `layers/moon.png` | `theme/sun.png`, `theme/moon.png`, the same pictures |
| `layers/waves.png`, `layers/bubble.png` | `theme/waves.png` (7 pictures of 32 x 16 one under the other) and `theme/bubbles.png` (8 pictures of 16 x 16 side by side): the same pixels, the colours 1 to 3 written as those of the converted `panel/waves.png` (`164`, `043`, `021`), so that the game gives them the colours of the surface of each theme ([Quicksand](#quicksand)); one picture for the three themes |
| (the colours of `tiles.png`) | `theme/desert.json`: the registers the tileset was drawn with (`view.PictureSetup`), the colours of the day at the middle of a map; register 0 is the first colour of the sky of the day, so that no tile pixel takes it |
| `loading.png`, 320 x 169, in the golden frame of the loading pictures of the game | `theme/loading.png`, copied as it is |
| `monsters/<monster>-<animation>.png` | `sprites/hole-jumper`, `striker`, `lurker`, `wave-diver` (`.png` and `.json`): each strip looking left in a row, then the same pictures turned to look right in the next row, the colour numbers kept (1 to 6 the colours of the tiles, 7 the black), so that the monsters take the colours of the theme as the tiles ([Actors](#actors)) |
| `../objects/1_x/29.png`, `28.png` (the explosions of world 1) | `sprites/explosion`, `explosion-2`: 12 pictures of 32 x 32 and 7 of 16 x 16, 4 steps each, played once, the colour number of each pixel kept, in the colours of the tiles. Licence `LicenseRef-Thalion-Lionheart`, pictures of the original |
| `boss/parts.tsv`, `boss/animations.tsv`, `boss/sheet.png`, `boss/bone.png` | The sheets `sprites/boss-<part>.png` and their offsets, the sheets of the boxes, `lobbed-shot.png` ([Boss](#boss)) |
| `pieces/*.png`, `catalogue.png`, `themes.png`, `<theme>/*.png`, `boss/moves.png` | Nothing: pictures to look at and to compare with |

Provenance of every file: author "Drawn with Claude for the owner of this repository, 2026, by the program
original/desert/Desert.java", licence `GPL-3.0-or-later`, the licence of the code of the remake, by decision of the owner
([Decisions](#decisions)); the two explosions are those of the original. The type files `sprites/*-type.json` are written by hand
(`sprites/provenance-override.json`).

### Collision of the tiles

The column `ground` of `tiles.tsv` is the byte of [formats/map.md](../reference/formats/map.md) in hexadecimal, with the flags of the
tile as a third digit. The converter decodes it as for the worlds of the original (`convert.level.Ground`): a slope with its two
heights, or the solid sides of the cell; the flags are the marks of the tile (`420`: the ground `20`, a floor on the top, and the
mark 2, damaging). A tile without collision nor flag has no entry in the tileset file.

| Kind | Ground | Collision |
|---|---|---|
| `flat` row 0, the floating stones row 0 | `20` | Side `top` |
| `rise` half 0, half 1 | `09`, `29` | Slopes from 0 to 0.5 and from 0.5 to 1: 30 degrees over two cells, rising to the right |
| `fall` half 0, half 1 | `21`, `01` | Slopes from 1 to 0.5 and from 0.5 to 0 |
| `cliff-left`, `cliff-right` row 0 | `20` | Side `top`; the rows under it `08`, `04`: sides `left`, `right` |
| `wall-left`, `wall-right` | `08`, `04` | Sides `left`, `right` |
| `ceiling`, `ceiling-left`, `ceiling-right` | `10` | Side `bottom` |
| `thorn` | `420` | Side `top` and the mark damaging: the hero is hurt there as on the spikes of the original |
| `fill`, the pieces of scenery, `empty` | `00` | None |

## Themes

A theme changes no picture: only the lists of colours and a few values ([README](../../original/desert/README.md), "Three themes,
one set of pictures", "Layers"). Each theme file has the members of a theme of the original ([modding.md](../modding.md)):

| Member | Desert | As |
|---|---|---|
| `sky` | The 352 entries of `sky.tsv`, a stop where one of the two colours changes, `interlace` true (the two colours shown in turn), `divisor` 4 | Swamp |
| `gradation.foreground` | The list `FOR-1`, `FOR-2` or `FOR-boss` of `lists.tsv`, line = entry - 16, the changes only | Swamp |
| `gradation.background` | The list `BCK`, 352 entries from 32, line = entry - 16: 32 entries longer than in the swamp, for the plain of 128 lines | Swamp |
| `tints.palette` | 0 the first colour of the sky, 1 to 6 `tiles_0`, 7 black, 8 to 15 the sky, 16 to 31 the registers of the objects and of the hero of the stages of the original | Swamp |
| `flash` | Register 1 | Swamp |
| `layers.horizon` | `map`, divisor 4, offset -14, at most 128 | Swamp |
| Clouds | 768 x 128, six bands of 13, 13, 19, 21, 29 and 33 lines from the horizon up, rows 115, 102, 83, 62, 33, 0, the speeds 21845 to 98304 / 65536 pixel per step and the first counters 30, 45, 142, 73, 12, 111 of the swamp, wrap **256**, origin 8; colours `clouds` of `theme.tsv` | Swamp |
| Far mountains | 768 x 51 at the horizon, x / 8 modulo 256, origin 8, 7 colours `mountains`, written at their first line | Volcano, in the 7 colours of the swamp |
| Near mountains | 768 x 13, 51 lines under the horizon, x / 4 modulo 256, origin 8, the same 7 colours | Volcano |
| `ground` (the plain) | 768 x 128, 64 lines under the horizon; the line `n` from `(161 + 4 n) x d / 256` with `d = x / 2` modulo 128, origin 7; colours `plain`, written at its first line | Marsh, 128 lines instead of 96 |
| `water` | [Quicksand](#quicksand) | Volcano |
| `light` | `theme/sun.png` or `theme/moon.png` (`body`), its left 189 and its top 26 in the picture of the original, its colours 1 to 3 the first colour of the sky 130, 100 and 70 lines lower for the sun, 130, 100 and 36 for the moon (`body_offsets`) | The moon of world 1 |
| `ambience` | `sand`: puffs of sand low over the ground and breaths of wind, an addition of the remake, the same registers of the tiles in the three themes ([themes.md](themes.md), "Dust and sand") | Dust of world 4, wind of world 6 |

The left of the sun is 29 pixels right of the middle of the view (`Desert.java`, the drawing of a view: its middle 45 pixels right),
and the game moves the light with the middle of a view wider than the original. Its top is the line 26 of the drawing.

| Stage | Theme of its stage file | Others, for the editor |
|---|---|---|
| `d-1` | `d-1-dawn.json` | `d-1-day.json`, `d-1-dusk.json` |
| `d-2` | `d-2-day.json` | `d-2-dawn.json`, `d-2-dusk.json` |
| `d-e` | `d-e-dusk.json` | `d-e-dawn.json`, `d-e-day.json` |

One day of walk. A new stage of the Desert of another height needs a list `FOR` of its own: the rule of the README, "`FOR` of a new
stage", from the four sets `tiles_0` to `tiles_3` of `theme.tsv`.

Frames of the start of `d-1` in the three themes and the three views, next to `original/desert/<theme>/preview.png`:
[pictures/desert/](../pictures/desert/README.md).

## Quicksand

The water of the theme (`theme.ThemeWater`) with the values of the README, "Quicksand":

| Member | Value | As |
|---|---|---|
| `line` | -48: 48 pixels above the bottom of the map | Swamp |
| `shift` | 5: the surface rises and falls by 64 >> 5 = 2 lines, a turn in 256 steps | Volcano |
| `climb` | 0 | |
| `color` | `quicksand` of `theme.tsv`: `866` dawn, `964` day, `633` dusk | |
| `fade` | `7233`: the other colours -2, -3, -3 under the surface | Volcano |
| `surface` | `waves` of `theme.tsv` | |
| `steps` | 8: a new picture of the waves every 8 steps | Volcano |
| `wobble` | false | Volcano |
| `cover` | true: the colours 9 to 11 of the second playfield take the colour of the quicksand under the surface, the background disappears | Volcano |
| `margin` | 64 | All |
| `waves` | `worlds/desert/theme/waves.png`, the waves of `layers/waves.png` instead of those of the game | |
| `bubbles` | `image` `worlds/desert/theme/bubbles.png`, `spacing` 37, `period` 200, `steps` 7, `line` -3 ([Bubbles](#bubbles)) | |

The hero who sinks 64 pixels under the surface drowns as in the water of the original (hero.md, "4. Water and lava"): the sound of
the water, his picture sinks, the restart.

The two last members are optional members of the water of any theme (`theme.ThemeWater`): without `waves` the water draws the
pictures of the game, `panel/waves.png`; without `bubbles` it has none. Every water of the original and of Underworld has neither,
so it is drawn as before, pixel for pixel. The waves of the Desert are drawn as those of the game: 7 pictures of 32 x 16 fixed to
the map, their top 8 lines above the surface, a new picture every 8 steps, in the three colours `waves` of the theme (`surface`),
half seen through without the flicker of the option "Original game", one step in two with it.

### Bubbles

Bubbles grow on the surface then burst, in front of the hero, as in the drawing of a view of `Desert.java` (its waves in front):
nothing like them is in the water of the original (README, "Quicksand"). They do not rise: they sit on the surface.
`view.SurfaceBubbles` holds the rule, from the member `bubbles` (`theme.ThemeBubbles`):

| Number | Value | Rule |
|---|---|---|
| `spacing` | 37 pixels | The map is cut in places of 37 pixels from its left, as many as fit in its width: 48 in `d-1`, 55 in `d-2`, 15 in `d-e` |
| `period` | 200 steps (4 s) | Each place shows one bubble per period. The step of the period of each place at the start is drawn at random, from 0 to 199 |
| `steps` | 7 steps | Each picture of a bubble is shown 7 steps: the 8 pictures of `bubbles.png` (6 growing, 2 bursting) last 56 steps, then the place shows nothing for 144 steps |
| Column | 0 to 36 pixels | At the start of each period the left of the bubble is drawn at random in its place |
| `line` | -3 | The top of a bubble is 3 lines above the top of the waves, 11 above the surface: the bottom of its dome (line 12 of the picture) is the line under the surface |

The draws come from a seeded source of the drawing (`SurfaceBubbles.SEED`), as the wobble of the water. The state moves in the
step of the picture, after the logic (`view.StagePicture.step`); the columns are kept in meters and turned to pixels when drawn.
The bubbles are drawn opaque at every step, after the waves, in their three colours, the line palette of the waves, as in
`Desert.java`. A frame of the pit of `d-1` with the hero sinking:
[d-1-pit.png](../pictures/desert/d-1-pit.png).

## Actors

The scorpion, the worm, the scarab and the vulture of the README, "Monsters", placed as `stage-*-objects.tsv` says. The
scarab is a type of the original that fits its rule; the three others are types of the remake alone, package `actor.ambush`, after
the types of Underworld. A number marked "(default)" was chosen by nobody: it is the one of the nearest monster of world 1, to tune
after the play of the owner.

The set of actors of the three stages (`stage.json`, `actors`): 0 `hole-jumper-type.json`, 1 `striker-type.json`, 2
`passive-part-type.json` (the sting), 3 `lurker-type.json`, 4 `wave-diver-type.json`, 5 `explosion-type.json`, 6
`explosion-2-type.json`; the roles `explosion-big` and `explosion-small` of `objects` name the last two. A record has the top left
corner of the picture: the middle of the file minus half the width, the line of the ground minus the line of the feet in the picture.

| Monster | Type, sheet | Box (x, y, width, height, pixels of the picture) | Line of the feet | Parameters of the record |
|---|---|---|---|---|
| Scarab | 3 `HoleJumper`, `hole-jumper` | 4, 8, 40, 19 | 27 | speed 100 (default: the quickest scarab of world 1), the other end of its walk in cells |
| Scorpion | 105 `Striker`, `striker` | 12, 22, 72, 40 | 62 | speed 50 (default: the slope walker, type 7), `from`, `to`, reach 48 pixels, 15 hit points (default: type 7) |
| Worm | 106 `Lurker`, `lurker` | 22, 8, 36, 68 | 76 | distance 128 pixels, 150 steps swaying and as many resting, 30 hit points (default: the tongue riser, type 24, for the three) |
| Vulture | 107 `WaveDiver`, `wave-diver` | 18, 26, 60, 32 | 40, the line of its flight | half width 96 pixels, speed 16 (default: the shuttle flyer, type 26), depth 128 pixels, 1 hit point (default: the straight flyer, type 23) |

- **Scarab**: the walker of world 1 (type 3), one hit point, as there. Its record starts at `from` and its parameter 2 is the cell
  of `to`, each end the middle minus 24 pixels: the walks of the file are on whole cells. It walks to and fro and turns at the ends;
  its walks have no hole, so it never jumps.
- **Scorpion** (`Striker`): walks between the middles `from` and `to`, left first, 100 being 1 pixel a step as the walkers of the
  original. When the middle of the hero is ahead of it, within the reach of its front, and his feet within 32 pixels of its own, it
  stops and plays `strike` once (6 pictures of 6 steps), then walks on. Its sting is an actor of the set (`stingEnemy`, type 25, no
  picture of its own) at its tail, which hurts and can be hit only during the picture `stingPicture` 3, the fourth of the README.
  Its body hurts the hero who touches it.
- **Worm** (`Lurker`): hidden in the sand, nothing drawn, it cannot hurt nor be hit. When the middle of the hero is within the
  distance of its middle and his feet within 48 pixels of the sand, it plays `rise` toward him, sways (`move`, 8 pictures of 8 steps, again and again) for the steps of its record,
  plays `rise` reversed and rests as many steps before it can rise again. It hurts and can be hit only while it sways.
- **Vulture** (`WaveDiver`): flies to and fro along its line, the half width on each side, and up and down in a wave of 16 pixels
  every 128 steps; 16 is 1 pixel a step. When the hero is under it, his middle within 48 pixels of its middle and at most the depth
  below its line, it dives at him at twice its speed, then climbs back to its wave. A hit makes it fall.
- **Hits**: a monster has no picture of hurt or death: it flashes as every actor of the game (10 steps), then the big explosion of
  world 1. No monster is pushed by a stroke, so none leaves its walk; the walks of `d-1` and `d-2` are on flat ground that does not
  hurt, never on the thorns or the quicksand, and a vulture dives no lower than the quicksand. The hero has the third sword at the start of the story set (30 a stroke,
  [Story set](#story-set)): one stroke kills each monster. With the first sword (10 a stroke, a stage played alone) the scorpion
  takes 2 strokes and the worm 3.
- **Strokes**: the scarab is too low for the strokes that start above the knees (the spin, the stroke up, the jump stroke); the
  scorpion too low for the stroke up, and its sting hurts the hero who jumps at its front; the vulture flies over the leg sweep.
- **Sounds**: those of every actor (the hit, the explosion, the landing of the scarab), none of their own
  ([Music and sounds](#music-and-sounds)).

## Boss

The giant of bones of [BOSS.md](../../original/desert/BOSS.md), in `d-e`, package `actor.boss.crumbling`, types of the
remake alone. Every number of BOSS.md, "Numbers", "Each frame" and "Boxes", is kept; its fight is a port of `Fight.step` of
`Desert.java`, frame for frame: the reference fight of BOSS.md ends after 1,672 steps in the game as there.

- **Record**: `boss` of `stage-boss-objects.tsv`, enemy 7, type 108 `CrumblingBoss`, sheet `crumbling-boss` (`boss-head.json`), its
  middle at 400 pixels. The head reaches 160 pixels out of the view (`ActorFactory.of` with a reach), so that it is created at the
  start of the stage, and it carries `CHAIN`: it is never removed.
- **Set of `d-e`** (`stage.json`, `actors` 7 to 24, written by the converter): 7 the head, 8 to 21 the fourteen parts in the order
  of `parts.tsv` (`foot-far`, `shin-far`, `thigh-far`, `hand-far`, `arm-far`, `pelvis`, `chest`, `thigh`, `shin`, `foot`, `jaw`,
  `skull`, `arm`, `hand`), 22 and 23 the boxes of the claws (`claw-far`, `claw`), 24 the thrown bone (type 109 `LobbedShot`).
- **Parts**: actors of type 25 (`PassivePart`), created by the head at its first step, mark `NECK`, placed at the point of the head;
  the head gives each the picture of its mode and of its frame, its offset, its bits, its flash and its cut. Each sheet holds an
  animation per mode, `<mode>` looking right (the pictures mirrored) and `<mode>-2` looking left, with the offsets of
  `animations.tsv` in `<sheet>-offsets.json`; the head shows the same animations in its own sheet, transparent, which carries the
  box of the skull.
- **Boxes**: the skull, 34 left to 32 right of its point, 24 above to 22 below (the box 14, 24, 66, 46 of a picture of 96 whose
  point is at 48, 48); a claw, a square of 24 around the tip, the point of the hand plus 20 pixels toward the middle of the bone
  (the opaque pixels more than 12 pixels from the point); a foot, the lower 12 lines of its picture, 32 wide; the bone, 16 x 16 in
  the middle of its picture.
- **Values** of `crumbling-boss-type.json`: `wholeFight` true, `happy` 200, `parts` [8, 23], `boxParts` [22, 23] (erased at the
  death, never drawn), `hurtingParts` [8, 17, 22, 23] (the feet and the claws), `risingParts` [18, 19] (the jaw and the skull
  drawn during the rise), `shotEnemy` 24, `swordHits` 120, `walkEnds` [128, 448] (the middle of its walk, pixels).
- **Hit points**: 120 a level of the sword of the hero at the creation of the boss: 360 with the third sword of the story set, 120
  with the first one of a stage played alone. It falls to pieces at two thirds and at one third, and dies at 0.
- **Whole fight**: the stage switches to the fight at its first step, without a cage nor a music of its own (`BossSwitch`,
  `wholeFight`): the music of the stage goes on. After a death of the hero the whole stage and the fight start again, the hit
  points of the boss kept (`BossPart.keep`), its third derived from them. Victory: song 2 of `1-e` and 200 steps of celebration,
  then the link `boss-victory` ends the story set.
- **Effects**, all of the module `1-e`: rise 22, assemble 8, step 2 (frames 0 and 15 of the walk), slam 10 with the earthquake of
  16 at frame 26, throw 24, hit 46, fall and death 21, explosion 12.

| Decision | Choice taken |
|---|---|
| Does the assemble hurt? BOSS.md gives the skull a box in every mode but the fall and the death | Yes: the skull, the feet and the claws hurt in every mode but the fall and the death, the rise and the assemble included; the skull can be hit only in the stand, the walk, the slam, the spit and the hurt |
| The cut of the pictures at the ground line | In the rise and in the death only, as boss 4 |
| The tip of the claws, "plus 20 pixels in the direction of the bone" | Toward the middle of the opaque pixels more than 12 pixels from the point of the hand, written once by the converter in the offsets of the boxes |
| The hit points after a death of the hero | Kept, as the other bosses, the third taken from them |
| The bone | Thrown from the mouth (40 pixels before and 72 above the feet), its speed the distance to the hero over 32, from 1 to 4 pixels a step, up at 1.75 pixels a step, gravity 0.25; it explodes on the ground (the small explosion) |

## Music and sounds

| Where | Music | Members of `rules` |
|---|---|---|
| `d-1`, `d-2` | `music/desert.sa`, song 0, "The dry sea" (`original/music/desert.txt`): 48 positions of 16 rows at speed 7, 108.5 s at the rate of the game, then again from its start | `music` `desert`, `song` 0 |
| `d-e` | `1-e` song 0, the boss music of worlds 1 and 4 (requirement W5: "the boss has the music of the other bosses") | `music` `1-e`, `song` 0 |
| Victory | `1-e` song 2 | `victoryMusic` `1-e`, `victorySong` 2 |

The song goes on from `d-1` to `d-2`, as the one of Underworld: both stages name the same song. The module of the Desert comes from
the same compiler as the one of Underworld, a table of 32 bytes in its header: the sound converter gives it the 8 bytes the decoder
expects (`convert.sound.SoundConverter`, docs/game.md, "Music of Underworld"). Its song is read from its own table, from the first
offset of the header to the second, 6 words a song (speed 7, rows 16, first 0, last 47, loop 0, tempo 50), and written in
`music/music.json`, `songs.tsv` being of the original. `SoundConverterTest#testDesertSong` decodes it with the replay program at the
rate of the game: 108.5 s of sound, then its end, where the music of the engine starts it again.

The module of the Desert holds no instrument of an effect, and the effects of a stage are those of the module of its music. As
the one of Underworld, it names in `music/music.json` the module of sounds heard while it plays, `2-x` ([sound.md](sound.md),
"Effects of a stage"): in `d-1` and `d-2` the strokes, the wounds and the death of the hero, the quicksand (13), a hit (7), an
explosion (12) and a landing (2) are heard. The monsters ask no effect of one world, so nothing would differ by ear with the
module of sounds of another world. `d-e` plays `1-e`, with its effects.

## Texts

`world.10` (the title of the world) and `launcher.story.desert` (the title of the story set) of `strings/<language>.json`, 10 being
the number `rules.world` of the stages: "Desert", "Désert", "Wüste", "Desierto", "Deserto", "Deserto". No loading text: the key
`story.world.10` is absent, so the loading picture of `d-1` is shown alone.

## Story set

`stories/desert/story.json`, third in `stories/stories.json`, after `underworld`: `d-1`, `d-2`, then `d-e`, the four difficulties of
the original story. The link `boss-victory` of `d-e` ends it. Its member `cheats` gives the keys F1 to F3 of the cheat mode to the three
stages. `"ending": false` goes back to the launcher menu at the end, without the ending of the game. Its member `"sword": 3`
(`stage.StoryFile`, 1 by default, from 1 to 4) gives the hero the third sword at a new game of the set (`stage.StoryRun.newGame`):
the one he has before the lava (BOSS.md, "Decided by the owner"). The save is `saves/desert-<difficulty>.json`.

## Tests

| Test | Rule |
|---|---|
| `convert.desert.DesertConverterTest` | Each tile against `tiles.tsv` (collision and marks); each cell of the three stages against its `-ground.tsv`, the walls of both ends as marks; for each stage in each of the three themes, the two colours of the sky at each entry and the colour of every tile pixel of every column of the map against the list `FOR` at its line; the stage files; the records of the monsters against the files of objects; the sheets of the monsters and of the explosions, their licences; the waves and the bubbles of the quicksand pixel by pixel in the colours of `panel/waves.png`, the water of each theme naming them; same bytes |
| `convert.sound.SoundConverterTest#testDesertSong` | The song of the module in `music.json`, its length at the rate of the game, 108.5 s decoded |
| `scene.StageEffectsTest#testStroke`, `convert.sound.SoundConverterTest#testEffectModules` | A stroke of the hero heard in `d-1` and `d-2`, with its sample of `2-x`; in `d-e`, the one of `1-e`; the module of sounds written for the module |
| `scene.DesertStageTest` | Load and start of the three stages in both levels, objects and monsters by kind, the walks of the monsters on flat ground that does not hurt, exits, the quicksand that drowns, the nine themes, the story set and its sword, the frames of the start of `d-1` in the three themes and the three views; the frame of the pit of `d-1`, drawn again without the bubbles then without the waves of the Desert: it changes only in the band of the waves and of the bubbles |
| `theme.ThemeWaterTest#testWavesAndBubbles`, `#testRefusals` | The members `waves` and `bubbles` of a water: absent, the waves of the game and no bubble; read; refused when not a text, a number not positive, a member missing |
| `view.SurfaceBubblesTest` | The rule of the bubbles: the places of the map, each bubble inside its place; a period, its 8 pictures of 7 steps from its start, then none, the column drawn again at each period; the same bubbles from the same seed |
| `scene.DesertPlaytestTest` | The playtests `stage-d-1.json` and `stage-d-2.json`, from the start to the exit; each gives a hit to each monster, and together they take a hit from each (the hero has 4 hearts: `d-1` from the scarab, the scorpion and the worm, `d-2` from the worm and the vulture) |
| `scene.DesertMonstersTest` | In the play of `d-1`: the hero hurt by each monster, each monster hit by the strokes that reach it, and not by the others |
| `actor.boss.crumbling.CrumblingBossTest` | Each row of BOSS.md, "Each frame": the rise, the assemble, the walk and its ends, the slam, the spit and its bones, the hurt, the fall at each third, the death; the hit points of each sword, the hit points kept; the boxes of the skull, the claws and the feet; the feet between 98 and 478 for 20,000 steps in each third with a hero who runs anywhere; the reference fight, 1,672 steps |
| `scene.DesertBossTest` | In the play of `d-e`: the whole fight from the first step, the music and the effects of `1-e`, 360 hit points with the third sword; the strokes that reach the skull, standing (the jump, the downward stroke) and bent after the slam (also the spin and the stroke up), never the forward stroke nor the leg sweep; the hero hurt by the skull, a foot, a claw, a bone; the pit that drowns |
| `scene.DesertBossFramesTest` | A frame of each move, drawn again without the pictures of the boss: it changes only around the boss; written with `-Dlionheart.frames=<folder>`, to compare with `original/desert/boss/moves.png` |
| `scene.DesertBossPlaytestTest` | The playtest `stage-d-e.json`: the boss beaten, the story set ended, no restart |
| `convert.desert.DesertConverterTest#testBossSheets`, `#testBossClaws`, `#testBossStage` | The sheets of the parts, their animations of each mode and their offsets, the boxes, the bone |
| `actor.ambush.StrikerTest`, `LurkerTest`, `WaveDiverTest` | The rules of the three types: the walk and its ends, the strike in front and its sting, none behind; hidden, the rise, the sway, the sink and the rest; the waves, the dive and its limits, the fall; the hits |

## To be defined

Nothing of this world was played before it was built: the owner plays the three stages, each in the three themes, and the fight.
Never heard nor played: the music of the stages, the sounds of the boss, the speeds and the hits of the monsters, the hit points and
the boxes of the boss.

| Point | Choice taken |
|---|---|
| Effect 9, "hero sinks in the water", which the README gives for the sinking: the water of the game plays the sound 13 (hero.md, "4. Water and lava") | The sound 13 of the water, the same rule for every water |
| Effects of `d-1` and `d-2`: the module `desert` has none and the effects follow the module of the music | Those of the module of sounds `2-x`, named by the module, as for Underworld ([sound.md](sound.md), "To be defined"). To be heard by the owner |
| The top of the sun, line 26 of the drawing of a view of 240 lines, given as the line of the picture of the original | 26 |
| Pairs of tiles of the stages that the catalogue does not hold (`editor.StageChecks`, which learns a tileset of the remake from its `brush/catalogue.json`): 94 cells in `d-1`, 124 in `d-2`, 21 in `d-e` | Kept: the stages are those of `original/desert/`, a warning of the editor, never a refusal; every place is passed (`ReachCheck`) |

## Decisions

Owner, 2026-12-24, the four questions asked before the world was built, the default of each one:

1. Theme of each stage: **`d-1` dawn, `d-2` day, `d-e` dusk**, one day of walk.
2. Sword of the hero at the start of the story set: **3**, the one he has before the lava.
3. Licence of the pictures and of the music: **the licence of the code of the remake, GPL-3.0-or-later**. The music uses samples of
   the original (strings, plucked notes, drums of the modules `2_x` and `8_x`): `music/desert.sa` is under
   `GPL-3.0-or-later AND LicenseRef-Thalion-Lionheart`, the samples all rights reserved by their holders.
4. Place in the launcher: **a story set of its own, after Underworld**.
