# G12 to G14: stage 1_1, then the brush

## G12: actors of the swamp

Model: Opus. Effort: high. Depends on: G11.

Files you may edit: packages of the types 17 to 26 and their data, their tests.

Files to read: `docs/architecture.md`; `specs/objects-swamp-tower.md`: "Rules shared by all types" and types 17 to 26; requirements B14, B15.

- Types 17 to 26, all the swamp and not only 1_1. Types 18, 19, 22, 23 and 26 serve in other worlds too: parameters only.

Tests: one per type on its numbers. Each is shown in the gallery with its box.

## G13: stage 1_1 complete

Model: Opus. Effort: high. Depends on: G12. Can start in parallel on the flow of the stage.

Files you may edit: package of the stages, `stories/**`, `worlds/*/levels/` overrides, `docs/levels.md`, playtests.

Files to read: `specs/game-loop.md`: "Events", "Edge cases"; `docs/levels.md`, rows of 1_1; requirements P1 to P3, G8, B1.

- Loading, start, death, tries, continues, checkpoints, exit, the three difficulties, save at each stage.
- 1_1 normal, hard and a beginner variant by difficulty data only. Playtest that ends the stage.
- Frames of `original/frames/` of this stage against the game, side by side, in the pull request.

**The owner plays**: 1_1 on desktop and Android. The remarks become data or tests.

## G14: Lionheart in the editor

Model: Opus. Effort: high. Depends on: G13, E7, E8b.

Files you may edit: `editor/**`, `docs/editor.md`, `docs/modding.md`.

Files to read: requirements sections 6 and 7; `formats/map.md`, "How regular the tiles are"; `formats/tiling.tsv`; skill areas 205 to 207.

- Extension: worlds, themes, types of actors with the drawing of what they do (path, reach, generator), play from the cursor, checks of a stage.
- Brush learnt from the maps of the swamp, then of each world. Measure: erase 20 areas of 24 x 16 cells of the original maps and fill them. Give the share of cells without a
  solution and 6 pictures, before and after.
- A new short stage made with it, with a dusk theme from the generator.

**The owner judges** the brush. If it is not good enough: blocks and assistant stay, and the ideas to go further are written in `docs/editor.md`, not coded.

## G14b: objects drawn with their frame in the editor

Model: Opus. Effort: high (engine pin move and editor drawing). Depends on: E11 merged in `b3dgs/lionengine`.

Files you may edit: `scripts/engine.env`, `pom.xml`, `android/**/build.gradle*` (the engine pin only), `.claude/skills/lionengine/**` (by
`scripts/engine-pack.py` only), `editor/**`, `docs/editor.md`, the row "Objects drawn in the editor" of `docs/game.md`, and what the engine changes
between the two pins forces in `game/**` and `desktop/**` (report each).

Files to read: AGENTS.md "Engine contract"; the lionengine skill after the pack is regenerated (`LevelPen`, the task of the level hooks);
`editor.PlacementDrawing`, `editor.LevelStage`; `actor.ActorSheet`, `actor.ActorTypeFile`; docs/game.md row "Objects drawn in the editor".

- Move the pin to the engine commit that holds E11 (and what is merged before it, such as b3dgs/lionengine#1392 and #1393): `scripts/engine.env`,
  both build files, `bash scripts/install-engine.sh`, `python3 -I scripts/engine-pack.py`, then fix what the new engine breaks.
- `PlacementDrawing` draws each record with the default frame of its actor type, at its start point, before its area, name, link and path:
  the first frame of the animation `idle` if its sheet has one, else of the first of `stand`, `move`, `walk`, `fly` it has, else the first
  frame of the sheet; mirrored when the record starts facing left. The choice of the animation is a rule of the game with its own test, not
  a name list hidden in the drawing (one place, `actor` or `editor`). A type without type file or sheet keeps the data only.
- The objects of 1-1, 3-1 and 1-e shown in the editor in a screenshot, before and after, in the pull request.

Owns across systems: the frame of an actor type shown in the editor (editor and actor sheets).

Acceptance: `mvn -B verify`, `convert all --check`, check-assets and check-docs pass; a test of the chosen animation for a sheet with `idle`,
one without, one without type file; the headless pen of the engine sees one `sprite` call per record with a sheet; the screenshots.

