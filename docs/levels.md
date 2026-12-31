# Levels

The stages of `original/levels` as the files of the game, written by the converter `level` (`convert/`). A converted file is
never edited: change the converter, or write an override beside it ([0008](decisions/0008-converted-files.md)).

## Names and files

`<world>` is `world-<n>` (the number of the world in the original), `<stage>` the name of the original with a hyphen: `1-1`, `2-1`, `1-e`.
The boss sets and the airship (`1_e`, `5_e`, `6_e`) are stages of their own, after the stage they belong to. 7_2 is `original/levels/7_e`.

| File under `worlds/<world>/` | Holds |
|---|---|
| `world.json` | `lionheart.world`: title key `world.<n>`, the stages in the order of the script |
| `tilesets/<tileset>.json`, `.png` | `lionengine.tileset`: the tile picture (20 columns, tile number = index) and the usual collision of each tile |
| `levels/<stage>/stage.json` | `lionheart.stage`: theme `worlds/<world>/theme/<stage>.json` (one per stage, written by `convert.theme`), the level, the difficulties `normal` and `hard` |
| `levels/<stage>/level.json` | `lionengine.level`: layer `ground` (tiles, marks), layer `objects` (entries, checkpoints, exits) |
| `levels/<stage>/placement.json` | `lionheart.placement`: the limits of the camera and every object of the record file with its parameters, but the storage records (below) |
| `levels/<stage>/hard.json` | the differences of the hard level, see below. No file when the hard level is the normal one |
| `levels/<stage>/hard/level.json`, `placement.json` | the hard level of 1-1, 2-1, 2-2, 3-1, 3-2, whose map has another size (a level of its own) |

Storage records (left out by decision of the owner): the original keeps one record of each enemy kind of a stage packed in an
area the hero never reaches, so that the objects it creates at runtime (explosions, parts, invisibility, crystal stars, shots) have
their pictures loaded. The game takes the kind of a runtime object from the stage file (`objects`, written from `convert.level.Roles`)
or from a constant of the type file, and a record in view is created when the view moves fast (cheat flight), so these records
would appear inside the ground: the converter leaves them out (`convert.level.StorageRecords`, a table of the record numbers per
stage and difficulty). The other records keep their numbers, so attachments, checkpoint orders and boss points still resolve.

| Stage | Normal records left out | Hard records left out |
|---|---|---|
| 1-1 | 1 to 8 | 1 to 8 (level of its own) |
| 1-2 | 52 to 59 | 55 to 62 |
| 1-3 | 1 to 8 | 1 to 8 |
| 2-1 | 45 to 49 | 57 to 61 (level of its own) |
| 2-2 | 96 to 99 | 116 to 120 (level of its own) |
| 3-1 | 74, 75, 107 to 117 | 105, 106, 139 to 149 (level of its own) |
| 3-2 | 10 to 15, 17 to 19, 21 to 24 | 11 to 16, 18 to 20, 22 to 25 (level of its own) |
| 3-3 | 67 to 79 | 76 to 88 |
| 4-1 | 28 to 31, 34, 35, 125 to 130 | 29 to 32, 36, 37, 128 to 133 |
| 7-1 | 1 to 9 | 1 to 9 |
| 8-1 | 1 to 9 | 1 to 9 |

Kept, though packed the same way (doubtful): 1-e record 2, 2-2 normal records 100 to 104, 6-e records 1 to 4, and in 4-1 the
generator and its ball (normal records 32 and 33). The hard records of a stage without a level of its own are written in
`hard.json`, applied when the stage is loaded in hard or lionhard ("Hard levels"). `convert.level.StorageRecordsTest` checks the table on `original/entities.tsv`,
`scene.StorageRecordsPlayTest` loads every stage in both difficulties.

Tilesets: `1-1` (stages 1_1, 1_2, 1_3), `1-e`, `2-1` (2_1, 2_2), `3-1` (3_1 to 3_3), `4-1`, `5-1`, `5-e`, `6-1`, `6-e`, `7-1`, `7-2`, `8-1`.
The theme, the sprites and the pictures of a world go in the same `worlds/world-<n>/`. The start of each stage beside the original is in `docs/pictures/<stage>/`.

Colours of the objects of a set shared by two stages (`2_x`, `5_x`; reference/formats/obj.md, "Colours of the pictures"): the sheets
have the colours of the first stage (2_1, 5_1) and a template for the other (`2-2`, `5-e`). A map draws its objects through the
registers of its tileset, so a sheet takes the template named after the tileset of the map: 2-2 draws the tiles of 2-1 and keeps the
sheets as they are, its palette gives them the colours of 2_2; the airship (tileset 5-e) takes the template `5-e`. The airship is
played on the stage file of 5-1 (its boss part): after the switch its tiles and objects take the colour registers of the theme 5-e,
the sky, the lists and the layers of the ride stay (`view.PictureSetup.withColours`). `view.ActorColoursTest` checks every object
of both sets in both stages against `original/objects/<set>/` and `<set>-as-<stage>/`.

Third spider cave: the stage `2-3` of world 2, that the original does not have, is written by the converter `cave`: its
level, placement and stage files in `levels/2-3/`, and `theme/2-3.json`, the palette of 2-2 with a colour shift. It has the tileset and
the sheets of 2-2, no picture of its own, and the same level in hard. `world.json` does not list it, the story set `third-cave` does.
Its sources, its objects and its colours are in [remake/third-cave.md](remake/third-cave.md).

Training: `worlds/training/levels/training/`, written by hand for the mode of the launcher menu, no converter. It is built from
blocks of the maps 1-1 and 1-2, over the tileset, the theme and the actors of world 1 and the dummy of the test world. Its stage file has
the member `hints`: the texts shown along the way. Its places and the format of the hints are in [remake/training.md](remake/training.md).

Arena: `worlds/arena/levels/battle/`, written by the converter `arena` for the battle: the map of the old remake in tiles of 1-1, and its waves in
`waves.json`. Its playtest `stage-battle.json` holds until the last wave ([remake/battle.md](remake/battle.md)).
`worlds/arena/levels/versus/` is a stage file by hand on the same map, without monsters ([remake/versus.md](remake/versus.md)).

Random levels: `worlds/random/`, blocks cut from the maps 1-1, 1-2 and 1-3 by the editor and a stage file whose level is made
from a seed at each start ([remake/random-levels.md](remake/random-levels.md)).

## Units and places

Meters from the bottom left of the map, y up, through `core.Scale`. A cell of the level is one meter; `ground` rows are from the bottom.

| Place | Source (`entities.tsv`, type 12, the revive point) | Level file |
|---|---|---|
| Start | first parameter 9999. Without one, the screen 0, 0: the hero 144 pixels right, 152 down | entry `start`, at the pixel `x - 6, y + 2` of the record; the hero stands on the ground found at heroX + 8 from y + 2 down 21 rows, fakeGround the lowest (game-loop.md, "Start and restart", 10; `scene.HeroPlace.findFeet`), so he never starts by a fall; the flight (world 6) keeps the height of its entry |
| Checkpoint | first parameter 0 or more, 5555, 7777 | checkpoint `checkpoint-<record>`, the area of the record, `order` of the first touch of the playtest, else by x then y ("Order of the checkpoints"), restart as the start: on the ground found the same way |
| Exit | first parameter `-n` (stage `n` of the script), `-8888` the secret exit | exit `exit-<record>` to the stage the story gives (`stories/lionheart/story.json`: the `next` link, else the only non-secret link; the `secret` link for `-8888`), entry `start` (`amulet` for a `return` link), fade; no fitting link fails the conversion |
| Return from the secret stage | the record -8888 of 4_1 | entry `amulet` |
| Water | -9999, -9998 | none: in the placement file, with the parameters |

The special parameters 5555 and 7777 (start of a boss part) stay in the placement file with the others: a checkpoint of the level file holds only the place.
The limits of the camera are `camera` of the placement file: area `x, y, width, height`. 1_e starts at 571 (9136 pixels, game-loop.md). The ride (5_1) keeps its 20 rows; the shift to 103 rows is a rule of the stage.
Border of the level: the first and last column of the original are walls that keep the hero in the map. The converter keeps them as marks where the tile lacks the wall (`core.Marks.WALL_LEFT`, `WALL_RIGHT`); it does the same inside the map for
3_3 and the arena of the battle only. Where a cell of these two columns is no wall, as in many maps, the hero is stopped at the same place by the width of the map (`hero.HeroSystem.setMapWidth`): the middle
of his box stays 1.25 m from both sides.

### Order of the checkpoints

The `order` of the checkpoints of a stage is the order in which its playtest first touches them (docs/game.md, "Order of the
checkpoints"); the restart is the farthest checkpoint reached by that order. The converter (`convert.level.CheckpointOrder`) reads
the order file `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/<stage>.json`
(`"format": "lionheart.checkpoint-order"`, `"records"`: the record numbers in first-touch order); the checkpoints not listed follow
by x, then y, then record, and a level without a file is ordered by x, then y. The converter refuses a listed record that is no
checkpoint of its level. A hard level has its own file, `<stage>-hard.json`, in the order of its own playtest ("The hard routes"): its
records are not those of the normal level. Hard files: 1-1, 1-2, 1-3, 2-1, 2-2, 3-1, 3-2, 3-3, 4-1, 8-1 (7-1 has no checkpoint). Normal files: 1-1
(76, 89, 94, 103, 108, 124; 64 never touched), 1-2 (113, 119, 153, 131, 134, 138, 144, 174, 189, 198, 211, 102, 100, 90, 146, 38,
41, 47, 15; 66 never touched), 1-3 (102, 99, 178, 189, 197, 49, 141, 143, 229, 146, 234, 237, 161, 165, 247, then the boss point 248;
26, 29, 47, 211, 213 and 226 never touched), 2-1 (3, 14, 30), 2-2 (3, 34, 39, 45, 10, 66; 33 never touched), 3-1 (85, 56, 53, 52, 58, 37, 34, 22, 17, 4; 46 never touched), 3-2 (25, 32, 54, 127,
76, 92, 94, 98, 103, 107, 33, 45, 51, 115, 116), 3-3 (18, 25, 31, 36, 99, 104, 108, 110, 109, 46, 54, 120, 127, 139, 135, 61; 19,
98 and 114 never touched). The first touch is by the body of the contacts (see "A stage in play"). 4-1 (25, 39, 41,
47, 50, 51, 71, 84, 90, 104; the floor of the original closes the hole to 100; 5555, 100 to 103 and 105 to 120 never touched, the switch comes at the first), 8-1 (192, 133, 165, 177, 47, 52, 92),
5-1 (23), 6-1 (94, 113, 167, 207, 227, 238, 244, 260, 290, 329, 348, 398, 402, 419; reached by the column of the hero): each is
its order by x, so the converter writes the same levels. The boss parts played alone (1-e, 5-e, 6-e) have none: their playtests
start at the boss point of their host.
`scene.CheckpointOrderTest` replays each playtest `playtests/stage-*.json` listed in `playtests/provenance.json` and checks that the
checkpoints it touches have increasing orders, before every untouched one; a boss part alone (1-e) starts at the boss point of its
host (order 15 of 1-3, the untouched checkpoints after it), and only checks that it touches none farther. To add a stage: add its playtest, run
`scene.CheckpointOrderTest`, write the first touch it reports into a new order file, run
`java -jar convert/target/lionheart-remake-convert.jar all` after `mvn -q -DskipTests package`, then `--check`.

## Collision, in the form of the engine

| Original (ground byte) | Tileset file |
|---|---|
| bit 5 without a slope | solid side `top` |
| bit 2, a wall on the right | `right`; bit 3, a wall on the left: `left` (the walls of a cell with a slope are ignored, as the original does) |
| bit 4, ceiling | `bottom` |
| slope 1, 2 (30, 45 degrees) | `collision: slope`, `slopeLeft`, `slopeRight`: `1 - h / 16` with the heights of the table of collisions.md, mirrored when bit 3 is set |
| slope 3 (60 degrees) | steep slope of the engine, two cells for one: bit 5 set `1` to `-1` (top of the ramp), clear `2` to `0` (under it) |

The usual collision of a tile is the ground byte it has most often in the maps of its tileset (the lowest when several have it as often), as measured in
[collision-exceptions.tsv](reference/formats/collision-exceptions.tsv): 4,936 cells differ, of which 2,008 border and 2,060 replaced by the usual one (74 more
have both another ground and other marks).
The flags of the tiles (bits 11 to 15) are marks, numbered from the bit: 0 rope, 1 climbing edge, 2 damaging, 3 deadly, 4 destructible. The marks of a tile
are the flags that all its cells have; the marks of a cell of the level file (`marks` of the layer `ground`) are the flags it has more, so a cell has exactly the
flags of the original: the 615 cells that hurt and the 253 cells that cannot be climbed, which the tile usually allows, are kept.

A cell where the usual collision of its tile would make a floor or a slope appear, disappear or change (the table "Floors and slopes
kept as marks" below) keeps the floor of the original as marks of the cell, the tiles and the tilesets unchanged: 5 floor,
then the bits of its ground byte that make the floor, 6 the slope bit 0, 7 the slope bit 1, 8 down to the left (bit 3, for a slope
only), 9 the top or the half of a slope (bit 5) (`core.Marks.FLOOR` to `FLOOR_HALF`, written by `convert.level.Levels`, read by
`scene.StageCells`). Such a cell gives the collision the slope or the top of its marks, decoded as in the table above, instead of
the floor of its tile, and keeps the walls and the ceiling of its tile, without walls under a slope; a floor mark alone is a cell
without floor. The editor names them `floor`, `floor-slope-low`, `floor-slope-high`, `floor-to-left`, `floor-half`.

Simplifications, to look at when the first stage is played:

- The heights of a slope are the straight line of the table: the slope 1 and 2 mirrored by bit 3 (`7 - x / 2` of the original is `7.5 - x / 2`, half a pixel).
- A slope of 60 degrees in the original has a second ramp in the other half of its cell when bit 5 is clear. Only the line of the engine is kept.
- Slopes 2 with bit 5 set go below their cell (up to 23 pixels): the engine clips them to the cell.

## Hard levels

The differences of a hard level are a JSON Patch (RFC 6902, operations `add`, `remove`, `replace`) in a file of the format `lionheart.differences` 1:
`{"format": "lionheart.differences", "version": 1, "level": [operations on level.json], "placement": [operations on placement.json]}`.
`StageDifficulty.differences` names it, `stage.DifferencesFile` reads it, and `StageFile.loadLevel` and `loadPlacement` apply its lists
(`EditDocument` of the engine) each time the stage is loaded in this difficulty: `scene.StageLevel` gives the level and the placement
played to the actors, the boss points and the boss parts. `HardLevelsTest` plays the six stages; `LevelConverterTest` checks that the
differences give back the hard documents byte for byte. A row of tiles that changes is one operation; a list of another size (the objects) is replaced whole.
Same size of map: 1_2, 1_3, 3_3, 4_1, 7_1, 8_1 (5_1 and 6_1 have the same map but other objects, 7_2, 1_e, 5_e, 6_e have one version).

## A stage in play

The stage file names, besides its theme, level and difficulties:

| Member | Holds | Default |
|---|---|---|
| `placement` | the placement file of its level | `placement.json` beside the level file; a level of a difficulty has its own beside it |
| `actors` | the actor type file of each enemy index of the records (`"15": "worlds/world-1/sprites/checkpoint-type.json"`) | none: no object is created |
| `objects` | the type file of each role of the stage script (`convert.level.Roles`) | none |
| `rules.world`, `rules.loading` | the world of the story text and the picture shown while the stage loads, until the fire button | none |
| `rules.music`, `rules.song` | the module of `music/` and its song | none: the music goes on as it was |
| `rules.heroLine` | the first line of the hero of the copper list | 51 |
| `rules.water` | the water line, pixels above the bottom of the map (`InitWater`: 48, 128 in world 3, 46 in 4_1, 0 for the lava of 7_2) | none: the hero drowns 64 pixels under the bottom of the map |
| `rules.blink` | whether a pushed hero blinks (requirement V6); `false` in 6-1 and 6-e | `true` |
| `rules.bossMusic`, `rules.bossSong` | the music of a boss that fights in the map of this stage from a point 5555 (4-1); a boss part with a stage file of its own names its `music` | none: the music of the stage goes on |
| `rules.victoryMusic`, `rules.victorySong` | the jingle of the defeat of the boss, in the stage file that holds the boss: 1-e, 4-1, 6-e, 7-2 | none: the music goes on (world 5) |
| `rules.amuletMusic`, `rules.amuletSong` | the jingle of the amulet of a secret stage (8-1) | none: the music goes on |

Once switched to a boss part with a stage file of its own, `blink` and the jingles are those of the file of the part, not of the stage it is
played in (`BossSwitch.getFile`). The colour register of the hit flash is the member `flash` of the theme (1 by default; 2 in the worlds 3, 6,
7 and 8, 17 in world 2, written by `convert.theme`), and the stages of the keys F1 to F10 then 1 to 4 of the cheat mode are the member `cheats` of
the story, ids in the order of the keys: a key without id does nothing.

A type file that does not exist yet is left out: its objects are not created. The play follows the checkpoints and the exits of the level file
(`stage.StageProgress`, the engine `LevelProgress`): the restart is at the farthest checkpoint by `order` (P3), an exit ends the stage unless the hero dies
(B1). A place is met by the body of the contacts with the objects, as in the original (objects-common.md, "Type 12: revive point";
collisions.md, "Contacts with the objects"): from 4 pixels left of the middle to 3 right, the sides included, and from the feet to 56 pixels
over them standing (32 kneeling), the top and the bottom excluded; not by the box of collision of the hero, 1 x 3 meters, which missed the exit
of 1-2, 3 meters over the floor under it (`StageProgress.setBox`, also used by `scene.CheckpointOrderTest`). The story (`stories/lionheart/story.json`) chooses the next stage: the link whose stage plays the level the exit names, else its `next` link.

The converter writes these members in every `stage.json`: the actors of the set of the stage that have a sheet, the roles, and
`rules` (`world`, `music`, `song`, `heroLine` 17 in worlds 2 and 6, `water` with the WATER flag, `ride`, `loading`,
`blink`, the songs of the boss, its defeat and the amulet: `convert.level.StageMusic`). No stage has an override.
1_1, for example: actors 0 to 35 of `1_x`, roles 13, 14, 17, 19, 34, 35, loading picture of world 1, music `1-x` song 0, water 48.

The 1_1 run of `playtests/stage-1-1.json` (normal, from the start to the exit `exit-129`) is played by `scene.StagePlaytestTest`.
A second run, `playtests/stage-1-1-pickups.json`, takes the pickups: it climbs the ledges of the trunk under the island
(cells 55 to 65, top 23) to the four crystals of the records 70 to 73 and the small potion 74, then takes the big potion 123 on the way
to the same exit, in 4135 steps. The diagonal rope from 32, 8 to 58, 34 does not lead there: a hero hanging from a rope of 45 degrees
slides down it whatever the stick (hero.md, the HANG speeds of `ground` 4 and 5). `EditorTest.testPlaytestStage11Pickups` plays it through
the editor hook.

## Finding a playtest

`PlaytestSearch` (`game/src/test/java/com/b3dgs/lionheart/scene/`) writes the playtest of a stage. It is a `main`, not a test,
so the build never runs it. It searches in segments of 12 steps over 12 input options (a beam of 6, scored by the walking
distance to the next checkpoint or the exit, or by the x of the hero when a stage has no exit), then writes the JSON of the
playtest with its expectations. The search is seeded and reproducible (the seed orders the options; the simulation seed is fixed).

Compile and take the test classpath (the exec plugin is not available offline), then run it:

```
mvn -B -q -o -pl game test-compile dependency:build-classpath -Dmdep.outputFile=cp.txt -Dmdep.includeScope=test
xvfb-run -a java -cp game/target/test-classes:game/target/classes:$(cat game/cp.txt) \
  com.b3dgs.lionheart.scene.PlaytestSearch <stage.json> <levels> 320x240 <seed> <budget steps> <out.json> [playtest to repair]
```

Example: `... worlds/world-1/levels/1-1/stage.json normal 320x240 1 4000 /tmp/1-1.json`. The budget is the most steps of the playtest.

When the search stalls (the hero stays in a pit or at a wall), give a partial or older playtest as the last argument: the tool
reads it back into segments (the keys held at the second step of each segment), then repairs it around the first loss or the
farthest x, deleting, inserting or replacing segments, and extends it with the beam once it no longer fails.

The search aims at the checkpoints and the exit, never at a pickup off the way. To take one, find the start of the route
to it apart, then extend it: for `stage-1-1-pickups.json`, keep the first 58 segments of `stage-1-1.json` (the hero at the trunk under the island),
run a beam over the same 12 options scored by the pickups taken and the distance to waypoints (the top ledge of the trunk,
then the crystals) until the hero has taken them, then call `PlaytestSearch.search(start, budget, false)` from a class of the
same package (not committed), which extends the start with the beam, without the repair that would rewrite the detour.

Options of the search, as system properties before the class name (`java -Dplaytest.beam=12 ... PlaytestSearch`):
`playtest.waypoints` (tiles `x,y;x,y`, Y up, passed in order before the exit, instead of the checkpoints, which may lie on
other branches), `playtest.reach` (`2,4`: the distances from the middle of the hero that pass a waypoint), `playtest.extend`
(`true`: extend the playtest given as the last argument with the beam, without the repair), `playtest.options` (12, or 18 with
the strokes left, up, down, jump and jump left or right), `playtest.beam` (6), `playtest.lookahead` (48 steps played after each
segment, a loss in them counting as a loss) and `playtest.aheadHolds` (`true`: hold the keys of the segment in them),
`playtest.heart` (cost of a heart lost, 300, a tile costing 10), `playtest.kill` (score of an explosion heard, 0: more makes the
beam farm a generator), `playtest.seg` (12). A restart costs 1,000,000: a playtest never has one. A stage that hosts a boss part
(1-3) ends at the switch to it; a boss part (1-e, played from the boss point of its host) is scored by the hits on the boss, its
phases and the distance to its head in its windows, with a beam of `playtest.bossBeam` (24) in them, until its victory. A
stage that switches to its boss part in place (4-1, `BossSwitch.isInPlace`) goes on after the switch, scored as a boss part
from then on (for boss 4, the distance to a place 2.5 m beside its place); its exit is secret (-8888): taking it counts as a
loss, and it is not a target. The written playtest expects every event probe its route meets (`scene.PlaytestSearch.Route`,
the same probes as below).
Search from the last good state: cut a playtest at a segment (`steps` a multiple of 12), add held keys by hand where the beam
will not take a loss it needs (2-2: strike through the two small spiders at x 82), then extend it.

Options to go on from a playtest: `playtest.keep` (`true`: keep the input of the playtest given as the last argument step by step, its
timings finer than a segment, and extend it with the beam; the budget counts its steps), `playtest.aheadLands` (`true`: in
the look ahead, hold the keys of the segment while the hero is in the air, then none, so a jump over the lava is not lost by
releasing it), `playtest.gravity` (`true`: the walking distance does not cross the walls, the tiles under the water line, nor
the tiles that are neither above a ground nor in the reach of a jump from a tile the hero stands on, `playtest.jump`, `4,5`
tiles aside and up). Cut with any step then, and append the holds found by hand on the headless play.

The recorded routes, normal, 320 x 240. A route is found by a search, then repaired when a rule of the game changes, so its steps here are
those of the file, not of the first search described below:

| Playtest | Steps | Playtest | Steps |
|---|---|---|---|
| 1-1 | 2840 | 4-1 | 14160 |
| 1-1-pickups | 3922 | 5-1 | 2789 (the switch) |
| 1-2 | 7975 | 5-e | 17303 |
| 1-3 | 12151 (the switch) | 6-1 | 22095 (the switch) |
| 1-e | 2277 | 6-e | 2483 |
| 2-1 | 2433 | 7-1 | 3204 |
| 2-2 | 4430 | 7-2 | 18089 |
| 3-1 | 4985 | 8-1 | 4864 |
| 3-2 | 5683 | u-1, u-2, u-e | 2243, 1439, 1075 |
| 3-3 | 9514 | dusk, meet-1, training | 700, 900, 2568 |

How each was searched, to search it again:

Route of 4_1, `stage-4-1.json`, seed 1, `keep=true aheadLands=true gravity=true jump=7,5`, extended segment by segment, the
holds found by hand appended between (the jump of x 166 to 171, the stones pushed at x 412 and 441 and ridden, the balls 80 and
82 jumped with a hit each, the hops of x 759 to 785 behind the balls of the generator 89), the switch at step 10271; the fight
from step 10284 by a beam of 24 over 20 holds of 12 steps (11 held, 1 released), scored by hearts x 1000 - boss hit points x 10
- the distance to 1 m right of the head, a state a hero x of 0.25 m apart: the big potion of the arena, hits in the rise,
the stand and the walk, then up strokes standing 1 m right of the head through the stand of 350 steps and the stand after
the first jump (12018 steps, boss 4 beaten at step 11517, two hearts left, the pose of the end from 11818 to 12018).

Route of 8_1, `stage-8-1.json`, seed 1, `keep=true aheadLands=true gravity=true`, extended segment by segment from the owner's
recording: a step left in the fall at step 330 to touch the checkpoint 192 first, the swings 122 and 123 ridden, the bounce on the
rising spikes at x 113 that lifts the hero to the ledge of row 20 (one heart, as in the original), then the climbs (a hang, keys
released, then up held or pressed again), the tower from x 205 and the jumps over the two hole jumpers at x 248 found by a beam of
16 to 24 over holds of 12 steps (11 held, 1 released; options none, the arrows, up with left or right, strike and strike with an
arrow) toward hand-placed goals `x, feet, radius`, scored by hearts x 100 - the distance to the goal - 3 while not standing, a state
keyed by x, feet, hearts, pose and picture (the picture keeps the steps of a climb apart); the flying shells and the small ledges
of x 260 to 267 by `waypoints` with `options=18 beam=12 heart=3000` (4838 steps, the amulet at step 4454 with three hearts, the
pose from 4488 to 4838). A climb needs a new press of up once the hero hangs: up held from the jump keeps him hanging.

Route of 5_1, `stage-5-1.json`, seed 1, `options=18 heart=3000 beam=12`, budget 3300: the beam rides to the switch in 2768
steps, never hurt (the flyers 83 and 84 and their balls jumped over or struck in the air); a stroke on the mount (stroke 10, no
pose of its own: the pictures 113 to 116) and a last jump added by hand, so that the hero touches the upper checkpoint 23 of the
boss point first and the switch comes on the landing (2795 steps). The switch waits for the hero on the ground of the ride.

Route of 5_e, `stage-5-e.json`, the airship alone from its start on the mount, no restart: segment by segment
with goal beams over holds of 12 or 6 steps (hearts minus the distance to the goal, a look ahead), grids of holds and a pump of
the swings, along the owner's recording; the expectations written with `playtest.keep`. The hull to the stern, the rope bar under
the permanent laser 115, the swings 119 and 81 and the stone of the catapult 83 up to the roof of x 164 to 179, the guard 76, the
swings 77 and 71 to the capitals, birds struck on the capital of x 73 to 77 at 25 m (a held left stroke, a stroke in the jump), the
cabin roof of x 41 to 60 and its guard 65 (a beam that fails on a throw of the stone of the catapult 64 by a stroke of the
fight), the stone of the catapult 64 (a down stroke in the jump onto it), the capital of x 73 to 77 at 66 m reached by the hurt bounce of
a jump struck by the ball of the swing 52 at its apex (its potion gives the heart back), the yard of x 81 to 86, the swing 41
pumped to the yard of x 90 to 106 and the potion of the crow's nest of x 95 to 99 (four hearts), the yards past the laser 44,
the stone of the catapult 53 (struck downward while the ball of the swing 45 is up) over the wall of x 132 to 134 to the deck,
the steps up to the platforms of y 60 and down to the helmsman, beaten from the deck with jump strokes (four hearts kept), then
the 150 steps of the pose and the end. A jump from a capital needs the jump held over the whole segment; the jump reaches 4.4 m,
so the mast brackets are scenery, as in the original map.

Route of 6_1, `stage-6-1.json`, the flight from the entry `start` to the switch to the metal
dragon, never hurt: a beam (a tool not committed) over holds of 12 steps of the orders (none, up, down, left, right,
the diagonals, strokes), scored by hearts x 1000, the explosions heard x 5, a look ahead of 48 to 72 steps with the keys released
(a lit mine blasts within it)
and, from x 450, 100 per m beyond 3 m from the left of the screen, where the owner's recording keeps the
dragon (the crossing flyers rest at the left edge, then charge at their height). Width 4 over 10 options to x 383, then widened
to 6 to 8 over 12 options from saved prefixes where a heart was lost (the waves of crossing flyers of x 490 to 525). The
hearts these waves and the lit mines cost (x 208, x 682) are won back by local repairs: 1 to 8 segments of 12 steps replaced by one of
13 flight holds that pushes the next loss 150 steps further, the old keys kept after. Each evaluation replays the whole prefix (no saved state), so a level costs up to 12 s at the end.
Its checkpoints are reached by the column of the hero (`Checkpoint.VALUE_COLUMN`): `scene.CheckpointOrderTest` counts them
passed by his x, and the first touch is their order by x (94 to 419), so 6-1 needs no order file.

Route of 6_e, `stage-6-e.json`, the metal dragon alone from the boss point of 6-1, along the owner's videos `stage11_boss.avi` and
`6_e.mp4`: the approach dodges the beams to x 24.3 under the line 170, where the dragon of the hero is pushed down as he goes right
(objects-castle-flight.md, "82 Flugdrache", 2), the dragon held at the line 300, its saddle 164 pixels under the deck. The first way up
is the one of `6_e.mp4`, by the claw under the deck (line 304, a ledge as the deck): a jump from the saddle (attack with the stick
centred, then up with attack held) catches the left end of the claw (pose `climb`: a hang, then up, 56 steps); on the claw his sword
sends back the head that comes at him; a jump straight up hangs him on the deck at x 38.4 and he climbs on it
(`World6DeckTest.testDeckByTheClaw` plays this way alone). On the deck (line 208, x 34.5 to 38.4) he stands, runs and hits the lantern
with the leg sweep from x 34.5; after each hit he falls through the deck onto his dragon (`noGround`), flies back and comes on the deck
again by a jump from the saddle that catches its ledge at x 36. Four hits, all from the deck, no heart lost; after the last one he
celebrates on the deck and the stage ends. The search (a tool not committed, on `RouteSearch.Run.fork`): a beam of 40 to
60 over 28 holds of 6 steps (the keys of `RouteSearch`, plus down and up with attack and a side, attack pressed again), toward a goal in
turn: stand on the deck, one hit point less on the lantern, back on the saddle; a hurt refused; a hanging hero climbs at once.
World 6 has no invented ground, before the boss nor in 6-e.

`RouteSearch` (same package) extends a playtest toward hand-placed goals `x,feet,radius,mode` (mode 0 pass, 1 stand,
2 carried), over holds of N steps, with a beam, a look ahead with the keys released, a number of hurts allowed and an enemy type
to beat: `... scene.RouteSearch <stage.json> <playtest or -> <out.json> <hold steps> <most holds> <beam> <look> <goals> [hurts]
[foe-type.json]`. In 3-1 ride the moving blocks and jump while they turn: they cannot
be walked on while turning. It replays its start once and tries each hold on a copy of the run of its node (`RouteSearch.Run.fork`, a deep
copy of the objects of the play, `RouteSearchTest.testForkPlaysAsReplay`).

The routes of worlds 1 to 3 follow the straight route of the owner recording of their stage, from the start to the exit (to the boss
point for 1-3), without secret, detour or pickup off the way: goals placed on the route of the recording, searched by `RouteSearch`
segment by segment, with hand holds where the timing matters. `StagePlaytestTest`, `World1PlaytestTest`, `World2PlaytestTest` and
`World3PlaytestTest` replay them.

What these searches taught:

- The water waves in the logic (`actor.WaterLine`): a hero 4 meters under the wave drowns. 1-3 crosses its
  sinking platforms from x 135 again and waits 223 steps on the ground at x 195 for the phase of the waves of its second
  swamp; 3-3 crosses the pool of x 482 to 540 on the floating rocks (x 494.5, 500.5, 505, 519.5 and 528), as the owner, not
  by its floor, which the high wave drowns.
- `RouteSearch` writes the expected x 16 pixels below the x of the last step: the editor reads the probes once the stage ended,
  from the hero of the next stage. A search also ends at the switch to a boss part (1-3), and the hurts of its look ahead count
  against the hurts allowed. The system property `route.options` replaces the keys tried (`R,RJ,L,LJ,-,J,...`, `-` for none).
- A big spider (2-1, 2-2) blocks and cannot be stood on: kill it by strokes on its open head. It opens its head and attacks only
  while the hero stays left of its x; a beam pressed against it waits forever, so place the kill goal some tiles left of it, as
  the owner waits. With the foe argument, a foe that comes into view counts as a loss: walk into the spawn range of the next big
  spider by hand, or search that part without the foe.
- A duelist (3-1, 3-3) attacks only while the hero is in its area: a search that aims past its post waits there for ever. Put a
  goal on the duelist with its type as the foe argument and hurts allowed, so the beam fights it.
- World 1 has no climbing element: bit 12 of the tile word is set in none of its maps (checked by the owner), its ropes are
  the vines flagged by bit 11. The ledges of the trunks and shafts are floor cells two to four tiles apart, jumped from one to the
  next. The trunk of 1-3 at x 506 has a gap of 7 tiles (y 15 to 22), over the highest jump: the playtest crosses it by the
  knockback of the shell 159, then a jump off the stunned shell 160.

World 7, from the owner's recordings of the original. `stage-7-1.json`: `RouteSearch` toward the blocks and floors of the tower segment by segment, holds of 8 steps, beam 8 to 12, look 24,
one hit point allowed per segment. Three places need a scan of the step instead of the beam, each from a saved prefix: the swing of
mode 2 at 23, 44 grows only when the hero kneels while it goes down and stands while it goes up (objects-swamp-tower.md, type 36),
so the route kneels or stands by the way the hero moves against the middle of the swing for 220 steps, then jumps up through the
floor at 45; on the floor at 60 the hero takes the two potions (31, 60 and 12, 60), waits at x 11.4 in the shallow water for the
turning platform of 21, 69 (one turn in 1638 steps) and runs onto it; from the platform at 129 the jump to the block of 18, 132 is
the one of a scan over the run before it. The water rises from 3 m to about 115 m on the way. `stage-7-2.json`:
a beam over holds of 12 steps and 18 options (those of `RouteSearch` with jump and attack together), width 10,
look 24, scored by the phase of the fight (`actor.boss.phased.PhasedFight`), the hit points of its foe (flyer, statue, demon), the
hit points of the hero and his distance to the foe, a loss always last; the flyer takes about 5000 steps from the posts, the
statue falls to the shots struck back, the demon to 23 strokes (docs/game.md, "Playtests of world 7"). 7-2 is a boss part from its first step
(`BossSwitch.isSwitched`), where `RouteSearch` and `RouteSearch.Run.play` stop: `World7PlaytestTest` plays it step by
step.

**When a rule changes and a route fails**, the old route is kept where it still holds and repaired from there.

- Match the start first: a beam over the keys of the first steps, scored by the distance to the old trace once both heroes stand, so
  that the rest of the old keys plays the same. The boss part 1-e starts when the hero stands on the ground in the boss point.
- From a failure, a beam over holds of 8 steps scored by the progress along the old trace (its positions, its hit points) is
  followed by a splice of the old keys at the best matching old step, again and again, each tried on a copy of the kept run
  (`RouteSearch.Run.fork`): the old keys go on while the hero stays within 0.5 to 0.75 m of the old trace, with a wait, a skip or a
  longer hold at each divergence.
- A swing keeps its own phase from its creation: splice waits into the old route at the swings, or board and leave them at their
  phase (3-2, 3-3, 5-e). A duelist or a big spider is beaten by a beam scored by its hit points before the route goes on.
- Try first the edits that keep the number of steps: a hold replaced shortly before the first hurt that the old trace does not have,
  until the hero is back on the old trace within 0.3 m for some steps. The rest of the old keys then plays as recorded (1-3, 6-1 and
  the airship). A swing missed is pumped again by kneeling while it goes down, then left at the angle and the way of the old trace.
- Before a new route, check that the behaviour that broke the old one is the one of the original.

What some stages need: 2-1, the dropping climbers of x 73 to 80 stay on the floor over the hero, so he walks under them. 3-2, wait on
the floor of x 241 for the swinging platform of x 237.5, ride it to the floor of 43, beat the duelist of x 267; near the end, beat the
duelist of x 424 so that its barrier lowers. 3-3, jump onto the carried block at the start; the pillars of x 269 to 292 need holds
of 12 steps (a hold of 4 cuts the jump short), then the breakable floors of x 367, the carried blocks of x 381 to 416 and the last
duelist; in the shaft of x 553 to 560 walk right 20 steps and wait for the ball launcher of x 553. 4-1, enter by the burning-stone
shaft, since the cell 865, 30 keeps its floor. 1-3, kneel on the platform of x 64 at step 304, so that a jumping shooter jumps in view
(`sfx14`); cross the alien with a tongue of x 376 from its tongue (x 381.2). 5-e, the swings of x 210 to 217 are boarded at their own
phase; the fight is searched by `RouteSearch` scored by the hit points of the helmsman: 21 hits of sword 1, each at the end of 98
steps without hits. 7-1, board the turning platform of 21, 69 at about step 1620. 7-2, refuse a hit on the flyer before its scream (`sfx64`) and
on the demon before its first homing shot (`sfx70`), else these sounds are never heard; beam 24, look 24, the 18 options.

The steps where the hero is hurt, in the routes repaired before the window of the logic (the routes repaired for it, 2026-12-24, are hurt
more often; their provenance says so):

| Playtest | Hurt at steps | Playtest | Hurt at steps |
|---|---|---|---|
| 1-2 | 4795, 5745, 7104 | 3-3 | 5508, 5837, 5995, 8292 |
| 1-3 | 974, 4541, 10230, 11164, 11437 | 5-e | 9640, 10596 |
| 2-1 | 928, 1226, 1361 | 6-1, 6-e | never |
| 2-2 | 232, 477, 984, 2539, 4260 | 7-1 | 1371, 1552, 2125 |
| 3-1 | 2242 | 8-1 | 1724, 1987, 3488, 4139, 4493 |
| 3-2 | 2131, 2320, 3259 | | |

The repair that worked best (a tool on `RouteSearch.Run.fork`, not committed) follows the trace of the old route
(the place, the hit points and the pose of each step, recorded before the change). It plays the old keys until the hero is lost or
more than 1 meter off the trace for 3 steps. From there it goes back 0 to 96 steps by 6 (then 400 by 20) and tries, on copies of
the run, 16 holds of 3 to 48 steps, or a wait of 2 to 128 steps; after each it takes the step of the trace nearest by place, speed,
pose and air, and plays the old keys from it. The score is the step of the trace reached, less 60 for a heart lost and 8 for a hit
point more on a duelist or a big spider than in the trace; the best node of a queue goes first. A route takes 1 to 30 repairs, one
to ten minutes. In the flight of 6-1 the screen scrolls by itself, so the old keys go on at the same step instead of the nearest one.
6-e: its first 300 steps are the approach repaired this way; the fight is the route above. 8-1: a
stroke at the ledge of step 1557 keeps `becameStrokeEdge`, which the repaired route did not meet.

A playtest plays alike in the base and the wide views, which share the window of the logic of 426 x 240, but in the forced
scrolling (5-1, 5-e, 6-1, 6-e), which holds the hero by the edges of the view drawn (docs/game.md, "Playtests and the size of the
view"): search at the size `StagePlaytestTest` plays, 320 x 240. The view of the original mode plays otherwise, as before the
window; `PlaytestViewsTest` checks it against the hashes of the traces measured with the code before the window (commit
0102680): after a playtest changes, measure its hash again with that code and write it in the test. The hashes of the hard routes,
whose levels that code cannot start, were measured with the code that recorded them. Those of 1-3, 3-2, 3-3, 5-1, 5-e, 1-3 hard and
3-3 hard are measured with the code where the boxes of the actors take the offsets of their frames and the shots of the ride end on
its ground, two rules of the original that hold in its mode too. Those of 1-2, 5-e, 7-1, 1-2 hard and 7-1 hard are measured again
with the code where a shot also ends in a wall or a ceiling (the ground byte of the cell is not 0), another one.

1-2, 1-2 hard, 5-e and the airship of the beginner were repaired for that rule, the boxes of the area guard and the stone of the
catapult (2026-12-28) by the same way, a tool not committed: the trace also keeps the hit points of the enemies within 14 m that
have two or more, the step where the old keys go on is the nearest by place, pose and these hit points (up to 1200 steps back, so a
duel lasts as long as it needs), and a route more than 10 of them late for 100 steps is repaired. A hurt costs 60 steps, or 250 to
900 where the hard story needs its hearts (5-e).

The playtests repaired for the window of the logic (2026-12-24) followed the trace of their old play at 320 x 240, recorded with
the code before the window (the place, the feet and the hit points of each step), with a tool not committed, on
`RouteSearch.Run.fork`: it plays the old keys until the hero is lost, hurt where the trace is not (twice, then the hurt is
accepted), or more than 1 meter off the trace for 3 steps; then, from copies of the run kept every 6 steps for the last 100 steps
and every 24 steps for 420, it tries 14 key sets for 3 to 48 steps and waits of 2 to 128, takes the nearest step of the trace and
plays the old keys from it for 240 steps; the score is the step of the trace reached, less 60 for each hit point lost against it.
A route took 5 to 30 repairs and one to ten minutes; with the forced scrolling the old keys go on at the same step.

Where that tool stops (a swing or a fire arc in another phase, a duelist or a big spider, a stone to push again), the second round
of the same day started it again from a prefix past the place, found by a beam over holds of 12 steps toward points of the old
trace every 15 to 40 steps (radius 1.2 m, no hurt allowed, a look ahead of 24 to 60 steps; the longer look ahead for the swings
of 3-2), or by the old keys of the place spliced at a step where the hero stands where the old one stood. The fights: the duelist
of 3-3 and the big spider of 2-1 by a beam scored by their hit points (a kill goal left of the spider, which attacks only then);
boss 4 of 4-1 by the old keys up to the big potion of the arena, then beams of holds of 8 steps with the up stroke (`RJA`, the
stroke the old fight hits with) scored by its hit points. 6-1 was searched again whole: the objects tied to the screen follow the
window, so its old flight was hurt everywhere; a beam of holds of 12 steps over the moves without jump nor stroke, a look ahead
of 48 steps in which a hurt counts, toward the boss point, flies it in 40 minutes without a hurt. The swings of 5-e were pumped again by a rule (kneel while the platform
swings away from its middle), and its helmsman beaten by a rule played step by step (stand under the guard, strike while it is
low, spin at a diving flyer nearer than 4 m).

### The hard routes

The playtests of the hard levels, `playtests/stage-<stage>-hard.json`, played by `scene.HardPlaytestTest` at 320 x 240 with the three
hearts of the hard difficulty and no restart. Their `level` is the hard level (`.../1-1/hard/level.json`) or the differences
(`.../1-2/hard.json`): `StageStart.ofLevel` finds the stage file and the version of the levels from it, for the play scene and the editor hook
alike. The potions are taken where they lie on the way; the sword is left, since the chain of the story counts on the strength of a new game.

| Playtest | Steps | Ends by | Hits taken |
|---|---|---|---|
| `stage-1-1-hard.json` | 5,753 | its exit | 1 |
| `stage-2-1-hard.json` | 2,651 | its exit | 3 |
| `stage-2-2-hard.json` | 4,179 | its exit | 4 |
| `stage-3-1-hard.json` | 10,120 | its exit | 4 |
| `stage-3-2-hard.json` | 7,374 | its exit | 2 |
| `stage-1-2-hard.json` | 9,376 | its exit | 3 |
| `stage-1-3-hard.json` | 12,283 | the switch to its boss part | 3 |
| `stage-3-3-hard.json` | 9,701 | its exit | 4 |
| `stage-4-1-hard.json` | 13,866 | the victory over boss 4, fought in place, without the secret exit | 3 |
| `stage-7-1-hard.json` | 4,120 | its exit to 7-2, ahead of the rising water | 5 |
| `stage-8-1-hard.json` | 5,328 | the amulet and the pose of its end | 4 |
| `stage-7-2-hard.json` | 17,951 | the victory over the demon and the end of the story | 2 |

The other stages have no hard level, and their normal routes hold with three hearts, but in 7-2: hurt three times there, the
normal route would lose a life, so 7-2 has a hard route in the same level (the normal route to step 15990, then the fight against the demon
searched again).

1-3, 3-2 and 3-3 were repaired since the boxes of the platforms (21) and of the duelists (41) take the offsets of their frames: a few
holds replaced, the same steps, hits and expectations.

They were found with tools not committed, on `RouteSearch.Run.fork`: a hard map is the normal one with changes, extended to the
right (2-1 is moved 20 rows up), so the search is guided by the trace of the normal route, then by points placed by hand on the
part that the normal level does not have. An archive keeps the cells reached (place, pose, hit points, damage dealt to the enemies near), copies of
the run play from them random holds or the keys of the normal route at the nearest step of its trace, and the search passes a
milestone every 15 steps of the guide on the ground; stuck, it goes back some milestones. A route takes one to five minutes. By hand:

- 1-3, the trunk at x 58: the moving platform that carries the hero up comes back every 719 steps from its creation. A beam that only
  keeps the hero unhurt waits for it beside the trunk, under the shots of the hard level.
- 7-1, the swing of 23, 44: pumped by a rule (kneel toward its middle, stand away from it) until it throws the hero through the floor.
- 4-1, boss 4, and 7-2, the demon: a beam over holds of 8 steps scored by the hit points of the hero and of the boss; the last
  hit of 4-1 by an up stroke placed by hand.

### The beginner routes

The playtests of the beginner levels ([remake/beginner.md](remake/beginner.md)), played by `scene.BeginnerPlaytestTest` at 320 x 240 with the
strokes and the hearts of the normal difficulty, harder than what beginner gives. 6-e and 7-2 have the routes of the original.

| Playtest | Steps | Ends by | Hits taken |
|---|---|---|---|
| `stage-swamp.json` | 8,740 | the switch to the boss | 0 |
| `stage-swamp-boss.json` | 2,277 | the victory | 0, the keys of `stage-1-e.json`: the arena is the same, 229 tiles to the left |
| `stage-spider-cave.json` | 2,843 | the exit to the swamp | 3 |
| `stage-ancient-town.json` | 8,063 | the exit to the lava | 4 |
| `stage-lava.json` | 12,799 | the victory | 6 |
| `stage-secret.json` | 4,678 | the amulet | 1 |
| `stage-airship.json` | 821 | the switch to the ship | 2 |
| `stage-airship-boss.json` | 9,176 | the victory | 2 |
| `stage-dragonfly.json` | 8,625 | the switch to the metal dragon | 1 |
| `stage-tower.json` | 4,028 | the exit to 7-2 | 2 |
| `stage-u-1-small.json` | 3,043 | the exit | 0 |
| `stage-u-2-small.json` | 1,509 | the exit | 1 |
| `stage-u-e-small.json` | 1,075 | the victory | 0, the keys of `stage-u-e.json` |

They were found with tools not committed, on `RouteSearch.Run.fork`. The way: an archive of the cells reached (place, in the air or not,
hit points, damage dealt), from which copies of the run play random holds; the
search goes from checkpoint to checkpoint, a few seconds to a minute each. The fights: a beam over holds of 12 steps that goes forward in
time, scored by the hearts, the damage and the distance to the enemy. The swing at the stern of the ship is pumped by kneeling while it
goes toward its middle. The ways back to the swamp and to the lava, from their entry `amulet`, were searched the same way to
the rest of the stage; they have no playtest.

## Can this place be reached

The package `reach` of the main code of `game` answers it with the real hero (requirements E4 and E7), headless, for the checks of
the editor ([editor.md](editor.md), "The check of the routes") and the random levels. `Reach` takes the resources, a `StageStart` and the size of the view:

| Call | Gives |
|---|---|
| `search(from, goal, budget)` | `Answer`: `found`, the `Route`, its `Arrival`, the way `left` (meters, an estimate over the cells), the plays tried. Without a route, the route to the nearest place reached |
| `replay(from, route)` | `Arrival`: the place, the steps played, `rest` (stands at rest, looking to the right), `lost` (a life), `hurts` (hit points), the exit taken |

- `from`: a `Place` (middle and feet, meters, y upwards) where the hero stands at rest, or `null` for where the stage puts him.
- `Goal.stand(place, tolerance)` ends at rest there, looking to the right, so that `Route.then` appends another route; the tolerance 0
  is exactly there. `Goal.checkpoint` and `Goal.exit` end at the touch.
- `Budget`: the most steps of a route, plays tried and hit points lost. It counts no time: the same call gives the same answer.
- `Route`: holds of actions by steps of 1/50 s, read and written as the `steps` and `input` of a playtest.
- A level built in memory is a provider placed before the others in the resources (`reach.GroundStage` of the tests).

A route found is a proof. "No route found within the budget" is none. The search keeps the states met (place, speed, pose, hit points
of the actors around), takes the nearest to the goal first by the way over the cells, and holds each of 11 options for 48 steps from
it, a state kept every 6 steps. The end at rest measures there what short holds left and right move, then chooses their sum. It walks,
jumps, climbs and strikes, but it is no fencer: two of the four places of 2-1 are not found, a duelist bars the way. It is not
made for a boss, the ride or the flight. Each try creates a play and replays its route: a new play costs no more than a copy of a run.

Measured on 4 cores (JDK 21, 2026-12-22, `editor.ReachCheck`, a search for each checkpoint and the exit):

| Stage | Check | New play | Copy of a run (`RouteSearch`) | Replayed step |
|---|---|---|---|---|
| `dusk` | 2 of 2, 2.1 s | 4.3 ms | 4.4 ms | 0.002 ms |
| `training` | 5 of 5, 12.4 s | 5.0 ms | 5.7 ms | 0.005 ms |
| `meet-1`, `meet-2` | 2 of 2 each, 9.4 s and 7.7 s (machine shared with other builds) | | | |
| 1-1 | 8 of 8, 33.7 s | 7.0 ms | 6.6 ms | 0.012 ms |

New play and copy: median of 100 and 60, one thread, once warm. Replayed step: the playtest of the stage, median of 100.
`PlaytestSearch` and `RouteSearch` stay apart: their routes depend on their own segments, scores and look ahead.

### The random levels

The levels of the random mode ([remake/random-levels.md](remake/random-levels.md)) are proven with it: a route for each block, found once, then the
routes of a level joined and replayed by the real hero. The seeds 0 to 999 are all ended, no life nor hit point lost. One thread of a
machine of 4 cores that other work used too (JDK 21, 2026-12-22, load 6.4 at the start); each seed is in
[random-levels-seeds.tsv](random-levels-seeds.tsv):

| 1,000 seeds | Median | Longest | Total |
|---|---|---|---|
| Build of the level | 1.5 ms | 56.5 ms (the first) | 1.8 s |
| Replay, a new play included | 23.0 ms | 681.2 ms (the first) | 26.4 s |
| Both | 24.6 ms | 737.6 ms (the first) | 28.2 s |
| Steps of the route | 3,071 | 4,118 | 3,089,772 |

The search of the 27 routes and of the one to the exit takes 14 s. The build of the game replays 50 of the seeds (`random.RandomLevelsTest`): the
thousand took 60 to 70 s there, measured for coverage on a loaded machine. After a change of the blocks, from the root, after
`mvn -DskipTests package`, with `<cp>` = `game/target/test-classes:game/target/classes:editor/target/lionheart-remake-editor.jar`:

```
java -cp <cp> com.b3dgs.lionheart.random.BlockRoutes game/src/test/resources/routes [blocks]
java -cp <cp> com.b3dgs.lionheart.random.SeedRun docs/random-levels-seeds.tsv
```

## What a playtest expects

A playtest checks what happens on the way, not only how far it goes. The editor hook (`PlayScenePlaytest`) and
`StagePlaytestTest` (which replays the script without the editor) read the same probes:

| Probe | Kind | Meaning |
|---|---|---|
| `steps`, `time`, `x`, `feet`, `hitPoints`, `restarts`, `pose` | number or text | where the hero is and how he is |
| `sfxN` (N = 0 to 72) | event | the effect N of the audio table asked in the step (the events the sound service reads): 0 pickup, 1 hurt, 2 landing, 6 sword stroke, 7 hit, 12 explosion, 13 death or water, 15 platform warning |
| `becameX` (`becameJump`, `becameStrokeForward`, `becameTotter`...) | event | the hero changes to the pose X, an animation of `hero/hero.json` or `hero/hero-hang.json` (camel case of its name) in the step |
| `pickups` | number | crystals and pickups taken since the start |
| `carried` | bool | the hero stands on a walkable actor |

Rule: each stage's playtest expects the effects, poses and contacts its route meets, as `{"probe": "sfx6", "equals": true,
"by": <last step>}`, without recording the route again. An expectation of something the route never meets fails the playtest
(`EditorTest.testPlaytestFailsWhenEffectNotPlayed`). The route of 1_1 meets landing, stroke, hit, explosion, the warning of a
platform, a stroke in the air, downward and on the rope, the swing and the catch of the rope (`becameHang`), slide and carried by a
platform; it is never hurt, never takes a pickup (`sfx0`, `pickups`) and never drowns (`sfx13`). The route of `stage-1-1-pickups.json` expects 6 pickups or more, the
effects of a crystal (`sfx0`) and of the potions (`sfx4` small, `sfx3` big), landing, stroke, hit, explosion, the warning of a
platform, a stroke forward and in the air, hang, swing, slide and carried by a platform; it is never hurt (`sfx1`). Its
route climbs a ledge and wobbles at an edge once (no expectation forbids them).

4_1: types 48 (11 fountains), 55 (70 burning stones), 56 (26 fire arcs), 59 (6 floating stones), 58 (the boss, record x 860);
water (lava) line 46; the boss part starts in place at the first point 5555 (x 866 to 892, bottom 19) or when the boss is created, hero line 17;
its secret exit (-8888, without the amulet) leads to 8_1. 8_1: at least 7 chargers (61), the amulet at (287, 45), then back to 4_1.

The water of 7_1 rises: from `mapH x 16 - 48` at speed 50 (`waterClimbSpeed x 536 / 65536`, 0.409 pixel per step) at each start and restart, changed by the 36 markers 62 of its map (`actor.stream.StreamMarker`: a new speed, or a jump of the water when the hero passes above). `actor.WaterLine` holds the line of the step for the heroes, the actors and the view. 7_1 also has 7 stone heads (63), 3 leapers (64) and 4 generators.

7_2 holds actors 0 to 17 of `7_e`, the boss (enemy 0 at 216, 368) and four posts (enemy 12, x 96, 176, 256, 336, y 441). It has no cage; each death restarts the whole fight: statue tiles written again in the map (cells 12 to 15, 17 to 21), lava line back at the bottom of the map, every record back.

## The whole story

Two tests go through the story by the real scenes (launcher menu, introduction, play, continue, extro, and the main menu of the original game), with the loop, the
sounds and the saves of a start, no window (`scene.StoryWalk` drives them). They run with the others; alone:
`mvn -pl game test -Dtest='WholeStory*Test'` (less than a minute).

- `scene.WholeStoryTest` walks it in the four difficulties, beginner by its own chain, without playing the stages: the hero is put in the exit of the level played, or
  before the boss, which is struck until it is beaten. It checks at each stage the order of the original, the loading picture or none, the
  tiles and the objects of the level of the difficulty, the stock given by the stage before, the save written at the end, the pose and the
  protection of a victory, then the ending without the amulet. The normal difficulty is walked a second time by the secret exit of 4-1, 8-1
  and its amulet, the return to 4-1, to the ending with the amulet, a game started from the save alone at three places; beginner by its
  two secret ways, the spider cave and the amulet. Other tests
  there: the way from the launcher menu, a game over answered YES then NO, "Start game" that forgets the save, "Continue" that resumes it.
- `scene.WholeStoryRoutesTest` plays it in the normal and in the hard difficulty with the recorded routes of the 13 stages and the 3 boss
  parts, one after the other, the stock carried, the boss way in 4-1; the route of 8-1 is played apart, from the secret exit to the return
  with the amulet. Hard plays the hard routes where they exist, else the normal ones, with three hearts.

A route starts at the first step the game plays, 3 steps after the load, under the black steps. A route of a boss part (1-e, 5-e, 6-e) was
recorded from the boss point loaded alone: in the play that reaches it the hero is elsewhere at the switch and the route loses him, so the test starts the game again from its save at the boss point
(in 6-1 the save is one checkpoint before, a fault the test names). A route changed must still end its stage in this chain.

## Not done

- The objects are in `placement.json`, not in `level.json`: the engine refuses an object of a registry id that the editor does not know. The plan of their
  move into the layer `objects`, not done, is in [game.md](game.md), "Objects of a level".

## Floors and slopes kept as marks

For the owner: each cell of the table keeps the floor of the original as marks of the cell ("Collision, in the form of the engine"),
so "appears" and "disappears" tell what the usual collision of its tile would have done there. Position `x`, `y` in cells from the bottom left of the level file; one row of the table is a run of cells of one row.
Maps `1_1h` and so on are the hard maps that differ from the normal one.

<!-- table written by convert.level.Replacements: do not edit below -->

Cells that keep the floor of the original as a mark, since the usual collision of their tile would make their floor or slope appear, disappear or change (what is written below): 607. Cells whose walls or ceiling change to those of their tile, not listed: 1855.

| Map | x | y | Cells | What |
|---|---|---|---|---|
| 1_1 | 160 | 0 | 1 | slope appears |
| 1_1 | 214 | 0 | 2 | slope appears |
| 1_1 | 216 | 1 | 1 | slope disappears |
| 1_1 | 268 | 3 | 1 | slope disappears |
| 1_1 | 224 | 4 | 1 | floor appears |
| 1_1 | 22 | 5 | 2 | floor appears |
| 1_1 | 81 | 5 | 1 | floor disappears |
| 1_1 | 93 | 5 | 1 | floor disappears |
| 1_1 | 224 | 5 | 1 | slope disappears |
| 1_1 | 80 | 6 | 1 | slope appears |
| 1_1 | 262 | 6 | 1 | slope disappears |
| 1_1 | 210 | 7 | 2 | slope appears |
| 1_1 | 260 | 7 | 1 | slope disappears |
| 1_1 | 230 | 8 | 1 | slope disappears |
| 1_1 | 232 | 8 | 1 | floor appears |
| 1_1 | 315 | 9 | 1 | floor appears |
| 1_1 | 254 | 10 | 1 | slope disappears |
| 1_1 | 168 | 14 | 1 | slope changes |
| 1_1 | 192 | 14 | 1 | slope changes |
| 1_1 | 326 | 29 | 2 | floor appears |
| 1_1h | 160 | 0 | 1 | slope appears |
| 1_1h | 214 | 0 | 2 | slope appears |
| 1_1h | 216 | 1 | 1 | slope disappears |
| 1_1h | 268 | 3 | 1 | slope disappears |
| 1_1h | 224 | 4 | 1 | floor appears |
| 1_1h | 451 | 4 | 1 | slope appears |
| 1_1h | 22 | 5 | 2 | floor appears |
| 1_1h | 81 | 5 | 1 | floor disappears |
| 1_1h | 93 | 5 | 1 | floor disappears |
| 1_1h | 224 | 5 | 1 | slope disappears |
| 1_1h | 80 | 6 | 1 | slope appears |
| 1_1h | 262 | 6 | 1 | slope disappears |
| 1_1h | 210 | 7 | 2 | slope appears |
| 1_1h | 260 | 7 | 1 | slope disappears |
| 1_1h | 230 | 8 | 1 | slope disappears |
| 1_1h | 232 | 8 | 1 | floor appears |
| 1_1h | 402 | 8 | 1 | slope appears |
| 1_1h | 254 | 10 | 1 | slope disappears |
| 1_1h | 315 | 10 | 1 | floor appears |
| 1_1h | 168 | 14 | 1 | slope changes |
| 1_1h | 192 | 14 | 1 | slope changes |
| 1_1h | 319 | 24 | 2 | slope appears |
| 1_1h | 340 | 24 | 2 | slope appears |
| 2_1 | 73 | 14 | 8 | floor disappears |
| 2_1 | 62 | 17 | 3 | floor disappears |
| 2_1 | 43 | 20 | 5 | floor disappears |
| 2_1h | 73 | 34 | 8 | floor disappears |
| 2_1h | 62 | 37 | 3 | floor disappears |
| 2_1h | 41 | 40 | 8 | floor disappears |
| 1_2 | 331 | 2 | 2 | floor appears |
| 1_2 | 389 | 8 | 1 | floor appears |
| 1_2 | 417 | 8 | 1 | floor appears |
| 1_2 | 359 | 43 | 2 | floor appears |
| 1_2 | 414 | 43 | 2 | floor appears |
| 1_2 | 64 | 50 | 2 | floor appears |
| 1_2 | 27 | 51 | 1 | slope changes |
| 1_2 | 18 | 56 | 1 | floor disappears |
| 1_2 | 424 | 61 | 6 | floor appears |
| 1_2 | 157 | 71 | 14 | floor disappears |
| 1_2 | 147 | 72 | 9 | floor disappears |
| 1_2 | 357 | 78 | 2 | slope appears |
| 1_2 | 359 | 79 | 2 | slope appears |
| 1_2h | 331 | 2 | 2 | floor appears |
| 1_2h | 389 | 8 | 1 | floor appears |
| 1_2h | 417 | 8 | 1 | floor appears |
| 1_2h | 359 | 43 | 2 | floor appears |
| 1_2h | 414 | 43 | 2 | floor appears |
| 1_2h | 64 | 50 | 2 | floor appears |
| 1_2h | 27 | 51 | 1 | slope changes |
| 1_2h | 18 | 56 | 1 | floor disappears |
| 1_2h | 424 | 61 | 6 | floor appears |
| 1_2h | 157 | 71 | 14 | floor disappears |
| 1_2h | 147 | 72 | 9 | floor disappears |
| 1_2h | 357 | 78 | 2 | slope appears |
| 1_2h | 359 | 79 | 2 | slope appears |
| 2_2 | 199 | 13 | 2 | floor appears |
| 2_2 | 195 | 16 | 2 | floor appears |
| 2_2 | 195 | 21 | 3 | floor appears |
| 2_2 | 195 | 23 | 1 | floor appears |
| 2_2 | 156 | 34 | 2 | floor appears |
| 2_2 | 8 | 40 | 1 | floor appears |
| 2_2 | 72 | 41 | 2 | floor appears |
| 2_2 | 104 | 42 | 2 | floor appears |
| 2_2 | 197 | 44 | 2 | floor appears |
| 2_2 | 100 | 45 | 2 | floor appears |
| 2_2 | 99 | 50 | 2 | floor appears |
| 2_2 | 74 | 55 | 5 | floor disappears |
| 2_2 | 80 | 55 | 5 | floor disappears |
| 2_2 | 100 | 55 | 2 | floor appears |
| 2_2 | 99 | 57 | 1 | floor appears |
| 2_2 | 156 | 57 | 7 | floor disappears |
| 2_2 | 123 | 66 | 7 | floor disappears |
| 2_2 | 41 | 67 | 4 | floor disappears |
| 2_2 | 109 | 68 | 2 | floor disappears |
| 2_2h | 199 | 13 | 2 | floor appears |
| 2_2h | 243 | 15 | 1 | floor appears |
| 2_2h | 195 | 16 | 2 | floor appears |
| 2_2h | 239 | 18 | 2 | floor appears |
| 2_2h | 195 | 21 | 3 | floor appears |
| 2_2h | 195 | 23 | 1 | floor appears |
| 2_2h | 239 | 23 | 3 | floor appears |
| 2_2h | 239 | 25 | 1 | floor appears |
| 2_2h | 156 | 34 | 2 | floor appears |
| 2_2h | 8 | 40 | 1 | floor appears |
| 2_2h | 72 | 41 | 2 | floor appears |
| 2_2h | 104 | 42 | 2 | floor appears |
| 2_2h | 197 | 44 | 3 | floor appears |
| 2_2h | 100 | 45 | 2 | floor appears |
| 2_2h | 99 | 50 | 2 | floor appears |
| 2_2h | 74 | 55 | 5 | floor disappears |
| 2_2h | 80 | 55 | 5 | floor disappears |
| 2_2h | 100 | 55 | 2 | floor appears |
| 2_2h | 99 | 57 | 1 | floor appears |
| 2_2h | 156 | 57 | 7 | floor disappears |
| 2_2h | 123 | 66 | 7 | floor disappears |
| 2_2h | 41 | 67 | 4 | floor disappears |
| 2_2h | 109 | 68 | 2 | floor disappears |
| 1_3 | 1 | 2 | 1 | floor appears |
| 1_3 | 53 | 3 | 2 | floor appears |
| 1_3 | 294 | 29 | 2 | floor appears |
| 1_3 | 314 | 29 | 2 | floor appears |
| 1_3 | 514 | 34 | 1 | slope changes |
| 1_3 | 533 | 34 | 1 | slope changes |
| 1_3 | 226 | 36 | 1 | floor appears |
| 1_3 | 210 | 38 | 1 | floor appears |
| 1_3 | 226 | 38 | 1 | floor appears |
| 1_3 | 251 | 38 | 1 | floor appears |
| 1_3 | 54 | 43 | 1 | floor disappears |
| 1_3 | 54 | 44 | 1 | floor disappears |
| 1_3 | 50 | 45 | 1 | floor disappears |
| 1_3 | 50 | 46 | 1 | floor disappears |
| 1_3 | 46 | 47 | 1 | floor disappears |
| 1_3 | 227 | 47 | 1 | floor disappears |
| 1_3 | 46 | 48 | 1 | floor disappears |
| 1_3 | 251 | 53 | 12 | floor disappears |
| 1_3 | 268 | 53 | 14 | floor disappears |
| 1_3 | 287 | 53 | 5 | floor disappears |
| 1_3h | 1 | 2 | 1 | floor appears |
| 1_3h | 53 | 3 | 2 | floor appears |
| 1_3h | 294 | 29 | 2 | floor appears |
| 1_3h | 514 | 34 | 1 | slope changes |
| 1_3h | 533 | 34 | 1 | slope changes |
| 1_3h | 226 | 36 | 1 | floor appears |
| 1_3h | 210 | 38 | 1 | floor appears |
| 1_3h | 226 | 38 | 1 | floor appears |
| 1_3h | 251 | 38 | 1 | floor appears |
| 1_3h | 54 | 43 | 1 | floor disappears |
| 1_3h | 54 | 44 | 1 | floor disappears |
| 1_3h | 50 | 45 | 1 | floor disappears |
| 1_3h | 50 | 46 | 1 | floor disappears |
| 1_3h | 46 | 47 | 1 | floor disappears |
| 1_3h | 227 | 47 | 1 | floor disappears |
| 1_3h | 46 | 48 | 1 | floor disappears |
| 1_3h | 251 | 53 | 12 | floor disappears |
| 1_3h | 268 | 53 | 14 | floor disappears |
| 1_3h | 287 | 53 | 5 | floor disappears |
| 3_1 | 77 | 43 | 1 | floor disappears |
| 3_1 | 31 | 63 | 1 | floor appears |
| 3_1 | 31 | 64 | 1 | floor appears |
| 3_1 | 31 | 65 | 1 | floor appears |
| 3_1 | 31 | 66 | 1 | floor appears |
| 3_1 | 33 | 73 | 1 | floor appears |
| 3_1 | 33 | 74 | 1 | floor appears |
| 3_1h | 77 | 43 | 1 | floor disappears |
| 3_1h | 31 | 63 | 1 | floor appears |
| 3_1h | 31 | 64 | 1 | floor appears |
| 3_1h | 31 | 65 | 1 | floor appears |
| 3_1h | 31 | 66 | 1 | floor appears |
| 3_1h | 33 | 73 | 1 | floor appears |
| 3_1h | 33 | 74 | 1 | floor appears |
| 3_2 | 378 | 10 | 1 | floor appears |
| 3_2 | 387 | 10 | 1 | floor appears |
| 3_2 | 396 | 10 | 1 | floor appears |
| 3_2 | 270 | 12 | 1 | floor appears |
| 3_2 | 270 | 13 | 1 | floor appears |
| 3_2 | 270 | 14 | 1 | floor appears |
| 3_2 | 270 | 15 | 1 | floor appears |
| 3_2h | 378 | 10 | 1 | floor appears |
| 3_2h | 387 | 10 | 1 | floor appears |
| 3_2h | 396 | 10 | 1 | floor appears |
| 3_2h | 270 | 12 | 1 | floor appears |
| 3_2h | 270 | 13 | 1 | floor appears |
| 3_2h | 270 | 14 | 1 | floor appears |
| 3_2h | 270 | 15 | 1 | floor appears |
| 3_3 | 480 | 4 | 1 | floor appears |
| 3_3 | 540 | 4 | 1 | floor appears |
| 3_3 | 478 | 6 | 1 | floor appears |
| 3_3 | 476 | 8 | 2 | floor appears |
| 3_3 | 547 | 9 | 1 | floor appears |
| 3_3 | 439 | 24 | 1 | floor appears |
| 3_3 | 437 | 25 | 1 | floor appears |
| 3_3 | 435 | 26 | 1 | floor appears |
| 3_3 | 434 | 27 | 1 | floor appears |
| 3_3 | 99 | 29 | 1 | floor appears |
| 3_3 | 99 | 30 | 1 | floor appears |
| 3_3 | 228 | 30 | 1 | floor appears |
| 3_3 | 99 | 31 | 1 | floor appears |
| 3_3 | 228 | 31 | 1 | floor appears |
| 3_3 | 99 | 32 | 1 | floor appears |
| 3_3 | 228 | 32 | 1 | floor appears |
| 3_3 | 228 | 33 | 1 | floor appears |
| 3_3 | 19 | 38 | 1 | floor disappears |
| 3_3 | 592 | 38 | 2 | slope disappears |
| 3_3 | 227 | 40 | 1 | floor appears |
| 3_3 | 227 | 41 | 1 | floor appears |
| 3_3 | 140 | 42 | 1 | floor appears |
| 3_3 | 140 | 43 | 1 | floor appears |
| 3_3 | 227 | 43 | 1 | floor appears |
| 3_3 | 140 | 44 | 1 | floor appears |
| 3_3 | 140 | 45 | 1 | floor appears |
| 3_3 | 60 | 63 | 1 | floor appears |
| 3_3 | 60 | 64 | 1 | floor appears |
| 3_3 | 60 | 65 | 1 | floor appears |
| 3_3 | 60 | 66 | 1 | floor appears |
| 3_3h | 480 | 4 | 1 | floor appears |
| 3_3h | 540 | 4 | 1 | floor appears |
| 3_3h | 478 | 6 | 1 | floor appears |
| 3_3h | 476 | 8 | 2 | floor appears |
| 3_3h | 547 | 9 | 1 | floor appears |
| 3_3h | 439 | 24 | 1 | floor appears |
| 3_3h | 437 | 25 | 1 | floor appears |
| 3_3h | 435 | 26 | 1 | floor appears |
| 3_3h | 434 | 27 | 1 | floor appears |
| 3_3h | 99 | 29 | 1 | floor appears |
| 3_3h | 99 | 30 | 1 | floor appears |
| 3_3h | 228 | 30 | 1 | floor appears |
| 3_3h | 99 | 31 | 1 | floor appears |
| 3_3h | 228 | 31 | 1 | floor appears |
| 3_3h | 99 | 32 | 1 | floor appears |
| 3_3h | 228 | 32 | 1 | floor appears |
| 3_3h | 228 | 33 | 1 | floor appears |
| 3_3h | 19 | 38 | 1 | floor disappears |
| 3_3h | 592 | 38 | 2 | slope disappears |
| 3_3h | 227 | 40 | 1 | floor appears |
| 3_3h | 227 | 41 | 1 | floor appears |
| 3_3h | 140 | 42 | 1 | floor appears |
| 3_3h | 140 | 43 | 1 | floor appears |
| 3_3h | 227 | 43 | 1 | floor appears |
| 3_3h | 140 | 44 | 1 | floor appears |
| 3_3h | 140 | 45 | 1 | floor appears |
| 3_3h | 60 | 63 | 1 | floor appears |
| 3_3h | 60 | 64 | 1 | floor appears |
| 3_3h | 60 | 65 | 1 | floor appears |
| 3_3h | 60 | 66 | 1 | floor appears |
| 4_1 | 387 | 2 | 1 | floor disappears |
| 4_1 | 749 | 5 | 1 | slope appears |
| 4_1 | 741 | 13 | 1 | floor disappears |
| 4_1 | 601 | 15 | 1 | slope changes |
| 4_1 | 594 | 17 | 1 | slope changes |
| 4_1 | 587 | 19 | 1 | slope changes |
| 4_1 | 580 | 21 | 1 | slope changes |
| 4_1 | 865 | 30 | 1 | floor disappears |
| 4_1h | 387 | 2 | 1 | floor disappears |
| 4_1h | 749 | 5 | 1 | slope appears |
| 4_1h | 741 | 13 | 1 | floor disappears |
| 4_1h | 601 | 15 | 1 | slope changes |
| 4_1h | 594 | 17 | 1 | slope changes |
| 4_1h | 587 | 19 | 1 | slope changes |
| 4_1h | 580 | 21 | 1 | slope changes |
| 4_1h | 865 | 30 | 1 | floor disappears |
| 5_e | 159 | 17 | 9 | floor appears |
| 5_e | 170 | 17 | 7 | floor appears |
| 5_e | 179 | 17 | 6 | floor appears |
| 5_e | 167 | 27 | 10 | floor appears |
| 5_e | 128 | 31 | 7 | floor appears |
| 5_e | 95 | 34 | 5 | floor appears |
| 5_e | 118 | 35 | 2 | slope appears |
| 5_e | 116 | 36 | 2 | slope appears |
| 5_e | 114 | 37 | 2 | slope appears |
| 5_e | 112 | 38 | 2 | slope appears |
| 5_e | 116 | 48 | 1 | floor appears |
| 5_e | 128 | 49 | 2 | floor appears |
| 5_e | 133 | 49 | 2 | floor appears |
| 5_e | 186 | 49 | 5 | floor appears |
| 5_e | 104 | 51 | 1 | floor appears |
| 5_e | 132 | 51 | 2 | floor appears |
| 5_e | 171 | 69 | 5 | floor appears |
| 8_1 | 41 | 32 | 10 | floor appears |
| 8_1 | 45 | 43 | 6 | floor appears |
| 8_1 | 9 | 54 | 1 | floor disappears |
| 8_1 | 9 | 64 | 1 | floor disappears |
| 8_1h | 41 | 32 | 10 | floor appears |
| 8_1h | 45 | 43 | 6 | floor appears |
| 8_1h | 9 | 54 | 1 | floor disappears |
| 8_1h | 9 | 64 | 1 | floor disappears |
