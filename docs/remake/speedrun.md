# Speedrun

One stage of a story set against the clock: the time runs over the play, the end tells it, and the best time of each stage and
difficulty is kept and shown in the launcher menu. It is a mode of this menu.

## Scope

Covered: the mode Speedrun of requirement G5 ([requirements.md](../requirements.md)): the clock, the end of a run, the best times.
Elsewhere: the questions and their defaults ([modes.md](modes.md), 9 to 12, taken by the owner on 2026-12-22), the menu and the start of
a stage alone ([launcher.md](launcher.md)), the files of the player ([decision 0007](../decisions/0007-saves.md)).

Units: pixels of the view, y downwards; steps of the play of 1/50 second.

Decided (owner, 2026-12-22): the stages are those of the story sets, one per run; after a death the hero is back at the checkpoint and
the time goes on; a clock on the screen, a best time by stage and difficulty, the pauses out of the time; one player.

## State

| What | Where | Default |
|---|---|---|
| Time of the play, in steps | `scene.SpeedrunClock`, held by `scene.PlayScene` for every play; read by this mode and by the end of a random level | 0 |
| Run: story set, stage, difficulty, what its end tells | `scene.Speedrun`, a `scene.ModeRun` as the battle ([battle.md](battle.md)), given to the play by `scene.LauncherFlow` for this mode only | None |
| Best times | `times.json` of the user data folder (`save.BestTimes`, held by `save.Saves`), beside `options.json` | No time |

The file, format `lionheart.times`, version 1 (`save.BestTimesFile`):

```json
{"format": "lionheart.times", "version": 1, "times": [
  {"story": "custom", "stage": "dusk", "difficulty": "normal", "steps": 642}]}
```

| Member | Type | Meaning |
|---|---|---|
| `story` | text, 1 character at least | Folder of the story set in `stories/` |
| `stage` | text, 1 character at least | Id of the stage in the story set, as the row Stage shows it |
| `difficulty` | text, 1 character at least | File of `difficulties/`, without extension |
| `steps` | whole number, 1 at least | The best time |

Every member is required. It follows the rules of the other files of the player: written whole with a backup copy, brought to the current
version by one step per older version (none yet), read the first time the times are asked for. A missing file is no time yet; a damaged one, or
one of another format or of a newer version, gives its backup, else no time yet, with a warning in the log. It never stops the game.

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| `Speedrun.DELAY` | 25 | Steps after the end of the stage where a button does not leave yet: half a second |
| `ClockView.TOP` | 1 | From the top of the view to the band, as the panel |
| `ClockView.TOP_UNDER_SWORD` | 17 | The same when the panel of a single player shows the sword (option "Sword level", requirement S1): under it |
| `ClockView.DIGIT_WIDTH` | 8 | Place of each digit, the widest one of the font, so the clock does not move while it runs |
| `ClockView.PADDING_X`, `PADDING_Y` | 4, 1 | Around the time in the band |
| `ClockView.LINES` | 11 | Lines of the letters: the band has 13 |
| `ClockView.LAYER` | 48, 49 | Band, time: over the world, under the panel (50) |
| `HintView.BAND` | `0xC0000000` | Black band, three quarters opaque, as the hints of the training |

A time is written as minutes, seconds on 2 digits, hundredths on 2 digits (`menu.LauncherValues.formatTime`). A step is 2 hundredths: 642
steps are 0:12.84. The font is `panel/fonts/font-loading.fnt`, white, with ":" and "." 6 wide. No picture was made for the mode.

## Screens

**Clock** (`panel.ClockView`, drawn by `scene.SpeedrunDrawing` after the panel and under the touch controls). In the middle of the top of the
view, between the crystals and the amulet of the panel. With the sword in the panel of a single player (columns 143 to 158 of 280, 162 to
177 of 320, 213 to 228 of 426, lines 1 to 16), the band starts at line 17, under it; without it (option off, original game, original display)
and in a versus, whose swords are at the sides, at line 1:

| View | Crystals end at | Band of a time under 10 minutes (60 wide) | Amulet starts at |
|---|---|---|---|
| Original, 280 x 208, and the picture of `--original` | 89 | 110 to 170 | 201 |
| Base, 320 x 240 | 89 | 130 to 190 | 241 |
| Wide, 426 x 240 | 89 | 183 to 243 | 347 |

From 10 minutes it is 68 wide, from 100 minutes 76: it stays clear in each view. The prompts of the panel (PAUSE) are at the left, the hints and
the touch controls at the bottom.

**End of a run**, over the last picture of the play, which stands still with its clock. The lines are centred in the middle of the view, on
the band of the hints (`panel.HintView.renderMiddle`):

| Line | New best time | Else |
|---|---|---|
| 1 | "Time 0:12.00" (`speedrun.time`) | The same |
| 2 | "New best time!" (`speedrun.new-best`) | "Best time 0:12.84" (`speedrun.best`) |
| 3 | "Best time before 0:12.84" (`speedrun.before`), or "No best time before" (`speedrun.first`) | None |
| Last | "Push button" (`loading.push`) | The same |

**Launcher menu.** The line under the rows of the first panel says "Best time 0:12.84" (`speedrun.best`) for the story set, the stage and the
difficulty chosen, or "No best time yet" (`speedrun.none`). It follows each change of these rows.

## Each step

1. The first step of the play is the first one of the time: a stage alone starts at once, without the wait nor the black steps of a load, and
   the hero answers in its first step.
2. The play makes its step. If the cheat mode, which only the debug view opens here, is on after it, the play has no time any more, for good.
3. Else, if no prompt is shown after it, one is added to the time. So a step of the time is a step of the play: under the pause and the
   question of the quit nothing moves and nothing counts, and the step whose button ends the prompt is played and counts.
4. The step where the stage ends counts, and it is the last: the exit is taken, or the pose of the victory over the boss is over.

The clock of the machine is never read. The play has its usual seed, so the same buttons at the same steps give the same time everywhere.

## Events

| Event | What follows |
|---|---|
| Start in the launcher menu | The stage at once, the clock at 0:00.00 |
| Death | The last checkpoint, else the start. The time goes on |
| Game over | 2 lives are given back and the stage starts again from its start. The time goes on |
| Exit, or victory over the boss | The best time replaced if the new one is shorter, and written at once. Then the end of the run, until jump, sword, pause or quit is pressed; then the launcher menu |
| Quit | Launcher menu, nothing kept nor told |
| End of the stage without a time (cheat mode, with the debug view) | Launcher menu at once, nothing kept nor told |

## Edge cases

- **Same time.** Not a new best: nothing is written.
- **Last stage of the story.** It ends as the others, with its time and without the extro. The extro pose of the cheat mode (key 5) ends the stage
  too, without time since the cheat mode is on.
- **Cheat mode.** Its keys answer nothing (requirement P13; `scene.CheatRule`): the time goes on and counts. With the debug view (`--debug`) or in a
  development build the mode is there: one step with it on is enough, even switched off again: the clock disappears and the run keeps no time. A stage reached by a
  stage key can only be reached this way, so it never has a time. A play without time stays so over the load of another stage.
- **Boss part chosen as a stage.** The run starts from the stage that holds it, and its time is kept under the stage chosen.
- **Stage that meets another** ([passage.md](passage.md)). Played alone, it ends at its exit.
- **Button held at the exit.** It does not leave the end of the run: a new press is needed, 25 steps after the end.
- **Game left during the end of a run.** The best time is already written.
- **Time of a story set or stage that the game has no more.** Kept in the file, never shown.
- **Same stage twice in the file.** Its shortest time counts.
- **Battle.** The same clock, end of a run and file, but the longest time is the best ([battle.md](battle.md)).
- **Training and random mode.** No clock, no time told, no time kept.

## Display between steps

The clock shows the time of the last step, whatever the rate of the screen. At the end of a run the picture is the one of the end of the
last step: nothing moves between two steps.

## Tests

| Test | What it asserts |
|---|---|
| `scene.SpeedrunTest#testRoute`, `#testSameRouteSameTime` | Recorded routes of dusk and 1-1 through the launcher menu: the time is their number of steps to the exit, the same at each replay; the button that leaves the end |
| `scene.SpeedrunTest#testPause`, `#testQuestion` | A pause of 500 steps in the middle of a route changes nothing; the question of the quit |
| `scene.SpeedrunTest#testDeath` | A death, then a game over: every step counts |
| `scene.SpeedrunTest#testLastStage` | 7-2 to the victory over its boss: its time, then the launcher menu |
| `scene.CheatRuleTest` | The modes with and without the cheat mode, by its real keys, with and without the debug view; the time kept after them |
| `scene.SpeedrunTest#testCheats`, `#testQuit`, `#testBest` | No time kept; first, worse and better time, with the lines of the end |
| `scene.SpeedrunDrawingTest` | Place of the clock in the three views and in the original display; none in the random mode, in the story, after the cheat mode; place of the end |
| `save.BestTimesTest` | Best time by story set, stage and difficulty; format, files refused, backup |
| `menu.LauncherModelTest#testBestTime`, `menu.LauncherPanelsTest#testHomeSpeedrun` | Best time shown for what is chosen |
| `scene.LauncherFlowTest#testStageMode`, `#testStageQuit`, `#testStageCheats` | The mode from the launcher menu and back |
| `strings.StringsTest` | Keys in the six languages; each line fits the narrowest view (256 pixels) |

## To be defined

| Subject | Choice taken |
|---|---|
| Texts `speedrun.before`, `best`, `first`, `new-best`, `none`, `time` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
| End of the time of a boss | The end of the stage, after the amulet and the pose of the victory, not the last stroke |
| Assisted jump, 1 or 2 buttons | They do not change the place of a time: one best time whatever these options |
| Boss part chosen as a stage | Two best times for the same run: one under the stage, one under its boss part |
| Another version of the game changes a stage | The times stay; no way to erase them but the file |
| Times of the other runs, a name, a ghost | Only the best time is kept |
| Clock hidden by choice | No option |
| The four empty maps of the old remake, a race of two players | Not made: the maps later as a story set, the race after the co-op |
