# `.MAP`, `.HMA`: tiles and collisions

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java. Outputs:
[original/maps](../../../original/maps), one picture per map with the ground drawn over it, and `values.tsv`, the number
of cells for each value. `.HMA` is the map of the two harder difficulties (2473-2490).

Size: width x height x 3 bytes, from the [`.MAC`](stage.md). First all the tiles, then all the grounds, row by row.

## Tiles: one word per cell

| Bits | Content (33167-33171, 28858-28861) |
|---|---|
| 0-10 | Tile in the [`.MOB`](mob.md) |
| 11 | `ROPE` |
| 12 | `CLIMBING_ELEMENT` |
| 13 | `DAMAGING_ELEMENT` |
| 14 | `DEADLY_ELEMENT`. No map uses it |
| 15 | `DESTRUCTABLE_ELEMENT`: replaced by the tile found in the tables of 9853-9900 |

## Ground: one byte per cell

| Bits | Content (28865-28869, 28879-28962) |
|---|---|
| 0-1 | Slope: 0 none, 1 30 degrees, 2 45 degrees, 3 60 degrees |
| 2 | Wall on the right. Only when there is no slope |
| 3 | No slope: wall on the left. Slope: goes down to the left instead of to the right |
| 4 | Ceiling: stops the head (27999) |
| 5 | Ground when there is no slope, else which half of the slope |
| 6-7 | 0 everywhere |

`CheckIfBlocked` (28083-28100) tests a wall on 4 cells, from the given one upward, and ignores the cells with a slope.

### Height of the ground

`x` = position in the cell, 0 to 15. Result: pixels from the top of the cell. "Lower" = look in the cell below.
`FoundGround`, 28873-28962, and its copy for the enemies, 24178-24348.

| Slope | Bit 3 clear | Bit 3 set | Then | Speed table |
|---|---|---|---|---|
| 0 | 0 if bit 5 is set, else lower | same | | 0 |
| 1 | `x / 2` | `7 - x / 2` | + 8 if bit 5 is clear | 2, 3 |
| 2 | `x` | `15 - x` | + 8 if bit 5 is set | 4, 5 |
| 3, bit 5 clear | `2 (x & 7)` | `14 - 2 (x & 7)` | | 6, 7 |
| 3, bit 5 set | same if `x < 8`, else lower | same if `x >= 8`, else lower | | 6, 7 |

With bit 3 clear the ground goes down to the right, with bit 3 set down to the left. The last column is the entry of the table
of speeds, without and with bit 3 (tables.md). Bit 5 has opposite meanings for the slopes 1 and 2:
that is what the code does.

The search starts 16 pixels higher than the position and looks at 3 cells downward.

## Checks

- Every map has exactly the size given by its header.
- Every tile number exists in the `.MOB`, every ground value is under `$40`.
- 24 maps were compared cell by cell with the level pictures of the remake. They agree but for the cells explained in remake.md.
- `installed/1_1.MAP` was edited by the owner, `sources/1_1.MAP` is decoded instead.

## How regular the tiles are

[tiling.tsv](tiling.tsv), written by Tiles.java, to know what an automatic tiling can learn. One row per set of tiles, hard maps included.
All the percentages are over the cells that do not hold the most frequent tile, called empty.

| Column | Meaning |
|---|---|
| `tiles_used`, `once` | Different tiles, and those that appear once |
| `pairs_right`, `pairs_down` | Different pairs of neighbours |
| `one_choice`, `three_choices` | Cells where the tiles on the left, above and above left were only ever followed by 1 tile, by 3 at most. Measured on the same maps, so it is optimistic |
| `unseen_right`, `unseen_down` | Pairs that no other stage of the world has. A stage and its hard version are left out together |
| `same_ground` | Cells whose ground byte is the usual one of their tile. The bits 11 to 15 of the tile word are not counted |

[collision-exceptions.tsv](collision-exceptions.tsv) lists every cell whose ground or bits 11 to 15 (`flags`, in hexadecimal: 1 rope, 2 climbing, 4 damaging, 8 deadly, 10 destructible)
are not the usual ones of its tile in the world. `place`: `border` for the first and last column, `empty` for the most frequent tile, else `drawn`.

## Third spider cave

The remake has a cave that the game does not have, drawn with the tiles of world 2 in other colours. [cave3-map.tsv](cave3-map.tsv), [cave3-colors.tsv](cave3-colors.tsv)
and [cave3-sprites.tsv](cave3-sprites.tsv), written by Cave3.java, give its tiles as numbers of `2_2` and the new value of each colour.
