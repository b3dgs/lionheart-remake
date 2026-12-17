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
| Underworld | `{boss,effect,entity,raster}/underworld/`, `level/underworld/`, `text/*/underworld.txt`, `stage/story/veteran/` for the places of the objects | G25 |
| Beginner levels | `level/*/beginner/`, `stage/story/beginner/` | G26 |
| Third cave | Places of the objects only: `stage/story/veteran/stage2.xml`. Level and colours are in `formats/cave3-*.tsv` | G26 |
| Translations | `text/{en,fr,de,es,pt,it}/` | G04 |
| Swimming pictures | `hero/valdyn/Valdyn.png`, animations in `hero/valdyn/Valdyn.xml` | G03 |
| Letters with accents | `sprite/font*`, only if the original font lacks them | G04 |
| Music, only if the modules cannot be played | `music/*.sc68` | G03 |

## Third spider cave

Same tiles and objects as world 2, with other colours. `cave3-map.tsv` gives the tile of `2_2` for each of its 264 x 64 cells, with the usual ground and
flags of this tile in world 2. `different_pixels` is the distance to the picture of the old remake: 16,432 cells are exact, 396 have 1 to 16 pixels of
difference, and 68 have 17 or more: look at these ones in the picture `level/spidercave3/original/stage.png`.
`cave3-colors.tsv` gives the new colour of each colour of the tiles, in 4 bits per component, `cave3-sprites.tsv` those of the objects, in 8 bits.
Each colour always becomes the same one, but for 9 pixels of `E0C000`.
