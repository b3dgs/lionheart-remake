# Pictures, fonts, panel and small graphics

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, outputs
[original/pictures](../../../original/pictures) and [original/sprites](../../../original/sprites).

## `.PIC`: world picture

320 x 169 pixels, 5 planes, interleaved by line, 33,800 bytes. Shown while loading, from line 17 of the screen (2433-2439). No palette
inside: the program has it, 32 colours per world from line 2046 on (world 2 has no picture, its palette is blank, 2051).
The logo `thalion_logo` has the same format and starts at line 21 (1662-1669, palette 2041-2044).

They fade in over 15 steps of 2 frames. Texts: 2078-2108.

## Fonts

| Font | Glyphs | Size of a glyph | Where |
|---|---|---|---|
| `picture_font` | 76 | 11 lines of 16 pixels, 1 plane | Texts over the pictures. Also in `x_5.INT` and `x_3.EXT` |
| Large font | 76 | 22 lines of 32 pixels | `x_1.INT` `0286E`, `x_x.OPT` `0134A`, `x_3.EXT` `018B8`: the same |
| `font` (33150) | 64, from ASCII 32 | 5 lines of 8 pixels | Messages of the program |

`picture_font`: the character gives the glyph by the table 2245-2257, `$FF` for none, and its width by 2278-2288. Space: 6 pixels.
Next line: 12 lines lower.

## Panel and sprites

| Graphic | Where | Format |
|---|---|---|
| Digits | 32931 | Bytes for sprites |
| Hearts | 32992 | Same |
| Thalion icon, amulet, face of the hero, moon | 34648-34698 | Hardware sprites, 16 pixels wide, 2 planes. Moon: two side by side. Face: two at the same place, attached |
| `insert_disk`, `loading_disk` | 34194-34195 | 8 pictures of 16 x 16, 2 planes |
| `waves` | 34192 | 7 pictures of 64 bytes per plane: the surface of the [water](copper.md) |

Palette of the panel: 29796-29797. The face has 16 colours (two sprites attached), the others 4.
