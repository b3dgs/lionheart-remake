# Objects of the swamp, the caves, the tower and the volcano

## Scope

Types 17 to 37, 41 to 44, 48 to 50 and 55 to 57: lines 9991-13059, 13275-15137 and 16388-17026 of `sources/lion.s`, the only line
numbers used here. The shipped binary is the same as the source in these parts (asm/binary/).

Elsewhere: slots, creation, animation, hit test, explosion, removal, chains ([objects.md](objects.md)); ground scan and contact
with the hero ([collisions.md](collisions.md)); damage and strength of a stroke ([hero-fight.md](hero-fight.md)); generators
([objects-common.md](objects-common.md)); sounds ([audio.md](audio.md)).

### Types

"Placed in" comes from [entities.tsv](../../../original/entities.tsv), normal and hard; "hard" means that only the hard file has
it. `5_e` is the airship after the ride. "Created" means that another object makes it.

| Type | Section | Placed in | Hit points |
|---|---|---|---|
| 17 | [Spike](#type-17-spike) | 1_1 hard, 1_2, 1_3, 7_1, 8_1 | none |
| 18 | [Shooting pod and cannon](#type-18-shooting-pod-and-cannon) | 1_1 hard, 1_2, 1_3, 5_e | parameter 3 (15 or 40) |
| 19 | [Shot](#type-19-shot) | created, worlds 1 and 3 to 7 | 1 hit, or cannot be hit |
| 20 | [Wasp nest](#type-20-wasp-nest) | 1_2, 1_3 | 15 |
| 21 | [Jumping shooter](#type-21-jumping-shooter) | 1_3 | parameter 2 (10 or 15) |
| 22 | [Floating platform](#type-22-floating-platform) | 1_3, 3_1, 3_2, 3_3 | none |
| 23 | [Straight flyer](#type-23-straight-flyer) | 1_1 hard, 1_2 hard, 1_3, 3_1, 3_2, 3_3, 8_1 | 1 |
| 24 | [Alien with a tongue](#type-24-alien-with-a-tongue) | 1_3 | parameter 4 (30), by the tongue only |
| 25 | [Passive part](#type-25-passive-part) | created | none |
| 26 | [Flying shell](#type-26-flying-shell) | 1_3, 3_1, 8_1 | cannot die |
| 27 | [Small spider](#type-27-small-spider) | 2_1, 2_2 | parameter 4 (10) |
| 28 | [Big spider](#type-28-big-spider) | 2_1, 2_2, two in each | parameter 2 (30 in 2_1, 70 in 2_2) |
| 29 | [Ball launcher](#type-29-ball-launcher) | 3_1, 3_2, 3_3, 8_1 | parameter 3 (30 to 70) |
| 30 | [Ball](#type-30-ball) | created; 4_1 through generators | parameter 2, negative: cannot be hit |
| 31 | [Kettle](#type-31-kettle) | 3_1, 3_2, 3_3 | 25 |
| 32 | [Kettle shot](#type-32-kettle-shot) | created | cannot be hit |
| 33 | [Wall cannon](#type-33-wall-cannon) | 3_1, 3_2, 3_3 | 25 |
| 34 | [Rotating fire chain](#type-34-rotating-fire-chain) | 3_2 | cannot die |
| 35 | [Fire ball of the chain](#types-35-and-37-links-of-a-turning-chain) | created | cannot be hit |
| 36 | [Swinging platform or ball](#type-36-swinging-platform-or-ball) | 3_2, 3_3, 5_e, 7_1, 8_1 | cannot die |
| 37 | [Link, end piece](#types-35-and-37-links-of-a-turning-chain) | created | cannot be hit |
| 41 | [Hooded fighter](#type-41-hooded-fighter) | 3_1, 3_2, 3_3 | parameter 2 (50) |
| 42 | [Post](#type-42-post) | created | cannot be hit |
| 43 | [Window man](#type-43-window-man) | 3_3 | 30 |
| 44 | [Stone of the window man](#type-44-stone-of-the-window-man) | created | 15 |
| 48 | [Fountain](#type-48-fountain) | 4_1 | cannot be hit |
| 49 | [Piece of a fountain](#type-49-piece-of-a-fountain) | created | cannot be hit |
| 50 | [Stone on a fountain](#type-50-stone-on-a-fountain) | created | cannot be hit |
| 55 | [Burning stone](#type-55-burning-stone) | 4_1 | none |
| 56 | [Fire arc](#type-56-fire-arc) | 4_1 | none |
| 57 | [Fire ball of the arc](#type-57-fire-ball-of-the-arc) | created | cannot be hit |

## Rules shared by all types

### Conventions of this document

- **Speed**: the two longs a step returns are *subtracted* from the 16.16 position (13165-13175). A positive speed moves left or
  up. Here "speed" always means the stored value with this sign; where a type keeps the opposite sign, it is said. This matters,
  because the roundings are applied to the stored value.
- **Hundredths**: several parameters are in hundredths of a pixel per step. They are multiplied by 656, so 100 gives 65,600, which
  is slightly more than one pixel (65,536).
- **Offset**: two words returned with the speed, used for the drawing and for the boxes, not stored in the position. Unless stated
  otherwise it is the offset of the current picture ([nmy.md](../formats/nmy.md)).
- **y + b**: `b` is the `baseLine` of the enemy, given in each section. `y + b` is the line of the feet.
- **Centre**: `geg_center`, middle of the box, computed after each step (13221-13227). On the first step of a placed object it is
  the middle of its area. On the first step of a created object it is *half of its x*, because the second corner is 0 (6841-6844).
- **heroX**, **heroY**: whole parts. The type reads them before the hero moves in the frame (25969).
- **Hero stands on it**: `currGegnerBits` is equal to the number of the slot.
- **Part**: an animation has several parts. "Part 2" is the third one, counted from 0: start the animation, then go twice to the
  next part.
- **"Sound n if visible"**: played only if the object was drawn in the previous frame (40-48). "Sound n" alone: always (31-36).
- A parameter is read from the record at each step, unless the initialisation copies it.

### Flags of an object

| Flag (24983-24991) | Effect |
|---|---|
| `CHECKING` | Contact with the hero is looked for |
| `DAMAGING` | Contact hurts the hero |
| `DAMAGING_ONLY` | Hurts without throwing him back |
| `HITABLE` | A stroke of the hero sets `GOT_HIT` |
| `WALKABLE` | The hero can stand on its top |
| `BLOCKING` | Stops the hero at its sides. Then it does not hurt him, even with `DAMAGING` (28267-28302) |
| `FORCE_RESTORE` | Display only: redrawn at each frame |
| `SPRITE_CHAIN` | Not removed by itself when out of the window |

`GOT_HIT` and `COLLISION` are written after the hero has moved, so a type reacts in the **next** frame.

### Creation

A created object takes its position from a record shared by all the creators of the same kind. Its first step is done one frame
later, without being drawn and without contact, and its second step is the first visible one (6828, 13135-13136, 24881-24882).
Exception: if it takes the slot of an object deleted earlier in the same pass, its first step can be in the same frame
([objects.md](objects.md)).

Objects are moved from slot number 31 down to 0. A created object with `FORE_ENEMY` takes the highest free number from 15 down,
the others the highest free number from 31 down to 16, then those of the first group (6774-6810). An owner and its parts therefore
run in an order that depends on the free slots: when a part runs before its owner, it uses the values of the previous frame. A
port must keep the slot order.

The initialisation runs *before* the position is copied (6821-6838, 24706-24727). Two types write or read the position there: see
41 and 42. Except for the fountain pieces and the fire arc, the code does not check that the creation succeeded.

Flags of the shared records. The first one decides the slot, the two windows decide when the object is removed for its distance
([objects.md](objects.md#windows)). An object with `SPRITE_CHAIN` is not removed by itself, whatever its window.

| Created object | Record | `FORE_ENEMY` | Window |
|---|---|---|---|
| Shot of 18 and 21 | 10262, 11075 | yes | normal |
| Wasp of 20 | 10603 | yes | small |
| Tongue piece of 24 | 11691 | no | large |
| Tongue tip of 24 | 11698 | yes | large |
| Shell of 26, head of 28 | 12028, 12582 | yes | chain |
| Poison ball of 28 | 13058 | yes | large |
| Small spider of 28 | 13052 | no | normal |
| Ball of 29, shots of 31 and 33, ball of 56 | 13351, 13635, 13829, 16934 | no | large |
| Links of 34 and 36, post of 41, stone and pieces of 48 | 13954, 14288, 14896, 16622, 16628 | no | chain |
| Stone of 43 | 15065 | yes | large |

The parts of the tongue and the poison ball are not in the chain of their owner: they are not removed with it.

### Standard reaction to a hit

`GegnerHitCheck` (23943-24107) is called with a mode. Its rules are in [objects.md](objects.md). What the types here rely on:

| Case | Mode -1 | Mode -2 | Mode 0 or more |
|---|---|---|---|
| Hit, points left | Sound 7 if visible, flash 10 | same | Same, and pushed 2 pixels per step: goes to a part of `JUMP`, part number = mode |
| While it flashes | Speed 0, 10 steps | same | Pushed |
| No points left | `CHECKING` removed, flash 5, explodes 5 steps later | `CHECKING` removed, falls with a gravity of 8,192 until it meets the ground or the water, then explodes | As -1 |

In the step of the hit and in the flashing steps **the rest of the step of the type is skipped**: counters, animation and moves
stop. A new hit during the flash has no effect. "Explodes" means `InitExplosion` (6939-7014).

### Ground scan

`EnemyGroundCheck` (24178-24348, [collisions.md](collisions.md)) looks down from a point over `n` cells. Interface used here: line
of the first ground found, or none (`$FFFF`); kind of slope 0 to 7; "wall on the right" and "wall on the left", seen in the empty
cells crossed; "dangerous", a damaging or deadly tile.

### Root and sine

- `root(n)` (24365-24379): whole part of the square root.
- `sinus` (33163): 640 words. Entry `i` is 16384 x sin(2 pi i / 512), cut towards 0. A turn has 512 units. The cosine of `a` is
  the entry `a + 128`; the table is long enough for `a` = 511, there is no wrap.

## Type 17: spike

`Spitze`, 10010-10097. Enemies 1_x 20; 7_x 1 and 2; 8_x 21 and 22. A spike comes out of the ground in two moves.

| Parameter | Meaning |
|---|---|
| 1 | Pause when down, in steps |
| 2 | Pause when up, in steps |

The low bits of the record flags are not read.

Initialisation (10013-10038): no flags, so harmless. Drawn only above the line `y` of the record. `top` = height of the area,
rounded down to a multiple of 4 (32 in all stages). `pos` = 0, direction up, counter = 1.

Each step (10042-10097):

1. Advance the animation. Counter - 1. If it is above 0: no move, end.
2. If it is exactly 0 and the mark "peeping" is set: clear the mark, and in world 1 only, sound 17 if visible.
3. Going up: the speed is 4 pixels up. `pos` + 4. Then:
   - `pos` = 8: counter = 33, set "peeping";
   - `pos` above 8: flags become `CHECKING`, `DAMAGING`;
   - if `pos` = `top`: next direction down, counter = parameter 2. The move of this step is still done.
4. Going down: if `pos` <= `top` / 2, all flags are removed. Then the speed is 1 pixel down and `pos` - 1. At 0: direction up,
   counter = parameter 1.

Timing, with step 1 the first one: up 4 pixels in steps 1 and 2, still in steps 3 to 34, then 12 to 32 in steps 35 to 40, with the
sound in step number 35. After a counter of `n`, the next move comes `n` steps later; 0 acts as 1. The descent takes 32 steps. It
hurts from 12 pixels on the way up, and on the way down until the step that starts at 16.

It cannot be hit and has no end.

## Type 18: shooting pod and cannon

`Ballerschote`, 10120-10266. Enemies 1_x 21 (pod on a ceiling), 5_x 26 (cannon under the airship).

| Parameter | Meaning |
|---|---|
| 1 | Steps between two shots |
| 2 | Speed of the shot, 100 = 1 pixel per step |
| 3 | Hit points |

Initialisation: flags `CHECKING`, `HITABLE`; it does not hurt. `phase` = 0, counter = 1.

Each step (10146-10250):

1. If its record has the mark `DEAD`: show the stump (below) and nothing else.
2. Standard hit, mode -1.
3. `dy` = |heroY - 30 - y|, at least 1. `dx` = heroX + 16 - x - 20. If `dx` >= 0, `side` = 4. Else `dx` = -`dx` and `side` = -3.
4. `r` = `dx` x 100 / `dy`, unsigned. `i` = 0, 1, 2 or 3 for the first of 19, 41, 67, 100 with `r` <= the value, and 3 above 100.
5. `phase` = |`i` + `side`|: 0 (far left) to 3 (nearly under, left), 4 (nearly under, right) to 7 (far right). If it changed, show
   part `phase` of `MOVE`. The hero is treated as if he were below, even when he is above.
6. Counter - 1. At 0: counter = parameter 1, and one shot.

In step 4 the division fails when the result exceeds 65,535: then `r` is the low word of the product. It needs `dx` >= 656,
with `dy` = 1.

Shot: enemy 22 in world 1, 29 in world 5 (2315, 2392-2395), type 19, flags `FORE_ENEMY` and destructible. Its stored speed, with
`v` = parameter 2: `(h[phase] * v / 100) * 656` for x and `(-100 * v / 100) * 656` for y, each division rounded towards 0. It
always goes down.

| `phase` | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| `h` (10217) | 100 | 67 | 41 | 15 | -15 | -41 | -67 | -100 |
| Start, x + (pod) | -1 | 2 | 6 | 10 | 15 | 20 | 24 | 25 |
| Start, y + (pod) | 13 | 14 | 15 | 16 | 16 | 15 | 14 | 13 |
| Start, x + (cannon) | -2 | 0 | 3 | 6 | 9 | 12 | 15 | 18 |
| Start, y + (cannon) | 17 | 17 | 17 | 17 | 17 | 17 | 17 | 17 |

Sound if visible: 16 for the pod, 50 for the cannon. The first shot leaves in the first step.

End: it has a `DEAD` animation, so it does not disappear. The explosion sets `DEAD` in the record, removes all flags and shows the
stump (6944-6957). From then on `DeadManagement` (23909-23931) replaces the whole step. The stump is drawn without picture offset.
`DEAD` is cleared only when the stage starts (6593-6601), or with the list of enemies, so it stays dead when the screen comes
back.

The two or four small explosions planned for the stump are normally lost: `DeadManagement` sets their number to 0 when any flag is
set (23913-23916), and drawing the stump has just set "visible" in the same word. They only happen while the stump is not visible.

## Type 19: shot

`Shot`, 10292-10507. Enemies 1_x 22 and 23; 3_x 5; 5_x 1 and 29; 6_x 19; 7_x 9 and 11; 7_e 15. Created by
types 18, 20, 21, 33 and others.

| Parameter | Meaning |
|---|---|
| 1-2, 3-4 | Stored speeds x and y, longs |
| 5 | Homing strength, 0 = none |
| 6 | Maximum speed, 100 = 1 pixel per step. Only used when homing |
| 7-8 | Address of the counter to lower when it ends |

| Bit of the record | Meaning |
|---|---|
| 0 | Can be destroyed by a stroke |
| 1 | Goes through walls |
| 2 | Not read (10309-10310 are not active) |
| 3 | Lowers the counter when it ends, and is removed when too far from the screen |

Initialisation (10305-10335): `CHECKING`, `DAMAGING`, `DAMAGING_ONLY`, and `HITABLE` with bit 0. Speeds, strength and limit
(parameter 6 x 656) are copied. Wall delay = 10.

Each step (10339-10507):

1. Advance the animation.
2. With bit 3: if it is more than 64 pixels outside the rectangle `screenX` to `screenX` + 336, `screenY` to `screenY` + 224
   (compared unsigned, the lower limits not below 0), counter - 1 and the shot disappears without explosion.
3. If it touched the hero, or got a hit: with bit 3, counter - 1; explode. The strength does not matter. Contact counts even when
   the hero is invincible.
4. Without bit 1: wall delay - 1. From the 11th step on, look at the ground byte of the cell of (x, y + 3). Not 0: as point 3.
   This is any value: ground, wall or ceiling. During the ride (world 5) also when y + b >= `realFakeGround`.
5. Homing, if the strength is above 0 (below).
6. Except in a boss stage (`monster`), the x speed returned is lowered by `forceX`, so that the shot follows the automatic
   scrolling (10503-10505). The stored speed is not changed.

Homing, with 16.16 stored speeds `vx`, `vy`:

1. `ty` = heroY + (random & 127) - 64 - 30 - y, then with a second random number `tx` = heroX + (random & 127) - 64 + 16 - x.
2. `n` = |`tx`| + |`ty`|, 1 if it is 0.
3. `vx` -= (`tx` << (strength + 8)) / `n` and `vy` -= (`ty` << (strength + 8)) / `n`, divisions towards 0.
4. Friction: `vx` -= `vx` >> 8, `vy` -= `vy` >> 8, arithmetic shift of the long.
5. Each is limited to -limit..limit.

This is the only use of Random in the types of this document.

## Type 20: wasp nest

`Wespennest`, 10530-10608. Enemy 1_x 24.

| Parameter | Meaning |
|---|---|
| 1 | Steps between two wasps |
| 2 | Most wasps at the same time |
| 3 | Homing strength of a wasp (2 to 5) |
| 4 | Maximum speed of a wasp, 100 = 1 pixel per step |
| 5 | In the record itself: number of living wasps, set to 0 by the initialisation |

Flags `CHECKING`, `HITABLE`; 15 hit points; counter = 1. The animation does not advance.

Each step: standard hit, mode -2 (a killed nest falls). Counter - 1; at 0, counter = parameter 1, and if the number of wasps is
not equal to parameter 2: number + 1 and a wasp, with sound 18 if visible. The wasp is enemy 23, type 19, at (x + 8, y + 30),
speed 0, destructible, goes through walls, lowers the counter at its end.

Bug: a wasp finds its counter through the shared record, so every wasp lowers the counter of the nest that made the **last** one
(10371, 10389, 10586). With two nests, one can exceed its limit and the other can block. The test is for equality, so a nest whose
number is negative makes more wasps. A nest that is loaded again while its old wasps live also starts from 0 (10552), then goes
below it.

## Type 21: jumping shooter

`SchweizerKaese`, 10640-11080. Enemy 1_x 25, b = 47. It walks towards the hero, stops at a distance, shoots three times, and jumps
over obstacles.

| Parameter | Meaning |
|---|---|
| 1 | Walking speed, 100 = 1 pixel per step |
| 2 | Hit points |
| 3 | Distance at which it stops to shoot, in pixels |
| 4 | Speed of the shots, 100 = 1 pixel per step |
| 5 | Pause after three shots, in steps |
| 6 | Pause between the shots, in steps |

State: `dir` (right at the start), `phase` (0 on the ground, 1 crouched, 2 to 4 in the air), `crouch` counter, `lift` (16.16,
positive = up), `shoot` (0), `which` shot, mark "just left". Walking speed = parameter 1 x -656, stored for the right and negated
for the left. Flags `HITABLE`, `CHECKING`, `DAMAGING`, `FORCE_RESTORE`.

Animations: `MOVE` and `TURN` have a part for the right then one for the left (in `TURN`: part 0 turns to the left, part 1 to the
right). `JUMP` has 4 parts for the right (crouched, up, hovering, falling), then 4 for the left.

### Each step

1. Standard hit, with mode 3 facing right and 7 facing left: it is pushed, with the falling picture.
2. Advance the animation.
3. If it is turning: at the end of the part, go to `MOVE` in its direction. Speed 0, end.
4. Go to the rule of its `phase`.

**On the ground** (10861-11036):

1. Scan 3 cells at (centre, y + 47 - 16). No ground: start a jump. If the animation is not `MOVE` (after a hit), choose it.
2. y = ground - 47. Dangerous tile: explode. Slope, or wall next to one of the empty cells crossed: start a jump. Else
   `phase` = 0.
3. If `shoot` >= 0:
   - |heroX + 16 - centre| > parameter 3: go to 6 with the walking speed;
   - heroY + 30 < y: start a jump;
   - `shoot` = 0: `shoot` = -1, `which` = 0. Else `shoot` - 1.
4. Stand: restart `MOVE` in its direction. If `shoot` is below 0, add 1; when it becomes 0, shoot.
5. Speed 0.
6. Facing right with heroX + 16 < centre, or left with heroX + 16 > centre (unsigned): start `TURN`, invert `dir`, speed 0.

A shot is enemy 23 (a wasp picture), type 19, destructible, not homing, stops at walls. Sound 18 if visible.

| `which` | y of the start | Stored y speed | `shoot` after |
|---|---|---|---|
| 0 | y + 16 | 32768 (up) | -parameter 6 |
| 1 | y + 24 | 16384 (up) | -parameter 6 |
| 2 | y + 32 | 0 | parameter 5 |

To the right: x + 24, speed parameter 4 x -656, and it recoils, x - 2. To the left: x + 8, the bitwise inverse of that speed (so
one unit less than the opposite), and x + 2. The first shot leaves in the step where it stops. The pause after the third only runs
while the hero is near and not too high; the next salvo comes parameter 5 + 1 steps after it. It can turn between two shots, and
the count waits meanwhile.

**Start a jump** (11040-11068): mark "just left", crouched part of `JUMP`, `crouch` = 30 if `phase` was 0, else 10, then
`phase` = 1. Speed 0.

**Crouched** (10715-10794), speed 0:

1. `crouch` - 1. At 0 or below: `lift` = 163,840 (2.5), go to 5. Above 5: end.
2. If heroY - 50 is greater (unsigned) than the top of its own box in the previous frame, end. The code means the bottom of the
   area, but reads the field at the same offset in the wrong structure (10729: `geg_oldY`, offset 14).
3. Scan 8 cells at (centre + 16 x `crouch`, or minus to the left; y + 47 - 64). No ground or slope of 60 degrees: end. So it looks
   80 pixels ahead, then 64, 48, 32, 16.
4. `h` = y + 47 - ground (height to climb). `n` = `crouch` x 1600 / 150: 53, 42, 32, 21, 10. `lift` = `q` x 65536 + `f` + `n` x
   4096, with `q` = `h` / `n` towards 0, and `f` = remainder x 65536 / `n`. When the remainder is negative, the division fails and
   `f` = 0.
5. `phase` = 2, next part, sound 14 if visible.

**In the air** (10798-10857):

1. New value `l` = `lift` - 8192, at least -393,216 (-6).
2. `phase` 2 and `l` <= 98,304: `phase` 3, next part. Then `phase` 3 or less and `l` <= -65,536: `phase` 4, next part. `lift` =
   `l`.
3. In the first step in the air there is no landing. Else scan 3 cells at (centre, y + 47 - 16): if y + 47 > ground (strict),
   sound 2 if visible, `MOVE` in its direction, and rules 2 to 6 of the ground.
4. Else speed x = 150 x 656 = 98,400 forward, speed y = `lift`.

A hit does not change `phase`: if it was crouched or in the air, the parts that follow are counted from the part chosen by the
hit, so the pictures can be wrong until it lands.

## Type 22: floating platform

`SwimmingPlatform`, 11097-11153. Enemies 1_x 28 (b = 1), 3_x 8 (b = 0). Flags `CHECKING`, `WALKABLE`, `FORCE_RESTORE`. `sink` = 0.

Each step: advance the animation. If the hero stands on it, `sink` + 3. Then `sink` - 2, not below 0: plus 1 per step with the
hero, minus 2 without. The speed moves y to `realWaterLine` - b at once (whole pixels, words). Offset y + (`sink` >> 1).

There is no limit: it goes down 1 pixel every 2 steps as long as he stays. The drowning is a rule of the hero. Parameters are not
used.

## Type 23: straight flyer

`LinearFlugi`, 11177-11311. Enemies 1_x 30, 3_x 19, 8_x 4.

| Parameter | Meaning |
|---|---|
| 1, 2 | Target, in tiles |
| 3 | Speed, 16 = 1 pixel per step |
| 4 | 0: goes back and forth. Else: distance at which it starts, then it never turns |

Initialisation: `CHECKING`, `HITABLE`, `DAMAGING`, `FORCE_RESTORE`, 1 hit point. `dx` = parameter 1 x 16 - x, `dy` = parameter 2 x
16 - y, `n` = root(`dx`² + `dy`²). Each stored speed is `-(((d * speed * 16) / n) << 8)`, division towards 0. A target equal to
the start would divide by 0; no record does it. Part 0 (to the right) if `dx` gives a negative stored speed, else part 1, also
when it is 0.

Each step:

1. Advance the animation. Standard hit, mode -2: any hit makes it fall.
2. Parameter 4 not 0 and not started: `wave` = (`wave` + 1) & 31. If (|heroX - x| + |heroY - y|) >> 1 <= parameter 4 (unsigned),
   it starts and moves in this step, with `FORCE_RESTORE`. Else speed 0 and `FORCE_RESTORE` removed.
3. Parameter 4 = 0: turn when it has passed its goal on one of the axes. The goal is the target, or the start on the way back.
   Moving right, "passed" is x > goal; otherwise x < goal; the same for y with down and up (strict, unsigned, whole pixels). To
   turn: both speeds negated, goal changed, part chosen again by the new x speed. The new speed is used at once.
4. Offset y + w[`wave` >> 2], w = 0, 1, 2, 1, 0, -1, -2, -1. `wave` stops when it starts, so the last value stays during the
   flight.

## Type 24: alien with a tongue

`IllegalAlien`, 11338-11699. Enemy 1_x 31. It comes out of the ground when the hero is near, opens its mouth and puts out a tongue
on which he can walk.

| Parameter | Meaning |
|---|---|
| 1 | Length of the tongue, `n` pieces |
| 2 | Pause with the tongue out, in steps |
| 3 | Distance at which it comes, in pixels |
| 4 | Hit points |

Initialisation: `CHECKING`, `HITABLE`; not drawn below the bottom of its area; `depth` = -66, `count` = 0, `pause` = 0, no tip, no
pieces (8 bytes used, all -1).

### Each step

1. Flash: if it is not 0, flash - 1; else if `GOT_HIT`, flash = 14. **A hit on the body does no damage.**
2. `depth` not 0, the body moves. Above 0: `depth` - 4. Below 0: - 1. While the result is above -68, that is all. At -68 (hidden),
   remove `FORCE_RESTORE` and test the hero: |centre - heroX - 16| <= parameter 3, `pause` >= 0, and area bottom + 33 >= heroY. If
   all are true: `FORCE_RESTORE`, `depth` = 68, animation `MOVE`. It looks right if centre < heroX (part 0), else left (part 2).
3. `depth` = 0 and `count` = 0, the mouth: add `DAMAGING`, advance the animation. When the opening part reaches its end loop,
   remove `FORCE_RESTORE` and `count` = 1. When the closing part ends, remove `DAMAGING` and `depth` = -1.
4. `depth` = 0 and `count` not 0, the tongue:
   - `pause` > 0: `pause` - 1, test the hits, end;
   - else tongue step, then test the hits. If `count` is now above 0: `count` + 1, and if it is 4`n`: `count` = -4`n` and
     `pause` = parameter 2. If it is below 0: `count` + 1, and at 0 add `FORCE_RESTORE` and go to the closing part.
5. Speed 0. Offset y + |`depth`|.

Coming up takes 17 steps, going down 67.

### Tongue step

`c` = |`count`|, going out when `count` > 0. The base is (x, y + 25), with x + 48 when it looks right.

| `c` | Out | In |
|---|---|---|
| 1 | Sound 19 if visible; tip: enemy 33, type 25, at the base, part 0 right, part 1 left; `CHECKING`, `DAMAGING`, `HITABLE` | Remove the tip, nothing more |
| `c` & 3 = 2 | Piece `k` = `c` >> 2: enemy 32, type 25, at base x ± 16`k`; `CHECKING`, `HITABLE`, `WALKABLE` | Remove piece `k` |
| all but 1 | x of the tip = base x ± 4(`c` - 2) | same |

The sign is + to the right. "Remove" is silent, but with `pause` below 0 each part explodes.

### Hits on the tongue

Look at the tip, then the pieces in order, up to the first with `GOT_HIT`. If it flashes, nothing. Else all parts get flash 10,
and the strength is taken once from the points of the alien. At 0 or below: the tip loses all its flags, and if `pause` was not
already negative, `pause` = -1 and, if the tongue was going out, `count` = -(`count` + 1). The tongue then goes back, exploding
piece by piece, the mouth closes, and the alien goes down and stays hidden because `pause` is negative. It is never marked as
dead: when its area leaves the window and comes back, it is there again with all its points.

## Type 25: passive part

`SpriteChain`, 11720-11920. A part placed or driven by another object. The initialisation chooses **no animation**: the creator
must do it. No flags, `var14` = 2, `var15` = 0, marks cleared.

The creator selects the behaviour with marks in `geg_flags`:

| Mark | Meaning | Used by |
|---|---|---|
| 0 | Disappear in the next step | [bosses.md](bosses.md) |
| 1 | Trunk of a boss | same |
| 2 | Position given by the owner; on a hit of the trunk, set in the object whose address is in `var12` | same |
| 3 | Advance the animation every second step | same |
| 4 | State of 3; without 3, reversed offsets | same |
| 5, 6 | Body of the flying dragon, saddle | [objects-castle-flight.md](objects-castle-flight.md) |
| 7 | Neck of the dragon | same |

Each step, first case that applies:

1. Mark 5: flying dragon (below). Mark 7: neck (below).
2. Advance the animation, the result goes to `var1` (0 = running). With mark 3, invert mark 4, and advance only if it was set
   before; else the result is 0.
3. Mark 0: disappear.
4. Mark 1: if `GOT_HIT`, sound 7 if visible and mark 2 in the owner. Offsets x, y and speeds x, y are the longs at `var2`, `var4`,
   `var6`, `var8`. `var15` + 8. Offset x + ((sine entry `var15` & 511, shifted right by 8) >> `var14`).
5. Flash - 1 if it is not 0.
6. Mark 2: speeds x, y are the longs at `var4` and `var6`, offset y + the long at `var2` (low word). Without mark 3 and with mark
   4, the picture offset is read in reverse order: for the frame `i` of an animation of `N` entries (the end counted), the offset
   `N` - 2 - `i` (11821-11826, 172-184).
7. Else speed 0. This is the case of the tongue, the shell, the head of the big spider and its poison.

Flying dragon (11832-11894), in this order:

1. Speed y = 2 pixels up with `flying_up`, then 2 pixels down with `flying_down`, which wins.
2. `var14` - 1; below 0: `var14` = 2, advance the animation, `var15` + 1. For the saddle, in the same case: `flying` is set when
   the hero stands on it and cleared otherwise; `var15` goes back to 0 at 13; `s[var15]` pixels are added to the speed, s = -1, 1,
   1, 1, 1, 1, 1, 0, -1, -1, -1, -1, -1.
3. x = whole part of (heroX + speedX, as longs) + whole part of `forceX` - 42.
4. Saddle: `dracheOffset` = o[`var15`], o = -1, 0, 1, 2, 3, 4, 5, 5, 4, 3, 2, 1, 0.
5. `var10` >= 0: the speed is replaced by the one that brings y to `var10` at once.
6. Speed x 0. Offset y + `realSchweben`, except for the saddle.

Bug: in 2, the number of pixels is put in the high word of a long whose low word is not cleared (11859-11862). The fraction added
to the y speed of the saddle is the whole part (word, unsigned, in 1/65536 pixel) of the x speed of the object processed just
before: 0 after a part of the dragon or any object with an x speed from 0 to less than 1, but nearly 1 pixel more after an object
that goes slowly to the right. Without effect when `var10` is used.

Neck (11904-11916): explodes when `enemyHitPoints` = 0. Else x, y are read in `drachenTable` at the byte offset `var13`, speed and
offset 0.

## Type 26: flying shell

`FlatterMann`, 11953-12158. Enemies 1_x 29, 3_x 10, 8_x 2. It flies between two points. A hit stuns it, and the hero can then walk
on it.

| Parameter | Meaning |
|---|---|
| 1, 2 | Target, in tiles |
| 3 | Speed, 16 = 1 pixel per step |
| 4 | Length of the pause after a hit, in steps |

Initialisation: `CHECKING`, `HITABLE`, `DAMAGING`, `FORCE_RESTORE`. Speeds as type 23, with a distance of 0 replaced by 1. The 10
hit points are never read: it cannot be killed.

First step: create the shell: type 25, enemy 34 in world 1, 11 in world 3, 3 in world 8 (6900-6907), `FORE_ENEMY`, no flag but
`SPRITE_CHAIN`, animation `MOVE` part 0. Then the normal step.

Each step (12033-12151):

1. Advance the animation. `wave` + 1, 40 becomes 0. `warn` - 1 and flash - 1 if not 0.
2. `GOT_HIT`: sound 7 if visible; shell to part 1 of `MOVE`; flash 5; remove `HITABLE` and `DAMAGING`, add `WALKABLE`; `pause` =
   parameter 4.
3. `pause` not 0: if it is 40, `warn` = 28, add `HITABLE`, shell to its next part. `pause` - 1. If it is not 0 now, speed 0, go
   to 5. If it is 0, add `DAMAGING`, remove `WALKABLE`, and move in this step.
4. Move and turn as the rule 3 of type 23, without change of animation.
5. Offset y + u[`wave` >> 2], u = 0, 1, 2, 3, 4, 3, 2, 1, 0, -1. Offset x + t[`warn` >> 1], t = 0, 1, 0, -1, -1, 0, 1, -1, 0, 1,
   0, 1, -1, 0, 1. Both also during the pause.
6. The shell is put at the new position plus these offsets, + 8 in x and - 5 in y, with the fractions. It gets the same flash,
   then lowers it by 1 in its own step.

It can be hit again during the last 40 steps of the pause, which starts the pause again.

## Type 27: small spider

`MiniSpider`, 12190-12481. Enemy 2_x 0, b = 14. Also made by the big spider and by generators.

| Parameter | Meaning |
|---|---|
| 1 | Speed, 16 = 1 pixel per step |
| 2 | Horizontal distance at which it hunts the hero, 0 = never |
| 3 | Half width of its walk around its start, 0 = waits |
| 4 | Hit points |

Bit 0 of the record: starts on the ceiling.

State: `vy` (16.16, **positive = down**), `noscan`, `noturn`, marks: ceiling, left, hunting, falling, animation stopped. `MOVE`
has the parts ground right, ground left, ceiling right, ceiling left. `TURN` (fall from the ceiling) has right, left.

Initialisation (12194-12230): `CHECKING`, `HITABLE`, `DAMAGING`, `FORCE_RESTORE`. It looks left if its x >= heroX. With parameters
2 and 3 both 0, it hunts at once and jumps: `vy` = -262,144 (-4).

First step: put it on the ground, then the normal step. Scan 6 cells at (centre, y + 14 - 16), y = ground - 14. On the ceiling:
from y - 40, y = line found + 24. Nothing found: y stays.

Each step (12265-12468):

1. Standard hit, mode -2. `noturn` - 1 if it is not 0.
2. Falling: go to 7.
3. On the ceiling with `noscan` = 0, heroY >= y, and |centre - heroX - 16| < 8: `noscan` = 25, animation `TURN` in its direction.
4. Hunting: look left if centre - 16 >= heroX, else right, with a new animation only if it changes. Go to 7.
5. Parameter 2 not 0, |centre - heroX - 16| < parameter 2, and |y + 14 - heroY| <= 32: hunting, `vy` = -262,144, sound 26 if
   visible. Go to 7.
6. `noturn` = 0: with parameter 3 = 0, speed 0 and end. If |x - start x| >= parameter 3: invert the direction, `noturn` =
   parameter 3, new animation.
7. Speed x = parameter 1 x 4096, in its direction; divided by 4 (>> 2) when falling.
8. Unless stopped, advance the animation. If it ended or looped while falling: stop it. If it was on the ceiling, it is now on the
   ground: choose the ground part. If not, go to "fall".
9. `noscan` not 0: `noscan` - 1, and if it is still not 0, "fall".
10. `vy` < 0: "fall".
11. Scan 5 cells: at (centre, y + 14 - 48) on the ground, (centre, y - 72) on the ceiling, where 24 is added to the line found.
    `up` = height of the line above its feet (above y on the ceiling).
    - Nothing, or `up` < 0: on the ceiling first `noscan` = 25 and `TURN`; then "fall".
    - `up` < 8: stand on it. Not falling, animation not stopped, `vy` = 0.
    - Else climb: `vy` = -(`up` + 24) x 6144.
12. "Fall": mark falling, `vy` + 20,480.
13. `vy` at most 262,144. Speed y = -`vy`.

The scan returns the highest ground within 48 pixels above its feet, which makes it climb steps. The speed is divided by 4 from
the step after it starts to fall or jump.

## Type 28: big spider

`BigSpider`, 12515-13059. Enemy 2_x 3, b = 47. Every choice depends on the place of the hero and on counters: **it does not use
Random**.

| Parameter | Value | Meaning |
|---|---|---|
| 1 | 150 | Steps between two attacks |
| 2 | 30, 70 | Hit points |
| 3 | 200, 220, 250 | Area: how far it goes to the left of its start |

### State

| Name | Variable | Start | Meaning |
|---|---|---|---|
| `mode` | 1 | 0 | 0 walk, 1 poison, 2 jump, -1 and -2 dead |
| `timer` | 2 | parameter 1 | Countdown of the mode |
| `dir` | 3 | 0 | -1 left, 0 not chosen yet, 1 right |
| `vy`, `h` | 4, 5 | 0 | Jump: speed and height, in 1/16 pixel, positive up |
| `panic` | 8 | 0 | Steps of a forced walk |
| `jumps`, `poisons` | 9, 10 | 0 | Attacks of the same kind in a row |
| `head` | 11 | -1 | 1 closed, 0 open, 2 biting |

Flags of the body: `CHECKING`, `BLOCKING`, `FORCE_RESTORE`. It stops the hero and does not hurt him. The points are
`enemyHitPoints` if that is not negative, else parameter 2: damage is kept when the hero dies or when the spider is unloaded, and
would pass to the other spider of the stage. `enemyHitPoints` becomes -1 when a stage is loaded (3349) and when it dies.

First step: create the head: enemy 4, type 25, `FORE_ENEMY`, with `SPRITE_CHAIN`, `DAMAGING`, `CHECKING`, `HITABLE`, and close it.
**Only the head hurts and can be hit, and only when it is open or biting.**

| `head` | Animation of the head | Can be hit |
|---|---|---|
| 0 | `MOVE` part 0 | yes |
| 1 | `MOVE` part 1 | no |
| 2 | `ATCK` | yes |

The animation starts only when the value changes.

### Each step

1. Hit on the head (12591-12626): if not dead, the head can be hit, does not flash, and has `GOT_HIT`: sound 7, horizontal move of
   a jump stopped, flash of the head 15, points minus the strength. At 0 or below: `DEAD` in the record, the head explodes,
   `mode` = -1, all flags of the body removed, `vy` = 64, and the poison disappears.
2. Rule of the `mode`, below. It gives the x speed.
3. Vertical move, in all modes (12884-12900): `v` = `vy` - 4; `h` + `v`. If `h` is above 0, `vy` = `v`. Else `h` = 0 and
   `vy` = -`v` >> 1: it bounces. Offset y - (`h` >> 4).
4. The head follows, in whole pixels: x = new x of the body + offset x - 20; y = new y + offset y + the current value of the head
   table. The pointer then goes to the next value, or stays if there is none.

| Table | Values |
|---|---|
| Walk, also when dead | 12 |
| Poison | 22 |
| Jump | 12 ten times, 43 five times, 12 five times, 22 fifty times, 17 |
| Landing | 43 |

### Walk

1. `panic` not 0: `panic` - 1, go to 4.
2. `d` = x - heroX. Below 0: right. 110 or more: left. 40 or less: right, and from 41 to 109 as before.
3. `e` = start x - x. Below 0: left, `panic` = parameter 3 >> 1. Else if `e` >= parameter 3: right, `panic` = `e`.
4. If `dir` is not 0, advance the animation. Speed half a pixel per step in the direction. If `dir` is 0, the spider does **not**
   stand still by rule: only the low word of the x speed is cleared (12797-12803), so it keeps the whole part (rounded down) of
   the x speed of the object processed just before it. This lasts as long as the hero is 41 to 109 pixels to its left after its
   creation: `dir` never goes back to 0 later. In its very first step, with `dir` = 0, that whole part is the high word of
   `gegnerBits` (one bit per used slot, 31 to 16), left by the creation of the head (6765-6785): a jump of at least one pixel,
   and of 32,768 if slot 31 is used. In the normal files no restart point is at such a distance from a big spider; whether the
   hero can walk into this case is not established.
5. `panic` not 0: end. `timer` - 1. At 30: create a small spider, enemy 0, at (x + 16, y), parameters 16, 0, 0, 10: it hunts at
   once. Below 0: choose.

A change of direction starts `MOVE` again, part 0 left, part 1 right, with the walk table.

### Choice of the attack

`timer` = parameter 1, `d` = x - heroX:

| Case | Decision |
|---|---|
| `d` < 0 | Goes on walking, closed |
| `d` < 90 | Jump. But if start x - parameter 3 - heroX > 50 (the hero waits outside the area): goes on walking, `timer` = 20 |
| else | Poison |

- Poison: `poisons` + 1. If it is 4, jump instead. Else `jumps` = 0, `mode` 1, `timer` = 50, `ATCK`, head open, sound 27.
- Jump: `jumps` + 1. If it is 3, poison instead. Else `poisons` = 0, `mode` 2, `timer` = 0, `JUMP`, head open, sound 27.

So at most 3 poisons, then a jump; at most 2 jumps, then a poison. The test of the area is not done for a jump forced by the
fourth poison. No small spider comes during a retry of 20.

### Poison

The spider stands still and its animation does not advance. `timer` - 1. Above 0: wait. At 0: head biting, create the ball, enemy
5, type 25, `FORE_ENEMY` and `LARGE_WINDOW`, at (x, y + 47 - 24), `MOVE`, `DAMAGING`, `CHECKING`, `HITABLE`. Below 0: move the
ball (12974-13029).

Ball: stored speeds x = 98,304 (1.5 left) and y = 196,608 (3 up). Each step:

1. In each step with `GOT_HIT`: x speed - 16,384. It is slowed, not destroyed: after 6 such steps it has no x speed,
   the 7th sends it back.
2. If not burst: x and y minus the speeds, then y speed - 4096. When the new y speed is negative, it bursts if y > y of the
   spider + 256, or x < 16 (unsigned), or if a scan of 2 cells at (x + 8, y + 13 - 16) finds ground at or above y + 13. Bursting:
   all flags removed, sound 12, animation `DIE`.
3. If burst and `DIE` is over: the ball disappears. The attack ends in the same step: `MOVE`, `dir` = 1, `mode` 0, `timer` =
   parameter 1, head closed.

Bug: in that last step the x speed of the spider is not set. It keeps the complete x speed, fraction included, returned by the last
object processed before it in the same step (12641-12653, 12882). With a still object it is 0. If that object has just exploded,
it is an unrelated register value. The body and the head both move by it.

### Jump

1. `timer` = 0: advance `JUMP` part 0 (71 pictures). At its end: `timer` = -1, `vy` = 96, horizontal move on. The vertical move
   starts in this step.
2. `timer` below 0: if `vy` and `h` are both 0: part 1 of `JUMP`, landing table, `timer` = 1. Speed 1 pixel per step to the left,
   unless a hit stopped it.
3. `timer` above 0: advance. At the end of the part: `MOVE`, `dir` = 1, `mode` 0, `timer` = parameter 1, head closed. Speed 0.

With `vy` = 96 it rises to 69 pixels in 23 steps, bounces, and `vy` = `h` = 0 is reached after 84 steps: 84 pixels to the left
without a hit.

Checked on `media/videos/play/2_2.mp4`, frames 5151 to 5240: the top of the spider rises by 69 pixels in 23 steps, by 5.75
pixels in the first one and a quarter less in each next one, then comes down the same way. In this recording the fight runs at
one step for 2 video frames, because the machine is late (D1 in DEVIATIONS.md): the jump looks twice
as slow as the rule, and a port at full speed is right.

At rest, `vy` does not stay at 0: it goes 0, 2, 1, 1... with `h` = 0, which cannot be seen.

### Death

`mode` -1: when `vy` is negative at the start of a step: `DEAD` animation, `mode` -2. The body stays, harmless, and falls. If the
area is loaded again, the mark `DEAD` in the record shows the body directly, still (12543-12554).

## Type 29: ball launcher

`KuchelLauncher`, 13292-13352. Enemies 3_x 0, 8_x 0.

| Parameter | Meaning |
|---|---|
| 1 | Pause, in steps |
| 2 | x speed of the balls, 16 = 1 pixel per step, negative = left |
| 3 | Hit points |

Flags `CHECKING`, `HITABLE`, `WALKABLE`. Counter = 1. Each step: standard hit, mode -1. Counter - 1; below 0: counter = parameter
1, create a ball: enemy 1, type 30, at (x + 8, y), same x speed, 30 hit points. Sound if visible: 28 in world 3, 71 in world 8.
The first ball comes in the second step, then one every parameter 1 + 1 steps. The animation does not advance.

## Type 30: ball

`Kuchel`, 13371-13545. Enemies 3_x 1 and 8_x 1 (b = 15); in 4_x, the sizes 3, 4 and 5 (b = 59, 44, 29).

| Parameter | Meaning |
|---|---|
| 1 | x speed, 16 = 1 pixel per step |
| 2 | Hit points, negative = cannot be hit |

State: `vx` = parameter 1 x 4096 and `vy` = -131,072, here **positive = right and down**. Flags `CHECKING`, `DAMAGING`, and
`HITABLE` if parameter 2 >= 0.

Each step:

1. Advance the animation.
2. Points not negative: flash - 1 if it is not 0; else on `GOT_HIT`, sound 7 if visible, flash 15, points minus the strength, and
   at 0 or below it explodes. It does not stop while it flashes. The step of an explosion goes on, so on a dangerous tile a second
   explosion is made.
3. Walls: scan 2 cells at (x, or x + 16 when `vx` < 0; y + b - 16). `vx` >= 0 and wall on the right, or `vx` < 0 and wall on the
   left: `vx` = -`vx`.
4. Ground: scan 2 cells at (x + 8, y + b - 16). Dangerous tile: explode, speed 0, end. If ground is found 0 to 8 pixels above y +
   b: y = ground - b without fraction, and it bounces:
   - `a` = `vx` >> 8, `c` = `vy` >> 8 (arithmetic), and the row of the slope in the table;
   - `vx` = `a` x `k1` + |`c`| x `k4`, `vy` = `c` x `k2` + `a` x `k3`;
   - if the new `vy` is above 12,288 or not above -12,288, sound if visible: 30 in world 3, 41 in world 4, 72 in world 8.
5. `vy` + 8192, at most 262,144. Move.

| Slope (13536-13545) | `k1` | `k2` | `k3` | `k4` |
|---|---|---|---|---|
| 0, 1 (flat) | 256 | -170 | 0 | 0 |
| 2, 3 (30 degrees) | 240 | -160 | 32, -32 | 100, -100 |
| 4, 5 (45 degrees) | 224 | -149 | 64, -64 | 50, -50 |
| 6, 7 (60 degrees) | 208 | -138 | 96, -96 | 25, -25 |

The second value is for the odd slope. The table was read in the shipped game.

## Type 31: kettle

`TeeKessel`, 13564-13636. Enemy 3_x 2. Flags `CHECKING`, `HITABLE`; 25 hit points; counter = 1.

| Parameter | Meaning |
|---|---|
| 1 | Pause, in steps |
| 2 | x speed of the shots, 16 = 1 pixel per step |
| 3 | Upward speed of the shots, 32 = 1 pixel per step |

Each step: advance the animation; standard hit, mode -1; counter - 1. Below 0: counter = parameter 1, next part of `ATCK` (lid up
for a moment), two shots, enemy 3, type 32: one to the left from (x, y), one to the right from (x + 24, y). Sound 29 if visible.
First in the second step, then every parameter 1 + 1 steps.

## Type 32: kettle shot

`TeeSchuss`, 13656-13728. b = 6. State, **positive = right and down**: `vx` = parameter 1 x 4096, `vy` = -(parameter 2 x 2048).
Flags `CHECKING`, `DAMAGING`.

Each step: advance the animation. Scan 2 cells at (x + 4, y + 6 - 16). It explodes when `vy` >= 0 and y + 6 >= ground, or when
there is a wall on the side it goes to (right if `vx` >= 0). Else `vy` + 8192, without limit, and move. Touching the hero does not
destroy it.

## Type 33: wall cannon

`BallerDing`, 13747-13832. Enemy 3_x 4. Flags `CHECKING`, `HITABLE`; 25 hit points; counter = 1. Parameter 1: pause. Parameter 2:
speed, 16 = 1 pixel per step.

Each step: advance; standard hit, mode -1; counter - 1. Below 0: counter = parameter 1, and one shot aimed at the hero from (x +
4, y + 4): `dx` = heroX + 16 - (x + 4), `dy` = heroY - 16 - (y + 4), `n` = root(`dx`² + `dy`²), stored speeds `-(((d * speed * 16)
/ n) << 8)`. Enemy 5, type 19: not homing, cannot be hit, stops at walls from its 11th step. Sound 36 if visible. `n` = 0 would
stop the original with a division by 0.

## Type 34: rotating fire chain

`FeuerZeug`, 13851-13988. Enemy 3_x 22. Flags `CHECKING`, `HITABLE`, but nothing reads the hits: it cannot be destroyed, although
it has 35 points (13914-13934 are not active).

| Parameter | Meaning |
|---|---|
| 1 | Speed of the angle, units of 1/512 turn per step, signed |
| 2 | Distance between two balls, in pixels |
| 3 | Number of balls |

`angle` is a word with 4 bits of fraction, 0 at the start.

First step: create the balls, enemy 23, type 35, centre (x, y - 4), radius 12, 12 + parameter 2, 12 + 2 x parameter 2... Place
them at `angle`. Then the normal step, so the first angle used is already parameter 1.

Each step: `angle` = (`angle` + parameter 1 x 16) & 8191, then place the chain with `angle` >> 4.

### Placing a chain

`calcsin_kette` (13958-13988), also used by type 36 and by [bosses.md](bosses.md) and
[objects-castle-flight.md](objects-castle-flight.md). `a` is the angle, 0 to 511.

1. `S` = sinus[`a`], `C` = -sinus[`a` + 128].
2. For each link, from the first: `tx` = `cx` + ((`r` x `S`) >> 14), `ty` = `cy` + ((`r` x `C`) >> 14), with `r` the radius and
   (`cx`, `cy`) the centre stored in the link. The product is a signed long; it is multiplied by 4 and the high word is taken, so
   it rounds down.
3. The links only receive `tx`, `ty`. They move there in their own step.

Angle 0 is above the centre, 128 on the right, 256 below, 384 on the left: clockwise on the screen.

`explode_kette` (13990-14000) makes every object of a chain explode, from the given one to the last.

## Types 35 and 37: links of a turning chain

`FeuerDing`, 14020-14053, and `SwingPart`, 14318-14350.

| | 35 | 37 |
|---|---|---|
| Flags | `CHECKING`, `DAMAGING`, `FORCE_RESTORE` | `FORCE_RESTORE` for a link; the end piece gets others from type 36 |
| Animation | advances | does not advance |

The initialisation stores the position of the creation as target and as centre. Each step returns the speed that brings the whole
part of the position to the target at once. This speed moves the hero who stands on the end piece. If a link runs before its
owner, it is one frame late.

## Type 36: swinging platform or ball

`SwingPlatform`, 14077-14299. Flags `CHECKING`, `HITABLE`, but hits are not read.

| Parameter | Meaning |
|---|---|
| 1 | Start angle, 0 to 511 |
| 2 | Other limit. Equal to the first: no limit |
| 3 | Start speed, 16 = 1 unit per step, signed |
| 4 | Distance between two links, in pixels |
| 5 | 0: constant speed. 1: gravity. 2: gravity, and the hero can pump |
| 6 | Number of links |

Bit 0 of the record: a ball at the end instead of a platform.

| Enemy for (6918-6933) | Link | Ball | Platform | Platform of mode 2 |
|---|---|---|---|---|
| World 3 | 25 | 26 | 27 | 33 |
| World 5 | 13 | 15 | 14 | 16 |
| World 7 | 4 | 6 | 5 | 17 |
| World 8 | 6 | 7 | 8 | 9 |

State: `angle` = parameter 1 x 65536, `speed` = parameter 3 x 4096, both 16.16.

First step: parameter 6 links, centre (x, y), radius 8, 8 + parameter 4, ... Let `R` = 8 + parameter 6 x parameter 4. End piece:

| | Centre | Radius | Flags |
|---|---|---|---|
| Ball | (x - 8, y - 8) | `R` + 4 | `CHECKING`, `DAMAGING`, `SPRITE_CHAIN` |
| Platform | (x - 8, y) | `R` | `CHECKING`, `WALKABLE`, `SPRITE_CHAIN` |

Place the chain, then the normal step.

Each step (14192-14282):

1. `angle` + `speed`; the whole part is masked with 511, the fraction is kept.
2. If parameters 1 and 2 differ, `lo` and `hi` are the smaller and the greater. `A` = whole part. `A` < `lo`: `speed` negated,
   whole part = `lo`. Else `A` > `hi`: negated, whole part = `hi`. The fraction stays. In both cases, sound 34 in world 3, even
   out of the screen.
3. Mode 0: go to 7. Else `g` = 6144.
4. Mode 2, friction: if |`speed`| > 131,072, bring it 512 closer to 0.
5. Mode 2, if the hero stands on the end piece and kneels: `w` = whole part of `speed` (rounded down), negated if `A` <= 256.
   `g` = 10,240 if `w` < 0 (the platform goes down), else 9472.
6. Gravity: `A` < 256: `speed` + `g`. `A` > 256: `speed` - `g`. Nothing at 256.
7. `speed` is limited to -524,288..524,288 (8 units per step).
8. Place the chain with the whole part of `angle`.

`A` in 4 to 6 is the value after 1 and 2. In 5, because of the rounding, a speed between 0 and 1 gives `w` = 0 for `A` <= 256, so
a slow descent on that side counts as a climb; on the other side a speed between -1 and 0 gives `w` = -1. Pumping therefore comes
from kneeling on the way down and standing up on the way up.

## Type 41: hooded fighter

`Kaputze`, 14384-14897. Enemy 3_x 28, b = 66. The duel depends on the place, the direction and the attack of the hero. **It does
not use Random.**

| Parameter | Value | Meaning |
|---|---|---|
| 1 | 160 to 300 | Area: how far it goes to the left of its start |
| 2 | 50 | Hit points |

### State

| Name | Variable | Meaning |
|---|---|---|
| `timer` | 1 | Countdown |
| `mode` | 2 | 0 walk, 1 block, 2 jump, 3 punch, 4 charge, 5 warning, 6 hurt. 7 is never reached: the code that starts it is not active (14646-14658) |
| `next` | 3 | Mode after the warning, 3 or 4 |
| `dir` | 4 | 1 right, -1 left |
| `panic` | 5 | Steps during which it keeps its direction |
| `vy`, `h` | 6, 7 | Jump, in 1/256 pixel. `vy` positive = up, `h` negative = above the ground |

Flags `CHECKING`, `HITABLE`, `DAMAGING`, `FORCE_RESTORE`: any contact hurts. Points: `enemyHitPoints` if not negative, else
parameter 2, as for the big spider.

The initialisation looks at the hero with the x that the slot had *before* (14875, 24723), so the first direction can be wrong.
The first walk step corrects it.

First step: create the post, enemy 32, type 42, at ((x + 48) & -16, y + 66), then the normal step. All animations have part 0 for
the right and 1 for the left, except as noted.

### Each step

1. Hit: flash not 0: flash - 1 and no test. Else `GOT_HIT` and `mode` not 6: points minus the strength, copied to
   `enemyHitPoints`. **Below 0** (0 survives): the post is told to go down, and it explodes. Else remove `DAMAGING`; `mode` = 6;
   flash 9; `dir` = 1 if heroX > x, else -1; `timer` = 30; if `vy` and `h` are both 0, `vy` = 512; sound 37; `GEHI`.
2. Rule of the `mode`.
3. If `mode` is not 1, add `HITABLE`.
4. Vertical move: `h` = `h` - `vy`. If it is not negative, `h` = 0, and if `vy` was not 0: sound 2, `vy` = 0. If `h` is not 0,
   `vy` - 32. Offset y + (`h` >> 8).

A jump with `vy` = 1024 lasts 65 steps and rises 66 pixels; with 512, 33 steps and 17 pixels.

### Walk (0)

1. Advance the animation. Test the defence (below). If the mode changed, go to 6.
2. `panic` not 0: `panic` - 1, go to 6.
3. x > start x: `panic` = parameter 1 >> 1, `dir` = -1. Else x < start x - parameter 1: same `panic`, `dir` = 1. Else turn to the
   hero: right if heroX > x.
4. `timer` not 0: `timer` - 1, go to 6. The hero is flickering (`pushed`): go to 6. heroX is not within start x - 48 - parameter 1
   to start x + 48: go to 6.
5. `d` = |heroX - 8 - x|:

   | `d` | Decision |
   |---|---|
   | 0 to 32 | Warning of 10, then punch |
   | 33 to 80 | Nothing |
   | 81 to 100 | Warning of 40, then charge |
   | more | Nothing |

   A warning sets `mode` 5 and `WARN`.
6. Speed half a pixel per step in `dir`.

### Defence

Tested in modes 0 and 1 only (14824-14868). `d` = heroX - 8 - x. It reacts when |`d`| <= 48, the hero looks at it (left if `d` >=
0, right if `d` < 0), and an attack is running (`fightType` not 0). Then `panic` = 0 and:

- leg sweep (`fightType` 16): `mode` 2, `JUMP`, `vy` = 1024;
- any other: `timer` = 25. If not already blocking: `mode` 1, remove `HITABLE`, `BLCK`, part 0 if `d` >= 0, else 1.

So a normal stroke from the front never reaches it while it walks: it must be hit from behind, or in a warning, a punch, a charge
or a jump.

### Other modes

| Mode | `timer` - 1, then | Speed |
|---|---|---|
| 1 block | Defence first. Below 0: `mode` 0, `timer` 0, `HITABLE`, `MOVE` | 0 |
| 2 jump | No countdown. When `vy` and `h` are both 0: `mode` 0, `timer` 0, `MOVE` | 1 pixel per step in `dir`, if 0 < start x - x < parameter 1 |
| 3 punch | Advance first. Below 0: `mode` 0, `timer` 5, `MOVE` | 0 |
| 4 charge | Advance first. Below 0: `mode` 0, `timer` 0, `MOVE` | 3 pixels per step in `dir` |
| 5 warning | Below 0: start `next` | 0 |
| 6 hurt | If `vy` and `h` are both 0 and `timer` < 0: add `DAMAGING`, `mode` 0, `timer` 5, `MOVE` | 1 pixel per step **against** `dir`, if 0 < start x - x < parameter 1 |

In mode 1, a leg sweep can set `mode` 2 in the same step. If `timer` then goes below 0, the mode becomes 0 and it jumps with the
walking picture. The speed of the step that ends a mode is still that of the old mode.

Start of the punch: `timer` = 40, sound 38, `ATCK`.

Start of the charge: `HDBG`, `vy` = 512 (a hop). `l` = |x - heroX| + 20, reduced so that x ± `l` stays between start x - parameter
1 and start x. `timer` = `l` / 3. If it is already past the limit, `l` is negative, the division fails and the charge lasts one
step.

## Type 42: post

`KPfahl`, 14916-14945. Enemy 3_x 32, b = 80. Blocks the way behind the fighter. Flags `CHECKING`, `BLOCKING`. `out` = 80. Drawn
only above its y, with offset y - `out`.

When the fighter dies (mark 0), `out` - 1 per step, and it disappears when it would go below 0: 81 steps. The initialisation
lowers y by 1, but the engine overwrites y after it, so this has no effect.

## Type 43: window man

`WindowMan`, 14968-15066. Enemy 3_x 34, b = 32. Parameter 1: pause when hidden, in steps. No flag at the start, 30 hit points,
drawn only above y + 32, `low` = 32 (hidden), `timer` = 0, state "down, still". It never hurts by contact.

Each step: standard hit, mode -1. Then:

| State | Rule |
|---|---|
| Still | `timer` - 1. If it is not negative, end. Else next line that applies |
| ... down | Start to go up. Sound 35 if visible |
| ... up, nothing thrown | Throw: enemy 35, type 44, at (x + 8, y + 17). Picture unchanged |
| ... up, just thrown | Next part of `MOVE`, add `HITABLE`, `timer` = 50 |
| ... up, waited | Remove `HITABLE`, next part, start to go down |
| Going up | `low` - 2. At 0: still, `timer` = 20 |
| Going down | `low` + 2. At 32: still, `timer` = parameter 1, `MOVE` from part 0 |

The animation does not advance by itself. Offset y + `low`. He comes up in 16 steps, throws in the 21st step after, and can be hit
from the next step for 51 steps.

## Type 44: stone of the window man

`WindowStone`, 15083-15137. b = 15. Flags `CHECKING`, `HITABLE`, `DAMAGING`; 15 hit points. `vy` = -131,072, **positive = down**.
The animation does not advance.

Each step: standard hit, mode -2. Scan 2 cells at (x + 8, y + 15 - 16); if y + 15 >= ground, explode. Else `vy` + 8192, at most
262,144, straight down.

## Type 48: fountain

`Fontaine`, 16415-16629. Enemy 4_x 0. A column of lava that rises and falls, with an optional stone on it.

| Parameter | Meaning |
|---|---|
| 1 | Pause when down, in steps |
| 2 | Pause when up, in steps |
| 3 | Height, in pieces of 32 pixels |
| 4 | Speed, in pixels per step |

| Bit of the record | Meaning |
|---|---|
| 0 | Carries a stone |
| 1 | Waits for the hero to stand on the stone. Always with bit 0 in the data |

Flags `CHECKING`, `DAMAGING`, `FORCE_RESTORE`. Drawn only above y + 20. `mode` = 0, `timer` = parameter 1, `high` = 0,
`pieces` = 0.

First step: with bit 0, create the stone, enemy 2, type 50, at (x, y - 16), first of the chain, with `SPRITE_CHAIN`. Then x - 8
and the normal step.

Each step, after the animation:

| `mode` | Rule |
|---|---|
| 0 down | With bit 1, only if the hero stands on the stone. `timer` - 1; below 0: `mode` 1, sound 43 if visible |
| 1 rising | `old` = `high`, `high` + parameter 4, `n` = (`high` + 24) >> 5. If `n` is `pieces`, end. If `n` > parameter 3: `high` & -32, `mode` 2, `timer` = parameter 2, and with a stone sound 45 if visible. Else `pieces` = `n`, new piece |
| 2 up | With bit 1, not while the hero stands on the stone. `timer` - 1; below 0: `mode` 3 |
| 3 falling | `high` - parameter 4. At 0 or below: `high` = 0, `mode` 0, `timer` = parameter 1. Else if (`high` + 24) >> 5 is not `pieces`: store it and remove the last object of the chain |

New piece: enemy 1, type 49, at (x + 8, y + 8 - ((`old` + 15) & -16)), same drawing limit, at the end of the chain, with
`SPRITE_CHAIN`. From the second one, it takes the picture of the previous last piece, to stay in step.

Then offset y - `high`, and with a stone, its target line = y + this offset.

At the top, `high` passes the limit by 8 pixels or more before it is brought back to 32 x parameter 3: the column and the stone
drop by this amount in one step.

## Type 49: piece of a fountain

`FPiece`, 16648-16668. Flags `CHECKING`, `DAMAGING`. It advances its animation and never moves. Offset 0. The
fountain creates and removes it.

## Type 50: stone on a fountain

`FStone`, 16689-16732. Flags `CHECKING`, `WALKABLE`, `FORCE_RESTORE`. `v` (stored speed, positive = up) = 0. `line` is written by
the fountain.

Each step, with `d` = `line` - 16 - y (word):

| Case | Rule |
|---|---|
| `d` < 0, the column is above | Speed = -`d` pixels up, exactly to the column; fraction of y cleared. If it was falling: `v` = 0, not falling. Else `v` = this speed |
| `d` >= 0 and `v` = 0 and `d` = 0 | Speed 0 |
| `d` >= 0, others | `v` - 6144, falling, speed = `v` |

Offset 0. Because `v` keeps the speed of the column, the stone flies on when the column stops, then falls back, without limit of
speed.

## Type 55: burning stone

`BPlatform`, 16752-16804. Enemy 4_x 6. Parameter 1: delay, always 5. Flags `CHECKING`, `WALKABLE`. `timer` = parameter 1.

Each step:

1. Burnt out: nothing more.
2. Not touched yet: if the hero stands on it, it is touched. End.
3. `timer` - 1. Above 0: end. At 0: next part, and sound 40 if visible when `moon` is set. End.
4. Below 0: advance the animation, speed a quarter of a pixel down. At `timer` = -20: remove `CHECKING` and `WALKABLE`, the hero
   falls. At the end of the animation: burnt out.

Offset and x speed always 0: the offsets of its pictures are ignored. Once touched, it burns even if he leaves. It stays loaded,
with its last picture, until it leaves the window, and then it is new again.

`moon` is set from the stage flags (2361) and cleared when the boss part of the volcano starts (9381, 17103), so there it burns
without sound.

## Type 56: fire arc

`FeuerBogen`, 16826-16935. Enemy 4_x 7. No flag, `mode` = wait, `timer` = 1, part 1 of `MOVE`.

| Parameter | Meaning |
|---|---|
| 1 | Distance at which it starts, in pixels |
| 2 | Pause after a series, in steps |
| 3 | Balls in a series |
| 4 | Pause between two balls, in steps |
| 5 | x speed, 16 = 1 pixel per step, positive = right |
| 6 | Upward speed, 16 = 1 pixel per step |
| 7 | Steps before a ball dissolves. 0 or less: never |

Bit 0 of the record: the balls go through the ground.

Each step:

- Waiting: `timer` not 0: `timer` - 1, end. Else if |centre - heroX| <= parameter 1: throwing, `left` = parameter 3 (doubled on a
  fast machine), sound 39. No ball in this step.
- Throwing: `timer` not 0: `timer` - 1, end. Else create a ball, enemy 8, type 57, at (x, y), with its speeds and its delay.
  `left` - 1, even if there was no free slot. At 0: waiting, `timer` = parameter 2. Else `timer` = parameter 4 (halved on a fast
  machine, rounded down).

Two balls are parameter 4 + 1 steps apart. Speed and offset 0.

## Type 57: fire ball of the arc

`FB_Part`, 16956-17026. b = 14. Flags `CHECKING`, `DAMAGING`. State, **positive = right and down**: `vx` = parameter 5 x 4096,
`vy` = -parameter 6 x 4096, `life` = parameter 7.

Each step:

1. Advance the animation. If it dissolves and the part is over: disappear.
2. `life` not negative: `life` - 1; exactly 0: dissolves, next part. It still hurts. A `life` of 0 becomes -1, so it never
   dissolves.
3. Unless it goes through the ground, and if `vy` >= 0: scan 2 cells at (x + 8, y + 14 - 16). If y + 14 >= ground: disappear,
   without explosion.
4. `vy` + 16,384, at most 655,360 (10). Move.

## Edge cases

| Place | Behaviour to keep |
|---|---|
| 10729 | The jumping shooter compares heroY with its own box, not with its area |
| 10371, 10586 | A wasp lowers the counter of the last active nest |
| 12641-12653 | The big spider moves with the speed of another object in the step that ends the poison |
| 12797-12803 | Before its first choice of a direction, it moves with the whole part of that speed |
| 11859-11862 | The saddle of the dragon takes a fraction of y speed from the x speed of another object |
| 12240, 12305 | First step of a small spider made by the big one: half of its x is used as centre for the scan and the direction, so it can go right for one step. That step is not drawn. In the two normal maps, the line found there is the right one or none, so its height is not changed |
| 13418-13457 | A ball killed on a dangerous tile explodes twice |
| 23913-23916 | The stump of a pod loses its explosions |
| 14450 | The fighter lives with exactly 0 points, the big spider (12607) does not |
| 14926 | The post does not go up by one pixel |
| 9997 | Bit 0 of a spike, described as "play the sound", is not read |

A placed object that exploded does not come back while the stage lasts: its record keeps the mark `ALREADY_INITIALIZED`
(24609-24611). One that was unloaded alive comes back new (24936-24939), so the alien of type 24 always comes back.

## Hardware

| Original | Equivalent |
|---|---|
| `fastCPU`, set on a 68020 or better (313-315): fire arc with twice the balls and half the pause (16889-16891, 16917-16919) | The reference machine is an A500: off |
| Random mixes two bytes of the beam position (89-93): homing shots only | Values to record or replace for a trace ([game-loop.md](game-loop.md)) |
| Division by 0 or overflow of the 68000 | On overflow the operand is left unchanged; the results are given in types 18, 21 and 41 |

## Display between steps

Can be drawn between two steps: positions plus offsets of all moving types, and the parts of a chain, each from its own last two
positions.

Must not be drawn between:

- creation, removal, explosion, change of picture, flash;
- the first position of any created object; new or removed pieces of the tongue and of a fountain;
- floating platform when the water line jumps; drop of a fountain at its top, unless it is wanted as a fast move;
- flying dragon parts when their y is set at once (mark 5, `var10`).

The links of types 35 and 37 move by chords: to draw the arc, interpolate the angle instead, with the same centre and radius. The
warning tremble of type 26 and the hit flash belong to the steps.

## Not established

| Point | What would settle it |
|---|---|
| Most stages hold one record of each created type near a corner of the map, with parameter 0 (shot, link, ball, piece...). They look like stock for the editor. Whether one can come into the window in play is not known | Compare their places with the area the camera can reach |
| Effect of a failed creation (no free slot) for the types that do not check it: the creator would overwrite itself. Whether it happens in play | Count the slots in a trace of 3_2, 3_3 and 1_3 |
| Speed taken by the big spider at the end of a poison attack, or with `dir` = 0, in the real fights | Trace of 2_1 and 2_2 with the slots |
| Order of the links and their owner in each place (late by one frame or not) | It follows from the slot rule; confirm with a trace of 3_2 |
