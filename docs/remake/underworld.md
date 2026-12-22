# Underworld

Status: description of the world as the old remake has it, written before batch G25 (2026-12-22). Owner, 2026-12-22: the default
of each of the 13 questions of the last section is taken. Not a spec yet: it becomes one as the world is built (blocks C7 and C8 of
[run-integrated-review.md](../batches/run-integrated-review.md)).

Sources: the branch `old` at `46c2eeb`. Paths of `old` are under `assets/src/main/resources/com/b3dgs/lionheart/`, its classes
under `java/lionheart-game/src/main/java/com/b3dgs/lionheart/`. No code is copied. Texts marked "computed" are not written on
`old`: they follow from its numbers. Texts marked "meant" are what the data intends, where the running result was not checked.

## Scope

- Underworld is a flooded cave: a tide goes up and down, the hero walks above it, rides logs over it, then fights a giant eye.
- It exists only in the old remake, added in its version 1.2.0 (2022-01-29). The original has no tide, no such actor, no text, no
  picture and no music for it. Its tiles, its texts and its boss are not in `original/`.
- Requirement W3: Underworld is added without changing the code of the other worlds. W2: it is a story of its own. W1: a world is
  a folder, code only for a new behaviour. P7: no new move, swimming is linked to no action.
- The three stages are `stage3.xml`, `stage4.xml` and `stage5.xml` of the sets `veteran` and `beginner`. The set `original` of
  `old` has none of them. The names 1, 2 and 3 below are the numbers of the map files.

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
amulet.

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
5. `a` is wrapped at 360 although it is in radians: a jump of the level after 90,000 steps (30 minutes) in stage 1. A bug, not to
   keep.

### Course

Stage 1, veteran. A corridor (floor 423 px high, never flooded), a valley going down to a floor of 263 px (tile columns 103 to
160), then the corridor again. The valley floor is deadly while the level is over 314: 31 % of the time (computed), so the hero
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
27-28 at row 6, and for beginner also 11-12 at row 4 and 20-21 at row 3.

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

## Files to convert

`<w>` is `worlds/<name of the world>/`. The converters read `original/` only, so the files are copied there first (for example
`original/underworld/`) with their entry in `original/provenance.json`.

| On `old` | Holds | Format | Becomes | Converter |
|---|---|---|---|---|
| `level/underworld/{veteran,beginner}/stage1..3.lvl` | the tiles of the maps | binary, below | `<w>levels/<stage>/level.json` | new reader; the writer of `convert.level.Levels` |
| `level/underworld/0.png` | tile sheet, 224 x 1088: 14 columns, 68 rows, 23 colours | PNG 8 bits | `<w>tilesets/<name>.png` | new: 20 columns, numbers shifted by 1 |
| `level/underworld/groups.xml` | the collision group of 143 tiles | XML | `<w>tilesets/<name>.json` | new, table below |
| `level/underworld/sheets.xml` | tile size 16 x 16, the sheet `0.png` | XML | nothing, two constants | none |
| `level/underworld/*/stage1..3.png` | the maps as pictures | PNG | nothing: check of the reader | test only |
| `stage/story/{veteran,beginner}/stage3..5.xml` | water, places, checkpoints, exits, objects | XML | `stage.json`, `placement.json`, objects of `level.json` | new |
| `entity/underworld/*.xml`, `surface/*.png` | actors: animations, boxes, values | XML, PNG | `<w>sprites/<actor>.png`, `.json`, `<actor>-type.json` | new; the type files by hand |
| `entity/underworld/surface/*_shade.png` | one-colour picture of the hit flash | PNG | nothing: the game flashes itself | none |
| `boss/underworld/` | the boss, the bubble | XML, PNG | the same folder of sprites | the same |
| `effect/underworld/` | two explosions, the stars of a pickup | XML, PNG | `explosion-*.json`, roles `explosion-big`, `explosion-small`, `crystal-stars` | the same |
| `raster/underworld/underworld/water.png` | 30 colour pairs, dry above, wet under | PNG 30 x 2 | the water of `<w>theme/<stage>.json` | new |
| `raster/underworld/underworld/water2.png` | the same bytes as `water.png` | PNG | nothing | none |
| `sprite/pic7.png` | picture shown before stage 1, with its frame, 232 x 168, 31 colours | PNG | `<w>theme/loading.png` (320 x 169 for the other worlds) | new: centre on black |
| `text/*/underworld.txt` | the story text | UTF-8 text | `strings/*.json` | by hand, see [Texts](#texts) |

`sprite/pic7.png` is **not** in the list of `docs/reference/README.md`: add it there. `level/collisions.xml` and
`level/formulas.xml` of `old` explain the groups; they are read once by a person, not taken.

Provenance of every file: author and licence of the old remake (Byron 3D Games Studio, GPL-3.0; the author of each drawing is not
established), source `branch old, commit 46c2eeb`, tool `lionheart-remake-convert`. Many pictures look redrawn from sprites of the
original (urchin, logs, frame of the loading picture, bubble): `old` says nothing about it.

### Format of a `.lvl`

Big endian. Verified: the six files decode to the size of their picture, and stage 3 is identical to it pixel by pixel.

| Offset | Size | Value |
|---|---|---|
| 0 | 2, 2 | tile width and height, 16 and 16 |
| 4 | 4, 4 | map width and height, tiles |
| 12 | 2, 2 | blocks across and up, 1 and 1 in the six files |
| 16 | 2 | number of tiles of the block |
| 18 | 4 each | tile number (2), x - 128 (1, signed), y - 128 (1, signed); y from the bottom |
| end | 4 | zero, meaning not established |

The number is the place in the sheet, from 0, row by row. A cell without entry is empty. Tile 0 is a real tile, used 21 times in
stage 1 veteran and 14 times in beginner: shift every number by 1, since 0 is taken as an empty cell in the level files of the
remake.

### Collision of the tiles

Height from the bottom of the tile, `x` from 0 to 15.

| Group | Tiles | Rule on `old` | Collision of the engine |
|---|---|---|---|
| `ground` | 4 | floor at 0 | floor of the tile under it, or a slope flat at 0 |
| `ground7` | 25 | floor at 7 | a floor in the middle of the tile: flat slope at 7/16, to try |
| `ground15` | 8 | floor at 15 | solid side `top` |
| `incline7_1_left`, `incline7_2_left` | 6, 6 | floor at `x - 8`, `x + 8`: 45 degrees over two tiles | slopes, clipped to the cell |
| `incline7_1_right`, `incline7_2_right` | 6, 7 | floor at `8 - x`, `24 - x`: the same, going down to the right | mirrored |
| `horizontal` | 36 | ceiling | side `bottom` |
| `left_vertical`, `right_vertical` | 20, 19 | walls | sides `right` and `left`: which is which is to check on the picture |
| `left_horizontal`, `right_horizontal` | 4, 2 | ceiling and wall | both |
| `grip` | 0 | climbing edge | none: the world has no edge, no rope, no spike |

## Actors

Hit points: on `old` a stroke takes 1 with the first sword (2, 3, 4 with the next ones), twice as much for the downward stroke. In
the new remake it takes 10 x sword, 15 x sword for the downward one. **1 point of `old` is 10 points.** A contact takes 1 heart
and the hero is safe for 2 s: the rule of the new remake replaces it.

### Sea urchin

Pictures: `SeaUrchin.png`, 16 x 16, 7 columns, 4 rows, box 14 x 14. Closed: 1. Walk on the ground: 2 to 7, 0.23 picture per step.
Walk on the ceiling: 16 to 21. The rows for walls are not used.

1. With a patrol, it walks from its place to `amplitude` px to the right, then back. `offset` shifts its first place.
2. It sticks to a ceiling it touches and walks on it (11 of the 15 patrols of stage 1 veteran).
3. On the ceiling, when the hero is less than 16 px away in x, it drops, then goes on with its patrol on the ground.
4. Without a patrol, it waits, closed. When the hero is within 80 px (straight distance) it hops, with the spider sound, then
   walks to the hero for ever. A wall makes it hop.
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

Existing behaviour: **type 27, `climber.DroppingClimber`** (small spider), only a type file and its sheet. Parameters: speed (16 =
1 px per step), hunting distance, half width of the walk, hit points; flag 0 starts on the ceiling. So a patrol is `6, 0,
amplitude / 2, 10` with the start moved by `amplitude / 2`, a hunter `16, 80, 0, 10`. Differences: type 27 hunts by the distance
in x and at most 32 px of height; a patrol is 0.375 px per step instead of 0.4. An urchin that never moves is `0, 0, 1, 10` (a
speed of 0), to check in play.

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

New behaviour: "tide swimmer". Type 23 `StraightFlyer` goes back and forth but not with the water and never hops; type 64 `Leaper`
follows the water but never moves in x, shoots and dies by itself. The line of the water is there: `actor.ground.WaterLine`.

### Fish

Pictures: `Fish.png`, 96 x 64, 4 columns, 4 rows, 12 px lower than its place, box 32 x 44. Swim: 1 to 6 and back, 0.25. Turn: 7 to
11, 0.3. A sleep, 12 to 15, is never played.

1. It is the turtle without the hop: it floats (meant 25.6 px under the level), swims, turns.
2. One is placed: stage 1 veteran, 35, 20, amplitude 80, 0.8 px per step. Hit points 2, big explosion.

Existing behaviour: none; the new one of the turtle with a pause of 0 (no hop) in its type file.

### Floaters 1 and 2

Pictures: 48 x 16, 3 pictures played to and fro; `Floater1.png` at 0.2, `Floater2.png` at 0.15. A log, a bunch of logs. Same rule.

1. It floats: its bottom is 6.4 px (16 / 2.5) under the level. The hero stands 7 px over its bottom, on the level line; the floor
   is 32 px wide.
2. While the hero stands on it, it sinks by 0.5 px per step, without limit. Without him, it rises by 1.2 px per step up to its
   place.
3. It carries the hero with the tide. The hero drowns if he stays: about 2 s (computed, 51 px at 0.5 px per step).
4. Out of the screen, it goes back to its place and forgets its sinking.

Existing behaviour: **type 22, `ground.SinkingPlatform`**: the same rule with the same sinking speed, a rise of 1 px per step
instead of 1.2, the same absence of limit (B14). Only type files, with `baseLine` for the height.

### Floater 3

The picture 1 of `Floater1.png`, without animation, neither floating nor sinking. The hero can stand on it. Two are made when the
boss dies, at x 208 and 240, y 4: a bridge over the pit of the arena.

Existing behaviour: type 0 `platform.PathPlatform` with its target at its start, if it accepts it (not established); else the pit
gets a floor from the boss.

### Pickups and effects

| On `old` | Effect | Pictures, speed | Existing behaviour |
|---|---|---|---|
| `Talisment` | 1 talisman | 8, 0.3 | type 5, `pickup.Pickup` |
| `PotionLittle` | 1 heart | 8, 0.27 | type 38 |
| `PotionBig` | 8 hearts, so all | 8, 0.27 | type 39 |
| `Life` | 1 life | 8, 0.3 | type 40 |
| `ExplodeBig` | 48 x 48, 5 explosion sounds 150 ms apart | 20, 0.48 | types 10, 11, `effect.Explosion` |
| `ExplodeLittle` | 16 x 16, 1 sound | 10, 0.48 | the same |
| `Taken` | stars of a pickup | 8, 0.3 | the same, role `crystal-stars` |

All are drawn in the colours of the water under its surface.

## Boss

A giant eye with tentacles that comes out of the pit of the arena, shoots bubbles, goes down and lets turtles fall from above.

Pictures: `Boss.png`, 32 x 80, 5 columns, 2 rows, 10 pictures, 0.25 (40 steps for the ten). Box of the body and of the contact: 24
x 64. It never moves in x: its middle is at 224 px. It looks at the hero.

| Phase | Lasts | What it does |
|---|---|---|
| Wait | 6 s, 300 steps, once | hidden in the pit, feet at y -80, while the water rises |
| Rise | 144 steps | shake of the screen, +0.5 px per step from y -80 to -8 |
| Attack | 10 s, 500 steps | sways around y -8 by 4 px, 4 degrees per step (90 steps); fires its bubbles |
| Go down | 144 steps | shake, -0.5 px per step to y -80 |
| Turtles | 3 s, 150 steps | hidden; three turtles fall; then shake, and rise again |

One turn is 938 steps, 18.8 s (computed). There is no change of phase with its hit points.

### Bubbles

1. The first attack fires four bubbles, 1, 2, 3 and 4 s after the start of the phase.
2. The next attack fires six: three at 1.0, 1.1, 1.2 s, three at 3.0, 3.1, 3.2 s. Then four again, six again, in turn.
3. A bubble starts 30 px above the feet of the boss, grows in 12 pictures (48 steps).
4. It turns around its start: 2 degrees per step, radius + 0.5 px per step, up to 50 px. This takes 101 steps.
5. Then it goes straight to the place the hero has at that step (his feet), with a shake and the landing sound. Its faster axis
   goes at 2.5 px per step, so a diagonal is up to 1.41 times faster. It does not follow him.
6. It bursts on the hero (1 heart), on a floor, slope, wall or ceiling, and by any stroke (1 hit point). Small explosion, shake of
   the screen.

Pictures: `Bubble.png`, 16 x 16, 12 pictures; then 10 to 12 and back. Box of the contact 8 x 8, box for strokes 12 x 12. Sound of
the flower.

### Turtles of the boss

Three turtles as in [Turtle](#turtle) (amplitude 48, to the left, hop every 3 s), 0, 1 and 2 s after the boss is down. Places: 208
and 112 px left of the boss and 80 px right of it, 224 px above its feet, so x 16, 112 and 304, y 144. They fall into the water
and stay there: nothing removes them but the strokes, and three more come at each turn.

### Hit points and death

1. 20 hit points (40 in Lionhard). Every stroke counts, anywhere on its box, in every phase; under the floor it cannot be reached.
   After a hit it is safe for 300 ms. The downward stroke counts twice.
2. Its contact takes 1 heart.
3. At 0: it flashes, explodes (one big explosion at its middle) and disappears; its bubbles and turtles stay.
4. The water stops at once. Two floaters 3 close the pit. The music of the victory plays.
5. The next stage loads 5 s later. The hero can still be hurt or drown during it (requirement P11 forbids it in the new remake).

After a death of the hero the fight goes on: the boss keeps its hit points and its phase, the turtles stay, only the raise of the
water starts again (no stage of Underworld has the `reload` mark that the other boss stages use).

New behaviour: no boss fits. The bosses of the remake are written each for one fight (`boss.brood`, `boss.segmented`,
`boss.weakpoint`, `boss.phased`). Reused: `boss.BossPart` (hit points, shakes, end of the fight), the whole fight of 7-2
(`wholeFight` of a type file), `BossVictory`. The bubble is new too: type 85 `DroppedBall` and type 32 `ArcShot` do not turn, then
aim.

## Hero

1. **The old hero never swims.** There is no swimming state, no picture, no key for it. He walks, jumps and strikes in the water
   as on land, at the same speeds.
2. The part of him under the surface is drawn in the colours of the water (`raster/hero/valdyn/`).
3. He drowns when the level is more than 51 px over his feet (his height 55, less 4). He loses all his hearts and a life, sinks by
   0.7 px per step, and starts again at the checkpoint 1 s later.
4. The new remake does the same at 64 px (`Heroes.setWaterLine`), 13 px later. Effect (computed):

| Place | Deadly at 51 px, as on `old` | Deadly at 64 px |
|---|---|---|
| Valley of stage 1 veteran (263 px) | 31 % of the time | 28 % |
| Lowest floor of the cave (55 px) | 76 % | 73 % |
| Floor of the boss (7 px) | 47 % | 29 % |
| Standing on a log | 2.0 s | 2.6 s |

So "no swimming" costs nothing: the world was made without it. Nothing else is special for the hero.

## Music and sounds

| Where | On `old` | In the new remake |
|---|---|---|
| Stages 1 and 2 | `music/secret.sc68`, the music of the secret stage | `music/underworld.sa`, song 0. Already converted from `original/music/underworld.mus` |
| Boss | `music/boss.sc68` | `1-e` song 0, the boss music of worlds 1 and 4, or `underworld` again: question 6 |
| Victory | the jingle of a boss | the jingle of a boss |

`sound.Tracks.bossDefeat` chooses the jingle by the number of the world, 1, 4, 6 or 7: another world has none. A stage names its
own music in data (`rules.music`), a jingle does not.

Sounds of `old`: `MONSTER_SPIDER` an urchin starts to hunt; `MONSTER_HURT` a hit on an actor or a bubble; `BOSS3_HURT` a hit on
the boss; `projectile_flower` a bubble is made; `MONSTER_LAND` a bubble leaves to the hero; `monster_frog` a turtle of the boss is
made; explosions 1 to 3 at random; `ITEM_TAKEN`, `ITEM_POTIONLITTLE`, `ITEM_POTIONBIG` the pickups. The batch uses the common
effects of `sounds/`, chosen by ear: none is new.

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

In the new remake: `story.world.<n>` of `strings/<language>.json`, `n` the number `rules.world` of the stage; the title of the
world in `world.<n>`; the title of the story in a new key. The loading picture draws lines 12 px apart from line 190, "Push
button" at 230: three lines fit, so the Spanish text is cut to three. The width is checked by the test of the texts (S4); the
French line of 54 is to check first. The English text has mistakes ("thinking leave", "find", "Journey"). A proposal: "Valdyn
thought he was leaving the swamps, / but an underworld opened before him. / His journey would be longer than expected..."

## Plan for the batch

1. Copy the files of the table to `original/underworld/` with their provenance; add `sprite/pic7.png` to the list of
   `docs/reference`.
2. A new converter `underworld` in `convert/` for every row of the table, tested against the six map pictures of `old`.
3. The folder `<w>`: `world.json`, a tileset, three stages, three themes, the sheets; type files by hand (types 5, 10, 11, 22, 27,
   38, 39, 40 and the new ones).
4. The tide, shared code: `WaterLine` has a wave of 64 px at most and a fixed period of 256 steps, `ThemeWater` names no other.
   Add optional members (depth, speed, raise and its limit) and a stop for the end of the boss.
5. New behaviours, type numbers after 101, two packages: the tide swimmer (turtle, fish); the boss (eye, bubble, bridge). Two
   registries more in `ActorCatalog`; `ActorCatalogTest` counts exactly the 100 types of `enemies.tsv` and must accept those of
   the remake.
6. `stories/underworld/story.json`, strings in six languages. Shared code: `MenuModel.STORIES` lists one story, the menu has no
   row to choose it, `Tracks.bossDefeat` needs the jingle.
7. Tests: tide, swimmer, each phase of the boss, its bubbles 4 then 6, its death. Playtests of the three stages
   (`scene.PlaytestSearch`), pictures at high and low tide.
8. Must not change: the actors of the other worlds, `world-1` to `world-8`, the story `lionheart`. Proof: same bytes (`--check`),
   playtests and pictures unchanged. The shared additions of points 4 to 6 are optional and off for them.
9. Size, an estimate: converter 800 to 1,200 lines, tide 150, swimmer 250, boss 600, tests 800 to 1,000, about 40 data files: one
   long session, or two (converter and stages 1 and 2, then the boss).
10. Risks: the 32 colour registers of a theme (tiles 23 colours, actors 7 to 15 each), no common palette yet; the floor in the
    middle of a tile (`ground7`), most of stage 1; playtests that wait for the tide.

## Questions for the owner

1. The tide needs optional members in the shared water code, and the story needs one entry in the shared menu. Is this accepted
   under W3, since no other world uses them? **Default: yes.**
2. Swimming: the old hero never swam, he walks in the water and drowns when it is too deep. Keep exactly this, and drown at 64 px
   as in the other worlds instead of 51? **Default: yes, 64 px, one rule for the hero everywhere.**
3. Difficulties: `old` has a large set (veteran) and a small one (beginner). **Default: the large maps for normal, hard and
   Lionhard, without hard differences; the small maps for beginner, in G26 with the other beginner levels.** Until then beginner
   plays the large ones.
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
