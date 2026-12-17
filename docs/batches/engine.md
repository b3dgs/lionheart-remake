# Engine batches (b3dgs/lionengine, branch `main`)

What the game needs and the engine lacks, read in its documents on 2026-12-17 at `8e1b9e91`. The rules of LionEngine apply: feature page
validated by the owner, then code. The engine documents never cite the original game beyond "a game needs".

- Skill `engine-batch` for every batch. One pull request per line of the dispatch table.
- Numbers: the highest seen were ADR-0422 and OQ-278. The lead runs `python3 -I scripts/dispatch-check.py` and shifts the ranges below if they are taken.
- Facts of the original, if needed: `https://raw.githubusercontent.com/b3dgs/lionheart-remake/main/docs/reference/` + `specs/<file>` or `formats/<file>`. Use
  `curl -s <url> | sed -n '<first>,<last>p'` with the lines given by `INDEX.tsv` there. Never a whole spec.

| Batch | Subject | Model, effort | After | Modules declared |
|---|---|---|---|---|
| E0 | Feature pages of all that follows | Opus, xhigh | | `docs/**` |
| E1 | Steep slopes, sides of tiles | Opus, high | E0 | `physics`, `tilemap`, `traits` |
| E5 | Comparison of frames, playtest rate | Sonnet, medium | E0 | `test-support`, `graphics` (comparison only), `editor` (playtest only) |
| E2 | Ropes and climbing edges | Opus, high | E1 | `physics`, `tilemap`, `traits` |
| E3 | Projectiles, checkpoints, links | Opus, high | E2 | `traits`, `level`, `composition` |
| E8a | Fade between two themes | Opus, high | E5 | `graphics` |
| E4 | Debug drawing of tiles and markers | Sonnet, medium | E3 | `debug` |
| E6 | Blocks, learnt tiling | Opus, high | E3 | `tilemap` |
| E9 | Next level loaded during the play | Sonnet, medium | E3 | `level`, `composition` |
| E7 | Editor: blocks, stage map, import | Opus, high | E4, E6 | `editor`, `editor-swing`, `edit-live` |
| E8b | Editor: themes, palettes | Opus, high | E7, E8a | `editor`, `editor-swing`, `graphics` (generator only) |

Each declared module is `lionengine-<name>/**`, its package of `lionengine-examples`, its feature page, and the sources of its generated documents.

## E0: feature pages

Reserved IDs: OQ-279 to OQ-290. Alone: one session holds the whole, so the pages agree and the owner answers once.

Files to read: `docs/features/README.md`; `tile-map-extensions.md` (Out of scope, points 3, 4 and 11); `level-format.md` (Expected behavior); `playtest-bots.md` (Out of
scope, decision 1); `raster-effects.md` and `background-file.md` (Objective, Out of scope); `docs/engine-features.md`, sections of tile maps, traits, debug. Then the types named there.

Deliver: for each of E1 to E9 a feature page or a new section of an existing one: objective, out of scope, behaviour, type names as proposals, tests, options
with the recommended one first. Change the "Out of scope" that excludes slopes over 45 degrees. No code. Then **all the decisions asked to the owner in one
round**, at most 15, each in two lines with a recommendation. The answers are written, the pages become VALIDATED.

What the game needs:

| Batch | Need |
|---|---|
| E1 | A floor that rises 2 pixels for 1, made of tiles of 16 with a surface that can end inside a tile. Each side of a tile solid or not, whatever its floor: wall on the left only, ceiling only. Damaging, deadly and destructible as marks of a cell, over its tile. A test of contact of an actor with feet of a given width. Rays and rigid bodies may stay out |
| E2 | Horizontal rope and edge as marks of cells: catch when falling, move along, climb up, let go, jump from it. Catch distance and delay before catching again are parameters |
| E3 | Projectile: speed, aimed or not, gravity, life, what it hits, effect at its end. Checkpoint: area, place of restart, order, so the farthest is kept. Exit: link to a level and an entry, with the kind of transition. Both as objects of the level format |
| E4 | Over the game: solid sides, floors, marks of cells; areas, checkpoints, exits, paths, with names. Each family switched apart |
| E5 | Compare a captured frame with a reference: mask, tolerance per colour, share of different pixels, picture of the difference. Playtest scripts at the rate of the loop of the game: today 1/60 s is fixed, the game runs at 50 |
| E6 | Learn from existing maps which tiles go side by side. Fill a drawn shape with them, keep what is outside, always the same result for the same seed. Say where nothing fits. Blocks of tiles with named sides |
| E7 | Brush and blocks in the level tab, stage map with the links, import of a level from a picture and a tileset, with the cells not found |
| E8 | A theme file: sky, gradation by line, tints, layers, floor in perspective, water. Fade from one to another, by time or by position. Generator from a few colours, with an optional limit to 4 bits per component |
| E9 | Background loading exists (`AsyncLoading`, `WorkerPool`). Missing: a whole level with its tilesets loaded while playing, then changed in one step without a long frame |

Acceptance: `check-docs.py` OK. Each page gives its batch everything, so that the batch reads only it.

## E1 to E9: common to all

Files to read: the feature page written by E0, the classes it names and their tests. Nothing else up front.
Build tier: standard. E5 and E9: full, for the Android run.
Docs: the standard list of the skill. Add an example, as the engine does for each capability.

| Batch | Reserved IDs | Tests that prove it |
|---|---|---|
| E1 | ADR-0423 to 0425 | An actor walks up and down 2:1, 1:1 and 1:2 slopes in both directions, over each change of slope, without leaving the ground, at 1 to 4 pixels per step. One-sided walls. The existing tests unchanged |
| E2 | ADR-0426 to 0427 | Catch, move, climb, let go, jump. No catch again before the delay. Two ropes 2 tiles apart |
| E3 | ADR-0428 to 0430 | Aimed shot reaches a fixed target. Farthest checkpoint kept when walking back. A link with a missing target refused at reading |
| E4 | ADR-0431 | Commands drawn for a map of each kind. No allocation when off |
| E5 | ADR-0432 to 0433 | Same frame, one pixel changed, mask, other size. A script at 50 gives the same report twice |
| E6 | ADR-0434 to 0435 | A map is learnt, a part of it erased then filled: every pair of neighbours was seen in the source. Measure and report, on the maps of the showcase, the share of cells without a solution |
| E7 | ADR-0436 to 0438 | Each tool as an operation that can be undone, headless. Import of a picture made from a known level gives this level |
| E8a, E8b | ADR-0439 to 0440, 0441 to 0442 | Frames at 0, 50 and 100 % of a fade. Limit to 4 bits. Round trip of the file |
| E9 | ADR-0443 | Longest step during the load and the change, on the JVM and Android, under the budget of the engine |

After the merge: the lead asks for the pin of `lionheart-remake` to move, in its next batch, with `scripts/engine-pack.py`.
