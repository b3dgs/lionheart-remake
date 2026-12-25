# Transition without interruption and random levels: what exists, what to decide

Status: page of questions, all answered: owner, 2026-12-22, the default of each question is taken. Everything is
built: "Built so far", at the end.

The tables "What exists" and the lists "What the batch must add" give the state before it was built; the specs of what the game does
are [passage.md](passage.md) and [random-levels.md](random-levels.md).

## Transition
### What exists
| Piece | State | Where |
|---|---|---|
| Passage of a link | `cut`, `fade` (default), `seamless` in the story file. No code uses the first two | `stage.Passage` |
| `seamless` | Three links, to the boss parts 1-e, 5-e and 6-e | `stage.BossLinks` |
| Switch to a boss part | Same play. 1-e keeps the map; 5-e, 6-e replace it in one step, not loaded before | `scene.BossSwitch` |
| End of a stage | Stock kept, link followed, save written (next stage, no checkpoint), then the load | `PlayScene.endStage` |
| Load | Music and sounds stopped, old stage closed, new one built in one step. Its time is not established | `PlayScene.load` |
| Seen, 3-1 4-1 5-1 6-1 7-1 | Loading picture fades in, files read, button awaited, picture fades out | `scene.PlayLoading` |
| Seen, the others | No picture: the load, 3 steps without the game, 10 drawn black. A stage alone: none | `scene.StagePlay` |
| Engine, load | E9, in the pin: files decoded on workers, then one texture or tile map per step | `LevelPreload` |
| Engine, change | One step, the new level at an offset where exit and entry meet, old maps closed one per step | `LevelChange` |

The game used neither `LevelPreload` nor `LevelChange` then (now `scene.PassageLoad` and `scene.PassageStage` do). They do not cover
theme pictures, actor sheets, placement and music.
`LevelChange` keeps the world and builds engine objects; the game makes a new world per stage, its actors from a placement.
New stages today: `dusk` (80 x 24 cells) and `training` (256 x 34), both on the tiles of 1-1; `2-3` (264 x 64), tiles of 2-1.
The exit of each names its own level. None was drawn to meet another.
### What the batch must add
1. A preload of a whole stage of the game: level, theme, actor sheets, placement, music, spread over the steps.
2. A change of stage in the same play: hero, stock, speed, pose, camera and random kept; actors, theme, water and rules replaced.
3. Two stages with the same cells at their edges (checked, over the widest view), and a story set or a test that links them.
4. `cut` and `fade` read by the end of a stage, or removed (question 2).
### Questions
1. Which two stages meet? Default: two new short ones, `worlds/custom/levels/meet-1` and `meet-2`, about 100 cells each.
2. Do the links of the original story change now? Default: no. They keep the loading picture or the black steps of the original.
3. What does a fade show? Default: picture to black, load, black to picture, only on a link that names `fade` in a new story set.
4. What does a cut show? Default: the next picture at once, without the 13 steps, after a load that may last.
5. `fade` is the default of a link that names nothing: is "as the original" a fade? Default: yes, the text of T5 is made precise.
6. Which tiles and theme? Default: tiles of 1-1 in both, theme of 1-1 then `dusk`, so the change is seen.
7. Do the colours jump or slide at the seam? Default: slide over 2 seconds if G32 is done (T4), else jump.
8. When does the load start? Default: at the last checkpoint of the first stage, so a stage left early loads nothing.
9. What if the hero is faster than the load? Default: the game waits on the last picture and the log says so. No loading picture.
10. When is the save written? Default: when the hero crosses, as the next stage without checkpoint. A preload saves nothing.
11. Where does a death just after the seam restart? Default: at the entry of the second stage, never in the first.
12. Can the hero walk back? Default: no. The seam becomes a wall once he is past it by the width of a view.
13. The music? Default: it goes on if both stages name the same song, else it changes at the seam.
14. An exit of a level file has a passage too (`LevelExit`, named by none): which one rules? Default: the link, as T5 says.
## Random levels
### What exists
| Piece | State | Where |
|---|---|---|
| Blocks | Engine: cells and marks cut from a map, named sides, a file. Tool `Block` of the editor | `TileBlock`, `TileBlocks` |
| Blocks of the game | No file, no code. The training copied blocks of tiles of 1-1 and 1-2 (python3) | its `provenance.json` |
| Brush | New swamp stage: 21 % of the cells without solution. Drew `dusk` (59 such cells) | `BrushMeasure`, `DuskStage` |
| Line of ground | Floors and gentle slopes of the swamp with proven joins, no steep slope | `LineBrush`, `LineMeasure` |
| Checks | No start, exit to nowhere, pair never seen; a route to each checkpoint and exit | `editor.StageChecks`, `editor.ReachCheck` |
| Reach tool | Real hero, headless: a route from a place at rest to a place, a checkpoint or the exit | `reach.Reach` |
| Route search | Real hero, beam over held keys, 14 options, goals by hand. A test class only | `scene.RouteSearch` |
| Playtest search | Real hero, segments of 12 steps, 12 options, beam 6, aims at checkpoints and exit | `scene.PlaytestSearch` |
| Launcher | A mode with its own stage exists. Sets come from `stories.json` only | `menu.GameMode`, `stage.StoryIndex` |
| Random | One seeded source per play, always the default seed: every play starts the same | `Simulation`, `StagePlay` |

Jumps from flat ground (`HeroJumpTest`; landing and length computed from its reference, full speed, 2 pixels a step):

| Up held, steps | Height, pixels | Highest at step | Lands at step | Length on level ground, cells of 16 pixels |
|---|---|---|---|---|
| 1 | 20.3 | 10 | 20 | 2.5 |
| 12 | 60.8 | 20 | 37 | 4.6 |
| 23 or more | 70.3 (4.4 cells) | 23 | 42 | 5.25 |

Full speed takes 15 steps. From a slope of 60 degrees the height is 29.5. `hero/moves.json` holds the speeds, not these results.
### What the batch must add
1. A blocks file: each block with an entry and an exit side of known ground height, flat and wide enough to stand on.
2. A joiner in `game` (not `editor`): seed and length in, level with start, checkpoints and exit out. Same seed, same level.
3. The shared tool "can this place be reached", moved from the tests to where the editor and the random levels can call it.
4. The check of E4 on it: each stage of the editor tells which checkpoint or exit no route reaches.
### Questions
1. Where are they offered? Default: a new mode "Random", which starts, ends and handles a death as the training does.
2. Built in the game at each start, or a set of levels made before and shipped? Default: in the game, on desktop and Android.
3. From which worlds? Default: the swamp only (1-1, 1-2, 1-3). Castle, ride and flight are left out.
4. Who cuts the blocks? Default: the batch proposes 20 to 30, cut from the maps; the owner looks at a page of pictures.
5. How long is a level? Default: 10 to 14 blocks, about 250 cells as the training; one checkpoint every 4 blocks.
6. Enemies and pickups, or tiles only? Default: tiles and pickups first; an enemy belongs to a block, in a second step.
7. The seed: shown, typed, one per day? Default: shown at the start and the end, a row in the menu to type it; no daily one.
8. The seed of the play itself? Default: unchanged. Only the level follows the new seed, so that routes can be replayed.
9. The difficulty? Default: its strength of strokes; `hard` also allows blocks with longer jumps and hurting cells.
10. One level, or one after the other without end? Default: one. Chained by the seamless passage later, if question 1 above works.
## Budget and proof
- **Budget.** No number for the game was found, none in the engine pack. A step is 1/50 s: 20 ms at most, drawing included.
  Known: a frame is drawn in 0.4 to 1.1 ms on the desktop, 67 ms (median) on the Android emulator. No real device was measured.
  Question: which budget? Default: every step from the preload to the last map closed under 20 ms on the desktop; on the
  emulator, no step longer than the longest of a play without a load.
- **Test of the transition.** Play across the seam, time each step, compare picture, place and speed of the hero on both sides.
- **Proof by search.** Computed before the tool, with a copy of a run at 20 ms: 80 s per level, 22 hours for 1,000 seeds.
  Measured with the tool (4 cores): a new play or a copy 4 to 7 ms; every checkpoint and the exit of `dusk` in 2.1 s, of
  `training` in 12.4 s, of 1-1 in 33.7 s (docs/levels.md, "Can this place be reached"). A whole search per seed stays too long.
- **Proof by blocks (proposed).** The search finds one route per block, from standing at its entry to standing at its exit.
  The route of a level is these routes joined; the real hero replays it for each seed. Moving enemies break it: question 6.
  The routes of the story, about 130,000 steps, replay in under a minute: 0.5 ms a step, so about 1 s for a level of 250 cells.
- **Cheap check.** A graph of floors with the jump table misses ropes, edges and slides: a filter, never the proof.
- **Report.** Time to join and to replay each seed: median, longest, total. A seed that fails is listed; none is allowed.
## Order proposed
1. The answers first: transition 1 and 2, random levels 1, 3 and 6, the budget.
2. The shared reach tool and the check of the editor (E4), tried on `dusk` and `training`.
3. Random levels: blocks, one route each, the joiner, 1,000 seeds, then the menu.
4. The preload of a whole stage, timed alone; then the change in the same play and the two stages that meet.
5. A pull request per half. If the engine lacks a part, an engine change request comes first.

## Built so far

| What | Where |
|---|---|
| The tool "can this place be reached": a search and a replay with the real hero, headless, the same answer for the same input; a route ends at rest on its goal, so that routes are joined. The check of the editor on it, started by hand | `reach.Reach`, `editor.ReachCheck`; docs/levels.md, "Can this place be reached"; docs/editor.md, "The check of the routes" |
| The random levels: 27 blocks cut from the maps of the swamp by a tool, the joiner of a seed, the mode Random and its seed row, the levels of the seeds 0 to 999 ended by the real hero with the routes of their blocks | [random-levels.md](random-levels.md); `random`, `editor.RandomBlocks`; docs/random-levels-seeds.tsv |
| The links that name `cut` or `fade` (questions 3 to 5): the next picture at once; picture to black, load, black to picture. A link that names nothing passes as the original does | [passage.md](passage.md), "Cut and fade"; `scene.StageFade` |
| The slide of the colours over 2 seconds (question 7), at a seam and in a part of a stage | [themes.md](themes.md), "Slide between two themes"; `view.ThemeSlide`, `stage.ThemeChange` |
| The passage without interruption: the next stage read by workers from the last checkpoint, given to the renderer one piece a step, and put in place of the first in one step of the same play; the stages `meet-1` and `meet-2` of the custom story set; the check of the edges of two stages that meet | [passage.md](passage.md); `scene.Passage*`, `editor.MeetStages`, `editor.SeamChecks` |

Limits of the reach tool: it walks, jumps, climbs and strikes but beats no enemy that bars the way (two of the four places of 2-1 get no route),
and it is not made for a boss, the ride or the flight. `PlaytestSearch` and `RouteSearch` stay apart: their routes depend on
their own segments and scores.
