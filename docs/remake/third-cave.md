# Third spider cave

A cave of the old remake that the original does not have: the stage `2-3`, made of the tiles and the objects of world 2 in other
colours, without a picture of its own.

## Scope

| Requirement | Here |
|---|---|
| W4, third spider cave with a colour shift | The level, its objects, the shift, how the theme applies it |
| W2, a story is a level set | The story set `third-cave` of the launcher menu ([launcher.md](launcher.md), "Story sets") |

The rules of the objects are those of the original: [objects-swamp-tower.md](../reference/specs/objects-swamp-tower.md), "Type 27: small
spider" and "Type 28: big spider"; [objects-common.md](../reference/specs/objects-common.md), "Pickups" and "Type 12: revive point".

## State

None of its own: the stage plays as any other, and the save of the set is `saves/third-cave-<difficulty>.json`.

## Constants and tables

### Files

The converter `cave` (`convert.cave.CaveConverter`) writes the files, under `worlds/world-2/`. Its list is `gallery/cave.json`.

| File | Source |
|---|---|
| `levels/2-3/level.json` | Tiles: [cave3-map.tsv](../reference/formats/cave3-map.tsv), 264 x 64 cells, on the tileset `2-1` that 2-1 and 2-2 share. Places: the old stage file |
| `levels/2-3/placement.json` | The objects of the old stage file, 123 records |
| `levels/2-3/stage.json` | Actors, roles and rules of 2-2 (music `2-x`, song 0, `heroLine` 17, world 2). `hard` has the level of `normal`. No loading picture |
| `theme/2-3.json` | Palette of 2_2 (`original/stages.tsv`), [cave3-colors.tsv](../reference/formats/cave3-colors.tsv), [cave3-sprites.tsv](../reference/formats/cave3-sprites.tsv). Its provenance is in `theme/provenance-override.json` |

The old stage file is `stage/story/veteran/stage2.xml` of the branch `old`, copied as it is to the resources of `convert`
(`convert/cave/stage2.xml`). Its places are in tiles, y from the bottom.

### Colour shift

`tints` of the theme file (`theme.ThemeTints`) has two optional members, objects of `"<colour>": "<new colour>"`. A key is a colour of the
palette at full or half brightness, as three hexadecimal digits; any other key is refused.

| Member | Meaning | Here |
|---|---|---|
| `shift` | New colour in every register of the stage, those at half brightness too | The 43 rows of `cave3-colors.tsv` |
| `objects` | New colour on the objects alone, after `shift` | 131 to 123, 373 to 357, 400 to 304, 444 to 444, A66 to 86A |

`objects` holds the colours of `cave3-sprites.tsv`, rounded to 4 bits, that `shift` misses by more than one step of 4 bits. The five
colours above do so: the tiles show 131, 369, 021, B45 and A66 there.

| Rows of `cave3-sprites.tsv` | Number | Drawn |
|---|---|---|
| Given by the registers of the tiles | 53 | The colour of the table, within one step by component |
| Given by `objects` | 5 | The same |
| `443322`, `775544` | 2 | Not colours of 2-2: the pictures of the old remake had some objects in the colours of 2-1. These pixels are of the registers 4 and 3, drawn 322 and 444 |
| `E0C000` to `5CA7D6` | 1 | 5 pixels of the old picture; the 194 others of this colour become `E000C3`, drawn E0C |

14 colours of the palette of 2_2, at full or half brightness, are in neither table and keep their value. The tiles of the cave show two
of them, 556 and 113, in 14 pixels of the map, and A66 in 515. The hit flash has the register 17, 8B8, one of the 14.

## Placement

The feet of an object of 16 pixels are at the bottom of the tile `ty`. The old picture of the big spider is larger: its middle is 32
pixels left of `tx`, its feet 4 tiles under `ty`. All are put on the floor found there, up to 48 pixels higher.

| Old object | Number | Record | Parameters |
|---|---|---|---|
| Checkpoint, the first | 1 | Type 12, enemy 8 | 9999, the start: the hero at 56, 31 |
| Checkpoint | 3 | Type 12 | 0, at 106, 42; 164, 42 and 213, 20 |
| Checkpoint with `next` | 1 | Type 12 | -5 as in 2_2, the exit at 260, 8 |
| `Spider1` with a `patrol` | 40 | Type 27, enemy 0, flag 0 of the record for the 15 on the ceiling | 11, 0, 24, 10 |
| `Spider1` that follows | 14 | Type 27 | 16, 80, 0, 10: it waits, then hunts at 80 pixels, the distance of the old one |
| `Spider1`, `follow` false, no `patrol` | 6 | Type 27 | 16, 1, 0, 10: it stands still |
| `Boss` | 3 | Type 28, enemy 3 | 150, 70, 220 as the first of 2_2; 150, 70, 250 and `LARGE_WINDOW` for the one before the exit, as in 2_2 |
| `Talisment` | 46 | Type 5, crystal | 0 |
| `PotionLittle`, `PotionBig` | 5, 1 | Types 38 and 39 | 0 |
| `Life` | 3 | Type 40 | 0 |

- **Patrol.** The old spider walks 48 pixels to the left of its place and back, at 0.35 x 2 pixels per step. The record starts at the
  middle of this walk, 24 pixels to the left, with half of it as parameter 3 and 0.7 x 16 = 11 as speed. `offset`, 0 to 12 pixels, moves
  the record: spiders of the same place do not walk as one.
- **Ceiling.** A spider with a patrol is on the ceiling when the cell above it is a ceiling and the one below has no floor. The search of
  a spider on the ceiling only finds floors, so the 42 cells above these walks get one (marks `FLOOR` and `FLOOR_HALF`), as the maps of
  the original have (ground byte 30 in place of 10).

## Input

None of its own.

## Each step

1. `theme.ThemeParts` reads the theme: 32 colours, the 64 registers, then `shift` and `objects` (`palette`, `objects`).
2. The tiles are drawn as those of 2-2: each pixel of the shared picture is a register of 2-1 (`view.PictureSetup`), shown in the colour
   of this register in the theme.
3. The objects use the same registers and the same sheets (`view.ActorSprites`). The pixels of the registers that `objects` changes take
   their colour when the sheet is loaded, and no register: a list of colours by line or a water would not change them. The cave has none.

## Events

The set `third-cave` (`stories/third-cave/story.json`) is the third of `stories/stories.json`, after `underworld`. It has one stage and the four difficulties
of the original story. At the exit the story ends as the set `custom` does: the ending of the game plays, then the menu comes back, and
the next game of the set starts at 2-3. A stage mode plays the stage alone.

## Edge cases

- The exit of the level file needs a level: it names its own, which no link of the story uses.
- `world.json` of world 2 lists the stages of the original only.

## Display between steps

As the other stages.

## Tests

| Test | Rule |
|---|---|
| `convert.cave.CaveConverterTest` | Each cell and the count of each tile, marks, places, a record of each kind, theme, same bytes, refusals |
| `view.Cave3ColoursTest` | No picture; registers; only colours of the palette in three frames; each colour of the shift drawn along the cave; the 61 rows of the objects; each pixel of each sheet |
| `scene.Cave3StageTest` | Load in `normal` and `hard`, start, counts by type, objects around the hero, walks on the ceiling, left end, exit, story set |
| `theme.ThemePartsTest#testShift` | The members `shift` and `objects` |

## To be defined

| Point | Choice taken |
|---|---|
| A spider that stands still: type 27 has none, as 0 for both the hunt and the walk makes it hunt at once | Hunt at 1 pixel: it moves only once the hero is in it |
| Side that an old spider looks to (`mirror`) | Left out: type 27 looks to the hero |
| Old big spider: it walks 80 pixels, then attacks in a fixed order, and pushes the hero back | The big spider of world 2, with its area of 220 or 250 pixels |
| Points of the spiders: the old small one has 1 | Those of world 2: 10 and 70 |
| Hard version: the old remake has one level | The same level |
| The old stage leads to the third stage of its story | The set has this stage only |
| Place of the set in the launcher menu | After the original story and `underworld`, before `custom` |
| Colours that no table gives, the hit flash among them | Those of 2-2 |
| Playtest of the stage | None: no route was searched, the way to the exit was not played from start to end |
