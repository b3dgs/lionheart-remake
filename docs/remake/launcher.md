# Launcher menu

The first screen of the remake: the player chooses the mode, the story set and the difficulty, sets every option of the remake,
then starts. It is the only menu of the remake: the main menu of the original is shown in the original game only, where it stays as
it is (owner, 2026-12-26).

## Scope

Covered: requirement S9 ([requirements.md](../requirements.md)): the scene (`menu.LauncherScene`), its panels, its drawing, its
input, the way to each mode and back (`scene.LauncherFlow`, `scene.LauncherStart`), and the list of the story sets
(`stage.StoryIndex`).

Elsewhere:

- The main menu of the original, its options, the question of the continue and the game over: [menu.md](../reference/specs/menu.md), "Screens".
- What an option does once it is set: requirement V1 (view and "Original game", which also gives V4, the flicker, and V5, the 25
  pictures of the flight; [views.md](views.md), "Decisions"), V7 (filters), V12 (vertical synchronization), S8 and S10 (dynamic effects,
  specified in [cinematic-effects.md](cinematic-effects.md) for the cinematics, [themes.md](themes.md) for the play), P4 (assisted jump), S1 (sword level,
  [game.md](../game.md), "Sword level in the panel"), P5 (keys and buttons), P1 and P2 (difficulty, progress).

Units: pixels of the frame of the menu, y downwards, steps of 1/50 second. "Left", "top" and the like are inclusive.

## State

**Kept in `options.json`** (`save.Options`, `save.OptionsFile`, held by `save.Saves`). The menu reads and writes these members:

| Member | Type | Default | Range | Applied |
|---|---|---|---|---|
| `mode` | text, 1 character at least | `story` | An id of `menu.GameMode`; another id counts as `story` | When a mode starts |
| `story` | text, 1 character at least | `lionheart` | A folder of `stories/` | When a mode starts |
| `difficulty` | text, 1 character at least | `normal` | A file of `difficulties/`, without extension | When a mode starts |
| `stage` | text | empty | An id of a stage of the story; empty or unknown is the member `start` of the story | When a stage mode starts |
| `seed` | whole number | 0 | 0 to 9999 | When the random mode starts |
| `splitScreen` | boolean | false | Read by the co-op only, its value kept | When a mode starts |
| `language` | choice | `system` | `system`, `en`, `fr`, `es`, `de`, `pt`, `it` | At once |
| `originalGame` | boolean | false | | When a mode starts |
| `view` | choice | `wide` | `base`, `wide`: the view played when `originalGame` is false, kept while it is true | When a mode starts |
| `filter` | id of the engine | `lionengine:none` | Any id | At once |
| `wholeScaling` | boolean | false | | At once |
| `verticalSync` | boolean | true | Read only where the row Vsync is shown, its value kept elsewhere | At the start of the program, then at once |
| `dynamicEffects` | boolean | true | | At the next cinematic, and when a mode starts; none in the original game, its value kept |
| `swordLevel` | boolean | true | | When a stage is loaded; off in the original game, its value kept |
| `musicVolume`, `effectsVolume` | number | 1.0 | 0 to 1 | At once |
| `jumpWithUp` | boolean | true (1 button) | | In the next play |
| `assistedJump` | boolean | false | | In the next play |
| `touchSize` | whole number | 1 | 0 to 2 | When a play starts |
| `touchLeftHanded` | boolean | false | | When a play starts |
| `bindings` | list, a document per player | the default keys and buttons of each player (`input.Actions.createDefaultBindings`) | The menu changes the first two players; a key given to two is left to the first ([versus.md](versus.md)) | At once |

The file is of the version 4. The version 1 had `cinematicEffects`, off by default, and `ambience`, on by default, instead of
`dynamicEffects`: the option is on if either was on, off only if both were off, a missing one counting with its default
(`save.OptionsFile.MIGRATIONS`). The one option is on by default (owner, 2026-12-26), so the effects of the cinematics, off
by default before, are now on by default. A file written before `verticalSync`, of either version, has no such member and gives
its default, on: the version does not change for it.

The versions 1 and 2 were written with the stroke (`attack`) and the control of the cheat mode (`control`) on the two control keys, or
on the left one. Read, such a file has the stroke on the right control key and the control on the left one, the gamepad buttons and the
keys chosen by the player kept; a right control key he gave to another action stays there. A file of the version 3 or newer keeps its keys, so
the left control key given back to the stroke stays.

The versions 1 to 3 were written with `swordLevel` off by default: read, such a file drops its value and takes the default, on. A file
of the version 4 keeps the choice of the player.

**When it is written.** A change goes at once to the options held in memory. The file is written, if its content changed:

1. When a panel is left by the way back, by the back action or by "Done" (`LauncherPage.back`).
2. When a mode that can be played starts (`LauncherModel.start`).
3. When the row Quit is confirmed, before the fade down (`LauncherModel.quit`).
4. When the platform tells that the game goes to the background (`Saves.onForegroundChanged`).
5. When the game is closed, after the scene shown is left (`Startup.create`).

**Names checked.** When the model is created, a story set or a difficulty that the game does not have is replaced in memory
(`LauncherModel.settle`): the story by the first set, the difficulty by `normal` if the story set has it, else by its first one.
The file takes them at the next write.

**Kept while the game runs** (`menu.LauncherModel`, created once, with the first launcher scene):

| What | Content |
|---|---|
| Texts | The table of the language chosen, loaded again when the language changes |
| Story sets | Their names, read once from `stories.json` |
| Features | Filters the renderer supports, touch controls present, view that can be chosen (not on the original display), vertical synchronization that can be chosen, language of the system |

**Kept while the scene is shown** (`menu.LauncherPage`, `menu.LauncherScene`), created again at each return to the menu:

| What | Start |
|---|---|
| Panel shown, and the stack of the panels it was opened from, each with its cursor and its scroll | First panel, empty stack |
| Row of the cursor | First enabled row with an action or a change, else the first row that can take the cursor |
| First row drawn (scroll) | 0 |
| Action whose key or button is waited for | None |
| Fade: black, up, shown, down, with its step | Black |
| Place of the pointer at the last step, and whether it was on the frame | Not on the frame |

## Constants and tables

### Frame and box

The frame asked is twice the frame of the scenes (`MenuFrame.FACTOR` = 2): the frame of the play, or 320 x 240 in the original view
(`MenuScenes.getSceneSize`, owner 2026-12-24). The box is the frame picture, 620 x 420 (`BOX_WIDTH`, `BOX_HEIGHT`), centred in it.

| View | Frame of the scenes | Frame of the menu | Box: left, top |
|---|---|---|---|
| Base, the original display (`--original`) and the original view (play of 280 x 208) | 320 x 240 | 640 x 480 | 10, 30 |
| Wide on a screen of 16:9 | 426 x 240 | 852 x 480 | 116, 30 |

The wide view is 320 to 426 wide, in the shape of the screen (`view.ViewMode`); the box is the same at any of these widths, so a panel
looks the same in every view.

Places in the box (`menu.LauncherLayout`):

| Constant | Value | Meaning |
|---|---|---|
| `BAND` | 30 | Lines of the frame picture at the top and at the bottom |
| `EDGE` | 32 | Columns of the frame picture at each side |
| `LOGO_Y` | 43 | Top of the logo |
| `LOGO_WIDTH`, `LOGO_HEIGHT`, `LOGO_SCALE` | 192, 64, 1 | Logo as drawn, at its own pixels |
| `HEADING_Y` | 44 | Top of the heading |
| `ACTIONS_BOTTOM` | 42 | The last action ends this far over the bottom of the box |
| `HINT_GAP` | 12 | From the line under the rows to the first action |
| `ROWS_GAP` | 10 | Kept at least between the title and the first row, and between the last row and the line under the rows |
| `SIDE` | 40 | Kept at each side of the box by the columns |

Fonts:

| | Large | Small |
|---|---|---|
| File | `panel/fonts/font-large.fnt` | `panel/fonts/font-loading.fnt` |
| Lines of a text | 22 (`LARGE_LINES`) | 11 (`LINES`) |
| From a row to the next | 26 (`LARGE_PITCH`) | 14 (`PITCH`) |
| Least room of a value between its arrows, more for a wider value | 210 (`LARGE_VALUE_WIDTH`) | 140 (`VALUE_WIDTH`) |
| From the texts to the left arrow (`GAP`) | 20 | 16 |
| From the left arrow to the value (`ARROW`) | 16 | 12 |
| From the end of a value to its right arrow | 8 | 6 |

Widest texts in the small font, checked by a test for each language: row 160 (`LABEL_WIDTH`), value 140, heading 150
(`HEADING_WIDTH`), line under the rows 300 (`HINT_WIDTH`).

### Pictures

`menu/launcher-frame.png` (620 x 420) is the frame, drawn whole at its own pixels: gold leaves and red gems all around, nothing inside.
`convert.menu.LauncherFrame` builds it from the frame of a picture of the ending of the original, `programs/x_3_ext/hall.png` (320 x 248):

- The frame of the original is the same in its four quarters, but for the light of the gems, always at their top left. Each quarter is
  built from the same quarter of the original, so that each gem keeps its light.
- The leaf of the top (a tail, its curls, a gem, its feather) is there three times between the crown and a corner, twice in the original.
  The leaf of the side is there twice between the ornament of the side and a corner, once in the original. The feather of a leaf
  flows into the tail of the next one, as in the original into the corner. No line is drawn, nothing is stretched.
- The man of the picture hides the crown of the bottom: it is the one of the top upside down, its gem with its light at the top.

`menu/launcher-title.png` (192 x 64) is the logo: the one of the introduction, `programs/x_1_int/title.png`, drawn at its own pixels,
centred, so that it matches the pixels of the menu and of its font (owner, 2026-12-26).

Both pictures have the gold of the frame of the original menu, the colours 1 to 7 of its palette `FFF`, `FE9`, `FB6`, `B74`, `753`, `532`,
`321` (owner, 2026-12-26). `convert.menu.MenuGold` gives each tone of the source the tone of its rank, and changes no pixel:

| Picture | Tones of the source, to the gold |
|---|---|
| Frame | `EEE` to `FFF`, `EC9` to `FE9`, `C96` to `FB6`, `765` to `B74`, `555` and `444` to `532`, `322` to `321`; the reds of the gems are kept |
| Logo | `FFF` to `FE9`, `CC6` to `FB6`, `994` to `B74`, `772` to `753`, `441` to `532`, `220` to `321`; the black is kept |

Both are made by `convert.menu.MenuPictures`. Colour 0 is transparent in both.
`menu/provenance.json` gives them the licence `LicenseRef-Thalion-Lionheart`.

### Colours

Constants of `menu.LauncherScreen`, before the fade:

| Name | Value | Use |
|---|---|---|
| `WHITE` | `0xFFFFFF` | Row of the cursor, arrows of its value |
| `GREY` | `0x999999` | Other rows |
| `BLUE` | `0x88BBEE` | Values, full levels of a bar |
| `GOLD` | `0xFFEE99` | Heading, marks of the hidden rows |
| `BROWN` | `0xBB7744` | Line under the rows, disabled row of the cursor |
| `DARK` | `0x775533` | Other disabled rows, value of a disabled row, empty levels of a bar |

### Panels

Defined by `menu.LauncherPanels`. "Value" is a text and its value, changed by left, right and the confirmation. "Action" is
centred. "Link" is an action that opens a panel. The last actions of a panel, under the line in its table, are at the bottom of the box. "Space" is an empty row that the cursor skips. The texts are those of
`strings/en.json`. A default is the one of a first start. Every list of values is a ring, except the volumes.

**First panel** (`home`), heading `game.title` "Lionheart Remake", with the logo:

| Row | Kind | Key | Values, in order | When |
|---|---|---|---|---|
| Game mode | Value | `launcher.mode` | The eight modes below | |
| Story set | Value | `launcher.story` | The story sets below | Hidden for the training, the random mode, the battle, the versus and the network |
| Difficulty | Value | `menu.difficulty` | The member `difficulties` of the story set | Hidden for the versus and the network |
| Stage | Value, repeats | `launcher.stage` | The ids of the stages of the story set, in its order | Shown for the speedrun only |
| Seed | Value, repeats | `launcher.seed` | 0 to 9999, a ring | Shown for the random mode only |
| Screen | Value | `launcher.screens` | Shared, Split (`launcher.screens.shared`, `launcher.screens.split`) | Shown for the co-op only |
| | Space | | | |
| Continue | Action | `menu.continue` | | Shown when there is a saved story to resume ("Continue") |
| Start game | Action | `menu.start` | | For the network a link to its panels ([network.md](network.md), "Launcher menu"). Disabled for the network on the original display |
| Options | Link | `menu.options` | | |
| Quit | Action | `menu.quit` | | Absent when the platform cannot quit |

The line under these rows, except the last two, says: "Not with the original display" (`launcher.hint.unavailable`) for the network
there, "The network cannot be used" (`launcher.hint.end-unavailable`) on a platform without one, a web page; else, for the speedrun, the best time of what is chosen, "Best time m:ss.hh" (`speedrun.best`) or
"No best time yet" (`speedrun.none`); for the battle, its best time or "Stay alive until the last wave"
(`launcher.hint.battle`); for the versus and the co-op, `launcher.hint.versus` and `launcher.hint.coop`,
or `launcher.hint.coop-split` with a split screen; for the network, how the last game ended, or `launcher.hint.network`; else nothing. Under Seed it says "The same number makes the same level"
(`launcher.hint.seed`). Under Continue it says the stage reached, "Stage 2-1" (`launcher.stage-reached`). Stage, Seed and Screen are the same row of the panel, since no mode has two of them: it has 4 rows at most.

**Options** (`options`), heading `menu.options` "Options":

| Row | Kind | Key | Values, in order |
|---|---|---|---|
| Language | Value | `launcher.language` | System, English, Français, Español, Deutsch, Português, Italiano |
| Sword level | Value | `launcher.sword-level` | Off = `swordLevel` false, On = true; shows Off in the original game |
| | Space | | |
| Display, Sound, Controls | Links | `launcher.display`, `launcher.sound`, `launcher.controls` | |
| Done | Action | `menu.done` | Back to the panel before |

Under Sword level: "The sword and its level in the panel" (`launcher.hint.sword-level`). It is disabled in the original game, with
`launcher.hint.set-by-original`, and on the original display, with `launcher.hint.view-fixed`.

**Display** (`display`), heading `launcher.display`:

| Row | Key | Values, in order: text = what is written | Default | Disabled |
|---|---|---|---|---|
| Original game | `launcher.original-game` | Off = `originalGame` false, On = true | Off | On the original display, which shows On |
| View | `launcher.view` | 4:3 = `base`, Wide = `wide`; shows Original (`launcher.view.original`) in the original game | Wide | In the original game, and on the original display |
| Filter | `launcher.filter` | None = `lionengine:none`, Smooth = `lionengine:bilinear`, HQ2X, HQ3X, CRT; those the renderer supports | None | |
| Whole scaling | `launcher.scaling` | Off = false, On = true | Off | |
| Vsync | `launcher.vertical-sync` | Off = `verticalSync` false, On = true; shown only where the platform turns it on and off | On | |
| Dynamic effects | `launcher.dynamic-effects` | Off = `dynamicEffects` false, On = true; shows Off in the original game | On | In the original game, and on the original display |
| | Space | | | |
| Done | `menu.done` | | | |

The line under the rows, the keys starting with `launcher.hint.`:

| Row | Text | In the original game | On the original display |
|---|---|---|---|
| Original game | `original-game` "The whole game as on the Amiga" | The same | `view-fixed` "Fixed by the original display" |
| View | `view` "Applied when the game starts" | `set-by-original` "Set by Original game" | `view-fixed` |
| Filter | None | None | None |
| Whole scaling | `scaling` "Whole pixels only, with borders" | The same | The same |
| Vsync | `vertical-sync` "Avoids tears in the picture" | The same | The same |
| Dynamic effects | `dynamic-effects` "Effects of the cinematics and the play" | `set-by-original` | `view-fixed` |

**Original game** (owner, 2026-12-24; [views.md](views.md), "Decisions"). On, the remake is the original game in every aspect: the
view of the original (play of 280 x 208, the menus, the cinematics and the loading pictures at 320 x 240) and every rule keyed on it
(`scene.MenuScenes#isOriginalMode`: the logic, the waits, the fades, the camera), the flicker of the original on a display of 50 Hz
or a multiple of it (requirement V4: every element that alternates, averaged at another rate), the flight of 6_1 and 6_e at 25
pictures a second (V5), no dynamic effect in the cinematics nor in the play and no sword in the panel. The
effects of the play do not change; the thunder and the drops go with the dynamic effects ([sound.md](sound.md), "Sounds of the ambience"). Off, the view chosen (Base or Wide), the mean of the alternating
elements, the flight at the rate of the screen. The view chosen, the dynamic effects and the sword level are kept while it is on, and come back when
it is switched off. The filter, the whole scaling and the vertical synchronization stay free (owner: as in an emulator): they are how the screen shows the picture, not the game. The
original display (`--original`) forces it on without writing it.

**Vsync** (requirement V12; owner, 2026-12-26). The vertical synchronization of the engine (`VerticalSync`): each picture is shown whole.
The row is shown where the platform accepts it both on and off (`Platform.isVerticalSyncSupported`, `scene.Game.isVerticalSyncOffered`):

| Platform | Row | What is asked |
|---|---|---|
| Desktop with OpenGL | Shown | `ON` or `OFF`, as the option: in the first request of the window (`desktop.OpenGlStart.getDisplay`), then at each change |
| Desktop with AWT (`--awt`, or without OpenGL) | Hidden | `DEFAULT`: the window has none |
| Android | Hidden | `DEFAULT`: the system always has it |

It is on by default because that is what the engine takes with OpenGL when it is left to choose (`DEFAULT` is on there). The rate of
the pictures does not change with it: they are paced at the refresh rate of the screen, the play between two of its 50 steps per
second is interpolated. On the original display, capped at 50 pictures per second (`Desktop.getMaxFrameRate`), the engine paces the
pictures without vertical synchronization while the screen is faster than the cap, on a screen of 60 Hz for example: On or Off is then the
same, one picture per step, and a picture may tear. On a screen of 50 Hz the option acts as elsewhere.

The cursor goes on a disabled row that has such a text, so that it is read; the row does nothing.

**Sound** (`sound`), heading `launcher.sound`: Music (`launcher.music`, `musicVolume`), Sound effects (`launcher.effects`,
`effectsVolume`), space, Done. Both are bars of 10 levels (`VOLUME_LEVELS`), full by default. They repeat while the direction is
held and stop at 0 and 10. Level = volume x 10, rounded; a change writes the level / 10.

**Controls** (`controls`), heading `launcher.controls`:

| Row | Kind | Key | Values | Default | When |
|---|---|---|---|---|---|
| Joystick | Value | `menu.joystick` | 1 Button = `jumpWithUp` true, 2 Buttons = false | 1 Button | |
| Assisted jump | Value | `launcher.assisted-jump` | Off, On | Off | |
| Touch size | Value | `launcher.touch-size` | Small = 0, Medium = 1, Large = 2 | Medium | Shown with touch controls only |
| Touch pad | Value | `launcher.touch-side` | Right hand = `touchLeftHanded` false, Left hand = true | Right hand | Shown with touch controls only |
| | Space | | | | |
| Keys | Link | `launcher.keys` | | | |
| Keys of player 2 | Link | `launcher.keys-player` | | | |
| Done | Action | `menu.done` | | | |

Under Joystick: "Up jumps, as in the original" (`launcher.hint.joystick-1`) or "Only the jump button jumps"
(`launcher.hint.joystick-2`). Under Assisted jump: "A jump a little late or early still counts" (`launcher.hint.assisted-jump`).

The touch sizes multiply the pad and the buttons of the launcher of the platform by 0.75, 1.0 and 1.35, rounded; the margin is
kept (`menu.TouchSizes`). From the layout of Android (`input.TouchLayout.DEFAULT`: pad 76, button 36, margin 10):

| Size | Pad | Button |
|---|---|---|
| Small | 57 | 27 |
| Medium | 76 | 36 |
| Large | 103 | 49 |

**Keys** (`keys`), heading `launcher.keys`: a row per action, a space, Default keys (`launcher.keys-reset`), Done. A row shows the
keys of its action, then " / ", then its buttons of the gamepad, each list joined by ", ", or "-" for none (`menu.LauncherKeys`). Its
confirmation waits for a key or a button; left and right do nothing.

| Row | Key of the text | Action | Default shown |
|---|---|---|---|
| Left | `launcher.key.left` | `LEFT` | LEFT / PAD LEFT |
| Right | `launcher.key.right` | `RIGHT` | RIGHT / PAD RIGHT |
| Up | `launcher.key.up` | `UP` | UP / PAD UP |
| Down | `launcher.key.down` | `DOWN` | DOWN / PAD DOWN |
| Jump | `launcher.key.jump` | `JUMP` | SPACE / A |
| Sword | `launcher.key.attack` | `ATTACK` | CTRL RIGHT / X |
| Pause | `launcher.key.pause` | `PAUSE` | P / START |
| Quit | `launcher.key.back` | `BACK` | ESCAPE / BACK |

- A name is the one of the engine without its prefix, its words apart, in capitals in every language. The left and the right Control
  of an action are the one name CTRL, one of them alone keeps its side (CTRL RIGHT). The numeric keypad is NUM, the direction pad PAD, the shoulders LB and RB, the triggers LT and
  RT, the sticks pressed LS and RS.
- The left stick moves as the direction pad does. It is not shown, not chosen, and kept whatever is chosen.

**Keys of player 2** (`keys-2`), heading `launcher.keys-player`: the same panel for the second player, without Pause and Quit, which are the
first player's. His default keys are in [versus.md](versus.md), "Keys"; the buttons of his gamepad are those of the first player.

### Modes

`menu.GameMode`, in the order of the row. The id is the name in lower case.

| Mode | Id | Text | Played |
|---|---|---|---|
| `STORY` | `story` | Story | Yes: introduction, story |
| `TRAINING` | `training` | Training | Yes: a stage mode with a stage of its own ([training.md](training.md)) |
| `RANDOM` | `random` | Random | Yes: a stage mode with a stage of its own, its level made from the seed ([random-levels.md](random-levels.md)) |
| `SPEEDRUN` | `speedrun` | Speedrun | Yes: a stage mode, one stage at once, against the clock ([speedrun.md](speedrun.md)) |
| `BATTLE` | `battle` | Battle | Yes: a stage mode with a stage of its own, the waves of an arena ([battle.md](battle.md)) |
| `VERSUS` | `versus` | Versus | Yes: a stage mode with a stage of its own, two players in the arena ([versus.md](versus.md)) |
| `COOP` | `coop` | Co-op | Yes: introduction, story, for two players on one screen or a split one, on its own save ([coop.md](coop.md)) |
| `NETWORK` | `network` | Network | Yes: the versus or the co-op with another machine, through panels of its own ([network.md](network.md)) |

The training, the random mode, the battle and the versus play the start of `stories/<id>/story.json`, a story set that `stories.json` does not list
(`GameMode.hasOwnStage`, `LauncherModel.getStageFile`). The story set and the stage of the options are kept for the other modes.

### Story sets

`stories/stories.json` (format `lionheart.stories`, version 1, read by `stage.StoryIndex`) lists the story files in its member
`stories`, at least one. The name of a set is the folder of its file, and must be a folder of `stories/`. The menu shows the text
of the member `title` of the story file. A new set is a folder with its `story.json` and a line in `stories.json`; no other place
is searched, in the package or outside it.

| Name | Title | Difficulties | Stages, in order |
|---|---|---|---|
| `lionheart` | `launcher.story.lionheart` "Original" | `beginner`, `normal`, `hard`, `lionhard` | 1-1, 2-1, 1-2, 2-2, 1-3, 1-e, 3-1, 3-2, 3-3, 4-1, 8-1, 5-1, 5-e, 6-1, 6-e, 7-1, 7-2 |
| `underworld` | `launcher.story.underworld` "Underworld" | The same four | u-1, u-2, u-e ([underworld.md](underworld.md)), then this menu without the ending of the game (`"ending": false` of the story file) |
| `desert` | `launcher.story.desert` "Desert" | The same four | d-1, d-2, d-e ([desert.md](desert.md)), then this menu without the ending; a new game gives the hero the sword 3 (member `sword` of the story file, 1 by default) |
| `third-cave` | `launcher.story.third-cave` "Third cave" | The same four | 2-3 ([third-cave.md](third-cave.md)) |
| `custom` | `launcher.story.custom` "Custom" | The same four | dusk, meet-1, meet-2 |

The beginner difficulty has other stages in two sets (member `chains` of the story file, [beginner.md](beginner.md), "The chain"):
`lionheart` has swamp, swamp-boss, spider-cave, ancient-town, lava, secret, airship, airship-boss, dragonfly, dragonfly-boss, tower, norka;
`underworld` has u-1-small, u-2-small, u-e-small. The other sets play the same stages in every difficulty.

What a stage mode takes of the difficulty:

| Difficulty | Text | Levels | Strength of the strokes |
|---|---|---|---|
| `beginner` | Beginner | `beginner` | 2.0 |
| `normal` | Normal | `normal` | 1.0 |
| `hard` | Hard | `hard` | 1.0 |
| `lionhard` | Lionhard | `hard` | 0.5 |

## Screens

**Drawing.** Background to front: the frame and the logo (layer 81), the texts, bars and marks (layer 82). Everything else is black.

**Logo and heading.** The first panel shows the logo in place of its heading. The others show their heading, centred, in the font
of their rows.

**Sharing of the box** (`LauncherLayout.share`). The title is at the top, the actions at the bottom, one under the other, the last one 42
over the bottom of the box. The rows are in the middle of what is left between the title and the first action; they go up when they
would reach the line under the rows. The first panel places its rows as if it had three (`LauncherPanels.HOME_PLACES`) and as if all its actions were shown, so that they stay
where they are when a mode adds or removes a row, or when Continue comes or goes.

**Columns.** A row with a value has its text at the left of a column as wide as the widest text of these rows, then the gap, the
left arrow, the value, its right arrow. The room of the values is the least one above, or the widest value of the panel if it is
wider, the value of a row that waits for a key counted as it was. The two columns are centred together as if a value took half its room. They then move left
as needed to keep the whole room of the values 40 pixels from the side of the box. A row without value is centred.

**Font.** Decided for each panel at each drawing (`LauncherLayout.plan`), from all its rows, hidden ones and spaces included:

1. The large font needs the two columns within the box less 80 pixels, and a place for every row between the title and the line under
   the rows, 20 lines more at least.
2. If the large font does not fit, the rows and the actions are shared the same way in the small font.
3. If the small font does not hold them all, the rows and the actions are one list which starts right under the title. As many as fit
   are drawn, and it scrolls.

The rows the box holds at most, over the actions:

| Font | Heading, 1 action | Heading, 2 actions | Logo, 3 actions | Logo, 4 actions |
|---|---|---|---|---|
| Large | 9 | 8 | 6 | 5 |
| Small | 19 | 18 | 13 | 12 |

With the texts of the game, the option "Original game" off and on, every panel is in the large font in the six languages and in every
view:

| Panel | Rows, hidden and spaces included | Actions |
|---|---|---|
| First | 5 | 4 |
| Options | 6 | 1 |
| Display | 5 | 1 |
| Sound | 2 | 1 |
| Controls | 7 | 1 |
| Keys | 8 | 2 |

No panel of the menu scrolls, in the fallback neither: 10 rows and actions at most, for 12.

**Values.** The arrows `<` and `>` are drawn on the row of the cursor only, when it is enabled and left and right change it. A bar
has a level each 1/12 of the room of a value, less a quarter for the space between two levels: 17 pixels apart and 13 wide in the
large font, 11 apart and 9 wide in the small one. A level is 14 lines high in the large font, 7 in the small one.

**Marks of the hidden rows.** A triangle of `GOLD`, 6 lines high, 10 pixels wide at its base, in the middle: 9 lines over the
first row when rows are hidden above, 2 lines over the end of the last place when rows are hidden below.

**Line under the rows.** The text of the row of the cursor, centred, over the first action, always in the small font.

**Fallback.** While the platform applies less than twice the frame of the play, the texts are drawn alone, in the small font: no
frame, no logo; the first panel shows its heading. The block is 190 lines high and at most 320 wide, centred: heading,
first row 18 lower, 13 rows (`FALLBACK_ROWS`) of 12 lines, then the line under them, 176 under the heading. The actions follow the rows
after an empty one; rows and actions that need more than 13 are one list, which scrolls.

**Fade.** `menu.MenuFade`, 15 steps (`STEPS`): the components of the colours, 4 bits each, go up from 0 to their value, or down to
0, by 1 per step. The scene fades up when it starts and down when it is left. A panel opens and closes without a fade.

## Input

Read once per step from the first player (`menu.MenuInput`). Nothing acts during a fade.

| What | Keys and buttons at a first start | Effect |
|---|---|---|
| Up, down | Arrows; direction pad, left stick | Cursor to the next row that can take it. One row per press, no repeat. Stops at both ends |
| Left, right | Arrows; direction pad, left stick | Value before, next value. The action of a row without value ignores them |
| Jump, attack or pause | Space, the right control key, P; buttons A, X, start | Runs the action of the row, else its next value |
| Back | Escape; button back | Leaves the panel. Nothing on the first panel |

These are the actions of the play: keys and buttons changed in their panel act on the menu at once. The step that follows such a
change takes no press from a button still held, so that the button just given to Jump or to Quit does not act on the panel.

**Gamepads.** On the desktop (opened by the launcher of the engine, `SdlGamepads`) and on Android, up to four gamepads: the
second one plugged in is the second player's in the modes with two players ([versus.md](versus.md), "Keys"), and does nothing elsewhere; the
others are the first player's. The menus read those of the first player only, so a button of the second player is chosen with them too. A gamepad may be plugged in or out at any time: what it held
is released, the play goes on without a pause, and it works again once it is back. When SDL cannot start on the desktop, the log
has the warning "No gamepad library: the game runs without gamepads" and the game is played with the keyboard.

**Rows that take the cursor** (`LauncherRow.isChoice`): those with an action or a change, enabled, or disabled with a text for
the line under the rows. A disabled row does nothing. Spaces, and disabled rows without text, are skipped.

**Repeat.** Left and right held repeat after 20 steps (`REPEAT_DELAY`), then every 7 (`REPEAT_INTERVAL`), on the rows Stage,
Seed, Music and Sound effects only.

**Pointer**, the mouse or the first finger:

- The cursor goes to the row under the pointer when the pointer moves. A pointer that rests on a row when the menu appears, or
  that has just come on the frame, does not move the cursor.
- A row is reached as far from the middle of the box as the widest of the columns, plus 8 pixels (`REACH`), over its whole pitch.
- A click puts the cursor on the row and acts: the value before on the left arrow (8 pixels further at its left), else the action
  or the next value, the right arrow included. A row with both a value and an action changes its value from the left arrow on, and acts on its text. On a disabled row it moves the cursor only, if the row can take it. On a space or
  elsewhere it does nothing.
- A tap shorter than a step is a click, at the place touched, though the finger is off the frame when the step is read. The main
  menu reads its input the same way.
- A click on a mark of the hidden rows puts the cursor on the first row hidden on that side that can take it. The mark is
  reached 24 pixels at each side of the middle, on 8 lines.
- The pad and the buttons of the touch controls are not drawn: a finger clicks the rows.

**Capture of a key or a button.** The confirmation of a row of the keys waits for a button. The value shows "...", the line under
the rows says "Press a key or a pad button" (`launcher.hint.press`). The next step with a button pressed decides:

| Button | Result |
|---|---|
| Back action of the first player, whatever its key or its button | The wait ends, nothing changes |
| Key of the keyboard | It becomes the only key of the action, its buttons kept, and the wait ends |
| Button or trigger of a gamepad | It becomes the only button of the action, its keys kept, and the wait ends |
| Stick of a gamepad | Ignored, the wait goes on |
| Left button of the mouse, or a tap | The wait ends, nothing changes; the row under the pointer does not act |
| Another button of the pointer | Ignored, the wait goes on |

The key is taken from the seven other actions of the panel, which may then show "-". A key of another player is swapped: he takes the
one it replaces ([versus.md](versus.md), "Keys"). A button is taken from the other actions of the same player only, as each has his
gamepad. The keys of the other actions of the game, those of the cheat mode for example, are kept. "Default keys" gives the
player of the panel every binding of a first start, gamepad included.

**Sound.** A move of the cursor and a change of an option each play the tune effect of the main menu (`MenuSound.ping`). A
confirmation of an action, the opening of a panel and the way back play nothing. The menu has no music.

## Each step

`LauncherScene.update`:

1. While the frame is the fallback, ask again for twice the frame of the play. Once it is applied, the drawing is made again for
   it, with the box.
2. Read the input.
3. Move the fade by one step.
4. If the scene is leaving and the screen is black, run what follows, once. Nothing is drawn after it.
5. Else, if the fade is over, run the panel:
   1. Place the rows of the panel shown.
   2. If the pointer moved while it was on the frame, put the cursor on its row.
   3. If the row of the cursor is hidden or cannot take it any more, put the cursor on the row a panel opens on ("State"); bring
      its row into the rows drawn.
   4. Do one thing at most, the first that applies: the button waited for; back; a click; left or right; the confirmation;
      up; down.
   5. Do step 3 again, for the panel shown now.

## Events

**Start of the game** (`scene.Startup`). The options are read before the window opens: view, filter and scaling are those of the
file. The filter is tried on the renderer in the first frame, drawn without it: a filter whose shader the driver refuses is
replaced by none, with a warning in the log (`scene.DisplayFilters`). The first scene is the launcher menu (`MenuScenes.start`).
The sound is paused while the application is in the background, on the desktop a minimized window.

**End of the game.** Once the loop has stopped, the scenes are left, the saves are written and the sound is closed: after the window on the
desktop, by the launcher of the engine, which runs the end of the game (`Game.createFactory`, `GameContext.onClose`); in `onDestroy` on Android (`scene.GameRun`).

**Start, any mode.** The options are written, the screen fades down in 15 steps. Then, the screen black
(`LauncherFlow.start`, `MenuScenes.applyView`):

1. The frame of the play of the view chosen is computed for the surface of the platform. If it is another one, it is asked of the
   platform. If applied, it becomes the frame of the play, and the introduction and the extro are made again for it.
2. The mode starts.
3. The scene, as it ends, asks for the frame of the play as it is now.

**Start, story.** The introduction, then, once it ends or is skipped, a new game of the story set and the difficulty of the options,
at the loading picture of its first stage (`MenuScenes.story`, `MenuScenes.startGame`). The save of that story set and difficulty is replaced then, not
before. No main menu is shown (owner, 2026-12-26):

- The end of the story plays the extro, then comes back to the launcher menu.
- The game over follows the reference spec (`docs/reference/specs/menu.md`, "Screens"), then the launcher menu.
- The quit of the play comes back to the launcher menu.

**Start, story, in the original game** (the option "Original game", or the original display; `MenuScenes.isOriginalGame`). The main
menu of the original has its place, as in the original (`MenuScenes.title`):

- It follows the introduction, and its Start game starts the new game.
- It follows the extro, the game over and the quit of the play.
- Its row Quit stops the tune of the sound test and comes back to the launcher menu (`MenuScenes.toLauncher`).

**Continue** (`menu.LauncherContinue`, `MenuScenes.resume`; owner, 2026-12-26). The saved story goes on: after the fade down, the stage reached is
loaded, with its loading picture if it has one, then played from the checkpoint reached with the stock saved. Neither the introduction nor the main menu is
shown, in the original game neither. The story then ends, is lost or is quit as one that was started.

- The save is the one of the story set and the difficulty chosen, of the co-op in the co-op. The other modes have none; the network has its own row
  Game ([network.md](network.md), "Launcher menu").
- The row is shown when the save is past the start of the story: another stage than the first, or a checkpoint of the first. A new
  game, a game over without continue and the end of the story leave a save at the start, so no row.
- A stage that the story set does not have any more is not resumed.

**Start, speedrun** (`LauncherFlow.createStage`, `PlayScene.alone`). The clock, the end of the run and the best times are in
[speedrun.md](speedrun.md). The stage of the row Stage starts at once, from its start:

- No introduction, main menu, story text nor loading picture.
- The levels and the strength of the strokes of the difficulty. Not its hearts, tries nor continues: the stock of a new game.
- The parts of a boss are those of the story set. A stage that is the boss part of another starts from that other stage
  (`scene.BossSwitch`).
- No progress is written.

| End of the stage | What follows |
|---|---|
| Exit reached, or victory over the boss | The end of the run, with its time, until a button; then the launcher menu |
| Quit | Launcher menu, without time |
| Game over | No question: 2 lives are given back (`Stock.LIVES_NEW_GAME`), the stage goes on, the time too |
| Pose of the extro in the cheat mode, with the debug view | Launcher menu, without time and without extro |

**Start, training.** As the speedrun, on its own stage, and back to the launcher menu without time in every case.

**Start, battle.** As the training, on the arena. The end of the run tells the time held ([battle.md](battle.md)), then the launcher
menu; a game over ends the run, no life is given back.

**Start, versus.** As the battle, with two players. The end of the run tells the winner or the draw ([versus.md](versus.md)).

**Start, co-op.** As the story, Continue included, with two players ([coop.md](coop.md)).

**Start, random.** As the training, in the level made from the seed. The exit takes the next seed and writes the options; a quit keeps the
seed.

**Return to the launcher menu.** A new scene on the same model: first panel, cursor on the first row, fade up.

**Quit of the launcher menu.** The options are written, the screen fades down, then the loop stops.

**Changes:**

| Change | What follows at once |
|---|---|
| Story set | The difficulty is kept if the set has it, else it is `normal` if the set has it, else its first one. The stage becomes empty: the start of the set |
| Language | The texts are loaded again, for this menu, the main menu and the play. `system` is the language of the system, English when the game has no text for it |
| View | Nothing. The frame changes when a mode starts |
| Filter, whole scaling | The display request applied, with the new filter and scaling policy (whole multiples, or fit); the window and the screen mode are kept (`Game.display`, `scene.DisplayFilters`) |
| Volume | The volumes of the audio |
| Key | The bindings of the players |

Every change of the option "Original game", a view, a filter or a language leaves the panel and the cursor as they are. The rows are placed again at the next
drawing.

## Edge cases

- **Frame refused.** The screen or the window is smaller than the frame of the menu, and the platform refuses it. The fallback is
  shown, and the frame is asked again at each step: the window may grow, or a phone turn, while the menu is shown. The panel and
  the cursor stay as they are when it is applied.
- **Original display** (`--original`). The frame of the play is always 320 x 240, the one of the menu 640 x 480. It forces the
  option "Original game": Original game, View, Dynamic effects and Sword level are disabled and show On, Original, Off and Off; the display
  panel opens with its cursor on Filter. The members `originalGame`, `view`, `dynamicEffects` and `swordLevel` are kept in the file, and have no
  effect there.
- **Debug view alone (`--debug`).** The launcher menu and the story are those of a player. The cheat mode is in every mode (requirement P13).
- **Development build.** The gallery comes first, then the launcher menu. The story plays the test level after the introduction,
  whatever the story set; Continue plays the saved story. A stage mode plays the stage chosen.
- **Story set without stages, without difficulties, or an empty list of sets.** Refused when the file is read: each list has one
  item at least. A set listed without its file fails when it is chosen. There is no message to the player.
- **Saved mode unknown.** It counts as the story. The file keeps the unknown id until the row changes.
- **Saved stage unknown.** The start of the story set is shown and played.
- **Saved story unknown.** The first set takes its place when the model is created, for every mode.
- **Saved difficulty unknown, or that the story set does not have.** `normal`, else the first one of the set, takes its place when
  the model is created.
- **Saved filter that the renderer does not support.** Its name is shown; the next value is counted from the first of the list.
- **Filter whose shader the driver refuses.** It is offered, as the refusal is known only when it is tried. Chosen or saved, it keeps its
  name in the row and in the options, and the picture is shown without filter.
- **`options.json` refused** (a member out of its range, an unknown member). The backup is read, else every option takes its
  default.
- **Window closed by the system.** The game writes what it holds in memory as it closes, since the desktop platform tells the
  background only when the window is minimised: the options, with a change made on the first panel or in a panel that is not left
  yet, and the progress of the story, up to the last checkpoint reached. What was played since that checkpoint is lost. A
  process that the system kills writes nothing: what was only in memory is lost.
- **Key or button given twice.** The last action to take it has it; the other shows "-". What the first player has on the back
  action cannot be given to another action, in either panel: it ends the wait. An action can lose its last key: a menu without key for up or down is used with the pointer,
  and "Default keys" repairs it.
- **Key of the cheat mode or of the screenshot.** Accepted. The key then does both.
- **`options.json` with the keys of a version without gamepad on the desktop.** Its bindings are kept as they are: "Default keys" gives
  the left stick.
- **Android.** The rows of the keys are shown on every device. A tap opens the wait and the next one ends it without a change. The
  back key of Android is bound to the back action (`input.Actions.createDefaultBindings`), as Escape: it leaves a panel. It stays
  bound when the player gives the back action another key, is not shown in the keys panel, and is added to the bindings of an
  `options.json` written before it.
- **Mouse on the desktop.** The system cursor is shown over the launcher menu, as over the main menu and the gallery
  (`scene.FrameRender.showCursor`).
- **Flicker of the original game.** Shown when the refresh rate of the display is 50 Hz or a multiple of it (`scene.GameSetup`,
  `refreshRate`: the mode of the screen on the desktop, the rate of the display on Android, 50 on the original display), read once
  at the start. With another rate, or a rate that is not known, the original game shows the mean of the alternating elements
  (`scene.MenuScenesTest#testFlicker`, `scene.OptionsPictureTest#testFlickerNotOffered`, `view.FlickerCoverageTest`).
- **Cheat mode in a stage mode.** The training and the random levels have it, the others with the debug view only (requirement P13). A stage key loads the stage that the story of the play names for it (`cheats` of its
  `story.json`; a story without the member has no stage key), and its end comes back to the launcher menu without time.
- **Clicks before the screen is shown** are lost, as every input during a fade.

## Display between steps

Nothing is drawn between two steps: the fade, the cursor and the values change by steps, whatever the rate of the screen. The
rows are placed at each picture from the state of the last step. `render` ignores its two arguments.

After the action that follows the fade down, the scene draws nothing: the picture stays black until the next scene.

## Tests

Classes of `game/src/test/java/com/b3dgs/lionheart/`, unless another module is named.

| Test | What it asserts |
|---|---|
| `menu.GameModeTest#testIds`, `#testFlows`, `#testNames` | Ids, unknown id as the story, what each mode is, names in the strings |
| `menu.LauncherLayoutTest#testBox` | Box of each view, on the size of the frame picture |
| `menu.LauncherLayoutTest#testShare`, `#testPlacesKept` | Actions at the bottom, rows in the middle; places kept when a row is added |
| `menu.LauncherLayoutTest#testFontOfThePlan` | Font by number of rows and width |
| `menu.LauncherLayoutTest#testColumns`, `#testTextsClearOfTheFrame` | Columns inside the box, texts clear of the frame in each view |
| `menu.LauncherLayoutTest#testTitle`, `convert.menu.MenuPicturesTest#testLauncherTitle` | The logo of the introduction at its own pixels, centred, in gold |
| `convert.menu.MenuPicturesTest#testLauncherFrameGold` | The frame in the gold of the original menu and the reds of its gems, no other colour |
| `menu.LauncherLayoutTest#testFallback`, `#testPointer` | Rows inside the frame of the play; what the pointer is on |
| `menu.LauncherPictureTest` | Every panel drawn in six languages in the base and the wide view, nothing over the frame picture; same places in every mode. `-Dlionheart.frames=<folder>` writes the pictures |
| `menu.LauncherRowTest#testLabel`, `#testChange`, `#testActivate`, `#testBar`, `#testEnabledAndShown` | Label, change, action, bar, disabled and hidden rows |
| `menu.LauncherRowTest#testDisabledWithHint`, `menu.LauncherPageTest#testDisabledWithHint` | A disabled row with a text takes the cursor and does nothing; the cursor starts on an enabled row |
| `menu.LauncherPageTest#testCursor`, `#testRepeat`, `#testSettle` | Moves of the cursor, repeat, cursor of a row that disappears |
| `menu.LauncherPageTest#testOpenAndBack`, `#testPointer` | Stack of the panels; hover, click, left arrow |
| `menu.LauncherPageTest#testScroll`, `#testCapture` | Scroll and marks; the button waited for, a click that ends the wait |
| `menu.LauncherPanelsTest#testHome`, `#testHomeRandom`, `#testHomeSpeedrun`, `#testHomeBattle`, `#testHomeVersus`, `#testHomeCoop`, `#testHomeUnavailable`, `#testOptions`, `#testSwordLevel`, `#testDisplay`, `#testSound`, `#testControls`, `#testKeys`, `#testKeysOfSecondPlayer` | Rows, values and texts of each panel |
| `menu.LauncherPanelsTest#testLongestKeysFit` | The longest names inside the frame, the columns still while a key is waited for |
| `menu.LauncherPanelsTest#testPanelsFitInEveryLanguage` | Large font in the base and wide view, no text over another, in six languages, "Original game" off and on |
| `menu.LauncherModelTest#testOriginalGame`, `save.OptionsFileTest#testOriginalGame`, `scene.MenuScenesTest#testOriginalDisplay` | The option "Original game": its view, the view chosen kept, no dynamic effect, one member of the file, forced by the original display |
| `menu.LauncherModelTest#testQuit`, `#testUnknownNames` | Options written before the quit; unknown story set, difficulty and stage replaced |
| `menu.LauncherPanelsTest#testVerticalSync`, `menu.LauncherModelTest#testVerticalSync`, `scene.LauncherFlowTest#testVerticalSync` | Vsync: its row, on by default, told to the display at once; hidden, and `DEFAULT` asked, on a platform that fixes it |
| `save.OptionsFileTest#testVerticalSync` | `verticalSync` written, read, on in a file without it, of either version |
| `scene.DisplayFiltersTest#testVerticalSync`, `#testVerticalSyncFixed` | The request at the start and after a change, in effect from the next picture; nothing refused by a platform that fixes it |
| `desktop.OpenGlStartTest#testVerticalSync`, `desktop.DesktopTest#testVerticalSyncOfTheWindows` (module desktop) | The first request with OpenGL and with AWT; what each window accepts, on by default with OpenGL |
| `menu.LauncherModelTest#testSeed` | The seed as a ring, kept in the options, the next one written |
| `menu.LauncherModelTest` (the other tests) | Change of each option, what is told to the game, best time of the stage chosen, how a time is written |
| `menu.LauncherKeysTest#testNames`, `#testBind`, `#testTaken`, `#testButtons` | Names of the keys and of the buttons, key or button given, taken from another action, cheat keys and stick kept |
| `menu.LauncherModelTest#testButtonsOfTheSecondPlayer`, `input.ActionsTest#testSecondPlayer` | Buttons of the second player: his defaults, a key swapped with the other player and a button not |
| `input.DeviceSetTest` | The keyboard and each gamepad given to its player |
| `menu.MenuInputTest#testGamepad`, `#testRebound` | Menu moved by a gamepad, a trigger as a button to give; a button just given does not act |
| `desktop.DesktopGamepadTest#testPluggedInAndOut`, `#testTwoGamepads`, `#testWithoutSdl` (module desktop) | A virtual gamepad of SDL plugged in, played, unplugged while held, plugged in again; two of them, a player each; the start without SDL |
| `menu.LauncherStoriesTest#testNames`, `#testEveryStorySet` | Sets of the game, each with its texts and its files |
| `menu.LauncherSceneTest#testEnter`, `#testLeave` | Frame asked, fades of 15 steps, what follows run once |
| `menu.LauncherSceneTest#testInput`, `#testPointer` | Input ignored in a fade, options written at the way back; pointer at rest |
| `menu.LauncherSceneTest#testShortTap`, `menu.MenuInputTest#testShortTap` | A tap shorter than a step is a click |
| `menu.LauncherSceneTest#testFrameRefused`, `#testFrameAskedAgain`, `#testPlayFrameAtTheEnd` | Fallback, then box once the window grows; frame of the play given back |
| `menu.LauncherContinueTest`, `menu.LauncherLayoutTest#testPlacesKeptWithContinue`, `save.SavesTest#testFindProgress` | The row Continue: shown for the save of the choices past its start, the stage reached; it moves no other row; the save read without being held |
| `scene.LauncherFlowTest#testContinue`, `scene.WholeStoryTest#testContinue` | The stage of the save at once, without introduction nor main menu |
| `scene.LauncherFlowTest#testStoryOriginal`, `scene.WholeStoryTest#testFromLauncherOriginal` | The main menu of the original in the original game, its quit back to the launcher menu |
| `scene.LauncherFlowTest#testFirstScene`, `#testStory`, `#testView`, `#testDisplay` | First scene, way of the story, change of the view and of the display |
| `scene.DisplayFiltersTest`, `scene.GameRunTest`, `scene.GameFactoryTest` | A filter refused by the driver at the start and after a change; the sound in the background, the end of the game, which writes the saves |
| `scene.LauncherFlowTest#testStageMode`, `#testStageQuit`, `#testStageModeNeedsAStage` | Stage played alone, its time told then its best time in the menu, quit without time, story refused |
| `scene.LauncherFlowTest#testTraining`, `menu.LauncherModelTest#testOwnStage` | The stage of the training, the game over, the exit without time; the choices of the other modes kept |
| `scene.LauncherFlowTest#testRandom`, `#testRandomQuit` | The level of the seed, the same after a game over; the next seed after the exit, the same after a quit |
| `scene.LauncherFlowTest#testStageCheats` | With the debug view, no time once the cheat mode was on; the pose of the extro leaves for the launcher menu |
| `scene.LauncherFlowTest#testQuitWrites`, `#testTuneStopped`, `#testSystemCursor` | Options written before the fade of the quit; sound test stopped; system cursor shown |
| `scene.GameTest#testCinematicEffects` | Start of the game with the real menu, up to the introduction |
| `stage.StoryIndexTest#testExample`, `#testGame`, `#testRefused` | List of the story sets, documents refused |
| `save.OptionsFileTest#testModeAndStage` | `mode` and `stage` written, read, defaults of a file without them, empty mode refused |
| `strings.StringsTest#testMenuTextsFitTheLauncher`, `#testLauncherWidths` | Widths of the texts |
| `convert.menu.MenuPicturesTest#testLauncherFrame` (module convert) | Size and transparency of the frame, nothing inside, its corners, crown and leaves those of the original |
| `game/src/test/resources/first-scene-check.json` (desktop screen test, `scripts/check-android.py`) | Within 30 s, at least 0.1 % of the display in `#999999`, tolerance 8 |

## To be defined

| Subject | Choice taken |
|---|---|
| Speedrun: hearts and tries of the difficulty, game over | The stock of a new game, the lives given back at a game over |
| Speedrun: boss part offered as a stage | It starts from the stage that holds it. The other open points of the mode are in [speedrun.md](speedrun.md) |
| Introduction and extro of a custom story set | Those of the original |
| Random mode: a way to type the seed | None: one by one, held to repeat |
| Frame: which picture of the ending, its size | The gold one of `hall.png`, at its own pixels, as slim as the texts and the logo; the silver one of `reunion.png` has thin straight bars, and doubled the gold one touches the edges of the screen and leaves less room for the texts |
| Title of the first panel | The logo of the introduction in the gold of the frame (owner, 2026-12-26); in its own colours it looks olive beside the frame |
| Names of the buttons | Those of the pads of Xbox, whatever the pad |
| Gamepad unplugged during a play | No pause |
| Left stick | Moves as the direction pad, not shown nor chosen |
| Key also used by the cheat mode or the screenshot | Accepted without a warning, both actions answer |
| Touch controls by pixels | Three sizes and a hand only |
| Default view | Wide (`Options.DEFAULT_VIEW`) |
| Sound test of the main menu | In the original game only, with that menu; the launcher menu has none |
| Start game over a saved story | It replaces the save without a question |
| Texts `launcher.*` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
