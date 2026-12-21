# Hero: attacks, damage, death

Line numbers are those of `sources/lion.s`. None of the places where the binary differs from the source
(asm/binary/) is in this area.

## Scope

| Covered here | Elsewhere |
|---|---|
| Strokes: start, pictures, hit zones, strength, end, interruption | Moves and the other pictures: [hero.md](hero.md) |
| Sword levels, sword trail | What an enemy does when it is hit: [objects.md](objects.md) and the documents of each enemy |
| Test between strokes and enemies, as far as the hero is concerned | Boxes of the enemies, blocking enemies, ground search: [collisions.md](collisions.md) |
| Damage, invincibility, blinking, knock back | Potions, crystals, swords as objects: [objects-common.md](objects-common.md) |
| Death until the stage is restarted | Restart, lives, continues: [game-loop.md](game-loop.md) |

A **step** is one run of `DoHero` (25923): one per frame, two per 1/25 second in stage 6_1 (404-418). Durations are in steps, so
50 steps are one second everywhere.

## State

| Variable | Size | Meaning | Reset |
|---|---|---|---|
| `fight` (27584) | word, signed | Stroke counter, see below | Never at a restart |
| `fightType` (27585) | word | Number of the stroke x 4, 0 = none | Never at a restart |
| `fightFlag` (27586) | byte | Bit 0: he may move although fire is held. Bit 1: a direction was used, it must be released before the next stroke | Never at a restart |
| `fightDisabled` (27588) | byte, boolean | No stroke in the air, on the mount or on the dragon until fire is released | Never at a restart |
| `show_schweif` (27587) | byte, boolean | The sword trail is shown | By the next stroke step |
| `fighting`, `fightX1`, `fightX2`, `fightY1`, `fightY2` (27418-27422) | 5 words | Hit zone waiting for its test, valid if `fighting` is not 0 | By the test (28422) |
| `currHitStrength` (24109) | word | Hit points taken by the stroke | Kept until the next hitting step |
| `sword` (24110) | word | Sword level, 1 to 4 | 1 at a new game (1207). Kept at a death and at a continue |
| `hitPoints`, `maxHitPoints` (32988-32989) | words | Hearts | New game: 4 and 4, or 3 and 3 in Hard and Lionhard (1204-1215). Restart: `hitPoints` = maximum (3410) |
| `pushed` (13242) | word | Steps of invincibility left | 0 at a restart (3399), at a death (4181), when eaten (25991) |
| `pushedFlag` (27429) | byte, boolean | He is thrown back: no turning, no jump pictures | Restart (3395) |
| `dead` (3533) | word | Steps of the death left, 0 = alive | Restart (3398) |
| `freeze` (27428) | byte, boolean | He does not move while dying | Restart (3408) |
| `eaten` (27431) | word | Steps since he sank or was swallowed, 0 = no | Restart (3400) |
| `really_dead` (3536) | byte, boolean | The stage must be restarted | After the restart (3515) |
| `numLives` (32902) | word, signed | Lives left | 2 at a new game or a continue (1221) |

The bits of `state` (33441-33448) and `stage`, the number of the picture shown, belong to [hero.md](hero.md).

## Constants and tables

### Strokes

Numbers of `fightType` / 4, in the order of 27522-27524.

| No. | Stroke | Table | Strength | Length | Hits at index | Counter minus index |
|---|---|---|---|---|---|---|
| 1 | Up | 27591 | 10 | 17 | 8 to 13 | 6 |
| 2 | Spin | 27594 | 10 | 21 | 17 to 19 | 6 |
| 3 | Forward | 27597 | 10 | 21 | 10 to 15 | 6 |
| 4 | Leg sweep, kneeling | 27600 | 10 | 21 | 9 to 15 | 6 |
| 5 | Jump | 27603 | 10 | 15 | 7 to 13 | 0 |
| 6 | Downward, falling | 27605 | 15 | 8 | 2 to 7, in fact 2 to 6 | 0, at most 6 |
| 7 | Slide, on a 60 degree slope | 27607 | 10 | 15 | 7 to 10 | 0 |
| 8 | Edge: hanging on a climbing element or with the edge bit | 27609 | 10 | 25 | 15 to 19 | 0 |
| 9 | Hanging on a rope | 27612 | 10 | 13 | 6 to 11 | 0 |
| 10 | On the mount | 27614 | 10 | 17 | 8 to 13 | 0 |
| 11 | On the dragon | 27617 | 10 | 17 | 8 to 13 | 0 |

The **index** counts from 1. The stroke is drawn for the indices 1 to length - 1 and is over in the step where the index reaches
the length.

### Pictures of each index

A star means: without the sword trail. Pictures without an entry in the trail table have none in any case.

| No. | Index: picture |
|---|---|
| 1 | 1-3: 60, 4-6: 61, 7-9: 62, 10-12: 62\*, 13-14: 61\*, 15-16: 60\* |
| 2 | Two steps each of 63, 64, 65, 66, 67, 68, 69, 70, 71, 72 |
| 3 | 1-2: 55, 3-4: 56, 5-6: 57, 7-8: 58, 9-10: 59, 11-12: 59\*, 13-14: 58\*, 15-16: 57\*, 17-18: 56\*, 19-20: 55\* |
| 4 | 1-2: 82, 3-4: 83, 5-6: 84, 7-8: 85, 9-12: 86, 13-14: 85, 15-16: 84, 17-18: 83, 19-20: 82 |
| 5 | 1-2: 76, 3-4: 77, 5-6: 78, 7-8: 79, 9-10: 80, 11-13: 81, 14: 81\* |
| 6 | 1-7: 87 |
| 7 | 1-3: 98, 4-6: 99, 7-9: 100, 10-12: 101, 13-14: 102 |
| 8 | 1-3: 93, 4-5: 94, 6-7: 95, 8-9: 96, 10-11: 97, 12-13: 97\*, 14-15: 96\*, 16-17: 95\*, 18-19: 94\*, 20-23: 93\*, 24: 39 |
| 9 | 1-2: 88, 3-4: 89, 5-6: 90, 7-8: 91, 9-10: 92, 11-12: 35 |
| 10 | 1-2: 113, 3-4: 114, 5-6: 115, 7-8: 116, 9-10: 116\*, 11-12: 115\*, 13-14: 114\*, 15-16: 113\* |
| 11 | The same with 121, 122, 123, 124 |

Other pictures: 53 raising or lowering the sword, 54 on guard; kneeling 50, 51 (raising, lowering), 52 (guard).

### Hit zones

Pixels relative to the whole parts of `heroX` and `heroY`, `x1..x2, y1..y2` (27475-27497). `heroY` is at the feet when he stands;
when he hangs it is at the rope and the feet are 52 lower, which the zones 8 and 9 include.

| No. | Looking left | Looking right | y1 to y2 |
|---|---|---|---|
| 1 | -11 to 16 | 16 to 46 | -72 to -45 |
| 2 | -4 to 46 | -17 to 36 | -60 to -35 |
| 3 | -14 to 16 | 16 to 49 | -38 to -27 |
| 4 | -11 to 16 | 16 to 46 | -16 to 0 |
| 5 | -11 to 26 | 6 to 46 | -70 to -20 |
| 6 | 11 to 21 | 11 to 21 | -10 to 17 |
| 7 | -24 to 16 | 16 to 56 | -70 to -20 |
| 8 | -11 to 16 | 16 to 46 | -13 to 22 |
| 9 | -11 to 26 | 6 to 46 | -18 to 32 |
| 10, 11 | | 16 to 46 | -65 to -35 |

The middle of the hero is at `heroX` + 16. The zones are not mirror images of each other: 30 pixels to the left against 33 to the
right for the forward stroke, and so on. The spin reaches mostly behind him: during it he still has the direction he had at its
start.

### Strength

`strength x sword`, then halved and rounded down when `difficulty` is 2 (Lionhard) (27534-27542). The leg sweep is always 10:
neither the sword nor the difficulty counts. Normal and Hard are the same.

| Stroke | Sword 1 | 2 | 3 | 4 | Lionhard 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|---|---|---|
| All but the next two | 10 | 20 | 30 | 40 | 5 | 10 | 15 | 20 |
| Downward | 15 | 30 | 45 | 60 | 7 | 15 | 22 | 30 |
| Leg sweep | 10 | 10 | 10 | 10 | 10 | 10 | 10 | 10 |

Some objects ignore the strength and count hits instead. The fireballs of the dragon always take 35, see [Events](#events).

### Sword levels

A sword object sets `sword` to its first parameter, even if it is lower than the present one, and the colours at once (8270-8271).
The stages hold: 2 in 1_3 and 3_1, 3 in 3_2 and 3_3, 4 in 5_1 (part `5_e`) and 8_1 (`original/entities.tsv`, enemy type 54).

The level replaces the first four colours of the hero palette, so the trail and the parts of the hero drawn with these colours
change (29610-29625). Also done when a stage is loaded (6178).

| Sword | Colour 0 | 1 | 2 | 3 (red, green, blue, 0 to F) |
|---|---|---|---|---|
| 1 | 000 | 9A9 | 787 | 666 |
| 2 | 000 | 4B6 | 290 | 060 |
| 3 | 000 | DC0 | 980 | 760 |
| 4 | 000 | FD0 | F60 | F30 |

### Sword trail

One or two pictures 16 pixels wide, for some pictures of the hero (33869-34032). Position in the map, with the line and the side
(looking left or right) of the table:

- picture of the hero: left = `heroX` + 2 + `X`, top = `heroY` + `Y` - `H` (31471-31520; the 2 was measured, A18 of
  OPEN_QUESTIONS.md); it also has the corrections of [hero.md](hero.md) for ropes, mount and dragon;
- trail: left = left of the picture + `x`, top = top of the picture + `y`, with height `h` (31560-31614).

| Picture | X left, right | Y | H | Trail 1: x left, x right, y, h | Trail 2 |
|---|---|---|---|---|---|
| 56 | -3, -13 | 0 | 57 | 26, 6, -4, 14 | |
| 57 | -5, -11 | 0 | 56 | 36, -3, 5, 27 | |
| 58 | -3, 3 | 0 | 56 | 32, -16, 26, 10 | 16, 0, 27, 10 |
| 59 | -18, 2 | 0 | 55 | 17, 15, 23, 12 | 1, 31, 24, 12 |
| 61 | -2, 2 | 0 | 71 | 8, 8, 1, 16 | 24, -8, 2, 26 |
| 62 | -16, 0 | 0 | 59 | 3, 28, -10, 19 | |
| 66 | -2, 2 | -16 | 44 | -5, 21, 1, 11 | |
| 67 | 1, -1 | -17 | 45 | -6, 20, 2, 13 | |
| 68 | 1, -2 | -17 | 43 | -4, 20, 0, 9 | |
| 69 | 4, -6 | -15 | 44 | 15, 1, 1, 7 | |
| 70 | 0, -17 | -10 | 48 | 28, 4, 0, 10 | 12, 20, 1, 10 |
| 71 | 3, -21 | -1 | 55 | 31, 0, -2, 16 | 15, 16, -1, 5 |
| 72 | -4, -14 | 0 | 65 | 39, -6, 10, 19 | |
| 77 | -1, -14 | -1 | 54 | 26, 6, 12, 13 | |
| 78 | 3, -2 | 0 | 63 | 22, -6, 0, 27 | |
| 79 | 7, 9 | 1 | 74 | 16, -16, 1, 20 | 0, 0, 1, 20 |
| 80 | -18, 3 | 1 | 57 | 20, 12, -16, 10 | 4, 28, -14, 27 |
| 81 | -8, 9 | 1 | 56 | -7, 23, -6, 47 | |
| 89 | 4, -4 | 58 | 59 | 21, -5, 1, 27 | |
| 90 | 3, -3 | 60 | 69 | 23, -6, 1, 20 | 7, 10, 1, 20 |
| 91 | -15, -1 | 61 | 62 | 20, 12, -10, 10 | 4, 28, -8, 27 |
| 92 | -7, 7 | 62 | 63 | -6, 22, 1, 47 | |
| 95 | -12, -4 | 63 | 64 | 7, 25, 5, 15 | |
| 96 | -13, -3 | 61 | 62 | -2, 35, 7, 24 | |
| 97 | -12, -4 | 60 | 61 | -6, 38, 13, 37 | |
| 99 | 7, -10 | 6 | 71 | 14, 3, 0, 14 | |
| 100 | -4, -15 | 6 | 79 | 26, 6, 1, 15 | 10, 22, 1, 15 |
| 101 | -9, -10 | 5 | 62 | -2, 34, -11, 30 | |
| 102 | -9, -10 | 4 | 61 | -6, 39, 4, 40 | |
| 115 | right -4 | -10 | 52 | right -7, 0, 17 | right 9, 0, 17 |
| 116 | right 3 | -10 | 52 | right -1, 1, 13 | right 15, 1, 13 |
| 123 | right -6 | 0 | 62 | as 115 | as 115 |
| 124 | right 0 | 0 | 62 | as 116 | as 116 |

Which part of which file: [formats/hero.md](../formats/hero.md). The leg sweep, the downward stroke and the pictures not listed
have no trail.

### Damage and death

| Value | Meaning | Line |
|---|---|---|
| 1 | Hearts lost per hit, whatever the source | 4137 |
| 135 | `pushed` after a hit | 4169 |
| 125 | From this value up the joystick is dead | 26231 |
| 75 | `dead` at the start of the death | 4190 |
| 50 | Below this `dead` he is frozen | 26061 |
| 50 | `eaten` at which he is dead | 25994 |
| 8 | Largest number of hearts | 8393 |

## Each frame

Only what concerns the fight, in the order of `DoHero`.

1. Enemies move and react to the marks "touched" and "hit" of the previous step (25969).
2. If `eaten` is not 0, the step ends here: see [Water and eaters](#water-and-eaters) (25983-26002).
3. Water and lava are tested (26014-26047).
4. If `dead` is not 0, it is decreased and the joystick is read as released (26055-26067). Else the joystick is read
   (26121-26156).
5. Invincibility counter (26228-26244), see [After a hit](#after-a-hit).
6. Stroke counter (26250-26288), next section.
7. Moves, ground, damaging ground (26294-26947).
8. If `dead` is not 0, the picture of the death is chosen and the step ends (26953-26970). Nothing of the next points happens.
9. Contact with the enemies, then damage by them (28168-28364).
10. The hit zone of the **previous** step is compared with the enemies (28370-28422). In the dragon flight the fireball is tested
    next (26988).
11. The stroke advances: picture, sound 6, and a new hit zone for the next step (27499-27581).

### Stroke counter

Step 6 above, with the joystick as left by step 5:

1. Fire held and he is not climbing (`CLIMBING`): `fight` + 1. Continue with 3.
2. Else `fightDisabled` = false. Then
   - `fightType` is not 0: `fight` + 1, as if fire were held. A stroke that has begun goes on by itself. Continue with 3.
   - `fight` > 0: `fight` - 1. If it is now 3 and he is not in the air, `stage` - 1. Normal moves follow.
   - `fight` <= 0: `fight` = 0, `fightFlag` = 0. Normal moves follow.
3. If bit 0 of `fightFlag` is set, or he is in the air, on the mount or on the dragon: normal moves follow.
4. Else he stops: `speedX` becomes the resting speed of the ground or rope he is on (0 when flat or at 30 degrees, 1 or -1 on
   slopes of 45 and 60 degrees and on sloping ropes), he turns to the side of this speed if it is not 0, and the moves left,
   right, down, up and jump are skipped. He stays kneeling if he was. `jump_power` = -1, a jump is allowed again (26264-26269,
   26580).

So with fire held on the ground he cannot walk, kneel, jump or climb; the directions only choose strokes.

### Which stroke routine runs

Step 11, first line that applies. "Counter > 0" means `fight` > 0.

| State | Condition | Result | Line |
|---|---|---|---|
| On the dragon (`flying`), not in the air | Counter > 0 and not `fightDisabled` | Stroke 11, bits of `fightFlag` cleared | 26994-27033 |
| On the mount (`riding`), not in the air | Same | Stroke 10, same | 27057-27076 |
| Kneeling | Counter not 0 | [Kneeling](#kneeling) | 27091-27099 |
| Hanging, climbing up or down | | None | 27109-27110 |
| Hanging, moving along a level rope | Not on a climbing element | None | 27116-27122 |
| Hanging, otherwise | Counter > 0 | Stroke 8 if on a climbing element or `WACKELN` is set, else 9 | 27145-27147, 27802-27816 |
| Hanging, otherwise | Counter < 0 | Bit 0 of `fightFlag` set, he swings | 27149-27153 |
| Climbing down from a rope | | None | 27157-27158 |
| In the air | Counter > 0 | [In the air](#in-the-air) | 27233, 27339-27381 |
| On the ground | Counter not 0 | [On the ground](#on-the-ground) | 27237-27238 |

On the dragon, fire plus a direction has another meaning for the dragon itself: while fire is held and was first pressed without a
direction, up makes him jump and clears `fight`, `fightType`, `fightFlag` and `fightDisabled` (26162-26210). See
[hero.md](hero.md).

### On the ground

Slope of 60 degrees (`ground` >= 6): counter > 0 gives stroke 7 with index = counter. Counter < 0 sets bit 0 of `fightFlag` and he
slides normally (27694-27705).

Otherwise (27708-27798):

1. Clear bit 0 of `fightFlag`.
2. Counter < 0, or `fightType` is the slide stroke: `fight` = 6, `fightType` = 0, end. The picture is not changed.
3. Counter <= 6: picture 53. If left or right is pressed and fire is held, `fight` = 7, end (`fightType` is left as it is). Else
   `fightType` = 0, end.
4. Counter > 6: picture 54.
5. If no stroke is running (`fightType` = 0):
   - down: he kneels, picture 52, end. `fight` is not changed;
   - bit 1 of `fightFlag` set: no new stroke;
   - up: stroke 1. Up wins over left and right;
   - left or right, the side he looks to: stroke 3;
   - left or right, the other side: stroke 2.
   - each of these three sets bit 1 of `fightFlag`.
6. If up, down, left and right are all released, clear bit 1 of `fightFlag`.
7. If there is a stroke, advance it with index = counter - 6. If it is over, or there is none: `fight` = 6, `fightType` = 0.

Consequences:

- Fire alone: picture 53 for 6 steps, then on guard (54) as long as it is held. `fight` goes 6, 7, 6 inside each step.
- Fire and left or right together: 53 in the first step, then the stroke starts at index 2 in the second one. Fire must still be
  held in that second step, after which the stroke needs neither fire nor the direction. Up has no such short cut: it waits for
  the guard.
- From the guard the stroke starts at index 1 in the step where the direction is seen.
- After the change from standing to kneeling (or back, below) the counter is 7, not 6, so a stroke chosen in the next step starts
  at index 2.
- The step in which a stroke ends shows 54. The next stroke can start one step later, so a forward stroke can be repeated every 21
  steps and an upward one every 17, if the direction was released for at least one step during the stroke and pressed again. A
  direction that stays pressed gives only one stroke.
- With fire released on guard or after a stroke: 5 steps of picture 53, during which he already moves and can jump, then normal.

The spin turns him round in the step where it ends, not before (27573-27575). If it is cut short he does not turn.

### Kneeling

27624-27687. He kneels with fire held from the guard (above), or with down first and then fire.

1. Clear bit 0 of `fightFlag`.
2. Counter < 0: `fight` = 6, `fightType` = 0, end.
3. Counter <= 6: picture 51, `fightType` = 0, end. There is no short cut here.
4. Counter > 6: picture 52. If no stroke is running:
   - up: picture 54, he stands up, end;
   - bit 1 of `fightFlag` set: no new stroke;
   - left: he looks left. Right: he looks right. In both cases stroke 4 starts and bit 1 is set. Left wins.
5. If left and right are both released, clear bit 1 of `fightFlag`.
6. If there is a stroke, advance it with index = counter - 6 and end. Else `fight` = 6, `fightType` = 0.

When the sweep is over the counter is negative, and it needs one more step (point 2) to come back to 6: the shortest repetition is
22 steps. If fire is released in the step after the end, the counter goes to 0 at once and there is no lowering of the sword.

### In the air

27339-27381. All three parts use the index = counter.

1. Down held and `speedY` < 0 (falling):
   - fire not held: no stroke picture, end. The counter and `fightType` stay;
   - `fightDisabled`: `fight` = 0, end;
   - else stroke 6. The counter is first limited to 6, so the stroke never ends by itself.
2. Otherwise, if `fightDisabled`: `fight` = 0, end.
3. Otherwise, if stroke 5 is already running, or fire is held: stroke 5. Else end.

Points 1 and 3 clear `fightFlag` when they advance a stroke. Consequences:

- A short press of fire is enough for a whole jump stroke. He can move in the air during it. When it is over, fire must be
  released before the next one; several are possible in one jump.
- The counter is kept when the stroke changes. Down pressed in the middle of a jump stroke hits at once, if the counter was 2 or
  more. Down released during a downward stroke whose counter has reached 6, with fire held, gives a jump stroke from index 7 on,
  which also hits at once.
- A ground stroke that loses the ground (edge, knock back) becomes a jump stroke with the same counter, so 6 indices further, if
  fire is held. If not, it stops, but the counter goes on until he lands.

### Hanging, mount, dragon, slide

The stroke starts in the first step with fire, at index 1, and goes on when fire is released. When it is over, fire must be
released before the next one: the shortest repetition is the length plus 1 steps (end of the stroke, one step released, start
again).

### Advance of a stroke

`DoFighting`, 27499-27581, with the index `i`. The comparisons use the signed low byte of the counter.

1. `i` >= length: the stroke is over. If it is the spin, he turns round. `fightType` = 0, `fight` = -10000. `stage` is not changed
   here. End.
2. First <= `i` <= last hitting index: `currHitStrength` is computed, the zone is stored with the position of this step,
   `fighting` is set not 0.
3. `i` = 6 and it is not the downward stroke: sound 6. The downward stroke is silent.
4. `stage` = picture of the index, and `show_schweif` says whether it has a trail.

While fire is held after the end, `fight` grows from -10000. It would take 10,000 steps (200 s) to become positive and start again
by itself.

### Landing

In the step where he lands (26852-26859): if `fight` is not 0 it becomes -10000; `fightType` = 0. The same step then runs the
routine of his new state. On flat ground this gives `fight` = 6 at once, so with fire held he is on guard, or starts a new stroke,
in the next step. If fire is not held, he lowers the sword for 5 steps. On a 60 degree slope, the mount and the dragon the counter
stays negative and fire must be released first.

## Events

### A stroke hits

Timing, for a hitting index in step n:

| Step | What happens |
|---|---|
| n | The zone is stored, at the position of the hero in step n |
| n + 1 | Enemies have moved. If no enemy hurts the hero first, every enemy whose box meets the zone gets the mark "hit". The zone is then deleted |
| n + 2 | The enemy sees the mark when it moves, and loses `currHitStrength` |

A zone [x1, x2] x [y1, y2] meets the box of an enemy [ex1, ex2] x [ey1, ey2] when (28391-28399)

    x2 >= ex1  and  x1 <= ex2  and  y2 > ey1  and  y1 < ey2

with **unsigned** 16-bit comparisons. The enemy must exist, have an initial delay that is not negative, and the property
`HITABLE_NMY` (28385-28389). There is no limit to the number of enemies hit, and each hitting index marks them again. That one
stroke counts once is due to the enemies, which ignore hits while they flash ([objects.md](objects.md)).

The mark "hit" is cleared for all enemies before each test (28243).

In `GegnerHitCheck` the enemy is pushed to the side the hero looks to, and to the other side if `fightType` is the spin at that
moment (24070-24083).

### The downward stroke bounces

In the test of step n + 1, for each enemy hit while `fightType` is the downward stroke (28403-28410): `fight` = 0, `fightDisabled`
= true, and if `speedY` < 0 its sign is changed. With two enemies at once the second changes nothing. So he goes up as fast as he
was falling. Contact damage is tested before, in the same step, so an enemy that touches his body hurts him first and cancels the
zone.

`fightType` is not cleared. With fire still held nothing happens until it is released. After the release the counter runs again by
itself, because a stroke type is still set, and a new press with down while falling hits at once if the counter is 2 or more.

### The dragon's fireball

Only in stage 6_1 and not while its boss part is on (28104-28162). One fireball is tested per step, the one named by its own move
([objects-castle-flight.md](objects-castle-flight.md)), with the same box test. An enemy hit gets the marks "touched" and "hit",
and its hit points change by `currHitStrength` - 35. Its own reaction then subtracts `currHitStrength`, so the total is -35. An
enemy whose reaction does not subtract, because it is flashing, keeps only the first part: its hit points change by
`currHitStrength` - 35, which is a gain with sword 4.

### Sources of damage

| Source | Condition | `speedY` | `speedX` | Other | Line |
|---|---|---|---|---|---|
| Enemy, hero not hanging (also when climbing down) | Contact, `DAMAGING_NMY`, not `BLOCKING_NMY`, `pushed` = 0, not happy and no happy request | 6 | 2 away from it | `heroY` - 1, in the air | 28305-28355 |
| Enemy, hero hanging, not climbing | Same | Not changed | 2.5 away from it | He stays on the rope | 28334-28341 |
| Enemy, hero climbing up | Same | Not changed | Not changed | Climbing is cancelled, below | 28337-28338 |
| Enemy with `DAMAGING_ONLY`, not hanging, 2 hearts or more | Same | 3 | Not changed | `heroY` - 2, in the air | 28318-28331 |
| Enemy with `DAMAGING_ONLY`, hanging | Same | Not changed | Not changed | | 28321-28322 |
| Enemy with `DAMAGING_ONLY`, not hanging, last heart | Same | 6 | 2 away from it | As the first line | 28324-28325 |
| Damaging ground | The ground found under him has the bit `DAMAGING_ELEMENT`, `pushed` = 0 | 6 | Not changed | `heroY` - 1, in the air | 26715-26725 |
| Lava, 7_2 | `heroY` - 20 + `relOffY` >= lava line, `pushed` = 0 | 3 | Not changed | `heroY` - 2, in the air | 26014-26035 |

In all of them but those that leave `speedY` alone, `jump_power` = 0. "Away": to the right if `heroX` + 16 is greater than the
middle of the enemy (unsigned), else to the left (28233-28234, 28351-28355).

- Body of the hero for the contact: x from `heroX` + 12 to `heroX` + 19; y down to the feet, from 56 above them when he stands, 40
  on the mount or the dragon, 32 when he kneels (28177-28205). Details in [collisions.md](collisions.md).
- Enemy contact is tested after the moves, so its speeds act from the next step. The first enemy in the order of the list hurts;
  the others find `pushed` set. The pending zone of his stroke is deleted (28359).
- Damaging ground is found by the ground search, which starts 16 above `heroY` and looks at 3 cells. It hurts as soon as the
  search finds such a cell, that is up to 16 pixels before he touches a level one ([collisions.md](collisions.md)). Objects he
  stands on protect him. The speed is set before the gravity of the same step, so 5.5625 is left for the next one.
- Lava is tested before the moves, so its speed acts in the same step.
- There is no damage from the height of a fall.

### What a hit does

`HeroDamaged`, 4130-4171. Nothing if `pushed` or `dead` is not 0. Else:

1. `hitPoints` - 1, the hearts are redrawn.
2. If he was climbing: not any more, and picture 103. `heroY` is corrected by `climbOffset`, the distance between `heroY` and his
   feet: climbing down `heroY` + `climbOffset`, climbing up `heroY` - (52 - `climbOffset`). On the screen he stays where he is.
   Whether he still holds the rope is decided by the next step.
3. If `hitPoints` is 0: death, below. Else sound 1 and `pushed` = 135.

### After a hit

At the start of each step with `pushed` not 0 (26228-26243): `pushedFlag` = (`pushed` >= 125). If it is true, the joystick is read
as released, and if he is in the air `stage` = 103. Then `pushed` - 1.

| | Hit by an enemy or the ground in step n | Lava in step n |
|---|---|---|
| Joystick dead, no turning, picture 103 | Steps n + 1 to n + 11 | Steps n to n + 10 |
| Can be hurt again from | Step n + 135 | Step n + 135 |

- While `pushedFlag` is true he does not turn to the side he moves to, unless bit 0 of `fightFlag` is set (26419-26423), and the
  floating and falling pictures are not set (26600, 26636).
- On the ground or on a rope the 11 steps without joystick apply too, but the picture is the usual one.
- Invincibility counts for enemies, damaging ground and lava. It does not count for water, eaters and deadly ground, nor for the
  marks and effects of objects: blocking enemies still block, and he can still collect and strike.
- If he touches the source all the time he loses a heart every 135 steps.

**Blinking**: he is not shown in the frames where `pushed` is not 0 and a multiple of 4 (31900-31904): one frame in four, the
first one with the value 132. Not in world 6: the remake never hides him there (owner, 2026-12-21, D6 in DEVIATIONS.md), as in
the recording. What the code would do there is in "Not established".

**What it interrupts.** The joystick is released for him, so `fightDisabled` is cleared and a stroke that has a type goes on
counting:

- Jump stroke: it goes on, with its pictures over picture 103, and can still hit.
- Guard or ground stroke with fire held: in the step of the hit he is in the air already, and the stroke routine of the air runs.
  It becomes a jump stroke with the same counter and goes on as above. From the guard the counter is 7, the first hitting index:
  being hit on guard strikes back at once.
- Ground stroke with fire released: it stops, the counter goes on until he lands.
- Leg sweep: one more step of it in the step of the hit, then it stops. Kneeling on guard: nothing starts.
- Stroke on a rope: it goes on. Because a stroke stops him (counter, point 4), the push of 2.5 is lost.

### Hearts and potions

Pickups act in their own move, the step after the contact.

| Object | Effect on the hero | Line |
|---|---|---|
| Small potion | `hitPoints` + 1 unless it equals the maximum. It is used up in both cases | 8503-8515 |
| Big potion | `hitPoints` = `maxHitPoints` | 8451 |
| 100 crystals | `maxHitPoints` + 1, at most 8. `hitPoints` is not changed: the new heart is empty | 8388-8396 |
| Extra life | `numLives` + 1 | 8562 |

No object gives invincibility. `pushed` is only set by a hit (4169), and no other variable protects him in play but the happy pose
at the end of a stage, which stops damage by enemies only (28312-28316). The cap (`tarnKappe`) of the source is a second object
attached to a flying enemy, not a pickup (12014-12020, 16190-16196).

### Death

`HeroDead`, 4175-4198. Nothing if `dead` is not 0. Else: `hitPoints` = maximum (not redrawn, the panel shows no heart until the
restart), `pushedFlag` = true, `pushed` = 0, `numLives` - 1 (not with the cheat mode), `dead` = 75, and sound 13 if `eaten` is 0.

| Cause | Called from |
|---|---|
| Last heart lost: enemy, damaging ground, lava | 4165 |
| Deadly ground: the ground found has the bit `DEADLY_ELEMENT` and `dead` is 0. `speedY` = 6, `jump_power` = 0, `heroY` - 1, in the air. Not stopped by invincibility. No map uses it ([formats/map.md](../formats/map.md)) | 26700-26711 |
| Water or an eater, after its animation | 25998 |
| Spider that kills (object type 9, not in any stage): `numLives` = 0 first | 9067-9068 |
| Key D in the cheat mode | 6007 |

A pit without water, eater or damaging ground does not kill: there is no test of the bottom of the map.

#### Dying by a hit

Each step: `dead` - 1, the joystick is released, `freeze` = (`dead` < 50). When `dead` becomes 0, `really_dead` = true and the
main loop restarts the stage at the start of the next frame (26055-26064, 3333; [game-loop.md](game-loop.md)).

| `dead` after the decrease | Steps | Picture | Moves |
|---|---|---|---|
| 74 to 67 | 8 | 103 | Yes |
| 66 to 60 | 7 | 104 | Yes |
| 59 to 50 | 10 | 105 | Yes |
| 49 to 1 | 49 | From `dead` mod 10: 0, 1: 105; 2, 3: 106; 4, 5: 107; 6, 7: 106; 8, 9: 105 | No |
| 0 | 1 | Not chosen, see edge cases | No |

He is turned to the right (26959). For 25 steps he flies with the speeds of the hit, with gravity and air brake, through ground,
walls and ceilings: both searches are off while `dead` is not 0 (27950, 28514). Killed by an enemy he is 18.75 pixels higher when
he freezes than at the end of the step of the hit, and 29.6875 further away from it (level ground, not standing on an object). If
he was hanging he drops from the rope in the first of these steps.

Number of steps from the hit in step n to the one that sets `really_dead`: 75 for enemies and damaging or deadly ground, 74 for
lava, because lava is tested before `dead` is decreased and the first decrease is in step n itself.

On the mount, if `heroY` > `fakeGround` (unsigned), `heroY` = `fakeGround` (26961-26968).

#### Water and eaters

Start:

- Water: `heroY` - 64 + `relOffY` >= `realWaterLine` (signed), in a stage that is not 7_2 (26014-26022). He is then 64 pixels
  under, deeper than his height. Sound 13 if `dead` is 0, `eaten` = 1, `heroY` + `relOffY`, `relOffX` = `relOffY` = 0
  (26037-26047).
- Eater (object type 8): he stands on it and `eaten` is 0. Sound 13, `eaten` = 1 in the move of the object, so before point 2 of
  the step (8971-8980).

Then in each step, the first being the same one (25983-26002): he looks right, the picture depends on `eaten`, `pushed` = 0,
`eaten` + 1. When it reaches 50: `HeroDead` (no second sound) and `really_dead` = true in the same step.

| `eaten` before the increase | Steps | Picture |
|---|---|---|
| 1 to 9 | 9 | 103 |
| 10 to 19 | 10 | 104 |
| 20 to 49 | 30 | 105 |

49 steps in all. The position does not change, but he is drawn `eaten` pixels lower (31497), so he sinks one pixel per step.
Enemies go on moving.

If he falls into the water while dying, this sequence replaces the rest of the death. No second life is lost, since `dead` is not
0.

## Edge cases

- **Nothing of the fight is reset at a restart.** While he dies, the counter goes up if a stroke type is set and down to 0 if not;
  with water and eaters it does not move. The last step of the death runs as a living one (below) and ends a jump stroke, or any
  stroke if it counts as a landing. If a type is still set after it, the restarted hero stands on guard for one step and lowers
  the sword for 5. After water or an eater the old stroke goes on where it was, as if he had never died. A zone left in `fighting`
  is tested once in the first step of the new life.
- **Marks while dying.** Contact and hits are not computed while `dead` is not 0, so the marks "touched" and "hit" of the last
  living step stay set for the whole death. An enemy that was just hit takes the same hit again each time it stops flashing.
- **Last step of the death.** In the step where `dead` becomes 0 he counts as alive: ground search, contacts and strokes run
  again, though he is frozen. Damaging ground or an enemy there takes a heart, with its sound and a redrawn panel, which the
  restart corrects. Deadly ground would take a second life. In 6_1 this may be followed by a second living step in the same turn.
- **Platform under a dying hero.** The number of the object he stands on is not renewed while `dead` is not 0. If he was on one in
  the last living step, its speed is still added to him during the 25 steps of flight, and its `relOffX`, `relOffY` are subtracted
  once per step (13074-13076) but no longer added back when he is frozen (26619-26631).
- **Lava while dying.** The test goes on and does not look at `dead`. With `pushed` at 0, each step in the lava gives `speedY` = 3
  and `heroY` - 2, even when frozen.
- **Edge of the map.** The zone test is unsigned. If `x1` or `y1` of the zone is negative it becomes a large number and the stroke
  misses everything: looking left closer than 4 to 24 pixels to the left border according to the stroke (17 for the spin looking
  right), or with `heroY` less than `-y1`.
- **Guard and the other controls.** On the ground the routine of the guard runs whenever the counter is not 0, also while he walks
  with fire released. He slides along with picture 53 for the 5 steps.
- **Any counter above 0 on a rope is a stroke.** If he grabs a rope with a jump stroke running, or with the guard not yet lowered,
  the stroke 8 or 9 starts at the index of the counter. If that is beyond its length it is over at once.
- **Lowering while climbing.** The correction `stage` - 1 at counter 3 (26278-26283) is invisible on the ground, because the
  routine sets 53 or 51 afterwards. When he begins to climb down from a rope before the sword is lowered, the picture is one lower
  until the next one is set.
- **Happy pose.** Lava, damaging ground and water still act during it. If he dies, the count of `dead` comes first and the count
  of the pose stops (26055-26067), so he loses a life and the stage restarts as usual, but the picture stays 108 (27388-27392).
  Not for water and eaters, which end the step before that.
- **Dead spider type.** Object type 9 sets `numLives` to 0 again in each step of the death, since its mark stays set. The life it
  took comes back, so it never ends the game.
- **Enemies read `fightType`.** A fighter starts to block or jumps when it is not 0 (14839-14869), also in the cases above where a
  type is set and no stroke is shown.

## Hardware

- **Two frames for a picture.** The eight sprites are copied in two frames, then shown: [hero.md](hero.md). The trail uses the
  sprites 6 and 7 and follows the same rule: its first picture is copied with the first half, the second with the second half
  (31353-31433). In 6_1 both halves are copied in one turn (31381).
- **Trail flag.** `show_schweif` is read when the trail is copied and again when it is placed (31553), while the picture on the
  screen can still be the previous one. When the same picture goes on without its trail, the trail disappears without the delay of
  a new picture.
- **Order.** The trail is in front of the hero: sprites 6 and 7 are sent to the first two hardware sprites (31959-31962), except
  on the mount, where they are also the first two but the body uses other ones (31919-31937).
- **Low lines.** The vertical position of the trail has 8 bits, the hero has 9 (31503-31512, 31578-31582). The trail is wrong
  below line 255 of the display. A port can ignore this.
- **Blinking** is done by not writing the sprite registers in that frame. A port just skips the drawing of the hero and of his
  trail.

## Display between steps

| Can be drawn in between | Must not |
|---|---|
| `heroX`, `heroY` during strokes, knock back and the flight of the death. The trail follows the hero | Pictures, the trail on or off |
| The extra `eaten` pixels while sinking | The first step of `eaten`, when `relOffY` is added |
| | Change of `heroY` when a climb is cancelled or a rope is left: drawn position and `heroY` use other references |
| | Blinking: tied to the value of `pushed`, so to the steps |
| | Restart after `really_dead` |

The hit zones are never interpolated: they use the positions of the steps.

## Not established

| Point | What would settle it |
|---|---|
| Blinking in 6_1. `pushed` falls by 2 per picture there, so it keeps one parity for the whole 2.7 seconds: if it is odd at the end of a picture he never blinks, if it is even he is hidden one picture out of two. A hit by an object or by lava comes before the decrease of its own step (25969, 26034, 26243): odd when it came in the first step of the picture, even in the second. A hit by a damaging tile comes after the decrease (26725): the reverse. **Seen**: the four hits of `media/videos/play/6_1.mp4` (a heart is lost near frames 4772, 8864, 11284 and 22912), all by objects, show the hero in every picture: no blinking at all (seen from 4778 to 4840 and from 8868 to 8994 for the first two). In both the jump of the hit shows two pictures after the hearts (4778, 8868): picture 103, 34 pixels up from 8868 to the top at 8880, falling from 8882, on the saddle at 8894, about 17 pixels aside with the dragon under him, the camera following him up by 43 pixels. Whether an object can hit in the second step there is not established; the interrupt may also read the value between the two steps. Decided by the owner on 2026-12-21: the remake does as the video, no blinking in world 6 (D6 in DEVIATIONS.md) | A trace of `pushed` against the pictures in 6_1 |
| In which frame exactly the first picture without the hero is seen, since the value is read in the middle of the display, possibly before the step is over | A video of a hit, frame by frame, with the value |
