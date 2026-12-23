# Collisions

How the hero meets the map and the objects. Line numbers are those of `sources/lion.s`.

## Scope

| Covered here | Elsewhere |
|---|---|
| Walls, ceiling, ropes to catch, ground under both feet, height of slopes, platforms, snapping to the surface, contacts with objects, hits given to objects | Speeds, jump, states, what the hero does on a rope: [hero.md](hero.md) |
| When damaging ground and objects hurt, and the throw back | Loss of hit points, invincibility, death, box and strength of each stroke: [hero-fight.md](hero-fight.md) |
| The flags given to the objects | What the objects do with them, ground search of the objects: [objects.md](objects.md) |

The data is in [map.md](../formats/map.md): one word per tile with five flags, one byte of ground per cell.

## State

| Name | Size | Meaning |
|---|---|---|
| `heroX`, `heroY` | 16.16 | Position. On the ground, `heroY` is the line of the surface. On a rope, it is the line of the rope: the feet are 52 lower |
| `oldHeroX` | long | `heroX` at the start of the step, fraction always `$8000` (13071, 27408) |
| `oldHeroY` | long | Whole part of `heroY` at the start of the step **minus 1**, fraction 0 (13069-13070, 27409) |
| `speedX`, `speedY` | 16.16 | Speeds. `speedY` is positive upwards. In this document, the stored values, see below |
| `platformX`, `platformY` | 16.16 | Motion of the platform that carries him, **subtracted** from the position ([objects.md](objects.md#one-object-in-the-step)) |
| `relOffX`, `relOffY` | words | Offset of the animation of the platform, included in `heroX`, `heroY` during the step |
| `climbOffset` | word | Distance from `heroY` to the feet when he hangs or climbs. Computed by the camera (30881-30899), so it is the one of the **previous** turn |
| `ground` | word, signed | -1: on an object. 0 to 7: slope code of the ground, also 0 in the air |
| `oldGround` | word | `ground` at the start of the step |
| `oldGroundY` | word | Line of the ground found at the last search; for an object, the top of its box in the step before |
| `currGegnerBits` | word | Slot under the feet, -1 for none |
| `deadHit`, `spitzenHit` | bytes | Deadly or damaging ground found |
| `pushed` | word | Invincibility after a damage, 135 down to 0 |
| `fighting`, `fightX1`, `fightX2`, `fightY1`, `fightY2` | words | Box of the stroke of the previous step, 0 in `fighting` for none |
| `noGround` | byte | No ground, no walls, no throw back: a part of the flight ([objects-castle-flight.md](objects-castle-flight.md)) |
| `ON_ROPE` | bit of `spec_flags` | He has just caught a rope. Cleared when his new picture is complete (31393) |

Bits of `state` used here (33441-33448): `JUMP_FALL` (in the air), `HANGING_ON_ROPE`, `HANGING_ON_CLIMBING_ELEMENT`, `CLIMBING`,
`WACKELN` (he sways to keep his balance), `FORCE_WACKELN` (he walks on a rope), `LEFT_RIGHT` (set: looks to the right),
`KNEELING`.

## Constants and tables

Positions tested, relative to the hero:

| Point | Position | Lines |
|---|---|---|
| Left foot, left side of the body | `heroX + 12` | 27962-27963, 28517-28518, 28177-28178 |
| Right foot, right side of the body | `heroX + 19` | 27969-27970, 28540-28541, 28181-28182 |
| Middle, for head and ropes | `heroX + 16` | 27982-27983, 28179-28180 |
| Walls | Cell of `oldHeroY` and the 3 cells above | 27964, 28092-28099 |
| Head | `oldHeroY - 48` | 27986-27987 |
| Start of the search of the ground | `heroY - 16` | 28801 |

### Height of the ground

`FoundGround` (28885-28962), same formulas as `EnemyGroundCheck` (24271-24348). Input: ground byte, position x. `c = x AND 15`.
The result is added to the top of the cell.

| Slope (bits 0-1) | Bit 3 clear: goes down to the right | Bit 3 set: goes down to the left | Then | Slope code |
|---|---|---|---|---|
| 0 | 0 if bit 5 is set, else no ground here | same | | 0 |
| 1 (30 degrees) | `c >> 1` | `7 - (c >> 1)` | + 8 if bit 5 is clear | 2, 3 |
| 2 (45 degrees) | `c` | `15 - c` | + 8 if bit 5 is set | 4, 5 |
| 3 (60 degrees), bit 5 clear | `2 * (c AND 7)` | `14 - 2 * (c AND 7)` | | 6, 7 |
| 3, bit 5 set | same if `c < 8`, else no ground here | same if `c >= 8`, else no ground here | | 6, 7 |

With slope 2 and bit 5 set the result goes up to 23: it can be in the cell below.

Tolerance, to stay on the ground while walking (last column of the speed tables, 27450-27468):

| Slope code | 0, 1 | 2, 3 | 4, 5 | 6, 7 |
|---|---|---|---|---|
| Pixels | 4 | 5 | 6 | 10 |

## Each frame

All this is inside one call of `DoHero`. World 6 makes two calls per turn. Order:

1. The objects move (`MoveGegner`). `oldHeroX`, `oldHeroY`, `oldGround` are saved there, and the offset of the old platform is
   taken from his position.
2. Joystick and new speeds, in registers. The stored `speedX` and `speedY` are still those of the end of the previous step.
3. New position, unless `freeze` (26622-26629): `heroY = heroY - newSpeedY - platformY + relOffY`, `heroX = heroX + relOffX +
   newSpeedX - platformX`.
4. [Walls, ceiling, ropes](#walls-ceiling-ropes), unless `happyRequest` is set.
5. [Ground](#ground), unless a rope was caught.
6. [Put on the surface](#on-the-surface), or fall.
7. If `dead` is 0: [contacts with the objects](#contacts-with-the-objects), then [hits given](#hits-given), then the fire balls of
   the flight.
8. New picture of the hero. The box of the stroke is computed here, for the next step.

### Walls, ceiling, ropes

`TestBlocks` (27947-28073). If `dead` or `noGround` is set: clear `HANGING_ON_CLIMBING_ELEMENT`, no result. Else three tests with
the new `heroX` and the **old** height.

**Wall.** `v = speedX - platformX`, the motion of the previous step against the new motion of the platform.

| `v` | Column | Bit of the ground byte that blocks |
|---|---|---|
| 0 | Not tested | |
| negative | `heroX + 12` | 2: wall on the right side of the cell |
| positive | `heroX + 19` | 3: wall on the left side of the cell |

Four cells are read, from the row `oldHeroY >> 4` upwards. A cell blocks if the bit is set and its slope is 0. The flags of the
tile are not read.

**Ceiling, when going up**: `speedY + platformY > 0`. If the cell of the head (`heroX + 16`, `oldHeroY - 48`) has bit 4: head
crash. Nothing more is tested, ropes included.

**Rope, when not going up.** Tested only if he was on an object (`ground < 0`) or in the air, and the joystick is not down
(28012-28017). Else the test ends and `HANGING_ON_CLIMBING_ELEMENT` is kept.

1. Read the tile of the cell of the head. `CLIMBING_ELEMENT`: set `HANGING_ON_CLIMBING_ELEMENT` and take this cell. Else `ROPE`:
   take it. Else do the same with the cell below. Neither: go to 4.
2. Line of the rope `r`: the height above at `heroX + 16`. No slope and bit 5 clear: go to 4.
3. Caught if `heroY - 49 >= r` and `oldHeroY - 48 <= r`, unsigned. With the place `p` of the hero at the start of the step: `p -
   49 <= r <= heroY - 49`. His hands have crossed the line in this step.
4. Not caught: clear `HANGING_ON_CLIMBING_ELEMENT`.

**Effects**, in this order (26647-26693):

| Result | Effect |
|---|---|
| Head crash | `speedY = -$10000`, `jump_power = 0`. The position is not corrected |
| Wall | `heroX = oldHeroX`, so the fraction becomes one half, `speedX = 0`. The motion of the platform is cancelled too |
| Rope | `heroY = r`, fraction 0. Both speeds 0. `HANGING_ON_ROPE` set, `JUMP_FALL` cleared, `ON_ROPE` set. `ground` = slope code. The ground is not searched in this step. `landed` and the swing: [hero.md](hero.md) |

### Ground

`CheckGround` (28513-28790). `deadHit` and `spitzenHit` are cleared just before (26696). With `dead` set, the result is "no
ground" at once.

**Search on one column**, `ScanGround` (28800-28881). Inputs x, y. Result: line and value, or none (line 65535, value 0).

1. Row `y >> 4`, logical. Last row of the map or more, or `noGround`: none.
2. Three cells downwards. A cell is skipped if its six low bits are 0, and, for a `ROPE` tile:

| State | Cells accepted |
|---|---|
| In the air, or on an object at the previous step | All but ropes |
| On the ground | All |
| `HANGING_ON_ROPE`, not on a climbing element | Ropes only |
| `HANGING_ON_ROPE` and `HANGING_ON_CLIMBING_ELEMENT` | All |

   The first line wins: these tests are made in the order `ground < 0`, `JUMP_FALL`, then hanging (28833-28845).
3. Height from the table above. "No ground here": next cell.
4. Value: high byte of the tile word (flags in bits 11 to 15, three bits of the tile number in 8 to 10), low byte the slope code.

**For one foot**: search from `heroY - 16`. If the line found is 16 pixels or more above `heroY` (`line - heroY <= -16`), search
again from `heroY`. So he can step up by 15 pixels at most.

**Both feet**, `L` at `heroX + 12` and `R` at `heroX + 19`:

| Case | Line | Value | Feet with ground |
|---|---|---|---|
| None | None | 0 | None |
| Only one | That one | That one | That one |
| `L - R >= 16` | `R` | Right | Right |
| `L - R <= -16` | `L` | Left | Left |
| Else | `(L + R) >> 1` | The one with the greater low byte, the right one if equal | Both |

**Invented ground** (28632-28643). In the boss stage of world 1 (`do_fake_plf`), line `fakeGround`, value 0, both feet, always. In
the ride the same, if the line is `>= fakeGround`, unsigned, or if there is none.

**Objects**, `ScanEnemies` (28429-28509), at the same two columns. `feet = heroY + climbOffset`. An object counts if:

- `WALKABLE_NMY` is set and `geg_initDelay >= 0`;
- `y1 <= feet`: its top is not under his feet;
- `oldHeroY <= geg_oldY`: one pixel of margin, he was not under its old top;
- `x1 <= column <= x2`.

For each foot the highest `y1` wins, the first in the order of the slots (31 to 0) if equal. The result is the highest of both
feet, the left one if equal: line `P`, its slot, and its `geg_oldY` in `oldGroundY`. No object: `P` = 65535. All comparisons are
unsigned.

**Choice between the map and the object** (28645-28683), with `G` the line of the map:

1. `P < G + climbOffset` (unsigned, the sum is a word and wraps around when `G` is 65535): the object, rule 3.
2. Else the map, but the object if these three are true: `ground < 0` (he was on an object), value of the map < 6 as a signed
   word, and `G < oldHeroY` (unsigned). That is, the floor has come up above his feet. The value contains the flags and three bits
   of the tile number, so a floor whose tile number is 256 or more, or which has one of the flags 11 to 14, is always taken,
   unless it has `DESTRUCTABLE_ELEMENT`: the value is then negative.
3. The object. If `climbOffset` is not 0: if `oldHeroY + climbOffset >= oldGroundY` take the map after all; else `heroY +=
   climbOffset`, clear `HANGING_ON_CLIMBING_ELEMENT` and `CLIMBING`, set `OFF_ROPE`. Then clear `HANGING_ON_ROPE` and
   `FORCE_WACKELN`. Line `P`, `ground = -1`, `currGegnerBits` = the slot.

**The map is taken** (28685-28706):

1. `currGegnerBits = -1`, `oldGroundY = G`.
2. If he does not hang: clear `FORCE_WACKELN`, then if the value has `ROPE`, set `FORCE_WACKELN` and `WACKELN`.
3. `deadHit` from `DEADLY_ELEMENT`, `spitzenHit` from `DAMAGING_ELEMENT`.
4. `ground` = low byte of the value.

**Balance** (28708-28781). With ground under both feet, if `WACKELN` is set without `FORCE_WACKELN`, it is cleared, and if he does
not hang and `speedX` is 0, the picture becomes 11 (standing). With ground under one foot only:

| | Only the left foot | Only the right foot |
|---|---|---|
| Conditions | Not in the air, `speedX` 0, no `HANGING_ON_CLIMBING_ELEMENT`, `fight` 0 | The same, and the line equals `heroY` |
| He looks | To the right | To the left |

Then, if neither `WACKELN`, `FORCE_WACKELN` nor `HANGING_ON_ROPE` is set: set `WACKELN`, `wackCount = 5`, `wackFrame = 0`. The
animation is in [hero.md](hero.md).

**On an object the same test runs** (28666-28675): when the object is taken, the two feet are those of `ScanEnemies`, each one
the highest walkable object under its column that passes the four conditions above, or none (28462-28487). The map does not
count for a foot here, even with ground at the same height next to the object. Two objects side by side, one under each foot,
are "both feet". The line compared with `heroY` for the right foot alone is the line of the object. Flags of the map (rope,
damaging, deadly) are not read in this case.

### Damaging and deadly ground

After the search (26700-26727):

| Found | Condition | Effect |
|---|---|---|
| `deadHit` | `dead` is 0 | `speedY = $60000`, `jump_power = 0`, `heroY -= 1`, `JUMP_FALL` set, the hero dies. No map has this ground |
| `spitzenHit`, no `deadHit` acted on | `pushed` is 0 | The same motion, and the hero is hurt. `speedX` is kept |

The test does not ask if he touches the ground: the flag comes from the surface found by the search. In the air, a flat damaging
surface hurts as soon as its line is at most 16 pixels below the cell line of the feet: `line <= (heroY AND -16) + 16`, or 16 more
after a second search. A platform above it protects him.

### On the surface

`S` is the line found, 65535 for none (26742-26843).

1. **Foot of a 60 degree slope.** Not in the air, `ground >= 6`, `oldGround < 6` and `S < heroY` (signed): the slope is a wall.
   `ground = oldGround`, `heroX = oldHeroX`, `speedX = 0`, and `heroY` gets its value of the start of the step, fraction 0. `S =
   heroY`.
2. **He was on an object** (`oldGround < 0`): if `S <= heroY` (unsigned) he lands. Else he falls, with a part of the motion of the
   platform: `speedX -= platformX >> 1`, `speedY += platformY >> 1` (arithmetic, long), `relOffX = relOffY = 0`.
3. **In the air**: with `ground < 4`, if `oldHeroY > oldGroundY` (signed) he goes on falling, since he was already under the
   surface. Else, and always with `ground >= 4`: he lands if `S <= heroY` (unsigned).
4. **On the ground**: on an object, he is on it. On the map, he stays on the ground if `|S - heroY| <= tolerance` (signed word),
   else he falls.

**He lands or stays**: `speedY = 0`, `heroY = S`, fraction 0. If he was in the air, `JUMP_FALL` is cleared, and on a slope of 45
or 60 degrees `speedX` becomes 0 if it goes up the slope (26860-26876).

**He begins to fall**: `heroY += 2`, `JUMP_FALL` set, `WACKELN` and `FORCE_WACKELN` cleared, `HANGING_ON_ROPE` cleared, and `heroY
+= 52` if it was set.

### Contacts with the objects

`DoCollisions` (28168-28363), not done when `dead` is set. `heroX` and `heroY` are those of the end of the moves.

Box of the hero:

| Side | Value |
|---|---|
| Left, right | `heroX + 12`, `heroX + 19` |
| Bottom | `heroY + climbOffset`, + 52 if `ON_ROPE` is set |
| Top | Bottom - 32 when kneeling, - 40 on the mount or on the dragon (`riding`, `flying`), - 56 else |
| Middle | `heroX + 16` |
| Old head | `oldHeroY + climbOffset - 55` |

**First pass**, all used slots from 31 to 0. The object touches if `geg_initDelay >= 0`, `CHECKING_NMY` is set, and (unsigned):

`x1 <= right`, `x2 >= left`, `y1 < bottom`, `y2 > top`.

So the sides are included, top and bottom are not: a hero who stands on an object does not touch it.

| | Touches | Does not |
|---|---|---|
| `COLLISION` | Set | Cleared |
| `geg_leftRight` | Middle > `geg_center` | Kept |
| `geg_headBang` | Old head >= `y2` | Kept |
| `GOT_HIT` | Cleared | Cleared |

**Second pass**, skipped with `noGround`. For each object with `COLLISION`, in the same order, with no new test after the changes
made by the objects before it:

- `BLOCKING_NMY` set. It never hurts, even with `DAMAGING_NMY`:

| `geg_headBang` | `geg_leftRight` | Effect |
|---|---|---|
| Yes | | `heroY = y2 + 57`, fraction 0. `speedY = -$10000`, `jump_power = 0` |
| No | No: he is on the left | `speedX = 0`, `heroX = x1 - 20`, fraction `$F000` |
| No | Yes | `speedX = 0`, `heroX = x2 - 11`, fraction 0 |

- else, nothing if `pushed`, `happy` or `happyRequest` is not 0, or if `DAMAGING_NMY` is clear;
- else the hero is thrown back, then hurt (`HeroDamaged`), and `fighting` is cleared: his own stroke of this step is lost.

Throw back. "Away" is to the right if `geg_leftRight`, else to the left:

| State | `DAMAGING_ONLY` clear, or only 1 hit point left | `DAMAGING_ONLY` set |
|---|---|---|
| On a rope (`HANGING_ON_ROPE`) | `speedX` = `$28000` away. If `CLIMBING`: nothing | Nothing |
| Else | `speedY = $60000`, `jump_power = 0`, `heroY -= 1`, `JUMP_FALL` set, `speedX = $20000` away | `speedY = $30000`, `jump_power = 0`, `heroY -= 2`, `JUMP_FALL` set. `speedX` is kept |

On a rope with `DAMAGING_ONLY`, the number of hit points does not count (28318-28331). `HeroDamaged` sets `pushed`, so only the
first object of the pass hurts. The new speeds act in the next step.

### Hits given

`CheckEnemyHits` (28370-28423). Only if `fighting` is not 0. The box of the stroke is the one computed in the previous step, at
the place he had then ([hero-fight.md](hero-fight.md)). Same comparisons as above, with `HITABLE_NMY` instead of `CHECKING_NMY`.
For each object touched:

1. Set `GOT_HIT`. One stroke can hit any number of objects, at each step in which its box exists.
2. For the stroke downwards in the air (`fightType` 24): `fight = 0`, `fightDisabled` set, and `speedY` is made positive if it was
   negative: he bounces.

`fighting` is then cleared.

### Fire balls of the flight

`DoFireballCollisions` (28104-28162), world 6 without the boss. `whichFireball` is one fire ball given by its routine in this
step; it is cleared. Its hit box against all objects with `geg_initDelay >= 0` and `HITABLE_NMY`, same comparisons. For each one
touched: bit 0 of the flags of the fire ball, so that it destroys itself; `COLLISION` and `GOT_HIT` set on the object;
`geg_hitPoints += currHitStrength - 35`. The object will subtract `currHitStrength` in its next step, so the fire ball counts for
35 whatever the last stroke was.

## Events

### Cells that can be destroyed

The tests above do not know `DESTRUCTABLE_ELEMENT`: such a cell is a normal cell, with its walls and its ground. Objects without
picture are put on the cells near the hero and receive the strokes. When one is hit, the ground byte of the cell becomes 0, and
the tiles of the cell and of its two vertical neighbours are replaced in the map (9760-9825). So the change acts from the next
step of the hero that follows the hit: [objects-common.md](objects-common.md).

### Carrying

1. Step n: the search finds the object, `ground = -1`, `currGegnerBits` = slot, `heroY` = top of its box.
2. Step n + 1: during its own move, the object gives its motion and the offset of its animation. The hero gets both in the same
   step (26622-26629), then the box is already the new one, and he is put on it again.
3. If the object was erased during the step, it is no longer in the list: he falls by rule 2 of [the surface](#on-the-surface).

The hero does not follow the object through a wall: the wall test uses the difference of both motions, and its result cancels the
whole horizontal motion of the step.

## Edge cases

1. **Speed of the previous step.** The direction for the walls and the sign for ceiling and ropes come from the stored speeds, not
   from the one just applied. When he starts to walk from rest, the first step has no wall test. When he turns, the first step
   tests the other side.
2. **Slot 31 without object.** Rule 2 of the choice can take "the object" when there is none (`P` = 65535): he was on an object,
   has none under him, and the floor is above `oldHeroY`. Then `currGegnerBits` becomes 31, `ground` -1, no line: he falls. In the
   next step, an object in slot 31 gives him its motion and offset as if he stood on it (28442, 28497-28502, 28678-28683).
3. **Box too low after catching a rope.** In the step after the catch, `climbOffset` is already 52 and `ON_ROPE` is normally still
   set, since his picture needs two turns to be replaced (31339-31393). The box is then 52 pixels too low, for contacts only.
4. **Damage before contact**, see [above](#damaging-and-deadly-ground).
5. **Landing is refused** when he was 2 pixels or more under the line found (rule 3): he falls through a floor that he meets from
   below or from the side. Slopes of 45 and 60 degrees have no such test.
6. **Head against the ceiling**: only one column, 49 pixels above the old feet. The position is not corrected, he can enter the
   ceiling by the motion of one step.
7. **Ground cell over the feet.** The first search begins one cell above. A line 16 pixels above is ignored, but a slope or a step
   from 1 to 15 pixels above is taken in the air too: he then lands by rule 3 only if he was not under it.
8. **Dying hero**: no wall, no ground, no contact. The flags of the objects keep their last value
   ([objects.md](objects.md#edge-cases)).
9. **Outside the map**: no control at the top, the left and the right. The head test above the first row, when `oldHeroY < 48`,
   reads memory after the map, because the row is taken as unsigned (27987-27992). The row below the last but one has no ground.
10. The case "the feet differ by 16 pixels or more" of the balance test (28713-28737) never happens: the choice of the ground has
    already removed one of the feet.

## Hardware

Nothing here reads the hardware. The maps are read without bounds: a port must choose a value for cells outside the map.

## Display between steps

- `heroX`, `heroY` can be drawn in between, with the rules of [hero.md](hero.md). Use the values at the end of the step: during
  it, they leave and join the offset of the platform.
- Not in between: catching or leaving a rope (`heroY` changes its meaning by about 52 pixels while the picture does not move), and
  the correction by a blocking object.

## Not established

| Point | What would settle it |
|---|---|
| Whether edge case 2 happens in a real game | Trace with a platform that goes down through a floor |
| What the original reads above the map when `oldHeroY < 48`, and whether a stage lets him go so high | Trace at the top of each stage |
| Effect of a rope with a 60 degree slope and bit 5: the code would go on in the search of the ground with a wrong counter (28047, 28925-28932). No rope of the game has slope 3, checked on all maps | Not needed |
