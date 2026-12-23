# Game loop, stages, lives

Line numbers are those of `sources/lion.s`. Offsets named `opt` are those of `asm/programs/x_x_opt.s`.

## Scope

| Here | Elsewhere |
|---|---|
| Order of a frame and its duration | What each step does: the document named in the list below |
| Random numbers | Use of each one: the document of the object |
| New game, difficulty, lives, credits | Menus: [menu.md](menu.md). Panel: [hud-text.md](hud-text.md) |
| Stage script, loading, start, restart, checkpoints | Content of the files: [formats/stage.md](../formats/stage.md) |
| Death, end of stage, game over, continue as sequences | Hits and causes of death: [hero-fight.md](hero-fight.md), [collisions.md](collisions.md) |
| When a boss set is loaded | What it sets up: [bosses.md](bosses.md) |
| Pause, quit, debug keys | |

Words used here:

- **Frame**: one pass of the main loop (353-484). **Video frame**: 1/50 second of the PAL display, 312 or 313 lines.
- **Step**: one call of `DoHero`. One per frame, two in world 6 (stages 6_1 and its boss 6_e).
- **Stage n**: entry n of the script, counted from 1.

## State

| Name | Size | Meaning | Set |
|---|---|---|---|
| `numLives` | word, signed | Lives left after the current one. -1 = game over | 2 at a new game and at a continue (1221) |
| `credits` | word, signed | Continues left | New game (1206, 1216). Decreased by 1 at each game over (1092) |
| `difficulty` | word | 0 Normal, 1 Hard, 2 Lionhard | By the options program (1182) |
| `hitPoints`, `maxHitPoints` | word | Hearts, and their maximum | New game. `hitPoints` = maximum at each start and at each death (3410, 4179) |
| `sword` | word | Strength of the sword, 1 to 4 | 1 at a new game (1207), then by the pickup |
| `amulett` | byte flag | Amulet owned | Cleared at a new game (1209), set by the pickup (8327) |
| `numCrystals` | word | 0 to 99 | Cleared at a new game and at a continue (1220) |
| `scriptPointer` | long | Entry of the current stage | New game, end of stage, exit, cheat |
| `loadLevel` | byte flag | The next start loads the stage files | Cleared at the end of the start (3482) |
| `really_dead` | byte flag | Start or restart at the next frame | Cleared at the end of each `CheckIfDead` (3515) |
| `dead` | word | Steps left of the death, 0 = alive | 75 by `HeroDead` (4190). Cleared at each start |
| `eaten` | word | Step counter of the death without animation (eaten, drowned), 0 = no | Cleared at each start (3400) |
| `freeze` | byte flag | The hero no longer moves | During the death (26062). Cleared at each start |
| `happyRequest` | word | Happy pose asked for, length in steps | Cleared at each start (3412) |
| `happy` | word | Steps left of the happy pose | Cleared at each start (3411) |
| `loadAfterHappy` | word, signed | Stage after the pose, -1 = extro, 0 = none | Cleared at each start (3413) |
| `loadExtro` | byte flag | Leave the loop and show the extro | 26097, cleared by the options (1025) |
| `monster` | byte flag | A boss set is on | Cleared when a stage is loaded (3346) |
| `monster_init` | byte flag | The boss set is loaded | Cleared when a stage is loaded (3345), set at 3512 |
| `vulcanoMonster` | byte flag | Stage 4_1 is in its boss part | Cleared when a stage is loaded (3348) |
| `enemyHitPoints` | word, signed | Hit points of the boss, kept through a death. Negative = not set | -1 when a stage is loaded (3349) |
| `startScreenX`, `startScreenY` | word | Screen position of the next start, in pixels | Load, continue, checkpoint |
| `screenLock` | word | Frames during which the screen stays black | 10 by `ScreenOff` (3326), -1 per frame (31261) |
| `initFlag` | bit | Objects may appear inside the screen in this frame | Set at each start and while `screenLock` is not 0 (3409, 31260) |
| `vblCounter` | word | Video frames since the last end of frame | Cleared at 476 and 3392 |
| `key`, `released_key` | byte | Last key pressed and last key released | Keyboard interrupt |
| `cheat` | byte flag | Cheat mode | 0 when the program starts. Never cleared by a new game |

`script`, the list of the stages, is in "Constants and tables".

## Each frame

This list is the reference order for all the documents.

| Step | Lines | Work | Document |
|---|---|---|---|
| 1 | 355-357 | Wait until the beam is at video line 256 or below | Hardware |
| 2 | 359 | Clear the background flash | [camera-display.md](camera-display.md) |
| 3 | 362-365 | `really_dead` set and `numLives` negative: leave to the options (game over) | here |
| 4 | 368 | `CheckIfDead`: start or restart if `really_dead`, then set up of a boss set if one was asked for | here |
| 5 | 376 | `ScrollSecondPlayfield`: position of the second background | [camera-display.md](camera-display.md) |
| 6 | 377 | `ScrollScreen`: draws the new tiles, shows the picture completed in the last frame, changes buffer | same |
| 7 | 378 | `ShowColors`: colours of the visible lines. Decreases `screenLock` (31257-31266) | same |
| 8 | 379 | `Parallax` | same |
| 9 | 380 | `ShowSprites`: picture of the hero, from his state of the last frame | same |
| 10 | 381 | `SetCopperInts` | same |
| 11 | 382 | `DoWater`: water line (it rises in 7_1), wave | same |
| 12 | 383 | `DoHero`, first step | [hero.md](hero.md) |
| 13 | 385-400 | Flying cheat: adds the mouse movement to `heroX`, `heroY` | here |
| 14 | 404-419 | World 6 only: `DoHero` again, with `forceX` = 0 and `dontFlash` set, both restored afterwards | [hero.md](hero.md) |
| 15 | 421 | `CheckScreen`: camera, earthquake | [camera-display.md](camera-display.md) |
| 16 | 423 | Rewrites the end of the copper list. No effect on the game | |
| 17 | 425 | `ShowMonster`: pictures of the swamp boss, smoothing of the neck of the dragon boss | [bosses.md](bosses.md) |
| 18 | 426 | `DoGegner`: repairs the background, creates the objects that come near, draws, removes the far ones | [objects.md](objects.md) |
| 19 | 427 | `CheckKeys`: I, pause, cheats | here |
| 20 | 428 | `ShowValue`: empty in the shipped game | |
| 21 | 430-437 | World 6 only, and only when the screen is not black: wait until `vblCounter` is at least 2 | Hardware |
| 22 | 441-470 | Cheat mode only: processor time, single step | here |
| 23 | 472-474 | Wait until the beam is above line 256 | Hardware |
| 24 | 476 | `vblCounter` = 0 | |
| 25 | 479-480 | `loadExtro` set: leave to the options, which start the extro | here |
| 26 | 483-528 | ESC: quit dialogue | here |

### Inside `DoHero`

Only the order that other documents need. Details: [hero.md](hero.md).

1. Ride, world 6 with a boss set, airship: ground line of the mount and hover (25926-25961). Hover targets are random.
2. `MoveGegner` (25969): all objects move, in the order of their slots. They see the hero as the last step left him, and the
   contact flags of the last step.
3. Flying cheat: end of the step (25975).
4. `eaten` not 0: see "Death". End of the step.
5. Water and lava (26014-26047).
6. `dead` not 0: countdown, no joystick (26055-26067).
7. Otherwise `happy` and `happyRequest` (26075-26113), no joystick while the pose lasts.
8. Otherwise the joystick is read (26121-26154).
9. Movement, ground, attacks, animation, then collisions with the objects (26218-27395).

Consequences: an object reacts one step after the contact was found. A death found by the collisions or the ground of step s
starts to count down in step s + 1. Lava is tested before the countdown (26014-26064), so a death by lava counts its first unit
in step s itself: one step less in the table of "Death".

### Length of a frame

A frame starts at video line 256 and the next one can start at line 256 of the next video frame.

| Work of the frame ends | Duration |
|---|---|
| Before line 256 of the next video frame | 1 video frame |
| Between line 256 and the last line of that video frame | 2 video frames: step 23 waits for the top, step 1 for line 256 |
| Later | Up to the next line 256 |

- A late frame is never caught up. Nothing in the loop counts the missed video frames, so **game time stretches**, it does not
  skip.
- World 6: step 21 waits for the second video frame. A frame lasts 2 video frames, more if it is late. Two steps in two video
  frames: the hero and the objects keep 50 steps per second, the camera and the display have 25.
- World 6 with a black screen: step 21 is skipped (434-435), because the counter only moves when the display runs. The frames
  with `screenLock` > 0 before the decrease last 1 video frame there.
- The music and `timer_counter` follow another clock and do not wait for the game. See "Hardware".

## Random numbers

### The generator

`Random` (89-93) gives the low byte of `d2` = `H` xor `V`.

| Part | Value |
|---|---|
| `H` | Horizontal position of the beam, 0 to 226, changes every 0.28 microsecond |
| `V` | Bit 8 of the beam line: 1 from line 256 down, else 0. On ECS and AGA machines other bits of that register are 0 in PAL |

There is no seed. Results above 227 never come. The high byte of `d2` keeps what it held: every use masks it.

### All uses

`r` is the result. "Range" is what the code can produce.

| Line | Routine | Purpose | Range |
|---|---|---|---|
| 8958 | `Mampfer` (created) | Counter before it opens: (r and 255) + 50. It opens one step after 0 | 50 to 277 |
| 8996 | `MoveMampfer` | Same, after each opening | 50 to 277 |
| 9148 | `DeadExplosion` | Pitch of the small explosion: + (r and 3) - 2. Not in world 6 | -2 to 1 |
| 9943 | `DestroyedPart` | Life of a piece of debris: (r and 15) + 16 | 16 to 31 steps |
| 9953 | `DestroyedPart` | Its vertical speed: (r and 3) - 2 | -2 to 1 pixels per step |
| 10428 | `MoveShot` | Homing shot, aim: `heroY` + (r and 127) - 64 - 30 | |
| 10436 | `MoveShot` | Homing shot, aim: `heroX` + (r and 127) - 64 + 16 | |
| 15660 | `MoveBoss1_1` | Boss 1 on the ground: bit 0 set = takes off again, clear = egg | 2 choices |
| 15763 | `MoveBoss1_1` | Hover target x: (r and 63) - 32. Drawn again until it differs from the position | -32 to 31 |
| 15777 | `MoveBoss1_1` | Hover target y: (r and 31) - 16. Same | -16 to 15 |
| 18829 | `MoveLaser` | Counter between two sparks: (r and 3) + 3, spark one step after 0. **Only on a 68020 or better** | 3 to 6, so 4 to 7 steps |
| 21695 | `MoveDracheHead` | Steps before the next beam: (r and 127) + 50 | 50 to 177 |
| 21837 | `MoveDracheHead` | Drift target x: (r and 127) - 64 | -64 to 63 |
| 21856 | `MoveDracheHead` | Drift target y: same | -64 to 63 |
| 25948 | `DoHero` | Hover target of the airship and of the dragon boss stage, when the last one is reached: r and 63 | 0 to 63 |

The uses at 16342 and 16359 are not in the game: the code has the generator below instead.

Three places read the beam without the macro, two of them with the line counter `T` of a timer chip (low byte of a count of
video lines):

| Line | Routine | Purpose |
|---|---|---|
| 27914 | `WackelGenerator` | Wobble at an edge. q = (H xor T). Bit 0 of q: 0 = next picture, 1 = previous one, turned round at the ends 0 and 3. Counter = (bits 1-3 of q) + 7, next change one step after it reaches 0, so 8 to 15 steps later |
| 29485 | `DoWabbeln` | Speed of the shimmer under water: 7 + (H and 1), at each end of the sine |
| 29512 | `DoWabbeln` | Strength of the shimmer: ((T x H) and 4095) + 4097 |

A second generator, `get_random` (20353-20359), is a normal one:

- State: one word, 17 when the program starts, never set again.
- p = state x 53527 (unsigned, 32 bits). New state = low word of p. Result = (p >> 8) and 32767, logical shift.
- Used by `BossExplosion` (16344: big or not, and x, 16361: y) and `InitB7Ball` (21256).

### Portable proposal

1. One interface with a method per source: `beam()` for `Random`, `column()` for H alone, `lines()` for T, and `sequence()` for
   `get_random`, which is ported exactly.
2. In play, `beam()` returns a uniform number from 0 to 226. `DoHero` nearly always runs with the beam above line 256, where `V`
   is 0. A generator over 0 to 255 is wrong: with the mask 127, the values 0 to 98 come twice as often as 99 to 127.
   Bit 0 of the beam column is free: the captures hold both values for 8958, 9148, 29485 and 29512 (captures, 2026-12-17).
3. For the traces, the results of the original are recorded in the order of the calls, with the line of the call, and played
   back by the same interface. The number and the order of the calls are then checked too.

## Constants and tables

### New game and difficulty

Written when the options return 0 and `numLives` is not negative (1201-1221).

| Value | Normal | Hard | Lionhard |
|---|---|---|---|
| `hitPoints`, `maxHitPoints` | 4 | 3 | 3 |
| `credits` | 6 | 3 | 3 |
| `numLives` | 2, so 3 attempts | 2 | 2 |
| `sword`, `numCrystals`, `amulett` | 1, 0, no | same | same |
| Map and objects | `.MAP`, `.GEG` | `.HMA`, `.HGE` | as Hard |
| Strength of the hero | x `sword` | same | x `sword`, then halved (27537-27540), except the leg sweep |
| First stage | 1 | 1 | 1 |

Stages 1_e, 6_e and 7_2 have one version for all the difficulties (2457-2458, 2771-2782).

During the game: 100 crystals give one heart more to the maximum, 8 at most, and do not fill it (8388-8396). An extra life adds
1 without limit (8562).

### Stage script

30 bytes per stage (33318-33432). Order in the table = order in the script.

| Stage | World_level | Flags | Disk | Explosion big, small | To destroy, debris | Cap | Stars | Swing: chain, ball, end, platform |
|---|---|---|---|---|---|---|---|---|
| 1 | 1_1 | dual, water, moon, interlace, picture | 2 | 13, 14 | 17, 19 | 34 | 35 | 0, 0, 0, 0 |
| 2 | 2_1 | special | 2 | 2, 1 | -1, -1 | -1 | 12 | 0, 0, 0, 0 |
| 3 | 1_2 | dual, water, moon | 2 | 13, 14 | 17, 19 | 34 | 35 | 0, 0, 0, 0 |
| 4 | 2_2 | special | 2 | 2, 1 | -1, -1 | -1 | 12 | 0, 0, 0, 0 |
| 5 | 1_3 | dual, water, moon | 2 | 13, 14 | 17, 19 | 34 | 35 | 0, 0, 0, 0 |
| 6 | 3_1 | water, interlace, picture | 3 | 6, 7 | 30, 31 | 11 | 36 | 25, 26, 27, 33 |
| 7 | 3_2 | water | 3 | 6, 7 | 30, 31 | 11 | 36 | 25, 26, 27, 33 |
| 8 | 3_3 | water | 3 | 6, 7 | 30, 31 | 11 | 36 | 25, 26, 27, 33 |
| 9 | 4_1 | dual, water, moon, interlace, volcano, picture | 3 | 33, 32 | 1, 1 | -1 | 28 | 0, 0, 0, 0 |
| 10 | 5_1 | interlace, ride, picture | 4 | 3, 2 | 1, 1 | -1 | 9 | 13, 15, 14, 16 |
| 11 | 6_1 | picture | 4 | 9, 10 | 1, 1 | -1 | 1 | 0, 0, 0, 0 |
| 12 | 7_1 | water, picture | 3 | 12, 13 | 1, 1 | -1 | 18 | 4, 6, 5, 17 |
| 13 | 7_2 | water | 4 | 16, 17 | 1, 1 | -1 | 18 | 4, 6, 5, 17 |
| 14 | 8_1 | water, interlace | 2 | 14, 13 | 1, 1 | 3 | 15 | 6, 7, 8, 9 |

Numbers are enemy types of the `.NMY` of the world. -1 and the zeros of the swings stand for "none".

Six bytes per stage are blitter modes for the hit flash, two sets of three planes: 10, 10, 250, 10, 10, 10. Stages 2 and 4 have
six planes: 10, 250, 10, 10, 10, 250. 10 clears the object in the plane, 250 fills it.

| Flag | Effect at load (2355-2389) |
|---|---|
| dual | Second, independent background |
| water | Water display. Without it `DoWater` does nothing |
| interlace | `interlace` = 0: the sky alternates two colour lists. Without it 2: it does not |
| moon, special | Moon; display of world 2, without colour lists |
| volcano | Background of 4_1 |
| ride | Mount, and the second background too |
| picture | Picture and text while loading. Not shown in 4_1 when the amulet is owned (2367-2372) |

One value is not in the script: the enemy type of the pod shot is 22, and 29 in world 5 (2315, 2392-2395).

### Order of the stages

| From | Event | To |
|---|---|---|
| 1 (1_1) | Exit point, parameter -2 | 2 (2_1) |
| 2 (2_1) | Exit point, -3 | 3 (1_2) |
| 3 (1_2) | Exit point, -4 | 4 (2_2) |
| 4 (2_2) | Exit point, -5 | 5 (1_3) |
| 5 (1_3) | Boss point, 7777, hero not in the air | Boss set 1_e, same stage |
| 5, boss set | Boss 1 dead: pose of 200 steps, then 6 (15631) | 6 (3_1) |
| 6 (3_1) | Exit point, -7 | 7 (3_2) |
| 7 (3_2) | Exit point, -8 | 8 (3_3) |
| 8 (3_3) | Exit point, -9 | 9 (4_1) |
| 9 (4_1) | Secret point, -8888, amulet not owned | 14 (8_1) |
| 14 (8_1) | Amulet taken: pose of 350 steps, then 9 (8334) | 9 (4_1), loaded again |
| 9 (4_1) | Point 5555, or the boss created: second part of the stage, no loading of files | same |
| 9 (4_1) | Boss 4 dead: 200 steps, then 10 (17418) | 10 (5_1) |
| 10 (5_1) | Boss point, 7777 | Airship 5_e, same stage |
| 10, airship | The steersman dead: 150 steps, then 11 (19164) | 11 (6_1) |
| 11 (6_1) | Boss point, 7777 | Boss set 6_e, same stage |
| 11, boss set | Metal dragon dead: 200 steps, then 12 (22360) | 12 (7_1) |
| 12 (7_1) | Exit point, -13 | 13 (7_2) |
| 13 (7_2) | Boss 7 dead: 400 steps, then -1 (19709) | Extro, then the title menu |

The stage after an exit point with parameter -n is stage n (9342-9348).

## Events

### Load of a stage

Done by `CheckIfDead` when `really_dead` and `loadLevel` are set (3334-3365).

1. Screen off, music and sound off.
2. `monster_init`, `monster`, the fake background of boss 1 and `vulcanoMonster` off. `enemyHitPoints` = -1. `heroCenter` = 152.
   `fakeGround` = 65535, which means none (unsigned).
3. `LoadLevel` (2312-2747):
   1. Map header: entry 2 x (stage - 1), + 1 when `difficulty` is not 0, then the script entry and its flags.
   2. Picture stages: picture and text fade in, files are loaded, then the game **waits for the fire button**, and all fades
      out. Frames: [hud-text.md](hud-text.md).
   3. Files, in the order of [formats/stage.md](../formats/stage.md). Stage 10 also loads the map and the objects of the
      airship, stage 9 the music of boss 1.
   4. `InitLevel` (6177-6616): colours of the sword, effects of the world, ground map, links between objects, start point,
      sectors. Flags "exists" and "dead" of all the objects cleared. Scroll limits: left 0, right `mapWidth` x 16 - 304, top 0,
      bottom `mapHeight` x 16 - 224.
   5. Music: song 0, song 1 in 7_2 (2828-2848).
4. Water line (`InitWater`, 6145-6173), in pixels of the map:

   | Stage | Water line | `waterHeight` |
   |---|---|---|
   | Any | `mapHeight` x 16 - 48 | 3 |
   | World 3 | `mapHeight` x 16 - 128 | 1 |
   | 4_1 | `mapHeight` x 16 - 46 | 5 |
   | 7_2, lava | `mapHeight` x 16 | 5 |

5. Horizontal cage 0 to 32767. `forceX`, the speed of the forced scrolling, 0. Ride: `forceX` = 3 pixels per frame, `heroCenter`
   = 144.
6. Continues with the start below.

The ride has a map of 20 rows, placed at rows 83 to 102 of a map of 103 rows: objects move down by 1328 pixels (6339-6362) and
`mapHeight` becomes 103 (6573). The airship has all the 103 rows.

### Start and restart

Done at each `really_dead`, with or without load (3367-3490).

1. Screen off: `screenLock` = 10.
2. World 6: `startScreenY` = 0, `forceX` = 1 pixel per frame, `fakeGround` = `mapHeight` x 16 - 128.
3. Forced scrolling on (`dir_flag`) in world 6 and on the ride before the airship, else off. `currForceX` = `forceX`.
4. Screen, background and boss background positions = `startScreenX`, `startScreenY`.
5. Hero: looks to the right, every other bit of `state` cleared, `speedX`, `speedY` = 0, not frozen, not hit, not eaten, not
   riding, not flying. `stage` (the picture) = 11, standing. `hitPoints` = `maxHitPoints`.
6. `dead`, `happy`, `happyRequest`, `loadAfterHappy`, `landed`, hover and fire balls = 0.
7. World 7 only: water line = `mapHeight` x 16 - 48 in 7_1 and x 16 in 7_2, where boss 7 is also set up again. `waterClimbSpeed`
   = 50, which is 50 x 536 / 65536 = 0.409 pixel per frame in 7_1.
8. World 7, and ride before the airship: flags "exists" and "dead" of all the objects cleared. Everything is back, pickups
   included.
9. Display set up. `heroX` = `screenX` + 144, `heroY` = `screenY` + 152 (29917-29922), then `CheckScreen` once, which clamps the
   screen to the scroll limits but not the hero.
10. Ground: searched at x = `heroX` + 8, from the row of `heroY` down, 21 rows (`EnemyGroundCheck`,
    [collisions.md](collisions.md)). `heroY` = the smaller of the result and `fakeGround`, unsigned. No ground gives 65535. So
    `heroY` can also go up, to the top of the tile row it was in.
11. Restart without load only: the objects on screen are removed and may come back (6629-6646), then 26 video frames of wait
    (3474-3476).
12. Wait for line 256. `loadLevel` = 0. The last key is forgotten.
13. World 6: the dragon of the hero is created (3485-3489).

Then, in the same call (3492-3515), a boss set that is already loaded is set up again by its short routine: the cage, the forced
speed, and boss 1. `really_dead` = 0, and the frame goes on with step 5 of the list.

#### What is kept

| Value | Death | Stage change | Continue | New game |
|---|---|---|---|---|
| Lives | -1 | kept | 2 | 2 |
| Hearts | full | full | full | 4 or 3 |
| Maximum of hearts, sword, amulet | kept | kept | kept | reset |
| Crystals | kept | kept | 0 | 0 |
| Checkpoint | kept | start of the stage | start of the stage, kept in boss parts | start of the stage |
| Killed enemies, taken pickups, used checkpoints | kept, see step 8 for the exceptions | new | as a death | new |
| `enemyHitPoints` | kept | -1 | kept | -1 |
| Water line, `waterHeight` | kept, but in world 7 | new | kept, but in world 7 | new |

Values never written by a start, so they go on from the last life: `jump_power`, `fight`, `fightType`, `ground`, `climbCount`,
the swing and wobble counters, `spec_flags`, `earthquake`, `waveCounter`, `waterSpeed`, `show_wave`, the interlace toggle, the
buffer toggles `screen` and `flag`. `heroCenter`, the cage and `forceX` are only written at a load, in world 6, or by a boss
set.

### Start position and checkpoints

**Start of the stage** (`SearchStartPoint`, 6442-6478), at a load and at a continue, not while `monster` or `vulcanoMonster` is
set:

1. Start screen = 0, 0.
2. For each object record of the stage whose first parameter is 9999: start screen = its x - 150, y - 150. In stage 9 with the
   amulet the value searched is -8888. If several records match, the last one wins.

So the hero stands at x - 6, on the ground under y + 2.

Stages without such a record start from screen 0, 0: 6_1, 7_2, and **2_2 in Hard and Lionhard**, whose record has the parameter
16 instead of 9999 (record 1 of `2_2.HGE`). There the hero starts at x = 144 instead of 170, on the same ground.

**Checkpoint** (`RevivePoint`, 9259-9426): an invisible object, the start record included. It acts when

- the hero touched it in the last step, or, in world 6, `heroX` >= its x (unsigned);
- and the frame draws in the upper one of the two screen buffers (9294-9302). The buffers alternate, so this is true every
  second frame.

| First parameter | Action |
|---|---|
| 0 and up | Start screen = its position - 150 on both axes. Then see 5555 and 7777 |
| 5555 | Same, and stage 9 changes to its boss part: boss music, no second background, no water, no moon |
| 7777 | Same, and `monster` is set: the boss set is loaded in step 4 of the next frame. In world 1 only when the hero is not in the air (9401-9411), else it waits, with the start screen already written at each try |
| -8888 | Without the amulet: stage 14. With it: plain checkpoint |
| -9999 | Water line = `mapHeight` x 16 - 48, `waterHeight` = 3. No checkpoint |
| -9998 | Water line = `mapHeight` x 16 - 128, `waterHeight` = 1, `waveCounter` = 128. No checkpoint |
| Other negative, -n | Stage n: `really_dead` and `loadLevel` set. No happy pose |

It then disappears and, as its "exists" flag stays, does not come back until the flags are cleared. So each checkpoint works
once, and the current one is the **last touched**, not the farthest. Walking back to an unused one moves the restart back.

### Boss sets

When `monster` is set and `monster_init` is not (3493-3512), in step 4 of the frame after the contact:

| World | What is loaded | Then |
|---|---|---|
| 1 | `1_e` files, header entry 28 | Boss 1 created, [bosses.md](bosses.md) |
| 5 | Nothing from disk: the map and the objects of the airship are already there, header entry 29 | Cage 16 to (`mapWidth` - 3) x 16, `forceX` = 0.5. It only acts while the hero sits on his mount: on the deck the screen follows him ([hero.md](hero.md), world 5) |
| 6 | `6_e` files, header entry 30 | Start screen x = 0, dragon created, **`DoHero` is called 4 times** (3592-3594), cage 16 to (`mapWidth` - 2) x 16, `forceX` = 1 |

The music stops and starts again when files are loaded. The hero keeps his place on the screen. `monster_init` is then set, and
the frame goes on. These calls do not turn the screen black and do not touch lives, hearts or `dead`.

### Death

`HeroDead` (4175-4198), from a hit that takes the last heart, a deadly tile, or the sequence "eaten":

1. Nothing if `dead` is not 0 already.
2. `hitPoints` = `maxHitPoints`. The panel is not redrawn.
3. `numLives` - 1, except in cheat mode.
4. `dead` = 75, invincibility ended. Sound 13, except when `eaten`.

Then, with s the step that called it:

| Step | What happens |
|---|---|
| s + 1 to s + 75 | `dead` goes down by 1 per step, the joystick is ignored |
| s + 26 | `dead` = 49: `freeze` is set, the hero does not move any more. The objects go on |
| s + 75 | `dead` = 0: `really_dead` is set. The frame is finished as usual |
| Next frame | Step 3: game over if `numLives` is negative. Else step 4: restart |

In world 6 two steps are made per frame, so the death lasts 38 frames or 37, with the same duration.

**Eaten or drowned** (25983-26002, 26037-26047). `eaten` = 1 in step s, from a plant in `MoveGegner` or from the water test. In
the same step and the next ones the rest of `DoHero` is skipped after `MoveGegner`:

1. Picture from the old value of `eaten`: 1 to 9 = 103, 10 to 19 = 104, then 105. Looks to the right. Invincibility ended.
2. `eaten` + 1. At 50, that is in step s + 48: `HeroDead` and `really_dead`. There is no countdown of 75.

A hero who is already dying and falls into the water gets the 49 steps of this sequence instead of the rest of the countdown,
and loses one life only.

### The 43 black frames of a lost life

Measured on the A500 of the recordings. Without a load, they are:

| Part | Video frames | Nature |
|---|---|---|
| Three waits for the next video frame (3322 in 3369, 29722 and 29727) | 3 | Synchronisation |
| Drawing of three full screens, sprites, colours (29747-29794) | about 4 | Time of the machine |
| Fixed wait (3474-3476) | 26 | Rule |
| Frames with `screenLock` > 0 | 10 | Rule. **The game already runs** |
| Sum | 39 + about 4 | |

The 10 last ones are 10 real frames: the hero can be moved, the objects move, the keys work, the counters count. What the player
sees first is the state after these 10 frames, plus the normal delay of the display. The objects that are on the screen at the
start are created in these frames (`initFlag`). The music is not stopped by a restart.

A port keeps the rule: 29 black video frames without game, then 10 game frames in black. Nothing is needed for the 4 frames of
drawing.

Checked on `media/videos/play/3_3.mp4`: both deaths give exactly 43 black frames (5452 to 5494 and 9385 to 9427). The very first
picture after the black is shown about 8 pixels too far to the right for one frame (`3_2.mp4` 5171, `3_3.mp4` 5495 and 9428,
`5.mp4` 13122), and in the ride one frame inside the black shows the sky colours alone (`5.mp4` 13112). Both are defects of the
display of the machine, not rules: a port does not reproduce them.

After a load the sequence is the same without the 26 frames. The load itself is a time of the machine, the picture with its fire
button is a rule.

### End of a stage

By a boss or the amulet: `happyRequest` = length, `loadAfterHappy` = stage or -1. Then in `DoHero`, when the hero is neither
eaten nor dead:

1. The pose starts in the first step where the hero is not in the air and `landed` is 0 (26081-26085). Until then he is
   controlled as usual, the damage of objects is off (28312), and he does not collide with walls, ceilings and ropes (26642).
2. `happy` = length, and it goes down by 1 in the same step: the pose lasts exactly that number of steps, the first one
   included. Picture 108, looks to the right (27388-27392).
3. In the step where `happy` reaches 0:
   - `loadAfterHappy` = 0: nothing, the joystick works again in the next step;
   - positive: stage = that number, `really_dead` and `loadLevel` set, so the next frame loads it;
   - negative: `loadExtro` set. Step 25 of the same frame leaves the loop.

By an exit point: no pose. The frame is finished and the next one loads.

### Game over and continue

1. Step 3 finds `really_dead` with `numLives` = -1. The screen goes black, objects removed, sound off (533-540).
2. The options program gets the number of credits, then `credits` - 1 (1091-1092).

| `credits` before | Shown | Then |
|---|---|---|
| 0 | Game over, until the fire button | Title menu. The next start is a new game |
| 1 and up | Continue, 20 seconds | Yes: below. No, or time over: title menu. The credit is spent in both cases |

3. Yes (1152-1221): crystals 0, lives 2, start position searched again (not in the boss parts), music from its beginning (song 1
   in 7_2), then a **restart without load**. Nothing of the stage is reset: killed enemies, taken pickups, used checkpoints,
   water line and hit points of the boss stay as they were. As a used checkpoint does not come back, a death after a continue
   leads to the start of the stage, or to a checkpoint not used before. So after a YES the hero stands at the start record of
   the stage (1170, `SearchStartPoint`), the checkpoints he passed are gone for the rest of the stage, and those he has not
   touched yet still work.

### Pause

Key P in step 19, code 25 (5886-5895, 5806-5863).

- In stages with water the key waits, up to one frame, for a frame without the wave (`show_wave` = 0).
- "PAUSE" replaces the hearts. Its colour changes every 11 video frames. The game stands still inside `CheckKeys`, the music
  goes on.
- The pause ends with any key or the fire button of port 2. The hearts are drawn again and the key is forgotten. The same frame
  then finishes.
- A hero who was kneeling when the pause began can press CTRL without ending it: see [Cheat mode](#cheat-mode).

### Quit

Key ESC in step 26, code 69. Same rule for the wave. "OK TO QUIT?", with the same flashing. ESC again: black screen, title menu,
game lost. Any other key or the fire button: the game goes on. The music goes on during the question.

### Keys

| Key | Code | Always | Cheat mode |
|---|---|---|---|
| I | 23 | Switches the alternating sky (`interlace` xor 2). A load sets it again | same |
| P | 25 | Pause | same |
| ESC | 69 | Quit | same |
| 5 | 5 | | Pose of 100 steps, then the extro |
| F1 to F10 | 80 to 89 | | Stages 1 to 10 |
| 1 to 4 | 1 to 4 | | Stages 11 to 14 |
| 6 to 9 | 6 to 9 | | Nothing to load: see "Edge cases" |
| Cursor up, down | 76, 77 | | Number of the test sound - 1, + 1 |
| S | 33 | | Plays the test sound |
| CTRL | 99 | | Flying: the mouse moves the hero, see below |
| Space | 64 | | Four white flashes in the border at the end of the work of a frame |
| HELP | 95 | | Second button for the jump on, off (`sega`) |
| Return | 68 | | Earthquake of 16 frames |
| Enter (keypad) | 67 | | Switches a value display that the shipped game does not have. Every second time the hearts are drawn again |
| Del (keypad, code 60), X (50) | | | Switches without effect in the shipped game |
| D | 34 | | Kills the hero, without losing a life |
| M | 55 | | Music off, on from its beginning |
| Right mouse button | | | Single step on, off |

### Cheat mode

The keys of the column "Cheat mode" above only work once it is on.

**To switch the cheat mode on**: kneel, press P, hold CTRL, press HELP (5819-5843). Conditions: the hero is in the kneeling
state when the pause starts, and CTRL is still held. Releasing CTRL first ends the pause. The screen shakes for 16 frames. The
same keys switch it off.

Only the key CTRL counts there, code 99, not the fire button of the joystick (5822-5831), and HELP has code 95 (5834). On a
modern keyboard HELP is Page Down, which is how WinUAE maps it. The sequence of the owner on the emulator: down, P, then the
action key held with Page Down. It works because the action key of his keyboard joystick is a Ctrl key. A port needs its own
keys: Page Down for HELP is the natural choice.

Checked on `media/videos/play/cheats.mp4` (stage 8_1, mode switched on, then off): "PAUSE" in the place of the hearts while the
hero kneels, then the pause ends and the screen shakes, at frames 76 to 86 and again at 379 to 389. Both times the picture moves
for 11 frames, vertically by 3, -3, -3, 2, 2, -2, -2, 1, 1, -1, -1 pixels of the camera: the table of the earthquake of
[camera-display.md](camera-display.md), value by value. Nothing else shows that the mode changed.

**Effects of the cheat mode**: no life is lost (4183), the keys above work, and the mouse button. Damage is the same.

**Jump to a stage**: the screen turns black and the sound stops at once, then the game waits until the key is released
(5935-5937). The next frame loads the stage. Sword, amulet, crystals and lives are kept.

**Flying**: the hero moves by the change of the mouse counters, signed 8 bits, between step 12 and step 15. `DoHero` only moves
the objects then (25975). Pressing CTRL again ends it.

**Single step**: in step 22 the game waits for a click (press and release) of the left mouse button per frame. ESC lets it run
without a click, and opens the quit dialogue. The right button switches the mode on and off.

## Edge cases

1. **Dying at the exit.** The countdown writes `really_dead` at each step: 0 until the last one (26059). An exit point touched
   while dying sets `loadLevel` and the next stage, and its `really_dead` is overwritten in the same step. The next stage is
   loaded when the countdown ends. The life is lost all the same. If it was the last one, the continue loads the next stage.
2. **Dying with boss 1.** A dying boss 1 that finds `dead` = 2 sets stage 6 and `loadLevel` (15713-15718). By rule 1, the load
   comes two steps later. So killing it and dying does not force a new fight.
3. **Dying with another boss.** `happyRequest` and `loadAfterHappy` are cleared by the restart, so the end of the stage is lost
   if the hero dies before his pose. The pose itself clears `dead` in each step it is counted (26091), but a death during the
   pose stops it, as `dead` is tested first.
4. **Hit points of boss 1 (A17).** `enemyHitPoints` is copied from the boss at each hit, also when negative. Created again after
   a death, the boss takes it only when it is 0 or more (15193-15196). So yes: with negative hit points it has its first value
   again, which is **59**. With exactly 0 it keeps 0.
5. **Continue on the ride.** The continue sets `mapHeight` to 20 (1161-1166), and no load follows to make it 103 again. By the
   code the bottom scroll limit becomes 96 and `fakeGround` 240, while the stage is at rows 83 to 102. The screen then shows
   memory before the map. Only before the airship. To be seen in an emulator, see "Not established".
6. **Restart on the airship.** The airship has no checkpoint and does not change `startScreenX`, which is still 8426, the point
   of 5_1. The map is 224 tiles wide, so the screen is clamped to x = 3280 and the cage puts the hero at x = 3536: the right
   end, near the steersman. By the code a death there skips the rest of the airship. The metal dragon stage does it right: x = 0
   (3584).
7. **Keys 6 to 9 in cheat mode** switch off the screen and the sound, then find no stage (5939-5940). The screen comes back
   after the 10 black frames, the music only at the next load or continue.
8. **World 6, black frames.** The second step of each frame clears `initFlag` before `DoGegner` uses it (13093-13099), so
   objects do not appear inside the screen there, unlike in the other worlds.
9. **`Spinne`**, the enemy that ends the game at once (`numLives` = 0, then death, 9067-9068), is not used by any `.NMY` file.
10. **Water fraction.** The start of 7_1 writes the whole part of the water line only. The fraction of the last life stays.
11. **-1 as next stage** computes an entry before the script (26102-26106). No effect: the new game sets the pointer again.

## Hardware

| What | On the machine | Port |
|---|---|---|
| Wait for the frame | Bit 8 of the beam line. Line 256 is the bottom of the picture | A fixed step of 20 ms, 40 ms in world 6. Late steps are made later, never skipped |
| `vblCounter` | Counted by the copper interrupt that shows the hero, once per video frame, only while the display runs (31964) | Not needed |
| `timer_counter` | Timer A of CIA A: latch 14320, about 49.5 per second. Runs the music, the disk icon and the times of the intro and the extro. Started again after each load in some installations (2949-2959) | [audio.md](audio.md) |
| Waits inside a frame | Wait for the start of the next video frame: n waits last n - 1 to n video frames | n video frames |
| Keyboard | An interrupt keeps the last key pressed. It stays until a routine takes it. A second key replaces the first | Same: one variable, no queue |
| Processor | A 68020 or better sets `fastCPU` (314-315), which changes the play: debris and more small explosions (6952, 9155, 9827), sparks of the laser (18824), and the fire arc throws twice as many parts with half the pause (16889, 16917) | Values of the 68000, as in the recordings |
| Loading | Disk, unpacking, RAM disk, disk requests | None of it. Keep the picture and its fire button |

## Display between steps

| Value or event | Between two frames |
|---|---|
| Positions of the camera, the hero, the objects | Can be drawn in between. In world 6 the camera has one value per two steps |
| Start, restart, load, checkpoint restart, boss set, jump of the cheat | Never: the positions jump |
| The 10 black frames of a start | Black. The first picture after them is drawn as it is |
| Pause, quit dialogue, single step | The last picture stays |
| `dead`, `happy`, `eaten` and their pictures | Not mixed |

## Not established

| Point | What would settle it |
|---|---|
| Which of two frames a checkpoint acts in. The toggle `flag` (30370-30374) is never reset, so it depends on the number of frames since the program started and on the wrapping of the buffer | Recorded with the traces: the address of the buffer in use at the first frame. In a port either parity is as good |
| Edge cases 5 and 6, read in the code only | A continue in 5_1, and a death on the airship, in the emulator |
| Share of the 4 frames of drawing in other stages. Deduced from one measure (43) and the fixed waits (39) | A restart in world 2 (6 planes) and in world 5 |
