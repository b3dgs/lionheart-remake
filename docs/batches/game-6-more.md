# G25 to G36: after the story

Independent batches, one session each. The owner chooses the order. G31 to G36 are the gaps that the review of G24 found and did
not fix ([review-g24.md](review-g24.md)).

| Batch | Subject | Model, effort | Depends on | Can run with |
|---|---|---|---|---|
| G25 | Underworld | Opus, high | G24 | G27, G28 |
| G26 | Third cave, beginner levels | Sonnet, medium | G24 | G25, G28 |
| G27 | Website | Sonnet, medium | G24 | all |
| G28 | Training | Sonnet, medium | G24 | G25, G27 |
| G29 | Other modes, then the network | Opus, high | G24 | G27 |
| G30 | Transition without interruption, random levels | Opus, high | G14, E9 | G27 |
| G31 | Debug view of the development build | Opus, high | G24 | all |
| G32 | Themes: tints, ambience, day, dawn, cold, generator, fade | Opus, high | G24 | G27 |
| G33 | Routes of the hard levels | Opus, high | G24 | G27 |
| G34 | Gamepad on the desktop, safe area of the touch controls | Opus, high | G24 | G27 |
| G35 | Sound of the remake, sword level in the panel | Opus, high | G24, the decisions of the owner | G27 |
| G36 | Leftovers of the code review | Sonnet, medium. Opus, high for the colours and the hang | G24 | G27 |

## G25: Underworld

Proof that a world is a folder: no change of the code of the other worlds. Converter of the old resources: pictures, levels, places. New behaviours only for its actors and its boss: there is no spec, so
read the old sources of this world in `old` for the rules of its actors, as a description and not as code to port, and ask the owner what is unclear, in one round.
Its own story. Music: `original/music/underworld.mus`, song 0, a new module made for this stage, 129 s, loops from its start.
It goes through the same converter and player as the others. It holds no sound effect: the world uses the common ones. If it cannot be played, the music of the
secret stage, and tell the owner. Swimming stays linked to no action. Files taken: list of `docs/reference/README.md`.

First step done with the review of G24: [remake/underworld.md](../remake/underworld.md) describes the world as `old` has it (three
stages with a tide, sea urchins, turtles, fish, logs, the boss and its bubbles, the format of its levels, the files to convert) and
ends with the 13 questions for the owner, each with the choice taken if there is no answer. The batch starts from the answers.

Owner, 2026-12-22: every default is taken. Two blocks of the run of the review of G24: C7 (the world, its tide, its swimmers, the
story set) and C8 (the boss).

## G26: third cave, beginner levels

`docs/reference/README.md`, "Third spider cave". Level from `cave3-map.tsv`, the theme is a colour shift of world 2 at loading: one picture of the tiles and of each object, never a second one. Beginner
levels imported from `old`, as difficulties of the levels of the original.
Test: no new picture in the resources; each colour of the shift found in the drawn frame.

First half done with the run of the review of G24 (block C1 of [run-integrated-review.md](run-integrated-review.md)): the third cave
is the stage 2-3 of world 2 and the story set `third-cave` of the launcher menu, specified in
[remake/third-cave.md](../remake/third-cave.md) with what is left to the owner. Left of G26: the beginner levels. `old` has seven
(swamp, spidercave1, ancienttown, lava, secret, airship, tower, each a `.lvl` and its picture `stage.png`, on the tile sheets of
`old`) and the twelve stage files of `stage/story/beginner/`: no table gives their cells as tiles of the original, as
`cave3-map.tsv` does for the cave, so the batch starts by matching each cell of `stage.png` with the tiles of the stage it comes
from (requirement E6, import of a level rip in PNG), or by asking the reference repository for such a table.

## G27: website

As the site of LionEngine v11. Pages: the game, downloads of the last release, how the remake works, how to mod (from `docs/modding.md`), how the original works: colours by line, 2.5D marsh without a picture per
line, waves one frame out of two, sound effects as instruments, double speed of the flight. From the specs and formats, with pictures of `original/screens/`. No line of the original source, no address.
Publication on request of the owner.

Done with the run of the review of G24 (block C2 of [run-integrated-review.md](run-integrated-review.md)): `website/`, a VitePress site as
the one of the engine, 13 pages in English, built by the workflow `website.yml` when started by hand, as an artifact only. Its
rules are in `website/AGENTS.md`; `scripts/check-website.py` refuses a page with a place of the private source of the original or
an address other than the repository of the game and of the engine. Left to the owner: the publication, a logo and icons, a
translation (a folder `src/<language>/`).

Owner, 2026-12-22: "build website and update README to point to it", "add all game language to the website" (blocks W1 to W6 of
the same run). The workflow checks and builds the site on a pull request that changes it and deploys it to GitHub Pages from main
(a push, a manual start, a merge by `merge-agent-pr.yml`); its address is https://b3dgs.github.io/lionheart-remake/, named by the
README. The site is in the six languages of the game (`src/fr`, `de`, `es`, `it`, `pt`, the labels in `locales/`), the languages
read from the folders, and the check refuses a translation that differs from the English pages in pages, pictures, links or
structure. The five translations are machine translations with the words of the game's own texts: to be read by a speaker.
Left to the owner: the Pages source "GitHub Actions" in the settings of the repository, `lionheart.b3dgs.com` (today the site of
the old remake, on another server), a logo and icons.

## G28: training

A level that teaches each move, with texts in six languages and the buttons the player chose. Ends with a fight.

Done with the run of the review of G24 (block C3 of [run-integrated-review.md](run-integrated-review.md)): the mode Training of the
launcher menu plays `worlds/training/levels/training` (256 x 34 cells on the tiles of the swamp: walk, kneel, jump, hole, ledge,
slopes, rope, four dummies for the strokes, crystals, a fight, the exit), with hints named in its `stage.json` and drawn over the
play. Spec and what is left to the owner: [remake/training.md](../remake/training.md).

## G29: other modes

One batch per mode, in this order, each played before the next: speedrun, battle, versus, co-op on one screen then split, network with `lionengine-multiplayer`. First a page of 1 page with the questions
for the owner, read the modes of the README of `old`. The review of G24 lists the places written for one player
([review-g24.md](review-g24.md), "Rules of the code", rule 3: one flight and one dragon fight for all, the stock of the story, the
game over and the restart of all): the rule of several players is one of the questions.

The page of questions is written: [remake/modes.md](../remake/modes.md), 28 questions with the choice taken if there is no answer. The
README of `old` names no mode: its facts come from the menu texts, the stages and the rules of `old`.

Owner, 2026-12-22: every default is taken. The speedrun is block C9 of the run of the review of G24; the owner plays it before
the battle.

## G30: transition and random levels

Transition: two new stages that meet, the next one loaded during the play (T5). No step over the budget.
Random levels: blocks with known entries and exits, joined, then checked with the real jumps of the hero by the same tool as the checks of the editor. 1,000 seeds, all can be finished. Time of each in the report.

The page of questions is written: [remake/transition-and-random-levels.md](../remake/transition-and-random-levels.md), 25 questions with
a default each, what exists for both halves (the engine loads a level over the steps and changes it in one play, the game uses
neither; no blocks file, no tool "can this place be reached" outside the tests) and the cost of a proof. The run of the review of
G24 goes on with the defaults in three blocks (C4: the reach tool and the check of the editor; C5: random levels; C6: transition).
Owner, 2026-12-22: every default is taken.

## G31: debug view

Requirement G8. The debug view of the development build shows the state of the hero and the hit points only (`debug.DebugView`).
Add the layers, the collision of the tiles, the boxes of the hero and of the actors, the start, the checkpoints and the exits, and
what `lionengine-debug` draws (skill task "Draw over the game what the collision sees of a tile map": `WorldDrawing`, `TileCollisionDrawing`,
`LevelMarkersDrawing`, `CollisionBoxes`), with an action that switches it.
`lionengine-debug` becomes a dependency of `game` and of the Android build, or the reason why not is written.

## G32: themes

Requirements T1 to T4 (T5 is G30). Today a theme is one file with sky, gradation, layers, ground, water and light; `ambience` is
accepted and read by nothing, the tints are one palette of 32 registers, only a dusk theme exists and its generator choices are
constants of `editor.DuskTheme`. To do: a tint by group (background, foreground, enemies), the ambience (particles; the music stays
a rule of the stage unless the owner moves it), the sky filled between two stops, the themes day, dawn and cold, the choices of the
generator (hour, warm or cold, contrast, "Amiga" limits checked: 4,096 colours, one change per line) as inputs of the editor, and
the fade between two themes, during a stage or between two (`ThemeFade` of the engine, module `lionengine-scenery`, takes the
`Theme` of the engine: see first whether the theme of the game can be given to it).

## G33: routes of the hard levels

Section 2 of the requirements, "Enemies, bosses". The hard levels are loaded and played 200 steps by `scene.HardLevelsTest`; no
route plays one to its end. One playtest per hard level, found with the tools of docs/levels.md, "Finding a playtest": the five
levels of their own (1-1, 2-1, 2-2, 3-1, 3-2), then the six made of differences (1-2, 1-3, 3-3, 4-1, 7-1, 8-1), each with the
effects and poses it meets. The order of their checkpoints by first touch (docs/game.md, "Order of the checkpoints": the hard levels
keep x then y until then). A whole story in hard chained from them, as `scene.WholeStoryRoutesTest` does in normal.

## G34: gamepad on the desktop, safe area

The desktop launcher reads the keyboard and the mouse only: `lionengine-input-sdl` (`SdlGamepads`, skill task "Play with gamepads on
desktop") is not a dependency, while the default bindings already name the buttons. Wire it in `desktop`, with its natives in the
packages of Windows and Linux, a start that goes on without it when the library cannot be loaded (`SdlGamepads.openOrNone`, which
logs it), and the buttons in the keys panel of the launcher menu. The owner tries it with a pad: the cloud has none. The safe area
of the touch controls: the engine keeps the surface clear of the display cutout on Android but gives the game no insets; if the
controls must also avoid the gesture areas of the system, an engine change request first.

## G35: sound of the remake, sword level

After the decisions of the owner (review of G24, "For the owner"). S6 asks that the effects overlap with the priorities of the
original, a softer stereo and the three unused effects; the code plays one centred voice as the original does (docs/game.md,
"Sounds of the remake"). S1 asks for an option that shows the sword level in the panel: `swordLevel` is saved and read by nothing,
its look is not defined.

## G36: leftovers of the code review

One session, in this order, each with its tests:

- Colours of the bosses (P10): the flash of the scenery when the lantern of the metal dragon is hit (`DragonFight.isFlashColors`
  is computed and never drawn), the palette 6 of boss 7.
- The hero on the `HangSystem` of the engine (docs/game.md, "Hang of the engine").
- `fight.Fights` names four actor types: shared facts in `actor` instead.
- The origin of the 222 constants that name a file only or nothing (the cinematic scripts first).
- What R9 of the review left in the files of the pull requests #413 and #414 (on main since 2026-12-22): 17 members that nothing
  references (`menu`, `save`, `cinematic`, `scene.Game`), 20 comments that cite a private place of the source of the original, the
  generator of the original written twice (`actor.boss.BossRandom`, `cinematic.ProgramRandom`) and the colour of 12 bits widened in
  five classes (`cinematic.Palettes`, `theme.ThemeColor`, `menu.MenuFade`, `view.BossColours`, `panel.LoadingFade`).
- The long files: `PhasedBoss`, `HeroSystem`, `BroodBoss`, `HeroContacts`, `Actors`, `StagePlay`, `PlayScene`, `ActorSpawn`,
  `PlayCheats` by the splits of the review.
- Mods without a build (G7), once the owner has decided: a data folder beside the application read before the resources of the
  package.
