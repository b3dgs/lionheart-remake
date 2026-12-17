# `.GEG`, `.HGE`: placed enemies and objects

Line numbers are those of `sources/lion.s`. Decoder: tools/Decode.java, output
[original/entities.tsv](../../../original/entities.tsv). `.HGE` is the version of the two harder difficulties (2465-2482).

The file is a list of records, sorted by `x`. The search stops at the first one too far to the right (24613-24614).

| Offset | Size | Field (25054-25087) |
|---|---|---|
| 0 | 4 | Size of the record, replaced in memory by the address of the next one (6310-6311) |
| 4 | 4 | Index in the [`.NMY`](nmy.md) of the world. Negative: no enemy, only a place (6312-6322) |
| 8 | 2, 2 | `x`, `y` of the top left corner of the area, in pixels of the map |
| 12 | 2, 2 | `x2`, `y2` of the bottom right corner |
| 16 | 4 | Attached record, counted from 1, 0 for none |
| 20 | 2 | Initial delay |
| 22 | 2 | Flags |
| 24 | 2 each | Parameters |

| Bit | Flag (25066-25073) |
|---|---|
| 15 | `ALREADY_INITIALIZED`: exists now. State of the game: cleared at the start of the stage (6593-6601) |
| 14, 13 | `SMALL_WINDOW`, `LARGE_WINDOW`: how far from the screen it disappears (24907-24910) |
| 12 | `BLOCKED` |
| 11 | `FORE_ENEMY`: drawn in front |
| 10 | `GENERATED_ONLY`: only created by another object |
| 9 | `DEAD`: cleared at the start of the stage |
| 8 | `INIT_ONLY_ONCE` |
| 0-7 | Own to the type of enemy, like the parameters: objects.tsv |

The number of parameters is (size - 24) / 2. The structure names 12 of them, but some records have more: sizes go from 24 to
160 bytes.

The start of the hero is the record whose first parameter is 9999, or -8888 in world 4 when he has the amulet. The screen
starts at its position minus 150 on both axes (6442-6478). Without such a record it starts at 0,0 (6450): 6_1, 7_2 and `2_2.HGE`.

## Versions

Two files of `sources/` differ from the shipped ones (A10):

- `hard_ones/2_2.GEG`: bit 15 of 10 records. No effect, since it is cleared when the stage starts.
- `1_e.GEG`: in the shipped one, record 2 has bit 15 set and 1 parameter of value 0 in place of 6.
