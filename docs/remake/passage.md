# Passage without interruption

The hero leaves a stage and is in the next one at the same step: no picture, no black step, no loss of speed. The next stage is loaded
while the first one is played, and both have the same ground where they meet.

## Scope

Covered: the passage `seamless` of requirement T5 ([requirements.md](../requirements.md)) between two stages of a story set, the two
stages `meet-1` and `meet-2` made for it, the check of the editor. The questions and the answers of the owner (2026-12-22) are in
[transition-and-random-levels.md](transition-and-random-levels.md). Elsewhere: the end of the other stages and the save
([game-loop.md](../reference/specs/game-loop.md), "End of a stage"), the boss parts, which use the same word for another change
([game.md](../game.md), "Display of the boss parts"), the files of a stage ([modding.md](../modding.md)).

Units: cells of the level (16 pixels, one meter), x from the left, y upwards; pixels, y downwards, for the views; steps of 1/50 second.

## State

| What | Where | Life |
|---|---|---|
| The passage of the stage played: its link, its load, the steps waited | `scene.PassageRun`, held by `scene.PlayStage` | From the load of a stage of a story to its end; none without such a link |
| The load of the next stage | `scene.PassageLoad` | From the last checkpoint to the change, or to the end of the play |
| The files read by the worker | `scene.PassageStage` | With the load |
| What the stage left still holds | `scene.PlayStage`, a queue | Emptied by one handle a step |
| The colours between both themes | `view.ThemeSlide`, held by `view.StagePicture` | From the change, 100 steps; the drawing only reads the step |
| The black of a link `fade` | `scene.StageFade`, held by `scene.CurrentStage` | From the end of a stage until the picture of the next one is whole |
| The wall at the seam | `scene.PassageWall`, held by `scene.PassageRules`, the rules of the stage played | From the change to the end of the play |

Nothing new is saved: the save names the stage reached and its checkpoint, as before.

### Which links

| `passage` of the link | What it does |
|---|---|
| `seamless`, to a stage with a link `boss-victory` | The switch to a boss part (`stage.BossLinks`), unchanged: the three of the original story |
| `seamless`, to any other stage | This passage (`stage.SeamLinks`) |
| None | The stage ends as those of the original: the loading picture if the next stage names one, else 3 steps without the game and 10 black ones. No link of the original story names a passage but its three `seamless` |
| `cut` | The next picture at once: "Cut and fade" |
| `fade` | Picture to black, load, black to picture: "Cut and fade" |

`stage.StoryLink.passage()` is `null` for a link that names none, so that a named `fade` is not an absent one.

### Cut and fade

Both work between any two stages of a story, on every kind of link. The stock, the save, the music and the start of the next stage are
those of any other end of a stage. Neither shows the loading picture of the next stage nor the 13 steps after a load; the restarts and
the continues of that stage keep theirs. The ending of the story and the launcher after the last stage are unchanged.

| Step | `cut` | `fade` |
|---|---|---|
| The exit is met | The stage is closed, the next one loaded in the same step, which may last; its picture is drawn | The last picture stays, the panel included; the play stands still, its music goes on |
| 1 to 30 after it | Played | Black comes over it, by 1/30 each step |
| 30 | | All black: the stage is closed, the next one loaded, its music starts |
| 31 to 60 | | The black goes, by 1/30 each step; the next stage stands still |
| 61 | | Its first step |

The link rules: the `transition` of an exit in a level file is not read. The exit taken must name the level of the next stage, else the
stage ends as any other.

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| Budget | 20 ms | Longest step of the play on the desktop, from the start of the load to the last release |
| Pieces a step | 1 | A texture, an index map or a line palette given to the renderer, or one handle released, never both |
| `SeamChecks.SEAM_LEFT` | 14 cells | Least common columns before the seam |
| `SeamChecks.SEAM_RIGHT` | 16 cells | Least common columns from the seam on |
| `SlideSteps.STEPS` | 100 steps, 2 seconds | The slide of the colours from the theme left to the next one |
| `StageFade.STEPS` | 30 steps, 0.6 second | Each half of a link `fade`: a fade of the loading picture (`LoadingFade.FADE_STEPS`) |
| `StageFade.LAYER` | 51 | The black is over the panel (50), under the touch controls (60) |
| `PassageWall.HALF` | 4 pixels | From the middle of the hero to the left of his body, kept in front of the wall |

The common columns come from the widest view, 426 pixels: at the seam it starts at most 211 pixels before the middle of the hero and ends
at most 247 after it, and 6 guard columns are drawn on each side (`PlayDrawing.GUARD`).

### The two stages

`worlds/custom/levels/meet-1/` and `meet-2/`, after `dusk` in the story set "Custom". Written by `editor.MeetStages`, never by hand: one
ground of 180 x 24 cells painted by the brush as the dusk stage ([editor.md](../editor.md), "The dusk stage"), then cut in two. Seed 47,
the best of 1 to 60: 168 of the 4,320 cells have no solution and keep a tile of their class.

| | `meet-1` | `meet-2` |
|---|---|---|
| Columns of the ground | 0 to 115 | 80 to 179, its own 0 to 99 |
| Theme | 1-1 | `dusk` |
| Start | 3.5 | 17, on the seam |
| Slope up, hole, slope down | 20, 34 to 36, 52 | 46, 60 to 62, 78 |
| Checkpoint, as high as the level | 41 | 67 |
| Objects | Three crystals at 13, 15 and 35, a small potion at 60 | Three crystals at 43, 50 and 61, an extra life at 85 |
| Exit | 97, the seam, from the height of the start to the top of the level | 94, to its own start as `dusk` |

Both: tileset of 1-1, music `1-x` song 0, difficulty `normal` only. The 36 common columns are 80 to 115 of `meet-1` and 0 to 35 of `meet-2`,
17 before the seam and 19 from it on, without any object. The offset of 80 cells is chosen: 1,280 pixels are whole periods of the
mountains (a quarter of the camera, 160 pixels) and of the marsh (a half, 128 pixels), so the background does not jump at the seam.

`editor.SeamChecks` compares the edges of two stages joined by such a link, in each version of their levels: the place of the next
level from the exit and the entry it names, on whole cells; the width of the common columns; the tileset and the height; then every
common cell, its tile, its orientation and its marks. It names the first that differs, column by column from the left, each from the bottom.
`StageChecks` prints it for a story file:

```sh
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.MeetStages game/src/main/resources
java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.StageChecks game/src/main/resources stories/custom/story.json
```

## Placement

![The step of the change, 50 steps after it and 100 steps after it](../pictures/passage/seam.png)

The widest view, `meet-2` in the step of the change, 50 steps and 100 steps after it. In the step of the change every pixel of the
scenery has the colours of `meet-1`. The tiles, the mountains and the marsh stay where they are, the clouds go on, the wave of the
water goes on one step further.

### Slide of the colours

What slides, and what does not, is in [themes.md](themes.md), "Slide between two themes". At a seam, besides:

- The lists by line follow the place of the first map: the lines of its lists are moved by the offset of the seam, so that the
  colours of the first step are those of the step before.
- The pictures of the theme left are kept with the renderer only when they differ from those of the next one, or when its ambience
  goes away in the slide, until the last step of the slide; then they are released, one handle a step. `meet-1` and `meet-2` have the
  same pictures, but `meet-1` has the leaves of 1-1: they go away with its colours.
- The ambience of the next theme, if it is not the one of the theme left, is given to the renderer in the first steps after the
  change, one piece a step.

## Each step

### Preload

`PassageRun.step`, after each step of the play, the steps of a prompt and of a restart included. While the stage left before still holds
something, its next handle is released and the load does not go on.

1. The load starts when the farthest checkpoint is the last of the level, or at once without checkpoint. A save at that checkpoint
   starts it with the play.
2. A worker of the platform (`PassageWorkers`) reads the stage file, the theme, the level and its differences, the placement, the type
   files and the sheets of the actors, the theme of the tileset, and the module of the music when there is sound. It decodes the
   pictures of the theme and of the tileset and computes what the renderer is given (`view.StageTextures`). The files the steps open
   again are kept in memory (`core.MemoryFiles`).
3. The level: `LevelPreload` of the engine, one tileset or one map a step.
4. The pictures of the sheets of the actors, one after the other: decoded by a worker (`ImageCache.loadAsync`), given in the step that
   receives it.
5. The sheets: for each, its definition, its picture in the colours of the stage when they differ, its index map; one a step.
6. The picture of the stage: sky, tiles, layers, ground, light, waves and their palettes, one a step. The colours of the hero in the
   water are the last piece.

No step reads a file. From `meet-1` to `meet-2` it takes about 48 steps; the hero needs about 420 from the checkpoint to the seam.

### Change

In the step in which the hero meets the exit, after the world has stepped and before it is drawn (`PlayStage.pass`, then `PassageRules.change`):

1. The stock is taken, the link followed and the save written: the next stage, without checkpoint.
2. The files, the theme, the level and the maps of the stage are replaced; the collision and the cells follow.
3. Every actor is removed, and what the actors shared is forgotten, but the line of the water. The kinds, the placement and the values
   are those of the next stage. Its actors appear in the next step, as at the start of a stage.
4. The checkpoints and the exits are those of the next level, none reached.
5. The hero and the camera move by the offset, with their places at the start of the step. Kept: speed, pose, hit points, stock, stroke, the
   randomness, the count of the steps, the prompts and the cheat mode.
6. The music goes on when both stages name the same song, else the one of the next stage starts from the module kept in memory.
7. The drawing is the one made before. The clouds keep their counters. Its colours start as those of the stage left and slide
   to its own from the next step on ("Slide of the colours").
8. What the stage left holds is put in the queue: pictures, index maps, maps, then the pictures of the sheets both stages do not share.

### Wall

At `Slots.STAGE`, after the rules of the stage and before the cameras. Once the middle of the hero is past the seam by the width of his
view, he cannot go back over it: he is put 4 pixels after it without horizontal speed, and the left limit of the camera is the seam.
Before that he can go back, as far as the left of the map: he never returns to the first stage.

## Events

| Event | What follows |
|---|---|
| The hero meets the exit, the load ended | The change, in the same step |
| The hero meets the exit, the load not ended | The play waits on its last picture, one line in the log; the change comes in the step the load ends, without a step of the world |
| Death before the seam | The restart of the first stage; the load goes on and is kept |
| Death after the seam | The restart at the start of the second stage, on the seam, or at its checkpoint; the wall opens |
| Game over, continue after the seam | The second stage from its start |
| Quit, stage key, game over without continue during the load | The load is cancelled and what it gave is released |
| Restart, continue or stage key during the slide | The slide ends at once: the colours of the stage played |
| Another passage during the slide | The new slide starts from the colours of the theme of the stage left, not from the mix shown; everything of the slide before is released |
| Exit by a link `fade`, then quit during the black | The black is closed with the stage; the save was written at the exit |
| Exit of `meet-2` | The end of the story set, as before |

## Edge cases

- A hero who skips the last checkpoint starts the load at the exit, and waits for it.
- These stages are not passed to nor left without interruption, they load as any other: the ride, the flight, hints, a boss part, a
  theme change of its own (`themeChange`), the way back of a secret stage, a fight of a boss of its own set. So is a play with several players, and a stage alone (speedrun).
- An object that follows the hero to the seam disappears there, with its shots and its stars.
- In the air or in a stroke the hero crosses as he is. A dying hero meets no exit.
- The time spent waiting counts in no rule: the world does not step. The loop drops no time, since no load is told to it.
- A play without workers (the editor) reads the files in one long step; the rest is the same.
- A file refused during the load ends the play with its error, as at any load.

## Display between steps

The slide changes by step, not between two steps: 1/100 of the way is less than the eye sees. While a link `fade` is shown the
picture is drawn at the end of its last step.

The places of the hero and of the camera at the start of the step move with them, so the step of the change is drawn between its two
ends as any other. While the play waits, the last picture is drawn at its end.

## Budget

`scene.PassageMeasure` plays the route at 50 steps a second with two workers, in the widest view, on the software renderer of the
desktop without a window, and prints its measure. A step is the logic, the piece and the drawing. It is a `main` in the test sources of
`game`, not a test, so the build never runs it. Four plays, about 80 seconds, while nothing else is built:

```sh
mvn -B -q -pl game test-compile dependency:build-classpath -Dmdep.outputFile=target/cp.txt -Dmdep.includeScope=test
java -cp game/target/test-classes:game/target/classes:$(cat game/target/cp.txt) com.b3dgs.lionheart.scene.PassageMeasure
```

Measured on 2026-12-22, 4 cores, the tool started three times, four plays each. Load of the machine (one minute) 3.1, 2.4 and 1.4 at the
start of each, 0.8 at the end of the last: another build ended during the first. The time of the processor leaves out the waits for others.

| Steps | Median | Longest, first play of each start | Longest, the nine others | Processor, longest: first play, others |
|---|---|---|---|---|
| Before the load, 5 to 301 | 1.6 to 2.6 ms | 29.8 ms | 10.4 ms | 23.2 ms, 4.7 ms |
| Load, about 48 steps | 1.6 to 2.4 ms | 13.7 ms | 8.0 ms | 12.2 ms, 3.6 ms |
| The change, 1 step | 3.1 to 12.7 ms | 12.7 ms | 5.8 ms | 12.6 ms, 4.5 ms |
| Release, 24 steps | 1.7 to 2.0 ms | 2.6 ms | 3.7 ms | 2.6 ms, 2.6 ms |
| Whole passage | 1.6 to 2.2 ms | 13.7 ms | 10.1 ms | 12.6 ms, 6.4 ms |

The budget is held in the twelve plays: 13.7 ms at most, in a Java machine that has just started. The 29.8 ms are a step of the play before
any load. A first measure, the same day at a load of 7 to 10, had one step of the load at 28.3 ms in eight plays.

With the slide, on 2026-12-25, the tool started once while other builds ran (load 3.5 to 2.0): the change 11.2 ms at most, the release
steps 3.4 ms at most, median 1.9 to 2.3 ms, the whole passage 11.2 ms at most. The budget is held. A step before any load took 33.0 ms
in the Java machine that had just started.

Another song at the seam, which these two stages do not have: opened from the module kept in memory in 0.8 to 1.2 ms, 9.6 ms the first time.

## Tests

| Test | What it asserts |
|---|---|
| `scene.PassageTest#testRoute` | The route of `playtests/stage-meet-1.json` across the seam: start of the load, no file read and one piece at most in each step, the place, the speed and the pose of the hero, the save, everything released |
| `scene.PassageTest#testWait` | A load slower than the hero: the last picture, the log, then the same place, speed, pose, stock and time on both sides, and the same picture above the water when both stages have the same theme |
| `scene.PassageTest#testTiles` | The tiles of the step before and of the step of the change, the same pixels in the views of 426 and 320 |
| `scene.PassageTest#testNextStage`, `#testDeath`, `#testWall`, `#testClosed` | The second stage as at its start; the restart after the seam, then its exit; the wall; a play left during the load |
| `scene.ThemeSlideTest` | The pictures at the change, 50 and 100 steps after it, in the views of 426 and 320: those of the first theme, the mean, those of the second theme; a restart and a play left in the middle; what is held and released with another light |
| `scene.LinkPassageTest` | A link that names none, `cut` and `fade`: the load, the black, the first step of the next stage; a play left during the black |
| `stage.StoryFileTest` | A named `fade` and an absent passage told apart; no `cut` nor `fade` in the original story |
| `scene.PassageMusicTest` | The music that goes on, changes or stops |
| `stage.SeamLinksTest` | The links: one in the custom story, none in the original one |
| `editor.MeetStagesTest`, `editor.SeamChecksTest` | The files of the two stages; a cell that differs, too few columns, no exit |

## To be defined

| Subject | Choice taken |
|---|---|
| What tells a boss part from a stage that meets | The link `boss-victory` of the stage the link leads to. No new member in the story file |
| Wall after a restart | Open again, until the hero is past the seam by the width of a view once more. A play loaded from the save has none |
| Stock at the seam | Kept as it is, hit points included. At the end of any other stage they are full again |
| Difference of the water, of the width of the playfields | No check: two themes with another water line would jump at the seam, since the water is that of the stage played |
| Length of a link `fade` | 30 steps each way, those of the loading picture; the play stands still in both |
| Emulator and devices | Not measured |
