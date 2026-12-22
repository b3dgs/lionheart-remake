# Training

A short level that teaches each move of the hero, one place after the other, with a text at each place that names the buttons the
player chose, and a fight at the end. It is a mode of the launcher menu.

## Scope

Covered: the training of requirement G5 ([requirements.md](../requirements.md)): the stage, the hints of a stage, the mode from the
launcher menu and back. Elsewhere: the menu ([launcher.md](launcher.md)), the other modes ([modes.md](modes.md)), the moves
([hero.md](../reference/specs/hero.md)), the strokes ([hero-fight.md](../reference/specs/hero-fight.md)), the files of a stage
([modding.md](../modding.md)).

Units: cells of the level (16 pixels, one meter), x from the left, y upwards; pixels of the view for the drawing; steps of 1/50 second.

## State

The hint of each player is beside the play (`scene.TrainingHints`, held by `scene.PlayStage`): after each step of the play, its
restarts included, the first of the list whose part holds the middle of his hero, else none. It does not change while a prompt is shown.
The mode finds its stage in `stories/training/story.json`, a story set of one stage that `stories.json` does not list. Nothing is
saved but the options of the launcher menu.

## Constants and tables

### The places

`worlds/training/levels/training/`: 256 x 34 cells, tileset and theme of 1-1, music `1-x` song 0, difficulty `normal` only. Ground: the
height of the feet. The keys of the texts start with `training.`.

| Hint: from, to | Text | Ground | What is there |
|---|---|---|---|
| 9, 24 | `walk` | 8 | The start at 13.5, flat ground |
| 24, 36 | `kneel` | 8 | Flat ground |
| 36, 47 | `jump` | 8, then 11 | A step of 3 cells at 44 |
| 47, 66 | `hole` | 11 | A hole from 58 to 62, 2 deep; both sides can be jumped from its bottom |
| 66, 84 | `ledge` | 11, then 17 | An edge at 78 (mark `climbing`), 6 over the ground, a wall behind it at 81 |
| 86, 116 | `slope` | 17, 19, 11 | 30 degrees up from 88 to 92, down from 103 to 119 |
| 118, 140 | `rope` | 11, then 8 | A rope at 17 from 122 to 154, over a pit from 130 to 140. A jump from the pit goes back to its left only |
| 140, 155 | `rope-strike` | 13 | The bank under the end of the rope; a dummy at 146 |
| 155, 168 | `sword` | 13 | A dummy at 163: forward, turning and upward strokes |
| 168, 179 | `sweep` | 13 | A dummy at 172: the sweep of the legs, kneeling |
| 179, 191 | `air` | 13 | A dummy at 183: the stroke of a jump, the one down in a fall |
| 191, 200 | `pickup` | 13 | Three crystals at 193, 194 and 195 |
| 200, 230 | `fight` | 9 | A hollow from 206 to 228 between two slopes of 60 degrees, as the one of 1-2, with the enemy |
| 230, 248 | `exit` | 13 | A small potion at 236, the exit at 244 |

- **Dummies.** Type 6 (`worlds/test/sprites/dummy-type.json`): it flashes when it is struck, never dies and hurts nobody.
- **Enemy.** Type 7, the heavy walker of world 1 (`slope-walker-type.json`), at 216: speed 75, to the left, 15 hit points, so two
  strokes of the first sword in the difficulty Normal. The slopes of the hollow turn it round.
- **Checkpoints.** 84, 120, 155 and 199, in this order. No cell hurts or kills and there is no water: only the enemy can kill.

### The hints of a stage

Member `hints` of a stage file (`lionheart.stage`, `stage.StageHint`), a list, empty by default. Any stage can have it.

| Member | Type | Meaning |
|---|---|---|
| `from`, `to` | number, 0 or more | The part of the level, `to` excluded. `to` must be after `from` |
| `text` | text | Key in the strings files |
| `actions` | list of `left`, `right`, `up`, `down`, `jump`, `attack`, empty by default | The buttons that replace `{0}`, `{1}` and so on, in order |

### Names of the buttons

`scene.TrainingTexts` names an action by the keys of the first player, as the panel of the keys does (`menu.LauncherKeys.getText`,
"SPACE"). In a play with touch controls, or for an action without a key, it is the name of the action (`launcher.key.<action>`, "Jump").
With the option "1 button" (`jumpWithUp`) the jump names up as well: "SPACE / UP".

## Placement

`panel.HintView`, drawn by `scene.TrainingDrawing` after the panel of the play and under the touch controls, in the view of each player.

| Constant | Value | Meaning |
|---|---|---|
| Font | `panel/fonts/font-loading.fnt` | White, lines of 12 pixels, each centred in the view |
| `BAND` | `0xC0000000` | Black band under the text, three quarters opaque, as wide as the longest line |
| `PADDING_X`, `PADDING_Y` | 6, 4 | Around the lines in the band |
| `MARGIN`, `BOTTOM` | 6, 8 | From the band to each side of the view, at least; to its bottom |
| `LAYER` | 48, 49 | Band, text: over the world, under the panel (50) |

The widest line is thus 256 pixels in the original view, 296 in the base view and 402 in the wide view of 426. With the keys of a first
start every text has two lines at most in the base view, in the six languages. When a line does not fit, the whole text is cut again
between its words: three lines in the original view for some texts, or with long names of keys.

## Events

A mode with a stage of its own (`GameMode.hasOwnStage`) plays the start of `stories/<id of the mode>/story.json`.

| Event | What follows |
|---|---|
| Start in the launcher menu | The stage at once, as a speedrun: no introduction, main menu nor loading picture, the stock of a new game, the strength of the strokes of the difficulty. The story set and the stage of the options are ignored and kept |
| Exit, quit | Launcher menu, without time |
| Death | The last checkpoint. The enemy is there again if it was alive |
| Game over | 2 lives are given back and the stage starts again from its start |

## Edge cases

- The text of the edge names up even with "2 buttons": the stick climbs, it does not jump.
- The stroke at an edge works and has no text. Those of the slopes of 60 degrees, the mount and the dragon are not taught.
- The story of the mode has no `cheats`: the stage keys of the cheat mode do nothing. No hint is drawn while the play is black.

## Tests

| Test | What it asserts |
|---|---|
| `scene.TrainingPlayTest` | The whole way with the moves of the texts and the playtest `stage-training.json`, the parts of the hints, the dummies struck by each stroke, no fall that hurts, the restart in the fight |
| `scene.TrainingTextsTest` | Names of the buttons, lines in six languages, drawing inside each view |
| `scene.LauncherFlowTest#testTraining`, `menu.LauncherModelTest#testOwnStage` | The mode from the launcher menu and back, its story and its stage |
| `stage.StageFileTest#testHints`, `strings.StringsTest` | Format; widths of the texts |

## To be defined

| Subject | Choice taken |
|---|---|
| Texts `training.*` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
| Place of the hint on a touch screen | The bottom of the view, as elsewhere: a wide text goes under the pad and the buttons |
| Second player, buttons of a gamepad | The texts name the keys of the first player only |
| Fight | It can be avoided: the hero can jump over the enemy, and the exit does not wait for its death |
| Look, hard levels | Tiles, sky and music of the swamp, a nest as the dummy; the same stage in every difficulty |
