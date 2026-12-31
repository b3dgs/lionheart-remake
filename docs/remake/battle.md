# Battle

One hero alone in an arena, against 84 waves of enemies: 8 hearts, no life, and nothing to do but stay alive until the last wave. The
time held is told at the end and the best one is kept, as in the [speedrun](speedrun.md). It is a mode of the launcher menu.

![Four moments of the recorded playtest: the walkers, the jumping shooters, the flyers, the eggs and a wasp](../pictures/battle/moments.png)

## Scope

Covered: the mode Battle of requirement G5 ([requirements.md](../requirements.md)): the arena, its waves and the actors that play them,
the victory, the defeat, the time held. Elsewhere: the questions and their defaults ([modes.md](modes.md), 13 to 15), the menu
([launcher.md](launcher.md)), the clock, the look of the end of a run and the file of the best times ([speedrun.md](speedrun.md)), the actors
([objects-common.md](../reference/specs/objects-common.md)).

Units: tiles (16 pixels, one meter), x from the left, y upwards; seconds from the start; steps of the play of 1/50 second.

Decided (owner, 2026-12-22): the waves of the old remake in its arena, converted then given to the actors of world 1; one player; the end
of the old remake (176.7 s). The bosses in a row are a second choice for later.

Sources, on the branch `old` at `46c2eeb`: `stage/battle/stage1.xml` (the waves) and `level/swamp/coop/` (the map), as a description and as
data. Both are resources of the module `convert` (`convert/arena/battle.xml`, `arena-map.tsv`, with their `provenance.json`); no code is
copied and no picture is added.

## State

| What | Where | Default |
|---|---|---|
| Arena of a stage: hearts, file of its waves | Member `arena` of the stage file (`stage.StageArena`) | None: the stage is no arena |
| Steps of the waves, next wave, enemies that wait | `arena.Waves`, a system of the play | 0, the first, none |
| Fight won or lost | `scene.PlayArena`, a system of the play | Neither |
| Run: difficulty, what its end tells | `scene.Battle`, a `scene.ModeRun` as the speedrun, given to the play by `scene.LauncherFlow` | None |
| Best times | `times.json`, under the story set `battle`, the stage `battle` and the difficulty | No time |

The mode finds its stage in `stories/battle/story.json`, a story set of one stage that `stories.json` does not list. No class names the
arena: another stage file with the member `arena` is another arena. An arena without waves has no victory by itself.

## Arena

`worlds/arena/levels/battle/`, written by the converter `arena`: 62 x 32 tiles, the map of the old remake as 709 cells of the tiles of 1-1,
each one equal to its picture. The rows of `arena-map.tsv` with the blank tile 12 and the bytes 20 of the columns 0 to 13 and 47 to 61, and 04 and 08 of
the columns 9 and 51, are collision only. The theme, the ambience and the water are those of 1-1, the music is that of its boss (`1-e`, song 0).

| Part | Where |
|---|---|
| Flat ground, height of the feet | x 15 to 47, y 5 |
| Slopes of 60 degrees at both sides, up to the edges of the map | x 0 to 15 and 47 to 62 |
| Start of the hero, the only checkpoint | x 29 |

The water lies under the ground and cannot be reached: a hero who jumps through a slope from below stands on the height of the flat ground, which goes on
under both trunks, is stopped by a wall 5 columns further and walks back out. There is no exit, no hole and no thorn that hurts.

A fighter starts with the 8 hearts of the arena, all full, no life and the sword of level 1. The panel shows no face and no number of lives
(`panel.Panel.setLivesVisible`). The strength of his strokes is that of the difficulty; the waves are the same in all four.

## Actors

The 169 objects of the waves, and what plays each one (`convert.arena.WaveRecords`). Sizes and speeds are read as those of the other files
of the old remake ([underworld.md](underworld.md), "Units").

| Old remake | Count | Type of world 1 | Values |
|---|---|---|---|
| Dino | 28 | 7, the heavy walker | The speed of its line; 15 hit points, two strokes of the first sword; it comes at the edge of the map and goes down the slope |
| Bee | 78 | The straight flyer, record 30 | The direction and the speed of its line; it starts out of the map and leaves it at the other side, without looking at the hero |
| FlyTrack | 36 | The wasp of the nests, record 23 | It follows the hero through the ground, strength 3, highest speed 100; one stroke kills it |
| Egg | 9 | 46, the egg of boss 1 | It falls and opens 52 steps after its landing |
| Grasshopper | 10 | The jumping shooter, record 25 | The values of 1-1; it falls from the top over the flat ground, as it leaves the arena when it jumps on a slope |
| PotionLittle | 8 | 5, the small potion | It falls to the ground (flag `FALLS` of `actor.pickup.Pickup`: gravity 0.125 pixel per step, 6 at most) |

The hatchling of an egg (type 47) turns at both ends of the flat ground (`turns` of its type file) where the one of boss 1 vanishes. No
kind is without an actor. No wave needs a random number; what an actor draws comes from the random of the play, which has its usual seed.

## Waves

`waves.json` beside the stage file, format `lionheart.waves`, version 1 (`arena.WaveFile`):

```json
{"format": "lionheart.waves", "version": 1, "end": 60.0, "most": 8,
 "waves": [{"time": 1.0, "objects": [{"record": 2, "enemy": 3, "type": 7, "area": [-1.0, 27.0, 3.0, 3.0]}]}]}
```

| Member | Type | Meaning |
|---|---|---|
| `end` | number, 1 or more | Time of the victory. Here 176.7, 13.7 s after the last wave |
| `most` | whole number, 1 or more | Most live enemies of one type. Here 8 |
| `waves` | list | The waves, never one before the one above it nor after the end |
| `waves[].time` | number, 0 or more | When the wave comes |
| `waves[].objects` | list, 1 at least | Records of a placement file, created in this order. Their numbers follow those of `placement.json` |

**Crowd.** An enemy waits while 8 enemies of its type are alive, and comes at the first step with a place, after those of its type which
wait before it. So a hero who kills no walker never meets more than 8, and the flyers still come. A pickup never waits. An enemy lives in the whole
arena, wherever the hero is, and is removed once it leaves the map (`actor.ActorSpawn.setWholeLevel`).

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| `ArenaConverter.HEARTS` | 8 | Hearts of the arena, written in `stage.json` |
| `ArenaConverter.MOST` | 8 | `most` of `waves.json` |
| `ArenaConverter.LAST` | 13700 ms | From the last wave to the end |
| `PlayArena.POSE` | 350 | Steps of the pose of the victory, those after an amulet |
| `Waves.SLOT` | `Slots.SPAWN` + 100 | After the objects of the level |
| `PlayArena.SLOT` | `Slots.STAGE` + 50 | After the rules of the stage, before the end of the stage |

## Screens

The clock and the end of a run are those of the speedrun, at the same places in each view. The end tells:

| Line | Text |
|---|---|
| 1 | "You won!" (`battle.won`) or "You lost" (`battle.lost`) |
| 2 | "Time 0:36.48" (`speedrun.time`) |
| 3 | "New best time!" (`speedrun.new-best`), else "Best time 2:56.70" (`speedrun.best`) |
| Last | "Push button" (`loading.push`) |

In the launcher menu the mode has the row Difficulty only. The line under the rows says "Stay alive until the last wave"
(`launcher.hint.battle`) until a time is kept, then "Best time 2:56.70".

## Each step

1. The waves count a step. The objects of a wave whose step has come are created: the pickups at once, the enemies in turn, as far as their
   type has a place.
2. At the step 8835 (176.7 s) the fight is over: what still waits does not come. If the hero is not dying, the fight is won.
3. The clock counts the step, as in the speedrun, up to the one the fight is decided in.

The pause and the question of the quit stop the waves and the clock. The same buttons at the same steps give the same battle everywhere.

## Events

| Event | What follows |
|---|---|
| Victory | The song of the victory over a boss, no enemy hurts any more, the hero poses for 350 steps, then the end of the run |
| Defeat | The clock stops at the last hit. The hero dies as in the story, then the end of the run. No life is given back |
| End of a run | The time kept if it is longer than the best one, written at once; then a button, then the launcher menu |
| Quit | The launcher menu, nothing kept nor told |

## Edge cases

- **Best time.** The longest one, where the speedrun keeps the shortest. Every victory has the same time, 2:56.70.
- **Death at the last step.** A hero who is dying at the end of the waves has lost.
- **Cheat mode.** Its keys answer nothing (requirement P13). With the debug view (`--debug`) or in a development build, one step with it on is enough: no clock, no time kept, and the launcher menu at once after the end.
- **Checkpoint.** A hero never comes back to it: there is no life.
- **Hard and Normal.** The same battle, as only the strokes of Beginner (twice as strong) and Lionhard (half as strong) differ; each keeps its own best time.

## Difficulty

Measured on Normal, but where Lionhard is named. A hero who does nothing dies after 36.5 s. The recorded playtest wins without the cheat mode with
its 8 hearts, 7 at the lowest: 3 hits taken, 6 potions. The search that found it, disturbed by a random button one time out of five, won one
try of two, with 2 hearts left, and died at 97 s in the other. With a hero who cannot die and strikes nobody, every kind of wave comes and about 50
objects are alive at most. The same search also wins
in Lionhard, where a walker takes three strokes, with its 8 hearts. No person has played it yet.

## Display between steps

The clock shows the time of the last step. The actors of the waves are drawn between two steps as those of a level.

## Tests

| Test | What it asserts |
|---|---|
| `scene.BattleTest#testVictory` | From the launcher menu, the recorded route `playtests/stage-battle.json` to the victory, its time, the way back |
| `scene.BattleTest#testDefeat` | A hero who does nothing: no life given back, the time held kept, a shorter one not |
| `scene.BattleTest#testStart`, `#testPause`, `#testQuit`, `#testCheats`, `#testText` | Hearts and lives; what stops the waves and the clock; what keeps no time; the lines of the end |
| `scene.CheatRuleTest` | The keys of the cheat mode, with and without the debug view |
| `arena.WavesTest`, `arena.WaveFileTest` | Step and order of the objects, those that wait, the end; format, files refused, the waves of the arena |
| `scene.PlaytestViewsTest#testLargerViews` | The same battle in the base and the wide views |
| `actor.ActorSpawnTest#testWholeLevel`, `actor.pickup.PickupTest#testFalls`, `actor.boss.brood.BroodTest#testHatchlingTurns` | The actors kept in the whole arena, the potion that falls, the hatchling that turns |
| `save.BestTimesTest#testLongest`, `panel.PanelTest#testNoLives`, `menu.LauncherPanelsTest#testHomeBattle` | The longest time, the panel without lives, the rows of the menu |
| `convert.arena.ArenaConverterTest` | Every cell of the map, every wave and its count of objects, the record of each kind |

## To be defined

| Subject | Choice taken |
|---|---|
| Best time of a battle | The longest one held, also after a defeat |
| Most enemies of one type | 8. The old remake had no limit: a hero who only avoids the 28 walkers would meet them all |
| Waves by difficulty | The same: only the strength of the strokes changes, so Hard is Normal |
| Pose of the victory | 350 steps, as after an amulet |
| Music | The one of the boss of the swamp |
| Texts `battle.*` and `launcher.hint.battle` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
| The bosses in a row | Not made |
