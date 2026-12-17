# Hero: animations and sword trails

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, output
[original/hero](../../../original/hero): one picture per file and `frames.tsv`, one line per entry of the two tables below.

## Table of the pictures: `spriteTable`, 33468-33865

125 entries of 16 bytes. The number of the entry is what the game calls `stage` of the hero.

| Offset | Size | Content |
|---|---|---|
| 0 | 1 | Number of columns of 16 pixels |
| 1 | 1 | Height |
| 2 | 2 | `x` offset looking left |
| 4 | 2 | `x` offset looking right |
| 6 | 2 | `y` offset + `$30` |
| 8 | 4 | Address, looking left. 0: no such picture |
| 12 | 4 | Address, looking right |

The files only have the pictures looking right. `FlipSprites` (31690) mirrors them at the start of the program. The entries of the ride
are filled in by `InitReittierCopper` (4364-4378), those of the flight when loading (2562-2575).

## Picture

For each column: the sprite of planes 0 and 1, `height` x 2 words, then the sprite of planes 2 and 3, same size. The two are attached:
16 colours, 0 is transparent. Palette: `spriteColors` (33218), where colours 1 to 3 depend on the sword (29622-29625).

The bottom of the picture is at the line `heroY` of the map. Against the map it is drawn 2 pixels to the right of
`heroX` plus the offset of the picture (A18, [specs/hero.md](../specs/hero.md)).

## Trails: `schweifTable`, 33869-34031

165 addresses of records, of which the first 125 match the pictures above, 0 for no trail. A record places one or two pictures of the
files `schweif1` to `schweif9`, with their place looking left and looking right (33888-33891). Each is one sprite of 16 pixels and 2
planes, shown by the sprites 0 and 1 (31360-31376, 31959-31962): in front of the hero, in the first three colours of `spriteColors`,
those of the sword.

A new picture is copied in two frames, even sprites then odd ones, and shown once complete (31328-31405). In the dragon flight both
are copied in the same frame (31381).

Included files: 34152-34190. `attack_sky` directly follows `attack_jump` and has no entry name of its own.
