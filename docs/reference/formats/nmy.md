# `.NMY`: enemies and their animations

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, outputs
[enemies.tsv](../../../original/enemies.tsv) and [animations.tsv](../../../original/animations.tsv).

The file is a sequence of blocks: identifier (4 bytes), size of the block (4 bytes), data. Read at 6215-6297.

**`NMY!`**, 48 bytes: starts an enemy. Enemies are numbered in order from 0, 50 at most (6216-6217).

| Offset | Size | Field (25106-25116) |
|---|---|---|
| 0 | 12 | Addresses, filled in memory |
| 12 | 2 | `tactic`: number of the routine that moves it |
| 14 | 2 | `drawMain`: number of the routine that draws it |
| 16 | 2 | `baseLine`: distance from its position to its feet |
| 18 | 4 | Flags |
| 22 | 26 | Unused |

**`PARA`**, 16 bytes: the word at 10 replaces `baseLine`, the long at 12 the flags (6243-6244).

**Animation**: the identifier is its name, for example `MOVE`, `ATCK`, `DEAD`. At load the name becomes a number from the list
`ids` (6085-6141).

| Offset | Size | Field (25137-25145) |
|---|---|---|
| 8 | 2, 2 | `offX`, `offY`, added to the position of the enemy |
| 12 | 2 | Size of the frames, also the distance between a frame and its offset (655) |
| 14 | 2 | Size of the offsets. Not read by the game |
| 16 | 2 | Size of the information. Not read |
| 18 | | Frames, offsets, information, then a word 0 |

A frame is two bytes:

| First | Second | Meaning (13181-13216, 24122-24165) |
|---|---|---|
| 1 and up | 0 and up | Object of the [`.OBJ`](obj.md), counted from 1, and its frame |
| 0 | 0 | End |
| 0 | `n` > 0 | Plays backwards down to the entry `n` places before the marker, so `n` - 1 other frames, then forward again (24151-24157) |
| 0 | `n` < 0 | Goes back `n` frames: loop |

One frame lasts one call of the enemy, so a picture is repeated as many times as it must stay. The offset of a frame is two
signed bytes, `x` and `y`, read by `GetOffset` (628-635). The enemy decides when it adds them.

An animation may have several parts, each with its end. `NextPhase` (615-624) goes to the next one.

## Versions

`4_x.NMY` and `sources/4_1.NMY` hold the same 165 blocks in another order (A10).
