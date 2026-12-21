# Camera and display

Line numbers are those of `sources/lion.s`. No difference between the source and the shipped binary touches this part
(asm/binary/).

## Scope

Covered: the camera, its limits, the earthquake, the water, the alternating effects, the order of the layers, the size of the
picture, and what the display gives back to the game logic.

The content of each line of the picture (gradation, parallax, palettes under water) is in
[formats/copper.md](../formats/copper.md). This document relies on it and completes it, with the corrections listed
[below](#additions-to-coppermd). `L` is a line of the display, 0 to 207, and `mapW`, `mapH` the size of the map in tiles.

Elsewhere: order of the whole frame ([game-loop.md](game-loop.md)), moves of the hero ([hero.md](hero.md)), activation and drawing
of objects ([objects.md](objects.md)), bosses ([bosses.md](bosses.md)), panel ([hud-text.md](hud-text.md)).

## State

Positions are words in pixels of the map, unless stated.

| Variable | Size | Meaning | Set at a start or restart |
|---|---|---|---|
| `screenX`, `screenY` | word | Camera, as the game logic sees it | `startScreenX`, `startScreenY` (3401) |
| `fakeX`, `fakeY` | word | Camera of the hero, the sprites and the parallax | Same (3402) |
| `monsterX`, `monsterY` | word | Scroll of the tile playfield | Same (3403) |
| `offX`, `offY` | word | Movement of the tile playfield in this step, used by the next `ScrollScreen` | |
| `realScreenX` | 16.16 | Camera while scrolling is forced | Not reset |
| `forceX`, `currForceX` | 16.16 | Wanted and present speed of the forced scrolling | `currForceX = forceX` (3390) |
| `dir_flag` | flag | Scrolling is forced | See below |
| `smart_center` | flag | Soft return to the normal camera after forced scrolling | Off (3394) |
| `yWindow` | flag | The vertical dead zone is on. Cleared at each step (13108) | |
| `heroCenter` | word | Wanted `heroY - screenY` | Only when a stage is loaded: 152 (3350), ride 144 (3364) |
| `climbOffset` | word | Vertical shift of the camera while hanging or climbing | Computed at each step |
| `scrollLockLeft`, `Right`, `Up`, `Down` | word | Limits | When a stage is loaded, below |
| `earthquake` | word | Steps left | Not reset |
| `waterLine` | 16.16 | Mean height of the water, from the top of the map. `InitWater` writes the whole part only | Loading (6172). Also each restart in world 7 (3436) |
| `realWaterLine` | word | Height with the wave | 32767 at each restart (3439) |
| `waterHeight`, `waterSpeed` | word | Amplitude as a shift, speed of the wave (always 2) | Loading (6150-6169) |
| `waterClimbSpeed` | word | Rise of the water, only used in 7_1 | 50 in world 7 (3437) |
| `waveCounter` | word | Place in the sine table, 0 to 511 | Not reset |
| `show_wave` | flag | Parity of the waves. Only changes in stages with water | Not reset |
| `interlace` | word | Parity of the sky, below | Loading (2385-2388) |
| `screenLock` | word | Steps during which the screen stays dark | 10 (3326) |

`dir_flag` is cleared at each restart, then set in 6_1 and in the ride 5_1 (3371-3388). Afterwards the hero changes it: in the
ride it is set while he sits on the mount and unchanged while he jumps (27054-27063), in world 6 it depends on the flight
(27001-27020). The metal dragon also sets it (22372).

### The three cameras

In every stage but the first boss, `fakeX = screenX = monsterX`, and the same for Y (31011-31012).

In the stage of the first boss (`do_fake_plf`), the tiles are used to move the boss, so the three differ (30936-31008):

- `fakeX`, `fakeY` follow the hero as usual.
- `screenX`, `screenY` keep the value they had when the boss stage started. The logic that reads them sees a **fixed screen**.
- `monsterX += monsterOffX + move of fakeX`, same for Y: the tile playfield moves by the movement of the camera plus that of the
  boss.

## Constants and tables

| Value | Meaning | Line |
|---|---|---|
| 150 | Wanted `heroX - screenX` | 30741, 30756 |
| 16 | Horizontal dead zone, each side: 134 to 166 | 30600 |
| 4 | Vertical dead zone, each side, while `yWindow` is set | 30601 |
| 20, 230 | Limits of `heroX - screenX` while scrolling is forced | 30670, 30678 |
| `$1000` | Change of `currForceX` per step, 1/16 pixel | 30656, 30658 |
| 52, in world 6: 44 | Full `climbOffset` | 30822, 30836 |
| 176 | Final `heroCenter` in 1_e and 5_e, reached by +1 per step | 26911-26913, 26938-26940 |
| 16 | Value given to `earthquake` | 30599 |

Limits of the camera (6605-6615): left 0, right `mapW x 16 - 304`, up 0, down `mapH x 16 - 224`. They are computed for the map in
use, so again when a boss stage is loaded. In 1_e the left limit then becomes 9136 (3811, 3855): the camera moves from 9136 to 9456.
In the ride `mapH` is 103, not the 20 of the file (6573).

Forced speeds, pixels per step:

| Place | `forceX` | Line |
|---|---|---|
| 5_1, ride | 3 | 3363 |
| 5_e | 0.5 | 3700 |
| 6_1 | 1 | 3376 |
| 6_e | 1 at first | 3611 |
| 6_e, after each hit of the lantern of the dragon | -4 for 106 calls of `DoHero`, so 53 steps, then 0 | 22311-22322, 22371 |
| 6_e, when the object at x = 576 is created | 0 | 17866-17878, `original/entities.tsv` |

The speed changes by 1/16 per step. 53 steps change it by 3.3 at most, so after a hit the camera never reaches -4: from +1 it gets
to about -2.3, from 0 to about -3.3. It then returns to 0 at the same rate.

### Earthquake

`earthquake` counts down by 1 per step. The offsets are read with the value before the decrement (30607-30612). The index has the
size of a byte offset and not of an entry, so only the first 9 of the 17 entries of the tables are ever used:

| `earthquake` | 16 | 15, 14 | 13, 12 | 11, 10 | 9, 8 | 7, 6 | 5 to 0 |
|---|---|---|---|---|---|---|---|
| X | 2 | -2 | 1 | -1 | 2 | -2 | 0 |
| Y | 3 | -3 | 2 | -2 | 1 | -1 | 0 |

So it moves for 11 steps and counts 16.

Started, always with 16, by: the first boss when hit (15740), the first boss when its tiles change to or from its third picture
(3946-3951), the fall of the last boss (19989), the landing of the statue of 7_2 (20918), the metal dragon when hit (22352), cheat
keys (5841, 5981). A new start during an earthquake sets the counter back to 16.

## Each frame

### Order

One step `k` of the main loop (354-484). The picture prepared by `1` to `7` is shown during the next pass of the beam.

| | Routine | Uses the result of |
|---|---|---|
| 1 | `ScrollSecondPlayfield`: height of the background | `fakeY` of step `k - 1` |
| 2 | `ScrollScreen`: shows the tiles **and the objects** drawn in step `k - 1` | `offX`, `offY` of `k - 1` |
| 3 | `ShowColors`: sky, gradation, red pulse, dark screen | `fakeY` of `k - 1`, its own counters |
| 4 | `Parallax`: layers, clouds, mount | `fakeX` of `k - 1`, its own counters |
| 5 | `ShowSprites`: hero | `heroX`, `heroY`, `fakeX`, `fakeY` of `k - 1` |
| 6 | `SetCopperInts` | |
| 7 | `DoWater`: water level and waves | `screenX`, `screenY` of `k - 1`, level of step `k` |
| 8 | `DoHero`: first the objects (`MoveGegner`, 25969), then the water test, then the hero | `screenX`, `climbOffset` of `k - 1`, `realWaterLine` of `k` |
| 9 | `CheckScreen`: camera | Hero of step `k` |
| 10 | `ShowMonster`, `DoGegner`: creates objects and draws them in the hidden buffer | Camera of step `k` |
| 11 | `CheckKeys` | |

In 6_1 and 6_e `DoHero` runs twice (404-420), the second time with `forceX` = 0, and `CheckScreen` once.

Consequences, all visible:

- On one picture, the hero, the camera, the tiles, the layers and the objects belong to the same step. There is no delay between
  them.
- **The water, the clouds, the parity of the sky, the red pulse and the counter of the ride (its layers and the picture of the
  mount) are one step ahead** of the rest, because steps 3, 4 and 7 advance their counters before showing them.
- Objects decide their moves with the camera of the step before.
- A key read in step `k` is seen on the picture of step `k + 1`.

### Camera, horizontal: 30607-30784

`old = fakeX`, `d = heroX - old`, both whole pixels.

**A. `dir_flag` set** (30633-30689):

1. `smart_center` is set.
2. Whole part of `realScreenX = old`. If the low word of `speedX` is 0 and the world is not 6, the fraction of `realScreenX`
   becomes the one of `heroX`. So a hero at rest on the mount does not tremble against the screen.
3. `currForceX` goes towards `forceX` by `$1000` if they differ.
4. `realScreenX += currForceX` and `heroX += currForceX`, both 16.16.
5. Whole part of `heroX` limited to `realScreenX + 20` to `realScreenX + 230`. The fraction is kept.
6. New camera = whole part of `realScreenX`.

**B. World 6, `dir_flag` clear** (30701-30720). `e = (old x 100) / 250 + 40 - d`, with `old` unsigned. If `e > 2` the camera moves
by -2, if `e < -2` by +2, else it stays. The wanted place of the hero goes from 40 at the start of the map to the right as the
camera advances. `smart_center` is cleared.

**C. Others** (30741-30767):

| `d` | `smart_center` clear | `smart_center` set |
|---|---|---|
| more than 166 | `heroX - 166` | `old + 1` |
| less than 134 | `heroX - 134` | As A.5 and A.6: the camera stays at `realScreenX`, the hero is stopped 20 pixels from its left border |
| 134 to 166 | `old` | `old`, and `smart_center` is cleared |

So the normal camera has no speed of its own and no look ahead: once the hero is out of the dead zone it moves exactly as he does.
After he leaves the mount it waits for him on the left, and returns by 1 pixel per step on the right.

Then, in the three cases (30770-30784):

1. Add the X offset of the earthquake.
2. If the result is **above** the right limit: camera = limit, and `forceX = currForceX = 0`. Forced scrolling ends there for
   good, until something sets `forceX` again.
3. If it is below the left limit: camera = limit.

### Camera, vertical: 30817-30903

1. Base value, with `old = fakeY`:

| Case | Value |
|---|---|
| World 6 | `(heroY - heroCenter + drop) x 85 / 100`, where `drop` is `dracheOffset` if he is flying, else 0 |
| `yWindow` clear | `heroY - heroCenter` |
| `yWindow` set, `heroY - old > heroCenter + 4` | `heroY - heroCenter - 4` |
| `yWindow` set, `heroY - old < heroCenter - 4` | `heroY - heroCenter + 4` |
| `yWindow` set, between | `old` |

   In world 6 the product is unsigned: a negative difference gives a result that is negative as a word, so the limit 0 applies.

2. Add the Y offset of the earthquake. Then the lower limit, then the upper one.
3. `climbOffset`, with `F` = 52, or 44 in world 6:

| State of the hero | `climbOffset` |
|---|---|
| Climbing down from a rope (`CLIMBING` and `FORCE_WACKELN`) | `F - min(climbCount, F)` |
| Climbing up (`CLIMBING`) and `HANGING_ON_ROPE` | `F - min(climbCount, F)` |
| Hanging (`HANGING_ON_ROPE`) | `F` |
| Else | 0 |

4. Camera = value + `climbOffset`. **The limits are not tested again.**

The vertical camera is thus rigid: the feet of the hero are always at `L` = 136, or 128 on the ride, jump and fall included.
`heroY` is his hands when he hangs, and `climbOffset` compensates it. He cannot look up or down.

`yWindow` is set by platforms, in the step where he stands on one that is trembling before it falls (7257, 7445, 7542): the view
does not tremble with it.

### What is shown

With the camera `fakeX`, `fakeY`:

| | Column 0 of the picture | Line 0 |
|---|---|---|
| One playfield | `x = fakeX + 20` | `y = fakeY + 16` |
| Two playfields | `x = fakeX + 24` | `y = fakeY + 16` |

(30353-30362, 4336, 4529.) The tiles and the objects scroll by whole pixels. In 5_e and 6_e the tile playfield is in addition
shifted upwards by `realSchweben`, 0 to 7 lines (30388-30399): the airship floats. This height goes by 1/8 line per call of
`DoHero` towards a random target (25943-25961).

Hero, against the map (31471-31523):

- `x = heroX + offset X` of his picture, for the side he looks to. Each mirrored picture has its own offset.
- The line under the picture is `heroY + offset Y - 48` of the picture ([formats/hero.md](../formats/hero.md)), plus 52 if the
  flag `ON_ROPE` is set, minus 52 if `OFF_ROPE` is set, plus `eaten`. On the ride, sitting: plus `reittierOffset`, else minus
  `realSchweben`. In world 6, not flying: minus `realSchweben`.

**A picture takes two steps to change.** `ShowSprites` copies half of the new picture in one step and the other half in the next,
then shows it (31281-31405). Meanwhile the old one is shown at the new position. `ON_ROPE` and `OFF_ROPE` cover this delay and are
cleared when the new picture appears (31393). Details:

- The half copied is only completed if the wanted picture is the same in the next step. A picture wanted for one step is never
  seen.
- In world 6 both halves are copied in the same step (31381).
- A number above 125, or a mirrored picture that does not exist, leaves the old picture (31274, 31307).

The hero blinks while `pushed` is not 0: he is not shown when `pushed mod 4` is 0 (31900-31904), one picture out of four. In world
6 `pushed` loses 2 per picture, one in each of the two steps: he is hidden one picture out of two if it is even, never if it is
odd. In the four hits of `media/videos/play/6_1.mp4` he is never hidden, and the remake never hides him in
world 6 (owner, 2026-12-21, D6 in DEVIATIONS.md): see "Not established" in [hero-fight.md](hero-fight.md).

## Water

### Level, each step: 28966-29027

Nothing at all is done if the stage has no water (`waterCopper`), `realWaterLine` then stays at 32767. In
the boss stage of 4_1 the water is switched off during the play, so it keeps its last value until a restart. Else:

1. In 7_1 only: `waterLine -= waterClimbSpeed x 536`, in 1/65536 pixel.
2. `show_wave` changes its parity.
3. `waveCounter = (waveCounter + 2) mod 512`: 256 steps for a period.
4. `s` = high byte of the sine entry `waveCounter`, signed: -64 to 64. `realWaterLine = whole part of waterLine + (s >>
   waterHeight)`.
5. `surface = realWaterLine - screenY`, at least 0. From 216 on, nothing is shown, but 1 to 4 were done.

| Stage | `waterLine` at the start | `waterHeight` | Amplitude |
|---|---|---|---|
| 1_1, 1_2, 1_3, 8_1 | `mapH x 16 - 48` | 3 | 8 |
| 3_1, 3_2, 3_3 | `mapH x 16 - 128` | 1 | 32 |
| 4_1 | `mapH x 16 - 46` | 5 | 2 |
| 7_1 | `mapH x 16 - 48` | 3 | 8 |
| 7_2 | `mapH x 16` | 5 | 2 |

(6145-6173, 3430-3436.)

What changes the level:

| Event | Effect | Line |
|---|---|---|
| 3_2, checkpoint of parameter -9999 | `waterLine = mapH x 16 - 48`, `waterHeight` = 3: the water drops by 80 pixels and calms down | 9307-9314 |
| 3_2 hard, checkpoint -9998 | Back to `mapH x 16 - 128`, `waterHeight` = 1, `waveCounter` = 128 | 9319-9327 |
| 7_1, trigger with a parameter from 0 up | When `y - 10 <= waterLine <= y`: `waterClimbSpeed` = parameter, trigger removed | 17900-17915 |
| 7_1, trigger with a negative parameter `-n` | When `heroY <= y`: `waterLine = y + n`, only if this raises the water. Trigger removed | 17886-17898 |
| 7_2, last boss | -1 and +4 per step in its scenes | 19775, 19788 |

A trigger only acts while it exists, so while it is near the screen. In 7_1 the speed 50 gives 0.41 pixel per step. The speeds
used go from 7 to 100.

### What the hero feels: 26014-26047

After the objects have moved, with `margin` = 64, or 20 in 7_2. If `heroY - margin + relOffY >= realWaterLine`:

- 7_2 (lava): if he is not already hurt (`pushed` = 0), `speedY` = 3 upwards, `jump_power` = 0, `heroY -= 2`, he is in a jump and
  loses a heart (`HeroDamaged`).
- Others, **4_1 included**: he is lost. Sound 13, `eaten` = 1. He sinks by 1 pixel per step and dies when `eaten`
  reaches 50, in the 49th step, this one included. The stage then restarts (25983-25999).

Before this limit the water does nothing: he walks and jumps in it as in the air. No test in between, so there is no swimming. The
margin is larger than it looks, because the drawn surface is 17 lines below `realWaterLine` (next section): he is lost when his
feet are 47 lines under the drawn surface.

### What is drawn

The lines under water start at `L = surface + 1` (29037-29039), so at `y = realWaterLine + 17` of the map. The water has no
horizontal movement: the waves are fixed to the map, with a period of 32 pixels (29147-29173), and only their pictures change.

## Alternating effects

Four things are shown on one picture out of two or four. All count steps, not pictures of the screen.

| Effect | Rule | Stages |
|---|---|---|
| Sky | First colour of each entry, then the second, in turn (31101-31103) | 1_1, 3_1, 4_1, 5_1, 8_1 |
| Waves | Step with `show_wave` = 0: wave sprites, 16 lines from `surface - 8`, **and the second playfield is off from `surface - 8` down** (29067-29094). Other step: neither | All with water. Without the second playfield: 3, 7, 8 |
| Hero hurt | Hidden one step out of four | All |
| Object hit | Flash picture on the odd values of its counter `geg_flash` (25413, 25418) | All, see [objects.md](objects.md) |

**Sky and key I.** `interlace` is inverted bit by bit at each step, and the second colour is taken when the result is 0. It starts
at 0 with the flag `INTERLACE`, at 2 without. So 0, -1 alternate and 2, -3 always give the first colour. The key I inverts the bit
1 (5880-5883): it stops the alternation, or starts it, **also in the stages that do not have the flag**. Their lists hold two
different colours too. The choice lasts until the next stage is loaded.

**Pause.** The pause and the exit are refused on the steps without waves (489-493, 5888-5891). The key stays pending and is taken
one step later. The picture held therefore always shows the waves, opaque.

**Red pulse of 7_2** (31057-31075). Colour 11 of the tiles and objects above the lava. A counter in 16.16 grows by 1.25 per step,
never reset. With `c` its whole part mod 128:

| `c` | 0-71 | 72-79 | 80-87 | 88-103 | 104-111 | 112-119 | 120-127 |
|---|---|---|---|---|---|---|---|
| Red, of 15 | 1 | 2 | 3 | 4 | 3 | 2 | 1 |

Green and blue are 0. Period: 102.4 steps, about 2 seconds.

## Layers, from front to back

| Place | Order |
|---|---|
| Lines 0 to 16 | Panel, tiles and objects, second playfield, sky |
| Line 17 to the line where the hero starts | Tiles and objects, second playfield, moon, sky |
| From the line of the hero, normal | Waves, or the trail of the sword, then hero, tiles and objects, second playfield, sky |
| Same, hero swallowed by the Mampfer, two playfields | Tiles and objects, hero, second playfield, sky |
| Same, one playfield | Tiles and objects, hero, sky |
| Ride, from the foreground down | Foreground, hero and mount, ground and objects, sky |
| Ride, from the ground down | Foreground, ground and objects, hero and mount, sky |

(5771-5774, 8982-8985, 29910, 31889, 32352, 32385, 34391.) Objects are part of the tile playfield: none is in front of the hero.
Where colour 0 of a playfield is drawn, the next one is seen.

- The hero only exists from a certain line down: 51, or 52 to 57 when a layer is close, and 17 in worlds 2, 6 and in the boss
  stage of 4_1 (5660-5767). Above it he cannot be seen. This only happens near the top of a map, where the camera is stopped.
- The trail uses the sprites of the waves. On the steps with waves it is cut on their 16 lines.
- The mount is drawn at `x = heroX - 17` for its lower part, 64 pixels wide, and `heroX + 13` for the upper one, 32 wide
  (4861-4864, 4897-4924, 4963-4991). It follows the hero horizontally even when he jumps off.

## Size of the picture

| Stages | Columns | Lines |
|---|---|---|
| All but world 2 | 280 | 208 |
| World 2 | 280 | 192: lines 20 to 191, black behind the panel on the lines 0 to 19 |

(4336-4337, 4529-4530, 31243-31244, 5690-5722.) On an AGA machine the picture is 281 columns wide, and the same code gives world 2
its 208 lines (31246-31250). The reference is the 192 lines of the OCS machine.

**Dark screen.** At each start and restart `screenLock` is 10. While it is not 0, `ShowColors` cuts the picture before its first
line, the planes are off, and it goes down by 1 (30402-30406, 31257-31263). The logic runs during these 10 steps, joystick
included. Each of them also sets `initFlag`, so objects can be created in the middle of the screen. In 6_1 these steps last 1/50
second, not 1/25 (430-437).

**Boss stage of 4_1** (9361-9391, 17086-17110). The second playfield, the water and the moon are switched off and the sky becomes
black. The colour lists are no longer copied (31082). The picture stops following them after the line 16, so the palette stays as
the first 17 lines of the last copy left it. After a restart in the boss stage the lists are empty and the palette is the one of
the stage (4209-4216, 4315-4335).

**Stage of the first boss** (5598-5652, 31786-31842). From the line `1104 - fakeY` down, which is `y` = 1120 of the map, the tile
playfield is replaced by a strip of ground, drawn at `x` = 9152 of the map with the camera `fakeX`, in seven fixed colours: ffc
cc5 a90 670 450 330 010. The colour lists stop there. Nothing is done if that line is 209 or more. `.FOR` is off in the whole
picture.

## What the display gives to the logic

A port must compute these values in the logic, with the timing above, even if its renderer does not need them.

| Value | Used by |
|---|---|
| `screenX`, `screenY` of the step before | Moves and range of objects: 13078-13099, 21988, 22075, 22439, 22546, 23233, 23465, 23581, 23615, 23840 |
| `screenX` of this step, with the **`screenY` of the step before** (`specialScreenY`) | Creation and removal of objects, 24512-24601. In world 6 `specialScreenY = screenY x 85 / 100`, so 85 % twice (13082-13089) |
| Place on the hidden buffer, from `fakeX` | `VISIBLE` of each object (24888-24896): sounds of objects, removal |
| `realWaterLine` | The hero, floating platforms, stones, fish, stone heads, death of objects (11146, 17569, 17972, 18099, 24032) |
| `waterLine` | Triggers of 7_1 |
| `climbOffset` | Ground and collisions of the hero, 28184-28187, 28435, 28650-28658. Change of `heroY` when he is hurt while climbing, 4152-4160 |
| `heroX`, changed by the camera | Forced scrolling and its walls |
| `forceX`, `currForceX` | Speed of the enemies of the flight, `dir_flag` |
| `earthquake` | The first boss cannot be hit while it is not 0 (15730), and shows its flash colours on odd values (15262) |
| `monsterOffX`, `monsterOffY` | Phases of the first boss wait for 0 (15343, 15370, 15404, 15515) |
| `realSchweben` | Ground of the objects in 5_e, height of the dragon |
| Address of the buffer in use | Checkpoints, next section |
| `screenLock` | `initFlag`, and the length of the steps in 6_1 |

The clouds, the parallax, the sky parity, the red pulse and the pictures of the waves give nothing back. `show_wave` only delays
the pause.

### Checkpoints and the two buffers

A checkpoint, the end of a stage and the door of a boss only react in a step where the buffer in use has the higher address of the
two (9294-9302). So the reaction can come one step late. To reproduce it, with `p` the number of planes of the tiles and `S = 42 x
p x 257`:

1. Keep `b`, set to 0 by `InitScrolling2`, and a bit `q`, never reset.
2. In `CheckScreen`, when the tile playfield enters a new column of 16 pixels: `b` +2 or -2. A new row: +672 x `p` or -672 x `p`.
3. If `b >= S`: `b -= S` and invert `q`. If `b < 0`: `b += S` and invert `q`.
4. Then invert `q`. `R(k) = b + (q ? S : 0)`.
5. In step `k` the checkpoint reacts if `R(k - 2) >= R(k - 1)`.

(30047-30079, 30370-30384, 30790-30812, 30909-30932, 31018-31023, 24500-24504.) With a still camera this is true one step out of
two. At a start the two records are `b` and `b + S` (29770-29785), and which is in use depends on the number of steps since the
program started.

## Edge cases

- **The earthquake leaves a trace.** The horizontal offset is added to the camera, and the next step starts from that camera. In
  the dead zone the offsets add up: 2, 0, -2, -1, 0, -1, -2, 0, 2, 0, -2. The camera ends 2 pixels to the left. Vertically nothing
  remains, unless `yWindow` is set.
- With an earthquake near the right limit, the offset alone can pass it and stop the forced scrolling.
- `climbOffset` can bring the camera 52 pixels below the lower limit: the limits are applied before it.
- With `yWindow` set, `old` already contains the last `climbOffset` and earthquake offset.
- `CheckScreen` counts at most one new column and one new row per step, `ScrollScreen` any number (30791-30812, 30909-30932,
  30158-30160). If the camera moves by more than 16 pixels at once, the objects of that step are drawn one or more tiles away from
  their place, for one picture.
- The right limit is only tested with "above": exactly on the limit, forced scrolling goes on, and stops in the next step.
- `heroCenter` is not reset by a death, so after a restart in 1_e or 5_e it is already 176 or on its way.
- `waterLine` is not reset by a death, except in world 7. In 3_2 the changed level remains.
- Under water the hero is shifted to the right as a whole, by the value of the group of 8 lines where his feet are, not line by
  line (29229-29295). The shift starts at the surface. In 4_1 the values are those left by an earlier stage.
- When the surface is above the screen it is drawn at the line 0, waves included.

## Additions to copper.md

| Subject | `formats/copper.md` | Code |
|---|---|---|
| Speed of the water in 7_1 | 10 at first | 50: set at each start (3437) before it is used |
| Second playfield on the pictures with waves | Off under the surface | Off from the top of the waves, `surface - 8` (29067-29094) |
| First line of the water | Not given | `surface + 1` |
| Wobble | Hero included | The hero moves as one block, see above |

## Hardware

- Three buffers in a ring, with every tile drawn 3 times, serve only to scroll cheaply. A port draws the visible tiles. Only the
  rule of the checkpoints depends on them.
- The sprites of the hero are loaded by an interrupt. `pushed`, `sprPri` and the colours of the sword are read at that moment,
  while the logic of the next step may be running. On a slow machine a change can show one picture earlier or later.
- The sequence of the wobble and the floating of the airship are random ([game-loop.md](game-loop.md)).
- If a step does not end in time the same picture stays. The remake does not reproduce it (D1 in
  DEVIATIONS.md).

## Display between steps

For the modern mode. `a` goes from 0 to 1 between the step before and the last step. In world 6 a step lasts 40 ms, except on the
dark screen. "Yes" means: draw at `previous + a x (last - previous)`.

| Value | Between steps | How |
|---|---|---|
| `fakeX`, `fakeY` | Yes | One interpolated camera for the tiles, objects, hero and layers of a picture. Never interpolate the limits or the dead zones |
| Earthquake | Yes | Part of the camera. To keep the shock sharp, the offset may be applied without interpolation |
| `monsterX`, `monsterY` | Yes | Its own interpolation, only in 1_e |
| Hero | Yes | Position with its offsets. See the ropes below |
| Objects | Yes | Place on the map, then subtract the interpolated camera |
| Pictures of the hero and objects | No | The picture of the last step |
| Mountains, marsh, woods, ground, foreground | Yes | Compute the position of each from the interpolated camera, without the rounding of the shifts. The factors are in copper.md. In the ride the source is the counter of +3 per step, not the camera |
| Clouds | Yes | Counter, +speed per step. Unwrap: after 160 comes 0 |
| Stars, moon | Fixed horizontally | Vertically the stars follow the background |
| `bergePos` | Yes | Same formula with the interpolated `fakeY`, without rounding |
| Gradation of the tiles (`.FOR`) | Yes | The colour belongs to the line of the map: `entry = y + 16`. It follows the camera by itself. The entries lost on the interrupt lines are an accident of the machine and can be given back |
| Gradation of the background (`.BCK`, `.SKY`) | Yes | It belongs to the line of the background, or to `fakeY / 4` |
| Surface of the water | Yes | `realWaterLine`. It is one step ahead of the camera in the original: keep the pairs (camera of `k`, water of `k + 1`) |
| Changes of `waterLine` by a checkpoint or a trigger | No | Moved at once |
| Wobble | Optional | The queue moves by one group of 8 lines per step, with values of 0 to 6. Interpolating each group with its own previous value is smooth enough |
| Red pulse, palettes, flashes | No | 4 levels, held 6 to 7 steps |
| Pictures of the waves | No | Every 4 steps, 8 in 4_1 |
| `realSchweben` | Yes | At most 1 line of change per step |

Do not interpolate, and show the last step directly:

1. A start, a restart, a change of stage, and the dark screen.
2. The entry in 5_e and 6_e: the camera and the hero are moved back by a whole number of tiles (3568-3573, 3670-3679). Either
   shift the previous values by the same amount, or skip one interpolation.
3. The change of playfield in 1_e and of display in the boss stage of 4_1.
4. A new object, a removed one, and a counter that wraps around.

**Ropes.** `heroY` jumps by about 52 when he grabs or leaves a rope, while he does not move on the screen. Interpolate the
position that is drawn, with the corrections of `ON_ROPE` and `OFF_ROPE`. When the new picture appears and the flag is cleared,
the drawn position jumps by 52 together with the picture: shift the previous value by the same 52 first.

### Effects shown one step out of two, at 60 to 120 pictures per second

On the original machine the alternation is at 25 Hz on a 50 Hz tube, and the eye sees the mean. Tied to the steps on another
screen, each half lasts 1 or 2 pictures at 60 Hz, 2 or 3 at 120 Hz: the mean colour is right, but the uneven duration is seen as a
flicker. Two choices:

| | Method | Result |
|---|---|---|
| Original mode, or a screen of 50 or 100 Hz | Parity of the step, as it is | Same as the original |
| Modern mode | Build both variants of the same step and show their mean | What the eye was meant to see, without flicker, at any rate |

The mean must cover the whole difference between the two variants:

- **Sky**: mean of the two colours of each entry, then no alternation. Same for the moon, which is made of the same list.
- **Waves**: wave sprites at half opacity, and, from `surface - 8` down, the second playfield at half opacity over the colour 0 of
  the line.
- Compute the mean on linear light, as a screen does, and not on the stored values. The difference is small for the sky, larger
  for the waves.
- The key I then chooses between the mean and the first colour only.

DEVIATIONS.md presently ties these effects to the steps. The mean is a proposal for the owner.

The two others carry a message and are not meant to be mixed: the blink of the hero (hidden 1 step out of 4) and the flash of an
object (1 out of 2) stay tied to the steps, with the state of the last step.

## Not established

| Point | What would settle it |
|---|---|
| What is seen of the hero when his top is above the line where his sprites are loaded: only the part above is cut, or he disappears | A run on the reference configuration, near the top of a map |
| Bottom lines of the marsh, `L` from `bergePos + 160` to 207, when `bergePos` is below 48, at the bottom of world 1 and 4_1. They keep the values of an earlier picture | A picture without the water, or the content of the copper list in an emulator |
| The second playfield under water on the steps without waves: the marsh loses its scroll per line there. Its exact picture is not computed | Successive frames of 1_1 at the bottom of the map |
| Whether the panel is visible during the dark screen | `media/videos`, the 10 steps after a restart |
| Whether the tiles shift by one column when the first boss appears: the buffers are filled for the new camera while `offX` is still pending | A trace of `mapBase` and `pieceX` at that step |
| On the reference machine, whether `pushed` is read before or after the logic changed it | A trace of the interrupt |
