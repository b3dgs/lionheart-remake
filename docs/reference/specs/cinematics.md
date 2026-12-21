# Cinematics: intro and extro

Behaviour of the intro (three programs) and of the extro (three programs), picture by picture, for a port that follows the pace
measured on the original machine.

## Scope

Covered: how `sources/lion.s` loads and calls the programs (lion.s:703-996), every scene of the intro and of the extro, their
layers, positions, speeds, fades, texts, music waits, skipping, both endings, the credits.

Not covered: the options menu and game over screen ([menu.md](menu.md)); the music player ([audio.md](audio.md)); the picture
formats (see `formats/`). Pictures and texts are named by their entry in `original/programs/pictures.tsv` and `texts.tsv`.

The programs are not in `lion.s`. They are cited as program and offset (`x_1_int 0083C`), the offset of the listings of
`asm/programs/`. Measured data: `original/timelines/` (`intro.tsv`, `extro.tsv`, `intro_pictures.tsv`, `extro_pictures.tsv`), in
frames of 1/50 s counted from the first recorded frame, 0. In this document a frame number is always such a number.

## 1. Conventions and the rule of pace

**Pass** = one turn of a program loop, counted from 1 unless stated. Every program counts vertical blanks in its interrupt
(`x_1_int 02520`, `x_4_int 00D6C`, `x_1_ext 01768`, `x_2_ext 00466`, `x_3_ext 01650`); its wait routine returns when the counter
has changed (`x_1_int 02562`). A pass that needs more time than it asks for makes the scene longer: the A500 of the recording
was late in six scenes (A19 in OPEN_QUESTIONS.md).

| Name | Meaning |
|---|---|
| Programmed | What the program waits for. Exact when the work fits in the frames |
| Measured | Frames counted on the owner's A500, `original/timelines/` |

**Rule of pace (O9, owner)**: the remake follows the measured pace in every scene, in both display modes, the credits included
(owner, 2026-12-21, G24d: 4 frames per line; D2 is lifted). Applying the rule:

1. A scene without a table in section 8 is played with the measured frames given in its own section.
2. For a scene with a table in section 8, the logic advances one pass at a time and the picture of the pass stays for the frames
   of the table.
3. A wait on the music (section 7) holds the scene until the measured frame, or until the remake's own music reaches the same
   point. The port chooses one way for all of them.

### 1.1 Fades

Each of the three 4-bit components of a colour moves by 1 toward its target, independently; a component equal to its target does
not move (`x_1_int 016EC`, `0175E`, `017A6`; `x_3_ext 00C7C`). One such move of a whole palette is a **step**. Two kinds of
fades exist:

| Kind | Rule | Where |
|---|---|---|
| To a target | First step at once, then 3 waits before each further step. Ends with the step that reaches the target | `x_1_int 00D90`, `x_4_int 0058A`, `x_5_int 002F6`, `x_3_ext 009EE` |
| Fixed count | A fixed number of turns, each "n waits, then a step". The last turns change nothing when the palette needs fewer steps | Named in the scenes |

A fade to a target that needs k steps (k = the largest distance of a component) lasts 3 x (k - 1) frames from its first step to
its last. When two fades follow each other without a wait, the last step of the first one is replaced at once by the first step
of the second one. Steps needed, computed from the palettes of the programs:

| Fade | Steps | Fade | Steps |
|---|---|---|---|
| Intro 1: black to landscape | 14 | Extro 3: story to black | 15 |
| black to corridor, and back | 15 | black to hall, dark hall to black | 15 |
| black to equipment, and back | 12 | black to stone | 15 |
| black to roar, and back | 11 | stone to magic | 15 (the picture shows 11) |
| roar to lightning | 14 | magic to flash | 3 |
| Intro 2: black to palette, and back | 13 | flash to alive | 15 (the picture shows 11) |
| Intro 3: black to palette, and back | 13 | alive to black | 15 |
| Extro 2: black to palettes / line colours | 14 / 12 | black to reunion, and back | 14 |

### 1.2 Random numbers

`product = seed x $D117` (unsigned, 32 bits); new seed = low word of the product; result = (product >> 8) and $7FFF (`x_1_int
0265E`, `x_1_ext 01832`). `x_1_ext` starts with the constant seed 17 (`x_1_ext 00018`, `0184C`), so its explosions are the same
at each run. `x_1_int` takes its seed from the beam position (`0002A-0003A`) and calls the generator once (`0024C`), for a
letter of one credit (4.1). `x_3_ext` writes a seed and never uses it (`0007C`).

## 2. How the game calls the programs

### 2.1 Intro (lion.s:703-854)

1. At start the game plays the intro (lion.s:335-337). If the game was not loaded from disk, the options menu follows at once.
   If it was, the intro repeats as long as its result (register d7, word) is 0; any other value leads to the menu
   (lion.s:338-341). The option "Introduction" of the menu plays it once (lion.s:1185-1188).
2. If `logoValid` is set, the logo picture is faded in before the loading (lion.s:710-712).
3. `x_1.INT` to `x_6.INT` are loaded; `x_6.INT` is the music (lion.s:718-754). `timer_counter` is cleared and part 1 starts with
   two limits, **3325** and **4120** ticks (lion.s:779-782).
4. Part 1 returns d7 = -1 after the fire button, 0 at its end. Not 0 stops the intro (lion.s:784-785).
5. Part 2 starts when `timer_counter` >= 4650 (signed words, lion.s:804-805) and returns d7 the same way (lion.s:812-813).
6. Part 3 starts when `timer_counter` >= 5650 (lion.s:830-831).
7. End: sound stopped, interrupts and timer of the game restored (lion.s:838-850). These routines do not change d7 (`SA_Stop`:
   `asm/recovered/saplayer_lionheart.s`, 19B7C and 19B3E; `InitTimer`: lion.s:6076), so the value of part 3 reaches lion.s:340.

`timer_counter` is a word counted by the timer interrupt (lion.s:32455), slightly slower than 1/50 s. In the recording, tick
3325 is near frame 3526 and tick 5650 near frame 5873 (about 1.01 frame per tick). The music starts at frame 168, when part 1
calls its initialisation (`x_1_int 00288-0028E`).

### 2.2 Extro (lion.s:864-996)

1. Entered from the options menu when `loadExtro` is set (lion.s:1019-1025), not by a choice of the player. The flag is set when
   the counter `happy` of the hero ends and `loadAfterHappy` is negative (lion.s:26096-26097); the main loop then leaves
   (lion.s:479).
2. `x_1.EXT` to `x_4.EXT` are loaded; `x_4.EXT` is the music. The cache of a fast CPU is off during the extro (lion.s:910-915,
   974-978).
3. Song 0 starts (lion.s:919), then `timer_counter` is cleared (923) and part 1 starts.
4. Part 2 starts when `timer_counter` >= 1150 (lion.s:940-941), part 3 when >= 2050 (lion.s:961-962).
5. Part 3 receives the flag `amulett` (byte extended to a word, lion.s:966-967; not 0 = with the amulet), the address of the
   music position, and the routines that start song 1 and song 2 (lion.s:968-970). The flag is set when the hero takes the
   amulet (lion.s:8327) and cleared when a new game starts (lion.s:1209).
6. At the end the sound is stopped, interrupts and timer are restored (lion.s:981-992), then the menu is shown.

## 3. Common display facts

- Two screens: the hidden one is drawn, then they are swapped, once per pass (`x_1_int 00432-00458`).
- All scenes show 320 pixels in width.

| Program | Lines shown | First raster line | Planes | Note |
|---|---|---|---|---|
| Intro 1 | 144 | $4C | 5 (scroll, equipment, roar), 4 (gate, corridor, hero) | The scroll buffer is 336 wide |
| Intro 2 | 208 | $38 | 5 | Buffer 400 wide, scrolled view |
| Intro 3 | 256 | $28 | 5 | |
| Extro 1 | 200 | $38 | 4 | One background colour per line |
| Extro 2 | 234 | $30 | 3 + 3 | Dual playfield and a sprite |
| Extro 3 | 256 | $28 | 5 | |

(`x_1_int 02592`, `0261A`; `x_4_int 00DB6`; `x_5_int 00E1C`; `x_1_ext 017AA`; `x_2_ext 00488`; `x_3_ext 01692`.) "Masked"
pictures have a mask plane.

## 4. Intro part 1 (x_1_int)

### 4.1 Landscape, texts, title, scroll (frames 0-2472)

**Setup (0-170).** Black. Five text pages of 69 lines are drawn into a text buffer (`0025E-00284`), the music starts (`0028E`).
In the page GAMEDESIGN the last letter of "Erik" is a "c" when the random number and 3 is 0, else a "k" (`00244-00256`).

**Fade in (171-222).** 16 turns of 4 waits + 1 step toward `landscapePalette` and `gatePalette` (`00290-002D8`). The landscape
needs 14 steps: 13 pictures of 4 frames, then the final colours from 223.

**Pass numbers.** In this section only, passes t are counted from **0**. The result of pass t is visible at frame **234 + t**.
This agrees with every measured change: 285, 438, 520, 568 and 672.

**Layers.** Planes 1-4 show the landscape and the foreground objects; plane 5 selects colours 16-31.

| Layer | Source | Movement |
|---|---|---|
| Landscape | `landscape` 960 x 144 | 1 pixel every 2 frames, first at t = 438 (`003DA-00406`: on odd values of the frame counter) |
| Foreground | 10 objects | 1 pixel per frame from t = 439 |
| Text, title | Plane 5; the title picture also in planes 1-4 | Fixed on the screen |

Colours 16-31 are those of the script (below) above raster line $9E, and `gatePalette` from that line down (`02492`,
`024E0-024F8`, `02520-02552`). Foreground objects and title picture set plane 5, so they use the same colours. When these
colours are equal to those of the landscape, a text in plane 5 is invisible: this is how the texts disappear.

**Landscape.** Each 16 pixels a new column of 16 pixels enters at the right of the buffer (`003FC-00402`, `012D2`). After 39
columns the picture is finished and the next columns are black (`003C6-003D2`, `01354`).

**Foreground objects** (`foregroundPlaces 04476`, `foregroundPictures 044A0`, drawn in this order, bottom on line 143):

| # | Picture | World x | # | Picture | World x |
|---|---|---|---|---|---|
| 1 | foreground_2 | 20 | 6 | foreground_2 | 850 |
| 2 | foreground_1 | 400 | 7 | foreground_0 | 1000 |
| 3 | foreground_2 | 610 | 8 | foreground_2 | 1100 |
| 4 | foreground_1 | 730 | 9 | foreground_4 (wall) | 1508 |
| 5 | foreground_3 | 790 | 10 | foreground_5 (gate) | 1848 |

Screen x = world x - c, with c = 0 up to t = 438, then t - 438 (`00E2E-00E42`, `00E7C-00E84`).

- Objects 1-9 are masked; their mask is also written into plane 5.
- Object 9 (wall, 144 x 144): once its right edge is inside the buffer, a strip 32 pixels wide and 144 lines high is cleared in
  all planes at that edge, rounded down to 16 pixels, before the wall is drawn (`00E54-00E6C`, `0126A`; 16 wide at the border).
  So everything the wall uncovers on its right is **black**, and no landscape is left when the wall leaves. The recording shows
  it (frames 2100-2400).
- Object 10 (gate, 224 x 144) has its own routine: opaque copy of 4 planes, plane 5 filled with 1 (`00E46-00E4C`, `0136E`).

**Script (`script 04520`)**, one test per pass (`runScript 00E8C`):

| Word | Following | Effect |
|---|---|---|
| 0 | address | New target for the script colours; their fade gets 17 steps again |
| 1 | word | New draw word (below) |
| 2 | none | Scroll starts |
| negative | word n | The next group is read n + 1 passes later |

The draw word stays in force and is executed **at every pass** (`00ED4-01002`):

| Draw word | Effect |
|---|---|
| 0 | Nothing is drawn or cleared |
| 1 | Clears plane 5 over 256 x 72 pixels from line 8 |
| 2 to 6 | Copies text page (word - 2), 240 x 69, to plane 5 from line 8 |
| -2 | Writes the shape of `title` to plane 5 |
| -3 | The same, then draws the picture `title` masked, its mask in plane 5 |
| -1 | Draws the picture `title` in the same way, without the first blit |

Title: x = 63, y = 15, 192 x 64. The blit of the picture is 65 lines high (`00FFA`), but the mask of the extra line is empty:
nothing more is visible. Text: large font, x = 48 + indent of the line (the number in brackets in `texts.tsv`), lines every 23
rows from row 8, a space is 10 pixels wide. The landscape under objects and title is restored at each pass and plane 5 is
cleared there (`00316-003A0`).

**Fade of the script colours** (`01006-01030`): one step every 3 passes, 17 steps after a command, then it stops. A command does
not change the phase of the 3 passes.

| t | Commands | What is seen, first frame |
|---|---|---|
| 51 | page 0 THALION PRESENTS; white | text fades in, 285 |
| 202 | landscape colours | text fades out, 438 |
| 251 | clear | |
| 284 | title shape; white | shape fades in to white, 520 |
| 333 | shape and picture; title colours | title fades from white to its colours, 568 |
| 336 | picture only | |
| 437 | scroll | 672 |
| 538 | black | title fades to black, 774 |
| 575 | title shape; landscape colours | the black shape (809) fades into the landscape |
| 624 | clear | |
| 677 | page 1 PROGRAMMING; white | 913 |
| 828 | landscape colours | 1064 |
| 927 | page 2 GRAPHICS; white | 1163 |
| 1078 | landscape colours | 1314 |
| 1177 | page 3 GAMEDESIGN; white | 1413 |
| 1328 | landscape colours | 1564 |
| 1427 | page 4 MUSIC & SFX; white | 1663 |
| 1578 | landscape colours | 1814 |
| 1627 | clear | |
| 1630 | draw word 0; gate colours | 1866, on objects only |
| 1679 | wait 5000: never ends | |

The first group (t = 0) only waits. Targets: white `04456`, landscape `042D6`, title `04436`, black `04296`, gate `042F6`. The
frames of the four credit texts and of the end of the title are computed; the recorded frames around them agree (looked at by
eye, 1314 not looked at). From t = 1630 the colours above line $9E become those of the gate, so that the wall and the gate, 144
lines high, have the same colours everywhere; with draw word 0 nothing erases their part of plane 5.

**End.** The loop ends when the x of the gate is 48 or less (`00468-00470`): c = 1800, t = 2238, the **1801st** pass from t =
438. Its picture is visible from 2472: it is the closed gate of 4.2. Frames 672-2471 show one new picture each (1800).

### 4.2 Gate (frames 2472-2594)

320 x 144, `gatePalette`. The gate stands at x = 48-271, then it is redrawn at the same place from `gate` (112 x 144, 6
pictures, left half; the right half is its mirror) (`004A2-00616`, `mirrorGate 011A4`, `drawGate 01226`).

| Step | Waits programmed | Measured |
|---|---|---|
| Gate closed | 1 + 50 + 5 | 2472-2532, 61 frames |
| Pictures 0 to 4 | 5 before the next picture | 2533-2562, 5 x 6 |
| Picture 5 held | 1 + 25 | 2563-2594, 32 |

The button is tested at each wait (`0058E`, `005FC`, `006D0`).

### 4.3 Camera enters the gate (frames 2595-2711)

At each pass the screen is cleared and four pieces of gate picture 5 are drawn scaled (`zoomGate 006E8-00814`). The height h
starts at 144 and grows by 6 per pass; **31 passes**, h = 144 to 324. Divisions are unsigned and truncate. Pieces
(`00628-006AC`): A = left jamb, the 48 x 144 pixels from x = 0; B = lintel, the 64 x 12 pixels from x = 48; C and D = their
mirrors. Drawn in the order A, C, B, D, opaque.

| Piece | x of left edge | y | Width | Height |
|---|---|---|---|---|
| A | 160 - h x 112 / 144 | 72 - h / 2 | h x 48 / 144 | h |
| C | 160 + h x 64 / 144 | as A | as A | h |
| B | 159 - w | as A | w = h x 64 / 144 | h x 12 / 144 |
| D | 160 | as A | w | h x 12 / 144 |

Column 159 is never covered by the lintel: it stays black.

**Scaling** (`zoomPicture 017D6`, used here and in 4.4; 9.1 has the same
routine, `x_1_ext 009DC`): nearest pixel. Line
j of a picture of h lines drawn H high comes from line j x h / H. Column i, counted **from the right** edge, of a picture of w
columns drawn W wide comes from column w - 1 - (i x w / W). Both truncate. The part outside 320 x 144 is cut.

Passes 1-27 are visible; pass 28 leaves 4 pixels, passes 29-31 nothing: black. Durations in 8.2. Then one wait, and the colours
are set to black (`00818-00834`).

### 4.4 Corridor (frames 2712-3526)

Each pass (`corridorLoop 0083C-008EE`): one wait, colours written, screen cleared, objects drawn, camera + 32, colour step,
swap, button test. The camera is 640 at pass 1 and the loop ends when it reaches 6720: **190 passes**; pass p is drawn with
camera 640 + 32 (p - 1).

Pictures (`corridorPictures 010EE`):

| # | Picture | Size | World height | Colour 0 |
|---|---|---|---|---|
| 0 | corridor_0 | 48 x 116 | 348 | opaque |
| 1 | corridor_1 | 32 x 95 | 190 | opaque |
| 2 | corridor_2 | 80 x 31 | 62 | transparent |
| 3 | corridor_0 | 48 x 116 | 348 | transparent |
| 4 | corridor_4 | 80 x 62 | 248 | opaque |
| 5 | corridor_5 | 64 x 39 | 156 | opaque |
| 6 | corridor_6 | 128 x 66 | 198 | opaque |

Picture 3 is picture 0 with transparency; nothing is mirrored. Objects, drawn in this order (`corridorObjects 01142`):

| # | Picture | x | y | z | # | Picture | x | y | z |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 4 | -100 | 50 | 7500 | 7 | 3 | -304 | -180 | 6500 |
| 2 | 5 | 500 | -180 | 7500 | 8 | 0 | 304 | -180 | 6000 |
| 3 | 5 | -600 | -180 | 7500 | 9 | 3 | -304 | -180 | 5500 |
| 4 | 6 | -140 | -180 | 7200 | 10 | 0 | 304 | -180 | 5000 |
| 5 | 2 | 150 | -180 | 7000 | 11 | 0 | -304 | -180 | 4500 |
| 6 | 1 | 160 | -120 | 7000 | 12 | 0 | 304 | -180 | 4000 |

An object is skipped if z - camera < 0. Let d = z - camera + 256; signed divisions truncate toward 0 (`0108E-010E8`):

- centre x = 160 + (x x 256) / d; height H = (world height x 256) / d; top y = 72 - (y x 256) / d - H;
- width W = H x picture width / picture height; left x = centre - W / 2.

Colours: black at first, one `fadeUp` step toward `corridorPalette` (16 colours) at passes **3, 4, 7, 8, 11, 12, 15, 16, 19, 20,
23, 24, 27, 28 and 31** (15 steps, `00886-008AC`: a counter starts at 30, decrements at each pass, and the step is done when its
bit 1 is set). The step of a pass is seen with the picture of the same pass. Passes 1 and 2 are therefore black.

The last picture is held until `timer_counter` >= 3325, button tested (`008F2-0090C`): 3426-3526, 101 frames, which absorb the
delay.

### 4.5 Hero enters, seen from the back (frames 3527-3749)

`backLoop 0094C`. Picture `back` (112 x 129, masked) over the held corridor. Positions and speeds are in 1/16 pixel.

| Value | Initial | After each pass |
|---|---|---|
| x | 3840 (240 px) | x - vx |
| y | 2320 (145 px) | y - vy |
| vx | 16 | if the new y <= 480: vx - (vx >> 3) |
| vy | 32 | if the new y <= 480: vy - (vy >> 3) |

(`0092C-00944`, `0099C-009D4`.) Order: wait, draw at (x >> 4, y >> 4), swap, move, slow down, button test, loop while y >= 240
(`009E6`). **74 passes**. Positions: (240,145), (239,143), (238,141), ... down to pass 59 (182,29), then 60 (181,27), 61
(180,25), 62 (179,24), 63 (178,23), 64 (178,21), 65 and 66 (177,20), 67 (176,19), 68 (176,18), 69 and 70 (175,17), 71 (175,16),
72 (174,16), 73 (174,15), 74 (173,15).

The scene is **on time**: pass p is visible at frame 3525 + p. Pass 1 is below the screen; pass 2 shows one line at 3527; pass
74 is visible from 3599. Then 150 waits with the button tested (`009F2-00A06`): 3599-3749, 151 frames.

### 4.6 Equipment (frames 3750-4226)

1. Fade out: 15 turns of 2 waits + 1 step, 16 colours (`00A0A-00A34`): 3750-3781.
2. `dressing` (320 x 144, 5 planes) fades in: 15 turns of 2 waits + 1 step, 32 colours (`00ABA-00AFA`). 12 steps are needed:
   3782-3803, final colours from 3804. Then 100 waits (`00AFE-00B12`). Held 3804-3910, 107 frames.
3. Nine close-ups (`equipment`, 144 x 94, opaque) are drawn over it. Each stays n + 1 passes of 1 frame (`equipmentLoop 00B26`,
   `equipmentScript 044D0`, `drawEquipment 0103E`):

| # | x | y | Picture | n | Measured |
|---|---|---|---|---|---|
| 1 | 16 | 10 | 0 | 30 | 3911-3941, 31 |
| 2 | 16 | 10 | 1 | 5 | 3942-3947, 6 |
| 3 | 16 | 10 | 2 | 50 | 3948-3998, 51 |
| 4 | 64 | 20 | 3 | 30 | 3999-4029, 31 |
| 5 | 64 | 20 | 4 | 5 | 4030-4035, 6 |
| 6 | 64 | 20 | 5 | 50 | 4036-4086, 51 |
| 7 | 112 | 30 | 6 | 30 | 4087-4117, 31 |
| 8 | 112 | 30 | 7 | 5 | 4118-4123, 6 |
| 9 | 112 | 30 | 8 | 100 | 4124-4226, 103 (101 + the first 2 waits of the fade) |

### 4.7 Roar and lightning (frames 4227-4535)

`00B68-00D00`. No button test.

| Step | Programmed | Measured |
|---|---|---|
| Fade to black, 32 colours | 15 turns of 2 waits + 1 step, 12 needed | 4227-4248, black 4249-4256 |
| `roar` (320 x 144, second picture of `x_2.INT`) copied. 15 palettes computed and stored: palette i is `043F6` + `lightningColors 04416` after i steps toward `roarPalette` (6 steps reach it) (`00BA6-00C0A`) | no wait | in the black |
| Fade to `roarPalette` (`00C10-00C16`) | 11 steps | 4257-4286, held from 4287 |
| Wait for `timer_counter` >= 4120 (`00C1A-00C28`) | | near 4326 |
| Light rises: the 15 stored palettes, last to first, 3 waits before each (`00C2C-00C6C`). The first ten change nothing | 45 | first change 4359, last 4371 |
| Fade to `lightningPalettes` (`00C70-00C76`), first step at once | 14 steps | to 4410 |
| Four flashes: 2 waits, colours 1-31 white, 2 waits, lightning colours (`00C7A-00CD0`) | 16 | white at 4412, 4416, 4420, 4424; lightning at 4414, 4418, 4422, 4426 |
| Nine steps toward `043F6` + `lightningColors`, 3 waits before each (`00DD6`) | 27 | 4429-4453 |
| Fade to `roarPalette`, first step at once (`00CE4`) | 6 steps | 4453-4467 |
| Hold (`00CE8-00CF0`) | 38 | 4468-4505 |
| Fade to black (`00CF4-00CFA`) | 11 steps | 4506-4535, black from 4536 |

Part 1 returns d7 = 0.

### 4.8 Abort (fire button)

The button is tested once per pass or wait in: the scroll loop (from its first pass, so also during the first texts), the gate,
the camera entry, the corridor and its held picture, the hero walk and the 150 waits after it, the 100 waits of the equipment
picture and the close-ups (`0045C`, `0058E`, `005FC`, `006D0`, `00800`, `008DA`, `008FE`, `009DA`, `009FA`, `00B06`, `00B2A`).
Not during the setup, the fixed fades and the roar.

`abort 00D04`: 15 turns of 2 waits + 1 step to black, then d7 = -1 and one wait. Colours faded: 48 in the scroll (with the
copper list), 16 from the gate to the hero, 32 in the equipment scene (`$4680C`, set at `002EC`, `00508`, `00A60`). The music
stops only when the game stops it (lion.s:840).

## 5. Intro part 2 (x_4_int): castle, dragon, take-off

Waits for tick 4650, near frame 4862; the program itself starts about 25 frames later (inferred: the unpacking is not finished).
Black 4536-4896.

**Fade in**: 13 steps (`0019C-001A2`): 4897-4932, final colours from 4933. Then 50 waits (`001A6-001AE`).

**Walk loop** (`walkLoop 001B2-003AE`), one frame per pass: pass p is visible at frame **4984 + p**. The world is 400 x 208
(`background`); the view shows 320 pixels. Positions below are in the world. Drawing order: background, dragon wing at (180,
43), 64 x 94, dragon head at (244, 43), 48 x 94, hero at (heroX >> 4, 81), 32 x 57 masked, doorway at (25, 78), 48 x 62 masked.

| State | Passes | Hero |
|---|---|---|
| 0 walks | 1-165 | heroX starts at 416 (26 px), + 20 (1.25 px) per pass until >= 3712 (232 px). Pictures 0-9 in a loop (`walkFrames 0061C`) |
| 1 waits | 166-216 | Pictures 10,11,12,13,12,13,12,13,12,13,12,11,10 once, then 10 (`L00636`) |
| 2 dragon turns its head | 217-247 | Hero keeps its picture |
| 3 climbs | 248-347 | heroX - 48 (3 px), pictures 14-23 (`L0065E`), then 23 stays |

(`0022C-002F0`.) The hero is hidden by the doorway during passes 1-8, so the first visible movement is at 4993. Picture counter
(`002F8-00320`): starts at 3, decrements at each pass; when negative the next picture of the list is read and the period is
added: 4, 8 or 6 in states 0, 1, 3. A change of state sets picture 10 or 14 at once but not the counter. The counter does not
run in state 2.

**Dragon** (`00326-00358`, own counter, also from 3): pairs (wing, head), each 5 passes. `dragonFrames 00680`: (0,0) until pass
45, then from pass 46 (1,1), (2,2), ..., (7,7), (7,8), (7,9), ..., (7,17), (7,16), (7,15), (7,16), (7,17), (7,16), (7,15), and
this last pair stays. At the end of state 1 the list becomes `L006E6`: from pass 221 (7,14), (7,13), (7,12), (7,11), (6,10),
(5,9), (4,8), (3,7), (2,6), (1,5), (0,4), (0,3), (0,2), (0,1), (0,0), which stays.

**View** (`0035E-00398`): still for 50 passes, then 1 pixel to the right per pass for 80 passes; it stays at x = 80.

A simulation of these rules gives every picture change of the recording from 5140 to the take-off. Pass 348 goes to the take-off
without showing a picture.

**Take-off** (`startFlight 003B2`). The CPU copies the picture sets of the ride (`ride_0`, 10 pictures, and `ride_1`, 9
pictures, 144 x 140) and the screens. No wait is programmed; the last walk picture stays 9 frames longer than its pass, and the
ride is first seen at **5341**.

`flightLoop 0046C-0051E`, one frame per pass; from pass 6 on, pass i is visible at **5344 + i**. rideX starts at 2784 (174 px),
rideY at 160 (10 px), in 1/16 pixel of the world; speeds 0.

1. Draw picture `wingFrame` (0 at first; 0-9 in `ride_0`, 10 and more in `ride_1`) at (rideX >> 4, rideY >> 4), arithmetic shifts.
2. rideX + speedX, rideY + speedY.
3. At passes 5, 10, 15, ... read the next row of `flightFrames 00724`: wingFrame, speedX + ax, speedY + ay. A negative frame
   ends the loop.
4. Swap, button test.

| Row | frame | ax | ay | speed after (x, y) |
|---|---|---|---|---|
| 0-4 | 1, 2, 3, 4, 5 | 0 | 0 | (0, 0) |
| 5 | 6 | 6 | -2 | (6, -2) |
| 6 | 7 | 4 | -1 | (10, -3) |
| 7 | 8 | 2 | 0 | (12, -3) |
| 8 | 9 | 2 | 0 | (14, -3) |
| 9-12 | 10, 11, 12, 13 | 0 | 0 | (14, -3) |
| 13 | 14 | 3 | -4 | (17, -7) |
| 14 | 15 | 4 | -6 | (21, -13) |
| 15 | 16 | 3 | -4 | (24, -17) |
| 16 | 17 | 2 | -1 | (26, -18) |
| 17 | 18 | 1 | 0 | (27, -18) |
| 18 | 17 | 0 | 4 | (27, -14) |
| 19 | 16 | 0 | 6 | (27, -8) |
| 20 | 16 | 0 | 5 | (27, -3) |
| 21 | 16 | 0 | 4 | (27, 1) |
| 22 | 16 | 0 | 3 | (27, 4) |
| 23 | 16 | 0 | 2 | (27, 6) |
| 24 | 16 | 0 | 1 | (27, 7) |
| 25-39 | 16 | 0 | 0 | (27, 7) |

A row read at pass 5k is first drawn at pass 5k + 1: row 0 at frame 5350. The end mark is read at pass 205, which is not shown.
The dragon has left the view by frame 5531. The empty castle stays until 5648 (101 waits without button test, `00522-0052A`).
Fade to black, 13 steps (`00534-0053A`): 5649-5684, black from 5685. d7 = 0.

**Fire button**: tested at each pass of the walk and of the flight (`003A2`, `00512`). It leads to the same fade, and d7 = -1.

## 6. Intro part 3 (x_5_int): four pictures with text

320 x 256, black background. Waits for tick 5650 (near frame 5873). The first page is drawn, then it fades in, 13 steps
(`00120-00126`): 5885-5920, final colours from 5921.

| Page | Picture `story` (128 x 96) | x, y | Text, y | Waits | Measured |
|---|---|---|---|---|---|
| 1 | 0 | 0, 0 | 1, 100 | 751 | 5921-6678, 758 |
| 2 | 1 | 48, 20 | 2, 120 | 1251 | 6679-7938, 1260 |
| 3 | 2 | 96, 40 | 3, 140 | 1251 | 7939-9197, 1259 |
| 4 | 3 | 144, 60 | 4, 160 | 1001 | 9198-10199, 1002 |

(`000F8-001CA`, `drawPicture 003B0`.) The extra frames are the time to draw the next page, hidden, while the old one is shown.
The pages change at once, without fade.

- The pictures **accumulate**: the screen is saved after each picture and before its text (`0026A`), and put back before the
  next picture (`002B0`). Only the text disappears.
- Text: small font, x = 0, lines every 12 rows, space 6 pixels, always colour 1 exactly (`drawText 004F0`).
- `showScreen 0033C` swaps, waits one frame and copies the shown screen to the hidden one.

End: fade to black, 13 steps, 10200-10235; d7 = 0 (`001CE-001FA`). The fire button is tested at each wait of a page (`waitOrFire
00226`), not during the first fade. It leads to the same fade and a d7 that is not 0.

## 7. Music synchronisation

| Point | Wait | Measured frame |
|---|---|---|
| Intro: end of the corridor | `timer_counter` >= 3325 | hero scene starts at 3527 |
| Intro: light of the roar | >= 4120 | near 4326; first visible change 4359 |
| Intro: part 2 | >= 4650 | near 4862; first picture 4897 |
| Intro: part 3 | >= 5650 | near 5873; first picture 5885 |
| Extro: part 2 | >= 1150 | near 1158; first picture 1193 |
| Extro: part 3 | >= 2050 | near 2065; first picture 2077 |
| Extro: end of the hall text | position of song 0 >= 50 (`x_3_ext 001EC`) | 5150 |
| Extro, with the amulet: credits | position of song 1 >= 73 (`x_3_ext 0045C`) | 8743 |

Played from its data, song 0 reaches position 50 at tick 5105 and song 1 reaches position 73 at tick 3553 after its start.
Nothing else follows the music. Of these waits, only the one for 3325 tests the button.

## 8. Late scenes: measured duration of each picture

The sums below were checked against the two `_pictures.tsv` files. For 8.2 and 8.3 the pictures of all passes were computed from
the rules of section 4 and compared with the recorded ones: every picture has its own pass and **no pass is dropped**. There are
fewer pictures than passes only because some passes are black or identical to the previous one.

### 8.1 Gate (4.2)

61 closed, 6 for each of pictures 0-4, 32 for picture 5: 123 frames, 2472-2594.

### 8.2 Camera enters the gate (4.3)

| Passes | Frames each | Passes | Frames each |
|---|---|---|---|
| 1-11 | 5 | 23 | 2 |
| 12-16 | 4 | 24 | 3 |
| 17-22 | 3 | 25-27 | 2 |

Sum 104 frames, 2595-2698. Then 13 black frames, 2699-2711: passes 28-31 and passes 1-2 of the corridor; their split cannot be
seen.

### 8.3 Corridor (4.4)

| Passes | Frames each | Passes | Frames each | Passes | Frames each |
|---|---|---|---|---|---|
| 3 | 2 | 89-100 | 5 | 152-156 | 5 |
| 4 and 5 | 4 together | 101-104 | 4 | 157 | 6 |
| 6-30 | 2 | 105-115 | 5 | 158-163 | 5 |
| 31 and 32 | 4 together | 116-119 | 4 | 164 | 4 |
| 33-57 | 2 | 120-132 | 5 | 165-171 | 5 |
| 58-79 | 3 | 133 | 4 | 172-174 | 6 |
| 80-88 | 4 | 134-147 | 5 | 175-184 | 5 |
| | | 148-151 | 4 | 185-187 | 6 |
| | | | | 188-189 | 7 |

Sum 714 frames, 2712-3425, 185 pictures. Passes 5 and 32 are identical to the pass before. Pass 190 is the held picture,
3426-3526.

### 8.4 Dragon of the extro (9.1)

Passes 1-119: 4 frames each, 58-533. Passes 120-166, in order, 219 frames, 534-752:

`5 3 4 4 5 4 4 3 5 4 4 4 4 4 4 4 5 4 4 3 5 5 4 5 6 5 4 5 5 6 5 4 6 7 6 6 7 6 5 5 5 5 4 3 4 4 6`

### 8.5 Fortress explodes and falls (9.2)

| Passes | Frames | Measured |
|---|---|---|
| 1-15 | 3 each | 753-797 |
| 16 | 4 | 798-801 |
| 17-30 | 3 each | 802-843 |
| 31-36 | 2 each | 844-855 |
| 37-169 | 1 each | 856-988 |

Within 1-11 and 34-36 some passes show the same picture as the one before; their frames are divided evenly here. Pass 170 is not
shown; the last picture stays until 990.

### 8.6 Magic on Ilene (11.3)

Pictures 0-38: 5 frames each; picture 39: 4. Sum 199, 7227-7425. Programmed 4 each.

### 8.7 Credits

Measured 4 frames per line; the remake uses 4 since G24d (owner, 2026-12-21; 11.4).

## 9. Extro part 1 (x_1_ext): the fortress falls

320 x 200, 4 planes. `background` is the sky; its colour 0 is a colour per line (`skyColors 034B6`, 200 lines, two words per
line of which the first is used; `buildSkyCopper 01698`).

| Frames | Scene | Programmed |
|---|---|---|
| 0-9 | Black | |
| 10-57 | Fade in: 15 turns of 3 waits + 1 step, 200 line colours and 16 colours (`00130-00184`). On the A500 each step tears: the CPU writes the line colours during the display | 45 |
| 58-752 | The dragon comes near and leaves at the right | 9.1, 8.4 |
| 753-990 | The fortress explodes and falls. The picture does not change after 938 | 9.2, 8.5 |
| 991-1029 | Fade out: the same 15 turns toward black (`0044A-00492`) | 45 |
| 1030-1192 | Black | |

### 9.1 Approach (`approachLoop 001CE`)

Start (`00188-001C4`): dragonFrame 0, distance 8000, speed 1120, explosion counter 0, explosion period 1. A pass starts at least
4 frames after the previous one (`001D2-001E2`), then:

1. Copy the background; draw `fortress` picture 0 (64 x 112, masked) at (80, 0).
2. Explosion counter - 1; if negative: counter = (random and 3) + 5, and one new explosion (9.3). So one at pass 1, then one
   every 6 to 9 passes.
3. Draw the explosions.
4. Scale s = 98304 / (distance + 256). Draw `flight_NN` (NN = dragonFrame, w x h in `pictures.tsv`) scaled to W = (w x s >> 7) +
   1, H = (h x s >> 7) + 1, with transparency, at (100 + dx x W / w, 50 + dy x H / h), truncating (`0022C-002B4`). (dx, dy) for
   NN = 0-11 (`dragonOffsets 00692`): (0,0), (0,17), (0,18), (0,17), (0,16), (0,15), (17,14), (33,15), (17,16), (0,17), (0,18),
   (0,19).
5. distance - (speed >> 4). If distance < -150, go to 9.2 without showing this pass. Else speed - 4, dragonFrame + 1 modulo 12,
   swap (`002B8-00314`).

Checks: distance (scale) at pass 1: 8000 (11); 2: 7930 (12); 60: 4320 (21); 120: 1470 (56); 160: 70 (301); 166: -106 (655); 167:
-134 (805), computed and not shown.

### 9.2 Fall (`fallStart 0031C`, `fallLoop 00352`)

Start: period 2, counter 20, fortress picture 0, fortressY = fortressSpeed = 0. fortressY is in 1/16 pixel. Pass n:

1. Wait: at least 3 frames after the previous pass while the fall has not started, then 1 frame.
2. Restore the background over x = 64-159; draw the fortress at (80, fortressY >> 4).
3. counter - 1 (it is now 20 - n). At pass 20 the fortress picture becomes the ruin (picture 1), drawn from pass 21. New
   explosions (`003A6-003DC`): none at passes 1-11; three at passes 12-20, and a fourth if (random and 3) = 0; from pass 21 only
   the one that depends on (random and 3) = 0.
4. Draw the explosions (9.3).
5. From pass 31 (`003E4-0040A`): period 4, fall started, fortressSpeed + 1, then fortressY + fortressSpeed. After k such passes
   the fortress has moved by k (k + 1) / 32 pixels.
6. Pass 170 goes to the fade out without swap (`00410-00418`).

### 9.3 Explosions

96 slots (`$208F4`). `addExplosion 005B8` takes the first free one and draws two random numbers r1, then r2:

- y = (r1 mod 88) x 32 + 2 x fortressY, in 1/32 pixel; x = 76 + (r2 mod 48), in pixels;
- bit 13 of r2 = 0: `smoke` (16 x 16), pictures 1-9; = 1: `explosion` (32 x 32), pictures 2, 1, 2, 3, ..., 11 (`0062E`, `00642`).

At each pass, for each used slot in order (`drawExplosions 0053E`): y + fortressSpeed; if the list is at its end the slot is
freed; else draw at (x, y >> 5). The first picture lasts 1 pass, the others `period` passes (the period in force when the
picture starts). As y is in 1/32 pixel, explosions fall at half the speed of the fortress. With seed 17 the program adds 23
explosions in the approach and 66 in the fall, at most 30 at the same time during the fall; the red background of a full table
(`005CE`) never shows.

A simulation of these rules gives the same changes of picture as the recording, from pass 1 of the fall to the last visible
change at pass 119 (frame 938).

## 10. Extro part 2 (x_2_ext): flight over the plain (frames 1193-1740)

Black until 1192. One pass per frame, no button test (`flightLoop 000AA`).

**Plain**: `landscape` (640 x 234, 3 planes), each line with its own horizontal shift. Shift of a line = (speed x step) >> 8
pixels, unsigned; the line moves to the left (`scrollLines 003D2`, `buildScrollTable 0041E`).

| Lines | Zone | Speed | Step |
|---|---|---|---|
| 0-137 | clouds | 394 - 2j (`cloudSpeeds 0062E`) | cloudStep, 0-127 |
| 138-153 | horizon | 128 (`horizonSpeed 00742`) | horizonStep, 0-255 |
| 154-233 | ground | 128 + 4j (`groundSpeeds 00744`) | cloudStep |

j counts from 0 in each zone. The horizon has **one** scroll entry for its **16** lines: one line with scroll and colour, then
15 lines with a colour only (`00358-00388`). Both steps increase by 1 before each picture and wrap (`000B2-000C6`). When a step
wraps, a line jumps back by (speed x range) / 256 pixels. The picture repeats with exactly this period, apart from a few pixels
on most lines of clouds and ground, so the scroll looks continuous.

The colours of the zones come from `palettes 005CE` (sky, horizon, ground, dragon, hero); each line has one more colour of its
own (`213F4`, 234 entries).

**Dragon** (`dragon`, 128 x 125, 13 pictures) at screen x = 96, y = 50. **Hero**: sprite (`hero`, 32 x 47, 4 pictures) at screen
x = 173, y = 74 + bounce. bounce for dragon pictures 0-12: 7, 6, 5, 4, 4, 3, 2, 0, 2, 3, 4, 5, 6 (`heroBounce 001D6`, `placeHero
001F0`). Both take their next picture every 4 passes (`00166-00194`).

**Fades** (`fadeColors 0026C`): the palettes step up at passes 2, 6, ..., 62 (16 steps, 14 needed), the line colours at passes
4, 8, ..., 60 (15 steps, 12 needed). When the frame counter is 500, which is pass 498 if no pass is late, the fade out starts:
palettes and line colours step down together at passes 502, 506, ..., 562 (16 steps), and the part ends with pass 562
(`0019A-001C2`, `002B8-002E6`).

562 passes are programmed and 548 pictures are visible. The other 14 are black ones at both ends: passes 1 and 2 come before the
first step, and the last steps act on black. The exact split is not measured.

## 11. Extro part 3 (x_3_ext): temple, endings, credits

320 x 256, 5 planes. Black until 2076. No button test before the end of the credits. `waitFrames 004C4` called with n waits n +
1 frames. Small-font text as in section 6; pictures `story` are 128 x 96.

### 11.1 Story and hall

| Step | What | Programmed | Measured |
|---|---|---|---|
| Story 1 | picture 0 at (0, 0), text 1 at (0, 128) | 751 | 2077-2833, 757 |
| Story 2 | picture 1 at (160, 14), text 2 | 751 | 2834-3589, 756 |
| Story 3 | picture 2 at (80, 28), text 3 | 676 | 3590-4266, 677 |
| Fade out | | 15 steps | 4267-4311 |
| `hall` fades in | | 15 steps | 4312-4353 |
| Hall | | 101 | 4354-4459, 106 |
| Text 4 at (35, 34) | | until position 50 of song 0 | 4460-5149, 690 |

(`00108-001F0`.) Between two stories only the lines from 128 down are cleared (`clearTextArea 00698`): the pictures accumulate.
With the amulet, each time the hall is put back, a picture of `glow` (picture 0 until step 2 below) is drawn over it at (112,
160), 48 x 64 (`restoreScreen 0070C-007AA`); without it, not.

### 11.2 Ending without the amulet

Song 2 starts; the hall is put back without its text and shown; the credits scroll over it; fade to black (`001FC-0022C`). `media/videos/credits_no_amulet.avi` agrees, video frames from 0: text 4 from 141 to 837,
697 frames; hall without text from 838, with no amulet on it; the credits then move by 1 line every 4 frames, as in the other
ending (the remake does the same since G24d). The video stops in the credits.

### 11.3 Ending with the amulet (`trueEnding 00230`)

| Step | What | Programmed | Measured |
|---|---|---|---|
| 1 | Song 1 starts. Text 5 at (35, 86), added under text 4 | | 5150 |
| 2 | Amulet glows: `glow` pictures, 6 waits before each: 0, then 1,2,3,2,1,0 five times, then 0 (32 entries, `glowFrames 0080E`) | 33 x 6 | first change 5164, then every 6 frames, last 5338 |
| 3 | The hall is darkened by the CPU, texts still shown | no wait | until 5459 |
| 4 | Dark hall without text | no wait | 5460-5462, 3 |
| 5 | `story` picture 4 at (48, 20) | no wait | 5463-5468, 6 |
| 6 | Text 6 at (35, 180) | 751 | 5469-6222, 754 |
| 7 | Text removed, `story` picture 3 at (144, 70) added | no wait | 6223-6228, 6 |
| 8 | Text 7 at (35, 180) | 751 | 6229-6982, 754 |
| 9 | Text removed, fade to black | 15 steps | 6983-7025, black 7026-7033 |
| 10 | `ilene` (144 x 171) alone at (96, 16) fades in to `stonePalette` | 15 steps | 7034-7075 |
| 11 | Hold | 51 | 7076-7131, 56 |
| 12 | Sparkle at (148, 137) | 52 | 10 pictures of 4 from 7132, then 7 |
| 13 | Fade to `magicPalette` | 15 steps | 7179-7226 |
| 14 | `magic` (48 x 127, 40 pictures) at (140, 40) | 4 each | 7227-7425 (8.6) |
| 15 | Hold | 51 | 7426-7488, 63 |
| 16 | Sparkles at (100, 110), (150, 115), (180, 105) | 52 each | 7489, 7541, 7593: 10 pictures of 4 each, then none for 12 |
| 17 | Hold | 51 | 7633-7692, 60 |
| 18 | Six times: fade to `magicPalette`, 2 waits, fade to `flashPalette` (3 steps) | 14 each | first changes 7693, 7707, 7721, 7735, 7749, 7763 |
| 19 | Sparkle at (148, 137) | 52 | 7774-7820 |
| 20 | Fade to `alivePalette` | 15 steps | 7821-7868 |
| 21 | Eyes: 8 pictures `eyes` (32 x 16, opaque) at (144, 49), 6 waits before each | 48 | changes at 7869, 7875, ..., 7911 |
| 22 | Hold | 201 | 7911-8111 |
| 23 | Fade to black | 15 steps | 8112-8156 |
| 24 | `reunion` fades in | 14 steps | 8157-8195 |
| 25 | Hold until position 73 of song 1 | | 8196-8742 |
| 26 | Credits | | from 8743 |

- **Darkening** (`darkenScreen 032D8`, `findNearest 03792`): each pixel takes the palette entry nearest to half its colour. Half
  of a component c = (c + 1) >> 1; distance = sum of the three squared differences; the first entry wins a tie. The palette does
  not change, the pixels do.
- **Sparkle** (`playSparkle 004CE`): 13 turns of 4 waits. Ten show pictures 0-9 (32 x 27, masked), two show the background, the
  last one returns.
- **Magic** (`playMagic 00576`) has the same structure with 40 pictures. They are packed: a zero byte is followed by the number
  of zero bytes (`unpackFrame 0066E`).
- Flash: the third step toward `flashPalette` is replaced at once by the first step back, so the full flash colours are seen
  only after the sixth time. Each of the first five times gives pictures of 3, 3, 3, 3 and 2 frames.

### 11.4 Credits (`scrollCredits 00850`)

A text plane of 278 lines of 40 bytes is cleared, then each pass:

1. Two waits. **1 pass = 1 line = 2 frames.**
2. Compose: the background picture, with colour 1 wherever the text plane is set (lines 0-255).
3. Move the text plane up by one line; clear its last line.
4. Line counter - 1 (it starts at 1). When it is 0 or less, read entries: wait, x, font (0 small, 1 large), text, 0. Print the
   text at line 256 of the plane, below the screen, and set the counter to the wait. An entry with wait 0 is followed at once by
   the next one. $FF ends the list.
5. Swap.

At the end of the list the scroll stops and the program waits for the fire button (`009E2-009EA`); then the screen fades to
black and the extro ends. A button already held at that moment ends it at once; earlier presses do nothing.

The list (`credits 03CB2`) has **198 entries and 5597 lines**: **11,194 frames** (3 min 44 s) at the programmed pace, **22,388 frames** at the measured pace of 4 frames per line
that the remake follows since G24d (owner, 2026-12-21).
`texts.tsv` gives x, font and wait (column y, with "+") of each entry. Checkpoints, as the line at which an entry is printed:

| Line | Entry | Line | Entry |
|---|---|---|---|
| 0 | Congratulations for | 1042 | ERWIN KLOIBHOFER |
| 24 | completing LIONHEART ! | 1295 | JURIE HORNEMAN |
| 124 | The staff: | 1580 | MATTHIAS STEINWACHS |
| 197 | Erwin Kloibhofer | 2085 | ERIK SIMON |
| 245 | Michael Bittner | 3142 | HENK NIEBORG |
| 305 | Henk Nieborg | 4119 | MICHAEL BITTNER |
| 365 | Erik Simon | 4748 | ERWIN KLOIBHOFER, again |
| 425 | Matthias Steinwachs | 5107 | Don't let the Amiga die... |
| 485 | Matthias Moerstedt | 5307 | See you soon in another... |
| 545 | Jurie Horneman | 5527 | T H E   E N D (wait 70) |
| 665 | Thanks | 5597 | end of the list |
| 925 | Personal messages: | | |

## 12. Skipping

| Where | Fire button | Result |
|---|---|---|
| Intro 1 | Section 4.8 | 15 steps of 2 frames, d7 = -1 |
| Intro 2 | Each pass of the walk and of the flight | 13 steps of 3 frames, d7 = -1 |
| Intro 3 | Each wait of a page | 13 steps of 3 frames, d7 not 0 |
| Extro | Only after the end of the credits | Fade, end |

A skip in part 1 or 2 also skips the parts after it. No test waits for a release: a button held when a tested scene starts ends
it at once.

## 13. Edge cases

- Intro 1, pass t = 50: the script fade makes one step before its first target is set (`01006-01030` against `00EB6`). The
  script colours move by 1 at most, which makes the first text faintly visible at frame 285.
- Intro 1: the fade to black of t = 538 needs 15 steps and gets 12 before t = 575 replaces its target.
- Intro 1: the letter of "Erik" depends on the beam position and cannot be reproduced.
- Extro 1: the explosions are the same at each run and fall at half the speed of the fortress.
- Extro 2: small jumps of single pixels every 128 passes (clouds, ground).
- Extro 3: the full flash colours are seen only once (11.3).

## 14. Hardware, and a portable equivalent

| Original | Equivalent |
|---|---|
| Vertical blank counter | One logic step at 50 Hz, with the durations of section 8 |
| Blitter copies, masks, clears | Plain buffer operations |
| Mirror by a table of reversed bytes | Horizontal flip |
| Colours changed at line $9E (intro 1) and at each line (extro 1 and 2) | A palette per line |
| Dual playfield, sprite | Two layers and a sprite |
| CIA tick, music position | The position of the remake's music, or the measured frames |

## 15. Display between steps

Which values may be drawn between two passes in the modern mode (DEVIATIONS.md, "Two display modes"):

- Yes: landscape and foreground of 4.1; height h of 4.3; camera of 4.4; hero of 4.5; hero and view of section 5; ride position;
  distance of the dragon, positions of the fortress and of the explosions of section 9; line shifts of section 10; the credits.
- In 4.3, 4.4 and 9.1 the durations differ from pass to pass: interpolate over the duration of the pass shown.
- Line shifts of section 10 continue by their period instead of going back. The 3-pixel jump of the hero in section 5 is not
  interpolated.
- No: changes of picture, pages, texts, colour steps, flashes, cuts.

## Not established

1. **Credits after the first 455 lines, last fade**: not recorded, programmed values only. Not needed (owner): the pace is known
   and the whole text is in the tables.
2. **First move of the landscape** (4.1): the frame counter must be odd; that this happens at t = 438 is deduced from the first
   change at 672. It may differ by one frame in another run.
3. **Frames 2699-2711** (8.2): split between the passes of the two scenes. All black, so without effect.
4. **Black passes at both ends of extro 2** (section 10). Would settle: comparing the computed and the recorded pictures of one
   dragon cycle.
5. **Frames of the ticks** 4120, 4650, 5650, 1150 and 2050: computed from the slope of the timer, not visible. The reason given
   for the late start of intro 2 is inferred.
