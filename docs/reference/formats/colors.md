# `.SKY`, `.BCK`, `.FOR`, `.COL`: colour lists

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, output
[original/colors](../../../original/colors): one picture per file and `lists.tsv`. How they reach the screen is in
[copper.md](copper.md).

| Type | Entry | Content | Applies to |
|---|---|---|---|
| `.SKY` | 2 words | Two colours `$0RGB`, shown in turn, one frame each, when the stage has the flag `INTERLACE`. Else the first only | Colour 0: behind everything |
| `.FOR` | 2 words | Colour register, colour | Colours 1 to 6 (and 10 in 6_1): tiles and objects |
| `.BCK` | 2 words | Colour register, colour | Colours 9 to 15: second playfield |

Registers are Amiga addresses, `$180 + 2 x colour`. `$00AE` is a register that does nothing, for an empty entry. An entry of
`.FOR` or `.BCK` changes one colour only, so a full palette takes as many lines as it has colours: the lists cycle through them.
This makes the gradation: the colours change one after the other, not all on the same line.

| Type | Length | Indexed by |
|---|---|---|
| `.FOR` | map height x 16 + 32. 7_2: 33 x 16 + 16 | Line of the map: entry `k` belongs to the line `k - 16` |
| `.BCK` | 352 entries. Ride: 528 | Line of the background |
| `.SKY` | 320 to 2,560 entries | Line of the background in world 1 and 4 and in the ride, else the line of the screen plus a fraction of the position |

The shipped `.SKY` of world 3, 6 and 7 and the `.FOR` of 7_2 are the first part of those of `sources/`: what follows is never
reached. Up to 6 entries after the end of a `.SKY` are read at the bottom of some maps. They are the bytes that happen to
follow in memory.

Absent: `.FOR` for the ride and for the bosses of world 1 and 6, everything for world 2, whose tiles have a fixed palette.

## `.COL`: source of the `.FOR`

The project of the level editor from which `.FOR` was made (A6). The game never loads it. One record of 906 bytes per area:

| Offset | Content |
|---|---|
| 0 | Address in the editor |
| 4 | Area in cells: `x`, `y`, `x2`, `y2` |
| 12 | Area in pixels: `x`, `y`, `x2`, `y2` |
| 56 | Height - 1 |
| 60 | Position of the stops in the area, `$7FFF` after the last |
| 196 | 32 colours at the start of the area |
| 260 | 32 colours at the end |
| 324 | One set of steps per colour and component, not decoded |

Established on `1_1.COL`: the start colours 1 to 6 of its areas are the ones of `1_1.FOR` at the same lines (`$3C0`: eca b94 862
642 432 222). Empty for the stages without gradation and for 7_2 and 5_2.
