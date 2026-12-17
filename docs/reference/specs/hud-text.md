# Panel, fades, loading pictures and text

Behaviour of the status panel at the top of the game window, of the palette fades, of the loading pictures with their story text, of
the small text renderers and of the disk icon. Line numbers are those of `sources/lion.s`. The shipped binary agrees with the source
for every routine of this document (asm/binary/labels.tsv: `same`).

## Scope

Covered: parts 050 (loading picture setup), 070 (fades, loading texts), 460 (disk icon), 480 (panel, panel text) and 490 (the font
`font`). Also the few lines of other parts that start these routines.

Not covered here:

| Subject | Document |
|---|---|
| Colour lists of the sky, hero trail colours, water fade `GetColor`, sprite priority, how the copper list is built | [camera-display.md](camera-display.md) |
| Order of a frame, death sequence, game over, pause key, stage change | [game-loop.md](game-loop.md) |
| Options screen, continue, difficulty choice | [menu.md](menu.md) |
| Intro, extro and their own text drawing | [cinematics.md](cinematics.md) |
| Pickup behaviour (crystal, potions, one-up, amulet) beyond the panel update | [objects-common.md](objects-common.md) |

Window of the game: 280 x 208 pixels, from hardware x 148 with a single playfield (4336-4337), from 152 with a dual one
(4437-4438, 4529-4530), first hardware line 48 (4315-4332). On an AGA machine it is 1 pixel wider on the right (4339-4343).
All panel positions below are in pixels of this window, x to the right, y downwards, origin at the top left. The loading picture is
another display: 320 x 240 pixels ([Loading pictures](#loading-pictures)).

## State

| Name | Size | Sign | Unit | Initial value | Changed by |
|---|---|---|---|---|---|
| `hitPoints` (32988) | word | signed | hearts | 4, or 3 when `difficulty` is not 0, at a new game (1204, 1214); `maxHitPoints` at every (re)start of a stage (3410) and on death (4179) | -1 per hit (4137), +1 small potion if below max (8503-8508), = max with the big potion (8451) |
| `maxHitPoints` (32989) | word | signed | hearts | 4, or 3 when `difficulty` is not 0, at a new game (1205, 1215) | +1 per 100 crystals, at most 8 (8392-8395). Kept between stages and deaths |
| `numCrystals` (32893) | word | signed | crystals | 0 at a new game (1220) | +1 per crystal; at 100 it goes back by 100 (8388-8391) |
| `numLives` (32902) | word | signed | lives | 2 at a new game (1221) | -1 on death (4186), +1 per one-up (8562), 0 by the enemy `Spinne` before it kills (9067; no stage has one) |
| `amulett` (1232) | byte | | flag | 0 at a new game (1209) | -1 (set) when the amulet is picked up (8327) |
| `sword` (24110) | word | | level 1 to 4 | 1 at a new game (1207) | Sword pickup (8270). No place in the panel |
| `showPicture` (2875) | byte | | flag | 0 | From the stage flags (2364-2373), set at the end of `FadePictureIn` (2033), cleared by `PlayIntro` (708) |
| `logoValid` (1678) | byte | | flag | 0; set to -1 at the start of the program (335) | Cleared after the first intro (714) |
| `loadedFromDisk` (2865) | byte | | flag | 0 | Set when the volume of the program is "Lionheart Disk 1", or when it has no name and the program was started from the command line (1583-1612). Called "from the floppy" below |
| `currentPalette` (2111) | 32 words | | `$0RGB`, 4 bits per component | 0 | Cleared at the start of `FadePictureIn` (1943-1947), then by the fades |
| `mode` (1411) | word | | 0 or 1 | 0 | 1 at the end of `InitPicture` (1404) and in `OptionsMenu` (1027); 0 at the start of `LoadLevel` (2313) |
| `timer_counter` (32499) | word | | timer ticks | 0 | +1 per timer interrupt (32455); cleared by the intro and the extro (779, 923) |

`displayCol` (34437, 34514) is the copper-list slot of colour register 17. It holds the colour of the hearts, of the panel text and
of the disk icon, and is changed by the prompts and by the disk icon.

The panel has no state of its own: it is a picture held in hardware sprite memory (34640-34699), written by the routines below at
the
moment of the event. Nothing redraws it each frame.

## Constants and tables

### The panel sprites

The panel is made of 8 hardware sprites. Each is 16 pixels wide and 16 lines high (the second word of each header, `$4100`, gives
the last line 16 lines after the first, 34640-34696; the face pair has `$4180`, the same height). Header words at 29799-29803,
34640-34696. Pixel columns are those of the sprite: sprite x 0 is the left edge.

| Sprite | Content | Left edge x | Top y | Colours (register: value) |
|---|---|---|---|---|
| 0 | Hearts, left half (hearts 1, 2, 5, 6) | 1 | 1 | 17: `$600`, 18: `$211`, 19: `$f00` |
| 1 | Hearts, right half (hearts 3, 4, 7, 8) | 17 | 1 | same |
| 2 | Crystal icon (a triangle pointing down; the label `thalion-icon` is misleading) | 57 | 1 | 21: `$447`, 22: `$000`, 23: `$bbb` |
| 3 | Amulet icon, only when `amulett` is set | 201 | 1 | same as sprite 2 |
| 4 + 5 | Face of the hero, two sprites attached: 16 colours | 245 | 1 | 17 to 31 of the panel palette |
| 6 | Crystal digits, two 8 x 16 digits | 73 (tens), 81 (units) | 1 | 29: `$000`, 30: `$888`, 31: `$ccc` |
| 7 | Lives digits, two 8 x 16 digits | 263 (tens), 271 (units) | 1 | same as sprite 6 |

How these x values come from the header words (header word 1 = first line in the high byte, left edge `h` / 2 in the low byte; the
low bit of `h` is bit 0 of header word 2, 0 for all of them):

| Sprite | Header (34640-34696, 29802-29803) | Hardware x `h` |
|---|---|---|
| 0 | `$314c4100` | 152 |
| 1 | `$31544100` | 168 |
| 2 | `$31684100` | 208 |
| 3 (amulet) | `$31b04100`, written at 29833-29835 | 352 |
| 4, 5 | `$31c64180` | 396 |
| 6 | `$31704100` | 224 |
| 7 | `$31cf4100` | 414 |

Window x = `h` - 151 for the dual playfield (window left at hardware 152). The first line is `$31` = 49, window y = 49 - 48 = 1.
This
was checked on `original/screenshots/stage1_start.png` (a game pixel is 2 x 2 screenshot pixels, the window starts at screenshot
x 80, y 76), pixel by pixel against the data: left column of the first heart at x 1, of the crystal digits at x 73, of the face at
x 245, of the lives digits at x 263, all on the lines given. In `stage2_start.png` (single playfield, window at screenshot x 98,
y 42) the hearts and the lives digits have the same offsets.
The routine `CorrectDisplayPlacement` writes all headers again (29810-29828): when the playfield is not dual it subtracts 2 from
the high byte of the first header word, that is 4 hardware pixels, to follow the
window that starts 4 pixels earlier (4336-4337 against 4437-4438). So in window coordinates the panel is at the same place in every
stage. In `stage1_start.png` and `stage2_start.png` there is no amulet, so the x of the amulet icon was computed from its header.
The end of `media/videos/stage_secret.avi` confirms it: the icon is 144 pixels right of the crystal icon, on the same line, so at
201, 1.

Sprite 3 without amulet: its header is the empty header `$00000000` for the dual playfield; with a single playfield it becomes
`$fffe0000` (29823-29824), a sprite that starts at hardware x 508, off the screen. Nothing is shown in both cases.

The panel covers window lines 1 to 16 only. Colour registers 30 and 31 are forced to `$888` and `$ccc` on the
first 17 lines by the colour list (4253-4260). Further down, registers 16 to 31 take the colours of the hero (31891-31898,
`spriteColors` 33218): [camera-display.md](camera-display.md).

Panel palette (29796-29797), colour 16 to 31: `$444 $600 $211 $f00 $667 $447 $000 $bbb $ec0 $520 $844 $ccc $a60 $000 $888 $ccc`. It
is
loaded by `InitScreen` (29738-29743). Colour 16 is not a sprite colour. A pixel value v of a 2-plane sprite is colour 16 + v
(1, 2, 3; 0 is transparent); for the attached pair the value has 4 bits (planes of sprite 4 low, planes of sprite 5 high).

### The hearts

A heart is a cell of 8 x 8 pixels. Slot s (0 to 7) is at x = 1 + 8 * (s mod 4), y = 1 + 8 * (s div 4). Slots 0 to 3 are the top row,
left to right. Table `heartPointers` (32990-32991): slots 0, 1 are the two byte columns of sprite 0, slots 2, 3 those of sprite 1;
slots 4 to 7 the same 8 lines lower. Each cell is written byte by byte into both bit planes of the sprite (32976-32981).

Graphics at 32992-32995: 8 rows of 8 bytes; in row r, byte 8r + t is plane A and byte 8r + 4 + t is plane B of the cell of type t.

| Type t | Picture | Pixel value A + 2B |
|---|---|---|
| 0 | Full heart: a red body (value 3, `$f00`) with a dark outline (value 2, `$211`) | A is inside B |
| 1 | Lost heart: the outline (value 2) and a dark red filling (value 1, `$600`) | A and B do not overlap |
| 2 | Empty slot: the outline only (value 2) | A is empty |
| 3 | Defined in the table, never selected | |

### Digits

Table `chars` (32931-32950): 16 lines of 20 bytes. For digit d (0 to 9): plane A of line k is byte 20k + d, plane B is byte 20k +
10 + d;
each is an 8-pixel row, bit 7 left. The cell is 8 x 16 pixels; lines 0 and 1 are empty. Value 3 is white (`$ccc`), 2 a grey
(`$888`) shade, 1 a black (`$000`) edge.

### Panel text

Font `font` (33150-33159): 64 glyphs from ASCII 32 to 95 (capitals, digits, signs), 5 lines each. Glyph c, line k is byte 64k +
(c - 32);
only the 6 upper bits of the byte are pixels (bit 7 is the left pixel). The messages (`PAUSE` at 5866, `OK TO` and `QUIT?` at 588)
use capitals only.

### Colours of the loading picture

`FadePictureIn.palette` (2046-2076): 32 colours per world, `$0RGB`, 64 bytes, world w at byte offset 64 * (w - 1). World 2 is 32
zero
words (2051). The logo (world 0) uses the table at byte offset -64, which is 2041-2044. A world with a picture uses the table of its
own number. The first colour of each palette is `$000`.

| World | Picture and text | Palette words (2046-2076) |
|---|---|---|
| 0 (logo) | Empty text (2079) | 2041-2044 |
| 1 | Story text 1 (2080-2083) | 2046-2049 |
| 2 | No picture (the text pointer is 0, 2038) | zero (2051) |
| 3 | Story text 3 (2085-2088) | 2053-2056 |
| 4 | Story text 4 (2090-2093) | 2058-2061 |
| 5 | Story text 5 (2095-2098) | 2063-2066 |
| 6 | Story text 6 (2100-2103) | 2068-2071 |
| 7 | Story text 7 (2105-2108) | 2073-2076 |
| 8 | No picture (the text pointer is 0, 2039; the palette offset runs past the table) | |

### Names and order of the stages

The world constants are at 33191-33198: 1 swamp (`SWAMP_WORLD`), 2 spider cave (`SPIDER_WORLD`), 3 tower (`TURM_WORLD`),
4 volcano (`VULCANO_WORLD`), 5 ride (`REITTIER_WORLD`), 6 dragon flight (`DRAGONFLIGHT_WORLD`), 7 flying citadel
(`FLUGSCHLOSS_WORLD`), 8 the
secret world (`SECRET_WORLD`). The script `script` (33318-33432) is in the order of play ([formats/stage.md](../formats/stage.md)).
The stage is written world_level, for example 6_1. The name of a stage in the code is only this pair: the game has no title
text for a stage. What the player reads is the story text of the loading picture, shown for the first stage of a world.

| Script row | Stage | Disk (byte 3) | Picture (bit 7 of the flags) |
|---|---|---|---|
| 1 | 1_1 | 2 | yes (33319) |
| 2 | 2_1 | 2 | no |
| 3 | 1_2 | 2 | no |
| 4 | 2_2 | 2 | no |
| 5 | 1_3 | 2 | no |
| 6 | 3_1 | 3 | yes (33361) |
| 7, 8 | 3_2, 3_3 | 3 | no |
| 9 | 4_1 | 3 | yes (33385), but not when `amulett` is set (2364-2373) |
| 10 | 5_1 | 4 | yes (33393) |
| 11 | 6_1 | 4 | yes (33401) |
| 12 | 7_1 | 3 | yes (33409) |
| 13 | 7_2 | 4 | no |
| 14 | 8_1 (secret) | 2 | no |

The boss loads (`LoadMonster`) do not use a picture (see "Loading pictures").

### Story texts

Six texts of three lines, one per world, at 2080-2108. The wording is part of the original material and is not given here: take it
from those lines. In the data a line break is code 13, the end is 0, and the apostrophe is written as a backtick, which has the
same glyph. Widths are computed with the glyph table below.

| World | Label | Source lines | Line | Characters, spaces included | Leading spaces | Width in pixels |
|---|---|---|---|---|---|---|
| 1 | `sumpfText` | 2080-2083 | 1 | 40 | 0 | 302 |
| | | | 2 | 39 | 4 | 275 |
| | | | 3 | 37 | 4 | 273 |
| 3 | `turmText` | 2085-2088 | 1 | 41 | 2 | 311 |
| | | | 2 | 43 | 3 | 294 |
| | | | 3 | 42 | 4 | 296 |
| 4 | `vulkanText` | 2090-2093 | 1 | 41 | 2 | 284 |
| | | | 2 | 39 | 1 | 291 |
| | | | 3 | 34 | 9 | 236 |
| 5 | `reittierText` | 2095-2098 | 1 | 42 | 2 | 311 |
| | | | 2 | 43 | 0 | 316 |
| | | | 3 | 36 | 9 | 248 |
| 6 | `flugText` | 2100-2103 | 1 | 41 | 0 | 307 |
| | | | 2 | 41 | 0 | 282 |
| | | | 3 | 39 | 4 | 264 |
| 7 | `endText` | 2105-2108 | 1 | 41 | 3 | 301 |
| | | | 2 | 43 | 0 | 320 |
| | | | 3 | 40 | 5 | 290 |

The width is the sum of the advances, leading spaces (6 pixels each) included. Its last 1 to 3 pixels are empty.
The lines are not centred by the program: the leading spaces do it.

`pushText` (2078): "Push button", 11 characters, width 84, at x 120, y 40.

### Glyph table of the loading texts

The font of the loading texts is `picture_font` (2294-2295, [formats/pictures.md](../formats/pictures.md)): 76 glyphs of 16 x 11
pixels,
1 bit, 22 bytes each, the file packed (798 bytes, unpacked 1672). Glyph g starts at byte 22 g; each of the 11 rows is one word, bit
15 is
the left pixel.

Character to glyph (`font_ctable`, 2245-2257); every code not listed gives no glyph (`$ff`):

| Characters | Glyph |
|---|---|
| A to Z | 0 to 25 |
| a to z | 26 to 51 |
| 0 to 9 | 52 to 61 |
| `,` `.` `:` `?` `!` `/` `(` `)` `+` `&` `-` `<` `>` | 62, 63, 64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74 |
| apostrophe `'` and backtick | 75 |
| space | none, moves 6 pixels |

Advance of each glyph in pixels (`font2_sizetab`, 2278-2288):

| Glyphs | Advances |
|---|---|
| A to H (0-7) | 11 9 9 10 8 8 10 10 |
| I to P (8-15) | 5 6 10 8 13 11 10 9 |
| Q to X (16-23) | 10 9 7 9 10 11 16 9 |
| Y, Z, a to f (24-31) | 11 8 8 8 6 8 7 6 |
| g to n (32-39) | 8 9 5 5 9 5 13 9 |
| o to v (40-47) | 7 8 8 8 6 6 9 9 |
| w to 3 (48-55) | 13 7 8 7 8 5 7 7 |
| 4 to 9, `,` `.` (56-63) | 9 7 7 7 7 7 6 6 |
| `:` `?` `!` `/` `(` `)` `+` `&` (64-71) | 6 7 6 6 5 5 4 12 |
| `-` `<` `>` apostrophe (72-75) | 4 5 5 6 |

### Timer

`InitTimer` (6076-6081) loads the timer A of CIA A with `$37f0` (14320) and starts it: one interrupt every 14321 cycles of the
0.709379 MHz clock of a PAL machine, about 20.19 ms (49.5 per second). `timer_counter` counts these interrupts. The program treats
a tick as 1/50 s (the intro waits for tick counts such as (60+33) * 50, 804-830). On a hard disk this interrupt belongs to the
system between `InitLoading` and `QuitLoading` (2924-2963): the count stands still and no key is read during a load.

## Each frame

The main loop calls no routine that draws the panel. `ShowValue`, called at each step (428), is empty in the shipped game: its
body is only built with `SPECIAL` (33020-33041). The one routine that runs by itself is in the timer interrupt (32454-32462): after
incrementing `timer_counter`, if `showDiskSprite` is set it calls `ShowDiskSprite` (32808), which changes the disk icon every 8th
tick.

## Events

### Refresh of the panel

| Part | Redrawn by | When (lines) |
|---|---|---|
| Hearts | `DisplayHearts` (32954) | `InitScreen` (29732), after every hit (4140), pickup that makes the 100th crystal (8396), big potion (8452), small potion when below the maximum (8509), end of pause (5860), abort of the quit prompt (526), end of a disk operation in game mode (32798), cheat mode: the Enter key, every second time (5984-5990) |
| Crystals | `DisplayNumCrystals` (32888) | `InitScreen` (29734), every crystal pickup (8398) |
| Lives | `DisplayNumLives` (32897) | `InitScreen` (29733), every one-up pickup (8563) |
| Amulet | `CorrectDisplayPlacement` (29810) | `InitScreen` (29736), amulet pickup (8338): shown at once |
| Icons, face | Never changed | Headers written again with the others |

`InitScreen` (29629) runs once per start of a stage and after a death (3453), just after `hitPoints` has been set to `maxHitPoints`
(3410). So the lost life and the full hearts are shown at the restart of the stage, not during the death scene
([game-loop.md](game-loop.md)).
A fatal hit shows 0 full hearts at once: `DisplayHearts` runs (4140) before the test for 0 (4164). `HeroDead` then sets `hitPoints`
back to `maxHitPoints` (4179) without drawing, so the hearts stay empty until the restart. A pause or an aborted quit prompt during
the
death scene draws them, all full. A death that is not a hit (`HeroDead` called directly) leaves the hearts as they were. The life is
taken in `HeroDead` (4186), not in cheat mode (4183), and shown at the restart.

### Hearts

`DisplayHearts` (32954-32986) draws the 8 slots from 0 to 7 with three counters, all words: the number of full hearts `h` =
`hitPoints`, the number of lost hearts `m - h` (`maxHitPoints` minus `hitPoints`, word subtraction), and 80.

1. Type t = 0, count c = `h`.
2. For each slot 0 to 7: while c is 0, take the next count (first `m - h`, then 80) and add 1 to t; then draw the cell of type t and
   subtract 1 from c.

So slots 0 to `h`-1 are full hearts (type 0), then `m - h` lost hearts (type 1), then empty slots (type 2). With 4 hearts of
maximum and
4 full, the top row is full and the bottom row is empty slots, as on `stage1_start.png`. Only c = 0 moves on to the
next count: a negative `hitPoints` (not reached in play) would draw 8 full hearts.
After the 100th crystal `maxHitPoints` grows but `hitPoints` does not: the new heart is a lost heart until a potion.

### Numbers

`DisplayNumber` (32909-32929): n is divided by 10: the quotient is the tens digit (left), the remainder the units digit (right);
both digits are always drawn, so 0 is "00". For a value of 100 or more,
the quotient is 10 or more and the glyph is taken 10 bytes further, which is the plane B part of the table: garbage. Crystals never
reach 100 (they go back to 0 at 100, 8388-8391). The lives have no limit (8562) and show garbage from 100. A negative value is never
drawn: lives below 0 end the game after a death (362-365).

### Pause and quit prompts

Both write text into sprites 0 and 1, replacing the hearts, and flash colour 17.

- `PrintText` (33053-33105) clears the 32 x 16 area (both planes), then draws the characters with `font`: each character is 6 pixels
  wide, the first at window x 3, the next ones at x 9, 15, 21, 27. At most 5 characters per line; a sixth is not drawn (33090 with
  33100). Only plane A is written, so the text has value 1: colour 17. A line feed
  (code 10) goes back to x 3 and to the second line. The first line has its 5 glyph lines at window y 3 to 7, the second at y 10 to
  14
  (starting offsets 8 and 36 bytes, 33066, 33078, 4 bytes per sprite line). Codes under 32 other than 0 and 10 are not tested: only
  the capital letters of the two messages are used.
- Pause (key P, code `$19`, 5886-5894), only if the stage has no water copper list, or `show_wave` is 0. Otherwise the key stays
  pending and is tested again at the next step. The text is `PAUSE`. Colour 17 is set to `$fff`, and changes between `$fff` and
  black
  every 11 frames, white first (5810-5815, 5854-5857). After each frame `key` is read, then the fire button (bit 7 of CIA A port A,
  5851); a key press or the button ends the pause. The end draws the hearts, puts back the old colour 17 and clears `key`
  (5859-5862). The pause does not stop the music interrupt.
- While the hero is in the `KNEELING` state, pressing CTRL does not end the pause, releasing CTRL does (5819-5832).
- Quit prompt (key ESC, code `$45`, 483-484; same condition on the water list, 489-493): the text is `OK TO` and `QUIT?` on two
  lines
  (588), same flash, same 11 frames (504-523). After each frame the key is tested first: ESC again leaves the stage (512-513,
  530-543,
  main menu); any other key aborts. Without a key, the fire button (517-518) aborts. An abort draws the hearts and puts back
  colour 17 (525-528).

The hidden cheat of 5834-5843 (CTRL held and HELP during a pause while kneeling toggles the cheat flag) belongs to
[game-loop.md](game-loop.md).

### The sword

The sword has no place in the panel. The sword level only changes colours 16 to 19 of `spriteColors`, the colours of the trail
of the sword (`SetSchweifColors`, 29610-29625): level 1 `$000 $9a9 $787 $666`, level 2 `$000 $4b6 $290 $060`,
level 3 `$000 $dc0 $980 $760`, level 4 `$000 $fd0 $f60 $f30`. It is called at 6178 and 8271. Details in
[camera-display.md](camera-display.md).

### No timer

No time is shown in the panel. `tarnKappe` (2348, 7028) is the number of an object type of the stage, not a timer; a cloak has
no display. The only things that flash in the panel are the two prompts above and the disk icon.

## Loading pictures

### When a picture is shown

`LoadLevel` (2312-2747), for any stage that is not a boss load (`monster` set goes to `LoadMonster` at 2323-2324, which shows
nothing):

1. `showPicture` = bit `PICTURE` (7) of the flags of the script row, cleared if the stage is the volcano and `amulett` is set
   (2364-2373).
2. `InitPicture` (2425), `InitLoading` (2427).
3. If `showPicture`: the file `.PIC` is read into the picture buffer from line 17 (2433-2437), then `FadePictureIn` (2439).
4. All other files of the stage are loaded (2444-2727): the picture stays on the screen meanwhile.
5. `FadePictureOut` (2730), `QuitLoading` (2732), `ClearColors` (2734).

The first start of the program also shows the thalion logo in the same way: `PlayIntro` (706-714) calls `InitPicture`, then
`FadePictureIn` while `logoValid` is set, the world being 0 (so the logo palette, empty text and no wait for the button), and
`FadePictureOut` (748) after the intro files are loaded. `LoadOptions` (681) and `PlayExtro` (867) call `InitPicture` without a
fade.

### The display set by `InitPicture` (1289-1405)

1. `ScreenOff`: no bit planes, end of copper list (3317-3329).
2. The picture buffer (40 x 5 x 190 bytes, 1407) is cleared unless `logoValid` (1292-1300); the text buffer (40 x 50 bytes = 50
   lines of
   one plane) is always cleared (1304-1309).
3. `WaitVB`, copper list of the game (`InitNormalCopper`, 1321), then special lines (line n of the window is entry n of the list):
   line 17: colours 17, 18, 19 set to 0, so that below the disk icon these registers take the colours of the picture (1323-1326);
   line 190: bit plane 1 pointer = the text buffer, colour 1 = 0, 1 plane, modulo 0 (1328-1337); entry 199: wait for window line
   230 (hardware line 278), the first line of "Push button", then colour 1 = 0 (1339-1341).
4. Sprite hearts and colour slots cleared (1344-1353); all sprites point to an empty sprite except sprites 0 and 1, the disk icon
   (1355-1375).
5. Window: hardware `$3081`-`$20c1`, that is 320 pixels wide, 240 lines (1377-1378). 1 plane for now (`$1200`), modulo 160 for the
   interleaved picture (40 x 4), five plane pointers 40 bytes apart (1379-1394). Copper and DMA are switched on after one `WaitVB`
   (1396-1400).
6. `mode` = 1 (1404).

Layout of the screen of the picture, window pixels:

| Lines | Content |
|---|---|
| 0 to 16 | Empty in the remake: place of the disk icon |
| 17 to 185 | The `.PIC`, 320 x 169, 5 planes ([formats/pictures.md](../formats/pictures.md)). The logo starts at line 21 (1662-1669) |
| 190 to 239 | The text, 1 plane, 50 lines: story text at y 190, 202, 214; "Push button" at y 230 |

The screenshot `original/screenshots/stage1_pic.png` (window at screenshot x 40, y 44, 2 x 2 pixels) agrees: the ornament starts at
window y 18, the text lines at y 190, 202, 214, with the inked widths computed from the table, "Push button" at (120, 230).

### `FadePictureIn` (1940-2034)

1. Clear `currentPalette` (1943-1947). Planes = 5 (`$5200`, 1949).
2. Palette pointer = palette of the world (1953-1958).
3. 15 times: wait 2 frames (`WaitVB` twice, 1964-1965); `fade_in` of 32 colours from the world palette into `currentPalette`
   (1966-1969);
   if `logoValid` and not `loadedFromDisk`, colours 16 and 17 are cleared again (1971-1976); the 32 colours are copied to the
   copper colour
   slots (`SetupPalette`, 2181-2189) and colours 17, 18, 19 are also copied to line 17 of the colour list (1983-1985).
4. The font is copied to the text buffer minus 1800 bytes and unpacked there (1990-1999). The story text of the world is drawn at
   (0, 0)
   and "Push button" at (120, 40), both with 40 bytes per line (2001-2020). It takes machine time, with no change on screen.
5. Text colour (colour 1 on line 190): 15 times, wait 2 frames, write v, add `$111`; v starts at `$000` (2022-2029). The values
   written are `$000`, `$111`, ..., `$eee`: the first changes nothing, the last is `$eee`, not `$fff`. 30 frames.
6. `showPicture` = set (2033).

"Push button" is invisible while all this happens: the colour of its lines (from window line 230) is 0 (1341).

### `fade_in` (1819-1848), per colour, 32 colours

Components R = bits 11-8, G = bits 7-4, B = bits 3-0, each 0 to 15. For each component of the current colour c and the target t, one
step does: if c < t then c = c + 1, else c is unchanged. The components are independent. So after k steps (k = 1 to 15) a
component is min(t, k), and a colour is complete after the step number of its largest component. After 15 steps every colour is the
palette. The current colour is never above the target (it starts at 0). Level k is written at the start of frame 2k after the start
of the fade: the first picture that is not black shows level 1 (each component at most 1), after 2 frames; the last one is the full
palette, after 30 frames. Each level is seen 2 frames.

### `FadePictureOut` (2115-2177)

If `showPicture` is 0 it does nothing but the final lines (2116-2117, 2174-2176).

1. If `world` is not 0 (the logo does not wait; 2124-2125), wait for the button: the colour of line 230 on (colour 1, "Push
   button") is
   set to `$fff`, then 21 frames pass (2130-2134); after each frame the fire button is tested (bit 7 of CIA A port A, 2132-2133)
   and,
   if pressed, the wait ends at once. After 21 frames the colour changes from `$fff` to `$000` or back (2135-2136) and the loop
   repeats.
   When the button is pressed the colour is set to `$000` (2138). The button is tested after each
   frame, so a button still held from before ends the wait after one frame. Only the button counts, no key. The blink is
   therefore 21 frames visible, 21 frames hidden, starting visible.
2. Text colour: 15 times, wait 2 frames, write v, subtract `$111`, v starting at `$eee`: values `$eee`, ..., `$000` (2146-2153). The
   first changes nothing, the text starts to darken after 4 frames.
3. Picture: 15 times, wait 2 frames, `fade_out` of the 32 colours, copy to the copper (2155-2170), colours 17 to 19 also to line 17.
4. At the end, `dummy_sky` = end of list, planes = 1 (2175-2176).

`fade_out` (1857-1876): for each component, if it is not 0, subtract 1. After k steps a component is max(0, c - k); all are 0 after
15.
The first picture of the fade is the palette minus 1 per component, after 2 frames, the last is black, after 30.
Each step is 2 frames: after the wait for the button, the text fade takes 30 frames and the picture fade 30 frames (60 in all).

`fade_um` (1886-1936), a fade towards a target by 1 per step with a change flag, has no caller in the game.

### The text renderers

`make_text2` (2203-2241): input text, buffer, x, y, 40 bytes per line. Draws into one plane.

1. Start at the buffer + y * 40 bytes; the current x and the left margin x are the given x.
2. For each byte of the text: 0 ends the text. 13 sets x back to the margin and moves down 12 lines (480 bytes). A code of $80 or
   more, or
   under 32, is skipped. A space moves x by 6. Otherwise the glyph is `font_ctable` of (code - 32); `$ff` (no glyph) is skipped
   with no move. A
   glyph is drawn at x, then x grows by its advance.
3. `putchar2` (2259-2275): 11 rows. The glyph row (a word, bit 15 is the left pixel) is shifted right by x mod 16 into a long and
   OR-ed into the buffer at the byte x div 16 * 2 of the line, 2 words wide; empty rows are skipped; next row is one line (40
   bytes) lower.
   There is no clipping: a glyph that goes past the 40th byte writes into the next line.

The loading lines are drawn from x 0 at y 0 for the story text (second and third lines at y 12 and 24 by the line breaks), so line
n of
the text is 12 n lines below the first. The widest line (world 7, line 2) has an advance of 320 pixels, its ink ends at x 316.

## Disk icon

**Not in the remake** (owner, D3 in DEVIATIONS.md). Part 460 (32717-32839) shows a turning disk in the
place of the hearts while the floppy version reads a file, and a still one with a number to ask for a disk. The version installed on
a hard disk shows nothing. Nothing in the game depends on it: a port ignores it, the request for a disk included. It is seen in
`media/videos/stage10_boss.avi` from video frame 864, because the A500 recordings were made from the floppies.

## Edge cases

- `FadePictureIn` zeros colours 16 and 17 at each step when the logo is shown and the game is not on the floppy (1971-1976), so they
  stay black; on the floppy they fade in like the others.
- A picture is always followed by a wait for the button when `showPicture` is set, even when the files load at once from a hard disk
  (2116, 2124): the button is the only way on. A held button skips the blink at once.
- The wait is skipped only for world 0 (the logo). The stages that show a picture are 1_1, 3_1, 4_1 (not with the amulet), 5_1, 6_1,
  7_1 (the table above). Worlds 2 and 8 have no text and no palette: they never show a picture, because their flags have no
  `PICTURE` bit. If they did, the text pointer 0 (2038) would be read.
- Stage 4_1 with the amulet: the picture is skipped, but `FadePictureOut` and the loading still run, with `showPicture` 0 (2372):
  no wait.
- In `LoadMonster` there is no picture and no `FadePictureOut`: the stage starts as soon as the files are loaded.
- The text of "Push button" is not visible during the fade-in: it only appears when `FadePictureOut` starts.
- "Push button" is drawn at y 40 in a buffer of 50 lines: the 11th line of its glyphs falls outside. It is empty for these letters.
- A character that is not in `font_ctable` is skipped without moving, so it vanishes from the line. None of the texts contains one.
- `PrintText` draws at most 5 characters per line. A line of 6 or more loses the others, with no error. "PAUSE", "OK TO" and "QUIT?"
  are 5.
- `DisplayNumber` shows garbage from 100 (above).
- The panel uses sprites 0 to 7 from line 1 to 16; the hero sprites use the same hardware sprites below, by the copper list
  ([camera-display.md](camera-display.md)).
- Colour 17 is shared by the dark red of the hearts of type 1, the panel text and the disk icon. A prompt clears the hearts first,
  so
  its flash only changes the text. The face of the hero does not use colour 17 (34662-34673, no pixel of value 1).

## Hardware and a portable equivalent

| Original | Portable |
|---|---|
| Hardware sprites 0 to 7 with their headers, colours 17 to 31 | A panel drawn at the positions of the table, from the five values (`hitPoints`, `maxHitPoints`, `numCrystals`, `numLives`, `amulett`) |
| Heart cells as bytes in sprite memory | 8 x 8 cell, 3 types, 8 slots |
| Colours `$0RGB` 4 bits | Multiply each component by 17 for 8 bits |
| Colour 17 flash through the copper list | Text colour toggled between white and black |
| `WaitVB` | One step of 1/50 s |
| Fire button of the second joystick port | The main action button of the remake |
| Picture in 5 planes, 32 colours, text in 1 plane | A bitmap of 320 x 169 with its palette, text drawn with the glyph table, 320 x 240 screen |

## Display between steps

All of this runs in 1/50 s steps in the original, and the original and the modern mode share it
(DEVIATIONS.md).

| Item | Between two steps |
|---|---|
| Panel (hearts, numbers, amulet) | Changes only at the step of the event. Nothing in between, nothing to interpolate |
| Pause and quit flash | Period of 22 steps (11 on, 11 off), tied to the steps |
| Palette fades | 15 levels of 2 steps. Colour levels are not mixed between two steps |
| Text fade | The same, 15 levels |
| "Push button" blink | 21 steps on, 21 off |

The fades of a picture are events that appear and disappear: they must not be drawn in between. The wait for the button is by step.

## Not established

| Point | What would settle it |
|---|---|
| Priority of the panel sprites against the playfield (`$104`, 34395, 31889) | [camera-display.md](camera-display.md) |
| Time taken by the unpacking and drawing of the text between the two fades in the original | Not needed for a port: the screen does not change then |
| Which button the CIA bit 7 reads on a machine with two ports: it is the fire of port 2 on a real Amiga (hardware fact, not seen in this code) | The options program or the joystick routine, for the control scheme |
