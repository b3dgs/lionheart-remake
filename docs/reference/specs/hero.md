# Hero: states, joystick, moves

## Scope

Everything `DoHero` (25923-27495) does except the fight: joystick, speeds, jump, fall, slopes, ropes, climbing, wobbling at an
edge, platforms, ride of world 5, flight of world 6, drowning, choice of the picture. Also `ShowSprites` (31272-31656), which
places the hero.

| Subject | Document |
|---|---|
| Attacks, hit boxes, damage, loss of a life, pushes by enemies | [hero-fight.md](hero-fight.md) |
| `TestBlocks`, `CheckGround`, `ScanEnemies`, `DoCollisions`: tests of the map and of the objects | [collisions.md](collisions.md) |
| `MoveGegner`, which `DoHero` calls first: the objects | [objects.md](objects.md) |
| `CheckScreen`, camera and forced scrolling | [camera-display.md](camera-display.md) |
| What follows a death or the end of a stage | [game-loop.md](game-loop.md) |

A **step** is one call of `DoHero`. There is one per frame, but two per pass of the loop in world 6 (404-419). In this document
the "new" speeds are the working copies of a step, the "stored" speeds are the variables, written late in the step (26947).

## State

### Bits of `state` (33441-33459)

| Bit | Name | Meaning | Short name here |
|---|---|---|---|
| 0 | `LEFT_RIGHT` | Looks to the right. Clear: to the left | RIGHT |
| 1 | `JUMP_FALL` | In the air, jumping or falling | AIR |
| 2 | `HANGING_ON_CLIMBING_ELEMENT` | Hangs from a ledge (tile flag bit 12), not from a rope | LEDGE |
| 3 | `WACKELN` | Wobbles at an edge, or on a rope | WOBBLE |
| 4 | `HANGING_ON_ROPE` | Hangs, from a rope or from a ledge | HANG |
| 5 | `CLIMBING` | Is pulling himself up, or letting himself down | CLIMB |
| 6 | `FORCE_WACKELN` | Stands on a rope | ONROPE |
| 7 | `KNEELING` | Kneels | KNEEL |

The bits are not exclusive. A hero who climbs up has HANG and CLIMB, one who climbs down has ONROPE, WOBBLE and CLIMB without
HANG.

### Variables

Positions and speeds are longs in 16.16.

| Name | Size, unit | Meaning | Set at the start of a life (3395-3422) |
|---|---|---|---|
| `heroX`, `heroY` | long, pixels | Reference point. The body is the columns `heroX` + 12 to + 19. On the ground, `heroY` is the first line of the ground. **In every spec, `heroY` is the line of his feet**; while he hangs on a rope or an edge it is the line of the rope, where his hands are: his box then ends 52 lines lower (`ON_ROPE`, [collisions.md](collisions.md), box of the hero) | Below |
| `speedX` | long, pixels per step | Positive to the right | 0 |
| `speedY` | long, pixels per step | Positive **upwards**: it is subtracted from `heroY` | 0 |
| `jump_power` | long, pixels per step | Negative: a jump is allowed. 0: not. Positive: boost left in this jump | Kept |
| `speedPointer` | address | Entry of the speed table of the last ground | Kept |
| `ground` | word | Ground type 0 to 7, -1 on an object | Kept |
| `oldHeroX` | long | Whole part of `heroX` at the start of the step. The fraction is always 0.5 (27408, 13071) | |
| `oldHeroY` | long | Whole part of `heroY` at the start of the step, **minus 1**. The fraction is always 0 (27409, 13069-13070) | |
| `oldGround` | word | `ground` at the start of the step (13072) | |
| `oldGroundY` | word, pixels | Line of the ground found in this step, or line of the carrying object before it moved (28499, 28687) | |
| `landed` | word, steps | Time left on his knees after a landing | 0 |
| `stage` | word | Number of the picture wanted. Not the stage of the game | 11 |
| `animCount` | long | Counter of the pictures of the run and of the rope | 0 |
| `climbCount` | word, steps | Progress of a climb, 0 to 55 | |
| `swingFrame`, `swingPower`, `swingLock` | words | Swing: position -3 to 3, target, delay | |
| `wackFrame`, `wackCount` | words | Wobble: picture 0 to 3, delay | |
| `joy` | byte | Joystick of the step: bit 0 left, 1 right, 2 down, 3 up, 6 second button, 7 fire | |
| `pushed` | word, steps | Invulnerability, 135 at a hit ([hero-fight.md](hero-fight.md)) | 0 |
| `pushedFlag` | byte | No control and no change of direction | false |
| `dead` | word, steps | Death, 75 down to 0 | 0 |
| `freeze` | byte | Position does not change any more | false |
| `eaten` | word, steps | Drowned or swallowed, 0: no | 0 |
| `happy`, `happyRequest` | words, steps | Victory pose: running, asked for | 0 |
| `riding`, `flying` | bytes | Sits on the mount (world 5), on the dragon (world 6) | false |
| `spec_flags` | byte | ON_ROPE (bit 0), OFF_ROPE (bit 1): correction of 52 pixels until the new picture is displayed | Kept |
| `climbOffset` | word, pixels | 0 to 52, or 0 to 44 in world 6. Computed by `CheckScreen` (30881-30899) | |
| `relOffX`, `relOffY`, `platformX`, `platformY` | words, longs | Movement of the carrying object. `platformX` is positive to the **left**, `platformY` upwards | |

At the start of a life, only RIGHT is set in `state` (3406-3407). `heroX` is the screen position + 144, fraction 0 (29917-29919).
`heroY` is the screen position + 152, then the ground found by `EnemyGroundCheck` for the point (`heroX` + 8, `heroY`), limited to
`fakeGround`, unsigned (29920-29922, 3457-3466). The variables marked "Kept" are not touched: `fight` neither.

## Constants and tables

### Speeds by ground type (27450-27468)

The entry is chosen by `ground`. `rest` is the speed he tends to without joystick. `tolerance` is the distance up or down within
which he sticks to the ground.

| `ground` | Slope | min | rest | max | tolerance | HANG: min | HANG: rest | HANG: max |
|---|---|---|---|---|---|---|---|---|
| -1 | On an object | -2 | 0 | 2 | 256 | not used | | |
| 0, 1 | Flat | -2 | 0 | 2 | 4 | -1 | 0 | 1 |
| 2 | 30 degrees, down to the right | -1.5 | 0 | 3 | 5 | 0.5 | 1 | 1.5 |
| 3 | 30 degrees, down to the left | -3 | 0 | 1.5 | 5 | -1.5 | -1 | -0.5 |
| 4 | 45 degrees, down to the right | -1 | 1 | 4 | 6 | 0.5 | 1 | 1.5 |
| 5 | 45 degrees, down to the left | -4 | -1 | 1 | 6 | -1.5 | -1 | -0.5 |
| 6 | 60 degrees, down to the right | 0.5 | 1 | 2 | 10 | 0.5 | 1 | 1.5 |
| 7 | 60 degrees, down to the left | -2 | -1 | -0.5 | 10 | -1.5 | -1 | -0.5 |

The tolerances are the same for both tables. The entry -1 of the HANG table exists (27460) but is never reached: `CheckGround`
clears HANG when it finds an object under the hero (28664-28665).

### Accelerations, in 1/65536 of a pixel per step

| Value | Use | Lines |
|---|---|---|
| 10240 | Acceleration on the ground | 26302 |
| 8192 | Acceleration in the air | 26305 |
| 513 | Acceleration with KNEEL or LEDGE | 26313-26317 |
| x 2 | All three, when he looks the other way | 26324, 26351 |
| 4096 | Friction in the air | 26376 |
| 8192 | Friction on the ground, stick to a side | 26379 |
| 12288 | Friction on the ground, stick not to a side | 26385 |
| / 8 | Friction, when the stick is to a side and `ground` < 4 | 26388-26393 |
| 28672 | Gravity | 26885 |
| -524288 | Fastest fall, -8 pixels per step | 26886-26888 |

### Jump

| Value | Use | Lines |
|---|---|---|
| 4.0 | `speedY` at the start | 26523 |
| 35328 | Boost (23 x 1536) | 26518 |
| 27648 | Boost while `flying` (18 x 1536) | 26519-26521 |
| 16896 | Boost from a 60 degree slope (11 x 1536), with a horizontal speed of 2.5 down the slope | 26548-26554 |
| 1536 | Lost by the boost at each step | 26593 |

Heights that follow from the rules below, over level ground, without ceiling:

| Jump | Up held for | Highest point | At step |
|---|---|---|---|
| Normal | 1 step | 20.3 pixels | 10 |
| Normal | 5 steps | 38.4 | 14 |
| Normal | 12 steps | 60.8 | 20 |
| Normal | 23 steps or more | 70.3 | 23 |
| From the dragon, not counting its movement | all along | 46.9 | 18 |
| From 60 degrees | all along | 29.5 | 13 |

## Each frame

The main loop does, in this order: scroll and colours, parallax, `ShowSprites`, water, `DoHero`, `CheckScreen`, drawing of the
objects (376-426). So:

- `ShowSprites` draws the result of the **previous** frame, hero and camera of the same instant.
- `DoHero` works with the camera (`screenX`, `screenY`) and the `climbOffset` left by `CheckScreen` in the previous frame. The
  code of the hero does not read the camera, only the objects do (13078-13099). `realWaterLine` is the one of this frame.
- `CheckScreen` reads `heroX`, `heroY`, `state`, `climbCount`, `flying`. It sets the camera and `climbOffset`. With forced
  scrolling it also **adds the scrolling speed to `heroX`** and keeps him on the screen, between 20 and 230 pixels from its left
  (30626-30687).

In world 6 `DoHero` is called a second time, with `forceX` at 0 for the duration of the call, before the single `CheckScreen`
(404-421). The objects therefore move twice as well.

### 1. Hover, `realFakeGround` (25926-25961)

1. World 5: `realFakeGround` = `fakeGround` + 16.
2. World 5 or 6, only while `monster` is set (boss part): if `currSchwebenY` equals the target `schwebenY`, the target becomes a
   random number 0 to 63 and nothing else moves. Otherwise `currSchwebenY` goes 1 towards the target. Then
   `realSchweben` = `currSchwebenY` >> 3, and it is added to `realFakeGround`.

### 2. Objects (25969)

`MoveGegner` does the following for the hero (13069-13076, 13105, 13152-13169):

1. Saves `oldHeroY` = `heroY` - 1, `oldHeroX`, `oldGround`.
2. Subtracts `relOffX` and `relOffY` of the previous step from the whole parts of `heroX` and `heroY`. Clears the four platform
   variables.
3. When the turn of the object that carries him comes, if `eaten` is 0: `heroY` takes the fraction of the position of the object,
   and so does `heroX` if the stored `speedX` is 0. The object leaves its speed in `platformX`, `platformY`, its drawing offset in
   `relOffX`, `relOffY`.

The old position still contains `relOffX`, `relOffY`, the current one does not until step 12. The cheat that moves the hero with
the mouse ends `DoHero` here (25975).

### 3. Eaten or drowned (25982-26006)

If `eaten` is not 0:

1. RIGHT is set. `stage` = 103 for `eaten` 1 to 9, 104 for 10 to 19, 105 from 20.
2. `pushed` = 0, `eaten` increases by 1.
3. When it reaches 50: `HeroDead`, then `really_dead` is set: the stage restarts at the next frame without the animation of the
   death.
4. `DoHero` ends. The picture sinks by 1 pixel per step, because `ShowSprites` adds `eaten` to the line.

### 4. Water and lava (26014-26047)

The test compares `heroY` + `relOffY` - 64 with `realWaterLine`, signed: from equality on, he is too deep. With `lava` (stage
7_2), it is `heroY` + `relOffY` - 20.

- **Lava**, if `pushed` is 0: `speedY` = 3, `jump_power` = 0, `heroY` - 2, AIR is set, then `HeroDamaged`. The step goes on.
- **Water**: sound 13 unless he is already dying, `eaten` = 1, `relOffY` is put back into `heroY` and the offsets are cleared.
  Step 3 is executed at once, with `eaten` = 1.

Shallower water has no effect on his moves. A stage without water has the line 32767 (3439).

### 5. Dying (26055-26067)

If `dead` is not 0: it decreases by 1. `really_dead` is set when it becomes 0, else cleared. `freeze` is true when it is
below 50. The joystick is taken as released. He thus still moves during 25 steps, then stays still for 50. Continue with step 8.

### 6. Victory (26075-26113)

1. If `happy` is 0, `happyRequest` is not 0, AIR is clear and `landed` is 0: `happy` = `happyRequest` and the request is cleared.
   In any other case where `happy` is 0, go to step 7.
2. `dead` = 0. `happy` decreases by 1. When it becomes 0, `loadAfterHappy` decides: 0, nothing happens and the game goes on.
   Negative, `loadExtro` is set. In both non-zero cases it is cleared and `really_dead` and `loadLevel` are set
   ([game-loop.md](game-loop.md)).
3. The joystick is taken as released. Continue with step 8.

### 7. Joystick (26121-26156)

| Bit of `joy` | Set when |
|---|---|
| 1, right | The stick is to the right |
| 0, left | The stick is to the left and not to the right |
| 2, down | The stick is down |
| 3, up | The stick is up and not down |
| 7, fire | The fire button is down |
| 6 | The second button is down, only read when `sega` (two-button joystick) is set |

Diagonals give two bits. The buttons are levels, not edges. `happy` and `dead` give 0.

### 8. Flight (26162-26210)

`flying_up` and `flying_down` are cleared in every world. The rest only if `flying`:

1. Fire released: `jumpAllowed` is cleared. Fire pressed without any direction: it is set. Fire pressed with a direction:
   unchanged.
2. `jumpAllowed` and up: the fire bit is removed, `fight`, `fightFlag`, `fightType` and `fightDisabled` are cleared. Up stays: he
   will jump.
3. Otherwise the bits down and up are removed from `joy` and go to `flying_down` and `flying_up`, which the dragon obeys at the
   next call of `MoveGegner`.

To leave the dragon: press fire with the stick centred, then push up while holding it. With `sega` this does not work, because the
stick does not jump (step 11): the second button alone does it.

### 9. Pushed (26222-26244)

The working copies are taken: `speedX`, `speedY`, `jump_power`, and the speed entry of `speedPointer`, which is the one of the
**previous** step. Then, if `pushed` is not 0:

1. `pushedFlag` = (`pushed` >= 125). If true, `joy` = 0, and `stage` = 103 if AIR.
2. `pushed` decreases by 1.

A hit stores 135 in step 18, so the following 11 steps are without control. When `pushed` is 0, `pushedFlag` is not touched:
`HeroDead` sets it and it stays until the new life.

### 10. Button (26250-26288)

| Condition, first that applies | Effect |
|---|---|
| Fire pressed and not CLIMB, or an attack runs (`fightType` is not 0) | Rule A |
| `fight` > 0 | `fight` decreases by 1. If it becomes 3 and not AIR, `stage` decreases by 1. Go to step 11 |
| Otherwise | `fight` = 0, `fightFlag` = 0. Go to step 11 |

In the last two cases, and when an attack runs after the button was released, `fightDisabled` is cleared first.

Rule A: `fight` increases by 1. If bit 0 of `fightFlag` is set, or AIR, or `riding`, or `flying`: go to step 11, he keeps his
moves. Otherwise the new `speedX` **is at once** the `rest` speed of the table, RIGHT follows its sign if it is not 0, and the
step continues at "Up is released" in step 11. Down, KNEEL, left and right are not looked at. So an attack on the ground stops him
in one step, keeps KNEEL as it was, and allows a new jump afterwards even if up was held all the time.

### 11. Directions

#### Left and right (26294-26439)

Skipped if CLIMB. `a` is the acceleration, `min`, `rest`, `max` are from the speed entry, `v` is the new `speedX`.

1. `a` = 8192 if AIR. Else 513 if KNEEL or LEDGE. Else 10240.
2. Left pressed:
   1. If RIGHT: `a` is doubled. If HANG also: `stage` = 23, and with LEDGE `stage` = 40, `swingFrame` = 0, `swingLock` = 4.
   2. If `v` >= `min`: `v` -= `a`, and if now `v` <= `min`: `v` = `min`, **skip the friction**.
3. Right pressed: the mirror, with `max`: doubled when not RIGHT, `v` += `a` if `v` <= `max`, and at or above `max`: `v` = `max`
   without friction.
4. Friction in every other case, also after an acceleration that did not reach the limit: `f` = 4096 if AIR, else 8192 with the
   stick to a side, else 12288. With the stick to a side and `ground` < 4 (so also -1), `f` is divided by 8. `v` moves towards
   `rest` by `f` and stops on it.
5. Direction. If bit 0 of `fightFlag` is clear, skip this point while `pushedFlag` is set or `stage` is 16. If `v` is 0: RIGHT is
   unchanged, and with HANG `InitiateSwinging` is called. If not: RIGHT = (`v` > 0).

Consequences:

- A speed beyond the limit, after a change of slope, only comes back by the friction.
- On the flat the run gains 9216 per step (10240 - 1024) and reaches 2.0 at step 15. Released, he stops in 11 steps.
- Turning round loses 21504 per step (20480 + 1024) as long as he looks the old way.
- In the air, `ground` is 0 after the first step: 7680 gained per step, 4096 lost when released.
- With KNEEL or LEDGE the gain of 513 is smaller than the friction of 1024, so `v` falls back to 0. Doubled, 1026, it leaves
  2: not 0, so he turns round. This is the only effect of the 513.
- On 60 degrees `min` and `max` are on the same side: he cannot stop or climb.

`InitiateSwinging` (27820-27837): if `stage` is 23 to 31, `swingLock` = 0, and `swingFrame` and `swingPower` both take, for the
pictures 23 to 31: 2, 3, 3, 3, 2, -2, -3, -3, -2.

#### Down (26445-26485)

KNEEL is cleared. If down is pressed, the first case that applies:

| Condition | Effect |
|---|---|
| AIR | Nothing |
| ONROPE and CLIMB | Nothing |
| ONROPE | CLIMB and RIGHT are set, `speedX` = 0, `jump_power` = 0, `climbCount` = 51 |
| HANG and not CLIMB | He lets go: **go directly to "Starts to fall" of step 15**. The speeds are not applied, the map is not tested |
| CLIMB, or `ground` >= 4, or `riding` | Nothing |
| Otherwise | HANG and LEDGE are cleared, KNEEL is set, `landed` = 0, `speedX` = 0 |

#### Up (26491-26606)

"Up is released" when neither bit 6 nor bit 3 is set. `jump_power` becomes -1: the next jump is allowed. If AIR
and not `pushedFlag`: `stage` = 13.

Otherwise, the first case that applies:

| Condition | Effect |
|---|---|
| HANG | If up, not CLIMB, `jump_power` < 0 and `rest` is 0: he climbs. `oldClimbingDirection` = RIGHT, then CLIMB and RIGHT are set, `speedX` = 0, `jump_power` = 0, `climbCount` = -1. If not, nothing |
| CLIMB | Nothing |
| `sega` and bit 6 not pressed | As "up is released": with two buttons, the stick does not jump |
| AIR | Boost, see below |
| `jump_power` >= 0 | Nothing: the button was not released since the last jump |
| Otherwise | Jump, see below |

**Jump.** AIR is set, WOBBLE, ONROPE and LEDGE are cleared. `speedY` = 4, `stage` = 12, `jump_power` = 35328, or 27648 if
`flying`.

- `ground` < 0: `speedX` -= `platformX` >> 2, `speedY` += `platformY` >> 2, `relOffY` is added to `heroY`, and the four platform
  variables are cleared. `relOffX` is lost: he is displaced by that much to the side. `flying` does not matter here: the dragon is
  an object too.
- `ground` >= 6: `jump_power` = 16896, `speedX` = 2.5, or -2.5 if `rest` is negative.

**Boost.** Only if `jump_power` > 0: it decreases by 1536. If it is now 0: `stage` = 13. If not, it is **added to `speedY`**, and
`stage` = 13 if it is 30000 or less. The pictures 13 are not set while `pushedFlag`. A jump keeps the picture 12 for 4 steps.

In the air, releasing up ends the boost for good, since -1 gives none.

### 12. Movement (26607-26640)

Unless `freeze`, in this order: `heroY` -= `speedY`, `heroY` -= `platformY`, `heroY` += `relOffY`, `heroX` += `relOffX`,
`heroX` += `speedX`, `heroX` -= `platformX`. The speeds are the new ones, the offsets change the whole part only.

If the new `speedY` is negative and not `pushedFlag`: `stage` = 14. This also overrides the 13 of step 11.

### 13. Walls, ceiling, rope (26642-26693)

Skipped when `happyRequest` is not 0. `TestBlocks` is called ([collisions.md](collisions.md)). It uses the new position, but the
**stored** speeds of the previous step: no test of the walls when stored `speedX` = `platformX`, a ceiling only when stored
`speedY` + `platformY` > 0, and a rope or ledge only when not, if AIR or `ground` < 0, and down is not pressed. It sets or clears
LEDGE.

| Result | Effect |
|---|---|
| Ceiling | New `speedY` = -1, `jump_power` = 0. The position is kept |
| Wall | `heroX` = `oldHeroX` (fraction 0.5), new `speedX` = 0 |
| Rope or ledge | Below, and step 14 is skipped |

**Catches a rope or ledge**: new `speedX` and `speedY` = 0, `heroY` = line of the rope (fraction 0), HANG set, AIR cleared,
`landed` = 0, ON_ROPE set, `swingFrame` = `swingLock` = 0, `ground` = type of the slope of the rope. `swingPower` is 3 on a
sloping one. On a horizontal one: `d` = whole part of the stored `speedX` - whole part of `platformX`. If `d` is not 0,
RIGHT = (`d` > 0). `swingPower` = |`d`| + 1, at most 3. The whole part is rounded down, so -0.5 counts as -1. `jump_power` is
kept: up must have been released to climb.

### 14. Ground (26695-26730)

`CheckGround` gives a line `g` (65535: none) and a type. It can change `state`, `heroY`, `stage`, `wackFrame`, `wackCount`,
`spec_flags`, `oldGroundY`, see [collisions.md](collisions.md). Then:

| Condition, first that applies | Effect |
|---|---|
| On a deadly tile and `dead` is 0 | `speedY` = 6, `jump_power` = 0, `heroY` - 1, AIR set, `HeroDead` |
| On a damaging tile and `pushed` is 0 | `speedY` = 6, `jump_power` = 0, `heroY` - 1, AIR set, `HeroDamaged` |

`ground` = type. The speed entry of the new type is chosen, HANG table if HANG is set now.

While dying the ground is not searched: `g` = 65535, type 0.

### 15. Stands, falls or lands (26745-26888)

**Blocked by a 60 degree slope** (26745-26760): if not AIR, `ground` >= 6, `oldGround` < 6 and `g` < `heroY` (it goes up): he
stays where he was. `ground` and the speed entry are the old ones, `heroX` = `oldHeroX`, `heroY` = its value at the start of the
step (fraction 0), new `speedX` = 0, `g` = `heroY`.

Then the first case that applies. Comparisons of `g` with `heroY` are unsigned, on whole pixels.

| Case | Test | Result |
|---|---|---|
| `oldGround` < 0: was on an object (26768-26782) | `g` <= `heroY` | Stands |
| | Otherwise | New `speedX` -= `platformX` >> 1, `speedY` += `platformY` >> 1, offsets cleared, **starts to fall** |
| AIR (26784-26802) | `ground` < 4 and `oldHeroY` > `oldGroundY`, signed | Falls: he was already below that ground |
| | `g` <= `heroY` | Stands |
| | Otherwise | Falls |
| On the ground (26808-26817) | `ground` < 0 | Stands |
| | \|`g` - `heroY`\| <= tolerance | Stands |
| | Otherwise | **Starts to fall** |

The speed `speedY` is not tested. He can land while he still rises, on a slope of 45 or 60 degrees for example.

**Starts to fall** (26823-26833): `heroY` + 2, AIR set, `stage` = 14, WOBBLE and ONROPE cleared. If HANG was set: it is cleared,
`heroY` + 52, OFF_ROPE set. Then falls.

**Falls** (26882-26888): the speed entry becomes flat, `ground` = 0, `speedY` -= 28672 / 65536, not below -8. The gravity comes
after the movement, so it acts in the next step.

**Stands** (26839-26876): `speedY` = 0, `heroY` = `g` with fraction 0, `speedPointer` = new entry. If AIR was set, he lands:

1. `stage` = 15, `landed` = 10, `animCount` = 0, AIR cleared.
2. `fight` = -10000 if it was not 0, `fightType` = 0.
3. `ground` >= 4: new `speedX` = 0 if it goes up the slope.

There is **no damage from a fall** whatever its height, and no sound: the call exists but is disabled (26851).

### 16. Limits of the place (26897-26941)

1. While `do_fake_plf` (boss of 1_3) is set, and not in world 5 nor in the boss part of world 6: `heroCenter` goes up by 1 per
   step to 176.
2. In world 5, in the boss part of world 6 and with `do_fake_plf`: `heroX` is kept between `cageLeft` and `cageRight`, unsigned.
   Out of them, it takes the limit, fraction 0, and the new `speedX` is 0.
3. In the boss part of world 5: `heroCenter` goes up by 1 per step to 176.

### 17. Store (26947) and picture of the death (26953-26979)

The three working copies are stored. If `dead` is not 0, `DoHero` ends after this: RIGHT is set, and `stage` depends on `dead`:

| `dead` | Picture |
|---|---|
| 67 and more | 103 |
| 60 to 66 | 104 |
| 50 to 59 | 105 |
| 49 to 0 | By the last digit: 9, 8 and 1, 0: 105. 7, 6 and 3, 2: 106. 5, 4: 107 |

In world 5, he does not go below `fakeGround`.

### 18. Collisions (26987-26988)

`DoCollisions`, then `DoFireballCollisions` ([collisions.md](collisions.md), [hero-fight.md](hero-fight.md)). They change the
stored variables, which count from the next step on: `heroX`, `heroY`, `speedX`, `speedY`, `jump_power`, AIR, `pushed`. The new
`speedX` that step 19 looks at is still the one before a push, but 0 after a contact with the side of a blocking object
(28284-28285).

### 19. Picture (26994-27392)

`v` is the new `speedX`, `rest` is from the **new** speed entry, not from the one of step 11. The first case that applies. "End"
means step 20.

1. **World 6, not AIR** (26994-27043).
   1. Outside the boss part `flying` = true.
   2. `dir_flag` (forced scrolling wanted) = `forceX` < 0. If not `flying`, go to 2.
   3. `dir_flag` = `currForceX` is not 0. RIGHT is set.
   4. `fight` > 0 and not `fightDisabled`: attack 11, return.
   5. `blowingInTheWind` + 1. `stage` = 117 + ((`blowingInTheWind` >> 2) and 3). End.
2. **World 5** (27047-27085). `riding` = (the line used by `DoCollisions` = `fakeGround`). This line is `heroY` before the
   collisions, + `climbOffset`, + 52 with ON_ROPE. If not AIR: `dir_flag` = `riding`, and if `riding`: RIGHT is set. `fight` > 0
   and not `fightDisabled`: attack 10, return. Else `stage` = 109 + ((`blowingInTheWind` >> 1) and 3). End. In the air `dir_flag`
   is kept, so the forced scrolling goes on.
3. **KNEEL** (27091-27102). `fight` not 0: `DoKneelFight`, return. Else `stage` = 50. End.
4. **HANG and not CLIMB** (27106-27153).
   1. `rest` is 0, not LEDGE and `v` is not 0: moves along the rope. `animCount` += |`v`|. At 6.0 or more: `animCount` = 0,
      `stage` + 1, within 23 to 31: below gives 23, above gives 23. End.
   2. `fight` > 0: `DoHangingFight`, return. `fight` < 0: bit 0 of `fightFlag` is set.
   3. `SwingGenerator`, below. End.
5. **CLIMB** (27157-27229), below. End.
6. **AIR** (27339-27381). Attack in the air if `fight` > 0, see [hero-fight.md](hero-fight.md). Else nothing: `stage` is from the
   steps before. End.
7. `fight` not 0 (27237-27238): `DoStandFight`, return. On 60 degrees with `fight` <= 0 it goes to the slide below.
8. `v` is 0 (27240-27261): `landed` - 1. If not negative: `stage` stays, 15 after a landing. End. Else `landed` = 0,
   `animCount` = 0, and with WOBBLE `WackelGenerator`, else `stage` = 11. End.
9. **Run** (27267-27316).
   1. `stage` is 15, `ground` < 4 and the stick is not to a side: nothing, he glides on his knees. `landed` does not decrease.
      End.
   2. `v` >= 0 with `ground` 6, or `v` < 0 with `ground` 7: slide, below.
   3. `landed` = 0. `animCount` += |`v`|, counted as 3.0 at most.
   4. ONROPE and `v` not 0: ONROPE is cleared, AIR is set, `heroY` + 1. **Walking on a rope makes him fall from it.** He goes
      through it, then catches it with the hands about 49 pixels lower.
   5. If the whole part of `animCount` is 6 or more: `animCount` -= 6.0, `stage` + 1, and 1 if it is 11 or more. End.
10. **Slide** (27322-27333): |`v`| <= 40960 / 65536: `stage` 16. <= 1.125: 17. More: 18. End. While `stage` is 16 the direction
    is not changed (step 11).

After a landing without moving, the picture 15 is kept for 10 steps, the landing included.

#### Swing (27841-27902)

- LEDGE or WOBBLE: `swingLock` - 1. If negative: `stage` = 39, `animCount` = 15.0. After he turned round, 40 is thus kept for 4
  steps.
- Otherwise `swingLock` - 1. If not negative, only `stage` is set. If negative, `swingLock` = 5, and with `p` = `swingPower`,
  `s` = `swingFrame`:

| `p` | `s` = `p` | `s` not `p` |
|---|---|---|
| > 0 | `p` = -`p`, `s` - 1 | `s` + 1 |
| < 0 | `p` = -`p`, less 1 if `rest` is 0, `s` + 1 | `s` - 1 |
| 0 | Nothing | Nothing |

Then, if `rest` is not 0 and |`p`| is not 3, `p` = 3: on a sloping rope the swing never fades. `stage` = 35 + `s`.

Each position lasts 6 steps. The first change comes in the step of the catch.

#### Climb (27164-27229)

RIGHT is set at each step.

| | Down: ONROPE is set | Up |
|---|---|---|
| Counter | `climbCount` - 1, from 51 | `climbCount` + 1, from -1 |
| Picture | 39 + `climbCount` / 5, changed when it is a multiple of 5 | The same |
| End | At 0, step 51 | At 55, step 56 |
| Then | ONROPE, CLIMB, WOBBLE, RIGHT cleared, HANG set, `swingFrame` = `swingLock` = 0, `swingPower` = 2. He looks to the left. The picture is not changed in this step | Rope: CLIMB, HANG, LEDGE cleared, ONROPE and WOBBLE set, RIGHT = `oldClimbingDirection`, `WackelGenerator`. Ledge: CLIMB, HANG, LEDGE, RIGHT cleared: he stands and looks to the **left** |

`heroY` stays on the line of the rope during the whole climb, down and up: standing on it, he has his feet there, hanging, his
hands. Only `climbOffset` moves the camera and the hit box: 0 standing, 52 hanging. It is 52 - min(`climbCount`, 52) both ways. At
the start of the climb up it is 52, since the counter is 0 then.

The first step of the climb down shows the picture 49: the counter goes from 51 to 50 in the same step.

#### Wobble (27910-27941)

`wackCount` - 1. If negative: a random byte `r` gives the next picture and delay:

1. `wackFrame` goes down by 1 if bit 0 of `r` is 1, up by 1 if it is 0. At 0 it always goes up, at 3 always down.
2. `wackCount` = 7 + (bits 1 to 3 of `r`): the picture is kept for 8 to 15 steps.

`stage` = 19 + `wackFrame`. The wobble at an edge is started by `CheckGround`, with `wackCount` = 5 and `wackFrame` = 0
(28778-28780): 5 steps for the first picture.

### 20. End (27387-27395)

If `happy` is not 0: `stage` = 108, RIGHT set. The branches marked "return" do not come here.

## Table of the transitions

"Stand" is a state without AIR, HANG, CLIMB, KNEEL. The step of this document is in brackets.

| From | To | When |
|---|---|---|
| Stand | Run | Left or right [11] |
| Run | Stand | `speedX` reaches 0: 60 degrees and 45 degrees have no stand, `rest` is not 0 there [11] |
| Run | Slide | On 60 degrees, moving down [19.9] |
| Stand, run | Kneel | Down, `ground` < 4, not ONROPE, not `riding` [11] |
| Kneel | Stand | Down released, unless an attack keeps KNEEL [10, 11] |
| Stand, run, slide, ride, flight | Jump | Up or second button, after a release [11] |
| Stand, run, slide | Fall | No ground within the tolerance [15] |
| Stand | Wobble | One foot without ground, speed 0, no attack: `CheckGround` [14] |
| Wobble | Stand | Both feet on the ground [14] |
| Jump | Fall | `speedY` < 0, or ceiling. The same bit AIR, only the picture changes [12, 13] |
| Jump, fall | Stand or run | Ground reached [15] |
| Jump, fall | Hang | Rope or ledge at hand height, not rising, down released [13] |
| Hang | Moves along | Left or right on a horizontal rope, not on a ledge [11, 19.4] |
| Hang | Fall | Down, or end of the rope: `heroY` + 54 [11, 15] |
| Hang | Climb up | Up after a release, horizontal rope or ledge [11] |
| Hang | Stand on an object | An object under the feet: `CheckGround` clears HANG and adds `climbOffset` to `heroY` [14] |
| Climb up | On the rope, wobbling | 56 steps, rope [19.5] |
| Climb up | Stand, looking left | 56 steps, ledge [19.5] |
| On the rope | Climb down | Down [11] |
| Climb down | Hang | 51 steps [19.5] |
| On the rope | Fall, then hang | Any horizontal speed [19.9] |
| On the rope | Jump | Up [11] |
| Climb | Fall or push | `HeroDamaged` clears CLIMB and corrects `heroY` ([hero-fight.md](hero-fight.md)) |
| Jump, fall | Ride | `heroY` = `fakeGround` in world 5 [19.2] |
| Jump, fall | Flight | On the dragon in world 6 [19.1] |
| Any | Drowning | Too deep [4], or swallowed by an object |
| Any | Dying | `dead` = 75 [5, 17] |
| Not AIR, `landed` = 0 | Victory | `happyRequest` [6] |

## Events

### Carried by a platform

`CheckGround` finds the object, gives type -1 and remembers its number. In the next steps the object moves before him and he adds
its movement in step 12. His own speed is relative to it: limits of the flat ground, friction divided by 8 with the stick to a
side.

- Leaving it by walking: half its speed is added [15]. By jumping: a quarter [11].
- The **step of a jump from an object** differs from a jump from the ground. `oldGround` is still -1, so after the rise of 4
  pixels "Starts to fall" applies: `heroY` + 2, `stage` = 14. The jump is 2 pixels lower and shows the picture 14, until the boost
  sets 13.

### Ride, world 5

The ground is at least at `fakeGround` = map height x 16 - 80 (4357-4360) wherever the map has none above it: `CheckGround`
returns this line, type 0. On this line he rides. The mount follows him, its speed is the forced scrolling, his own speed is added
to it: at most 2 pixels per step more or less. He cannot kneel there, can jump, and can move during an attack. On a platform
`riding` is false, so the forced scrolling is off.

The mount has 14 pictures. `blowingInTheWind` is their number (4850-4855), so the rider shows 109, 109, 110, 110, 111, 111, 112,
112, 109, 109, 110, 110, 111, 111. He is drawn with the vertical offset of the mount (4859, 5190): 0, -1, -2, -3, -1, 1, 1, 0, -1,
-2, -4, -1, 1, 1. Only the drawing changes, not `heroY`.

### Flight, world 6

The dragon is an object that he stands on: `ground` is -1. Up and down do not move the hero but the dragon, by 2 pixels per step
(21520-21527), which carries him. Left and right are his own speed, at most 2 pixels per step, and the dragon aligns to him
(21505-21510). All these speeds are per call of `DoHero`, so twice that per pass of the loop. In the boss part, `flying` is
decided by the dragon when it changes its picture: true if it carries him (11851-11852). See
[objects-castle-flight.md](objects-castle-flight.md).

## Place and picture on the screen: `ShowSprites`

### Change of picture (31272-31433)

The picture wanted is `stage` with the direction. It is copied into a hidden buffer in two frames, then displayed:

1. Same as the displayed one: nothing to copy.
2. Not yet half copied: the first half is copied. The old picture stays.
3. Half copied and still wanted: the second half is copied, the new picture is displayed **from this frame on**, `spec_flags` = 0.

So a new `stage` set by `DoHero` in frame n is seen in frame n + 2. A picture wanted for a single frame is never seen. If the wish
changes after the first half, the copy starts again with the new one. The last half copied is remembered: if the wish returns to
it later and no other copy was started in between, only the second half is missing.

In world 6, both halves are copied in the same frame (31381-31382): seen in frame n + 1.

There are no pictures to the left for 41 to 49, 104 to 108 and 109 to 124. If one were wanted, the displayed one would stay
(31305-31307). The code sets RIGHT for all of them.

The trail of the sword is copied with each half if `show_schweif` is set in that frame, and displayed if it is set in the frame of
the display.

### Position (31458-31528)

With `fakeX`, `fakeY` the camera, `offX`, `offY` from the table below for the **displayed** picture and its direction:

| Edge of the picture, in pixels of the map | Value |
|---|---|
| Left, first column | `heroX` + 2 + `offX` |
| Last line | `heroY` + `offY` - 1 + corrections |

The fractions are ignored. Corrections of the line, all added:

| Condition | Value |
|---|---|
| ON_ROPE | + 52 |
| OFF_ROPE | - 52 |
| World 5, not `riding`, or world 6, not `flying` | - `realSchweben` |
| World 5, `riding` | + offset of the mount |
| Always | + `eaten` |

ON_ROPE and OFF_ROPE compensate that `heroY` jumped by about 52 pixels when he caught or left a rope while the old picture is
still displayed. `DoCollisions` also adds 52 for ON_ROPE. In the step after the catch, `climbOffset` is already 52 and ON_ROPE is
still set, so the hit box is 52 pixels too low during that one step.

### The 2 pixels of question A18

The code places the first column of the sprite at `heroX` - `fakeX` + 129 + `offX` (31516-31520), as a sprite coordinate. The
column m of the map is at the display position m - `fakeX` + 128: 129 is the first pixel fetched, the fine scroll is 15 - (`fakeX`
mod 16), and the fetch starts one tile after the one of `fakeX` (30353-30356, 30384). That is 1 pixel. The sprite hardware shows a
sprite 1 pixel to the right of its coordinate, which makes 2.

Measured again on the starts of 1_1, 3_2, 4_1 and 7_1, where the map and `fakeX` are known and `heroX` = `fakeX` + 144: the first
column of the standing picture is at `fakeX` + 148. It is the table that adds the other 2: `offX` of the picture 11 is +2 to the
right. The value 146 of A18 is the place where `heroX` itself is drawn.

**To the left**: the 2 pixels are the same, since the same line of code adds them before the direction is looked at. Only `offX`
changes: -2 for the picture 11. The columns are swapped (31629-31633), and the mirrored picture covers the same width from its
left edge. So the standing picture starts at `heroX` + 4 to the right, at `heroX` to the left. For this picture the axis of the
mirror is the middle of `heroX` + 17 and + 18, 2 pixels to the right of the middle of the body used for the collisions
(`heroX` + 12 to + 19).

### Table of the pictures (33472-33864)

`n`: width in columns of 16 pixels, `h`: height, `L` and `R`: `offX` to the left and to the right, `Y`: `offY`. 0 and 73 to 75 are
empty.

| # | n | h | L | R | Y | | # | n | h | L | R | Y | | # | n | h | L | R | Y |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 2 | 59 | 0 | 0 | 0 | | 42 | 3 | 59 | 0 | 0 | 54 | | 86 | 3 | 37 | -16 | -2 | 0 |
| 2 | 2 | 59 | 0 | 0 | 0 | | 43 | 4 | 49 | 0 | -6 | 41 | | 87 | 3 | 50 | -12 | -1 | -5 |
| 3 | 2 | 59 | 0 | 0 | 0 | | 44 | 4 | 45 | 0 | -10 | 34 | | 88 | 3 | 61 | 2 | -18 | 60 |
| 4 | 2 | 59 | 0 | 0 | 0 | | 45 | 3 | 44 | 0 | -3 | 23 | | 89 | 2 | 59 | 4 | -4 | 58 |
| 5 | 2 | 59 | 0 | 0 | 0 | | 46 | 3 | 30 | 0 | -5 | 1 | | 90 | 2 | 69 | 3 | -3 | 60 |
| 6 | 2 | 59 | 0 | 0 | 0 | | 47 | 2 | 34 | 0 | 3 | 0 | | 91 | 3 | 62 | -15 | -1 | 61 |
| 7 | 2 | 59 | 0 | 0 | 0 | | 48 | 2 | 41 | 0 | -3 | 0 | | 92 | 2 | 63 | -7 | 7 | 62 |
| 8 | 2 | 59 | 0 | 0 | 0 | | 49 | 2 | 47 | 0 | 0 | 0 | | 93 | 2 | 65 | 2 | -2 | 64 |
| 9 | 2 | 59 | 0 | 0 | 0 | | 50 | 2 | 38 | -2 | 2 | 0 | | 94 | 3 | 65 | -9 | -7 | 64 |
| 10 | 2 | 59 | 0 | 0 | 0 | | 51 | 2 | 39 | 1 | -1 | 0 | | 95 | 3 | 64 | -12 | -4 | 63 |
| 11 | 2 | 57 | -2 | 2 | 0 | | 52 | 2 | 45 | 0 | 0 | 0 | | 96 | 3 | 62 | -13 | -3 | 61 |
| 12 | 2 | 55 | 4 | -2 | 0 | | 53 | 2 | 57 | -2 | 2 | 0 | | 97 | 3 | 61 | -12 | -4 | 60 |
| 13 | 2 | 51 | 1 | 1 | -5 | | 54 | 2 | 64 | 0 | 0 | 0 | | 98 | 2 | 63 | 7 | -10 | 6 |
| 14 | 3 | 56 | -7 | -7 | -1 | | 55 | 2 | 64 | -1 | 1 | 0 | | 99 | 2 | 71 | 7 | -10 | 6 |
| 15 | 2 | 51 | -1 | 1 | 0 | | 56 | 3 | 57 | -3 | -13 | 0 | | 100 | 3 | 79 | -4 | -15 | 6 |
| 16 | 3 | 59 | -6 | -12 | 1 | | 57 | 3 | 56 | -5 | -11 | 0 | | 101 | 3 | 62 | -9 | -10 | 5 |
| 17 | 3 | 64 | -2 | -17 | 6 | | 58 | 2 | 56 | -3 | 3 | 0 | | 102 | 3 | 61 | -9 | -10 | 4 |
| 18 | 3 | 63 | -1 | -18 | 6 | | 59 | 3 | 55 | -18 | 2 | 0 | | 103 | 2 | 56 | 0 | 0 | 0 |
| 19 | 3 | 55 | -8 | -11 | 0 | | 60 | 2 | 56 | 1 | -1 | 0 | | 104 | 2 | 56 | 0 | 0 | 0 |
| 20 | 2 | 56 | 4 | -7 | 0 | | 61 | 2 | 71 | -2 | 2 | 0 | | 105 | 2 | 56 | 5 | -5 | 0 |
| 21 | 1 | 56 | 8 | 6 | 0 | | 62 | 3 | 59 | -16 | 0 | 0 | | 106 | 2 | 56 | 5 | -5 | 0 |
| 22 | 3 | 54 | -7 | -11 | 0 | | 63 | 2 | 57 | 0 | 0 | 0 | | 107 | 2 | 56 | 5 | -5 | 0 |
| 23 | 1 | 63 | 7 | 9 | 62 | | 64 | 2 | 49 | 0 | 0 | -9 | | 108 | 2 | 63 | 0 | 3 | 0 |
| 24 | 2 | 62 | -1 | 1 | 61 | | 65 | 2 | 44 | 0 | 0 | -15 | | 109 | 2 | 37 | 0 | 3 | -10 |
| 25 | 3 | 57 | -13 | -4 | 56 | | 66 | 2 | 44 | -2 | 2 | -16 | | 110 | 2 | 37 | 0 | 3 | -10 |
| 26 | 2 | 62 | -2 | 0 | 61 | | 67 | 2 | 45 | 1 | -1 | -17 | | 111 | 2 | 37 | 0 | 3 | -10 |
| 27 | 1 | 64 | 4 | 11 | 63 | | 68 | 2 | 43 | 1 | -2 | -17 | | 112 | 2 | 37 | 0 | 3 | -10 |
| 28 | 2 | 62 | -3 | 4 | 61 | | 69 | 2 | 44 | 4 | -6 | -15 | | 113 | 2 | 52 | -7 | -4 | -10 |
| 29 | 2 | 59 | 0 | 2 | 58 | | 70 | 3 | 48 | 0 | -17 | -10 | | 114 | 2 | 52 | -7 | -4 | -10 |
| 30 | 3 | 49 | -5 | -7 | 48 | | 71 | 3 | 55 | 3 | -21 | -1 | | 115 | 2 | 52 | -7 | -4 | -10 |
| 31 | 2 | 60 | 1 | 1 | 59 | | 72 | 3 | 65 | -4 | -14 | 0 | | 116 | 2 | 52 | 0 | 3 | -10 |
| 32 | 2 | 49 | 9 | -9 | 48 | | 76 | 2 | 55 | 3 | -2 | 0 | | 117 | 2 | 43 | 0 | 3 | 0 |
| 33 | 2 | 59 | 1 | -1 | 58 | | 77 | 3 | 54 | -1 | -14 | -1 | | 118 | 2 | 43 | 0 | 3 | 0 |
| 34 | 2 | 61 | 0 | 0 | 60 | | 78 | 2 | 63 | 3 | -2 | 0 | | 119 | 2 | 43 | 0 | 3 | 0 |
| 35 | 2 | 63 | 0 | 0 | 62 | | 79 | 1 | 74 | 7 | 9 | 1 | | 120 | 2 | 43 | 0 | 3 | 0 |
| 36 | 2 | 62 | 0 | 0 | 61 | | 80 | 3 | 57 | -18 | 3 | 1 | | 121 | 2 | 62 | 0 | -6 | 0 |
| 37 | 2 | 57 | -5 | 5 | 56 | | 81 | 2 | 56 | -8 | 9 | 1 | | 122 | 2 | 62 | 0 | -6 | 0 |
| 38 | 2 | 53 | -11 | 11 | 52 | | 82 | 2 | 42 | 0 | 0 | 0 | | 123 | 2 | 62 | 0 | -6 | 0 |
| 39 | 3 | 65 | -7 | -9 | 64 | | 83 | 2 | 41 | 1 | -1 | 0 | | 124 | 2 | 62 | 0 | 0 | 0 |
| 40 | 2 | 66 | 0 | 1 | 65 | | 84 | 3 | 40 | -6 | -10 | 0 | | | | | | | |
| 41 | 2 | 56 | 0 | 2 | 53 | | 85 | 3 | 38 | -7 | -10 | 0 | | | | | | | |

### Trails (33869-34031)

Each is 16 pixels wide, in front of him. `L`, `R`: added to the left edge of the picture. `top`: added to the **first** line of
the picture. `h`: height.

| Picture | L | R | top | h | Second: L | R | top | h |
|---|---|---|---|---|---|---|---|---|
| 56 | 26 | 6 | -4 | 14 | | | | |
| 57 | 36 | -3 | 5 | 27 | | | | |
| 58 | 32 | -16 | 26 | 10 | 16 | 0 | 27 | 10 |
| 59 | 17 | 15 | 23 | 12 | 1 | 31 | 24 | 12 |
| 61 | 8 | 8 | 1 | 16 | 24 | -8 | 2 | 26 |
| 62 | 3 | 28 | -10 | 19 | | | | |
| 66 | -5 | 21 | 1 | 11 | | | | |
| 67 | -6 | 20 | 2 | 13 | | | | |
| 68 | -4 | 20 | 0 | 9 | | | | |
| 69 | 15 | 1 | 1 | 7 | | | | |
| 70 | 28 | 4 | 0 | 10 | 12 | 20 | 1 | 10 |
| 71 | 31 | 0 | -2 | 16 | 15 | 16 | -1 | 5 |
| 72 | 39 | -6 | 10 | 19 | | | | |
| 77 | 26 | 6 | 12 | 13 | | | | |
| 78 | 22 | -6 | 0 | 27 | | | | |
| 79 | 16 | -16 | 1 | 20 | 0 | 0 | 1 | 20 |
| 80 | 20 | 12 | -16 | 10 | 4 | 28 | -14 | 27 |
| 81 | -7 | 23 | -6 | 47 | | | | |
| 89 | 21 | -5 | 1 | 27 | | | | |
| 90 | 23 | -6 | 1 | 20 | 7 | 10 | 1 | 20 |
| 91 | 20 | 12 | -10 | 10 | 4 | 28 | -8 | 27 |
| 92 | -6 | 22 | 1 | 47 | | | | |
| 95 | 7 | 25 | 5 | 15 | | | | |
| 96 | -2 | 35 | 7 | 24 | | | | |
| 97 | -6 | 38 | 13 | 37 | | | | |
| 99 | 14 | 3 | 0 | 14 | | | | |
| 100 | 26 | 6 | 1 | 15 | 10 | 22 | 1 | 15 |
| 101 | -2 | 34 | -11 | 30 | | | | |
| 102 | -6 | 39 | 4 | 40 | | | | |
| 115 | 0 | -7 | 0 | 17 | 0 | 9 | 0 | 17 |
| 116 | 0 | -1 | 1 | 13 | 0 | 15 | 1 | 13 |
| 123 | 0 | -7 | 0 | 17 | 0 | 9 | 0 | 17 |
| 124 | 0 | -1 | 1 | 13 | 0 | 15 | 1 | 13 |

### Uses

| Pictures | Use |
|---|---|
| 1-10, 11 | Run, stand |
| 12, 13, 14, 15 | Jump, end of the boost, fall, landing |
| 16-18 | Slide, slow to fast |
| 19-22 | Wobble |
| 23-31, 32-38 | Along a rope, swing |
| 39-49 | Climb. 39 also hanging from a ledge, 40 turning round there |
| 50, 51-54 | Kneel, transitions of the attacks |
| 55-72, 76-102 | Attacks |
| 103-107, 108 | Hit and death, victory |
| 109-112, 113-116 | Ride, attack |
| 117-120, 121-124 | Flight, attack |

### Blinking

While `pushed` is not 0, he is not displayed when it is a multiple of 4 (31900-31904).

## Edge cases

- `oldHeroX` has the fraction 0.5: a hero stopped by a wall is always put at .5, whatever his fraction was.
- Step 11 always uses the speed entry chosen in the previous step: `speedPointer` is read in step 9 and written in step 15.
- `fight` is -10000 after an attack. While the button is held it goes up again by 1 per step, and stays negative for 200 seconds.
  It is cleared when the button is released.
- With `fight` not 0 on a 60 degree slope, `DoStandFight` enters the slide without taking the absolute value of the speed
  (27694-27701). To the left the speed is negative, so the picture is always 16.
- With two buttons, down and the second button at once give KNEEL and AIR together: he jumps with `speedX` = 0, and the first step
  shows the picture 50.
- Death on an object: `CheckGround` is not run any more, so the object keeps him as its passenger. While `freeze` is set,
  `relOffX` and `relOffY` are still subtracted by `MoveGegner` but not added again: he drifts by that much at each step if they
  are not 0.
- Letting go of a ledge leaves LEDGE set as long as down is held, because `TestBlocks` then returns before clearing it
  (28012-28017, 28070-28073). On the ground it does not clear it either. Kneeling or a jump does. If he lands on a slope of 45
  degrees, where he cannot kneel, he slides and cannot run (acceleration 513) until he jumps or falls with down released.
- `pushedFlag` blocks the pictures 13 and 14 but not the 14 of "Starts to fall" nor the 15 of a landing.
- If an attack is running when the victory starts, its pictures are shown until it ends, because the attacks return before
  step 20.
- `HeroDead` in step 14 gives `dead` = 75 in the same step: step 17 uses the picture 103 at once, and the collisions are skipped.
  In step 18 the effect starts with the next step.
- `realFakeGround` is not reset in world 6, it grows at each step of the boss part by `realSchweben` (25932 is only for world 5).
  No reader of it was found for that world: `EnemyGroundCheck` uses it in world 5 only (24259-24263).

## Hardware

| What | Original | Port |
|---|---|---|
| Joystick | `JOY1DAT`: bit 1 right, bit 9 left, down and up are the exclusive or of two bits | Four booleans and the priorities of step 7 |
| Fire, second button | CIA A port A bit 7, `POTGOR` bit 14, low when pressed (26145, 26152) | Booleans, read once per step |
| Random | Step 1: beam position. Wobble: beam position and CIA B clock (27914-27916) | Any generator, recorded in the traces |
| Picture | 2 to 8 sprites, 2 per column, 15 colours. The 1 pixel of the sprite hardware | The map position given above |
| Copy in two frames | Saves time | To be kept: it delays the pictures by one frame |
| Trail below line 255 of the beam | The bit 8 of the line is never set (31576-31614) | The window ends at line 255: only a part below it could be affected |

## Display between steps

| Value | Between two steps |
|---|---|
| `heroX`, `heroY` against the camera | Yes |
| Offset of the mount, hover, `eaten` | Yes |
| Picture, direction, trail, blinking, `offX`, `offY` | No: as in the last step |

Not to be drawn in between:

- The catch and the release of a rope: `heroY` jumps by about 52. Use the corrected line (`heroY` with ON_ROPE or OFF_ROPE), and
  when a frame clears one of them, start from the place of the new picture.
- `HeroDamaged` during a climb, which moves `heroY` the same way. An object that takes him from a rope: `heroY` + `climbOffset`.
- Start of a life, entry in a boss part.
- A wall or a cage: it is a correction inside one step, only the final position of the step counts.

## Not established

| Point | What would settle it |
|---|---|
| That the sprite is 1 pixel to the right of its coordinate is measured (emulator), not found in the code | The hardware manual |
| Place facing left on a screen: from the code only, no capture with a known `heroX` was used | A trace with `heroX`, `fakeX` and a screenshot facing left |
| Whether an object with an offset ever carries a dying hero, so that the drift is visible | A trace of a death on a platform |
