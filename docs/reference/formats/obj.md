# `.OBJ`: graphics of enemies and objects

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, outputs
[objects.tsv](../../../original/objects.tsv) and [original/objects](../../../original/objects), one picture per object
with its frames side by side. The file is a sequence of objects, numbered from 1 in the [`.NMY`](nmy.md).

## Object: 240 bytes, then its frames

| Offset | Size | Content |
|---|---|---|
| 0 | 4 | Address of the next one, filled in memory |
| 4 | 4, 2, 2 | Width as a bit mask, height and width rounded to tiles (25163-25165) |
| 12 | 20 | Unused |
| 32 | 2 | Number of frames, 16 at most |
| 34 | 2, 2 | Width and height |
| 38 | 2 | Planes |
| 40 | 2, 2, 2, 2 | Hit box: `x`, `y`, width, height |
| 48 | 16 x 4 | Address of each frame, computed at load |
| 112 | 16 x 4 | Size of each frame |
| 176 | 32 x 2 | Colours, `$0RGB`. No code of the game reads them: an object has the colours of the stage |

The box offsets are added to the position when drawing (13216-13217).

## Frame: list of pieces

A frame only stores the rectangles that are not empty.

| Offset | Size | Content |
|---|---|---|
| 0 | 2 | `x`, in words of 16 pixels |
| 2 | 2 | `y`, in lines |
| 4 | 2 | Width, in words |
| 6 | 2 | Height |
| 8 | 2 | Width x 2 |
| 10 | 2 | Size of the data: `width x 2 x 2 x planes x height` |
| 12 | | Data: for each line, for each plane, the mask then the image |

`$FFFF` ends the list. Zeros complete the frame to a multiple of 8 bytes. The mask is the same for all planes.
19 objects have no piece at all: they are invisible and only give a size.

## Versions

- `6_e.OBJ`: differs from `sources/` only by the addresses of the frames, which are computed again at load (A10).
- `4_x.OBJ`: same addresses remark, and the hit box of object 10, the head of the volcano boss, is `0, 0, 48, 64` in the
  shipped file and `2, 4, 44, 54` in `sources/4_1.OBJ`.

`x_3.INT` and `x_4.INT` use the same frames for the animations of the intro.
