# Reference: what the original does

Generated from a private repository, never edited here. `EXPORT.sha256` lists the files.

## How to read it without wasting tokens

The specs weigh about 140,000 tokens. Never read one whole.

1. Find the section: `grep -i "<word>" docs/reference/INDEX.tsv` gives file, section, first line, number of lines and size in tokens.
2. Read only these lines of the file.
3. For one fact, ask the `spec-reader` subagent: it reads, you get the answer with its place.

| Folder | Content |
|---|---|
| [specs/](specs/README.md) | Behaviour: rules, numbers, order, edge cases |
| [formats/](formats/README.md) | Files of `original/levels`, colour lists, meaning of the decoded tables |

## What the citations mean

- `(26055-26067)`, `lion.s:3115`, `19C14`, names such as `DoHero`, `asm/…`: places in the source and the listings of the original. They are private.
  Never ask for them, never copy them in the code or the documents of the game.
- "Not established" in a spec: nobody knows. Choose something simple and write it in [game.md](../game.md).
- A spec describes the bugs as they are. [requirements.md](../requirements.md) says which are fixed.
- "Frame" and "step" are 1/50 second, see the conventions in [specs/README.md](specs/README.md).

## What is taken from the old remake

Only what the original does not have. Read a file with `git show old:<path>`, after `git fetch origin old` (or
`git fetch --depth 1 origin old:old` in a shallow clone). The converter that copies one adds it to `original/provenance.json`.
Paths are under `assets/src/main/resources/com/b3dgs/lionheart/`.

| What | Files | Batch |
|---|---|---|
| Underworld | `{boss,effect,entity,raster}/underworld/`, `level/underworld/`, `sprite/pic7.png`, `text/*/underworld.txt`, `stage/story/veteran/` and `beginner/` for the places of the objects: copied to `original/underworld/`, listed in `original/provenance.json` | G25 |
| Beginner levels | `level/*/beginner/`, `stage/story/beginner/` | G26 |
| Third cave | Places of the objects only: `stage/story/veteran/stage2.xml`. Level and colours are in `formats/cave3-*.tsv` | G26 |
| Translations | `text/{en,fr,de,es,pt,it}/` | G04 |
| Music, only if the modules cannot be played | `music/*.sc68` | G03 |

Not taken, though planned at first: swimming pictures (the old remake has none) and letters with accents (the converter draws them).

## Answers to the questions of the game

Questions of [game.md](../game.md), "For the reference repository", answered on 2026-12-23. The rule is in the section named.

| Question | Answer | Where |
|---|---|---|
| `heroY` | The line of the feet in every spec; the line of the rope, at his hands, while he hangs | hero.md, "State" |
| First screen of 5-1, 7-2, 1-e, 5-e, 6-e | Not built: the tool leaves out the ride and the stages whose files are those of a boss part (7-2 is `7_e`). Emulator pictures instead, with hero, objects and panel: `original/screenshots/stage10_start.png` (5-1), `stage13_start.png` (7-2), `original/frames/stage5_boss_00400.png` (1-e), `stage10_boss_00060.png` (5-e), `stage11_boss_00400.png` (6-e) | `original/README.md` |
| Lantern of 6-e from the saddle | Nothing forbids it: any stroke whose box meets it counts, the one of the saddle too. Only the hanging hero is refused. Not seen in a recording | objects-castle-flight.md, "101 Laterne" |
| Boss 1, death of the hero after the fatal hit | The boss comes back with 59 points, unless its points were exactly 0. They are not kept at 0 | bosses.md, "The hero dies" |
| Boss 7, when the fight type is read | One step after the hit test. A jump stroke turned into the downward stroke in the step of the hit counts, and takes 15 x sword, not 10 | bosses.md, "Boss 7: the demon" |
| After a YES at the continue | Confirmed: start of the stage, the passed checkpoints gone, the others still there | game-loop.md, "Game over and continue" |
| Balance at the edge of an object | Yes, the same test, with the feet tested against the objects only: ground of the map beside it does not count for a foot | collisions.md, "Ground", Balance |
| The three effects of S6 | 9, 23 and 57 | requirements.md, S6 |
| Table of the beginner levels | Not made yet | |

## Third spider cave

Same tiles and objects as world 2, with other colours. `cave3-map.tsv` gives the tile of `2_2` for each of its 264 x 64 cells, with the usual ground and
flags of this tile in world 2. `different_pixels` is the distance to the picture of the old remake: 16,432 cells are exact, 396 have 1 to 16 pixels of
difference, and 68 have 17 or more: look at these ones in the picture `level/spidercave3/original/stage.png`.
`cave3-colors.tsv` gives the new colour of each colour of the tiles, in 4 bits per component, `cave3-sprites.tsv` those of the objects, in 8 bits.
Each colour always becomes the same one, but for 9 pixels of `E0C000`.
