# Object engine

Enemies, platforms, pickups, explosions and parts of bosses are all "objects". This document gives what they share. Line numbers
are those of `sources/lion.s`.

## Scope

| Covered here | Elsewhere |
|---|---|
| Records of the level, slots, creation and removal, order of the steps, animation, hits, chains, drawing, shared helpers | The routine of each type: [objects-common.md](objects-common.md), [objects-swamp-tower.md](objects-swamp-tower.md), [objects-castle-flight.md](objects-castle-flight.md), [bosses.md](bosses.md) |
| What an object reads and writes when it touches the hero | The tests themselves, the carrying of the hero: [collisions.md](collisions.md) |
| The camera values that are used | Camera: [camera-display.md](camera-display.md) |

Files: placed records [geg.md](../formats/geg.md), types and animations [nmy.md](../formats/nmy.md), graphics and hit boxes
[obj.md](../formats/obj.md).

Words used: a **record** is an entry of the level file (`gegner_`), a **type** is an enemy of the `.NMY` (`enemy_`), an **object**
is a used **slot** (`geg_`). Each type has an **init routine** and a **move routine**.

## State

### Global variables

| Name | Size | Meaning | Set or reset |
|---|---|---|---|
| `gegnerBits` | 32 bits | Bit n set: slot n is used | 0 when a level is initialised (6603) and at each restart (6644) |
| `gegnerDeleteMask` | 32 bits | Slots that stay at the end of the step | All ones at the start of each step (13111) |
| `innerFrame` | 4 words | Left, right, top, bottom of the visible area, for the creation | Each step (13078-13099) |
| `initFlag` | bit 0 | Objects may be created inside the visible area | Set at a restart (3409) and while `screenLock` counts (31260), cleared by the next step (13093) |
| `specialScreenY` | word, unsigned | Vertical position of the camera for the objects | Each step (13089) |
| `currGegnerBits` | word | Slot under the feet of the hero, -1 for none | By the search of the ground (28667, 28686), and -1 when the scrolling is initialised (29925) |
| `relOffX`, `relOffY` | words | Offset of the animation of the platform that carries the hero | Each step (13105, 13169) |
| `platformX`, `platformY` | 16.16 | Speed of that platform, subtracted from positions | Each step (13105, 13167) |
| `currHitStrength` | word | Strength of the current stroke: [hero-fight.md](hero-fight.md) | 27542 |
| `.oldGegner` | pointer | First record of the attached group being created | Normally 0 again after each group (24794) |

### Object: one slot

There are 32 slots of 138 bytes (24992-25052, 25149). "Init" is the value given when the object is created, by the two ways of
creation: **L** from the level (24700-24736), **D** dynamic, by another object (6812-6849). "Kept" means that the value of the
previous user of the slot is still there until the type writes it.

| Field | Size | Meaning | Init |
|---|---|---|---|
| `geg_bits` | word | Bit set, below | By the init routine |
| `geg_flags` | byte | Private flags of the type | By the init routine |
| `geg_num` | byte | Number of the slot, 31 for the first, 0 for the last (6586-6590) | Never changes |
| `geg_gegner` | pointer | Its record. A dynamic object points to the record given by its creator, often shared by many objects | Record |
| `geg_ptrMove` | pointer | Move routine | By the init routine |
| `geg_x1`, `geg_x2`, `geg_y2` | words, unsigned | Hit box: left, right, bottom | Kept |
| `geg_y1` | word, unsigned | Hit box: top | `y` of the record |
| `geg_oldY` | word, unsigned | `geg_y1` before this step | Kept, then copied from `geg_y1` at the first step |
| `geg_center` | word, unsigned | Middle of the hit box | `(x + x2) >> 1` of the record, logical, on a word |
| `geg_leftRight` | byte | Not 0: the middle of the hero is right of `geg_center`. Valid with `COLLISION` | Kept |
| `geg_headBang` | byte | Not 0: the hero hits it with his head. Valid with `COLLISION` | Kept |
| `geg_currAnimation`, `geg_currFrame` | pointer, word | Graphic and frame to draw | Kept |
| `geg_drawX`, `geg_drawY` | words | Position of the picture in the map | 0, 0 |
| `geg_chunkOffX`, `geg_chunkOffY` | words | Offset of the current animation | By `FindChunk` |
| `geg_x`, `geg_y` | 16.16 | Position | `x`, `y` of the record, fraction 0 |
| `geg_groundLine` | word | Line of the map under which nothing is drawn, negative for none | -1, before the init routine |
| `geg_spriteChain` | pointer | Next object of the chain, 0 for none | 0, after the init routine |
| `geg_hitPoints` | word, signed | Hit points | Kept |
| `geg_pushX`, `geg_pushY` | 16.16 | Push back after a hit, subtracted from the position | Kept |
| `geg_initDelay` | word, signed | Wait before it lives, below | L: `gegner_initDelay`. D: -2 |
| `geg_flash` | word | Counter of the hit flash, 0 for none | 0, after the init routine |
| `geg_currID` | word | Name of the current animation, as a number | By `FindChunk` |
| `geg_chunk`, `geg_framePointer`, `geg_pingPongPointer`, `geg_offset` | pointers, word | Animation, see [Animation](#animation) | By `FindChunk` |
| `geg_var1` to `geg_var15` | words | Private variables of the type | Kept, or by the init routine |
| `geg_restore...` | 2 x 12 bytes | Background to redraw in each of the two screens | Height 0. No effect on the play |

Bits of `geg_bits` (24978-24991):

| Bit | Name | Written by | Meaning |
|---|---|---|---|
| 15 | `BLOCKING_NMY` | type | Stops the hero |
| 14 | `HITABLE_NMY` | type | Can be hit |
| 13 | `WALKABLE_NMY` | type | The hero can stand on it |
| 12 | `CHECKING_NMY` | type | Contact with the hero is tested |
| 11 | `DAMAGING_NMY` | type | Contact hurts, if 15 is clear |
| 10 | `DAMAGING_ONLY` | type | Changes the way the hero is thrown back |
| 9 | `SPRITE_CHAIN` | type | Part of a chain: never removed for its distance |
| 8 | `FORCE_RESTORE` | type | Redraw its background every time. No effect on the play |
| 7 | `VISIBLE` | drawing | At least one tile of it was in the window when it was last drawn |
| 3 | `GOT_HIT` | collisions | Hit by a stroke at the last test |
| 2 | `STOMACH_HIT` | nothing | Unused |
| 1 | `COLLISION` | collisions | Touched the hero at the last test |

### Record

| Field | Use here |
|---|---|
| `x`, `y`, `x2`, `y2` | Area that decides the creation. The object starts at `x`, `y` |
| `gegner_gegner` | Attached record, see [Attached records](#attached-records). Generators use the same field for what they produce |
| `gegner_initDelay` | 0 for 4,611 of the 4,766 records of the game, else 1 to 600. Never negative |
| `gegner_flags` | Below |

| Bit | Flag | Effect |
|---|---|---|
| 15 | `ALREADY_INITIALIZED` | Not created again from the level. Set only by a creation from the level (24734) |
| 14 | `SMALL_WINDOW` | Removed later, see the windows. Wins over bit 13 (24907-24911) |
| 13 | `LARGE_WINDOW` | Removed much later |
| 12 | `BLOCKED` | Drawn as a full rectangle, without its mask (25682-25686, 25847-25851) |
| 11 | `FORE_ENEMY` | Wants one of the slots drawn last |
| 10 | `GENERATED_ONLY` | Never created from the level |
| 9 | `DEAD` | Its last animation has begun. Read by `DeadManagement` and by some types |
| 8 | `INIT_ONLY_ONCE` | When it is removed for its distance, bit 15 stays set: it does not come back |
| 0-7 | | Own to the type |

Bits 15 and 9 of all records are cleared when a level is initialised (6593-6601), and at each restart in world 7 and in the ride
before its boss (3441-3448). At any other restart, only the records of the objects that are **alive** lose bit 15 (6629-6646). So
an enemy killed before the death of the hero stays dead, and a live one comes back at its start.

Some records written in the code for dynamic objects have bit 8 set through the constant `FORCE_RESTORE`, which has the same
number. It does nothing there: such a record is not in the level.

## Constants and tables

### Slots

Slots are processed and drawn in the order 31, 30, ... 0. The last one drawn is in front, so slot 0 is above all (24866-24874,
24953).

| Wanted | Slots | Order of search |
|---|---|---|
| Behind: `FORE_ENEMY` clear | 31 to 16, then 15 to 0 if these are all used | Highest free number |
| In front: `FORE_ENEMY` set | 15 to 0 only | Highest free number |

### Windows

`camX` is `screenX`, `camY` is `specialScreenY`. Lower limits under 0 become 0. All comparisons are unsigned and include the
limits.

| Window | Left | Right | Top | Bottom | Lines |
|---|---|---|---|---|---|
| Inner | `camX` | `camX + 336` | `camY` | `camY + 224` | 13078-13099 |
| Creation | `camX - 16` | `camX + 352` | `camY - 16` | `camY + 240` | 24576-24601 |
| Removal, no flag | creation left - 48 | `camX + 400` | creation top - 48 | `camY + 288` | 24850-24862 |
| Removal, `SMALL_WINDOW` | `camX - 176` | `camX + 512` | `camY - 176` | `camY + 400` | 24559-24573 |
| Removal, `LARGE_WINDOW` | `camX - 640` | `camX + 976` | `camY - 640` | `camY + 864` | 24542-24556 |

For the third line the limit at 0 is applied twice: `max(0, max(0, camX - 16) - 48)`.

In world 6, `camY = screenY * 85 / 100` (unsigned) and the left side of the inner window is 0 (13083-13087). During the creation
from the level, the creation window and the inner window both go from 0 to 16384 vertically (24583-24591).

### Object numbers of each stage

The script gives the types of the explosions and of other common parts to each stage (2342-2353): [stage.md](../formats/stage.md).

| Stages | Big explosion | Small explosion | Crystal stars |
|---|---|---|---|
| World 1 | 13 | 14 | 35 |
| World 2 | 2 | 1 | 12 |
| World 3 | 6 | 7 | 36 |
| World 4 | 33 | 32 | 28 |
| World 5 | 3 | 2 | 9 |
| World 6 | 9 | 10 | 1 |
| 7_1 | 12 | 13 | 18 |
| 7_2 | 16 | 17 | 18 |
| World 8 | 14 | 13 | 15 |

(6864-6916, 33318-33432.) Both explosions become type 3 in the boss stage of world 1 (3857-3858, 3896-3897).

### Colour of the hit flash

A flashing object is drawn as a silhouette of one colour. The script has one byte per plane, used from the last plane to the first
one (25638-25654): the result is the colour number below. Formats and palettes: [colors.md](../formats/colors.md).

| Planes | Stages | Colour number |
|---|---|---|
| 3 | Worlds 1, 4, 5 | 1 |
| 4 | Worlds 3, 6, 7, 8 | 2 |
| 6 | World 2 | 17 |

The silhouette takes the colour of that register where it is drawn: the gradation of its line, or the colour a boss writes there.
The owner's recordings: pale pink EB9 in 1_e (colour 1 written by boss 1 between 20 and 39 hit points, video frames 997 to 1016 of
`1aaa4955-1_e.mp4`), pale grey-green 8B8 in 2_1 (frames 1136 to 1142 of `d1f6736f-2_1.mp4`), grey-green 8A9 in 7_2 (the demon,
frames 5103 to 5127 of `c66a43fa-7_2.mp4`).

## Level start: sectors

The file is sorted by rows of 352 pixels of `y`, then by `x`. A row ends with a record without type whose `x` is 63488
(6557-6564). The game builds a table of sectors of 22 x 22 tiles, 352 x 352 pixels (34094-34095, 6511-6564):

- entry 0 of a row is its first record;
- entry i is the first record of the row with `x > 352 * i`.

Checked on the 30 lists in use: every record is in the row `y / 352`, none is wider than 144 pixels, so the table misses nothing.
In the ride, 1328 is added to `y` and `y2` of all the records (6353-6362) and all camera rows use the only row of the file
(6569-6580).

## Each frame

One turn of the main loop does, for the objects:

1. `MoveGegner`, the **step**: first action of `DoHero` (25969). In world 6 `DoHero` runs twice per turn (404-420), so the objects
   move twice.
2. Move of the hero, search of the ground, contacts and hits ([collisions.md](collisions.md)).
3. Camera (`CheckScreen`, 421).
4. `DoGegner` (426): creation from the level, then drawing and removal.

When the hero is dying (`dead`) or eaten, 1, 3 and 4 go on but the contacts are not tested (25983-26002, 26953-26970). `COLLISION`
and `GOT_HIT` then keep their last value in every object, at each step until the restart.

### The step: `MoveGegner` (13068-13237)

1. Save `heroY - 1` in `oldHeroY`, `heroX` in `oldHeroX`, `ground` in `oldGround` (whole parts).
2. Subtract the old `relOffX` and `relOffY` from `heroX` and `heroY`.
3. Compute `specialScreenY` and the inner window with the camera of the previous turn. If `initFlag` is set, clear it and put
   65535 in the left side, so that nothing is "inside".
4. Clear `relOffX`, `relOffY`, `platformX`, `platformY`, `yWindow`, `destroyFlag`. Set `gegnerDeleteMask` to all ones.
5. Take a **copy** of `gegnerBits`. For each slot of the copy, from 31 to 0, do the steps of one object, below.
6. `gegnerBits = gegnerBits AND gegnerDeleteMask`.

Consequences:

- An object created by another during the step does not move in this step: it is not in the copy.
- An object that erases itself or another with [`EraseGegner`](#erasegegner) frees the slot at 6 only. A victim with a lower
  number still moves in this step, and the slot cannot be used again in the same step.
- [`DeleteGegner`](#deletegegner) frees the slot at once, but the copy still has it. If the slot comes later in the order, the
  routine of the deleted object runs once more. If a new object took the slot meanwhile, it makes its first move in the step of
  its creation.

### One object in the step

1. `geg_oldY = geg_y1`.
2. `geg_initDelay`:
   - positive: subtract 1. The routine is **not** called. Motion and offset are 0. Go to 4.
   - negative: add 1, then go on.
   - 0: go on.
3. Call the move routine. It returns the motion `d6`, `d7` (16.16, **subtracted** from `geg_x`, `geg_y`), and the offset `d2`,
   `d3` (words, added for the display and the hit box only). If it returns with the carry set, the rest is skipped: position,
   frame and hit box stay as they are. This is the case of an object that was erased, that has just begun to explode, or that
   manages its box itself.
4. If the hero stands on it (`currGegnerBits` equals `geg_num`) and `eaten` is 0:
   - if the long `speedX` is 0, the fraction of `heroX` becomes that of `geg_x`;
   - the fraction of `heroY` becomes that of `geg_y`;
   - `platformX`, `platformY` = motion; `relOffX`, `relOffY` = offset. This is done before the position changes, so both keep the
     same fraction when the same motion is applied to the hero.
5. `geg_x -= d6`, `geg_y -= d7`.
6. Read the frame under `geg_framePointer`: object number and frame number, both unsigned bytes.
7. `drawX = whole part of geg_x + d2 + geg_chunkOffX`, `drawY` the same with y.
8. Hit box, from the header of the graphic (`anim_x`, `anim_y`, `anim_w`, `anim_h`):

| Value | Formula |
|---|---|
| `x1`, `y1` | `drawX + anim_x`, `drawY + anim_y` |
| `x2`, `y2` | `x1 + anim_w`, `y1 + anim_h` |
| `geg_center` | `x1 + (anim_w >> 1)`, logical |

So a routine reads the hit box and the centre of the previous step, and at its first call those left in the slot, or the values of
the table above.

### Creation and drawing: `DoGegner`

The background is restored first (24405-24493). Then:

**Creation from the level** (24510-24821), with the camera of this turn, but the inner window of the step before it:

1. Start row: `(camY - 112) / 352`, or 0 if the subtraction is negative. Start column: `(screenX - 160) / 352`, same rule.
2. Follow the records from this sector, then from the same column of the next row. In a row, stop at the first record whose `x` is
   greater than the right side of the creation window.
3. Skip a record with `ALREADY_INITIALIZED` or `GENERATED_ONLY`.
4. Skip it if its area does not touch the creation window.
5. Skip it if its area touches the inner window: nothing appears in sight.
6. Choose a slot. If there is none, the creation stops for this turn, for all the following records and for the next row.
7. Initialise the object, then its attached records.

A record that found no slot is tried again at each turn, as long as its area is in the band between the two windows. Once it
touches the inner window it waits until it has left it.

`gegnerBits` in memory is not changed yet: a new object is **neither drawn nor tested for removal** in the turn of its creation.
Its init routine must not create objects: they would be lost when the bits are written back (24957).

**Drawing and removal** (24865-24957), slots 31 to 0, with the bits from before the creation:

1. If `geg_initDelay` is negative: nothing.
2. Set `VISIBLE` and draw. If at least one tile can be in the window ([Window of visibility](#window-of-visibility)), done.
3. Else clear `VISIBLE`. If `SPRITE_CHAIN` is set, done.
4. Choose the window of removal from the flags of the record. Remove the object if one of these is true: `geg_x > right`, `geg_x2
   < left`, `geg_y > bottom`, `geg_y2 < top`. Position for two sides, hit box for the two others.
5. Removal: clear `ALREADY_INITIALIZED`, unless `INIT_ONLY_ONCE` is set; free the slot and those of its chain.

At the end the new bits are stored in `gegnerBits`.

### Delays from the creation

| Turn | Created from the level, delay k | Created by an object during the step |
|---|---|---|
| N | Created after the step | Created, delay -2. Not drawn |
| N + 1 | k = 0: first move, drawn, contacts. k > 0: no move, but drawn and contacts with the first frame, for k steps | First move, delay -1. Not drawn, no contact |
| N + 2 | | Second move, drawn, contacts |
| N + k + 1 | First move | |

### From a stroke to the reaction

| Turn | Event |
|---|---|
| N | The picture of the stroke is chosen. The box of the stroke is computed from the place of the hero, after the contacts of this step (27544-27550) |
| N + 1 | The objects move, then their boxes are compared with the box of N. `GOT_HIT` is set |
| N + 2 | The routine of the object sees `GOT_HIT`. The bit is cleared by the contacts of the same step |

`COLLISION` is also read one step after it was found.

## Attached records

After the creation of record A from the level, its attached record B is followed (24742-24796):

1. No attached record: end of the group.
2. B is the record that began the group: end. This is how a circle closes.
3. B has `GENERATED_ONLY`: end.
4. B is not created yet: create it, **wherever it is**, without any window. Go on with the record attached to B.
5. B exists: find the first slot, from 31 down, whose `geg_gegner` is B, used or not. If there is none, or if its bit is not set
   in `gegnerBits` in memory, B is left as it is. Else B is **started again** in the same slot: its chain is freed, its init
   routine is called, its position goes back to the record. Go on with the record attached to B.

Rule 5 does not touch an object created in this same turn, since its bit is not in memory yet. The object that is started again is
drawn and tested for removal in this turn with `drawX` = `drawY` = 0, the new position and the **old** `x2`, `y2`. It can so be
removed at once if its old box is out of the window. It then comes back by the normal rules.

## Animation

An animation ("chunk") is found by its name, a number from 1 to 17 (6086-6102):

| | | | | | | | | |
|---|---|---|---|---|---|---|---|---|
| 1 STAR | 2 MOVE | 3 JUMP | 4 DIE | 5 GEHI | 6 ATCK | 7 GELO | 8 JUAT | 9 TURN |
| 10 SALT | 11 CHAI | 12 WARN | 13 SLID | 14 EXPL | 15 DEAD | 16 BLCK | 17 HDBG | |

It holds a list of entries of two bytes, and one offset (x, y, signed bytes) for each entry, markers included
([nmy.md](../formats/nmy.md)). An entry whose first byte is 0 is a marker. The markers cut the list in **phases**. Nothing moves
by itself: an animation advances only when the routine of the object calls [`UpdateFramePointer`](#updateframepointer), one entry
per call.

## Hit points and hits

The engine does nothing by itself with `GOT_HIT`, `geg_hitPoints` or `geg_flash`. Many types call
[`GegnerHitCheck`](#gegnerhitcheck), others have their own code with other durations. The flash is drawn when `geg_flash` is odd
(25413-25420).

An object that dies by [`InitExplosion`](#initexplosion-and-initstars) and has no `DEAD` animation is erased, and an explosion
takes its place. If it dies in turn N, neither is drawn in the turns N and N + 1, and the explosion is first drawn in the turn N +
2. The record keeps `ALREADY_INITIALIZED`, so the object does not come back.

## Sprite chains

A chain is a list of objects linked by `geg_spriteChain`, from the head to the last link, which has 0. The parts are created by
the routine of the head. They have their own slot, so their own place in the order of the steps: a part moves with the place of
the head of this step or of the previous one, according to its slot number.

- A part has `SPRITE_CHAIN` set, so its distance never removes it. The head has the bit clear and is tested alone: when it goes
  out of its window, the parts go with it, even if they are on the screen.
- Freeing a chain does not touch `ALREADY_INITIALIZED` of the records of the parts.
- `EraseGegner` on the head does not free the parts. The type must do it.

## Objects on the ground

The ground is searched on one column by [`EnemyGroundCheck`](#enemygroundcheck). The usual call is, with `feet = whole part of
geg_y + enemy_baseLine`:

- x = `geg_center`, y = `feet - 16`, 3 cells;
- no ground: the object falls, or turns;
- ground found while walking: `geg_y = ground - enemy_baseLine` (whole part only, the fraction is kept);
- in the air: it lands when `feet > ground` (unsigned, strict), so one pixel too deep, and is then put on the ground.

`enemy_baseLine` is the distance from the position to the feet, from the type or its `PARA` block (6243). Each type gives its own
search.

## Window of visibility

The picture is tested by tiles, not with the hit box (25219-25383). Origin: `ox = (fakeX AND -16) + 16`, `oy = (fakeY AND -16) +
16`. The window is 19 columns and 14 rows of 16 pixels from there. `fakeX`, `fakeY` are the camera; in the boss stage of world 1
`ox` is also increased by `(fakeX mod 16) - (monsterX mod 16)`, and `oy` in the same way (24827-24847).

With `dx = drawX - ox`, `dy = drawY - oy`, `W` and `H` the size of the graphic:

| Value | Formula |
|---|---|
| First column | `dx >> 4` |
| Columns | `(W + 15) / 16`, plus 1 if `dx mod 16` is not 0 |
| First row | `dy >> 4` |
| Rows | `(dy mod 16 + H + 15) / 16` |

The object is "drawn" if a column is in 0 to 18 and a row in 0 to 13. With `geg_groundLine` not negative, it is not drawn when
`geg_groundLine - oy <= 0` (25248-25255).

"Drawn" does not depend on the pixels: a graphic without any piece, or hidden under its ground line, is still `VISIBLE`. The size
is the full graphic, so an object can be `VISIBLE` with its hit box out of the screen.

## Draw order

- Objects: slots 31 to 0, the last one in front. At equal rank the order is the one of creation: the first created has the higher
  number.
- Background records fill 31 to 16, foreground ones 15 to 0. `FORE_ENEMY` is only the choice of the half. A background object that
  finds its half full is drawn among the foreground ones.
- In the turn: level order inside a row, the row of the camera first, attached records just after the one that brought them.
- All objects are drawn over the tiles. The hero is a hardware sprite: his priority against the playfields is in
  [camera-display.md](camera-display.md).
- `geg_groundLine`: rows of the map at or under this line are not drawn. The hit box is not cut.

## Shared helpers

Object, record and type are always those of the caller unless stated.

### FindChunk

Lines 639-667. Input: number of the animation. Output: "found" or not.

Searches the animations of the type in file order. Found: copies its offset to `geg_chunkOffX/Y`, its frame list to `geg_chunk`
and `geg_framePointer`, the size of the list to `geg_offset`, the number to `geg_currID`, and clears `geg_pingPongPointer`. The
animation starts again even if it was the current one. Not found: nothing changes.

### NextPhase

Lines 615-624. From the current entry, goes to the entry that follows the next marker, whatever the marker is. Clears
`geg_pingPongPointer`. There is no control of the end of the list. Called n times after `FindChunk`, it selects phase n.

### GetOffset

Lines 628-635. Output: the two signed bytes of the offset of the current entry, extended to words. Most routines call it at their
end, so the offset belongs to the frame shown in this step.

### GetOnset

Macro, lines 172-184. The offset of the mirrored entry, for animations played in the other direction: with N entries in the list,
markers included, and the current entry i, reads the offset N - 2 - i. Used by the type `SpriteChain` (11822) and by boss 7
(20025).

### UpdateFramePointer

Lines 24122-24165. Advances the animation by one entry. Output: a code, and the new `geg_framePointer`.

`p` is the current entry, `pp` the target of a backward play (0 for none), `n` the second byte of a marker, signed.

1. If `pp` is set: `q = p - 1`. If `q = pp`, clear `pp` and the code is 1, else 0. If `pp` is not set: `q = p + 1`, code 0.
2. `q` is a frame: `p = q`. Return the code.
3. `q` is a marker:

| `n` | Action | Code |
|---|---|---|
| 0 | `p` does not change: the last frame stays | -1, at every call from now on |
| negative | `p = q + n` | 1 |
| positive | `p = p - 1`, `pp = q - n` | 0 |

So code 1 is the end of a loop or of a backward play, -1 the end of the phase. With a positive `n`, the last frame is shown once,
then the frames before it down to the entry `q - n`, then forward again from `q - n + 1`. The game has only two such markers, with
12 and 14. With `n` under 3 the backward play would miss its target.

### InitGegner

Lines 6727-6860. Creates an object from a record at run time. Inputs: a record, and a number:

| Number | Type | Test |
|---|---|---|
| 0 or more | This type, also written in the record | None |
| -1 | The one of the record | Refused if the area of the record touches the inner window |
| -2 | The one of the record | None |

Output: true or false, and the new object. Order:

1. Choose a slot with the rules above. In world 6, slots 3 to 0 are never given to a foreground object here, but the level can use
   them. If slots 15 to 4 are full the creation fails.
2. `geg_groundLine = -1`, `drawX = drawY = 0`. Call the **init routine**.
3. Then: delay -2, flash 0, chain 0, record, position, `geg_y1`, centre. An init routine cannot give these values, and cannot read
   the position from the object, only from the record.
4. Set the bit of the slot in `gegnerBits` at once.

`ALREADY_INITIALIZED` is not set. With the usual record whose `x2` is 0, `geg_center` is `x / 2` until the box has been computed
once.

### EraseGegner

Lines 6677-6692. Takes the object given out of `gegnerDeleteMask`: it disappears at the end of the step. Nothing else changes: the
record keeps `ALREADY_INITIALIZED`, the chain is not freed. The routine must then return with the carry set.

### DeleteGegner

Lines 6654-6671. Input: a slot number. Clears its bit in `gegnerBits` at once. See the consequences in [the
step](#the-step-movegegner-13068-13237).

### DelSpriteChain

Lines 24385-24397. Input: the first **part** of a chain, not 0. Frees this slot and all the following links. Only used inside the
creation and the removal of `DoGegner`.

### GegnerHitCheck

Lines 23943-24107. Common reaction to the strokes. Input `p`, the phase of the `JUMP` animation for the push, or -1 (no push) or
-2 (no push, and falls when it dies). It either returns to the routine ("nothing to do") or **ends the routine of the object for
this step** with the motion given below and the offset of the current frame. During the reaction the animation does not advance.

**A. `geg_flash` is 0.**

1. `GOT_HIT` clear: return to the routine.
2. Sound 7, see [Sound of an object](#sound-of-an-object). `geg_hitPoints -= currHitStrength`.
3. Hit points left (> 0): if `p >= 0`, select the animation `JUMP`, phase `p`, `pushY = 0`, and `pushX` = 2 pixels in the
   direction the hero looks to (-`$20000` to the right, `$20000` to the left). The direction is inverted for the round slash
   (`fightType` 8). `geg_flash = 10`. Motion 0.
4. No hit points left (<= 0): clear `CHECKING_NMY`, so it no longer touches the hero. `geg_flash = 5`, or with `p = -2`: 10 and
   both pushes 0. Motion 0. `HITABLE_NMY` stays, without effect since the flash has priority.

**B. `geg_flash` is not 0 and hit points > 0.**

1. `geg_flash -= 1`. If `p < 0`: motion 0, end.
2. `pushX` goes towards 0 by `$2000`. `pushY -= $2000`, which is a fall.
3. Ground at (`geg_center`, `feet - 16`, 3 cells). If there is ground:
   - first the walls, only if the ground value is over 7 as a signed word: going left (`pushX > 0`) with bit 9 set, `geg_x += 2`;
     going right (`pushX <= 0`) with bit 8 set, `geg_x -= 2`. In both cases invert `pushX`. A damaging ground has bit 15, so it is
     negative: walls are ignored there;
   - then, in all cases: if `feet > ground` (unsigned), `geg_y = ground - baseLine` and `pushY = 0`.

   Without ground, the walls are not tested.
4. Motion `pushX`, `pushY`.

The flash lasts 10 steps after the hit. New strokes are ignored until it is 0.

**C. `geg_flash` is not 0 and hit points <= 0.**

- `p` other than -2: `geg_flash -= 1`. At 0, [`InitExplosion`](#initexplosion-and-initstars), 5 steps after the fatal hit. Before
  that, motion 0.
- `p = -2`: set `INIT_ONLY_ONCE` in the record. `geg_flash -= 1`, and 1 becomes 2, so the counter ends at 2 and the flash stops.
  `pushY -= $2000`. `m = (geg_y2 + geg_y) >> 1`, logical. If `m > realWaterLine` (unsigned), explosion. Else search the ground at
  (`geg_center`, `m - 16`, 3 cells): if `ground <= geg_y2` (unsigned) explosion, else motion `pushX`, `pushY`.

### InitExplosion and InitStars

Lines 6935-7014. The object dies. `InitExplosion` uses the small explosion of the stage and plays sound 12 (if visible);
`InitStars` uses the crystal stars, without sound.

1. If the type has the animation `DEAD`: select it, set the flag `DEAD` in the record, `geg_bits = 0`, `var1 = 0`, `var2 = 2` (4
   with a 68020 or better). The object stays, see `DeadManagement`.
2. Else erase the object and create another one behind (no `FORE_ENEMY`), at the middle of the **hit box**:

| `x2 - x1`, signed | Type | Position |
|---|---|---|
| <= 16 | Small explosion, or stars | `((x1 + x2) >> 1) - 8`, `((y1 + y2) >> 1) - 8` |
| > 16 | Big explosion, also for `InitStars` | `((x1 + x2) >> 1) - 16`, `((y1 + y2) >> 1) - 16` |

Both ways return with the carry set. If no slot is free there is no explosion; the slot of the dying object cannot be used, it is
free only at the end of the step.

### DeadManagement

Lines 23909-23936. To be called first by the move routine. If the record does not have the flag `DEAD`, returns. Else it **ends
the routine** for this step:

1. If `geg_bits` is not 0, `var2 = 0`.
2. If the current animation is not `DEAD` (object created again after its death), select it and `geg_bits = 0`.
3. `DeadExplosion` with the positions (5, 10), (-9, -3), (1, -7), (-11, 9): small explosions around, see
   [objects-common.md](objects-common.md). Motion and offset 0.

The animation does not advance: the object stays on the first frame of `DEAD`, without contact. `VISIBLE` is one of the bits of
`geg_bits`, and the drawing sets it in the turn of the death. So rule 1 cancels the small explosions at the next step for an
object that can be seen.

### EnemyGroundCheck

Lines 24178-24348. Inputs: x, y (words, map), number of cells n. Outputs: ground line `g` (65535 for none), ground value `t`.

1. Column `x >> 4`, row `y >> 4`, logical. If the row is the last one of the map or more, no ground.
2. For each of the n cells downwards, on the six low bits of the ground byte ([map.md](../formats/map.md)):
   - 0: look at the neighbours in the same row. Right cell with a wall on its left side (bit 3) and no slope: set bit 8 of `t`.
     Left cell with a wall on its right side (bit 2) and no slope: set bit 9. Next cell;
   - not 0: if the tile has `DAMAGING_ELEMENT` or `DEADLY_ELEMENT`, set bit 15 of `t`, even if the search goes on. A `ROPE` tile
     is ignored: next cell. Else compute the height; if this cell has no ground at this x, next cell.
3. The height is the one of [collisions.md](collisions.md#height-of-the-ground): low byte of `t` from 0 to 7, `g` = top of the
   cell + height.
4. Nothing found: 65535. But in the ride, if the line reached (top of the first cell that was not tested) is greater than
   `realFakeGround`, unsigned, the result is `realFakeGround` (24259-24266).

Bits 8, 9 and 15 are added up over the cells. When the search fails because of rule 1, `t` is the height of the map minus 1, not a
ground value (24186-24189): test `g` first. When a 60 degree cell was left for the next one and nothing is found, the low byte of
`t` stays 6.

### SquareRoot

`sqr0`, lines 24365-24379. Input: signed long `v`. Output: whole part of the root.

| `v` | Result |
|---|---|
| Negative | 0 |
| 0 to 1073741823 | `floor(sqrt(v))` |
| More | 32767 |

### Random

Macro, lines 89-93. Changes only the low byte of the result; callers mask it. See [game-loop.md](game-loop.md).

### Sound of an object

Macro `PLAYGEG`, lines 40-48. Plays the effect only if `VISIBLE` is set, that is, if the object was drawn in the previous turn. An
object created during the step is never visible before its second drawing. Effects: [audio.md](audio.md).

## Edge cases

Behaviour of the original, to be kept.

1. **Waiting object taken for the platform.** When `geg_initDelay` is positive, step 4 of [One object](#one-object-in-the-step)
   compares `geg_num` with a register that was not loaded (13124-13133, 13152). If the object processed just before went through
   all its steps, the register holds half of the width of its hit box (`anim_w >> 1`, low byte). If that object returned with the
   carry set, it normally holds `currGegnerBits`, so the test is right. If no object was processed before, it holds 0. On
   equality, the waiting object clears `platformX`, `platformY`, `relOffX` and `relOffY`, copies its fraction (0) to `heroY`, and
   to `heroX` if `speedX` is 0. A hero carried by an object with a higher slot number then misses this motion. Example: a waiting
   object in slot 24, after an object with a box 48 wide.
2. **Group cut by a lack of slots.** `.oldGegner` keeps its value (24650, 24816). At the next creation, that one is taken as part
   of the old group: after it, the search goes on from the old record instead of the next one (24790-24802).
3. **Copy of the bits.** See the consequences in the step: deleted objects that still move, slots used again in the same step.
4. **Objects touched when the hero dies** keep `COLLISION` and `GOT_HIT` during his death. With `GegnerHitCheck` such an object is
   hit again each time its flash ends.
5. **No window for a group.** An attached record is created even if it is far away or in the middle of the screen (24761-24762).
6. A slot freed by a chain during the creation, when an attached record is started again, can be missed: the search of a free slot
   goes on downwards from the last one found in this turn (24654-24664, 24686-24698).

## Hardware

- Two screens are used in turn. The background of a slot is redrawn when the frame or the position changed, from a signature kept
  for each screen (24427-24446, 25389-25397). Objects themselves are drawn at each turn. A port that redraws everything gives the
  same picture.
- The graphics are drawn by the blitter with a mask per word. Rows are cut at the ground line, columns at 19 tiles from the
  origin.
- `fastCPU` (68020 or better, 313-315) changes the number of small explosions, above and in
  [objects-common.md](objects-common.md).

## Display between steps

- Can be drawn in between: `drawX`, `drawY` of an object used in both steps, with the same `geg_num` and the same creation.
- Not in between: first drawing, object started again, slot given to another object, frame number, flash. `drawX` contains the
  offset of the frame, which can jump when the animation changes: interpolate the position `geg_x`, `geg_y` and add the offset of
  the current frame.
- In world 6 a displayed picture has two steps. Only the second one is drawn by the original.

## Not established

| Point | What would settle it |
|---|---|
| Which value of `fastCPU` the remake follows. On the reference A500 it is false: 2 in `var2`, and no small explosions | Owner's choice |
| Whether edge cases 1, 2 and 6 happen in a real game | Trace of the slots on complete stages |
| What is drawn when `geg_framePointer` is on a marker. The code then keeps the old graphic with frame -1 and a box read through an unknown pointer (13183-13210) | None of the code read here does it. A trace that looks for it |
