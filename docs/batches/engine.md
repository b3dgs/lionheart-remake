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
| E10 | Climb down from a line, issue #1382 | Opus, high | E2 | `traits` |
| E11 | Sprite frame drawn by a level drawing of the editor, issue #1397 | Opus, high | E7 | `editor`, `editor-swing` |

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


## E10: climb down from a line

Issue [#1382](https://github.com/b3dgs/lionengine/issues/1382), written by the game on 2026-12-18: a hero standing on a rope climbs down in
51 steps of 1/50 s to hang from it (the original: `specs/hero.md`, "Down" and "Climb"). `HangSystem` climbs only up. Flow A, full: a public contract
grows, so one ADR.

Files to read: the issue; `docs/features/ropes-and-climbing-edges.md`; `HangSystem`, `Hanger`, `HangState`, `HangEvent`, `HangListener` and their tests;
`RopeExample`. Nothing else up front.
Build tier: standard. Reserved IDs: ADR-0444; a new `REQ-STD-*` only if the decisions do not fit in `REQ-STD-024`.

Decisions of the owner, option A recommended. "Accept all A" in the paste line is the validation, written in "Decisions of the owner" of the feature page:

| Decision | A | B |
|---|---|---|
| 1. Call | `HangSystem.descend(id)`, the mirror of `climb(id)`: `false` with nothing changed when it does not apply | `climb(id)` goes down when the object stands on a line |
| 2. Lines | A line under the feet: the cells under the bottom of the box whose marks meet a kind with `climb` set that the hanger catches (`setKinds`), at the height of the kind; the object grounded on it | Ropes only: kinds with `move` and `climb` |
| 3. Refused | In the air, no such line, or the box hanging from the line overlaps a shape of `setShapeQuery` | Only in the air |
| 4. During the climb | `CLIMBING` for `getClimbDuration()`, `getClimbLeft()` counts down, no gravity and no fall; the transform moves at the end, as for `climb` (the animation is the game's) | The transform slides along the climb |
| 5. Direction | `Hanger.isDescending()`, the state `CLIMBING` both ways: no new value of an enum a game may switch on | A new `HangState.DESCENDING` |
| 6. Events | `CLIMB` at the start, as `climb` sends it, `isDescending()` telling the direction; `CATCH` at the end, hanging from the line, hands on it, X of the hands kept, velocity 0, not grounded | A new `HangEvent.DESCEND` |
| 7. Feature page | The page `ropes-and-climbing-edges.md` gains the climb down in its objective, behavior, tests and a batch 2; "standing and walking on a rope" stays out of scope but for the climb down | A new feature page |

Tests that prove it: an object standing on a rope line and one on a ledge line climb down: `true`, `CLIMBING` with `isDescending()` for the duration,
then `HANGING` with the hands at `getLineY()`, the listener told `CLIMB` then `CATCH`; then it moves along, climbs up, lets go, jumps as before.
`false` and nothing changed in the air, on a line of a kind without `climb`, on a kind the hanger does not catch, and when the hanging box would
overlap a solid shape. The existing tests unchanged. `RopeExample` climbs down once. The device test of the ropes on the API 26 emulator if the tier asks.

Then: answer the issue with the pull request, close it at the merge.

After the merge: the lead asks for the pin of `lionheart-remake` to move, in its next batch, with `scripts/engine-pack.py`. After E10, that batch
also replaces the ropes and ledges of `hero.HeroContacts` by `HangSystem` (open point "Hang of the engine").

## E11: a sprite frame drawn by a level drawing

Issue [#1397](https://github.com/b3dgs/lionengine/issues/1397), written by the game on 2026-12-19: a game draws the records of its own placement file
over the level view with a `LevelDrawing`, and wants each object shown by one frame of its sheet at its start point, under the lines and texts it
draws. `LevelPen` draws lines, rectangles, circles and text only; `EditorRegistry.addKindSprite` serves the objects of a level layer, not the
records of a game file. Flow A, full: a public contract grows, so one ADR.

Files to read: the issue; the feature page of the level hooks (`LevelHooks`, `LevelDrawing`, `LevelPen`, `LevelShown`, ADR-0445, ADR-0449); how
`editor-swing` draws the kind sprites (`ObjectSprite`) and the level view at its zoom; the `BombEditor` example. Nothing else up front.
Build tier: standard. Reserved IDs: the next free ADR (check `docs/adr/`); a new `REQ-STD-*` only if the decisions do not fit the requirement of the hooks.

Decisions of the owner, option A recommended. "Accept all A" in the paste line is the validation, written in "Decisions of the owner" of the feature page:

| Decision | A | B |
|---|---|---|
| 1. Call | `LevelPen.sprite(ObjectSprite sprite, int frame, double x, double y, boolean mirror)`: the frame-th frame of the animation of the sheet, its pivot at (x, y) in meters, y up, mirrored on x if asked | `LevelPen.cell(ResourceKey sheet, int cell, double x, double y)`: a cell of the sheet, no animation |
| 2. Sheet | Read with `LevelShown.resources()`, kept by the view while the level is open, read again when the resources change, as the kind sprites | Read at each drawing |
| 3. Missing | A sheet, an animation or a frame that does not exist draws nothing and is logged once per key; the other drawings go on | An exception shown over the view |
| 4. Order | Drawn where the call is made among the lines and texts of the drawing (a game draws its frames first, then its data) | Every frame under every line |
| 5. Headless | The headless pen of the tests counts the calls and their arguments, as for the other calls | Not recorded |

Tests that prove it: a drawing that calls `sprite` draws the pixels of the frame at the place of the zoom, mirrored too; the frame of an animation
of several frames; a missing sheet, animation or frame draws nothing and logs once; the order with a line drawn after it; the existing tests
unchanged. `BombEditor` draws one object of its level drawing with its frame.

Then: answer the issue with the pull request, close it at the merge.

After the merge: the game moves its pin and draws its objects with their frames in batch G14b of `game-3-swamp.md`.

