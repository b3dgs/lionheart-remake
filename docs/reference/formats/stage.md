# Stages: script, `.MAC`, loading

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, output
[original/stages.tsv](../../../original/stages.tsv). All numbers are big endian.

## Script of the stages

`script` (33318-33432), one record per stage, in the order of play.

| Offset | Size | Content |
|---|---|---|
| 0 | 1 | World |
| 1 | 1 | Stage |
| 2 | 1 | Flags, below |
| 3 | 1 | Number of the disk |
| 4 | 6 | Two sets of three blitter control bytes, for the flashes of the objects: one byte per plane |
| 10 | 20 | Object numbers: big explosion, small explosion, part to destroy, destroyed part, cloak of invisibility (Tarnkappe), crystal stars, and the four parts of a swing: chain, ball, end, platform (2342-2353) |

| Bit | Name (33309-33316) | Effect |
|---|---|---|
| 0 | `SWAMP` | Dual playfield: a second, independent background |
| 1 | `WATER` | Water or lava at the bottom |
| 2 | `INTERLACE` | The sky alternates two colour lists, see [copper.md](copper.md) |
| 3 | `MOON` | Moon sprite with its own colours |
| 4 | `SPECIAL_DISPLAY` | World 2: 6 planes, no colour lists |
| 5 | `VULCANO` | Volcano background, lava |
| 6 | `REITTIER` | Ride |
| 7 | `PICTURE` | Shows the `.PIC` while loading |

## `.MAC`

Header of a level of the team's editor. The game has the 31 headers, 186 bytes each, in its `macros` table, not the files.
Entry `2 x stage + hard` for the 14 stages (2330-2339), then 1_e, 5_e and 6_e.

| Offset | Size | Field (33173-33189) |
|---|---|---|
| 0 | 4 | `MAC!` |
| 4 | 2 | Number of tiles in the editor |
| 6 | 2 | Number of tiles in the `.MOB` file |
| 8 | 2 | Empty tile |
| 10 | 2 | Map width, in tiles |
| 12 | 2 | Map height |
| 14 | 2, 2, 2 | Width, height and number of the macros (groups of tiles), editor only |
| 20 | 64 | 32 colours, `$0RGB` |
| 84 | 2 | Planes of the tiles: 3, 4 or 6 |
| 86 | 100 | 1 for each object of the `.OBJ` file used in the stage |

- With 3 or 4 planes, the colours from 2^planes up to 31 are replaced in memory by `waterColor + waterFade` (6189-6203).
- The colours 16-31 of the file never reach the screen: the panel loads its own (29738-29743), then the interrupt of line
  51 to 57 loads those of the hero (31893-31898, `spriteColors` 33218).
- World 2 has 6 planes: the colours 32-63 are the 32 first at half brightness (Extra Half-Brite). Its tiles share the colours
  16-31 with the hero, so 16-19 change with the sword (29610-29625).

| Stage | Map | Hard map | Planes |
|---|---|---|---|
| 1_1 | 344 x 72 | 475 x 72 | 3 |
| 1_2 | 440 x 102 | same | 3 |
| 1_3, 1_e | 610 x 78 | same | 3 |
| 2_1 | 125 x 30 | 174 x 50 | 6 |
| 2_2 | 225 x 84 | 269 x 84 | 6 |
| 3_1 | 100 x 115 | 220 x 115 | 4 |
| 3_2 | 450 x 80 | 510 x 80 | 4 |
| 3_3 | 600 x 80 | same | 4 |
| 4_1 | 898 x 50 | same | 3 |
| 5_1 | 560 x 20 | same | 3 |
| 5_e | 224 x 103 | same | 3 |
| 6_1 | 760 x 25 | same | 4 |
| 6_e | 50 x 27 | none | 4 |
| 7_1 | 43 x 160 | same | 4 |
| 7_2 | 27 x 33 | none | 4 |
| 8_1 | 300 x 100 | same | 4 |

5_1 and 5_e are one world: the rows of 5_1 are shifted by 103 - 20 when the ride starts (6339-6362).

## Loading

Order (2297-2880): `.NMY`, `.GEG` or `.HGE`, `.MAP` or `.HMA`, `.PLF`, `.MOB`, `.MUS`, `.SKY` (not in world 2), `.BCK` (dual
playfield only), `.FOR` (not for the ride), `.OBJ`. `KickOutUnusedOBJ` (2880-2920) then drops the graphics of the objects the
stage does not use and keeps their header.
