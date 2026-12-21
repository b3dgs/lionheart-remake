# `.PLF`: background layers

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, output
[original/backgrounds](../../../original/backgrounds). How the layers are placed and coloured: [copper.md](copper.md).

No header: pictures one after the other, at the lengths of lines 2299-2310. A picture is stored line by line, the planes of a line one
after the other.

## `1_x.PLF`

| Offset | Layer | Width, pixels | Planes | Lines |
|---|---|---|---|---|
| 0 | Clouds (`wolken`) | 480 | 2 | 128 |
| 15,360 | Mountains (`berge`) | 480 | 3 | 64 |
| 26,880 | Marsh (`sumpf`) | 640 | 2 | 96 |

Clouds and mountains repeat every 160 pixels: 160 + 280 visible + 16 for the fine scroll fit in 480.

## `4_x.PLF`

| Offset | Layer | Width | Planes | Lines |
|---|---|---|---|---|
| 0 | Stars | 320 | 2 | 128 |
| 10,240 | Far mountains | 576 | 2 | 51 |
| 17,584 | Near mountains | 576 | 2 | 13 |
| 19,456 | Lava | 640 | 2 | 96 |

## `5_x.PLF`

| Offset | Layer | Width | Planes | Lines |
|---|---|---|---|---|
| 0 | Treetops 1 to 5 (34274-34278): 8, 12, 16, 24, 32 lines | 384 | 2 | 92 |
| 8,832 | Empty line, then plain line of colour 3 | 768 | 1 | 2 |
| 9,024 | Wood | 768 | 3 | 144 |
| 50,496 | Ground | 768 | 3 | 48 |
| 64,320 | Foreground | 768 | 3 | 64 |
| 82,752 | Strip above the ground | 320 | 3 | 16 |
| 84,672 | Mount, lower part: 4 pairs of sprites, 14 pictures, 599 lines in all | 64 | 4 | 599 |
| 103,840 | Mount, upper part: 2 pairs, 14 pictures of 24 lines | 32 | 4 | 336 |
| 109,216 | Hero riding, 4 pictures of 37 lines | 32 | 4 | 148 |
| 111,584 | Hero riding and striking, 4 pictures of 52 lines | 32 | 4 | 208 |

The sprites are stored as in [hero.md](hero.md). First lines of the pictures of the mount: table 5179-5182.

## `6_x.PLF`

Hero on the dragon: 4 pictures of 688 bytes, then 4 of 992 with the sword (2558-2580). Format of [hero.md](hero.md).

## Colours of the pictures of the ride

`backgrounds/5_1-treetops1.png` to `5` and `5_1-wood.png` are shown as on the screen: each line has the colours that `5_1.BCK`
gives it. These layers do not move against the list: the entry of the line `L` is `160 - bergePos + 32 + L`, the treetops end at
the line `bergePos + 64` and the wood starts at `bergePos + 128` ([copper.md](copper.md)). So the treetops take the entries 164 to
255, and the line `r` of the wood the entry `320 + r`. The same pictures with one set of colours for all lines are in the files
named `-raw`: there the wood has the colours of the program (32230), where the colours 11 and 13 are both `233`.

Compared with `forest.png` of the old remake, which has the last 5 lines of the wood cut: 237 pixels of 28,082 differ.

The pictures of the other worlds have the colours of one line only: the game applies the list.
