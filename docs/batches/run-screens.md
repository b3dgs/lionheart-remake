# Run: G21 to G23, menu, intro, extro

Mode: sequential. G21 (menus) first, then G22 (intro, which makes the player of scenes), then G23 (extro, on that player). G18c
runs in its own session at the same time (owner, 2026-12-20): these batches touch no stage, no actor and no playtest.
Branch: `claude/zen-euler-yv19n8`. Batch file: [game-5-screens.md](game-5-screens.md).

Orchestrator: when every batch passes its checks, merge their commits on the branch, apply the changes they ask of the lead (common
packages, `docs/game.md`, `docs/architecture.md`), run `python3 -I scripts/check-sonar.py` and fix what it reports, then push it and
open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and: you work on the run branch in the main working
tree, alone (sequential run); commit there, never push. `docs/game.md`, `docs/architecture.md`, `docs/batches/` and the packages not
declared below belong to the lead: report the exact change you want there (open points as TO BE DEFINED, rows of the tables).
The pictures, fonts and texts of the menu, the intro and the extro are in `original/programs/` (`pictures.tsv`, `texts.tsv`,
`font.png`, one folder per program): a converter of `convert` writes them to the resources of `game` with their `provenance.json`
(docs/decisions/0008-converted-files.md); the game never reads `original/`. Register a new converter in `convert.Converters`, and
make `java -jar convert/target/lionheart-remake-convert.jar all --check` pass. A display change shows each new scene in each display
mode (wide, base, `--original`) in a screenshot under `docs/pictures/<scene>/`, named in the report
(`xvfb-run -a -s "-screen 0 1280x800x24"`, see `/root/.claude/CLAUDE.md`). The flow of the scenes, at the end of the run: start ->
intro (skipped by one press, S3) -> title menu -> play of the story -> game over -> continue -> menu; end of the story -> extro ->
credits -> menu. A development build keeps the gallery first (docs/decisions/0009-development-build.md).

## G21: menu, options, saves
Model: Sonnet. Effort: medium (pages of an agreed look on the existing options and saves, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/main/java/com/b3dgs/lionheart/strings/**`, `game/src/test/java/com/b3dgs/lionheart/strings/**`, `game/src/main/resources/strings/**`, `game/src/main/resources/menu/**`, `game/src/main/java/com/b3dgs/lionheart/view/PictureOptions.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Startup.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayServices.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StorySaves.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Menu*.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/menu/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/menu/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/Converters.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/text/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/text/**`, `docs/pictures/menu/**`

- Read `specs/menu.md` "Screens" (all its subsections), "Input", "What the values change in the game"; `original/programs/texts.tsv`
  (the rows of `x_x_opt`); requirements S2, S4, P1, P2, V4 to V7 (`docs/requirements.md`, their rows only);
  `docs/decisions/0003-views-and-borders.md`; the lionengine skill, area 110.
- Title menu, options, continue and game over as the original (pictures, palettes, positions, large font, the values they change).
  New pages in the same style: picture (V4 to V7: original flicker, original 25 pictures, filters, view mode), sound, controls
  (bindings of each player), touch, language, choice of the story and of the save (one save per story and difficulty, P2).
- Each page with keyboard, gamepad, mouse and finger (actions of `input`, never raw keys), in the six languages (`StringsTest`: each
  text complete and fits its place) and the three views.
- Wire the menu in the scenes: start -> menu -> play; game over -> continue page -> play or menu (`PlayScene.gameOver` today goes
  on alone). Leave a seam for G22 (the intro before the menu) and G23 (the extro after the end of the story): a scene given to the
  menu as a `Supplier<Scene>`, or the like.

Owns across systems: the options saved and read by the play (V5 half rate, V4 flicker, assisted jump P4, language), the continue
after a game over.

Acceptance: headless tests of each page (navigation by actions, values written to `options.json`, the save chosen), of the continue
(continues left of the difficulty, P1) and of the strings; screenshots of the title menu, the options and the continue in the three
views; `mvn -B -q verify` of `game` and `convert` passes; `convert all --check` shows no difference.

## G22: intro
Model: Opus. Effort: high (a player of scenes timed on the music, used again by G23, docs/agent-workflow.md "Model routing"). Depends on: G21.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/intro/**`, `game/src/main/resources/cinematics/provenance.json`, `game/src/main/resources/strings/**`, `game/src/main/java/com/b3dgs/lionheart/sound/Tracks.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Startup.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/CinematicScene.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Cinematic*.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/Converters.java`, `docs/pictures/intro/**`

- Read `specs/cinematics.md` sections 1, 3 to 8, 12, 14 (by their lines in `docs/reference/INDEX.tsv`); `original/timelines/intro.tsv`
  and `intro_pictures.tsv`; `specs/audio.md` "Timer interrupt".
- The player of scenes in `cinematic`: a timeline in data (scenes, pictures, fades, texts, scrolls) stepped at 50 steps per second,
  each scene started on its point of the music, drawn in the original view (320 wide, borders as decision 0003) in every view mode.
  G23 uses it for the extro: keep the extro out, keep the player general.
- The three parts of the intro (x_1_int, x_4_int, x_5_int), the texts in the strings files (six languages), skipped with one press
  (S3, section 12) to the menu of G21.

Owns across systems: the music of the intro and its scenes; the skip to the menu.

Acceptance: test of the start of each scene against the music within 2 steps; frames of `original/frames/intro_*` compared with the
same frames of the remake in the original view (pictures under `docs/pictures/intro/`); screenshots of the intro in the three views;
`mvn -B -q verify` of `game` and `convert` passes; `convert all --check` shows no difference.

## G23: extro
Model: Opus. Effort: high (both endings and the credits on the player of G22, docs/agent-workflow.md "Model routing"). Depends on: G22.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/extro/**`, `game/src/main/resources/cinematics/provenance.json`, `game/src/main/resources/strings/**`, `game/src/main/java/com/b3dgs/lionheart/sound/Tracks.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/CinematicScene.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Cinematic*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Extro*.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`, `docs/pictures/extro/**`

- Read `specs/cinematics.md` sections 2.2, 9 to 13; `original/timelines/extro.tsv` and `extro_pictures.tsv`; requirement S3.
- The three parts of the extro (x_1_ext, x_2_ext, x_3_ext) on the player of G22: both endings (with and without the amulet, from the
  state of the story run), the credits at 1 line per 2 steps with the names of the original authors, skipped with one press.
- Wire the end of the story (`PlayScene`, after the victory over boss 7 and its pose) to the extro, then the menu.

Owns across systems: the end of the story to the extro, the ending chosen by the amulet.

Acceptance: tests of both endings, of the credits pace (1 line per 2 steps) and of the start of each scene against the music within
2 steps; frames of `original/frames/extro_*` compared with the remake (pictures under `docs/pictures/extro/`); screenshots of the
extro in the three views; `mvn -B -q verify` of `game` and `convert` passes; `convert all --check` shows no difference.

## Final pass

- [ ] Every batch reported; each gap is routed to a later batch (G24 or G25 to G30).
- [ ] The branch is not behind `main`.
- [ ] `mvn -B verify`, `python3 -I scripts/check-docs.py`, `check-assets.py --require-editor`, `convert all --check` pass.
- [ ] Screenshots of the menu, the intro and the extro in the three views.
- [ ] One pull request against `main`, with a report per batch; CI green.
