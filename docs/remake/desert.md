# Desert

Status: spec of the world, its tiles, its stages, its themes, its quicksand, its music and its story set (batch G37). The four
monsters are batch G38, the giant of bones batch G39: their sections say what is decided so far. Owner, 2026-12-24: the answers of
[Decisions](#decisions).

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
- What the world adds to the code: two optional members of data files, `sword` of a story file ([Story set](#story-set)) and the
  table of the songs read from the module of the Desert by the sound converter ([Music and sounds](#music-and-sounds)). No class
  of another world changes; no name of this world in the code of the game (G1).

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

The monsters of the files of objects (`scarab`, `scorpion`, `worm`, `vulture`, `boss`) are not in `placement.json` yet: batches G38
and G39 place them. Until then the placement files hold no object.

## Files

The converter `desert` reads `original/desert/` and writes `worlds/desert/`, the same bytes at each run. Its list is
`gallery/desert.json`.

| In `original/desert/` | Becomes |
|---|---|
| `tiles.png` | `tilesets/desert.png`, the same picture: 1,186 tiles of 16 x 16, 20 per row, 60 rows, the tile 0 empty, 7 colours and the transparent 0 |
| `tiles.tsv` | `tilesets/desert.json`: the collision of each tile from its column `ground` ([Collision of the tiles](#collision-of-the-tiles)) |
| `stage-1.tsv`, `stage-2.tsv`, `stage-boss.tsv` | Tile layer `ground` of `levels/d-1`, `d-2`, `d-e`: the tile 0 is an empty cell (`.`) |
| `stage-*-ground.tsv` | Nothing: the test compares the collision of each cell with it. The cells of the first and of the last column add the walls `04` and `08` to the ground of their tile: marks `WALL_RIGHT` and `WALL_LEFT` of the layer, as the ends of the maps of the original |
| `stage-*-objects.tsv` | Entry, checkpoint and exit of `level.json`; an empty `placement.json` |
| (the table of the converter) | `stage.json`: theme, level, the difficulties `normal` and `hard` on the same level, rules ([Music and sounds](#music-and-sounds)) |
| `pieces.tsv` | `brush/blocks.json` (`lionengine.blocks`): the 25 pieces, named `<kind>-<piece>` (`scenery-tree`, `stone-stone-2`), the tile 0 of a piece an empty cell |
| `catalogue.tsv`, `catalogue-ground.tsv` | `brush/catalogue.json`, a level of 135 x 58 cells with every tile beside its neighbours, for the brush of the editor, which learns the pairs of tiles of every level of its tileset ([editor.md](../editor.md), "The brush, the blocks and the assistant") |
| `dawn/`, `day/`, `dusk/`: `lists.tsv`, `sky.tsv`, `theme.tsv` | `theme/<stage>-<theme>.json`, nine files ([Themes](#themes)) |
| `layers/clouds.png`, `mountains_far.png`, `mountains_near.png`, `plain.png` | `theme/<theme>-clouds.png`, `-mountains-far.png`, `-mountains-near.png`, `-plain.png`: the same pixels with the colours of the theme, so that each pixel finds its index |
| `layers/sun.png`, `layers/moon.png` | `theme/sun.png`, `theme/moon.png`, the same pictures |
| (the colours of `tiles.png`) | `theme/desert.json`: the registers the tileset was drawn with (`view.PictureSetup`), the colours of the day at the middle of a map; register 0 is the first colour of the sky of the day, so that no tile pixel takes it |
| `loading.png`, 232 x 168, 31 colours after the black | `theme/loading.png`, 320 x 169, in the middle on black, as the one of Underworld |
| `monsters/`, `boss/` | Batches G38 and G39 |
| `pieces/*.png`, `catalogue.png`, `themes.png`, `<theme>/*.png`, `boss/moves.png`, `layers/waves.png`, `layers/bubble.png` | Nothing: pictures to look at and to compare with ([To be defined](#to-be-defined) for the waves and the bubbles) |

Provenance of every file: author "Drawn with Claude for the owner of this repository, 2026, by the program
original/desert/Desert.java", licence `GPL-3.0-or-later`, the licence of the code of the remake, by decision of the owner
([Decisions](#decisions)).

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

The hero who sinks 64 pixels under the surface drowns as in the water of the original (hero.md, "4. Water and lava"): the sound of
the water, his picture sinks, the restart. The waves are the pictures of the game (`panel/waves.png`) in the colours of the theme.

## Actors

Batch G38: the scorpion, the worm, the scarab and the vulture of the README, "Monsters", placed as `stage-*-objects.tsv` says.

## Boss

Batch G39: the giant of bones of [BOSS.md](../../original/desert/BOSS.md), in `d-e`. The stage file of `d-e` already names the music
of the bosses of worlds 1 and 4 ([Music and sounds](#music-and-sounds)) and its link `boss-victory` ends the story set.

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

The module of the Desert has no sound effect, and the effects of a stage are those of the module of its music
(`sound.EffectService`): in `d-1` and `d-2` no effect is heard, as in `u-1` and `u-2` ([To be defined](#to-be-defined)).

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
| `convert.desert.DesertConverterTest` | Each tile against `tiles.tsv` (collision and marks); each cell of the three stages against its `-ground.tsv`, the walls of both ends as marks; for each stage in each of the three themes, the two colours of the sky at each entry and the colour of every tile pixel of every column of the map against the list `FOR` at its line; the stage files; same bytes |
| `convert.sound.SoundConverterTest#testDesertSong` | The song of the module in `music.json`, its length at the rate of the game, 108.5 s decoded |
| `scene.DesertStageTest` | Load and start of the three stages in both levels, objects by kind, exits, the quicksand that drowns, the nine themes, the story set and its sword, the frames of the start of `d-1` in the three themes and the three views |
| `scene.DesertPlaytestTest` | The playtests `stage-d-1.json` and `stage-d-2.json`, from the start to the exit |

## To be defined

| Point | Choice taken |
|---|---|
| The waves of the Desert (`layers/waves.png`, 7 pictures of 32 x 16 as `sprites/waves.png`) and its bubbles: the game draws the waves of `panel/waves.png` for every water | The waves of the game in the colours of the theme, no bubble. An optional member of the water naming its picture of waves would draw them |
| Effect 9, "hero sinks in the water", which the README gives for the sinking: the water of the game plays the sound 13 (hero.md, "4. Water and lava") | The sound 13 of the water, the same rule for every water |
| No effect in `d-1` and `d-2`: the module `desert` has none and the effects follow the module of the music | As in Underworld. An optional rule naming the module of the effects of a stage would give them those of `1-x` or `4-x` |
| The top of the sun, line 26 of the drawing of a view of 240 lines, given as the line of the picture of the original | 26 |
| The monsters of the files of objects | Not placed before G38 |
| Pairs of tiles of the stages that the catalogue does not hold (`editor.StageChecks`, which learns a tileset of the remake from its `brush/catalogue.json`): 94 cells in `d-1`, 124 in `d-2`, 21 in `d-e` | Kept: the stages are those of `original/desert/`, a warning of the editor, never a refusal; every place is passed (`ReachCheck`) |

## Decisions

Owner, 2026-12-24, the four questions of the batches ([game-7-desert.md](../batches/game-7-desert.md)), the default of each one:

1. Theme of each stage: **`d-1` dawn, `d-2` day, `d-e` dusk**, one day of walk.
2. Sword of the hero at the start of the story set: **3**, the one he has before the lava.
3. Licence of the pictures and of the music: **the licence of the code of the remake, GPL-3.0-or-later**. The music uses samples of
   the original (strings, plucked notes, drums of the modules `2_x` and `8_x`): `music/desert.sa` is under
   `GPL-3.0-or-later AND LicenseRef-Thalion-Lionheart`, the samples all rights reserved by their holders.
4. Place in the launcher: **a story set of its own, after Underworld**.
