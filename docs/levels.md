# Levels

The stages of `original/levels` as the files of the game, written by the converter `level` (`convert/`, batch G02). A converted file is
never edited: change the converter, or write an override beside it ([0008](decisions/0008-converted-files.md)).

## Names and files

`<world>` is `world-<n>` (the number of the world in the original), `<stage>` the name of the original with a hyphen: `1-1`, `2-1`, `1-e`.
The boss sets and the airship (`1_e`, `5_e`, `6_e`) are stages of their own, after the stage they belong to. 7_2 is `original/levels/7_e`.

| File under `worlds/<world>/` | Holds |
|---|---|
| `world.json` | `lionheart.world`: title key `world.<n>`, the stages in the order of the script |
| `tilesets/<tileset>.json`, `.png` | `lionengine.tileset`: the tile picture (20 columns, tile number = index) and the usual collision of each tile |
| `levels/<stage>/stage.json` | `lionheart.stage`: theme `worlds/<world>/theme/<stage>.json` (one per stage, written by G03), the level, the difficulties `normal` and `hard` |
| `levels/<stage>/level.json` | `lionengine.level`: layer `ground` (tiles, marks), layer `objects` (entries, checkpoints, exits) |
| `levels/<stage>/placement.json` | `lionheart.placement`: the limits of the camera and every object of the record file with its parameters |
| `levels/<stage>/hard.json` | the differences of the hard level, see below. No file when the hard level is the normal one |
| `levels/<stage>/hard/level.json`, `placement.json` | the hard level of 1-1, 2-1, 2-2, 3-1, 3-2, whose map has another size (a level of its own) |

Tilesets: `1-1` (stages 1_1, 1_2, 1_3), `1-e`, `2-1` (2_1, 2_2), `3-1` (3_1 to 3_3), `4-1`, `5-1`, `5-e`, `6-1`, `6-e`, `7-1`, `7-2`, `8-1`.
The theme, the sprites and the pictures of a world go in the same `worlds/world-<n>/` (G03).

## Units and places

Meters from the bottom left of the map, y up, through `core.Scale`. A cell of the level is one meter; `ground` rows are from the bottom.

| Place | Source (`entities.tsv`, type 12, the revive point) | Level file |
|---|---|---|
| Start | first parameter 9999. Without one, the screen 0, 0: the hero 144 pixels right, 152 down | entry `start`, at the pixel `x - 6, y + 2` of the record |
| Checkpoint | first parameter 0 or more, 5555, 7777 | checkpoint `checkpoint-<record>`, the area of the record, `order` of the first touch of the playtest, else by x then y ("Order of the checkpoints"), restart as the start |
| Exit | first parameter `-n` (stage `n` of the script), `-8888` the secret exit | exit `exit-<record>` to the stage the story gives (`stories/lionheart/story.json`: the `next` link, else the only non-secret link; the `secret` link for `-8888`), entry `start` (`amulet` for a `return` link), fade; no fitting link fails the conversion |
| Return from the secret stage | the record -8888 of 4_1 | entry `amulet` |
| Water | -9999, -9998 | none: in the placement file, with the parameters |

The special parameters 5555 and 7777 (start of a boss part) stay in the placement file with the others: a checkpoint of the level file holds only the place.
The limits of the camera are `camera` of the placement file: area `x, y, width, height`. 1_e starts at 571 (9136 pixels, game-loop.md). The ride (5_1) keeps its 20 rows; the shift to 103 rows is a rule of the stage.
Border of the level: the first and last column of the original are walls that keep the hero in the map. The converter writes no cell for them; the game puts the walls at the sides of the level.

### Order of the checkpoints

The `order` of the checkpoints of a stage is the order in which its playtest first touches them (docs/game.md, "Order of the
checkpoints"); the restart is the farthest checkpoint reached by that order. The converter (`convert.level.CheckpointOrder`) reads
the order file `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/<stage>.json`
(`"format": "lionheart.checkpoint-order"`, `"records"`: the record numbers in first-touch order); the checkpoints not listed follow
by x, then y, then record, and a stage without a file is ordered by x, then y. The list applies to a level only if each listed record
is a checkpoint of it: a hard level of its own (1_1, 2_1, 2_2, 3_1, 3_2) has other records and stays by x then y. Files: 1-1
(76, 89, 94, 103, 108, 124; 64 never touched), 1-2 (113, 119, 153, 131, 134, 138, 144, 174, 189, 198, 211, 102, 100, 90, 146, 38,
41, 47, 15; 66 never touched), 1-3 (102, 99, 178, 189, 197, 49, 141, 143, 229, 146, 234, 237, 161, 165, 247, then the boss point 248;
26, 29, 47, 211, 213 and 226 never touched), 2-1 (3, 14, 30), 2-2 (3, 34, 39, 45, 10, 66; 33 never touched), 3-1 (85, 56, 53, 52, 58, 37, 34, 22, 17, 4; 46 never touched), 3-2 (25, 32, 54, 127,
76, 92, 94, 98, 103, 107, 33, 45, 51, 115, 116), 3-3 (18, 25, 31, 36, 99, 104, 108, 110, 109, 46, 54, 120, 127, 139, 135, 61; 19,
98 and 114 never touched). The first touch is by the body of the contacts (see "A stage in play").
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

Simplifications, to look at when the first stage is played:

- The heights of a slope are the straight line of the table: the slope 1 and 2 mirrored by bit 3 (`7 - x / 2` of the original is `7.5 - x / 2`, half a pixel).
- A slope of 60 degrees in the original has a second ramp in the other half of its cell when bit 5 is clear. Only the line of the engine is kept.
- Slopes 2 with bit 5 set go below their cell (up to 23 pixels): the engine clips them to the cell.

## Hard levels

The differences of a hard level are a JSON Patch (RFC 6902, operations `add`, `remove`, `replace`) in a file of the format `lionheart.differences` 1:
`{"format": "lionheart.differences", "version": 1, "level": [operations on level.json], "placement": [operations on placement.json]}`.
`StageDifficulty.differences` names it. A row of tiles that changes is one operation; a list of another size (the objects) is replaced whole.
Same size of map: 1_2, 1_3, 3_3, 4_1, 7_1, 8_1 (5_1 and 6_1 have the same map but other objects, 7_2, 1_e, 5_e, 6_e have one version).

## A stage in play

Batch G13. The stage file names, besides its theme, level and difficulties:

| Member | Holds | Default |
|---|---|---|
| `placement` | the placement file of its level | `placement.json` beside the level file; a level of a difficulty has its own beside it |
| `actors` | the actor type file of each enemy index of the records (`"15": "worlds/world-1/sprites/checkpoint-type.json"`) | none: no object is created |
| `objects` | the type file of each role of the stage script (`convert.level.Roles`) | none |
| `rules.world`, `rules.loading` | the world of the story text and the picture shown while the stage loads, until the fire button | none |
| `rules.music`, `rules.song` | the module of `music/` and its song | the stage music of the world of the name of the theme |
| `rules.heroLine` | the first line of the hero of the copper list | 51 |
| `rules.water` | the water line, pixels above the bottom of the map (`InitWater`: 48, 128 in world 3, 46 in 4_1, 0 for the lava of 7_2) | none: the hero drowns 64 pixels under the bottom of the map |

A type file that does not exist yet is left out: its objects are not created. The play follows the checkpoints and the exits of the level file
(`stage.StageProgress`, the engine `LevelProgress`): the restart is at the farthest checkpoint by `order` (P3), an exit ends the stage unless the hero dies
(B1). A place is met by the body of the contacts with the objects, as in the original (objects-common.md, "Type 12: revive point";
collisions.md, "Contacts with the objects"): from 4 pixels left of the middle to 3 right, the sides included, and from the feet to 56 pixels
over them standing (32 kneeling), the top and the bottom excluded; not by the box of collision of the hero, 1 x 3 meters, which missed the exit
of 1-2, 3 meters over the floor under it (`StageProgress.setBox`, also used by `scene.CheckpointOrderTest`). The story (`stories/lionheart/story.json`) chooses the next stage: the link whose stage plays the level the exit names, else its `next` link.

The converter writes these members in every `stage.json` (batch L11): the actors of the set of the stage that have a sheet, the roles, and
`rules` (`world`, `music`, `song`, `heroLine` 17 in worlds 2 and 6, `water` with the WATER flag, `ride`, `loading`). No stage has an override.
1_1, for example: actors 0 to 35 of `1_x`, roles 13, 14, 17, 19, 34, 35, loading picture of world 1, music `1-x` song 0, water 48.

The 1_1 run of `playtests/stage-1-1.json` (normal, from the start to the exit `exit-129`) is played by `scene.StagePlaytestTest`.
A second run, `playtests/stage-1-1-pickups.json` (batch H7), takes the pickups: it climbs the ledges of the trunk under the island
(cells 55 to 65, top 23) to the four crystals of the records 70 to 73 and the small potion 74, then takes the big potion 123 on the way
to the same exit, in 4034 steps. The diagonal rope from 32, 8 to 58, 34 does not lead there: a hero hanging from a rope of 45 degrees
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
farthest x, deleting, inserting or replacing segments, and extends it with the beam once it no longer fails. Run on
the F3 `stage-1-1.json` at 320 x 240, it reproduced a run that ended the stage in 3921 steps; G15c replaced it (below).

The search aims at the checkpoints and the exit, never at a pickup off the way. To take one, find the start of the route
to it apart, then extend it: H7 kept the first 58 segments of `stage-1-1.json` (the hero at the trunk under the island),
ran a beam over the same 12 options scored by the pickups taken and the distance to waypoints (the top ledge of the trunk,
then the crystals) until the hero had taken them, then called `PlaytestSearch.search(start, budget, false)` from a class of the
same package (not committed), which extends the start with the beam, without the repair that would rewrite the detour.

Options of the search (batch P1), as system properties before the class name (`java -Dplaytest.beam=12 ... PlaytestSearch`):
`playtest.waypoints` (tiles `x,y;x,y`, Y up, passed in order before the exit, instead of the checkpoints, which may lie on
other branches), `playtest.reach` (`2,4`: the distances from the middle of the hero that pass a waypoint), `playtest.extend`
(`true`: extend the playtest given as the last argument with the beam, without the repair), `playtest.options` (12, or 18 with
the strokes left, up, down, jump and jump left or right), `playtest.beam` (6), `playtest.lookahead` (48 steps played after each
segment, a loss in them counting as a loss) and `playtest.aheadHolds` (`true`: hold the keys of the segment in them),
`playtest.heart` (cost of a heart lost, 300, a tile costing 10), `playtest.kill` (score of an explosion heard, 0: more makes the
beam farm a generator), `playtest.seg` (12). A restart costs 1,000,000: a playtest never has one. A stage that hosts a boss part
(1-3) ends at the switch to it; a boss part (1-e, played from the boss point of its host) is scored by the hits on the boss, its
phases and the distance to its head in its windows, with a beam of `playtest.bossBeam` (24) in them, until its victory. The
written playtest expects every event probe its route meets (`scene.PlaytestSearch.Route`, the same probes as below).
Search from the last good state: cut a playtest at a segment (`steps` a multiple of 12), add held keys by hand where the beam
will not take a loss it needs (2-2: strike through the two small spiders at x 82), then extend it.

Runs of P1 (normal, 320 x 240), replaced by G15c: `stage-1-e.json`, seed 1, budget 7000, defaults (3596 steps, six hits, one
heart lost). `stage-2-1.json`, seed 2, `beam=12 options=18 heart=1000 kill=200`, budget 1920, then extended with
`aheadHolds=true lookahead=24 heart=300 waypoints=85,6` (2294 steps, never hurt).

`RouteSearch` (same package, batch P2) extends a playtest toward hand-placed goals `x,feet,radius,mode` (mode 0 pass, 1 stand,
2 carried), over holds of N steps, with a beam, a look ahead with the keys released, a number of hurts allowed and an enemy type
to beat: `... scene.RouteSearch <stage.json> <playtest or -> <out.json> <hold steps> <most holds> <beam> <look> <goals> [hurts]
[foe-type.json]`. It found the first `stage-3-1.json` (5221 steps, no restart) segment by segment: ride the moving blocks and jump while
they turn, since they cannot be walked on while turning.

Runs of G15c (normal, 320 x 240), each following the straight route of the owner recording of its stage, from the start to the
exit (to the boss point for 1-3), without secret, detour or pickup off the way: goals placed on the route of the recording,
searched by `RouteSearch` segment by segment, with hand holds where the timing matters. Steps against the recording:
`stage-1-1.json` 2800 (about 2716, the old run 3921), `stage-1-2.json` 7389 (8005, one hurt), `stage-1-3.json` 11459 (about 12470,
five hits, to the boss point), `stage-1-e.json` 2277 (the owner's route under the boss, the old 3597), `stage-2-1.json` 1266 (about
2110, the two big spiders killed), `stage-2-2.json` 3160 (5717, the two big spiders killed, three hurts), `stage-3-1.json` 4572 (about 6343, where the owner dies once to the duelist; one hurt),
`stage-3-2.json` 4418 (6376, one hurt), `stage-3-3.json` 8259 (about 9951, four hurts). `StagePlaytestTest`, `World1PlaytestTest`,
`World2PlaytestTest` and `World3PlaytestTest` replay them.

What the searches of G15c taught:

- The water waves in the logic since G20 (`actor.ground.WaterLine`): a hero 4 meters under the wave drowns. 1-3 crosses its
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
- World 1 has no climbing element: bit 12 of the tile word is set in none of its maps (checked by the owner, G15c), its ropes are
  the vines flagged by bit 11. The ledges of the trunks and shafts are floor cells two to four tiles apart, jumped from one to the
  next. The trunk of 1-3 at x 506 has a gap of 7 tiles (y 15 to 22), over the highest jump: the playtest crosses it by the
  knockback of the shell 159, then a jump off the stunned shell 160.

World 7 (batch G20c, from the owner's recordings of the original, normal, 320 x 240). `stage-7-1.json` (3089 steps, the original
about 3880): `RouteSearch` toward the blocks and floors of the tower segment by segment, holds of 8 steps, beam 8 to 12, look 24,
one hit point allowed per segment. Three places need a scan of the step instead of the beam, each from a saved prefix: the swing of
mode 2 at 23, 44 grows only when the hero kneels while it goes down and stands while it goes up (objects-swamp-tower.md, type 36),
so the route kneels or stands by the way the hero moves against the middle of the swing for 220 steps, then jumps up through the
floor at 45; on the floor at 60 the hero takes the two potions (31, 60 and 12, 60), waits at x 11.4 in the shallow water for the
turning platform of 21, 69 (one turn in 1638 steps) and runs onto it; from the platform at 129 the jump to the block of 18, 132 is
the one of a scan over the run before it. The water rises from 3 m to about 115 m on the way. `stage-7-2.json` (11,771 steps, the
original about 6500): a beam over holds of 12 steps and 18 options (those of `RouteSearch` with jump and attack together), width 10,
look 24, scored by the phase of the fight (`actor.boss.phased.PhasedFight`), the hit points of its foe (flyer, statue, demon), the
hit points of the hero and his distance to the foe, a loss always last; the flyer takes about 5000 steps from the posts, the
statue falls to the shots struck back, the demon to 23 strokes (docs/game.md, "Playtests of world 7"). 7-2 is a boss part from its first step
(`BossSwitch.isSwitched`), where `RouteSearch` and `RouteSearch.Run.play` stop since G15c: `World7PlaytestTest` plays it step by
step. The exit of 7-1 is met by the body of the hero since G15c: the run ends one step later than it was found, at 3089.

A playtest depends on the size of the view (docs/game.md, "Playtests and the size of the view (L7)"): search at the size
`StagePlaytestTest` plays, 320 x 240, and search again when that size changes.

## What a playtest expects

A playtest checks what happens on the way, not only how far it goes. The editor hook (`PlayScenePlaytest`) and
`StagePlaytestTest` (which replays the script without the editor) read the same probes:

| Probe | Kind | Meaning |
|---|---|---|
| `steps`, `time`, `x`, `feet`, `hitPoints`, `restarts`, `pose` | number or text | where the hero is and how he is |
| `sfxN` (N = 0 to 72) | event | the effect N of the audio table asked in the step (the events the sound service reads): 0 pickup, 1 hurt, 2 landing, 6 sword stroke, 7 hit, 12 explosion, 13 death or water, 15 platform warning |
| `becameX` (`becameJump`, `becameStrokeForward`, `becameTotter`...) | event | the hero changes to the pose X of `hero/hero.json` (camel case of its name) in the step |
| `pickups` | number | crystals and pickups taken since the start |
| `carried` | bool | the hero stands on a walkable actor |

Rule: each stage's playtest expects the effects, poses and contacts its route meets, as `{"probe": "sfx6", "equals": true,
"by": <last step>}`, without recording the route again. An expectation of something the route never meets fails the playtest
(`EditorTest.testPlaytestFailsWhenEffectNotPlayed`). The route of 1_1 (G15c) meets landing, stroke, hit, explosion, the warning of a
platform, a stroke in the air, downward and on the rope, the swing and the catch of the rope (`becameHang`), slide and carried by a
platform; it is never hurt, never takes a pickup (`sfx0`, `pickups`) and never drowns (`sfx13`). The route of `stage-1-1-pickups.json` expects 6 pickups or more, the
effects of a crystal (`sfx0`) and of the potions (`sfx4` small, `sfx3` big), landing, stroke, hit, explosion, the warning of a
platform, a stroke forward and in the air, hang, swing, slide and carried by a platform; it is never hurt (`sfx1`) and never
kneels, climbs or wobbles at an edge.

4_1 (batch G18): types 48 (11 fountains), 55 (70 burning stones), 56 (26 fire arcs), 59 (6 floating stones), 58 (the boss, record x 860);
water (lava) line 46; the boss part starts in place at the first point 5555 (x 866 to 892, bottom 19) or when the boss is created, hero line 17;
its secret exit (-8888, without the amulet) leads to 8_1. 8_1: at least 7 chargers (61), the amulet at (287, 45), then back to 4_1.

The water of 7_1 rises (batch G20a): from `mapH x 16 - 48` at speed 50 (`waterClimbSpeed x 536 / 65536`, 0.409 pixel per step) at each start and restart, changed by the 36 markers 62 of its map (`actor.stream.StreamMarker`: a new speed, or a jump of the water when the hero passes above). `actor.ground.WaterLine` holds the line of the step for the heroes, the actors and the view. 7_1 also has 7 stone heads (63), 3 leapers (64) and 4 generators.

7_2 (batch G20b) holds actors 0 to 17 of `7_e`, the boss (enemy 0 at 216, 368) and four posts (enemy 12, x 96, 176, 256, 336, y 441). It has no cage; each death restarts the whole fight: statue tiles written again in the map (cells 12 to 15, 17 to 21), lava line back at the bottom of the map, every record back.

## Left to the other batches

- The objects are in `placement.json`, not in `level.json`: the engine refuses an object of a registry id that the editor does not know, and the object kinds are
  registered by the actor batches (G08 and after). They will then move into the layer `objects`.
- The editor reads the keys of the files from `registry.addRoot("resources")`, to add to `Editor.register`, with the names of the marks.

## Floors and slopes that the replacement moves

For the owner. Position `x`, `y` in cells from the bottom left of the level file; one row of the table is a run of cells of one row.
Maps `1_1h` and so on are the hard maps that differ from the normal one.

<!-- table written by convert.level.Replacements: do not edit below -->

Cells whose floor or slope appears, disappears or changes: 607. Cells whose walls or ceiling change, not listed: 1855.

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
