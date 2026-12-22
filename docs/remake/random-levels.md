# Random levels

A level made at each start from a number, the seed: 10 to 14 blocks cut from the maps of the swamp, joined one after the other,
with their pickups. It is a mode of the launcher menu. Each level can be ended: the real hero proves it.

## Scope

Covered: the random levels of requirement E7 ([requirements.md](../requirements.md)): the blocks, the joiner, the mode, the proof.
Elsewhere: the questions and their defaults ([transition-and-random-levels.md](transition-and-random-levels.md)), the menu
([launcher.md](launcher.md)), the tool that finds a route ([levels.md](../levels.md), "Can this place be reached"), the tool that cuts
the blocks ([editor.md](../editor.md), "The blocks of the random levels").

Units: cells of the level (16 pixels, one meter), x from the left, rows from the bottom; steps of 1/50 second.

## State

| What | Where | Default |
|---|---|---|
| Seed, 0 to 9999 (`Options.SEEDS`) | Member `seed` of `options.json`, changed in the menu | 0 |
| Level of the seed | In memory, as the two files named by the stage file, for the time of the play (`random.RandomStage.makeFiles`) | None |

Nothing else is kept: the level is made again from the seed. The play itself has its usual seed: only the level follows this one.

Files in `worlds/random/`. The code names none of them but by the story of the mode and by their place beside the level file:

| File | Content |
|---|---|
| `stage.json` | The stage: theme and tiles of 1-1, music `1-x` song 0, difficulty `normal` only, the actors of the four pickups. Its member `level` names `worlds/random/level.json`, a file that does not exist: the joiner makes it, with `placement.json` |
| `blocks.json` (`lionengine.blocks`) | The cells and the marks of each block, its left and right sides named `ground` |
| `places.json` (`lionheart.blocks`, `random.PlacesFile`) | What a block of the engine does not hold: the row of the ground on its two sides, its pickups; and `sky`, the tile around the blocks |

`blocks.json` and `places.json` are written by `editor.RandomBlocks` from the table `RandomBlocksTable`, never by hand.

## Constants and tables

### The blocks

![The 27 blocks with their number](../pictures/random/blocks.png)

Columns and rows: the rectangle in the map of the stage. Size: of the block, its ground continued on both sides. Entry, exit: the row of
the ground on each side, from the bottom of the block. Route: the steps from its entry to its exit. The yellow frames of the picture are the pickups.

| No. | Block | Stage | Columns, rows | Size | Entry, exit | Pickups | Route |
|---|---|---|---|---|---|---|---|
| 1 | `flat-crag` | 1-3 | 457 to 461, 42 to 55 | 11 x 14 | 5, 5 | - | 155 |
| 2 | `flat-stones` | 1-3 | 462 to 472, 42 to 55 | 22 x 14 | 5, 5 | - | 245 |
| 3 | `flat-creepers` | 1-2 | 395 to 404, 37 to 56 | 11 x 20 | 6, 6 | - | 155 |
| 4 | `flat-bump` | 1-2 | 63 to 70, 46 to 62 | 22 x 17 | 4, 4 | - | 212 |
| 5 | `flat-dip` | 1-3 | 424 to 434, 8 to 25 | 22 x 18 | 6, 6 | - | 220 |
| 6 | `flat-spires` | 1-3 | 299 to 308, 23 to 37 | 11 x 15 | 6, 6 | - | 155 |
| 7 | `flat-mound` | 1-1 | 278 to 283, -3 to 11 | 11 x 15 | 6, 6 | - | 134 |
| 8 | `hut` | 1-1 | 128 to 143, 44 to 62 | 22 x 19 | 6, 6 | 13 crystals | 245 |
| 9 | `nook` | 1-1 | 278 to 281, 7 to 21 | 11 x 15 | 6, 6 | 1 big potion | 155 |
| 10 | `spikes-crystals` | 1-1 | 176 to 184, 0 to 13 | 11 x 14 | 5, 5 | 4 crystals | 164 |
| 11 | `spikes-pairs` | 1-3 | 482 to 496, 42 to 56 | 22 x 15 | 5, 5 | - | 255 |
| 12 | `spikes-row` | 1-3 | 502 to 508, 42 to 56 | 11 x 15 | 5, 5 | - | 166 |
| 13 | `hole-1` | 1-3 | 304 to 316, 23 to 37 | 25 x 15 | 6, 6 | - | 270 |
| 14 | `holes-1-2` | 1-3 | 34 to 50, 27 to 37 | 22 x 11 | 5, 5 | - | 245 |
| 15 | `hole-3` | 1-3 | 24 to 37, 27 to 37 | 22 x 11 | 5, 5 | - | 245 |
| 16 | `hole-4` | 1-2 | 124 to 129, 12 to 23 | 28 x 12 | 7, 7 | - | 293 |
| 17 | `hump` | 1-2 | 408 to 424, 62 to 78 | 19 x 17 | 7, 7 | - | 225 |
| 18 | `pit-rope-short` | 1-2 | 93 to 124, 48 to 68 | 34 x 21 | 10, 10 | 1 big potion | 341 |
| 19 | `pit-rope-long` | 1-2 | 362 to 393, 33 to 52 | 34 x 20 | 10, 10 | - | 341 |
| 20 | `chasm-rope` | 1-1 | 167 to 193, 0 to 17 | 38 x 18 | 8, 8 | 4 crystals | 414 |
| 21 | `valley` | 1-2 | 337 to 363, 60 to 81 | 38 x 22 | 9, 9 | 1 small potion | 341 |
| 22 | `slope-up` | 1-1 | 109 to 127, 38 to 59 | 38 x 22 | 4, 12 | 6 crystals | 380 |
| 23 | `slope-up-palms` | 1-2 | 123 to 142, 50 to 77 | 38 x 28 | 8, 16 | - | 380 |
| 24 | `slope-up-short` | 1-1 | 67 to 78, 0 to 21 | 30 x 22 | 6, 10 | - | 295 |
| 25 | `slope-down` | 1-2 | 107 to 123, 13 to 35 | 38 x 23 | 14, 6 | - | 327 |
| 26 | `slope-down-short` | 1-2 | 306 to 318, 22 to 39 | 30 x 18 | 9, 5 | - | 268 |
| 27 | `slope-down-spire` | 1-2 | 408 to 425, 74 to 91 | 30 x 18 | 10, 6 | - | 268 |

- The ground of the swamp repeats 11 columns (`RandomBlocksTable.PATTERN`). Every block starts with the first and ends with the last,
  so each fits after each: 784 pairs with the two pieces below, none refused, no pair of tiles that the maps never show.
- `start` and `end`, the pattern alone (11 columns), come before the first block and after the last.
- `flat-*`, `hut`, `nook`: a walk. `spikes-*`: cells that hurt, 2 or 3 wide. `hole-*`: the name gives the cells to jump, no ground under
  them. `hump`, `pit-*`: steep slopes, 4 rows. `chasm-rope`: two holes of 4 cells beside an island 3 rows lower, or the rope.
- No enemy, no moving platform, no trunk that holds the ground (the ground hangs, as in parts of the maps).

### The joiner

| Constant | Value | Meaning |
|---|---|---|
| `BlockChooser.MIN_BLOCKS`, `MAX_BLOCKS` | 10, 14 | Blocks of a level |
| `BlockChooser.DIFFERENT` | 6 | A block is none of the 6 before it |
| `BlockChooser.HEIGHTS` | 26 | Rows between the lowest and the highest ground of a seam, at most |
| `BlockChooser.START_HEIGHT` | 12 | Ground of the start over the lowest allowed |
| `LevelPoints.CHECKPOINT_BLOCKS` | 4 | Blocks from the start to the first checkpoint, then to the next |
| `LevelPoints.EXIT_COLUMNS` | 6 | Columns from the last seam to the exit |
| `JoinedLevel.UNDER` | 4 | Rows of sky under the lowest cell of the blocks |
| `JoinedLevel.OVER` | 14 | Rows over the ground of each seam, at least |

Over the seeds 0 to 999 a level has 184 to 433 columns, 307 for the median. The table of the seeds is
[random-levels-seeds.tsv](../random-levels-seeds.tsv).

## Each step

The level of a seed (`RandomStage.makeFiles`):

1. A random source of the engine (`RandomSource`) takes the seed and draws the count of blocks.
2. Until the count is reached, a draw takes one of the blocks that can come next, in the order of the file: its left side has the name of
   the right side before it, it is none of the 6 before, and the ground after it stays between the two heights.
3. The pieces are laid from the left: `start`, the blocks, `end`. Each one is moved up or down so that its ground on the left is on the row
   of the ground before it.
4. The lowest cell goes 4 rows over the bottom. The height of the level is the highest cell of the pieces, or 15 rows over the ground of a seam.
5. Every cell outside the pieces is sky (`sky`): over a block, under it, and in its holes.
6. The first column gets the mark of a wall on its right and the last one of a wall on its left, over the ground: the hero cannot leave.
7. The start is on the last column of `start`. A checkpoint is on the entry of the blocks 5, 9 and 13, if the level has them. The exit is one
   cell on the ground of `end`.
8. The pickups of each block follow it. The two files are written: the same seed gives the same bytes on every machine.

The exit of a block is the entry of the next: the last column of a block, where the hero stands with flat ground on both sides.

## Events

The mode `RANDOM` (`menu.GameMode.hasSeed`) plays its own stage as the training does, the start of `stories/random/story.json`.

| Event | What follows |
|---|---|
| Start in the launcher menu | The level of the seed at once: no introduction nor loading picture, the stock of a new game, the strength of the strokes of the difficulty |
| Death | The last checkpoint of the same level, else its start |
| Game over | 2 lives are given back and the same level starts again from its start |
| Exit | The seed becomes the next one, written at once, then the launcher menu, without time |
| Quit | The launcher menu, the seed kept: the same level can be played again |

## Edge cases

- After the seed 9999 comes 0.
- A fall in a hole has no ground at all under it: a life is lost at the bottom of the level, within 4 seconds from the highest ground.
- The spikes, holes and pits are the same in every difficulty. No block is kept for hard.
- Once the cheat mode was on, the exit does not change the seed, as it gives no time in the speedrun.
- Another set of blocks, or another order of the file, makes other levels of the same seeds: a seed is worth for one version of the game.

## The proof

`random.BlockRoutes` (tests) searches once the route of each block with the real hero, from rest on its entry to rest on its exit, in a level of
this block alone, and keeps it in `game/src/test/resources/routes/`. The route of a level is those of its blocks, then the one to the exit
(`end`). `random.SeedRun` builds the level of a seed and replays its route from the start: the seeds 0 to 999 are all ended, without a life or a hit
point lost, and no route drifts at a seam. Times: [levels.md](../levels.md), "The random levels".

After a change of the blocks, write the two files, then the routes, then the table again ([levels.md](../levels.md) gives the commands).

## Tests

| Test | What it asserts |
|---|---|
| `random.RandomLevelsTest` | The route of each block, 50 seeds of the thousand ended, a fall in a hole |
| `random.BlockChooserTest` | The blocks of the seed 0, the rules of the choice over 1,000 seeds, every block chosen |
| `random.JoinedLevelTest` | Seams, points, cells, walls, pickups, two builds equal byte for byte |
| `random.PlacesFileTest` | Format, documents refused, blocks and places that do not match |
| `editor.RandomBlocksTest` | The committed files are those of the tool; no pair of tiles never seen at the 784 seams nor in a level of every block |
| `scene.LauncherFlowTest#testRandom`, `#testRandomQuit` | The mode from the menu and back, the same level after a game over, the seed after the exit and the quit |
| `menu.LauncherModelTest#testSeed`, `menu.LauncherPanelsTest#testHomeRandom` | The seed (`menu.LauncherSeed`) and its row |

## To be defined

| Subject | Choice taken |
|---|---|
| Blocks | 27, to be judged by the owner on the picture |
| Ledge to hang on | None: the maps of the swamp have no cell with the mark `climbing` |
| Long steep slides, steps up of 4 rows, burrow under a mound | Left out: their ground cannot be continued without a pair of tiles never seen |
| Creepers that a rectangle cuts, trunks under the ground | Taken away by the tool |
| Length | About 300 columns, a little more than the 250 asked |
| Seed | Changed one by one, held to repeat; it is not typed |
| Checkpoints, exit | Nothing is drawn there, as in the training |
| Texts `launcher.mode.random`, `launcher.seed`, `launcher.hint.seed` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
