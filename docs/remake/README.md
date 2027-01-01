# Remake specs: what the remake adds

What the remake does where the original does nothing: a screen, an effect or a rule that the Amiga game does not have. Written
here, by hand, from the code of the remake and the decisions of the owner. The behaviour of the original is in
[reference/](../reference/README.md), generated from another repository and never edited here: the two are kept apart, so a
reader always knows which game a rule comes from.

| Question | Where |
|---|---|
| What the original does | [reference/specs/](../reference/specs/README.md) |
| What the owner asked of the remake, in one line each | [requirements.md](../requirements.md) |
| What the remake adds, with every number | This folder |
| What was decided on the way, and what is still open | [game.md](../game.md), "Open points" |

## Documents

| Document | Subject | Requirement | Packages |
|---|---|---|---|
| [launcher.md](launcher.md) | The launcher menu, the first screen: its panels, its input, the modes, the story sets, what each value changes and when | S9 (the options of S2, P4, P5, V1, V4, V5, V7, S8, W2) | `menu`, `save`, `scene`, `stage` |
| [cinematic-effects.md](cinematic-effects.md) | The dynamic effects of the cinematics, in the intro and in the flight of the extro: where each one is placed, its numbers, its two versions | S8 | `cinematic`, `cinematic.effect` |
| [credits.md](credits.md) | The credits of the extro: the translations of those of the original, the names and the messages added, the file of a language | S3, S4 | `cinematic`, `scene` |
| [underworld.md](underworld.md) | Underworld, the world of the old remake that the original does not have: its stages, its tide, what each actor became, its swimmers, its colours and their gradation, its boss, its story set | W3, W2 | `convert.underworld`, `actor.swimmer`, `actor.boss.deep`, `actor`, `theme` |
| [beginner.md](beginner.md) | The beginner levels: the chain of the story by version of the levels, the tables that give the levels of the old remake in tiles and objects of the original, the boss of the swamp | P1, E6 | `convert.beginner`, `stage`, `scene`, `save` |
| [desert.md](desert.md) | The Desert, the world drawn for the remake: its tiles and their collision, its stages, its three themes over one set of pictures, its quicksand, its monsters, its music, its story set and the sword of its start | W5, W2 | `convert.desert`, `convert.sound`, `actor.ambush`, `stage`, `theme` |
| [third-cave.md](third-cave.md) | The third spider cave: the stage 2-3, what each object of the old remake became, the colour shift of the theme, its story set | W4, W2 | `convert.cave`, `theme`, `view` |
| [training.md](training.md) | The training: the level that teaches each move, the hints of a stage and the names of the buttons in them, the mode | G5 | `stage`, `scene`, `panel`, `menu` |
| [random-levels.md](random-levels.md) | The random levels: the 27 blocks cut from the swamp, the joiner, the mode and its seed, the proof that each level can be ended | E7 | `random`, `scene`, `menu` |
| [speedrun.md](speedrun.md) | The speedrun: the clock counted in steps, the end of a run, the best times and their file | G5, S9 | `scene`, `panel`, `save`, `menu` |
| [battle.md](battle.md) | The battle: the arena and the 84 waves of the old remake, what plays each enemy, the file of the waves, the crowd, the victory, the defeat, the time held | G5 | `arena`, `scene`, `stage`, `menu`, `convert.arena` |
| [versus.md](versus.md) | The versus: two players on one keyboard, their keys, colours, panels and one view, the strokes between heroes, the potion, the winner and the draw | G5, S9 | `fight`, `input`, `arena`, `scene`, `panel`, `view`, `menu` |
| [coop.md](coop.md) | The co-op: the story of two players on one screen or a split one, their stocks and their save, the deaths and the returns, the camera of both or of each, the mounts, the bosses | G5, S9 | `scene`, `stage`, `save`, `actor.scroller`, `panel`, `view`, `menu` |
| [network.md](network.md) | The network game: one hosts and plays, the other joins; the panels, what is sent, the picture of the guest, the wait and the departures, the trust, the permissions of Android | G5, S9 | `network`, `scene`, `menu` |
| [sound.md](sound.md) | The sound: the one voice of the effects, the side of each one in the view, with two players too, the three effects the original never asks, turned off, the effects of the stages whose music has none, the spikes of the worlds 1, 5, 7 and 8, the sounds of the ambience | S6 | `sound`, `scene`, `network`, `convert.sound` |
| [views.md](views.md) | The larger views (320 x 240 and the wide view up to 426 x 240): every effect on the drawing and on the play, its state, the tests that prove it, the fixes proposed and the questions for the owner | V1, V2, V3 | `view`, `actor`, `scene`, `panel` |
| [cheat-menu.md](cheat-menu.md) | The cheat menu, for a phone and a browser: how it opens, its buttons, the pause button of the touch controls | P13, G6 | `scene`, `panel`, `input` |
| [debug-view.md](debug-view.md) | The debug view (`--debug`, or a development build): its eight families, their keys, the fast forward, what each one draws and where | G8 | `debug`, `scene`, `input` |
| [themes.md](themes.md) | What a theme file holds beyond the original: tints by group, filled sky, layer on y, ground by three numbers, period of the wave, sun, pulse of a colour; the ambience of the worlds (leaves, fog, rain and lightnings, dust, sand, drops, wisps, fireflies, embers, wind, snow) | T1, S10 | `theme`, `view`, `view.ambience`, `editor.theme` |
| [passage.md](passage.md) | The passage without interruption: the preload, the change in one step, the wall, the two stages that meet, the budget | T5 | `scene`, `stage`, `view`, `editor` |
| [modes.md](modes.md) | The other modes (speedrun, battle, versus, co-op, network): what the old remake had, what the game has today, the questions for the owner with the default taken. One page of questions; the spec of each mode is its own page | G5, S9 | none |
| [transition-and-random-levels.md](transition-and-random-levels.md) | The passage between two stages without interruption and the random levels: what exists, the questions for the owner with the default taken, what is built. A page of questions; the spec of each part is its own page | T5, E7, E4 | `reach`, `random` |

An addition that is one rule of a subsystem of the original stays with the requirement that asks for it and its row of
[game.md](../game.md): the three views (V1 to V3, [decision 0003](../decisions/0003-views-and-borders.md)), the saves
([decision 0007](../decisions/0007-saves.md)), the beginner difficulty (P1), the assisted jump (P4), the bugs fixed or kept
(requirements, "Bugs of the original"). A document is written here when the addition has screens, states or numbers of its own.

## Rules of writing

The rules of the [specs of the original](../reference/specs/README.md), with these differences:

1. The source is the code of the remake and its data files, cited by class (`menu.LauncherPanels`) or by file and member
   (`intro.json`, `effects`). No line number: the code moves.
2. A spec stands alone: every constant and small table it needs is written in it, with the name of the constant in the code. A
   test (`scene.LauncherFlowTest`) is named where it asserts the rule.
3. Units are those of the specs of the original: pixels, y downwards, and steps of 1/50 second, unless the document says otherwise.
   The code converts through `core.Scale`.
4. What the owner has not decided is in the section "To be defined", with the choice taken meanwhile. When it is decided, the
   decision moves to its section, with its date.
5. The original is never described here: a sentence that needs it names the spec and its section.

## Structure of a document

| Section | Content |
|---|---|
| Scope | What is covered, the requirement, where the rest is |
| State | What is kept, where (options file, save, scene), its default |
| Constants and tables | Values with the name of their constant or data member |
| Screens, or Placement | What is drawn, where, in each view |
| Input | Actions, by device |
| Each step | Numbered steps, in the order of the code |
| Events | What a choice, a press or a change of scene does |
| Edge cases | Seen in the code and its tests |
| Display between steps | What is drawn between two steps |
| Tests | The tests that assert the rules |
| To be defined | Open points for the owner, with the choice taken |
