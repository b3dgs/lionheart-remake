# Colour gradation, parallax and water, line by line

How the tables reach the screen. Line numbers are those of `sources/lion.s`. Tables: [colors.md](colors.md),
[plf.md](plf.md). `original/screens` shows the result of these rules at the start of 12 stages, without sprites, objects
or water.

`L` is a line of the display, 0 to 207: raster line `$30 + L`. `mapH` is the map height in tiles. Divisions by a power of two
are shifts, rounded down. "mod" is never negative.

## Screen

| | One playfield | Two playfields |
|---|---|---|
| Stages | 2, 3, 6, 7, 8 | 1, 4, ride |
| Width | 280 pixels, position `$94` | 280 pixels, position `$98` |

(4336-4337, 4529-4530.) On AGA the window is one pixel wider on the right (4339-4343).

At the line `L`, the map is shown from the line `fakeY + 16 + L`. `fakeX`, `fakeY` are the position of the screen, as
kept by `ScrollScreen` (31007-31012) for the routines of this page. The highest `fakeY` is `(mapH - 14) x 16` (6612-6615).

Everything below is done once per frame, in this order (376-382): position of the background, scroll, colours, parallax, hero,
interrupts, water.

## Copper list: 36 bytes per line

34346-34490. The list is written in memory, then the copper runs it at each frame.

| Offset | Instruction | Filled by |
|---|---|---|
| 0 | Register = value | `.FOR` |
| 4 | Register = value | `.BCK` |
| 8, 12, 16 | Three registers | Parallax per line, moon, colours of the panel |
| 20 | Wait line `L`, position `startX` | |
| 24 | Colour 0 = value | `.SKY` |
| 28 | Wait line `L`, position `endX` | |
| 32 | Colour 0 = black | |

`startX`, `endX` = `$49`, `$D5`, or `$45`, `$D1` where the second playfield has 3 planes (4202-4207).

The sky is therefore only visible between `startX` and `endX`: the borders are black. The registers of the line `L` are written
after the end of the line `L - 1`, in the border, so a colour is valid for the whole line `L`.

Before the first line, 64 more entries (`dummy_sky`) are run: 32 of `.FOR` then 32 of `.BCK`.

### Lines that lose their colours

The copper list raises interrupts for the layers and the hero. The request is written over the bytes 0 to 7 of its line, after the
colours were copied there, so the entries of `.FOR` and `.BCK` of that line **never reach the screen**: the two colours keep their value
until another entry changes them. With `h` = `bergePos`:

| Lines | Stages | Source |
|---|---|---|
| First line of each band of clouds that fits, minus 1 | World 1 | 5372 |
| `h - 2` | World 1 and 4 | 5458, 5533 |
| `h + 49` | World 4 | 5499 |
| `h + 63` | World 1 and 4 | 5550 |
| 17 | World 6 | 5668 |
| 51 | Others | 5746-5767 |

The last one moves when another request is close. If one of the lines 50 to 55 already has a request, the highest `k` of them gives the line
`k + 2`. A request on the line 56 is looked for first, and leaves it on 51 (5731-5764).

Checked against the screenshots of `media/`: with this rule 210 more pixels of the tiles are right in 1_2, 744 in 1_3 and 36 in 1_1, and 59 of the
background in 4_1. What still differs on the tiles of 1_2 is under the hero and the panel.

## Colours: `ShowColors`, 31056-31240

| List | Entry on line `L` | Entries run before the line 0 |
|---|---|---|
| `.FOR` | `fakeY + 32 + L` | `fakeY` to `fakeY + 31` |
| `.BCK` | `160 - bergePos + 32 + L` | `160 - bergePos` to `+ 31` |
| `.SKY`, two playfields | `160 - bergePos + L` | |
| `.SKY`, one playfield | `fakeY / 4 + L`. World 6: `fakeY / 2 + L` | |

A portable way: keep 16 registers. For each frame apply the 32 entries before the line 0, then at each line apply the entry of the
line and draw. A register keeps its value until another entry changes it. Because one entry changes one colour, two lines with
the same background can differ by one colour only. Replacing this by full palettes per line loses nothing if the palette of each
line is computed that way.

- `.FOR` is not applied in the ride, in the boss stage of world 6 and when a fake playfield is on (31143-31153).
- `.SKY` alternates its two colours at each frame if the stage has `INTERLACE` (31101-31103): the eye sees the mean.
  The key I switches this on or off in any stage (5880-5883).
- Nothing is computed again in the stage of the boss of world 4 (31082): the colours stay as they were.
- Nothing is applied in world 2 (31079). Its display is also shorter: the lines 0 to 19 are black behind the panel (5690-5722) and the
  screen ends after the line 191 (31244).
- Everything drawn with the blitter (tiles, enemies, objects) uses the colours 1-7 or 1-15, so it is graded by its **line on the
  screen**: an enemy that jumps changes colour. The hero is made of hardware sprites with colours 16-31. He is never graded.
- 7_2: colour 11 pulses in red. `c = (c + 1.25) mod 128` per frame. Red is 1 while `c < 64`, then rises from 1 to 4 and comes back,
  one step every 8 of `c` (31057-31075).

## Moon

Two sprites, 32 x 32 at the line 18 of the display, behind the playfields (4282-4283, 5771). Its three colours come from the
`.SKY` (31209-31239), for `k` from 0 to 31 and with `s = 160 - bergePos`:

| Colour | Value on the line `18 + k` |
|---|---|
| 31 | `SKY[s + 22 + k]` |
| 30 | `SKY[s + 32 + k]` |
| 29 | `SKY[s + 39 + k]` |

The moon is the sky with its gradation shifted down.

### Position

The position is in the control words of the two sprites, written once by `InitCopper` when the stage has `MOON` (4279-4283):
`$42a06200` for `moonLeft`, `$42a86200` for `moonRight`. The moon shares the sprites 6 and 7 with the numbers of the panel, lower
on the screen (34675-34698).

| | Control word | Hardware position | On the screen |
|---|---|---|---|
| Left half | `$42a06200` | x = `$a0` x 2 = 320, lines `$42` to `$62` = 66 to 97 | x 169 to 184, lines 18 to 49 |
| Right half | `$42a86200` | x = `$a8` x 2 = 336, same lines | x 185 to 200, lines 18 to 49 |

On the screen: x = hardware x + 1 - 152, line = hardware line - 48. The display starts at `$98` = 152 and `$30` = 48, set by
`InitSwampCopper` for the stages with two playfields (4437). The 1 is the sprite hardware: a sprite is shown 1 low-resolution
pixel to the right of its coordinate, counted as the display window counts. x is counted from the first pixel shown of the
playfield of the tiles, which is the first pixel of the window: neither the fetch position nor the fine scroll moves the window.
The view is 280 wide, so the middle of the moon is 45 pixels right of the middle of the view.

The same pixel applies to every hardware sprite, since it is the hardware and not the code:

| Sprites | Hardware x | On the screen | Where |
|---|---|---|---|
| Hearts, sprites 0 and 1 | 152, 168 | 1, 17 | 34640, 34644. Measured: [hud-text.md](../specs/hud-text.md#the-panel-sprites) |
| Icons, face and digits of the panel, sprites 2 to 7 | 208 to 414 | 57 to 263, hardware x - 151 | 34648-34688, same table of hud-text.md. The digits share the sprites 6 and 7 with the moon |
| Hero, sprites and not blitter objects, colours 16-31 | `heroX` - `fakeX` + 129 + `offX` | 2 pixels right of `heroX` on the map, 1 from the code and 1 from the hardware | 31516-31520, [hero.md](../specs/hero.md) |

Tiles, enemies and objects are drawn in the playfields and have no such offset.
- The value is the same constant for the four stages with `MOON`: 1_1, 1_2, 1_3 and 4_1 (33319, 33337, 33353, 33385).
- It never moves during play. These two words are written nowhere else, except cleared when the boss part of 4_1 starts (9381-9383,
  17103-17105). Only the colours change, with `bergePos`.
- The sprites go behind both playfields from the line 17 (`moonBack`, 5771-5774): tiles, objects, clouds and mountains hide the moon.

In `original/screenshots/stage1_start.png` the moon **is there**, at this place, but hard to see. A tree, a branch and a cloud hide
its left and upper parts. What remains, lines 35 to 49, is one step of colour away from the sky: sky `dd3377` and moon
`ee3377` on the line 40, sky `ee3388` and moon `ee3399` on the line 48. Its lower edge is on the line 49, as computed. Placing the picture of the moon over the screenshot, the pixels that differ from the sky fit the picture at x 169, line 18, for 321 of 324 pixels not hidden; at x 168 for 228 of 332.

## Parallax of world 1 and 4

### Height of the background: `bergePos`

Line of the top of the mountains (4565-4586).

| Stage | `bergePos`, at most 128 |
|---|---|
| Level 1 | `(mapH x 16 - fakeY) / 4 - 14` |
| Levels 2 and 3 | `(mapH x 16 - fakeY) / 8 + 19` |

### Layers, from top to bottom

| Layer | Lines | Horizontal position `x`, in pixels of the layer |
|---|---|---|
| Clouds (world 1) | 0 to `bergePos - 1` | 6 bands, below |
| Stars (world 4) | 0 to `bergePos - 1`, row `128 - bergePos + L` | 0: fixed (5300-5316) |
| Mountains (world 1) | `bergePos`, 64 lines | `fakeX / 4` mod 160 (5417-5459) |
| Far mountains (world 4) | `bergePos`, 51 lines | `fakeX / 8` mod 256 (5503-5534) |
| Near mountains (world 4) | `bergePos + 51`, 13 lines | `fakeX / 4` mod 256 (5467-5500) |
| Marsh, lava | `bergePos + 64` to 207, at most 96 lines | Per line, below |

**Clouds** (5327-5411). The bands are stacked from the mountains upward. Each has a counter in 16.16 pixels, +speed per frame,
-160 when it reaches 160. `x` = counter.

| Band | Height | First row in the picture | Speed | First counter |
|---|---|---|---|---|
| 0, the lowest | 13 | 115 | `$5555` | 30 |
| 1 | 13 | 102 | `$8000` | 45 |
| 2 | 19 | 83 | `$AAAA` | 142 |
| 3 | 21 | 62 | `$10000` | 73 |
| 4 | 29 | 33 | `$15555` | 12 |
| 5, the highest | 33 | 0 | `$18000` | 111 |

The band that does not fit is cut at the top. The counters are never set back: they go on from stage to stage.

**Marsh and lava**: the 2.5D ground (5540-5592). Each line has its own scroll. With `n` the line from the top of the marsh:

1. `d = (fakeX / 2) mod 128`.
2. `x = (period[n] x d) / 256`, where `period` goes from 161 to 541 by 4 ([marsh_period.tsv](../../../original/tables/marsh_period.tsv)).
3. `x` selects the word address and the fine scroll in `sumpf.tab`
   ([marsh_shift.tsv](../../../original/tables/marsh_shift.tsv)), written to the three free registers of the line
   `bergePos + 64 + n`.

So the line `n` moves by `period[n] / 512` pixels per pixel of the map: 0.31 for the farthest, 1.06 for the nearest. The picture
repeats every `period[n] / 2` pixels on the line `n`, which is why `d` can wrap at 128.

### Second playfield: colours and planes

| Layer | Planes | Colours |
|---|---|---|
| Clouds, stars, marsh, lava, mountains of world 4 | 2 | 9-11 |
| Mountains of world 1 | 3 | 9-15 |

`.BCK` gives the gradation. These sets are written once at the top of a layer, then `.BCK` goes on changing them:

| Layer | 1_1 | 1_2 | 1_3 | 4_1 |
|---|---|---|---|---|
| Mountains, 9-15 | fea ec7 d97 a76 655 435 325 | ffc ce8 ab7 796 475 254 143 | fff ccf 8ab 666 532 421 410 | Far only, 9-11: 987 756 326 |
| Marsh, 9-11 | 98c 76d 55d | def bde 9cd | cde adb 8dc | 924 814 714 |

(32845-32884, 32060, 32005-32011, 32072-32084.) The near mountains of world 4 keep the colours of the far ones.

In world 4 the colours of the far mountains are written as soon as the interrupt of the line `h - 2` is taken (31986), before the wait. The
entries of `.BCK` of the lines `h - 1` and `h` come after them and win.

### How a layer changes

The copper list raises an interrupt 1 or 2 lines before the layer. The handler waits for the right border of the line before, then
writes the planes, the scroll and the palette (31767-32093). For a port only the result matters: the layer starts exactly at its
line. What a slow processor does in between is not established here.

## Parallax of the ride: 4595-5175

`fakeX` is replaced by a counter, +3 per frame: the speed of the view does not depend on the hero. `h = mapH x 16 - fakeY`.

`bergePos = min(128, (h - 224) x 100 / 120 - 112)`, divisions rounded towards 0 (4549-4558). `u = bergePos + 64`.

| Layer | Playfield, planes | First line | `x` |
|---|---|---|---|
| Nothing but the sky | 2 | 0 | |
| Treetops, 5 bands of 32, 24, 16, 12, 8 lines stacked upward from `u` | 2: 2 planes | `u` minus the heights | `fakeX` x 50, 33, 25, 20, 16 / 100, mod 64 |
| Plain band, colour 11 = 233 | 2 | `u` | |
| Wood | 2: 3 planes | `u + 64` | `fakeX / 2` mod 256 |
| Mount, upper part, 24 lines | Sprites | `h - 88 - s` | |
| Mount, lower part, `s` lines | Sprites | `h - 64 - s` | |
| Strip above the ground, 5_e only (31848) | 1: 3 planes | `h - 80` | `fakeX` mod 16 |
| Ground | 1: 3 planes | `h - 64` | `fakeX + fakeX / 6` mod 256 |
| Foreground, in front of the rest from its first line (32352) | 2: 3 planes | `(h - 64) x 120 / 100 - 45` | `fakeX + fakeX / 3` mod 256 |

From the line before the foreground and for 16 lines, `.BCK` is switched off: its register is replaced by an unused one (5110-5124).

Each layer of a playfield ends where the next one of the same playfield starts. `s` is the height of the lower part, 41 to 46, for the
14 pictures of the mount: picture `fakeX / 8` mod 14, tables 5179-5190. Colours: 32230 for the wood, 32361 for the foreground,
32264-32266 for the mount, 31884 for the strip. The colours of the treetops are in the program, but the instructions that set
them are commented out (32157-32158): `.BCK` gives them.


## Water: 28966-29602

Stages with the flag `WATER`. Each frame, with `sinus` a table of 512 words of amplitude 16,384:

1. 7_1 only: `waterLine -= waterClimbSpeed x 536 / 65536`. Speed 50 at each start (3437; the 10 of 29220 is never used),
   changed by objects of the map (17909).
2. `phase = (phase + 2) mod 512`.
3. `realWaterLine = waterLine + sinus[phase] / 256 / 2^waterHeight`, rounded down.
4. `surface = realWaterLine - screenY`, 0 if negative: everything is under water. Nothing is done from 216 on.

| Stage | `waterLine`, from the top of the map | `waterHeight` | Colour | Fade |
|---|---|---|---|---|
| Others | `mapH x 16 - 48` | 3: up to 8 pixels | 014 | `$7501` |
| World 3 | `mapH x 16 - 128` | 1: up to 32 pixels | 014 | `$7501` |
| World 4 | `mapH x 16 - 46` | 5: up to 2 pixels | d20 | `$3A66` |
| 7_2 | `mapH x 16` | 5 | 920 | `$3914` |

(6145-6173, 1494-1511.)

**Colours under the surface** (29639-29711). At the surface the copper leaves the list above for another one that goes to the bottom
(`$008A`, 29039 and 29112), so `.FOR`, `.BCK` and `.SKY` stop there. Colour 0 becomes the colour of the water. The 15 others and those of
the hero are the ones of the stage changed by the fade. Its three low digits are for red, green and blue: added, or subtracted if
the bit 14, 13 or 12 is set, and the result is kept between 0 and 15 (29847-29900). `$7501` gives -5, -0, -1. `$3A66` gives +10, -6,
-6. In world 4 the colours 9 to 11 also become the colour of the lava: the second playfield disappears (29656-29663).

**Surface** (29060-29209). Frames are shown in turn with and without the wave sprites, so the eye sees them half transparent. They are 16
lines high from the line `surface - 8`. Colours 1 to 3: 164 043 021, or fb0 f80 e40 in world 4 and 7_2 (4243-4248, 4466-4468). The 7 pictures change every 4 frames, every 8 in world 4. With two playfields, the second
one is also switched off on the frames with the wave, from the line `surface - 8`, the top of the waves (29060-29094).

**Wobble** (29224-29520), not in world 4. Under the surface, each group of 8 lines is shifted to the right by its own value, 0 to 6 pixels.
The hero is shifted too, but as one block, with the value of the group where his sprites start (29229-29295). The values are a queue of 24, the last one new at each frame, so the movement goes up:

1. `count += speed`. From 512 on: `count -= 512` and `speed` = 7 or 8, drawn from the beam position.
2. New value: `3 + sinus[count] / strength`.
3. `strength` goes by steps of 8 towards a target between 4,097 and 8,192. When reached, the next target is drawn from the beam
   position and a CIA clock.

The exact sequence is therefore random (A16).
