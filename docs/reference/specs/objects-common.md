# Common objects: platforms, pickups, walkers, explosions, generators

Line numbers are those of `sources/lion.s`. Every routine of this document is the same in the shipped binary
(asm/binary/).

## Scope

The object types of lines 7039-9990, in the order of the code. The engine that runs them (slots, activation, animation,
drawing, hit check, flash) is in [objects.md](objects.md), the ground and the hero against objects in
[collisions.md](collisions.md), the effects in [audio.md](audio.md).

Placed records, normal / hard file. Hard and Lionhard share the same file. 5_e is the airship, one file for all difficulties.

| Type | Name | Stages |
|---|---|---|
| 0 | [LinearePlatform](#type-0-linear-platform) | 1_1 20/17, 1_2 18/17, 1_3 9/9 |
| 1 | [TurningPlatform](#type-1-turning-platform) | none, no `.NMY` has it |
| 2 | [HitMePlatform](#type-2-hit-me-platform) | 1_2 9/10 |
| 3 | [Jabberwalky](#type-3-jabberwalky) | 1_1 9/13, 1_2 15/19, 1_3 5/7, 3_2 3/3, 3_3 3/3, 7_1 2/2, 8_1 4/4 |
| 4 | [MoonBug](#type-4-moon-bug) | 1_1 1/1, 1_2 8/8, 1_3 9/9, 3_1 8/11 |
| 54 | [Sword](#type-54-sword) | 1_3, 3_1, 3_2, 3_3, 8_1: 1/1 each, 5_e 1 |
| 60 | [Amulett](#type-60-amulet) | 8_1 1/1 |
| 5 | [ThalionCrystal](#type-5-crystal) | 1_1 85/85, 1_2 35/35, 1_3 50/50, 2_1 15/15, 2_2 35/35, 3_1 25/25, 3_2 40/40, 3_3 31/31, 4_1 23/23, 8_1 111/111, 5_e 30 |
| 39 | [BigPotion](#type-39-big-potion) | 1_1 1/1, 1_2 3/3, 1_3 2/2, 2_2 2/1, 3_1 1/2, 3_2 2/2, 3_3 2/3, 4_1 6/6, 7_1 1/1, 8_1 2/2, 5_e 3 |
| 38 | [SmallPotion](#type-38-small-potion) | 1_1 1/1, 1_2 7/5, 1_3 13/12, 2_1 1/1, 2_2 3/4, 3_1 3/3, 3_2 3/3, 3_3 4/5, 4_1 4/4, 5_1 4/4, 7_1 4/4, 8_1 11/7, 5_e 4 |
| 40 | [OneUp](#type-40-extra-life) | 1_1 2/2, 1_2 3/3, 1_3 5/5, 2_2 2/2, 3_1 4/4, 3_2 3/3, 3_3 4/4, 4_1 4/4, 8_1 5/5, 5_e 1 |
| 6 | [SpecialGegner](#type-6-special-object) | none, although 3_x and 4_x define it |
| 7 | [Godzilla](#type-7-godzilla) | 1_1 1/7, 1_2 7/11 |
| 8 | [Mampfer](#type-8-mampfer) | 1_1 0/3, 1_2 15/15, 1_3 11/11, 3_1 4/4, 3_2 13/13, 3_3 5/5 |
| 9 | [Spinne](#type-9-spinne) | none, no `.NMY` has it |
| 10, 11 | [Explosions](#type-10-big-explosion) | one or two of each in a corner of the map of 1_1 to 4_1, 7_1 and 8_1, the rest created by code |
| 12 | [RevivePoint](#type-12-revive-point) | 1_1 9/10, 1_2 22/22, 1_3 23/21, 2_1 5/7, 2_2 9/9, 3_1 13/16, 3_2 18/20, 3_3 21/20, 4_1 25/25, 5_1 3/3, 6_1 15/15, 7_1 2/2, 8_1 8/8, 5_e 18 |
| 13 | [Generator](#type-13-generator) | 1_1 1/2, 1_2 7/7, 1_3 5/5, 2_2 2/2, 3_1 6/8, 3_3 3/3, 4_1 6/7, 5_1 4/4, 7_1 4/4, 8_1 6/6, 5_e 7 |
| 14 | [DestroyGenerator](#type-14-destroy-generator) | 1_2 1/1, 1_3 21/21, 3_1 1/2, 3_3 7/7 |
| 15, 16 | [DestroyPart](#type-15-destroy-part), [DestroyedPart](#type-16-destroyed-part) | created by code only |

Source of the counts: `original/entities.tsv` with the types of `original/enemies.tsv`.

## State

Each object has the fields of the engine ([objects.md](objects.md)). This document uses:

| Field | Size | Meaning here |
|---|---|---|
| `geg_x`, `geg_y` | 16.16 | Position. "Whole position" is the high word, the fraction is kept by writes to the high word |
| `geg_center` | word | Middle of the hit box, computed at the end of the previous step (13221-13227) |
| `geg_bits` | bits | `WALKABLE` the hero can stand on it, `CHECKING` contact with the hero is tested, `DAMAGING` the contact hurts, `HITABLE` the sword can hit it, `FORCE_RESTORE` drawing only |
| `COLLISION`, `GOT_HIT` | bits | Set by the collision step at the end of the hero's step, so a type reads them in the **next** step |
| `geg_flags` | byte | Private flags of the type |
| `geg_var1` to `geg_var15` | words | Private variables. Two neighbours can form a long |
| `geg_hitPoints`, `geg_flash` | words | Life, flash counter |

Global variables changed here:

| Variable | Size | Changed by |
|---|---|---|
| `numCrystals`, `maxHitPoints`, `hitPoints`, `numLives`, `sword` | words | Pickups |
| `amulett` | byte, 0 or true | Amulet |
| `startScreenX`, `startScreenY` | words | Revive point |
| `scriptPointer`, `loadLevel`, `really_dead`, `monster`, `vulcanoMonster`, `storedScreenY` | | Revive point |
| `waterLine` (16.16, the high word is written), `waterHeight`, `waveCounter` | | Revive point |
| `eaten`, `sprPri` | words | Mampfer |
| `yWindow` | byte | Trembling platforms. Cleared at the start of each pass over the objects (13108) |
| `destroyFlag` | byte | Destroy generator. Cleared at the start of each pass (13109) |
| `privateBits` | long, one bit per slot | Destroy generator. Never cleared otherwise |

## Constants and tables

| Value | Meaning | Line |
|---|---|---|
| 656 | Speed factor: a parameter of 100 gives 65,600 / 65,536 = 1.00098 pixels per step | 7346, 7662, 8032, 8682 |
| $2000 | Gravity per step of type 3 and 7, 0.125 pixel | 7788, 8736 |
| $60000 | Fastest fall of type 3 and 7, 6 pixels per step | 7789-7791, 8737-8739 |

A **part** is a run of frames up to its end mark ([nmy.md](../formats/nmy.md)). "Part n" counts from 0. `MOVE` left is always
the part after `MOVE` right for types 3 and 7.

The numbers of the objects created by code come from the stage script (2346-2353, values 6864-6933):

| World | Big explosion | Small explosion | Stars | Destroy part | Destroyed part |
|---|---|---|---|---|---|
| 1 | 13 | 14 | 35 | 17 | 19 |
| 2 | 2 | 1 | 12 | | |
| 3 | 6 | 7 | 36 | 30 | 31 |
| 4 | 33 | 32 | 28 | | |
| 5 | 3 | 2 | 9 | | |
| 6 | 9 | 10 | 1 (not an explosion, no pickup in this world) | | |
| 7_1 | 12 | 13 | 18 | | |
| 7_2 | 16 | 17 | 18 | | |
| 8 | 14 | 13 | 15 | | |

In the boss stage 1_e, both explosions are 3 (3857-3858, 3896-3897). Type 14 is only placed in worlds 1 and 3.

## Each frame

`MoveGegner` is the first action of the hero's step (25969). For each occupied slot, in order, unless the initial delay runs,
it calls the routine of the type and then moves the object (13117-13232). All the sections below describe that call, named
**step**.

- A type returns a speed and a picture offset. The engine applies `position -= speed`. This document gives speeds the natural
  way: positive to the right and downwards.
- The picture offset of every type is the two signed bytes of the current frame, unless stated.
- The hero standing on an object is given by `currGegnerBits`, the number of its slot, from the ground check of the previous
  hero step. "Stands on it" means equal to the number of this slot.
- **Advance** is one call of `UpdateFramePointer` (24122-24165). It gives: *running* (0), *end of part* (-1, the frame does
  not change, and the next calls give the same) or *looped* (1).
- **Start X** is `FindChunk`: goes to the first frame of part 0 of X. If X does not exist nothing changes (639-667).
- An object created by code is placed in the same step but first runs in the next one. It is neither drawn nor tested for
  contact before its second run (initial delay -2, 6828).
- Speeds and tests below use whole steps. In stage 6_1 the hero's step, so also the step of the objects, runs twice per turn
  of the main loop (383, 417).

## Type 0: linear platform

7067-7394. Platform that visits a list of points.

| Parameter | Meaning |
|---|---|
| 1 | Speed, 100 = 1 pixel per step. Negative: the initialisation is refused (7071-7072) |
| 2, 3, 4, then 5, 6, 7... | One waypoint each: offset x, offset y from the previous point, pause in steps. Negative pause: no warning and no turn, the pause is its absolute value |

| Bit of the record flags | Meaning |
|---|---|
| 1 | Goes back through the same points (ping-pong) |
| 2 | Springs under the hero |
| 0 | Described as a soft brake, **not read** by the code |

**What the stages use**: only speed 0, one waypoint (0, 0), bit 2 set, bit 1 clear. The pause is -1 or 0 (object numbers 1 and
2 of world 1, with only `MOVE`) or 75, 150, 200 (object 10, with `MOVE`, `WARN`, `TURN`). The movement below is in the game
but never used.

### Initialisation

1. Number of waypoints N = (size of the record after parameter 1) / 6 bytes, an incomplete last one is dropped (7076-7109).
2. Start `MOVE`. Bits: `CHECKING`, `WALKABLE`. Private flags 0, spring counter 0, index 0.
3. Prepare waypoint 0, then set the pause counter to 2: the pause written for the first leg is not used the first time
   (7124-7127).

**Prepare waypoint i** (7317-7394), with (dx, dy) its offset and S the speed parameter:

- If |dy| > |dx| the main axis is y, else x (so also when equal).
- Main axis: speed = sign of its offset x S x 656, 0 when the offset is 0. Target = its offset.
- Other axis: speed = sign of its offset x trunc(S x |its offset| / |main offset|) x 656, 0 when the main offset is 0.
- Both progress counters (16.16) = 0.
- Pause counter = |pause|. Private flag 0 ("no warning") = pause is negative.

### Step

1. `WALKABLE` is cleared if the current animation is `TURN`, else set (7135-7141).
2. Advance. At the end of a part: after `TURN`, start `MOVE`. Otherwise start `TURN`, or `MOVE` if there is no `TURN`
   (7143-7154).
3. Both progress counters += the speeds (7158-7160).
4. The leg is over when the **whole part, rounded down**, of the progress of the main axis is >= target (target >= 0) or <=
   target (target < 0) (7161-7168).
5. If it is not over, the platform moves by the speeds, reversed when the index is negative (7232-7237). Go to 8.
6. If it is over, pause counter -= 1. If the result is >= 0, the speeds become 0 for good and the platform does not move
   (7170-7177). Go to 8. The progress of the step that ends the leg is thus never given to the position: the platform stops
   one step short.
7. If the result is negative, the platform does not move in this step, and:
   1. If private flag 0 is clear: start `WARN` and, if it exists, play effect 15 if visible. If the animation is now not
      `WARN`, start `TURN` (7180-7190).
   2. Next index, with i the current one (7192-7224):

      | Case | New index | Waypoint prepared |
      |---|---|---|
      | i >= 0, i + 1 < N | i + 1 | i + 1 |
      | i >= 0, i + 1 = N, ping-pong | -N | N - 1 |
      | i < 0, i + 1 < 0 | i + 1 | -(i + 1) - 1 |
      | all others | 0 | 0, and the position is set to the x, y of the record, fraction 0 |

   3. Prepare that waypoint.
8. Spring, below. It only changes the y of the picture offset, so also the box the hero stands on.

The pause counter runs while `WARN` and `TURN` play. With object 10 (`WARN` 49 frames, `TURN` 32 frames) and a pause of P: the
first warning starts in step 3, then one starts every P + 1 steps. `TURN` starts 49 steps after the warning, and the platform
cannot be walked on during the 32 steps that follow the step that started it.

### Spring

c is the spring counter (`geg_var14`), "done" is private flag 1, "bumped" is private flag 2 (7239-7304).

1. If `COLLISION` is set and the hero's head came from below (`geg_headBang`, [collisions.md](collisions.md)), bumped = true.
2. If not bumped and the hero stands on it and the animation is `WARN`, set `yWindow`: the camera then follows the hero
   vertically only outside a window of 4 pixels ([camera-display.md](camera-display.md)).
3. d = c, then:

   | Case | Action |
   |---|---|
   | Not bumped, hero not on it | done = false. If c is not 0, c -= 1 |
   | Bumped or hero on it, done | If c is not 0, c -= 1 |
   | Bumped or hero on it, not done, c = 10 | done = true, c = 9 |
   | Bumped or hero on it, not done, c not 10 | If record bit 2 is set, c += 1 |

4. Offset added to the y of the frame (8-bit sum, then sign extended), from d, the value before the change:

   | d | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
   |---|---|---|---|---|---|---|---|---|---|---|---|
   | Not bumped | 0 | 1 | 2 | 3 | 4 | 4 | 5 | 5 | 6 | 6 | 6 |
   | Bumped | -2 | -4 | -5 | -6 | -5 | -4 | -3 | -2 | -1 | 0 | 0 |

   When the bumped value is 0: bumped = false and c = 0 (7286-7293).

So the platform sinks by 6 pixels once and comes back while the hero is still on it. It only sinks again after he left it for
a step.

## Type 1: turning platform

7414-7497. Not in any stage. Parameters: 1 time between turns, 2 sectors per turn, 3 sector that cannot be walked on (-1 for
none). Initialisation: timer = parameter 1 (refused if <= 0), sector 0, start `TURN`, `WALKABLE`.

1. In `WARN`: set `yWindow` if the hero stands on it. Advance, and at the end of the part go to step 5. Otherwise: advance.
2. `WALKABLE` is set, then cleared if the sector equals parameter 3.
3. Timer -= 1. If it is >= 0, end of the step.
4. Start `WARN`. If it exists, end of the step.
5. Start `TURN`, clear `WALKABLE`, timer = parameter 1, sector += parameter 2. Below 0: + 4, else 4 and above: - 4. Skip as
   many parts as the sector.

As the timer stays negative, step 4 restarts `WARN` in each step, so a warning of several frames never ends.

## Type 2: hit-me platform

7515-7596. Turning stone of 1_2. The sword freezes it for a time and only then it can be walked on.

Parameter 1: freezing time in steps (150, once 75). Initialisation: start `TURN`, timer 0, only `HITABLE` set.

1. If the animation is `WARN` and the hero stands on it, set `yWindow`.
2. Advance. At the end of a part (only `WARN` has one): start `TURN`, set `HITABLE`, clear `WALKABLE`. Go to 6.
3. If the timer is 0, or if the animation is not `STAR` and this advance did not loop: on `GOT_HIT`, play effect 7 if visible,
   flash = 15, clear `HITABLE`, timer = parameter 1. Go to 6.
4. Otherwise, if the animation is not `STAR`: start `STAR` and set `WALKABLE`. The hit stone so finishes its turn (32 frames)
   before it stops.
5. Timer -= 1. At 0: start `WARN` and play effect 15 if visible. If there is no `WARN`, do as in 2.
6. If flash is not 0, flash -= 1, also in the step of the hit. Speed 0.

It stays walkable during `WARN` (49 frames). It has no `CHECKING`: it neither hurts nor blocks. It cannot be destroyed.

## Type 3: Jabberwalky

7623-7949. Walks between two columns and jumps over holes.

| Parameter | Meaning |
|---|---|
| 1 | Speed, 100 = 1 pixel per step |
| 2 | Other end, in tiles |
| 3, 4 | End y and hit points: **not read**. It always has 1 hit point (7667) |

| Variable | Meaning |
|---|---|
| 1-2, long | Walking speed W = parameter 1 x 656, applied in the direction |
| 5 | Phase: 0 walks, 1 crouches, 2 rises, 3 floats, 4 lands |
| 6 | Steps before the jump |
| 7-8, long | Upward speed U |
| 9 | Destination x, in pixels |
| 10 | Direction, not 0: right |
| Private flag 0 | Just jumped off |

Bits: `HITABLE`, `CHECKING`, `DAMAGING`, `FORCE_RESTORE`. Initialisation: destination = parameter 2 x 16. Direction right if
it is greater than the x of the record (unsigned), else left. Start `MOVE`, part 0 right, 1 left.

### Step

1. Hit check of [objects.md](objects.md), with no death by falling. Any hit kills: effect 7, then 5 steps of flash without
   moving, harmless to the touch, then the [end](#end-of-an-object) as explosion with effect 12. While it flashes nothing
   below runs.
2. Advance.
3. `TURN`: at the end of the part, start `MOVE` for the direction. It does not move in any step that starts in `TURN`, and the
   ground is not tested.
4. Otherwise by phase. "Ground" is `EnemyGroundCheck` of [objects.md](objects.md), B the distance to its feet (`baseLine`).

**Phase 0, walks** (7851-7895)

1. Ground at (`geg_center`, y + B - 16), 3 tiles deep. None: start a jump (below), no movement.
2. If the animation is not `MOVE`, play effect 2 if visible and start `MOVE`. Not reached in practice, phase 0 is always in
   `MOVE`.
3. Whole y = ground - B.
4. If the tile is marked damaging or deadly: explosion at once (7869-7874).
5. If the ground type is not exactly 0 (any slope, or a wall seen on either side): start a jump.
6. Phase = 0. Going right, if whole x >= destination, or going left, if whole x <= destination (unsigned): turn. Otherwise it
   moves by W.

**Turn** (7899-7916): the new destination is the x of the record, or parameter 2 x 16 if it already was the x of the record.
Direction reversed. Start `TURN`, part 0 to the left, 1 to the right. No movement.

**Start a jump** (7920-7943): just jumped off = true. Start `JUMP`, part 0 to the right, 4 to the left. Steps before the jump
= 30, or 10 if the phase was not 0 (it has just landed). Phase = 1. No movement.

**Phase 1, crouches** (7714-7782). It never moves in this phase.

1. n = counter after -1. If n > 5, nothing.
2. If n is 5 to 1: ground at x = `geg_center` + 16n (right) or - 16n (left), from y + B - 64, 8 tiles deep. If there is none,
   or if its type (3 low bits) is 6 or 7, nothing in this step. So the farthest tile is tried first. Damaging tiles are not
   refused.
3. Ground found: h = y + B - ground, height to climb, in whole pixels. Time t = trunc(1600n / (3 x parameter 1)). Then U = h /
   t + t x 4096, where h / t in 16.16 is:
   - h >= 0: trunc(h / t) x 65,536 + trunc((h mod t) x 65,536 / t);
   - h < 0: trunc(h / t) x 65,536, the fraction is lost because the second division overflows (7758-7763).
4. n = 0, nothing found: U = $28000 (2.5).
5. In 3 and 4: phase = 2, next part of `JUMP`.

**Phases 2 to 4, in the air** (7786-7847)

1. U -= $2000, not under -$60000.
2. If the phase is 2 and U <= $18000: phase 3, next part. Then, if the phase is 3 and U <= -$10000: phase 4, next part. Both
   can happen in one step.
3. If "just jumped off" is set, clear it and do not test the landing.
4. Otherwise ground at (`geg_center`, y + B - 16), 3 tiles deep. If y + B > ground (unsigned, strict): play effect 2 if
   visible, start `MOVE`, then as *walks* from point 3. So on a flat ground it walks in the same step, on a slope it crouches
   again for 10 steps.
5. Not landed: it moves by 3W in its direction and by U upwards.

## Type 4: moon bug

7976-8231. Crawls around blocks and can be walked on. In 3_1 it is a moving block.

| Parameter | Meaning |
|---|---|
| 1 | Speed. Negative: refused |
| 2 | First direction: 0 right, 1 down, 2 left, 3 up |
| 3, 4, then 5, 6... | One waypoint each: steps to move, then turn: 1 clockwise, -1 anticlockwise, 0 none |

| Bit of the record flags | Meaning |
|---|---|
| 0 | Ping-pong |
| 1 | Can be hit. No record has it |
| 2 | Cannot be walked on while it turns. Set in all the records of 3_1 |

Bits: `FORCE_RESTORE`, `WALKABLE`, and `HITABLE` with record bit 1. It never hurts. Effect 31 at the start of a quarter turn
in world 3, if visible (8155-8158).

**Prepare waypoint** (8214-8231): index k = current, or -current - 1 if it is negative. Step counter = steps of k. Start
`MOVE`, part = direction. Set `WALKABLE`.

**Half turn** (8192-8211): half turns left = 2, with record bit 2 clear `WALKABLE`, then do one half.
**One half**: half turns left -= 1, start `TURN`, part = direction, direction = (direction + 1) mod 4.

### Step

1. On `GOT_HIT`: flash = 15, clear `HITABLE`, frozen = 150. No sound, no damage.
2. If frozen is not 0: frozen -= 1. If flash is not 0, flash -= 1, and at 0 set `HITABLE` again. No movement, no animation.
   End of the step.
3. Advance.
4. In `TURN`, part not finished: no movement, end. Finished: if half turns left is not 0, do one half, end. Otherwise *next
   waypoint*.
5. Step counter -= 1. If it is >= 0, move by parameter 1 x 656 in the direction, end.
6. The leg is over. Index of its turn: j = current if current >= 0, else -current - 2. If j is negative (last leg of the way
   back): half turn, no movement, end.
7. r = turn of j, negated if current < 0. If r is 0: *next waypoint*, in the same step.
8. With record bit 2 clear `WALKABLE`. Sound of world 3. Start `TURN`, part = direction, + 4 if r is negative. Direction =
   (direction + r) mod 4. No movement.

**Next waypoint** (8084-8120), then continues with 5 in the same step unless it ended:

| Case | Action |
|---|---|
| current >= 0, current + 1 < N | current += 1, prepare it |
| current >= 0, current + 1 = N, ping-pong | current = -(N + 1), half turn, no movement, end |
| current < 0, current + 1 < 0 | current += 1, prepare it |
| all others | current = 0, direction = parameter 2, position = x, y of the record with fraction 0, prepare waypoint 0 |

A leg of n steps moves n times. A turn lasts as many steps as the part has frames, 9 for the bug and 18 for the block, without
movement. A last waypoint with turn 0 and ping-pong is the usual case of the stages.

## Pickups

Common to types 54, 60, 5, 39, 38 and 40. Initialisation: start `STAR`, bit `CHECKING` only. Step: advance (the loop has no
effect), then, if `COLLISION` is set, the effect below, the sound and the end as stars. Otherwise speed 0.

- The contact is found at the end of a hero step, the pickup happens in the next one.
- `PLAYFX`: the effect is asked for even if the object is not visible, unlike the effects of the other types.
- Stars: an object of type 11 placed at the centre of the box - 8 ([end](#end-of-an-object)). All pickups are 16 pixels wide,
  so never the big explosion.
- The record stays marked as used: the object does not come back, not even after a death, until the flags of the stage are
  cleared ([Edge cases](#edge-cases)).
- The parameters and the private flags of the records are not read, except for the sword.

### Type 54: sword

8246-8283. `sword` = parameter 1, as it is: it would also lower it. Values in the stages: 1_3 and 3_1: 2, 3_2 and 3_3: 3, 5_e
and 8_1: 4. The colours of the sword trail change at once (29610-29625). Effect 0.

### Type 60: amulet

8298-8348. In 8_1 only, at 4592,864.

1. `amulett` = true.
2. Start the song 1 of the module of the stage.
3. `happyRequest` = 350 steps, `loadAfterHappy` = 9. The hero celebrates once he stands on the ground, then stage 9 (4_1) is
   loaded (26072-26109, [game-loop.md](game-loop.md)). From the request on, enemies do not hurt him (28312).
4. The amulet appears in the panel ([hud-text.md](hud-text.md)). No sound effect.

With the amulet, 4_1 starts at the record whose parameter 1 is -8888 (6455-6478), without its loading picture (2370-2372).

### Type 5: crystal

8363-8411.

1. `numCrystals` += 1. If it is now >= 100: `numCrystals` -= 100, `maxHitPoints` += 1, at most 8. `hitPoints` does not change:
   the new heart is empty. At 8 hearts the 100 crystals are lost.
2. Effect 0.

### Type 39: big potion

8426-8464. `hitPoints` = `maxHitPoints`. Effect 3.

### Type 38: small potion

8479-8522. If `hitPoints` is not equal to `maxHitPoints`, `hitPoints` += 1. It is taken in both cases. Effect 4.

### Type 40: extra life

8537-8575. `numLives` += 1, with no limit in the code. Effect 0.

## Type 6: special object

8590-8625. Not in any stage. Bits `CHECKING`, `HITABLE`, `FORCE_RESTORE`. Step: if flash is not 0, flash -= 1. On `GOT_HIT`,
flash = 30. Advance. Speed 0. It cannot be destroyed, hurts nobody and makes no sound.

## Type 7: Godzilla

8649-8924. Heavy walker of the swamp. It turns at walls, slides down steep slopes and falls into holes.

| Parameter | Meaning |
|---|---|
| 1 | Speed, 100 = 1 pixel per step |
| 2 | First direction, not 0: right |
| 3 | Hit points. 15 in all the stages |

| Variable | Meaning |
|---|---|
| 1-2, long | Walking speed W = parameter 1 x 656, applied in the direction |
| 5-6, long | Sliding speed |
| 7-8, long | Upward speed U. **Not initialised** |
| 10 | Direction, not 0: right |

Bits and animations as type 3. In `MOVE`, `JUMP` and `SLID` the part is 0 to the right, 1 to the left. In `TURN`, 0 is to the
left, 1 to the right.

### Step

1. Hit check of [objects.md](objects.md), with the part of `JUMP` for its direction as the pose when hit. A hit takes the
   strength of the stroke: not fatal, it is pushed for 10 steps in the direction of the hero's stroke. Fatal, 5 steps of flash
   then explosion. While it flashes nothing below runs.
2. Advance.
3. `TURN`: at the end of the part, start `MOVE` for the direction. No movement.
4. `JUMP`, so it falls or was just hit (8734-8771): U -= $2000, not under -$60000. Ground at (`geg_center`, y + B - 16), 3
   tiles deep. If y + B > ground (unsigned, strict): effect 2 if visible, start `MOVE` for the direction, continue with 6.
   Otherwise it moves by W in its direction and by U upwards.
5. Any other animation: same ground test. None: *fall*.
6. g = ground - B. If g - 8 > whole y (unsigned): *fall*, so a drop of more than 8 pixels. Otherwise whole y = g.
7. Damaging or deadly tile: hit points = 0 and the hit check runs as for a hit, so effect 7 and a flash of 5 steps before the
   explosion (8775-8779). End of the step.
8. By the ground type, where "wall right" and "wall left" are the bits 8 and 9 of the result:

   | Direction | Type | Action |
   |---|---|---|
   | right | exactly 6 | slide |
   | right | exactly 7 | x -= 2, turn |
   | right | above 7, with wall right | x -= 2, turn |
   | left | exactly 7 | slide |
   | left | exactly 6 | x += 2, turn |
   | left | above 7, with wall left | x += 2, turn |
   | any | all others | walk |

**Walk** (8869-8889): if the animation is not `MOVE` (it was sliding), whole x += 2 in its direction and start `MOVE`. In all
cases it moves by W.

**Slide** (8840-8867): if the animation is not `SLID`, sliding speed = W and start `SLID`. Then sliding speed += $200, at most
$20000 (2 pixels per step), and it moves by it in its direction.

**Turn** (8893-8900): reverse the direction, start `TURN`. No movement. The 2 pixels are applied before.

**Fall** (8904-8919): U = 0, start `JUMP` for the direction. No movement in this step.

## Type 8: Mampfer

8941-9026. Plant that eats the hero who stands on it. Bit `WALKABLE` only: the touch from the side is harmless, the sword does
nothing.

Initialisation: start `STAR`, delay = random 0 to 255, + 50.

1. If the hero stands on it and `eaten` is 0: effect 13 (always), `eaten` = 1, `sprPri` = $20 on a stage with two playfields,
   else 0 (the hero is drawn behind the foreground), start `MOVE`. End of the step.
2. Delay -= 1. If it is negative: delay = random 0 to 255, + 50, and if the animation is not `MOVE`, start `MOVE` and end the
   step. So it snaps now and then.
3. Advance. If `eaten` is 0 and the part ended or looped, start `STAR` unless it is already there.

While `eaten` is not 0 a chewing plant goes on chewing. `eaten` counts up in the hero's step, which shows the hero being
swallowed and kills him when it reaches 50 (25982-26006, [hero-fight.md](hero-fight.md)).

## Type 9: Spinne

9041-9074. Not in any stage. Bit `CHECKING`. On `COLLISION`: `numLives` = 0, then the hero dies as usual, which makes it -1,
the end of the game. It has no animation step.

## End of an object

`InitStars` and `InitExplosion` (6935-7014) end an object of this document. The object is removed, its slot is free from the
next step, and a new object appears in another slot:

| Width of the box | Object | Position |
|---|---|---|
| 16 pixels or less | Stars for a pickup, small explosion for the others | (x1 + x2) / 2 - 8, (y1 + y2) / 2 - 8 |
| more | Big explosion | (x1 + x2) / 2 - 16, (y1 + y2) / 2 - 16 |

The halves are logical shifts. `InitExplosion` also plays effect 12 if the object is visible. With no free slot, nothing
appears. The `DEAD` animation that changes this path exists for no type of this document.

## Type 10: big explosion

9092-9193. No contact, no hit. `STAR` has 48 frames. Counter n = 0, remaining r = 4.

1. Advance. At the end or at a loop: removed, so in its 48th step.
2. n += 1. If n is a multiple of 8 and r is not 0:
   1. r -= 1.
   2. Not in world 6: effect 12 (always), then the note of the effect += random -2 to 1 (9147-9151). The note changes even if
      the effect was refused, see [audio.md](audio.md).
   3. Only with a 68020 or better (`fastCPU`): a small explosion, in a front slot, at (`geg_x1` + 8, `geg_y1` + 8) + offset:

      | r after -1 | 3 | 2 | 1 | 0 |
      |---|---|---|---|---|
      | Offset | -13, 6 | 10, -12 | -12, -8 | 12, 8 |

3. Speed and picture offset are 0.

So effect 12 is asked for in steps 8, 16, 24 and 32. Steps 2 to 2.3 are also used by the death of other objects, entry
`DeadExplosion` (9133), with another table.

## Type 11: small explosion

9208-9244. Also the stars. Advance, and removed at the end or at a loop. No sound of its own, no contact, speed and offset 0.
`STAR` has 40 frames for the explosions (28 in world 1, 48 in 1_e) and 32 for the stars.

## Type 12: revive point

9259-9426. Acts once when the hero touches it. Its picture is fully transparent, like those of types 13, 14 and 15.

Initialisation: start `STAR`, bit `CHECKING`.

### Conditions

1. Stage 6_1: whole `heroX` >= whole x of the object (unsigned), at any height (9282-9288). Other stages: `COLLISION`. The box
   is the picture of the object, 16 x 16 in worlds 1, 6 and 7, 32 x 32 in the others, not the area of the record.
2. The page of the screen being prepared is the one at the higher address (9294-9302). This is true in one step out of two, so
   the action can come one step later, see [Hardware](#hardware).

If a condition fails nothing happens and it tries again in the next step.

### Action, by parameter 1

| Parameter 1 | Where | Action |
|---|---|---|
| -9999 | 3_2 | Water: `waterLine` = map height in pixels - 48, `waterHeight` = 3 |
| -9998 | 3_2 hard | Water: `waterLine` = map height in pixels - 128, `waterHeight` = 1, `waveCounter` = 128 |
| -8888 without the amulet | 4_1 | Loads stage 14, the secret stage 8_1 |
| -8888 with the amulet | 4_1 | Checkpoint |
| any other negative -n | end of most stages | Loads stage number n of the script, 1 = 1_1 |
| 5555 | 4_1, a row before the boss | Checkpoint, then the start of the volcano fight |
| 7777 | 1_3, 5_1, 6_1 | Checkpoint, then the start of the boss part |
| all others (0, 9999, 1, 16, 20, 37, 100) | everywhere | Checkpoint |

Except in the case "waits" below, the object is then removed.

**Loading** (9331-9352): `scriptPointer` = script + (n - 1) x 30 bytes, `really_dead` and `loadLevel` = true. The next turn of
the main loop loads it (3333-3353). No life is lost. Unlike after a boss, the hero does not celebrate.

**Checkpoint** (9354-9359): `startScreenX` = whole x - 150, `startScreenY` = whole y - 150, not limited. After a death the
screen starts there, and the hero at screen + 144, + 152, then set on the ground (3401, 3457-3466, 29917-29922). The last
point touched counts, whatever the order. In 6_1 `startScreenY` is cleared at each restart (3372-3374).

**Secret stage**: the record is at 9264,688 of 4_1. Without the amulet, touching it is the entry to 8_1. The amulet there
leads back to 4_1, where the same record is now the start and a checkpoint. The hero cannot enter twice.

**5555** (9361-9393): `vulcanoMonster` = true. If the stage still has two playfields: stop the music, start the second module
with its effects, turn off the second playfield, the water and the moon, and make the first 17 entries of the sky list black.
The following records of the row only move the checkpoint.

**7777** (9395-9413): `storedScreenY` = `screenY`. In worlds other than 1: `monster` = true. In world 1: only if the hero is
not in the air. If he is, the object **waits**: it stays, with the checkpoint already set, and tries again. Rest in
[bosses.md](bosses.md) and [game-loop.md](game-loop.md).

### Start of a stage

The start is the x, y of the record with 9999 (or -8888 in world 4 with the amulet), minus 150 on both axes (6442-6478). Any
type of record would do. **2_2 hard has no such record**: its first one, at 176,224, has 16. `startScreenX` and `startScreenY`
were cleared before the search (6450), so the stage starts with the screen at 0,0 and the hero at x 144. The record then works
as a checkpoint.

## Type 13: generator

9447-9520. Creates copies of its attached record.

| Parameter | Meaning |
|---|---|
| 1 | Number to create |
| 2 | Steps between two attempts |

| Bit of the record flags | Meaning |
|---|---|
| 0 | Removed once all are created |
| 1 | Creates even if the place is on the screen |

Initialisation: start `STAR`, no bits, remaining = parameter 1, delay = 1.

1. Delay -= 1. If it is not 0, nothing. So the first attempt is in its first step.
2. Delay = parameter 2. With 0, the next attempt is 65,536 steps later: one attempt only.
3. If remaining <= 0 or there is no attached record, nothing.
4. If parameter 1 is exactly 1 and the attached record is marked `ALREADY_INITIALIZED`, nothing.
5. Create the object of the attached record at its own x, y. Refused without record bit 1 if the area of the attached record
   overlaps the screen (21 x 14 tiles, borders included, not tested in the first step after a start, 13093-13097), and refused
   in all cases when no slot is free.
6. If created: remaining -= 1, and at 0 with record bit 0, the generator is removed. A refused attempt does not count.

Creation by a generator does not set `ALREADY_INITIALIZED` (6727-6851). Point 4 thus only matters for attached records without
`GENERATED_ONLY`, which the engine activates together with the generator (24744-24762): those of 3_3 and the two type 61 of
8_1. They are created again only after their own flag was cleared, when they left the window, and not after they were
destroyed.

A generator that leaves its window and comes back starts again with its full number, unless it was removed by record bit 0.
The initial delay of the generator, up to 600 steps in 7_1, is counted by the engine before the first step.

## Type 14: destroy generator

9535-9712. Invisible. Keeps one [destroy part](#type-15-destroy-part) on each destructible tile near the hero. Several can be
active: only the first in slot order works in a step (`destroyFlag`). Its position has no meaning beyond its window.

1. Remember its own picture for the parts.
2. Area: 4 columns from (`heroX` - 6) rounded down to 16, and 7 rows from (`heroY` + 16) rounded down to 16, upwards. List the
   tiles whose map word has bit 15 (`DESTRUCTABLE_ELEMENT`), from the bottom row up, left to right.
3. For each slot marked in `privateBits`, in slot order: if its whole x, y is in the list, take it out of the list. Otherwise
   unmark it and set its `geg_var3` to 1, which removes a part the next time it runs.
4. Create a part for each tile that is left, with the box (x + 4, y + 4) to (x + 12, y + 12), and mark its slot. No free slot:
   the tile is skipped, and tried again in the next step.

A tile in column 0 of the map is never covered, because x = 0 means "done" in the list. The map limits are not tested.

## Type 15: destroy part

9730-9907. Created by type 14 only. Bits `CHECKING`, `HITABLE`. It does not move, and the engine does not update it: its box
stays as type 14 set it.

1. If `geg_var3` is not 0: removed at once, the slot is free in the same step.
2. Without `GOT_HIT`, nothing. Any hit destroys it. It can be hit from the second step after its creation on.
3. On a hit:
   1. Effect 7 if visible.
   2. The ground byte of the tile becomes 0: no ground, no wall. The tiles above and below keep theirs.
   3. The tile, the one above and the one below change by the tables. The middle one loses all its flags, the neighbours keep
      theirs. A middle tile that is not in the table becomes the empty tile of the map. A neighbour equal to the empty tile
      (whole word), or not in its table, does not change.
   4. With a 68020 or better only: one [destroyed part](#type-16-destroyed-part) at its place. The first of the session goes
      to the left, then they alternate.
   5. Removed, the slot is free in the same step.

| Middle: old | 1084 | 1085 | 1088 | 1089 | 1090 | 1091 |
|---|---|---|---|---|---|---|
| New | 1082 | 1083 | 13 | 1087 | 988 | 989 |

| Above: old | 1068 | 1069 | 1070 | 1071 | 1072 | 1073 | 1074 | 1075 | 1076 | 1077 | 1078 | 1079 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| New | 1098 | 1099 | 1100 | 1101 | 1102 | 1103 | 1106 | 1107 | 1103 | 1101 | 1102 | 1103 |

| Below: old | 1070 | 1071 | 1072 | 1073 | 1074 | 1075 | 1076 | 1077 | 1078 | 1079 | 1080 | 1081 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| New | 1108 | 1109 | 1110 | 1108 | 1109 | 1110 | 1108 | 1109 | 1110 | 1111 | 1112 | 1113 |

The tables are for world 1. World 3 has only 1,062 tiles, so there the tile becomes the empty one and its neighbours stay. The
changes are made in the map in memory: they last until the stage is loaded again, also after a death.

## Type 16: destroyed part

9926-9989. Debris, no contact. Created only with a 68020 or better.

Initialisation: life L = random 0 to 15, + 16. Speed x = 2 pixels to the right, or to the left if parameter 1 is not 0. Upward
speed = random -2 to 1 pixels.

1. Advance.
2. Speed x goes towards 0 by $2000 and stays at 0. Upward speed -= $3000.
3. L -= 1. At 0: removed. Otherwise it moves by the new speeds.

## Events

| Event | Types | Effect in the same step |
|---|---|---|
| Stroke of the sword (`GOT_HIT`) | 2, 3, 7, 15 (4 and 6 in no stage) | See each type. No other type here can be hit |
| Contact (`COLLISION`) | Pickups, 12, spring of type 0 from below | Pickup, checkpoint, bump |
| Contact with `DAMAGING` | 3, 7 | One heart less and a push, done by the collision step ([collisions.md](collisions.md), [hero-fight.md](hero-fight.md)) |
| Hero stands on it | 0, 2, 4, 8 | Carried (engine), spring, eaten |
| Hero dies | all | No collision step while he dies (26953-26970): `COLLISION` and `GOT_HIT` keep their last values |

## Edge cases

- **Refused initialisation**: the result is not tested in the shipped game (6824-6826, 24708-24715), so the object would run
  with the old routine of the slot. No record of this document is refused.
- **What comes back after a death**: the restart clears `ALREADY_INITIALIZED` only for the objects present (3472, 6629-6646).
  What was removed by its own routine stays away: pickups, dead enemies, used revive points and water triggers, finished
  generators. Everything comes back after loading, and at each restart in world 7 and on the ride (3441-3448).
- **Old fall speed of Godzilla**: `geg_var7-8` is only written by a fall. If it is hit before its first fall, it continues
  after the push with the value that the previous object of the slot left there (8735). Later it continues with the speed of
  its last fall. A trace must therefore reproduce the slots and not clear the variables of a new object.
- **Marks of the destroy parts**: `privateBits` is not updated when a part is hit, leaves the window, or when all objects are
  cleared at a restart. The next run of type 14 finds the slot marked. If another object took it, and its position is not in
  the list, its `geg_var3` becomes 1 (9637-9640). For type 3, for example, this is the whole part of the vertical speed.
- **Spring without bit 2**: a platform bumped from below would stay 2 pixels higher, since its counter does not run. All
  records have bit 2.
- **Bumped with counter 10**: reads the byte after the table, 0 in the binary (`decoded/game/Game`, file offset $595F).
- **Type 14 in slot 0**: it leaves 0 in the register compared with the slot number (9668, 13153), so after creating a part it
  counts as the object under the hero. It would clear the fraction of `heroY`, and of `heroX` if he does not walk. It needs 15
  other objects in the front slots.
- **Jabberwalky on spikes**: killed there without a flash, Godzilla with a flash of 5 steps.

## Hardware

- **Random** is made from the position of the beam (89-93), see [game-loop.md](game-loop.md). Used by types 8, 10 and 16.
- **`fastCPU`** (313-315): processor 68020 or better. It decides the small explosions of type 10 and the debris of type 15.
  Nothing else in this document depends on it. The reference machine of the recordings has a 68000, so neither exists there.
- **Page condition of the revive point**: two pages are prepared in turn. Let v(f) be the address of the page prepared at the
  end of frame f (24500-24504, 31018-31022). In frame f the condition is v(f - 2) >= v(f - 1). The two pages are S bytes
  apart, and their order is exchanged each time the scroll position wraps:

  | Element | Rule |
  |---|---|
  | S | 10,794 x D bytes, D the number of planes of the map (30061-30076) |
  | Base b | 0 at the start of a stage. + 2 per column of 16 pixels scrolled to the right, + 672 x D per row scrolled down, the opposite for left and up |
  | Wrap | b >= S: b -= S. b < 0: b += S. Each wrap exchanges the two pages |
  | v(f) | b, or b + S, in turn |

  Without this model, let the condition be true in every second step. The difference is one step of delay. The full model
  belongs to [camera-display.md](camera-display.md).
- **Tile redraw** of type 15: the changed tiles are drawn in all pages at once (9777-9825). A port redraws them from the map.

## Display between steps

| Can be drawn between two steps | Must not |
|---|---|
| Position of types 0, 3, 4, 7 and 16, spring offset of type 0 | Return of types 0 and 4 to the position of their record |
| | Creation and end of any object, stars and explosions that replace an object |
| | Pictures, flash, trembling frames of `WARN` (their offset belongs to the picture) |
| | Change of tiles by type 15, jump of the screen by type 12 |

The steps of 2 pixels of Godzilla at a wall, and the landing on the ground of types 3 and 7, are ordinary moves.

## Not established

| Point | What would settle it |
|---|---|
| Whether the owner wants the small explosions of type 10 and the debris of type 15, which only a 68020 shows | A decision, the code is described above |
| Whether the two unused types 1 and 9 and the unused parameters were used in an earlier version | Not needed for the port |
| The phase of the page condition at the start of a stage: the two toggles (`flag`, `screen`) are not reset | A trace of `currScreenMap` and `screen` at the start of each stage |
