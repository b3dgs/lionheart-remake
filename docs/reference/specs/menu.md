# Menu: main menu, options, sound test, game over, continue

What the options program does and what the game does with its answers. The program is `x_x.OPT`, listed in
asm/programs/x_x_opt.s (names in `x_x_opt.tsv`). It is loaded at `$4F000` and called as one routine.
Everything below is at the pace of the screen: one step is one field, 1/50 second (PAL).

## Scope

Covered: the five screens of the program (main menu, options with sound test, info, game over, continue), the input rules, the
timings, the layout on the 640 x 344 screen, the values returned to the game, and what `lion.s` does with them. Not covered: the
drawing of the intro and extro (see [cinematics.md](cinematics.md)), the music player ([audio.md](audio.md)), the effect of a
checkpoint on a continue ([game-loop.md](game-loop.md)), the effect of the joystick mode on the hero ([hero.md](hero.md)).

Citations: `lion.s:N` is a line of `sources/lion.s`. `x_x_opt:NNNNN` is an offset in the unpacked file, the number printed in the
listing; the address in memory is `$4F000` plus the offset. Offsets above `0x2FD2` are data, listed in
`original/programs/pictures.tsv` and `texts.tsv`.

## Interface with lion.s

`OptionsMenu` (`lion.s:1016`) is called from the main loop (`lion.s:345`) at the start and each time the game ends
(`lion.s:533-543`). It rebuilds the program every time (copy from a memory image or reload of `x_x.OPT`, unpack,
`lion.s:1042-1078`),
installs the sound module `options_ping` as the current tune (`lion.s:1071-1078`), then calls `$4F000` (`lion.s:1116`).

**In** (set at `lion.s:1088-1107`):

| Register | Value |
|---|---|
| `d0` | Credits: -1 when called for a normal start (`numLives` >= 0). When `numLives` < 0 (all lives lost): the credits left before this call, and the credits counter of `lion.s` is decreased by 1 at once (`lion.s:1091-1093`) |
| `d1` | `difficulty` (`lion.s:1231`): 0 Normal, 1 Hard, 2 Lionhard |
| `d2` | `sega` (`lion.s:6031`): 0 one button, not 0 two buttons |
| `d3` | -1 if the game saved the chip memory at start (`chip_backup_buffer` not 0, `lion.s:1100-1102`), else 0. It is saved when the game was not started from the floppy and there was memory for it (`lion.s:1625-1636`). Not 0: "Quit" replaces "Info" |
| `d4`, `d5` | Addresses of the game's sprite 0 and sprite 1 data |
| `d6`, `a4`, `a5` | `LoadMusic` (`lion.s:1238`), `Ping` (`lion.s:1006`), base of the interrupt vectors |

The program keeps its own copies: `credits`, `difficulty`, `joystick`, `canQuit` (x_x_opt:0000A-00044).

**Out**: `d0` = answer, `d1` = `difficulty` 0..2, `d2` = `joystick`, as the program holds them (x_x_opt:005E0-00600). On leaving it
switches off the vertical-blank interrupt, and the bitplane, copper, blitter and sprite DMA (x_x_opt:005E8-005EE).

| Case | `d0` out |
|---|---|
| Main menu: Start game | 0 |
| Main menu: Introduction | 1 |
| Main menu: Quit (only when `d3` is not 0) | 2 |
| Continue: YES | 0 |
| Continue: NO, or time out | 1 |
| Game over | 0 |

**What `lion.s` does after the call** (`lion.s:1121-1227`). The three results are kept in a stack while it restarts its own
interrupts (`lion.s:1121-1139`).

1. `numLives` < 0 (continue or game over): `numLives` becomes 0 (`lion.s:1141-1144`). Then, in this order:
   - credits counter < 0 (it was 0 on entry: game over): run the program again with `numLives` = 0, which shows the main menu
     (`lion.s:1146-1147`);
   - `d0` not 0 (NO): the same, main menu (`lion.s:1149-1150`). The credit is lost;
   - else (YES): restore the memory saved before the call (`lion.s:1031-1040`, `lion.s:1152-1155`), restore the tune pointer, for
     the rider world with no
     monster set the map height to 20 (`lion.s:1161-1166`), call `SearchStartPoint`, start the tune: song 1 of the tune
     (`InitMusic1`) in the castle-flight world part 2, else song 0 (`lion.s:1170-1180`). Then the common end below.
   - The returned difficulty and joystick are ignored on this path: neither is stored (the store is at `lion.s:1182-1183`).
     `maxHitPoints`, `sword` and `amulett` are kept, no stage is loaded.
2. `numLives` >= 0: store `d1` in `difficulty` and `d2` in `sega` (`lion.s:1182-1183`), before the tests of `d0`.
   - `d0` = 1: play the intro, then rebuild the whole menu, main menu again (`lion.s:1185-1188`). The stored difficulty and
     joystick stay.
   - `d0` = 2: if the chip memory was not saved, back to the menu; else return -1 and the game quits (`lion.s:1191-1196`,
     `lion.s:346`).
   - `d0` = 0: new game (`lion.s:1201-1216`):

| Value | Normal | Hard (1) and Lionhard (2) |
|---|---|---|
| `hitPoints`, `maxHitPoints` | 4 | 3 |
| Credits counter of `lion.s` | 6 | 3 |
| `sword` | 1 | 1 |
| `amulett` | 0 | 0 |

   `scriptPointer` is set to the first script entry, `loadLevel` is set (`lion.s:1202-1209`).
3. Common end: `really_dead` set, `numCrystals` 0, `numLives` 2, `SetupWaves`, `FlipSprites`, return 0 (`lion.s:1218-1227`).

The hit points are filled again at the start of the stage (`lion.s:3410`). So there are 6 continues on Normal, 3 on Hard and
Lionhard: the screen shows the credits before the one it spends, 6 down to 1.
The game-over screen appears when the counter is 0 on entry.

### What the values change in the game

| Value | Where it acts |
|---|---|
| `difficulty` != 0 | Hard script macros (`lion.s:2334-2336`). Hard maps and enemy files `.HMA`, `.HGE` instead of `.MAP`, `.GEG`, except in world `FLUGSCHLOSS_WORLD` part 2 (`lion.s:2457-2461`). The same two files for the ship of the rider world (`lion.s:2502-2503`). The hit points and credits above |
| `difficulty` = 2 | The only test of the value 2: the strength of a sword hit, already multiplied by `sword`, is halved, rounded down (`lion.s:27537-27540`). The leg sweep (attack 4) skips both the sword multiplication and the halving (`lion.s:27534-27537`). See [hero-fight.md](hero-fight.md) |
| `sega` = 0 | The jump is the stick pushed up (`lion.s:26494-26495`, `lion.s:26503-26504`) |
| `sega` != 0 | The second button (bit 14 of `$DFF016`, pressed when 0) sets bit 6 of `joy` (`lion.s:26150-26154`). The jump needs that bit (`lion.s:26503-26507`). Stick up alone no longer jumps. Hanging on a rope, both the stick up and the second button climb (`lion.s:26491-26499`) |

### Hidden keys

The options program reads no key: it has no hidden combination. The game has one, and it works in the shipped game: kneel, press P,
hold CTRL and press HELP during the pause. It switches the cheat mode on or off, with a short earthquake (`lion.s:5806-5843`). The
flag
starts at 0 because `SPECIAL` is FALSE (`lion.s:5867-5871`), and a new game does not clear it. What it changes for this document:

| Key in cheat mode | Effect | Lines of `lion.s` |
|---|---|---|
| HELP | `sega` is inverted, 0 and $FFFF: one button, two buttons. The options screen then shows it | 5972-5976 |
| F1 to F10, 1 to 4 | Jump to stages 1 to 10, 11 to 14, with the same difficulty and credits | 5907-5948 |
| 5 | The end of the game, then the main menu | 5900-5905, 1019-1025 |
| Enter, Del, X | Switches of a value display that the shipped game does not contain: no effect but a redraw of the hearts | 5984-6002, 33020-33041 |

In cheat mode a death takes no life (`lion.s:4183`), so the continue screen does not come. The keys without cheat mode are P, ESC
(quit,
then the main menu) and I. The full list is in [game-loop.md](game-loop.md#keys).

## State

| Name (x_x_opt tsv) | Size | Content | Reset |
|---|---|---|---|
| `credits` | word | `d0` in. Test at x_x_opt:0008A: 0 game over, > 0 continue, < 0 main menu | at entry |
| `difficulty` | word | 0..2 | at entry from `d1` |
| `joystick` | word | 0 "1 Button", not 0 "2 Buttons" | at entry from `d2` |
| `musicNumber` | word | Sound test 0..8 | 1 at entry (x_x_opt:0007A), kept between the screens |
| last tune started (`$5C00A`) | word | -1 at entry (x_x_opt:00082) | at entry |
| `choice` | word | Cursor, index in the item list | main menu 1 (x_x_opt:000DE), options 0, continue 0 |
| previous choice (`$5BDD4`) | word | Item to redraw grey | same as `choice` at the start of a screen |
| `lastChoice` | word | Highest index of the cursor, first word of each item list | at each list drawn |
| `countdown` | word | Seconds of the continue, 20 at start (x_x_opt:00486) | |
| tick counter (`$5BDE2`) | word | Pairs of fields left in the current second, 25 at start (x_x_opt:004E6) | |
| `heroFrame` | word | Picture of the hero 0..6, 2 at start (x_x_opt:0047E) | |
| hero flag (`$5BFFC`) | word | -1: the interrupt draws the hero (x_x_opt:004B8). 0 else | 0 at entry |
| `canQuit` | word | `d3` | at entry |
| `frameCounter` | long | +1 at each vertical blank (x_x_opt:01056) | |

There is one bitmap. Drawing and display use the same buffer (x_x_opt:00FF4); the screen is blanked (bitplane DMA off) while a
screen is redrawn.

## Input

Only the joystick of port 2, read by `readJoystick` (x_x_opt:01170-011D0). No keyboard, no mouse, no second button.

| Bit of `d2` | Meaning, 1 = active | Source |
|---|---|---|
| 0 | Left | bit 9 of `JOY1DAT` |
| 1 | Right | bit 1 of `JOY1DAT` |
| 2 | Up | bit 8 xor bit 9 |
| 3 | Down | bit 0 xor bit 1 |
| 7 | Fire | bit 7 of the CIA port A, inverted |

All bits are 1 when pressed (x_x_opt:01176-011CE). The mapping of bits 0 and 1 to left and right is the
hardware's (bit 9 left, bit 1 right) and is confirmed by the handlers: bit 0 decreases the difficulty, bit 1 increases it
(x_x_opt:00370-003A2).

Rules common to all screens:

- The main loops read the stick every 2 fields (25 times a second), after two waits for the next field (x_x_opt:000EE-000F6,
  x_x_opt:002E0-002E8, x_x_opt:004EE-004F6). A press shorter than a sample can be missed.
- The cursor moves one item per press. After each move the program redraws the two items, plays the tune effect, then waits in a
  tight loop, without waiting for a field, until all four directions are released (x_x_opt:00722-00772). Fire is not part of that
  wait.
- The cursor moves up when bit 2 is set and the cursor is not on 0; otherwise it moves down when bit 3 is set and the cursor is not
  on
  `lastChoice` (x_x_opt:0015A-0019E). Left and right do nothing in a menu list.
- The effect of the tune, `Ping` (`lion.s:1006-1010`), plays sound effect -1 of the `options_ping` module, the "menu select" sound
  of [audio.md](audio.md), only if the current tune is that module. It is called after every cursor move, after a change of
  difficulty
  or joystick, and at each second of the continue. It is silent while a sound-test tune is loaded.
- Fire is a level: it is not edge-detected. A fire still held from the previous screen is read at the first sample. When fire is
  pressed the directions of the same sample are ignored.

## Screens

### Display and palettes

Each screen follows the same pattern; the numbers are fields (1/50 s).

1. Wait one field, bitplane DMA off, clear the bitmap, draw the pictures and texts (the screen is black meanwhile; the duration is
   the CPU time of the redraw, see Not established), wait one field, bitplane DMA on (x_x_opt:000AA-000CC).
2. Fade up, 15 fields (below). The cursor starts, the loop runs.
3. On a choice: fade down, 15 fields, then the next screen. Exception: "Done" in the options goes straight to the main menu, which
   starts with its own fade down (x_x_opt:00344).

**Fade step** (x_x_opt:02EF2-02F68). Once per field, right after the wait for it, each of the 16 or 32 colours of a shadow palette
moves by 1 toward the target in each of its three 4-bit components, independently, then all are written to the hardware. The loop
ends
with the step that reaches the target in every colour (x_x_opt:02F50-02F5E), so a fade lasts as many fields as the largest distance
of
a component, and 1 field when there is no distance. White (`$FFF`) is in every palette: a fade from black or to black is 15 fields.
Step k (1 to 15) of a fade up shows min(target, k) in each component; step k of a fade down shows max(0, start - k). The first
picture is step 1, one field after the start; the last is the target itself. `fadeUp16` and `fadeDown16` handle colours 0-15; the
`32`
versions also colours 16-31 (sprites). A fade up starts from black, a fade down from the shadow palette. Screens that follow a
screen
already faded down do a fade down again: 1 field, black.

Palettes, `$0RGB`, 4 bits each (x_x_opt:02F6A-02FD1):

| Palette | Colours |
|---|---|
| Menu (32), used by options, game over, continue | 0 `000`, 1 `FFF`, 2 `FE9`, 3 `FB6`, 4 `B74`, 5 `753`, 6 `532`, 7 `321`, 8 `888`, 9 `ACE`, 10 `820`, 11 `400`, 12 `C40`, 13 `5A4`, 14 `582`, 15 `461`; 16 `333`, 17 `8B8`, 18 `676`, 19 `343`, 20 `556`, 21 `225`, 22 `113`, 23 `A60`, 24 `EC0`, 25 `520`, 26 `844`, 27 `ADA`, 28 `000`, 29 `CCC`, 30 `A66`, 31 `889` |
| Title (16), main menu | 0-8 as the menu palette; 9 `ACE`, 10 `CC9`, 11 `9A8`, 12 `698`, 13 `477`, 14 `256`, 15 `135` |
| Info (first 4 of 16) | 0 `000`, 1 `888`, 2 `ACE`, 3 `FFF` |

The info screen fades 16 colours but the table has 4: the 12 other words are read from the first bytes of the background picture
that follows in the file (x_x_opt:02FCA-02FD1); they are 0 in the shipped file, so colours 4-15 are black there.

The text colour numbers below are palette indices. On the menu palette: 1 white, 8 grey, 9 light blue. On the info palette: 1 grey,
2 light blue, 3 white.

### Pictures and their positions

All positions are in pixels of the 640 x 344 bitmap, x to the right, y downwards, top left corner (offsets from
x_x_opt:00E34-00EEA, source pictures in `original/programs/x_x_opt/`).

| Picture | Source | Drawn at | Drawn size | Used in |
|---|---|---|---|---|
| Background (frame) | 240 x 141, 4 planes | (80, 62) | 480 x 282: every pixel twice across, every line twice | main menu, options, game over, continue |
| Emblem (crown) | 96 x 50, 4 planes | (224, 10) | 192 x 100, doubled the same way | options, game over, continue |
| Title (logo) | 192 x 66, 4 planes | (224, 44) | 192 x 66, copied as is | main menu |
| Hero, 7 pictures | 64 x 63, hardware sprites | (272, 124), measured | 128 x 126 | continue only |

The emblem and the title are copied over the background as opaque rectangles (colour 0 is black). Order: background, then emblem or
title, then the texts. The info screens have no picture.

The hero is made of 8 sprites in 4 attached pairs, each 16 sprite pixels wide, at horizontal start 264, 280, 296 and 312 (in the
units of the sprite hardware, 1 unit = 1 low-resolution pixel = 2 pixels of the bitmap) and vertical start 110 for 63 lines
(x_x_opt:00602-0065A). The screen window starts at horizontal 129 and vertical 48 (x_x_opt:01130-01144). So a sprite pixel is 2 x 2
bitmap pixels: top = (110 - 48) x 2 = 124. The registers give left = (264 - 129) x 2 = 270, but a sprite shows 1 low-resolution
pixel
further right than the window, as measured on the panel of the game ([hud-text.md](hud-text.md#the-panel-sprites)): 272. The sprite
hardware uses colours 17-31 of the menu
palette. Each picture is 2080 bytes, in the order of `heroFrame`.

### Text items

Each screen has a list: first word = highest cursor index, then items of 10 bytes: x, y, colour (words), address of a zero-ended
text;
the list ends with a negative x (x_x_opt:00774-00792). `x` and `y` are the top left of a box 22 lines high. The cursor can only go
on items 0..`lastChoice`; later items are labels. At the start of a screen every item is drawn with the colour of the list; on a
cursor
move the old item is redrawn in colour 8, the new one in colour 1 (x_x_opt:00722-0075A).

**Main menu** (`lastChoice` 3; x_x_opt:00CB4-00D56):

| Index | Text | x | y | Colour at start | On fire |
|---|---|---|---|---|---|
| 0 | Start game | 260 | 130 | 8 | answer 0 |
| 1 | Options | 278 | 165 | 1 (cursor starts here) | options screen |
| 2 | Introduction | 250 | 200 | 8 | answer 1 |
| 3 | Quit if `canQuit` is not 0, else Info | 296 | 250 | 8 | answer 2, else the info screens |

**Options** (`lastChoice` 3; x_x_opt:00D58-00DB8):

| Index | Text | x | y | Colour at start |
|---|---|---|---|---|
| 0 | Difficulty | 208 | 140 | 1 (cursor starts here) |
| 1 | Joystick | 208 | 175 | 8 |
| 2 | Soundtest | 208 | 210 | 8 |
| 3 | Done | 292 | 254 | 8 |
| label | OPTIONS | 266 | 108 | 1 |

Values, drawn with colour 9 (x_x_opt:006AE-00722): difficulty at (333, 140): "Normal  ", "Hard     ", "Lionhard" (the padding
blanks the
longer word); joystick at (333, 175): "1 Button " or "2 Buttons"; sound test at (333, 210): "Music 0N", N the tune number 0..8,
followed
by a blank. Each value is drawn as an opaque box, so the old one is replaced.

**Continue** (`lastChoice` 1; x_x_opt:00DBA-00E13), with palette of 32 colours:

| Index | Text | x | y | Colour at start |
|---|---|---|---|---|
| 0 | YES | 208 | 200 | 1 (cursor) |
| 1 | NO | 400 | 200 | 8 |
| label | CONTINUE ? | 246 | 110 | 1 |
| label | CREDITS: n, n = credits on entry, one digit | 260 | 254 | 9 |
| counter | (NN), two digits with a leading zero | 300 | 130 | 1 |

The counter is erased with five blanks at the same place (x_x_opt:00698). Here left selects YES and right selects NO: the stick bits
are shifted by 2 before the cursor code, so left acts as "up" and right as "down" (x_x_opt:00502). Up and down do nothing.

**Game over** (x_x_opt:00794): the text "GAME OVER !" at (235, 175), colour 1; background and emblem, menu palette.

**Info** (x_x_opt:007AE-00CB3). Shown only when `canQuit` is 0. Two pages, wording in `original/programs/texts.tsv`.
Page 1: title "INFO" at (292, 0) colour 2; 13 lines at x = 0, y = 30, 52, ... 294 (step 22), colour 1; ">MORE<" at (280, 320)
colour 3.
Page 2: 9 lines at x = 0, y = 8, 30, 52, 96, 118, 140, 162, 184, 206, colour 1; ">RETURN<" at (270, 290) colour 3.

### Text drawing

`drawText(x, y, colour, text)` (x_x_opt:00F0C-00FF2) uses the large font (22 lines per glyph, 76 glyphs, see
[../formats/pictures.md](../formats/pictures.md); glyph data at x_x_opt:0134A, one 32-bit row per line, 88 bytes per glyph, left
aligned).

1. A mask of 22 lines x 640 pixels (1 bit per pixel) is cleared. The text is drawn in it by `printText` (x_x_opt:011D2) starting at
   bit `x mod 16` of the first 16-bit word.
2. Characters: code 0 ends. Code 32 advances 10 pixels. Codes below 32 (except 13) and from 128 up are skipped without advance. The
   code - 32 indexes the table at x_x_opt:01232; the entry is a glyph number 0..75 or 255 (no glyph: skipped without advance).
   Glyph order: A-Z 0-25, a-z 26-51, 0-9 52-61, `,` `.` `:` `?` `!` `/` `(` `)` `+` `&` `-` `<` `>` and the apostrophe 62-75. The
   backquote
   maps to the apostrophe. A glyph is OR-ed at the current position, then the position advances by `fontWidths[glyph]`
   (x_x_opt:012FE, table below, not the width of the ink). Code 13 (new line, 23 lines down) is coded but no text of the program
   uses it.
3. `words` = (end position + 14) div 16, where `end position` is `x mod 16` plus the advances. The rectangle `words` x 16 pixels wide,
   22
   lines high, is written at the word of the screen that contains `x` (byte offset (x div 16) x 2). When `end position mod 16` is
   1, the last pixel column is outside the rectangle.
4. For each of the 4 bitplanes in turn, plane k gets the mask if bit k of the colour is 1, else zeros. So the rectangle is
   replaced: opaque, background colour 0, ink in the colour index. A text never blends with the picture below it. The constant that
   stands for the zeros is loaded by the program (x_x_opt:00FB8). No box of the five screens touches a coloured pixel of the frame,
   the
   emblem or the title (computed from the pictures and the widths), so the black boxes cannot be seen.

Advance of each glyph in pixels (x_x_opt:012FE):

| Glyphs | Advances |
|---|---|
| A to J (0-9) | 21 17 16 19 16 15 17 19 8 10 |
| K to T (10-19) | 17 15 24 19 19 16 19 16 12 16 |
| U to Z, a to d (20-29) | 19 21 26 16 20 13 13 14 11 14 |
| e to n (30-39) | 11 9 13 16 8 8 15 8 24 16 |
| o to x (40-49) | 12 14 14 11 9 9 15 15 16 12 |
| y, z, 0 to 7 (50-59) | 15 11 14 10 12 12 15 12 13 12 |
| 8, 9, `,` `.` `:` `?` `!` `/` `(` `)` (60-69) | 12 13 8 8 8 13 10 11 8 8 |
| `+` `&` `-` `<` `>` apostrophe (70-75) | 9 21 7 6 6 6 |

### Main menu (x_x_opt:00098-00156)

Entry: the tune of the module (`LoadMusic` with 0, which restarts the sound module and stops a sound-test tune), fade down, draw
(background, title, items), fade up (title palette), cursor on 1. Loop: 2 fields, read; fire: fade down, then the table above;
else move the cursor. Quit and Info replace each other; Info goes to the info pages and back to the main menu.

Info pages (x_x_opt:001EC-0028A): fade down, redraw, fade up (info palette). The loops here do not wait for fields. Wait until fire
is released, then
until it is pressed, fade down; same for the second page, then fade down and the main menu.

### Options (x_x_opt:0028C-00470)

Entry: redraw as above, the three values drawn, fade up (menu palette), `choice` = 0. Loop of 2 fields + read:

1. Fire: on item 3 go to the main menu; on item 2 start the sound test tune; on items 0 and 1 nothing (the loop continues).
2. Otherwise, if `choice` <= 2: left calls the left handler of the item, then right the right handler (x_x_opt:00358-00368:
   difficulty left/right, joystick toggle for both, music left/right).
3. Then the cursor code (items 0-3).

A handler leaves the stick value at 0 (after its release wait, or after the drawing of the number), so at most one of these actions
is done per pass: after a left nothing else, after a right no cursor move.

| Handler | Rule |
|---|---|
| Difficulty left | -1, wraps from 0 to 2 |
| Difficulty right | +1, wraps from 2 to 0 |
| Joystick, either | `joystick` xor 1 |
| Music left | If 0: nothing. Else -1 |
| Music right | If 8: nothing. Else +1 |

After the first three, the value is redrawn, the tune effect plays, then the program waits one field at a time until all four
directions are released, then one more field (x_x_opt:003F4-0040E). When the limit of the sound test is hit, the same wait is
done, the effect plays too (the jump to x_x_opt:003F4 is taken for the limits), nothing changes. A change of the sound-test number
does not play the effect: it redraws the number then waits 5 fields (x_x_opt:003D4-003F2) and returns to the loop, so a held stick
repeats at every 7 fields (5 + 2), the first step with no delay.

**Sound test** (x_x_opt:00410-0046A): fire on item 2 with the number N:

- N not 0 and different from the last tune started: draw "Loading .." at (333, 210) colour 9, call `LoadMusic(N)`, draw "Music 0N"
  again,
  remember N as the last tune started.
- N = 0, or N equal to the last tune started: call `LoadMusic(N)` only. N = 0 gives back the module's own tune (the menu sound).
  The same N again restarts that tune from the start.
- `LoadMusic` (`lion.s:1238-1281`): sound off; N = 0: module `options_ping` current again (`lion.s:1273-1277`); N equal to the tune
  loaded: just restarts it (`lion.s:1247-1248`); else load `N_x.MUS` (N = 1..8, `lion.s:3181-3188`) from the disk of the table
  2, 2, 3, 3, 4, 4, 3, 2 (`lion.s:1283`; irrelevant for a port with all files on hand), unpack, start song 0.
- Then the loop continues at once, with no release wait. Fire held down repeats the call every 2 fields: the tune restarts each
  time.

### Continue (x_x_opt:0046E-005DF)

Entry: colours 16-31 are set black; `heroFrame` = 2; `countdown` = 20; the digit of the credits is written into the text; clear,
background, emblem, items, "(20)"; hero flag on; wait one field; bitplane and sprite DMA on; fade up 32 colours (15 fields); cursor
YES; tick counter 25.

Loop, one pass = 2 fields:

1. Read. If fire: go to the answer (below). The fire is tested before the cursor and the countdown, without waiting for a release: a
   button held since the game answers YES in the first pass, 2 fields after the fade.
2. Move the cursor (left/right as above).
3. Decrease the tick counter; while it is >= 0 go back to the loop. When it becomes -1: play the tune effect, decrease
   `countdown`; if it is now < 0, time out (answer NO); else add 25 to the tick counter (so it becomes 24) and redraw the counter.

Timing: the first second has 26 passes = 52 fields, every next second 25 passes = 50 fields. "(19)" appears at field 52, "(00)"
from field 1002, and the time out comes at field 1052 (21.04 s after the loop starts at the 50 Hz of the original), with the effect.
Only one thing pauses it: the release wait of a cursor move. It lasts while any direction is held after a move, and then the pass
goes on. A stick held without a move (up, down, or towards the item already selected) does not pause it. The countdown starts after
the fade up.

Answer (x_x_opt:00538-005CC): fire with the cursor on YES, YES. Fire with the cursor on NO, NO. Time out, NO. In each case: erase
the
counter; set the cursor on the answer (previous = the item that was selected, then the cursor drawn again, with the effect); then
the
animation of the hero: each picture is held 6 fields.

| Answer | Pictures after the first 6 fields of picture 2 |
|---|---|
| YES | 1, 0 (6 fields each). Then picture 0 is held |
| NO | 3, 4, 5, 6 (6 fields each). Then picture 6 is held |

Then 51 fields more, fade down 32 colours (15), one field, return (x_x_opt:005B8-005CC, x_x_opt:005E0). From the answer to the
return: YES
85 fields (18 + 51 + 15 + 1), NO 97 fields (30 + 51 + 15 + 1), plus the release wait of the cursor drawing. The pictures: 2
kneeling, 0 standing with the sword up, 6 lying.
A change of `heroFrame` is seen by the sprite hardware at the next field (the interrupt sets the pointers).

### Game over (x_x_opt:001A0-001EA)

Draw (background, emblem, text), fade up (menu palette), wait for fire pressed (loop without field waits), fade down, return 0.
A fire held from the game ends it as soon as the fade up is over.

## Edge cases

- **Fire held from the previous screen.** Fire is a level and no screen waits for its release before the first sample, except the
  two info pages (they wait for release, then for a press). This includes the intro left with the button. Returning to the main
  menu with fire held selects "Options" at
  once; on the continue screen a held fire answers YES at the first sample (the cursor starts on YES).
- **Hold at a limit.** At the end of the difficulty list the wrap is immediate. At a limit of the sound test the effect plays and
  the
  program waits for the stick to be released.
- **Same tune twice.** `$5C00A` is not updated when N = 0 is chosen. After tune 3, then 0, then 3 again, the program takes the
  "same as before" branch, shows no "Loading" text, and `LoadMusic` loads the file anyway because `currMusic` was cleared.
- **Cursor lock.** A direction held keeps the program in the release wait, fire does not; on the continue screen this stops the
  countdown.
- **`sega` = $FFFF.** Set by the key HELP in the cheat mode of the game (`lion.s:5975`): the menu shows "2 Buttons" but the toggle
  (`joystick` xor 1) gives $FFFE, again not 0: the display never goes back to "1 Button" from the menu. Normal play has only 0 and
  1.
- **Difficulty without limits.** The value comes from `lion.s` unchecked; 0..2 only through the menu.
- **Two directions.** Left and right are tested before up and down in the options, and win on a diagonal. The cursor code tests up
  before down; on the continue screen left before right.
- **Protection** (not needed by a port): each clear of the screen computes a checksum of x_x_opt:00000-0944F and compares it with
  the
  first constant of `lion.s:1114`; if it differs, the address of `Ping` is lowered by 4 (x_x_opt:00EFE-00F0A). A second copy of the
  check (x_x_opt:08AC0) runs at the end of each fade (x_x_opt:02F62); if it fails, the fade never ends. The shipped file passes: the
  checksum, computed here over its 9492 longs, is equal to the constant.
- **Disk icon.** Shown by the floppy version while a tune is read. Not in the remake: [hud-text.md](hud-text.md#disk-icon).
- **Info palette.** Reads 12 words after the table; harmless as said.
- **Continue and difficulty.** A change of difficulty is possible only before a new game; the continue returns the values unchanged
  and
  `lion.s` ignores them.

## Hardware, and the portable equivalent

The screen is 640 pixels (high resolution) by 344 lines (interlaced: two fields of 172 lines), 4 bitplanes, 16 colours, plus the
hardware sprites on the continue screen (x_x_opt:0112A-0116E, x_x_opt:0100C):

| Register | Value | Meaning |
|---|---|---|
| Window start | vertical 48, horizontal 129 | first line and pixel shown |
| Window stop | vertical 48 + 172 = 220, horizontal 449 | 320 low-resolution = 640 high-resolution pixels |
| Mode | high resolution, 4 planes, interlace on | |
| Row layout | 4 planes interleaved by row, 80 bytes per plane row, 320 bytes per row | pixel (x, y) is bit 7 - (x mod 8) of byte `y x 320 + plane x 80 + x div 8` |
| Modulo | 560 | in a field, every second row is skipped |

Fields: at each vertical blank the interrupt (x_x_opt:01056-010D4) points the four planes at the bitmap, plus 320 bytes (one row)
when the
long-frame flag of the hardware is 0, that is, one field shows the even rows and the other the odd rows. The interrupt also sets
the sprite pointers: the continue screen draws the hero (x_x_opt:0109A), the other screens give sprites 0 and 1 the data of the
game (`d4`, `d5`) and sprites 2-7 an empty sprite (x_x_opt:010A0-010C2).

**Portable equivalent**: draw the bitmap as a progressive image of 640 x 344, 16 or 32 palette entries of 12 bits (each component
x 17 gives 8 bits). Nothing in the program changes between the two fields except the choice of rows, so an interlaced display
adds nothing but flicker; do not emulate it. Show a pixel of the bitmap as one pixel; on a PAL monitor it was close to square
(inference from the 4:3 picture of 320 x 256 low-resolution pixels; not measured here). Draw the hero as 128 x 126 pixels (every
sprite
pixel twice, every sprite line twice) at (272, 124) over the bitmap, on top of it, with colour 0 of the sprite transparent.
Redraw the bitmap with the same opaque rectangles as above, not by alpha blending. The captured screenshots
`original/screenshots/menu.png` and `menu_options.png` are 720 x 568 with the 640 x 344 bitmap at offset (40, 112): "Options" at
(278, 165) starts at (318, 277) there, "OPTIONS" at 306 = 266 + 40, the values at 373 = 333 + 40, the emblem at y 122 = 10 + 112,
the
logo at y 156 = 44 + 112, as computed.

## Display between steps

All menu logic runs once per field (50 per second) at the original pace: samples every 2 fields, the repeat of the sound test every
7,
the countdown, the hero pictures every 6, the fades one step per field. In the modern mode these stay on the 50 Hz steps
(DEVIATIONS.md). A
modern display may show the fade colour between two steps, but the pictures of the hero, the cursor colours and the texts change
only at the steps; nothing moves in the menu, so there is nothing to interpolate. Not drawn in between: appearing and disappearing
of
a screen (the black redraw), the change of the countdown digits, the jump of the cursor.

## Checked on the recordings

`media/videos/continue_yes.avi` and `continue_no.avi`, video frames from 0.

| Seen | Rule |
|---|---|
| Hero at x 272, y 124 of the bitmap, from the ink of the hero and of the frame | 272, not the 270 of the registers |
| Counter changes 50 frames apart (33, 83) | 50 fields |
| YES: last picture of the hero at 283, fade from 340, black at 353 | 12, 69 and 84 fields after the answer, at about 271 |
| NO: last picture at 127, fade from 183, black at 195 | 24, 81 and 96 fields after the answer, at about 102 |
| YES: the hero stands up with his sword raised. NO: he falls and lies | Pictures 0 and 6 |

## Not established

| Point | What would settle it |
|---|---|
| Duration of the black redraw between a fade down and the next fade up: the time of the processor for the clear, the checksum, the doubling of the background and the texts. The last step of every fade is also late by the time of one checksum (9492 longs, x_x_opt:02F62) | Frame count of a capture of a screen change. One change, from the continue screen to the main menu, shows 35 black video frames (`media/videos/continue_no.avi`, 195 to 229). A port needs no such wait |
| Contents and meaning of the `.MUS` files 1-8 | [audio.md](audio.md) |
