# G01 to G05: foundation

Result: the empty project becomes Lionheart: structure, converted material, texts, packages. Nothing to play yet.
Order: G01 alone, then G02, G03, G04 in parallel, then G05.

## G01: structure and contracts

Model: Opus. Effort: xhigh (binds every later batch). Depends on: R0.

Files you may edit: `game/**`, `desktop/**`, `android/**`, `editor/**`, `convert/**` (new), `pom.xml`, `docs/architecture.md`, `docs/game.md`, `docs/decisions/**`.

Files to read: `docs/requirements.md`; the lionengine skill: `modules.md`, `tasks.md`, areas 020, 060, 120, 140, 150, 207; `docs/reference/specs/game-loop.md`, "Each frame"; `objects.md`,
"The step"; the headers only of `original/*.tsv`; `docs/reference/formats/stage.md`, "Script of the stages".

Points to ask the owner first, in one round: names of the modules and packages if several are good; place and format of the saves.

- `docs/architecture.md`, 2 pages at most: modules, packages with what each may call, order of one step, who owns what. Every later batch reads it.
  Packages by role: application and scenes, stage, theme, hero, actors, sounds, panel, menus, cinematics.
- The table of the 101 types of actors (`original/enemies.tsv`, column `tactic`) to classes named by behaviour, in packages that let G12 and G15 to G20 work at
  the same time. The registry is one file per package.
- Contracts as code with tests, no gameplay: 50 steps, scale and units, one world with players, inputs by player as actions, a camera per view, seeded random,
  actor with its box, hits and state, events (sound, hit, pickup, end of stage), service for sounds.
- The three views V1 to V3 with their black borders, at any size of window, tested on sizes of desktops and phones.
- Data files, strict JSON with format and version: world, stage, theme, actor type, difficulty, story. One small example of each, read by a test. A story lists its
  stages, links and difficulties.
- Options and save: files, versions, defaults, a broken file never stops the game.
- Module `convert`, never shipped: its command line and the rule "converted files are written again, never edited".
- Scene "gallery" in development builds, to look at what is converted.

Acceptance: an empty world steps 50 times per second and draws at 60 and 144 with correct interpolation, in a test. The long build is green.

## G02: levels

Model: Sonnet. Effort: medium. Depends on: G01.

Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`, `game/src/main/resources/worlds/*/levels/**`, `game/src/main/resources/worlds/*/tilesets/**`, `game/src/main/resources/worlds/*/world.json`, `game/src/main/resources/worlds/*/provenance.json`, `game/src/main/resources/gallery/level.json`, `docs/levels.md`.

Files to read: `docs/architecture.md`; `docs/reference/formats/map.md`, `geg.md`, `stage.md`, `nmy.md` ; `docs/requirements.md` section 7; `docs/reference/specs/game-loop.md`, "Start position and
checkpoints" and "Order of the stages"; headers of `collision-exceptions.tsv`, `entities.tsv`; the lionengine skill: area 130 and the tasks
"Make slope tiles", "Make tiles solid on some sides only", "Mark cells", "Hang from a rope", "Mark the entries, checkpoints and exits".

- All stages of `original/levels`, normal and hard, to the level format of the engine: tiles with their usual collision, marks over the cells of
  `collision-exceptions.tsv` for the 868 cells kept, border automatic, the 2,060 others replaced.
- Objects with their parameters, starts, checkpoints, exits, limits of the cameras. Hard as differences of one level, except 1_1, 2_1, 2_2, 3_1, 3_2. Fix B5.
- `docs/levels.md`: places where a floor or a slope appears or disappears after the replacement, for the owner to look at.
- Collision written at once in the form of the pinned engine, which has E1 and E2; no properties of its own: slopes, steep floors included, with
  `Tileset.setSlope`; walls, floors and ceilings solid by side with `TileSides`; hurting cells, ropes and climbing edges with `TileMarks`; starts,
  checkpoints and exits with `LevelEntry`, `LevelCheckpoint`, `LevelExit`. A shape the engine cannot hold: stop it and report it, as AGENTS.md says.

Tests: sizes and counts of `stages.tsv` and `entities.tsv`. Every tile of every cell equal to the source. The converter run twice gives the same bytes.

## G03: pictures, themes, music

Model: Sonnet. Effort: medium. Depends on: G01.

Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/sound/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/sound/**`, `game/src/main/resources/worlds/*/sprites/**`, `game/src/main/resources/worlds/*/theme/**`, `game/src/main/resources/hero/**`, `game/src/main/resources/panel/**`, `game/src/main/resources/sounds/**`, `game/src/main/resources/music/**`, `game/src/main/resources/gallery/picture.json`, `game/src/main/resources/gallery/theme.json`, `game/src/main/resources/gallery/sound.json`, `original/provenance.json`.

Files to read: `docs/architecture.md`; `docs/reference/formats/obj.md`, `nmy.md`, `hero.md`, `colors.md`, `copper.md`, `mus.md`, `plf.md`, `pictures.md`; skill areas 050 (sheets, animations, palettes), 170 (Sonic Arranger).

- Sheets of sprites and animations of the actors, hero with his strokes and trails, swimming pictures from `old`, panel, fonts, pictures of the loading, parallax layers.
- One theme per original stage, from the colour lists. Mean of the two skies (V4), both kept for the option. Extension to 240 lines as in section 4 of the requirements.
- Sounds with their priority and length. Music: each module of `original/music` decoded with `replay.bin` by `SonicArrangerDecoder` during 20 seconds in a test: not
  silent, no error. If it fails, report the exact error, use the SC68 files of `old` and continue.

Tests: a converted sprite drawn again equals its source. A theme drawn at the start of a stage, against `original/screens/`, in original view.

## G04: texts

Model: Sonnet. Effort: low. Depends on: G01.

Files you may edit: `game/src/main/resources/strings/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/text/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/text/**`, `game/src/test/**/strings/**`, `game/src/main/resources/gallery/text.json`.

Files to read: `docs/reference/specs/hud-text.md`, "Story texts", "Glyph table of the loading texts"; `original/programs/texts.tsv`; `text/` of `old`.

- Six languages: English of the original where it exists, the others from `old`, the missing ones translated and listed for the owner.
- Letters with accents: in the original font, drawn in its style only when one is missing.
- Test: same keys, same placeholders, only letters of the font, and each text fits the place given by its key.

## G05: join, builds, packages

Model: Sonnet. Effort: medium. Depends on: G02, G03, G04.

Files you may edit: `.github/**`, `scripts/**`, `desktop/pom.xml`, `android/build.gradle.kts`, `game/src/main/java/com/b3dgs/lionheart/gallery/**`, `game/src/test/java/com/b3dgs/lionheart/gallery/**`.

- Data checks in the short build: `validate`, converted files equal to what the converter writes, provenance.
- Packages of Windows, Linux and Android with name, icon and version. Size of each in the report. The APK holds no file of `original/`.
- Gallery: every sprite with its animations, every level, theme, music and sound. One picture of each world joined to the pull request.
