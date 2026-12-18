# G06 to G11: the hero on a test level

Result: the owner plays the hero on a test level, on desktop and Android. Engine: pin with E1, E2, E3 and E5, done first by the lead.
Order: G06, G08, G09 in parallel. Then G07 and G10 in parallel. Then G11.

## G06: moves

Model: Opus. Effort: high (feel of the game). Depends on: G05, E3.

Files you may edit: package and tests of the hero, `worlds/test/**`. The collision of the levels is already in the engine form (G02).

Files to read: `docs/architecture.md`; `specs/hero.md`: "Constants and tables", "Each frame", "Table of the transitions", "Events"; `specs/collisions.md`: "Each frame"; requirements P4 to P7, B11 to B13.

- Walk, run, turn, kneel, jump, fall, land, slide, rope, edge, carried by a platform, pushed. Jump with up and with a button. Assisted jump as an option.
- Delay of the picture (P6) as a constant. Tables of speeds, accelerations and jumps as data.
- Test level: every slope, rope, edge, gaps of growing width, ceilings, marks, platforms, water.

Tests, with numbers from the spec: top speed per ground and time to reach it, height and length of every jump within 1 pixel, duration of each state, every line of the
table of transitions. The report gives a table: expected, measured.

## G07: strokes, damage, death

Model: Opus. Effort: high. Depends on: G06.

Files you may edit: package of the fight and its tests, data of the strokes.

Files to read: `specs/hero-fight.md`: all but "Hardware" and "Display between steps"; requirements P9, B1, B2, B7, B9, B10.

- All strokes with their boxes step by step, sword levels, trails, downward bounce, hits received, blinking, hearts, potions, deaths, start again.

Tests: strength and box of each stroke at each step, against the tables. Damage of each source. A training dummy on the test level.

## G08: engine of the actors

Model: Opus. Effort: high. Depends on: G05.

Files you may edit: packages of the actors (common part) and their tests, their data.

Files to read: `docs/architecture.md`; `specs/objects.md`: "Each frame", "Attached records", "Animation", "Hit points and hits", "Window of visibility", "Draw order", "Shared helpers"; `specs/objects-common.md`: all types;
requirements P3, P8, P9, B3, B6, B8.

- Life of an actor, created near the view of any player, hits, flash, chains, explosions, generators, platforms, springs, pickups, checkpoints, destroyed parts, and the three common
  enemies. Everything by data: parameters of `entities.tsv`.

Tests: one per type, on its numbers. The same seed gives the same game, with one and with two players.

## G09: picture of a stage

Model: Opus. Effort: high. Depends on: G05.

Files you may edit: packages of the stage view, theme and camera, their tests.

Files to read: `specs/camera-display.md`: "Each frame", "Water", "Layers, from front to back", "Alternating effects"; `formats/copper.md`; requirements section 4; skill areas 050 and 150.

- Camera per player in the three views, layers and parallax, gradations, 2.5D ground, water, light, earthquake, alternating effects and their options, filters.

Tests: start of each of the 12 stages of `original/screens/` in the original view, with the comparison of E5: below 0.5 % of different pixels, without the panel. One picture of each in the base and wide
views, joined to the pull request. Time of a frame on Android in the report.

## G10: sounds, panel, loading pictures

Model: Sonnet. Effort: medium. Depends on: G08, G09.

Files you may edit: packages of the sounds and of the panel, their tests.

Files to read: `specs/audio.md`: "Which music plays when", "Sound effects", "Stop, fade, filter"; `specs/hud-text.md`: "Constants and tables", "Events", "Loading pictures"; requirements S1, S2, S5, S6.

Tests: which sound is kept when several come in the same step. Panel at each value, in the three views. Fades at each step.

## G11: touch, debug, proof

Model: Opus. Effort: high. Depends on: G07, G10.

Files you may edit: packages of inputs and debug view, `android/**`, test level.

- Touch controls made for it, in the safe area: direction, jump, stroke, with sizes and places as options. Gamepads and keyboard freely assigned.
- Debug view of G8 of the requirements, development builds only: what the engine shows, plus state of the hero and hit points.
- Playtest scripts: walk the test level to its end, at 50 steps. Two heroes at once without a common state, in a test.
- `test-writer` adds the tests missing from the tables of `hero.md` and `hero-fight.md`.

**The owner plays**: feel with and without the delay P6, touch controls, wide view.
