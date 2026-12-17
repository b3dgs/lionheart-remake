# Audio: music player, sound effects, timing

Line numbers are those of `sources/lion.s`. Addresses such as `19C14` are offsets in
saplayer_lionheart.s (names in symbols.tsv). Offsets of
records (`$80` and so on) are hexadecimal; values are decimal unless a mask. The player is the shipped binary, not the lost
source.

## Scope

Covered: the timer interrupt and the music tick (32395-32506, the keyboard only in a few lines), `PlayFX` and the effect tables
(32507-32714) with the lines that call each effect, the whole Sonic Arranger player, which music starts when, stop, filter. The
module layout is in [formats/mus.md](../formats/mus.md) and asm/recovered/README.md; this document
gives what the player does with each field. Not covered: the exact condition of each call of an effect (it belongs to the object
and hero specs), the moments at which the intro and extro call the music ([cinematics.md](cinematics.md)), the sound test of the
options ([menu.md](menu.md)).

The audio is judged by ear (DEVIATIONS.md). It does not depend on the display rate: the music has its own
clock (below), so both display modes of the remake play the same sound.

## Words used

- **Tick**: one call of the player, driven by a hardware timer, 49.53 per second. It is not the 50 Hz game step.
- **Row**: one line of a pattern. A row lasts `speed` ticks. A pattern has `rows` rows (16 in every song).
- **Voice**: one of the four sound channels of the Amiga chip (Paula), 0 to 3. Each plays 8-bit signed samples.
- **Instrument**: 152-byte record of the module. Type 0 plays a recorded **sample**; any other type plays a 128-byte **waveform**
  that the player can change while it plays (a **synthetic** instrument).
- Sound effects are instruments of the module of the stage, played on voice 3.

## Inventory of what the player can do

Listed first, so that nothing is forgotten. "Used" comes from a scan of the 12 different modules: 1_x to 8_x, 1_e (6_e is the same
file), `x_6` (intro), `x_4` (extro) and `options_ping`. The rows are those that the songs of each module can reach: positions
`first` to `last`, 16 rows, or fewer when a row effect D ends the pattern. Counts of instruments are for the 13 files, so those of
1_e count twice.

What a port must support to play everything: note effects 0 with a value, 1, C, D, F; note 127; both transpositions; the three
loop modes of a sample; synthetic waveforms with effects 1, 4 and 5; vibrato; volume table without loop; fine tuning; portamento
of the instrument (one case). The rest of this section's lists is in the code but in no module.

### Note effects (row effect nibble, 16 values; table at `19EAC`)

| No | Action | Section | Used by the data |
|---|---|---|---|
| 0 | With value 0: nothing. With a value: chord, see U3 | U3 | 4 rows (2_x song 0: 2 rows, 1_e song 0: 2 rows) |
| 1 | Pitch slide, signed value | E1 | 1_x, 4_x, 6_x, 8_x, 1_e, x_4, x_6 |
| 2 | Position in the volume table | E2 | no |
| 3 | Nothing | | no |
| 4 | Vibrato: only clears the vibrato delay (bug) | E4 | no |
| 5 | Stores a value nobody reads | E5 | no |
| 6 | Master volume | E6 | no |
| 7 | Portamento speed | E7 | no |
| 8 | Portamento off | E8 | no |
| 9 | Rows per pattern | E9 | no |
| A | Volume slide, signed value | EA | no |
| B | Jump to a position | EB | no |
| C | Volume of the voice | EC | every module |
| D | End the pattern | ED | 1_x, 4_x, 7_x, 8_x, 1_e, x_4 (always value 0) |
| E | Audio filter | EE | x_6 only: 2 rows, value 1 (off, as it already is) |
| F | Speed | EF | every module except options_ping |

### Row flags and note codes

| Item | Where | Used |
|---|---|---|
| Arpeggio selector 1-3 (bits 12-13 of the row's low word) | U3 | no (selector is 0 everywhere) |
| Flag "no note transposition" (bit 14) | N3 | no |
| Flag "no instrument transposition" (bit 15) | N3 | no |
| Note 0 (no note), with or without instrument | N1 | yes; instrument alone: no |
| Note 127: silence the voice | N2, Silence | 1_x (1 row), 6_x (144), x_4 (6) |
| Note 128: nothing, and sustain trigger | N2, U12 | no |
| Position transposition (note: low byte, instrument: high byte) | N3 | yes |

### Instrument features

| Feature | Fields | Section | Used |
|---|---|---|---|
| Sample, with one of three loop modes | `$02-$06` | S1 | yes |
| Synthetic waveform | `$02`, `$04` | S2 | 36 instruments |
| Volume, fine tuning | `$10`, `$12` | I1 | yes; fine tuning on 7; volume above 64 on 2 (3_x, see Edge cases) |
| Portamento | `$14` | U5 | 3_x instrument 7 only (speed 37) |
| Vibrato | `$16-$1A` | U6 | 34 instruments |
| Pitch table | `$1C-$22` | U7 | no instrument |
| Volume table | `$24-$2A` | U12 | 34 instruments, all with loop length 0 (hold the last value, or end if it is 0) |
| Sustain | `$2C`, `$2E` | U12 | no (needs note 128) |
| Synthetic effect, 17 kinds | `$40-$48` | Y1-Y17 | kinds 1, 4, 5 |
| Three arpeggio tables | `$4A-$79` | U3 | no |

### Synthetic effects (instrument field `$42`; table at `1A4F8`)

| No | Name used here | Address | Used |
|---|---|---|---|
| 0 | none | `1AACC` | 17 instruments |
| 1 | Negate one byte per step | `1A550` | 13 |
| 2 | Split morph of the waveform | `1A560` | no |
| 3 | Add a constant to a range | `1A628` | no |
| 4 | Rotate a range | `1A676` | 5 |
| 5 | Add a second waveform to a range | `1A698` | 1 |
| 6 | Restore one byte, negate the next | `1A704` | no |
| 7 | Add a moving value of a second waveform | `1A73A` | no |
| 8 | Like 7, then negate one byte | `1A7A4` | no |
| 9 | Morph towards a second waveform, once | `1A802` | no |
| 10 | Pitch slide, fixed number of steps | `1A904` | no |
| 11 | Triangle bounce of a range | `1A920` | no |
| 12 | Noise on one byte | `1A9C2` | no |
| 13 | Smooth a range, fixed threshold | `1AA02` | no |
| 14 | Smooth a range, threshold from a waveform | `1AA54` | no |
| 15 | Morph back and forth between two waveforms | `1A7D0` | no |
| 16 | Noise on a whole range | `1A9D6` | no |
| 17 | Repeating pitch sweep | `1A8D6` | no |

Check: the jump tables have 16 entries (`19EAC`, note effects 0-F) and 18 entries (`1A4F8`, index 0 and 1-17). Every entry points
to a routine described below: note effects at `19EF6`-`19FC8`, synthetic effects at the addresses above (index 0 and out-of-range
values 18 and more do nothing, see Y0). No module of the game, the intro, the extro or the options needs the unused ones.

## State

### In the game (lion.s)

| Name | Line | Size | Meaning | Initial | Reset |
|---|---|---|---|---|---|
| `timer_counter` | 32499 | word | Timer interrupts since the last clear. Wraps at 65536. Intro and extro wait on it | 0 | cleared before the intro (779) and the extro (923) |
| `playMusic` | 6037 | word | Non-zero: the tick may call the player | -1 | only the debug key M (6013) |
| `musicReady` | 2864 | byte | Non-zero: a module is loaded and started | 0 | set by `InitMusic*`, cleared by loads and stops |
| `playFX` | 32490 | byte | Bit 0: an effect waits to be started | 0 | cleared when the tick starts it |
| `fxPri` | 32491 | byte | Priority of the last accepted effect | 0 | never reset |
| `fxFreq` / `fxPos` | 32493-32494 | bytes | Note and instrument of the waiting effect | 0 | |
| `fxChannel` | 32496 | long | Voice used by effects: 3 | 3 | constant |
| `fxLock` | 32497 | long | Rows of voice 3 to skip, low word used | 5 | set by `PlayFX` |
| `stillLock` | 32504 | signed byte | Ticks during which a lower priority is refused | 0 | counts down in the tick |
| `currFX` | 6072 | word | Debug: effect number of the test key | 0 | |

### In the player (chip data, lion.s:34556-34593; addresses `7E314` and after)

| Name (source label) | Size | Meaning |
|---|---|---|
| speed (`l0618`), rows (`l061A`), first (`l061C`), last (`l061E`), loop (`l0620`), tempo (`l0622`) | words | The song record |
| flags[4] (`l0628`-`l062B`) | bytes | Voice started a sample on the last tick: loop pointer still to write |
| skip[4] (`l0634`, `l0636`, `l0638`, `l063A`) | words | Rows to ignore per voice |
| tickInRow (`l063C`) | word | Ticks counted in the current row |
| rowInPattern (`l063E`) | word | Row counter of the pattern |
| position (`l0640`, also `patternPos`) | word | Index in the position table. The extro reads it (lion.s:968) |
| transposition[4] (`l0642`) | words | Of the current pattern, per voice |
| rowPointer[4] (`l064A`) | longs | Address of the current row per voice |
| rowData[4] (`l065A`) | longs | The current row per voice: note, instrument, flags and effect, value |
| dmaPending (`l066A`) | word | Value to write to the DMA control after the update |
| songPlaying (`1ABB8`) | word | 0 stopped, -1 playing |
| masterVolume (`1ABBA`) | word | 0 to 63, set to 63 by every start |
| voiceFlag[4] (`1ABB0`-`1ABB6`) | words | 1 for each voice. No code changes them: all four voices are always on |
| silent buffer (`l03F4`) | 8 bytes | Zeros. Played by a voice that is silenced |
| sample table (`l0418`) | 128 longs | Start address of each sample of the module |
| module pointers (`l03FC`-`l0414`) | longs | Songs, positions, rows, instruments, waveforms, pitch tables, volume tables |

`SA_Init` (`1990C`-`199A4`) turns the eight offsets of the module header into these pointers and builds the sample table: the
sample block has a count, then one length per sample, then the data; entry i is the address of sample i, entry i+1 follows the
length of i. The table is not cleared first: entries above the count keep the addresses of the module loaded before.

### Channel record (206 bytes per voice, `7E314`, `7E3E2`, `7E4B0`, `7E57E`)

| Offset | Size | Name | Meaning |
|---|---|---|---|
| `00`-`7F` | 128 bytes | buffer | Waveform that Paula plays for a synthetic instrument. The player edits it in place |
| `80` | word | note | Note index of the current note, after transposition |
| `82` | word | prevNote | Note index of the note before. Set equal to `note` when it was 0 |
| `84` | word | fineTune | Signed. Subtracted from the period. Set to the instrument's tuning, changed by slides |
| `86` | word | slide | Signed per-tick change of `fineTune` (effect 1) |
| `88` | word | instrNo | Number of the instrument, from 1 |
| `8A` | long | instr | Address of the instrument, 0 for none |
| `8E` | word | volume | 0 to 64, except between the start of an instrument whose field `$10` is larger and the end of its first update (U13) |
| `90` | word | volSlide | Signed per-tick change of the volume (effect A) |
| `92` | word | vibPos | Position in the sine table, 0 to 255 |
| `94` | word | vibDelay | Ticks before the vibrato starts. Its low byte `$FF` means no vibrato |
| `96`, `98` | words | | Vibrato copies. Written, never read (bug, see E4) |
| `9A` | word | porta | Portamento speed, 0 off |
| `9C` | word | portaPeriod | Current period of the slide, 0 none |
| `9E` | word | volPos | Position in the volume table |
| `A0` | word | sustainCount | Sustain wait counter |
| `A2` | word | volCount | Ticks before the volume table moves on |
| `A4` | word | pitchPos | Position in the pitch table |
| `A6` | word | pitchCount | Ticks before the pitch table moves on |
| `A8` | word | synthPos | Position of the synthetic effect |
| `AA` | word | synthAux | Second counter of the synthetic effect |
| `AC` | word | synthCount | Ticks before the synthetic effect runs |
| `AE` | word | arpPos | Position in the arpeggio table |
| `B0` | word | chordPhase | 0, 1 or 2: phase of the chord (effect 0 with a value) |
| `B2` | word | meter | Level shown by a volume meter. No reader in `lion.s`, the player or the intro, extro and options programs |
| `B4`-`B5` | word | flags | Byte `B5`: bit 0 voice ended, bit 1 morph reached (Y9, Y15), bit 2 split ended (Y2), bit 3 direction (Y15) |
| `B6` | word | dmaBit | 1, 2, 4 or 8: the voice's bit in the DMA control |
| `B8` | word | length | Words given to Paula at the start |
| `BA` | word | type | Type of the current instrument, 0 sample |
| `BC` | long | base | Address of the sample or waveform |
| `C0` | long | | Cleared when a waveform starts, never read |

## Constants and tables

### Timer

| Constant | Value | Source |
|---|---|---|
| Timer A latch | 14320 (`$37F0`): low byte `$F0`, high byte `$37` | 6077-6078 |
| Interrupt mask written | timer A and keyboard bits | 6079 |
| Control | start, load at once, repeat, count the CIA clock | 6080 |
| Interrupt vector | `$68` (level 2); copper uses `$6C` | 303-304, 847-848 |
| CIA clock (PAL) | 3,546,895 / 5 = 709,379 Hz | hardware |
| Period of the tick | 14,320 + 1 = 14,321 clocks: a repeating CIA timer also counts the step through 0 | hardware |
| Tick rate | 709,379 / 14,321 = **49.534 Hz**, 20.188 ms | computed |

The tick rate is the same for the whole game: the player's own tempo field (always 50) only programs a different timer (CIA B
timer B, `19B0E`), whose interrupt server is never installed. `InitTimer` is run again at the end of a load from hard disk
(2948-2962), so the phase of the tick restarts there. A game started from its floppies skips that call.

### Periods (`FreqTable`, lion.s:34518-34531; index 0 to 109, decimal)

```
  0:     0 13696 12928 12192 11520 10848 10240  9664  9120  8608
 10:  8128  7680  7248  6848  6464  6096  5760  5424  5120  4832
 20:  4560  4304  4064  3840  3624  3424  3232  3048  2880  2712
 30:  2560  2416  2280  2152  2032  1920  1812  1712  1616  1524
 40:  1440  1356  1280  1208  1140  1076  1016   960   906   856
 50:   808   762   720   678   640   604   570   538   508   480
 60:   453   428   404   381   360   339   320   302   285   269
 70:   254   240   226   214   202   190   180   170   160   151
 80:   143   135   127   120   113   107   101    95    90    85
 90:    80    75    71    67    63    60    56    53    50    47
100:    45    42    40    37    35    33    31    30    28 65535
```

An index above 109 reads the sine table that follows in memory, as words. The notes of the data stay below 110.

### Vibrato table (`l17F0`, lion.s:34533-34554; 256 signed bytes)

```
  0:    0    3    6    9   12   16   19   22   25   28   31   34   37   40   43   46
 16:   49   52   54   57   60   63   66   68   71   73   76   78   81   83   86   88
 32:   90   92   94   96   98  100  102  104  106  108  109  111  112  114  115  116
 48:  118  119  120  121  122  123  123  124  125  125  126  126  126  127  127  127
 64:  127  127  127  127  126  126  125  125  124  124  123  122  121  120  119  118
 80:  117  116  114  113  112  110  108  107  105  103  101   99   97   95   93   91
 96:   89   87   84   82   80   77   75   72   69   67   64   61   59   56   53   50
112:   47   44   41   39   36   32   29   26   23   20   17   14   11    8    5    2
128:   -1   -4   -7  -10  -14  -17  -20  -23  -26  -29  -32  -35  -38  -41  -44  -47
144:  -50  -53  -55  -58  -61  -64  -66  -69  -72  -74  -77  -79  -82  -84  -86  -88
160:  -91  -93  -95  -97  -99 -101 -103 -104 -106 -108 -109 -111 -112 -114 -115 -116
176: -118 -119 -120 -121 -122 -122 -123 -124 -124 -125 -125 -126 -126 -126 -126 -126
192: -126 -126 -126 -126 -126 -125 -125 -124 -124 -123 -122 -121 -120 -119 -118 -117
208: -116 -115 -113 -112 -110 -109 -107 -105 -104 -102 -100  -98  -96  -94  -92  -90
224:  -87  -85  -83  -80  -78  -75  -73  -70  -68  -65  -62  -60  -57  -54  -51  -48
240:  -45  -42  -39  -37  -34  -30  -27  -24  -21  -18  -15  -12   -9   -6   -3    0
```

### Songs of each module (from [songs.tsv](../../../original/sounds/songs.tsv); speed, first position, last position, loop position)

| Module | Song 0 | Song 1 | Song 2 | Song 3 | Song 4 |
|---|---|---|---|---|---|
| 1_x | 9, 0-97, 0 | 6, 98-98, 98 | | | |
| 2_x | 8, 0-61, 0 | 8, 62-62, 62 | | | |
| 3_x | 8, 0-112, 0 | 6, 113-113, 113 | | | |
| 4_x | 9, 0-119, 0 | 9, 120-120, 120 | 6, 121-123, 121 | | |
| 5_x | 9, 0-140, 0 | 9, 141-141, 141 | | | |
| 6_x | 8, 0-88, 0 | 8, 89-89, 89 | | | |
| 7_x | 6, 91-143, 91 | 6, 0-89, 0 | 6, 145-147, 145 | 6, 148-152, 148 | 6, 153-153, 153 |
| 8_x | 12, 0-29, 0 | 6, 30-32, 30 | 6, 33-33, 33 | | |
| 1_e = 6_e | 8, 0-103, 0 | 6, 104-104, 104 | 6, 105-107, 105 | | |
| x_6 (intro) | 8, 0-79, 0 | | | | |
| x_4 (extro) | 6, 0-50, 0 | 11, 51-117, 73 | 9, 73-117, 73 | | |
| options_ping | 6, 0-0, 0 | | | | |

All songs have 16 rows per pattern and tempo 50. A row lasts `speed` ticks: 0.0202 s each, so speed 9 is 0.182 s.

## Which music plays when

Every start goes through `SA_Init` (module pointers) and `SA_Start` (song number) by `InitMusic` (song 0), `InitMusic1` (song 1)
or `InitMusic2` (song 2) (2831-2861), or through `SA_Start` alone (a song of the module already initialised).

| Event | Module | Song | Lines |
|---|---|---|---|
| Start or reload of any stage | `<world>_x`, world 1-8 | 0 | 2826-2837 (end of `LoadLevel`) |
| Same, stage 7_2 | 7_x | 1 | 2828-2829, 2842-2848 |
| Boss stage of world 1, loaded with the monster flag | 1_e | 0 | 2792-2800, 3829-3836, then 2831 |
| Boss stage of world 6 (metal dragon), same way | 6_e | 0 | 3543-3556, then 2831 |
| Boss of world 4 appears (see below) | 1_e | 0 | 9361-9377, 17086-17098 |
| Defeat of the world 1 boss (`MoveBoss1_1`) | module in use (1_e) | 2 | 15634-15636 |
| Defeat of boss 4 (`boss4_die`) | 1_e | 2 | 17413-17415 |
| Defeat of the world 6 boss (`MoveLaterne`) | 6_e | 2 | 22363-22365 |
| Defeat of the world 7 boss (`MoveBoss7_1`) | 7_x | 3 | 19712-19714 |
| Pick-up of the amulet (`MoveAmulett`), only in 8_1 | 8_x | 1 | 8329-8331 |
| Options menu | `options_ping` | 0 | 1071-1086; again at each display of the main menu (`x_x_opt.s` `00098`, entry 0 of `LoadMusic`) |
| Options sound test, entry 0 | `options_ping` | 0 | 1273-1277 |
| Options sound test, entry 1-8 | `<n>_x` | 0 | 1244-1271 |
| Continue after game over | module of the stage (`oldMusic`) | 0, or 1 in 7_2 | 1157-1180 |
| Intro | `x_6` | 0 | 777, called by the intro program |
| Extro | `x_4` | 0 at the start; when the position reaches 50: 1 with the amulet, 2 without | 919, 966-971; `x_3_ext.s` `001EC-00236` |
| Debug key M (cheat mode on) | module in use | 0 | 6010-6020 |

Rules behind the table:

1. The music file of a stage is `<world>_x.MUS` (2655-2658, 2971-3000: the music is one of the files that are always the "x"
   file). All the stages of a world share it: 1_1, 1_2 and 1_3 play 1_x; 2_1 and 2_2 play 2_x; 3_1 to 3_3 play 3_x; 4_1, 5_1, 6_1
   and 8_1 play their own; 7_1 and 7_2 play 7_x.
2. A level (re)load stops the music first (`musicReady` cleared and the four voices switched off, 3340-3343, 3550-3551, 3829-3830,
   5930-5931) and starts the song again at the end of `LoadLevel`. A death that does not reload the stage (`loadLevel` clear,
   3337-3338) jumps over that part: the music goes on without a break. Which deaths reload is in [game-loop.md](game-loop.md).
3. A load with the monster flag set reads every file as `<world>_e` (2980-2984), the music too. `1_e` is the boss music of world 1
   (swamp boss), also played by boss 4; `6_e` is the same file for the boss of world 6. World 5's airship fight loads no music:
   the stage music goes on (3618-3701).
4. World 4 loads `1_e.MUS` as `music2` together with the stage (2705-2718). When the boss of world 4 is set up (`Boss4`,
   17086-17098) or when a load point with the parameter 5555 is touched (9361-9377), and only if the dual playfield flag is still
   set, the player is stopped, `music` becomes `music2`, `InitMusic` starts song 0 of it, and `specialEffects` replaces the
   instruments of the 14 common effects. The flag is cleared by the same code, so it happens once per stage load.
5. `SA_Start` alone does not read the module again: songs 1, 2 and 3 are songs of the module in use at that moment. For the boss
   jingles it is the boss module. For the amulet it is `8_x`: the only amulet of the game is record 96 of `8_1.GEG` (102 of
   `8_1.HGE`), enemy 19 of `8_x.NMY`, tactic 60. The secret stage 8_1 is loaded like any other, with song 0 of `8_x`.
6. The jingle plays while the hero "is happy", then the next stage loads ([game-loop.md](game-loop.md)). `happyRequest` is 200
   frames for the bosses of worlds 1, 4 and 6 (15631, 17418, 22360), 400 for world 7 (19709) and 350 for the amulet (8334). The
   count starts when the hero stands on the ground (26078-26088). The last enemy of world 5 asks for 150 frames (19164) but starts
   no jingle: the stage music goes on. The jingles loop at their first position, so they repeat until the load.
7. Songs that no code starts: song 1 of 1_x to 6_x and of 1_e, song 4 of 7_x and song 2 of 8_x (one position each, which plays the
   effect instruments of the module one after the other), song 2 of 4_x and song 2 of 7_x (two jingles).

Stop (`SA_Stop`, `19B7C`) is called at 537 (quit stage, game over), 840 (end of intro), 982 (end of extro), 1123 (after the
options), 9370 and 17092 (boss 4 switch) and 6015 (debug). All but the debug key then clear `musicReady` (539, 841, 983, 1126,
9371, 17093); all of them switch the four voice DMA channels off (540, 842, 984, 1127, 9372, 17094, 6016). The debug key relies on
`playMusic` instead.

## Timer interrupt (every tick, lion.s:32397-32488)

1. Acknowledge the port interrupt and read the CIA interrupt flags (32402-32403; reading clears them).
2. If the timer A flag is set, go to 3. Else if the keyboard flag is set, read the key (below). Else leave. If both flags are set,
   only the timer part runs and the key byte is not read (rare; see Not established).
3. `timer_counter` + 1.
4. Draw the disk sprite if `showDiskSprite` is non-zero (not audio).
5. If `playMusic` is 0 or `musicReady` is 0, leave. Nothing below happens: the lock does not count down and a waiting effect
   waits.
6. Call `SA_Play` (the player, section below).
7. If `stillLock` > 0 (signed), subtract 1.
8. If `playFX` bit 0 is set: clear it and call `SANewSynth` (start of the effect, section "Sound effects").

Keyboard (32411-32450, not audio): the serial byte is inverted and shifted right once; the bit that falls out is 1 for a release.
A press stores the code in `key` and clears `released_key`; a release stores the code in `released_key` and leaves `key`. The
handshake pulses the serial line for four changes of the raster line.

## The player

### SA_Init, SA_Start, SA_Stop

`SA_Init(module)`: as in State. No sound change.

`SA_Start(song)` (`19B5E`, `199A6`, `19B0E`):

1. Set the audio filter off (bit 1 of CIA A port A to 1).
2. `songPlaying` = 0.
3. Switch the four voice DMA channels off, clear the audio modulation bits (ADKCON low byte) and the audio interrupt enable and
   request bits (7-10).
4. Set bit 0 of the flag byte of all four channels (every voice is "ended" until a note starts).
5. Copy the 12 bytes of the song record. Set `position` = `first - 1`, `tickInRow` = `speed`, `rowInPattern` = `rows`,
   `masterVolume` = 63.
6. Program CIA B timer B with 709379 / tempo (14187 for 50) and start it. The music does not use it.
7. `songPlaying` = -1.

`skip[]`, `flags[]`, `transposition[]`, `rowData[]`, `stillLock`, `fxPri` and the channel records are not cleared: a skip counter
left by an effect can still ignore rows of voice 3 in the new song (up to 11), and `type` still says what the voice played (N5).

`SA_Stop`: clear the filter bit (filter on), `songPlaying` = 0, `flags[]` = 0, set bit 0 of the flag byte of all four channels. It
does not touch the DMA or the volume: a voice becomes silent because the caller cuts the DMA. There is no fade.

### SA_Play: one tick (`19C14`-`19CB4`)

- **P1.** If any `flags[v]` is non-zero: for each such voice write the loop pointer of its sample (S1), then clear all four flags.
- **P2.** `tickInRow` + 1. If it is smaller than `speed` (signed compare), go to P4. Else `tickInRow` = 0, and if `songPlaying` is
  not 0, do P3.
- **P3.** **Next row** (`nextRow`, `19CB6`-`19EAA`):
  - a. `rowInPattern` + 1. If `rows` is greater than `rowInPattern`, the pattern goes on: advance each `rowPointer[v]` by one row
    (4 bytes), copy the 4-byte row to `rowData[v]`, go to d.
  - b. Else `rowInPattern` = 0, then if `songPlaying` is not positive (it is -1 while playing): `position` + 1; if `last` is
    smaller than `position`, `position` = `loop`. (With `songPlaying` positive the position would stay: never the case.)
  - c. Read the position record `position` x 16 bytes: for each voice v the first row index (word) and the transposition (word).
    `rowPointer[v]` = rows base + 4 x index; `rowData[v]` = that row; `transposition[v]` = the word.
  - d. `dmaBits` = 0. For v = 0 to 3, if `voiceFlag[v]` is not 0:
    - if `skip[v]` is not 0: subtract 1 and do nothing else for this voice;
    - else start the row with **Note start** (below) with the voice's `rowData`, `transposition`, DMA bit 1 << v.
  - e. `dmaPending` = `dmaBits` or `$8000`. Copy the low byte of each `meter` to the 4 bytes of `voiceStarted` (`198FC`, never
    read by the game).
- **P4.** **Update the four voices** (`l0E5C`, `1A1EA`): U1-U13 for voice 0, 1, 2, 3, in this order, with `rowData[v]` as the row.
- **P5.** If `dmaPending` is not 0: write it to the DMA control, then clear it. A voice whose DMA was cut in N5 starts here, at
  the first byte of its data. A voice whose DMA is still on (the voice played a synthetic instrument before, see N5) is not
  restarted by this write.

A pattern has `rows` rows (the first call after a start reads row 0 of position `first`, at the first tick). Every `speed` ticks
the row changes. The row counter and the speed are global, not per voice.

### Note start (`l0C5E`, `19FE0`-`1A09C`)

Inputs: the row (note byte, instrument byte, flag/effect byte, value byte), the transposition word `t`, the voice, its DMA bit.
The row as a long is note << 24, instrument << 16, flags and effect nibble << 8, value. `t` high byte: instrument transposition;
low byte: note transposition, both signed.

- **N1.** If the note is 0: if the instrument is not 0, run `SetInstrument(instrument)` (no transposition; the sound is not
  restarted, `type` and the waveform in the buffer stay); go to N8.
- **N2.** If the note is 128, go to N8. If it is 127, run `Silence` and go to N8.
- **N3.** Else: `note'` = note + signed low byte of `t`, unless flag bit 14 is set. If instrument is not 0 and flag bit 15 is
  clear, `instr'` = instrument + signed high byte of `t`; then `instr'` = `instr'` mod 256 (can become 0).
- **N4.** `prevNote` = `note` of the channel; `note` = `note'`; if `prevNote` is 0 then `prevNote` = `note'`.
- **N5.** If the channel `type` is 0 (the voice played a sample, or never played): switch the voice's DMA off now, set AUDxLEN to
  1 and AUDxPER to 114. If `type` is not 0 nothing is cut: Paula finishes the current pass of the old waveform (a few
  milliseconds, at the new period and volume) and only then reads the new pointer and length. From one synthetic instrument to
  another the buffer is the same memory, so the new waveform replaces the old one at once and the phase goes on.
- **N6.** If `instr'` is 0: if the channel has no instrument (`instr` is 0), run `Silence` and **stop here** (the row effect is
  not processed, the DMA stays off); else run `ResetEnvelopes` with the channel's current instrument. Else run
  `SetInstrument(instr')`.
- **N7.** `type` = instrument type. Type 0: `StartSample`. Else `StartSynth`.
- **N8.** **Row effect** (`doNoteEffect`, `19ECC`): `slide` = 0 and `volSlide` = 0, then the effect of the row (effect section).
  This also happens for rows with no note and no instrument.

`SetInstrument(n)` (`1A132`): `instrNo` = n; `instr` = instrument table + (n - 1) x 152; `volume` = field `$10`; `porta` = `$14`;
`portaPeriod` = 0; `vibPos` = 0; `vibDelay` = `$16`; the vibrato copies = `$18`, `$1A`; then `ResetEnvelopes`.

`ResetEnvelopes` (`1A176`, with `i` the instrument): `fineTune` = signed low byte of `i.$12`; `volCount` = `i.$26`; `volPos` = 0;
`sustainCount` = 0; `pitchCount` = `i.$1E`; `pitchPos` = 0; `synthPos` = `i.$44`; `synthAux` = 0; `synthCount` = `i.$48`; `arpPos`
= 0; `chordPhase` = 0; `meter` = `volume` x `masterVolume` / 64 x 4; the two flag bytes (`B4`, `B5`) = 0. It does not change
`volume`, the vibrato, `porta` or `portaPeriod`. It is the only place that clears the "ended" bit. `volume` is not limited here:
field `$10` is copied as it is.

`Silence`: AUDxVOL = 0; AUDxLC = silent buffer; AUDxLEN = 1; `volume` = 0; `meter` = 0; `instrNo` = 0; the high word of `instr` =
0 (the low word is kept: a bug, `instr` is then not 0); `flags[v]` = 0. The DMA stays on and repeats the silent buffer. See Edge
cases.

`StartSample` (`1A09E`), instrument `i` of type 0: `p` = sample table[`i.$02`]. If `p` is 0: set the "ended" bit, `Silence`,
`flags[v]` = 0. Else AUDxLC = `p`; `base` = `p`; `L` = `i.$04`; `K` = 0 if `i.$06` = 1, else `i.$06`; AUDxLEN = `L + K` words;
`length` = same; `dmaBits` |= DMA bit; `dmaBit` = DMA bit; `flags[v]` = 255.

`StartSynth` (`1A0EE`), instrument `i`: `w` = waveform table + `i.$02` x 128; `base` = `w`; AUDxLC = the channel buffer itself;
AUDxLEN = `length` = `i.$04` words; copy `16 x (((i.$04 - 1) >> 3) + 1)` bytes from `w` to the buffer (the rest of the 128 bytes
keeps what it had); `dmaBits` |= DMA bit; `dmaBit` = DMA bit; `flags[v]` = 0.

### S1. Sample loop modes

The sample of an instrument has `L` words that play once, then `K'` words that repeat. Total data: 2 x (L + K) bytes where K is
the field `$06` unless it is 1. First pass: bytes 0 to 2 x (L + K) - 1 (`StartSample` programs that length). On the tick after the
start, P1 rewrites the pointer Paula will use at the end of the first pass:

| Field `$06` | AUDxLEN at the start | After the first pass |
|---|---|---|
| 0 | L | The same L words again from the start (pointer not changed) |
| 1 | L | The silent buffer, forever |
| K > 1 | L + K | The last K words: AUDxLC = base + 2 x L, length K, forever. If `base` is 0, the silent buffer |

### S2. Synthetic instruments

The waveform is `i.$04` words (at most 64) and loops over itself. The channel buffer is the audio data, so the synthetic effects
(Y1-Y17) change what is heard while it plays. Paula reads the buffer by DMA with no copy: a change is heard at the next pass over
that byte.

### Row effects (E0-EF)

`d1` is the value byte (0-255), `s` the same as a signed byte (-128 to 127).

- **E0, E3**: nothing here. Effect 0 with a value is the chord of U3.
- **E1**: `slide` = `s`. Per tick (U9) `fineTune` grows by `slide` except on the first tick of a row. A positive value lowers the
  period: higher pitch. The slide stops at the next row of the voice that does not repeat it (N8 clears it). The shift reached
  stays in `fineTune` until the next note.
- **E2**: `volPos` = `d1` (volume table position, U12).
- **E4**: `vibDelay` = 0. The vibrato then runs with the instrument's own speed and depth. The two parameter nibbles are stored in
  `$96` and `$98` and never read: the speed and depth stay those of the instrument (the player reads fields `$18` and `$1A` of the
  instrument). When the instrument has no vibrato (low byte of `$16` = 255), this makes the vibrato start at once with the speed
  and depth of its record.
- **E5**: stores `d1` in `effect5Value` (`19908`). Nothing reads it.
- **E6**: `masterVolume` = `d1` and 63. It applies to every voice from the next volume computation.
- **E7**: `porta` = `d1`. **E8**: `porta` = 0.
- **E9**: if `d1` is 1 to 64, `rows` = `d1`; else nothing. It changes the length of the patterns from the next row counter test.
- **EA**: `volSlide` = `s`. Per tick (U13) `volume` = clamp(`volume` + `volSlide`, 0, 64). It stops at the next row (N8 clears
  it).
- **EB**: `position` = `d1` - 1 (word), `rowInPattern` = `rows`. At the next row the pattern ends and `position` + 1 = `d1` is
  read, with the loop test of P3b: a value above `last` goes to `loop`.
- **EC**: `volume` = min(`d1`, 64) (unsigned compare); `meter` = ((`volume` x `masterVolume`) >> 6) x 4.
- **ED**: `rowInPattern` = `rows`: the pattern ends at the next row.
- **EE**: `d1` low byte 0: audio filter on (bit 1 of CIA A port A cleared); else off (bit set).
- **EF**: if `d1` is 1 to 16 (signed byte compare, so 128 and above are refused), `speed` = `d1`. The current row is shortened or
  lengthened: the new `speed` applies to the comparison of the next tick.

When two voices of the same row both change `position`, `rowInPattern`, `speed` or `rows`, the later voice (higher number) wins:
the voices run in order 0 to 3.

### Voice update (U1-U13, `updateVoice`, `1A244`-`1A4F6`)

`d3` is the target period index, `d4` the index of the previous note, both words. `row` is `rowData[v]`.

- **U1.** If the "ended" bit is set or `instr` is 0: AUDxVOL = 0, AUDxLEN = 1, AUDxLC = silent buffer; if `meter` is not 0,
  subtract 4; end of the update of this voice.
- **U2.** `d3` = `note`, `d4` = `prevNote`. `i` = `instr`.
- **U3.** **Arpeggio or chord.** `sel` = bits 12-13 of the row's low word.
  - If `sel` is not 0: take the table `i.$4A + (sel - 1) x 16`. Its bytes: A (head length), B (loop length), then values. `v` =
    value[`arpPos`]; add `v` to the low byte of `d3` and of `d4` (byte add, wraps at 256). `arpPos` + 1; if (A + B) mod 256 is not
    greater than `arpPos`, `arpPos` = A.
  - If `sel` is 0, the effect nibble is 0 and the value byte `x` is not 0 (chord): if `chordPhase` = 0, it becomes 1 and nothing
    is added; if it is 1, it becomes 2 and the high nibble of `x` is added to `d3` and `d4` (word add); otherwise it becomes 0 and
    the low nibble of `x` is added. The cycle is therefore: base note, + high nibble, + low nibble, repeating every 3 ticks.
- **U4.** `d3` = period[`d3`], `d4` = period[`d4`] from the table above (index x 2 as a word offset, no range check).
- **U5.** **Portamento.** If `porta` is not 0: if `portaPeriod` is 0 it becomes `d4`. `d4` = `portaPeriod`. `e` = |`d3` - `d4`|.
  If `e` - `porta` is negative (word result): `porta` = 0 and `d3` stays the target. Else `d4` = `d4` - `porta` if `d4` >= `d3`,
  else `d4` + `porta`; `portaPeriod` = `d4`; `d3` = `d4`.
- **U6.** **Vibrato.** If the low byte of `vibDelay` is not 255: if `vibDelay` is not 0, subtract 1 and skip the rest. Else `t` =
  sine[`vibPos`]; if `i.$1A` is not 0: `d3` = `d3` + (`t` x 4) / `i.$1A` (signed word division of the 68000, rounds towards 0; the
  quotient always fits). `vibPos` = (`vibPos` + `i.$18`) and 255. (The position moves even when `i.$1A` is 0.)
- **U7.** **Pitch table.** `n` = `i.$20` + `i.$22`. If `n` is not 0: `d3` = `d3` - table[`pitchPos`] (signed byte; table = pitch
  table `i.$1C` x 128 bytes); `pitchCount` - 1; if it is 0: `pitchCount` = `i.$1E`; `pitchPos` + 1; if `n` is not greater than
  `pitchPos`: `pitchPos` = `i.$20`, minus 1 when `i.$22` is 0 (stay on the last entry).
- **U8.** `d3` = `d3` - `fineTune`. If `d3` < 113 (signed), `d3` = 113.
- **U9.** If `tickInRow` is not 0: `fineTune` = `fineTune` + `slide` (after U8, so the new value acts on the next tick).
  (`tickInRow` is the global one: 0 only on the tick that read a row.)
- **U10.** AUDxPER = `d3`.
- **U11.** If the instrument type is not 0: run the synthetic effect (Y), with the registers of this voice. It runs after the
  period was written.
- **U12.** **Volume.** `n` = `i.$28` + `i.$2A`.
  - If `n` is 0: AUDxVOL = `volume` x `masterVolume` / 64 (integer, rounds down). If `meter` is not 0, subtract 4. Go to U13. (The
    first update of an instrument with a volume above 64 writes more than 64, see Edge cases.)
  - Else `u` = volume table[`i.$24` x 128 + `volPos`] (unsigned byte); `u` = `u` x `masterVolume` / 64; AUDxVOL = `volume` x `u` /
    64 (each division rounds down); `meter` = that x 4. Then the table moves on:
    - a. If the **row's note byte is 128** and `volPos` is at least `i.$2C` (sustain position): if `i.$2E` is 0, stop here (the
      table holds); else if `sustainCount` is not 0, subtract 1 and stop here; else `sustainCount` = `i.$2E` and go on to b.
    - b. `volCount` - 1; if it is not 0, stop. Else `volCount` = `i.$26`; `volPos` + 1; if `n` is not greater than `volPos`:
      `volPos` = `i.$28`, minus 1 when `i.$2A` is 0 (stay on the last entry); and when `i.$2A` is 0 and the low byte of `u` is 0,
      set the "ended" bit (the voice is silent from the next tick).
- **U13.** `volume` = clamp(`volume` + `volSlide`, 0, 64) (negative gives 0, above 64 gives 64). Done on every tick, the first one
  of a row included, and after the write of AUDxVOL: the new value is heard on the next tick.

With the master volume at its normal 63 the loudest output is 63, not 64.

### Synthetic effects (Y0-Y17, `doSynthEffect`, `1A51C`)

The buffer `b[0..127]` is the channel record from offset 0, bytes taken as signed; additions and negations are modulo 256.
Instrument fields: `P1` = `$44`, `P2` = `$46`, `W` = `$40` (number of a waveform of the module, 128 bytes each), `W0` = `$02` (the
waveform the instrument started from), `Lb` = 2 x `$04` bytes. "Ranges" are inclusive: `b[P1]` to `b[P2]`.

**Y0.** `synthCount` - 1; if it is not 0, nothing. Else `synthCount` = `i.$48`. Let `k` = `i.$42`. If `k` is 0 or above 17 (signed
compare for 0 and below), nothing; else run effect `k`. So an effect runs once every `i.$48` updates. The update of the tick that
starts the note counts as the first: with a delay of 1 the waveform is already changed when the note is first heard. A delay of 0
means 65536.

**Common step** ("advance"): `synthPos` + 1; if it is greater than `P2` (unsigned), `synthPos` = `P1`. Effects 1, 3, 4, 6-8, 10-14
and 17 end with it. Effects 2, 5, 9, 15, 16 do not.

- **Y1**: `b[synthPos]` = -`b[synthPos]`; advance. (Note: `synthPos` is used as the offset from the buffer start.)
- **Y2** (unless the flag bit 2 is set): `s` = (`W`[`synthAux`] and 127). The first `s` bytes of the buffer become the negation of
  `W0` bytes 0 to `s`-1 and the bytes from `s` to `Lb`-1 are copied from `W0`. If `s` is above `Lb`, `s` bytes are negated. The
  negation goes down from `s` - 1, one byte first if `s` is odd, then 4 by 4: when `s` mod 4 is 2 or 3, it also writes the 2 bytes
  before the buffer, from the 2 bytes before `W0`. (With `Lb` not a multiple of 4 the copy can do it too.) Then `synthAux` + 1; if
  it is greater than `P1` + `P2` (unsigned): `synthAux` = `P1`, and if `P2` is 0 and `s` is 0, set flag bit 2 (the effect stops).
  `synthPos` is not advanced.
- **Y3**: add the low byte of `W` to every byte of the range; advance.
- **Y4**: rotate `P2` - `P1` + 2 bytes: `b[P1]` to `b[P2]` take the values of `b[P1+1]` to `b[P2+1]`, and `b[P2+1]` takes the old
  `b[P1]`; advance. The 5 instruments that use it have a 64-byte waveform, `P1` 25, `P2` 63, delay 1: the rotation takes in
  `b[64]`, a byte that the start of the note did not refresh. See Edge cases.
- **Y5**: add `waveform W` byte i to `b[i]` for i = `P1` to `P2`. No advance.
- **Y6**: `b[synthPos]` = `W0`[`synthPos`]. Then negate `b[synthPos + 1]` if `synthPos` < `P2`, else `b[P1]`. Advance.
- **Y7**: `a` = (waveform `W`)[`P1` + `synthPos`] as a byte; add `a` to every byte of the range; advance.
- **Y8**: as Y7 (add), then negate `b[P1 + synthAux]`; `synthAux` + 1; if `synthAux` > `P2` - `P1` (signed), `synthAux` = 0;
  advance.
- **Y9** (unless flag bit 1 is set): morph. For each i in the range, if `b[i]` differs from the target waveform `W` at i, move
  `b[i]` one unit towards it (signed compare). If no byte moved, set flag bit 1 (reached; the effect stops until the instrument
  restarts). No advance.
- **Y15**: as Y9, with this difference: if flag bit 1 is set on entry, toggle flag bit 3 and clear flag bit 1. The target is `W0`
  when bit 3 is set, else `W`. So the waveform goes to `W`, then back to `W0`, and so on. No advance.
- **Y10**: if `P2` is greater than `synthAux` (unsigned): `fineTune` = `fineTune` + signed low byte of `P1`; `synthAux` + 1.
  Advance. (A pitch slide of `P2` steps; the period falls when the byte is positive.)
- **Y17**: if `P2` is not greater than `synthAux`: `fineTune` = `i.$12` (the whole word, not sign extended) and `synthAux` = 0.
  Then `fineTune` = `fineTune` - `P1` x `W` (low word of the product); `synthAux` + 1; advance. (A repeating pitch sweep.)
- **Y11**: for i = `P1` to `P2` upwards: if `b[i]` > `b[i+1]` (signed, `b[i+1]` not yet changed) subtract the low byte of `W` from
  `b[i]`, else add it. Most bytes go through a path that works 4 bytes at a time: it adds or subtracts the whole word `W` on a
  pair of bytes, so the high byte of `W` and a carry also change a neighbour: `b[i-1]`, or `b[i+3]` for the first byte of a group.
  The first byte when `P1` is odd, and the 0 to 3 that remain at the end, are done alone, without this side effect. Advance.
- **Y12**: `b[synthPos]` = `b[synthPos]` xor a byte of the horizontal beam position (random, not reproducible); advance.
- **Y13**: for i = `P1` to `P2`: `n` = `b[i+1]` (for i = `P2`: `b[P1]`, already changed this pass); `d` = |`b[i]` - `n`| computed
  in byte arithmetic (a wrap gives a small value); if `d` > `W` (signed word compare, `d` from 0 to 128): `b[i]` = `b[i]` + 2 if
  `b[i]` <= `n` (signed), else `b[i]` - 2. Advance.
- **Y14**: as Y13 but the threshold for byte i is `(waveform W)[P2 + k] and 127`, with k = 0 for i = `P1` and +1 per byte (the
  offset starts at `P2`, not `P1`). Advance.
- **Y16**: for i = `P2` - `P1` down to 0: `b[P1 + i]` = rotate-left-by-2(`b[P1 + i]` xor 5) + the beam byte (random). No advance.

### Hardware writes of one tick, in order

P1 pointer rewrites; P3 starts (for a voice that played a sample: DMA off, AUDxLEN = 1, AUDxPER = 114; then AUDxLC, AUDxLEN); P4
AUDxPER, AUDxVOL for each voice; P5 DMA on. A new note therefore starts at the end of its tick with the period and volume of that
tick already written.

## Sound effects

### Request: `PlayFX` (32511-32534)

Callers load the effect number `n` (-1 to 72) and call it: macro `PLAYFX` (31-36) saves the register and calls; `PLAYGEG` (40-48)
does the same only if the object being processed has the visible bit set in its flag word (so an enemy off screen makes no sound).

1. Row of the table = `n` x 4 (word arithmetic; `n` = -1 reads the row before the table).
2. If the priority of the row is not lower than `fxPri` (signed byte compare): accept (3). Else if `stillLock` is greater than 0:
   refuse, nothing changes. Else accept.
3. `fxPos` = instrument, `fxFreq` = note, `fxPri` = priority, `stillLock` = lock; `fxLock` low word = lock / 6 (integer); set
   `playFX` bit 0.

So `fxPri` stays at the last accepted value even when its lock is over. After a priority 5 effect, a priority 0 effect is refused
for `lock` ticks and accepted afterwards (and then `fxPri` falls to 0). Only the last accepted request waits for the tick: a
second accepted request before the tick replaces the first. The lock counts ticks (49.53 per second), not game steps; the tick
that starts the effect already takes 1 off. If `musicReady` or `playMusic` is 0 the effect stays queued and is started when they
are set: a request made just before a load plays after it, with the instrument number of the old stage in the new module.

### Start: `SANewSynth` (32668-32713), in the tick, after `SA_Play`

1. Row of the effect: note `fxFreq` << 24, instrument `fxPos` << 16, flags 0, effect 0, value 0. Voice 3. Transposition 0.
2. `skip[3]` = `fxLock` (the rows of voice 3 the song must ignore). `rowData[3]` = 0 and `transposition[3]` = 0.
3. Run **Note start** (N1-N8) for voice 3 with that row. It cuts the sound of voice 3 (N5 for a sample).
4. Wait until the low byte of the raster line has changed three times (2 to 3 lines, 130 to 190 microseconds) so that the hardware
   has stopped the cut sample.
5. Run the voice update P4 (U1-U13) for all four voices: this is one extra update step for every voice. Volume table, vibrato,
   portamento, synthetic effect, volume slide and, unless `tickInRow` is 0, pitch slide of the music all move on by one tick once
   per effect. It is also the first update of the effect's own instrument.
6. Write the DMA control with the voice 3 bit and the set bit: the effect starts.

### Which instrument

The table has 74 rows (`fxTable`, 32537-32638): effect -1 (options ping) and 0 to 72. Columns: instrument number in the module in
use, note (index in the period table), lock in ticks, priority. The instrument numbers of effects 0 to 13 are rewritten at every
level start by `InitFX` (called from `InitLevel`, 6179; 32642-32653) from the row of the world in the first table below; the 9th
row (`specialEffects`, 32664) is written for the boss music (3555-3556, 3842-3843, 9375-9376, 17097-17098). The values in the
second table are the file values, used as they are for effects 14 to 72 and for -1; the file values of effects 0 to 13 are always
replaced. The rows 5 and 11 are empty (instrument 0, note 0, lock 0, priority 0).

Instruments of effects 0 to 13 (14 values per row; the order is the effect number; 0 means no instrument):

| World / music | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 (1_x) | 25 | 15 | 16 | 19 | 19 | 0 | 20 | 24 | 21 | 23 | 24 | 0 | 24 | 26 |
| 2 (2_x) | 20 | 13 | 14 | 15 | 15 | 0 | 16 | 19 | 17 | 18 | 19 | 0 | 19 | 21 |
| 3 (3_x) | 12 | 9 | 10 | 11 | 11 | 0 | 13 | 16 | 14 | 15 | 16 | 0 | 16 | 17 |
| 4 (4_x) | 9 | 10 | 11 | 12 | 12 | 0 | 13 | 17 | 15 | 16 | 17 | 0 | 17 | 18 |
| 5 (5_x) | 11 | 8 | 9 | 10 | 10 | 0 | 12 | 15 | 13 | 14 | 15 | 0 | 15 | 16 |
| 6 (6_x) | 9 | 10 | 11 | 12 | 12 | 0 | 13 | 16 | 14 | 15 | 16 | 0 | 16 | 17 |
| 7 (7_x) | 12 | 10 | 11 | 0 | 0 | 0 | 13 | 15 | 0 | 14 | 15 | 0 | 15 | 16 |
| 8 (8_x) | 13 | 9 | 11 | 12 | 12 | 0 | 14 | 17 | 15 | 16 | 17 | 0 | 17 | 18 |
| boss (1_e, 6_e) | 18 | 14 | 15 | 18 | 18 | 0 | 17 | 22 | 19 | 21 | 22 | 0 | 22 | 23 |

The world is the high byte of the `world` word at the time of `InitFX`; the row is (world - 1) x 14 (32642-32646). Effects 3, 4
and 8 of world 7 have instrument 0: with a note and no instrument the player re-triggers the last instrument of voice 3 (N6), at
the note of the effect and with the volume the voice has at that moment, or is silent if voice 3 has none. 7_1 has potions, so 3
and 4 do occur there; 8 is only asked by boss 1.

Common and specific effects (instrument, note, lock, priority). The event is the name given by the original authors, in English,
sometimes wider or narrower than the real use. The last column is what the code does: the lines that ask for the effect. "v" marks
those of `PLAYGEG` (only if the object is visible). "Never" means that only the debug key S can play it.

| No | Instr | Note | Lock | Pri | Event | Asked at |
|---|---|---|---|---|---|---|
| -1 | 1 | 58 | 20 | 0 | Ping of the options menu (played only when the options music is the music in use, 1006-1008) | 1008 |
| 0 | file 25 | 80 | 20 | 3 | Crystal counter goes down | 8273, 8401, 8566 |
| 1 | file 15 | 47 | 20 | 5 | Hero is hit | 4167 |
| 2 | file 16 | 25 | 20 | 0 | Landing after a jump | 7831v, 8757v, 10843v, 14812, 16025v, 18593v, 19272, 21301 |
| 3 | file 19 | 37 | 20 | 2 | Hero finds a big potion | 8455 |
| 4 | file 19 | 49 | 20 | 2 | Hero finds a small potion | 8514 |
| 5 | 0 | 0 | 0 | 0 | Empty | never |
| 6 | file 21 | 56 | 20 | 0 | Sword stroke | 27559 |
| 7 | file 26 | 42 | 20 | 1 | Enemies are hit | 7581v, 9763v, 11768v, 12054v, 12600, 13413v, 16213v, 17551v, 17711, 20506, 21111, 21282, 21759, 22059, 24055v |
| 8 | file 23 | 37 | 20 | 1 | Enemies jump | 15889 |
| 9 | file 25 | 50 | 20 | 1 | Hero sinks in the water | never |
| 10 | file 26 | 42 | 20 | 1 | Big enemies land | never |
| 11 | 0 | 0 | 0 | 0 | Empty | never |
| 12 | file 26 | 33 | 20 | 4 | Small explosion | 6941v, 9147, 13018, 15552v, 16366, 18615v, 22195, 23895v |
| 13 | file 28 | 55 | 20 | 5 | Hero dies | 4195, 8978, 26040 |
| 14 | 30 | 40 | 20 | 0 | World 1: leaf turns | 10792v |
| 15 | 27 | 40 | 30 | 0 | World 1: trembling | 7185v, 7567v |
| 16 | 22 | 50 | 20 | 0 | World 1: pod shoots | 10237v |
| 17 | 28 | 55 | 15 | 0 | World 1: spike comes out of the ground | 10055v |
| 18 | 14 | 40 | 20 | 0 | World 1: plants are cut through | 10591v, 10954v |
| 19 | 29 | 40 | 20 | 0 | World 1: alien puts its tongue out | 11540v |
| 20 | 17 | 40 | 20 | 0 | World 1: crawler crawls | never |
| 21 | 20 | 40 | 70 | 0 | Boss: boss 1 is hit | 15738v |
| 22 | 25 | 40 | 20 | 0 | Boss: boss 4 jumps | 17215 |
| 23 | 13 | 40 | 20 | 0 | Boss: metal dragon spits fire | never |
| 24 | 24 | 40 | 20 | 0 | Boss: grenade thrown | never |
| 25 | 16 | 40 | 20 | 0 | Boss: metal dragon is hit | 22350 |
| 26 | 11 | 55 | 20 | 0 | World 2: small spider jumps | 12344v |
| 27 | 12 | 45 | 50 | 0 | World 2: big spider attacks | 12848, 12869 |
| 28 | 19 | 40 | 20 | 0 | World 3: kettle shoots | 13332v |
| 29 | 18 | 40 | 20 | 1 | World 3: ball spitter spits | 13621v |
| 30 | 21 | 57 | 20 | 0 | World 3: ball hits the ground | 13506v |
| 31 | 22 | 40 | 20 | 0 | World 3: turning stone | 8158v |
| 32 | 24 | 45 | 50 | 1 | World 3: fighter is hit | never |
| 33 | 20 | 40 | 20 | 0 | World 3: post sinks into the ground | never |
| 34 | 23 | 40 | 20 | 0 | World 3: swinging platform bounces | 14217 |
| 35 | 25 | 40 | 20 | 1 | World 3: window thrower appears | 15033v |
| 36 | 19 | 59 | 20 | 0 | World 3: wall cannon shoots | 13815v |
| 37 | 9 | 40 | 20 | 1 | World 3: fighter hit | 14471 |
| 38 | 13 | 50 | 20 | 0 | World 3: fighter strikes | 14632 |
| 39 | 19 | 35 | 70 | 0 | World 4: fire column appears | 16922 |
| 40 | 25 | 40 | 20 | 0 | World 4: lava platform burns down | 16781v |
| 41 | 24 | 40 | 20 | 0 | World 4: fire ball bounces | 13510v |
| 42 | 21 | 40 | 20 | 0 | World 4: dropping | never |
| 43 | 19 | 45 | 20 | 0 | World 4: fire chain appears | 16486v |
| 44 | 22 | 40 | 20 | 0 | World 4: rock is hit | never |
| 45 | 23 | 40 | 20 | 0 | World 4: sliding stone is hit | 16554v |
| 46 | 20 | 45 | 50 | 0 | World 4: boss 4 is hit | 17136 |
| 47 | 20 | 40 | 20 | 0 | World 5: flying enemy is hit | never |
| 48 | 21 | 40 | 20 | 0 | World 5: fire ball spat, kind 1 | 22762v |
| 49 | 17 | 40 | 20 | 0 | World 5: fire ball spat, kind 2 | 22614v |
| 50 | 19 | 40 | 20 | 0 | World 5: shot 1 | 10233v |
| 51 | 23 | 36 | 20 | 0 | World 5: shot 2 | 18254v |
| 52 | 24 | 40 | 40 | 1 | World 5: flame thrower | 18775v |
| 53 | 18 | 40 | 20 | 5 | World 5: catapult | 18315v |
| 54 | 22 | 40 | 20 | 0 | World 5: killer jumps | never |
| 55 | 8 | 40 | 40 | 1 | World 5: killer is hit | 19151 |
| 56 | 12 | 50 | 40 | 1 | World 5: killer strikes | 19317 |
| 57 | 20 | 50 | 20 | 0 | World 6: the hero's dragon spits | never |
| 58 | 21 | 40 | 20 | 0 | World 6: attack cry | 23116v |
| 59 | 19 | 40 | 20 | 0 | World 6: enemy casts a spell | 23627v |
| 60 | 18 | 40 | 20 | 0 | World 6: shot | 23278v, 23524v |
| 61 | 19 | 53 | 20 | 0 | World 7: face shoots | 18018v |
| 62 | 20 | 50 | 20 | 0 | World 7: fish jumps | 18111v, 18123v |
| 63 | 24 | 35 | 20 | 0 | World 7: fish shoots | 18170v |
| 64 | 25 | 45 | 20 | 0 | World 7: attack cry | 20615 |
| 65 | 17 | 40 | 20 | 0 | World 7: lands on the ground | 19987, 20890, 20919 |
| 66 | 22 | 40 | 20 | 0 | World 7: enemy shoots | 20846 |
| 67 | 23 | 40 | 20 | 0 | World 7: shot returned | 21048 |
| 68 | 26 | 45 | 20 | 0 | World 7: enemy is hit | 19688 |
| 69 | 21 | 45 | 20 | 0 | World 7: spits things | 19938 |
| 70 | 18 | 45 | 20 | 0 | World 7: things shoot | 19969 |
| 71 | 19 | 40 | 20 | 0 | World 8: ball spitter spits | 13336v |
| 72 | 10 | 40 | 20 | 0 | World 8: ball bounces | 13514v |

The event names come from the comments at 32536-32638 (comments.tsv; those of 21, 22, 25, 46 and 54
are partly in English already and not in that file). The five checked against their callers:

| No | Event in the code | Lines |
|---|---|---|
| 21 | Boss 1 is hit, if it is visible and no earthquake is running. Each such hit starts an earthquake, so hits during it are silent and ignored | 15730-15748 |
| 22 | Boss 4 leaves the ground: 30th step of its jump state | 17210-17215 |
| 25 | The lantern of the metal dragon stage is hit while it does not flash (a hit makes it flash). Also on the last hit | 22326-22356 |
| 46 | Boss 4 is hit while it does not flash. Also on the last hit | 17129-17136 |
| 54 | None: the killer's jump never asks for it. Its landing plays effect 2 (19272) | |

When the hit that ends the fight also starts the jingle in the same step (world 6: 25; world 7: 68), the effect starts at the next
tick, over voice 3 of the jingle, which loses its first 4 rows: row 0 is started and replaced in that same tick, rows 1 to 3 are
skipped.

"file n" in the first 14 rows is the value in the file; the instrument really used comes from the first table. Priority 5: hero
hit (1), hero dies (13), catapult (53); 4: small explosion (12); 3: crystal counter (0); 2: potions (3, 4); 1: hits and landings
of enemies and some world effects; the rest 0.

[effects.tsv](../../../original/sounds/effects.tsv) lists, for each module, the sample, note, period (the period of the note in
the table above) and size of every effect that exists in that module. [samples.tsv](../../../original/sounds/samples.tsv) gives
the decoded `.wav` of each sample (8 bits, recorded at the rate of period 428). The effects are played at 3,546,895 / period Hz.
The specific effects of a world are asked by objects that are placed only there, or behind a test of the world, with one
exception: after the switch to the boss music in 4_1 the module is `1_e`, so any effect of world 4 that is still asked plays the
instrument of that number of `1_e`. Effect 46 is meant for it: instrument 20 of `1_e`, the sound of effect 21, at note 45.

All effect samples have loop field 1 (play once), volume 64, no vibrato and no fine tuning. They last 40 ms (17) to 1.57 s (21),
the ping 27 ms.

The instrument "fx7" (effect 0 in every module, and effects 3 and 4 of `1_e` and `6_e`) has no sample but is **not silent**: it is
a synthetic instrument (type 1, 32 words, volume 64). Its 64-byte waveform is a rounded wave of 8 bytes per cycle, from -127 to
125. The tone is thus 3,546,895 / period / 8: about 3,100 Hz for effect 0 (period 143), 259 Hz for effect 3 (1712), 518 Hz for
effect 4 (856). Its volume table has 16 steps of 12 ticks: 59 18 8 4 10 4 8 3 6 2 4 0 2 1 0 0, which gives AUDxVOL 58 17 7 3 9 3 7
2 5 1 3 0 1 0 0 0, then the voice ends (192 ticks, 3.9 s, if no music note cuts it). Vibrato: delay 0, speed 30, divisor 127, a
swing of at most 4 units of period.

### Voice 3 and the music

- Effects always use voice 3 (`fxChannel` 3). Voice 3 is left in the hardware (voices 0 and 3 left, 1 and 2 right).
- The effect cuts whatever voice 3 plays. The song does not know: its row pointers advance as usual.
- For `lock / 6` rows (whole rows, counted when the song would start a voice-3 row: 3 rows for lock 20, 5 for 30, 2 for 15, 8 for
  50, 6 for 40, 11 for 70) the song's voice-3 rows are not started: notes, instrument changes and row effects are lost.
- `rowData[3]` is 0 from the start of the effect to the next row. Then the song's rows are copied there again, even those that are
  skipped (P3a-P3c come before the test of `skip`), and the voice update uses them: an arpeggio selector, a chord value or a note
  128 of the song acts on the effect's sound.
- The effect ends by itself: its sample has played to its end (loop mode 1: then silence), or its volume table has ended. The lock
  does not stop it.
- The channel is "given back" at the first later row of voice 3 that carries a note with an instrument: it cuts whatever is
  playing (the end of the effect, or the effect itself if it is longer than the skipped rows) and the song's voice 3 goes on. Rows
  without a note leave the effect's instrument on the voice, but their row effects act on it: volume, slides.
- If the effect starts in a tick that also read a row, the note of that row on voice 3 was started just before and is replaced
  before it is heard. The skipped rows are the following ones.
- An effect that is accepted while another one plays cuts it at once (N5) and restarts the skip counter.

## Stop, fade, filter

- Stop = `SA_Stop` + `musicReady` = 0 + DMA off (list above). Loads clear `musicReady` and the DMA without `SA_Stop`: the song is
  frozen, then restarted from its first position by the next `InitMusic`. There is no fade and no change of master volume in the
  game (effect 6 is not in the data).
- The audio filter (low-pass of the Amiga output, with the power LED) is set **off** by every `SA_Start` and **on** by `SA_Stop`.
  Row effect E can change it; only the intro music has it, with the value that leaves it off. No other code of `lion.s` or of the
  programs writes that bit (the accesses at 517, 2132, 5795, 5800, 5851, 26145 and in `asm/programs/` read the buttons).
- After every `SA_Stop` the voices are cut until the next `SA_Start`. So the filter is never on while something is heard: a port
  can leave it out.

## Events

| Event | Audio result |
|---|---|
| Stage load or reload | Silence, load, song 0 (or 1 in 7_2) from position `first` |
| Boss defeat, amulet | `SA_Start` of song 2, 3 or 1 at once: voices cut, filter off, master 63, a new song |
| Quit to the options | `SA_Stop`; the options music starts with `InitMusic`. That "music" is four notes of volume 0: the menu is silent except for effect -1 |
| Cheat mode on | M toggles the music (6010-6020: off = `SA_Stop` and DMA off; on = song 0 of the module in use); UP and DOWN change `currFX` by 1 without limit, S plays it (6045-6070) |

**The debug keys work in the shipped game**, once the cheat mode is on. With `SPECIAL` = FALSE the cheat flag starts at 0
(5867-5871) and the keys are behind a test of it (5952-5957). The flag is toggled in the pause (key P) while the hero kneels: hold
CTRL, press HELP (5819-5843).

## Edge cases

1. **Note 127 leaves a half-cleared instrument pointer** (`Silence`). Only the high word of `instr` is cleared, so the player goes
   on updating the voice with an instrument read from a low address (the low word of the old address). The volume is 0 and the
   data is the silent buffer, so nothing is heard; a port should silence the voice until the next instrument. 6_x has 144 such
   rows, x_4 6, 1_x one. None is followed by a volume effect before the next note.
2. **Row effect 4 does nothing useful** (speed and depth are never read). Not in the data.
3. **The song's rows reach the effect on voice 3** (`rowData[3]`, see "Voice 3 and the music"). In the data the only candidates
   are the two chord rows of 2_x (position 40, rows 10 and 11, voice 3); those of 1_e are on voice 2.
4. **`skip[3]` and `fxPri` survive a song change.** An effect fired just before a stage reload can make the new song ignore up to
   11 rows of voice 3.
5. **The slide of the pitch is not applied on the first tick of a row, but the volume slide is.** `tickInRow` is 0 only on that
   tick.
6. **Sample loop pointer is written one tick late (P1).** For a sample whose first pass is shorter than one tick (20.2 ms) the
   real chip would repeat the beginning until the pointer changes. It is never heard: every effect lasts 27 ms or more, every note
   of the songs that are played 45 ms or more. The only shorter one is the note of `options_ping` (18 ms), at volume 0.
7. **The sample table is not cleared between modules.** A sample number above the count of the new module reads a leftover
   address.
8. **Speed 0 or above 16 is refused; rows above 64 or 0 refused; the speed of a song record is taken as is.** All songs have 6 to
   12.
9. **The music tick does not run during a load** (`musicReady` 0). After a load from hard disk the timer is started again
   (2948-2962): the first tick comes one full period later.
10. **Period below 113 is raised to 113**: the table gives 107 and below for notes 85 and above, so those notes all sound at
    31,388 Hz. 2_x has 128 such notes, 7_x 23 (note 85).
11. **Effects 3 and 4 of world 7** re-trigger the last instrument of voice 3 (instrument 0 in the row).
12. **Synthetic effects can write outside their buffer** (Y2 before the channel record; Y3, Y5, Y7 if `P2` > 127; Y4 if `P2` >
    126; Y14 reads past a waveform). The instruments of the game never do.
13. **Volume above 64.** 3_x instruments 1 and 2 have 3392 and 832 in field `$10`. The first update writes 3339 or 819 to AUDxVOL;
    U13 then limits `volume` to 64, so from the second tick it is 63. The register has 7 bits, so the first tick (20 ms) would be
    heard at 11 or 51. Only 126 notes of instrument 1 in song 0 start that way, softly. In its other 372 notes, and in all 696 of
    instrument 2, effect C on the same row sets the volume first.
14. **Byte 64 of the "Bell's" waveforms** (3_x 6, 4_x 8, 6_x 7, 1_e 12). Y4 rotates bytes 25 to 64, one step per tick, but a new
    note only refreshes 0 to 63. Byte 64 keeps the value of the last rotation, or of a 128-byte waveform played before on the
    voice (4_x instrument 6). To be exact a port keeps the 128-byte buffer of each voice from note to note.
15. **A sample started on a voice that played a waveform waits for the end of the waveform's pass** (N5). If that pass lasts more
    than one tick, P1 has already replaced the sample by its loop part, and the start of the sample can be lost. Only three notes
    can be concerned: 4_x song 0, position 2 row 13 and position 6 row 13 on voice 3, position 4 row 0 on voice 1 (after the
    128-byte instrument 6; passes of 27 and 21 ms).

## Hardware

- **Paula**: four voices of 8-bit signed samples. A voice with DMA on reads words from AUDxLC for AUDxLEN words, then reloads from
  AUDxLC and AUDxLEN (the values written by the CPU in the meantime). Writing 0 then 1 to the DMA bit restarts the voice at once;
  writing 1 when it is already 1 does nothing. Sample rate = 3,546,895 / AUDxPER (PAL). Output amplitude = sample x AUDxVOL / 64.
  AUDxVOL uses the 7 low bits; 64 and above is full volume. Voices 0 and 3 go to the left channel, 1 and 2 to the right.
- A portable equivalent: per voice a read position (fraction), a step = rate / output rate, the data as defined in S1 and S2, the
  loop rule of S1 applied one tick after the start, the sum of the left voices and the sum of the right voices, scaled. A note on
  a voice that played a waveform takes effect at the end of the pass (N5). The change of period and volume is applied at every
  tick, not at sample rate.
- **Timer**: CIA A timer A, clock 709,379 Hz. For a port: one tick every 20.188 ms of real time, independent of the screen. The
  lock of the effects counts ticks.
- **Filter**: see "Stop, fade, filter". It can be left out.
- The wait of three raster lines in `SANewSynth` and the DMA stop-and-restart rule (N5) only exist to make the chip start the new
  sample cleanly; a port starts the new sound at once.

## Display between steps

Not applicable: audio is not drawn. For the remake: request effects from the logic step (1/50 s), as the original calls `PlayFX`
from the main loop; start them at the next tick of the music clock (at most 20 ms later). Do not tie the music clock to the frame
rate of either display mode.

## Not established

| Point | Would be settled by |
|---|---|
| How Paula plays a period of 113 to 123, below the 124 usually given as the limit of its DMA (notes 83 and above) | A hardware or cycle-exact emulator capture. The player only limits to 113 |
| What the half-cleared pointer after note 127 reads in 6_x, x_4 and 1_x. If the first word there is not 0, a synthetic effect with unknown limits (Y) could change bytes of the channel record or beyond | A capture of the low memory at that moment. The voice itself is silent |
| The low 7 bits of AUDxVOL for a value above 127 (edge case 13): property of the chip, not of the code | A capture of the first 20 ms of a note of 3_x instrument 1 |
| Whether an object of world 4 still asks for an effect after the switch to `1_e` | The positions of the objects near the boss, [bosses.md](bosses.md) |
| A key code arriving in the same interrupt as a timer tick | Not an audio question: [game-loop.md](game-loop.md) |
