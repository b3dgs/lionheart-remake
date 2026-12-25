# Beginner levels

The levels of the difficulty beginner: those of the old remake, in tiles and objects of the original. They make a story of their own,
shorter than the original: one stage by world.

Sources: the branch `old` at `46c2eeb`, its seven levels `level/<world>/beginner/<name>.lvl` with their picture `stage.png` and the twelve
stage files of `stage/story/beginner/`. No code is copied and no picture is added: the levels play on the tilesets, the sprites and
the themes of the original. "On `old`" is the old remake, the rest is the game.

![The swamp, the spider cave, the ancient town, the lava, the ride to the airship, the dragonfly, the tower, the secret stage and the Underworld](../pictures/beginner/levels.png)

## Scope

| Requirement | Here |
|---|---|
| P1, a difficulty is data, its levels included | `"levels": "beginner"` of `difficulties/beginner.json`: the chain of the story, the levels |
| E6, import of a level rip | The match of each cell of a `stage.png` with the tiles of the original stage it was made from |

The beginner levels of the Underworld are in [underworld.md](underworld.md). The other story sets (Desert, third cave, custom) have no
beginner level: beginner plays their normal ones.

## The chain

A story file has an optional member `chains`: for a version of the levels (`levels`), another `start`, `stages` and `cheats`
(`stage.StoryChain`). `StoryFile.getChain(levels)` gives the story with the chain of the difficulty, or the story itself.
`StoryFile.getChain(levels, stage)` serves a stage started alone (playtest, editor, stage key): the chain that holds it.

Owner, 2026-12-25: the story of the beginner has one stage by world, and only the last one, Norka, is the one of the original.

| Stage | Size, tiles | Theme, songs, actors and rules of | On `old` | Ends by |
|---|---|---|---|---|
| `swamp` | 381 x 50 | 1-3 | `stage1.xml` | The switch to `swamp-boss`; the secret exit to `spider-cave` |
| `swamp-boss` | The map of `swamp` | 1-e | In place | The victory: `ancient-town` |
| `spider-cave` | 156 x 30 | 2-1 | `stage2.xml` | Its exit: back to `swamp` |
| `ancient-town` | 381 x 50 | 3-3 | `stage6.xml` | Its exit: `lava` |
| `lava` | 381 x 50 | 4-1 | `stage7.xml` | The victory, fought in place: `airship`; the secret exit to `secret` |
| `secret` | 231 x 50 | 8-1 | `stage8.xml` | The amulet: back to `lava` |
| `airship` | 384 x 20 | 5-1 | `stage9.xml` | The switch to `airship-boss` |
| `airship-boss` | 146 x 64 | 5-e | `stage9.xml` | The victory: `dragonfly` |
| `dragonfly` | The map of 6-1 | 6-1 | `stage10.xml` | The switch to 6-e, as in the original |
| `tower` | 43 x 153 | 7-1 | `stage11.xml` | Its exit: `norka` |
| `norka` | 7-2, unchanged | 7-2 | `stage12.xml` | The victory: the extro |

- The spider cave has no amulet. The way back to the swamp starts at its entry `amulet`, where the secret exit is then a plain
  checkpoint, as the way back of 4-1 in the original. The save keeps it: optional member `returned` of `saves/<story>-<difficulty>.json`,
  `false` when missing (`StoryRun.isAtReturn`). With the amulet the member stays `false`: the amulet alone tells it.
- The stages 3 to 5 of `old` are the Underworld: it is a story set of its own in the game ([underworld.md](underworld.md)).
- A loading picture is shown at the first stage of each world of the script, never at a return.

## Tables

The converter `beginner` (`convert.beginner.BeginnerConverter`) reads one pair of tables by stage, beside its class in the resources of
`convert`, and writes `worlds/<world>/levels/<stage>/`. Its list is `gallery/beginner.json`.

`<stage>-map.tsv`, one line by cell that is not blank, y down from the top:

| Column | Meaning |
|---|---|
| `x`, `y` | The cell |
| `tile` | The tile in the tileset of the original stage |
| `ground`, `flags` | Its ground byte and its marks in the original, hexadecimal: those of the cell of the original with this tile whose neighbours, two cells around, are the most alike |
| `different_pixels` | Pixels of the cell of `stage.png` that differ from the tile, 0 to 2 |

The match: each cell of 16 x 16 of a `stage.png` against every tile of the tilesets of the original, colours compared as the 12 bits of the Amiga.

| Stage | Cells that differ |
|---|---|
| `swamp` | None of 19,050 but 38 cells of the row 41, crossed by a line drawn on the picture. The tile of (16, 46) is in no map of the original: it has no ground |
| `spider-cave` | 11 of 4,680, by 29 pixels in all |
| `ancient-town` | 1, by 1 pixel |
| `lava`, `secret`, `tower`, `airship` | None |
| `airship-boss` | 14, by 1 or 2 pixels: the picture of `old` has fewer colours |

`<stage>-objects.tsv`, one line by object, in the form of `entities.tsv` of the original (`enemy`, corners in pixels, `attached`, `delay`,
`flags`, `params`), with its `source`: the entity of the old stage file, or the record of the original it is copied from.

- An entity takes the enemy of the set of the original with the same behaviour, its parameters from the same object of the original
  when `old` gives none. The places are those of `old`, moved to the grid of the original.
- The vines that a stroke destroys need the records "destroy generator" of the original: 25 in `swamp`.
- The bosses and their arena keep the records of the original.

## Boss of the swamp

The arena of the swamp is the one of 1-3, against the right side of a map 229 columns narrower and 28 rows lower. The places of the
boss are numbers of its type file, in pixels of the map of 1-e. The value `map` of the type (`[9760, 1248]`, width and height)
says which map they are measured in: `scene.BossSwitch` moves them by the difference of the widths and measures the heights from the
bottom. In 1-3 the difference is 0.

## Tests

- `convert.beginner.BeginnerConverterTest`: each cell of the tables is in its level, the objects, the exits, no picture.
- `scene.BeginnerPlaytestTest`: a recorded route ends each stage without a death ([levels.md](../levels.md), "The beginner routes").
- `scene.WholeStoryTest`: the whole chain, both secret ways, the save of the return.
- `stage.StoryFileTest`, `StoryRunTest`, `save.ProgressFileTest`: the chains, the return, its save.

## Decisions

Owner, 2026-12-25:

- The Underworld stays outside the beginner story, where `old` has it between the swamp and the ancient town.
- `swamp` has the colours of 1-3, `spider-cave` those of 2-1 and `ancient-town` those of 3-3, the stages whose tiles and objects
  they share. `old` names no other.
- The dragonfly keeps the map of the original with the objects of `old`, fewer than in 6-1.
