# `.MOB`: tiles

Decoder: tools/Decode.java, output [original/tiles](../../../original/tiles), 20 tiles per row
with the colours of the stage. Line numbers are those of `sources/lion.s`.

The file is one picture of 16 lines, all tiles side by side in the order of their number, planes interleaved by line:

`line y, plane p, tile t` is the word at `2 x (t + tiles x (p + planes x y))`.

`tiles` and `planes` come from the [`.MAC`](stage.md) (6, 84). Size = `tiles x planes x 32` exactly, for the 13 files.

- There is no mask. In a dual playfield stage, colour 0 shows the background.
- The three stages of a world share the file, except 2_1 and 2_2, which share the same graphics with other colours.
- Colours 1 to 6 also change with the line of the map: [copper.md](copper.md).
