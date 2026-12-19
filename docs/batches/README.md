# Batches

One line to paste starts a session. The session reads this page, then only its own file. Format and rules are those of LionEngine
(`docs/agent-workflow.md`, `docs/templates/` of `b3dgs/lionengine`).

## What to start, and when

Same order number: can run at the same time, in different sessions. A session starts when the pull requests of its last column are merged.

| Order | Session | Repository | Orchestrator | Paste | After |
|---|---|---|---|---|---|
| 1 | S, sample project ready | sample-project | Opus, high | `Run batch S of <B>sample-project.md. Mode: parallel (max 2).` | |
| 1 | E0, engine pages to validate | lionengine | Opus, xhigh | `Run batch E0 of <B>engine.md.` | |
| 2 | R0, clean start | lionheart-remake | Sonnet, medium | `Run batch R0 of docs/batches/repository.md.` | S |
| 2 | E1, E5 | lionengine | Opus, high | `Run batches E1 and E5 of <B>engine.md. Mode: parallel (max 2).` | E0 validated |
| 3 | G01, structure and contracts | lionheart-remake | Opus, xhigh | `Run batch G01 of docs/batches/game-1-foundation.md.` | R0 |
| 3 | E2, E3, E8a | lionengine | Opus, high | `Run batches E2, E3 and E8a of <B>engine.md. Mode: parallel (max 2).` | E1 |
| 4 | G02 to G05, foundation | lionheart-remake | Opus, high | `Run batches G02, G03, G04 and G05 of docs/batches/game-1-foundation.md. Mode: parallel (max 3).` | G01 |
| 4 | E4, E6, E9 | lionengine | Opus, high | `Run batches E4, E6 and E9 of <B>engine.md. Mode: parallel (max 3).` | E3, E8a |
| 5 | G06, G08, G09, hero 1 | lionheart-remake | Opus, high | `Run batches G06, G08 and G09 of docs/batches/game-2-hero.md. Mode: parallel (max 3).` | G05, E2, E3, E5 |
| 5 | E7, E8b, editor | lionengine | Opus, high | `Run batches E7 and E8b of <B>engine.md. Mode: sequential.` | E4, E6 |
| 6 | E10, climb down (lionengine#1382) | lionengine | Opus, high | `Run batch E10 of <B>engine.md. Decisions: accept all A.` | E2 |
| 6 | G07, G10, G11, hero 2. **You play** | lionheart-remake | Opus, high | `Run batches G07, G10 and G11 of docs/batches/game-2-hero.md. Mode: parallel (max 2).` | G09 |
| 7 | G12, G13, stage 1_1. **You play** | lionheart-remake | Opus, high | `Run batches G12 and G13 of docs/batches/game-3-swamp.md. Mode: parallel (max 2).` | G11 |
| 8 | G14, brush. **You judge** | lionheart-remake | Opus, high | `Run batch G14 of docs/batches/game-3-swamp.md.` | G13, E7, E8b |
| 8 | G15, G16, G17, worlds 1. **You play** | lionheart-remake | Opus, high | `Run batches G15, G16 and G17 of docs/batches/game-4-worlds.md. Mode: parallel (max 3).` | G13 |
| 9 | G15c, playtests left of worlds 1 to 3. **You record**: one run of each stage in the original | lionheart-remake | Opus, high | `Run batch G15c of docs/batches/game-4-worlds.md.` with the recordings attached | G17 |
| 9 | G18, G19, worlds 2. **You play** | lionheart-remake | Opus, high | `Run batches G18 and G19 of docs/batches/game-4-worlds.md. Mode: parallel (max 2).` | G17 |
| 9 | E11, object frames in the editor (lionengine#1397) | lionengine | Opus, high | `Run batch E11 of <B>engine.md. Decisions: accept all A.` | E7 |
| 10 | G20, worlds 3. **You play** | lionheart-remake | Opus, high | `Run batch G20 of docs/batches/game-4-worlds.md.` | G19 |
| 10 | G14b, object frames in the editor, engine pin moved | lionheart-remake | Opus, high | `Run batch G14b of docs/batches/game-3-swamp.md.` | E11 merged |
| 11 | G21, G22, G23, menu, intro, extro | lionheart-remake | Opus, high | `Run batches G21, G22 and G23 of docs/batches/game-5-screens.md. Mode: parallel (max 2).` | G20 |
| 12 | G24, integrated review. **You play the whole game** | lionheart-remake | Fable, high | `Run batch G24 of docs/batches/game-5-screens.md.` | G23 |
| 13 | G25 to G30, after the story: one session per batch, order of your choice | lionheart-remake | Opus, high. Sonnet, medium for G26, G27, G28 | `Run batch <n> of docs/batches/game-6-more.md.` | G24. For G30: G14, E9 too |

`<B>` is `https://raw.githubusercontent.com/b3dgs/lionheart-remake/main/docs/batches/`.
G14 can wait for the engine: the worlds do not need it, and it can run next to them.
G29 takes one session per mode, each played before the next: `Run mode <speedrun, battle, versus, co-op or network> of batch G29 of docs/batches/game-6-more.md.`
To spend fewer tokens per day, replace the mode by `sequential`, or name fewer batches.

## Which model does what

The orchestrator starts each batch as a subagent with the model and effort of its block. It writes no code itself, except to join the batches.

| Model, effort | For |
|---|---|
| Haiku, low | Checks, stale mentions, reading CI logs (`docs-checker`) |
| Sonnet, low | Questions on the original (`spec-reader`) |
| Sonnet, medium | Work on a decided contract, converters, tests (`batch-sonnet`, `test-writer`) |
| Opus, high | New contract, gameplay, engine API (`batch-opus`) |
| Opus, xhigh | Two decisions that bind everything: E0, G01 |
| Fable, high | Integrated review of G24 |

A batch that proves harder than its model stops and goes one model up. It is never forced.

## Shared header: give it to every subagent

```text
You work unattended on the branch given by the lead. Earlier batches may already be on it: build on them.
AGENTS.md is binding (read it only if it is not in your context), and docs/game.md "Rules of the code". For the engine, use the lionengine skill only.
Read only what your block lists. Find a section of the specs with grep in docs/reference/INDEX.tsv, then read its lines only. For a single fact
ask the spec-reader subagent. Never read a whole spec, a whole table of original/ or a build log: write long output to a file and read its end.
Change only your declared files. A need outside of them goes to the lead, with the exact change wanted.
Unit tests for each rule, headless, with the numbers of the specs. Never skip or disable a test.
A capability the engine lacks: stop this part, report game need, code you would like to write, engine revision. No workaround.
A choice nobody made: take the simplest, write it in docs/game.md under "Open points" as TO BE DEFINED, continue.
Text of the player: strings files, six languages. Everything else in English.
Before the end: mvn -B verify on your modules must pass. One signed Conventional Commit. Never push.
Report in 30 lines at most: done, partial or gap for each item, commands run with their result, files changed, commit.
```

## What the orchestrator does

1. Reads this page, its file, `docs/game.md` and `docs/architecture.md`. Not the specs.
2. In parallel mode, runs `python3 -I scripts/dispatch-check.py` on the blocks. One worktree per subagent.
3. Merges one batch at a time, in the order of the file. Builds after each. Sends a gap to the next batch that can close it.
4. At the end: full build, checks of the scripts, one pull request. Its text holds a report per batch, the gaps, and the tokens per batch.
5. When the table says "You play": the pull request says where the packages are, what to try in 10 lines at most, and what is known to be missing.
   The owner's remarks are done in the same session, then it is merged.
6. Updates the state below in the pull request. It is the memory between sessions: short facts, no story.
7. Keeps the game in line with the specs (owner, 2026-12-19). `docs/reference` is generated from a private repository and never
   edited here. When a spec was missing, unclear or wrong, or a fix departs from the original: what the original does and what was
   decided go in `docs/game.md`, a departure decided by the owner in `docs/requirements.md`, and the pull request lists, under
   "For the reference repository", the exact question or correction for the owner to send there. A fix that only follows a spec
   gap is named so, not called a bug.

## State

| Batch | State | Facts the next batches need |
|---|---|---|
| G01 | Done | Packages, owners, step order, data files: `docs/architecture.md`, reasons in `docs/decisions/`. Its actor table wins over the type ranges of the batch files (38 to 40 and 54: G08; 51 to 53: G15; 77 to 81, 87, 88: G20). Units only through `core.Scale` (1 tile = 1 m = 16 px). Data files `lionheart.<name>` version 1, examples in `game/src/test/resources/data/`, the editor validates them. Each converter is one class of its own `convert.<kind>` package and lists its files in `gallery/<kind>.json`; `java -jar convert/target/lionheart-remake-convert.jar all --check` must pass; a hand change is a `<name>-override.<ext>` file. Saves: one per story and difficulty in the user data folder, G13 calls `Saves.write()` at each stage end. Development build: desktop `--development`, starts on the gallery |
| G02 | Done, objects partial | Worlds `worlds/world-1` to `world-8`, stages `1-1` ... `8-1` (`levels/<stage>/`): `level.json` (engine level, entry `start`, 4-1 also `amulet`, checkpoints, exits), tilesets with slopes, `sides` and `marks`. Marks are the flag bits: 0 rope, 1 climbing, 2 damaging, 3 deadly, 4 destructible (G06 names them). No border in the level: the game walls its sides. Hard: `hard.json` (`lionheart.differences`, JSON Patch) or `hard/level.json` for 1-1, 2-1, 2-2, 3-1, 3-2. Objects in `placement.json` (`lionheart.placement`, no reader, not validated) until G08 moves them into the level. Camera limits = map size. `docs/levels.md` |
| G03 | Done, swimming pictures to the owner | Themes `worlds/world-N/theme/<stage>.json` (sky `first`/`second`/`mean`, `gradation`, `tints.palette`, `layers`, `ground`), `loading.png`, `<stage>-<layer>.png`; `ThemeScreensTest` compares them with `original/screens/`. Actor sheets `worlds/world-N/sprites/<class>.png\|json` (263), actor type files `<actor>-type.json` beside them; frame offsets, hit boxes and sizes are not in the sheets (from `objects.tsv`, `animations.tsv`). Hero `hero/` (`hero.json`, `hero-trail.png`, `frames.json`, `strokes.json`); panel and fonts `panel/`, `panel/fonts/font-{panel,loading,large}.fnt`. Sounds `sounds/<module>/sample-NN.wav`, `sounds/sounds.json`; music `music/<name>.sa`, `replay.bin`, `music.json`, played by `SonicArrangerDecoder(replay)`. No reader yet for `lionheart.sounds`, `music`, `hero-frames`, `hero-strokes` |
| G04 | Done | 63 keys in six languages; `StringsTest` checks the glyphs of the font of each key and its width (estimates: 72 px `hud.*`, 250 menus, 320 stories). Texts written by the agent are listed in `docs/game.md` for the owner |
| G05 | Done, gallery audio to G10 | Short build: `check-assets.py --require-editor` and `convert all --check` after Maven. Packages by `scripts/package-desktop.py` (name, icon, version of the pom), icons by `scripts/make-icons.py`, `scripts/check-apk.py` on the jar, APK and bundle. The gallery plays nothing yet: G10 gives a `gallery.Jukebox` (`AudioJukebox`) through `scene.Game.start` and `Startup.run`, and adds javasound, `audio-codec-sc68` and the sc68 natives to both launchers |
| G06 | Done, gaps to G07, G11, G13 | `hero.Heroes.load(simulation, resources)`, then `create(player, x, feet, assisted)` per player, which calls `Simulation.setHero`; systems at `Slots.HERO` and `HERO_CONTACTS` 4100. Tables in `hero/moves.json` (`lionheart.hero-moves`). The view draws `Hero.getPicture()`: the frame durations of `hero.json` are not used. P6 delay `HeroSystem.PICTURE_DELAY` 0 (2 for the original). Test world `worlds/test`, 2 stages; the tests add the platforms and give the tile queries to the collision (`TestStage`), the scene of G11 does the same and calls `Heroes.setWaterLine`. Ropes and ledges by the hero itself, not the engine `HangSystem` (no climb down): engine change request b3dgs/lionengine#1382, then the hero uses `HangSystem`. G07 uses `Hero.getHazard`, `setPushed`, `setSpeed`, and adds the transitions climb to fall or push. Not done: stand on an object from a hang, ride (world 5), flight (world 6), dying, victory |
| G08 | Done | `actor.Actors` per play: created within 16 px of any view (`Simulation.getCamera`), removed at 64, 176 or 640 px, 100 objects and more. Every registry gives factories (`ActorCatalog.getFactory`). Type files `worlds/*/sprites/<actor>-type.json` (95), provenance in `provenance-override.json`. `actor.PlacementFile` reads `placement.json` (registered in the editor); the objects stay there, their move into the level layer (`LevelObjects`) is G13 with the lead. `EventKind.CHECKPOINT` and `EATEN` have no posting method yet: G13 and G07 add them with the lead, until then `Actors.getCheckpoint()`, `Checkpoint.getReached`, `Eater.getEaten`. The scene of G13 gives `actor.Cells` on the level map, the collision queries, and an `actors` member of the stage files (enemy index to type file) with the `objects` roles (`ActorSet.load`). One box per type file: the boxes and offsets per frame are not used |
| G09 | Done, Android frame time to G11 | `view.StagePicture` draws a stage by its copper list, with the hook `PictureHook` (`LAYER_OBJECTS`, `LAYER_HERO`) for the hero, actors and shots; `view.StageCamera` per player. Each step the scene calls `StageCamera.step`, then `place`, and `StagePicture.step`; the view calls `StagePicture.render` (G11). The 12 stages of `original/screens` are within 0.03 % in the original view (`StageScreensTest`, pictures with `-Dlionheart.pictures`); a frame takes 0.4 to 1.1 ms on the desktop JVM. Lead, before G13: the theme converter writes `colors` and `written` of the layers and ground, `sky.interlace`, `sky.divisor`, `water`, `light` (the tests read the PNG palettes until then). G13: `heroLine` in the stage rules (17 in worlds 2 and 6 and the boss of 4-1, else 51). G21: options flicker, continued ground, output filter (`view.Filters`); G11: `Filters.request` in the launchers. Not done: the wobble under the water, the ride mounts, the camera rules of world 6 and of the bosses. The earthquake moves the view only: the owner decides on the trace in the logic |
| G07 | Done, ride and flight strokes to G19 | `fight.Fights.load(simulation, resources, heroes, actors)` after `Heroes` and `Actors`, then `setStrength(difficulty)`; its systems run in the world. After each step, per player: `isRestartWanted(p)`, place the hero, `restart(p)`. Strokes in `hero/strokes.json` (`fight.StrokesFile`, registered in the editor). Stock of a player: `core.Stock` by `Simulation.getStock(p)`, changed by the pickups in their step and by the fight; lives below 0 = game over (G13). `Events.eaten` posted by `Eater`. View: `Fighter.isTrailShown`, `getTrailPicture`, `getTrailTemplate`; blinking `getPushed() % 4`, `Hero.getSink()` while eaten. Dummy of the test world `worlds/test/sprites/dummy-type.json`, `levels/moves/dummy-placement.json`. Not done: strokes 10, 11 (ride, flight), lava, the fireball B9, the happy pose |
| G10 | Done | `sound.AudioSetup` (created by `Startup` at every start), `Sounds`: events listener, `step()` after each step, `play(Tracks.stage(world, stage, boss))` at a load (not at a death without reload), `Tracks.boss4`, `bossDefeat`, `amulet`, `stop`, `close`. Readers `SoundBank`, `MusicTable` with schemas (G11). `panel.Panel(stock, strings)`: listener, `step`, `refresh` at a start and after a death, `setPrompt`; `PanelView.render(frame, panel, PanelLayout.of(mode, width), left, top)`. `LoadingPicture` and `LoadingFade` (`step()` or `stepPressed()`, `isDone`) for G13. Launchers: javasound, Android audio, sc68 natives |
| G11 | Done, safe area, saved bindings, engine debug drawing open; owner remarks done by L7, L9 | `scene.StagePlay` plays `worlds/test` (one or two players), the start of both launchers; development starts on the gallery, Esc leads to it. Data of the test stage in `scene.PlaySetup.TEST` until G13 puts music, actors and placement in the stage files. Touch pad, jump, stroke (`input`), sizes as options, not saved. `debug.DebugView` (hero state, hit points). Playtest `playtests/test-level.json` (editor hook and `StagePlayTest`). Android frame time under software emulation: median 67 ms (no real device measured). Screen check: the play scene, at most 90 % black. G13: the bottom of the map (a fall through the hole of column 42 never ends) |
| G12 | Done, type 25 marks 5 to 7 to G19 | Types 17 to 26 in `actor.ground`, `flyer`, `shooter`, `part`, type files of every world (`<sheet>-type.json`). Stage values set by `scene.StageActors.setStageValues` at each load: `ShotField` (forceX, boss), `WaterLine`, `LevelHeight`, `TimedShooter.revive` (also at a restart). Shared (L5): `Actor.DAMAGING_ONLY` (shots: no throw), `Actors.findHero`, `burst`, objects readable in their creation step; `Actor` clip line drawn by the view (L7). The gallery draws the box of each type |
| G13 | Done, hard playtest and continue menus open | `stage.StoryRun` (tries, continues, checkpoints P3, exit B1, game over), `StageProgress`; `scene.PlayScene`/`StagePlay` play `stories/lionheart/story.json` (1-1 to 7-2) from the launchers, development on the gallery. Difficulties `difficulties/{beginner,normal,hard,lionhard}.json` (beginner values TO BE DEFINED). Every stage file gets its `actors` and `objects` roles from the converter (L11). Save at each stage end and checkpoint (`StorySaves`). Playtest `playtests/stage-1-1.json` at 320 x 240 (`StagePlaytestTest`); results depend on the view size (docs/game.md). Tool to find a playtest: docs/levels.md (L10). Themes now hold `colors`, `written`, sky flags, `water`, `light` (L1, L3, L4, L9); boss sets keep the display of their stage (owner). Panel and loading picture as the original (L1, L2, L6). Camera: `climbOffset`, `yWindow` (L9), pixel edges (L7). The level exits follow `story.json` (L11). Owner play of 1-1 done in two rounds (docs/game.md "Owner play of 1-1", H1 to H7: sounds rendered and at their rate, `--original` 320 x 240 with the play 280 x 208, playtests expect effects, poses and contacts, second route `stage-1-1-pickups.json`); `--original` desktop argument, frames paced at 50 per second by the engine cap (b3dgs/lionengine#1391) |
| G14 | Done, extension partial; the owner judges the brush | Editor: names of the cell marks, start levels, checks of a stage file (levels readable, exits), `StageChecks` (levels without start, tile pairs never seen), playtest of any stage file. Brush measure in `docs/editor.md` (0 % without solution when the map is learnt, 17.5 to 27.3 % when it is left out; ground and sky share a class), pictures in `docs/pictures/brush/`. Stage `worlds/custom/levels/dusk/` (80 x 24, dusk theme from the generator), playtest `stage-dusk.json`. Not done, engine first: drawing of the actor types, objects from a list, play from the cursor, assistant of the brush (engine change requests b3dgs/lionengine#1387 to #1390, done in b3dgs/lionengine#1392, pinned since 03771d01, the hooks not registered yet). Owner judged the brush: line tool (F6, F9), gentle slopes kept by edge joins, steep slopes cut (docs/editor.md) |
| L11 | Done | The converter writes whole stage files (`actors`, `objects` roles by `convert.level.Roles`, `rules`); `stage-override.json` of 1-1 removed. Level exits from `stories/lionheart/story.json` (`convert.level.Exits`): `next`, `secret`, entry `amulet` for a return. Roles of 6-e and some of 1-e TO BE DEFINED (docs/game.md) |
| G15 | Done, playtests of 1-2, 1-3 to G15c | Boss 1 (`actor.boss`, `actor.boss.brood`), the seamless switch to a boss part (`scene.BossSwitch`, `stage.BossLinks`), seven type files of world 1. Pictures `docs/pictures/1-2`, `1-3`, `1-e`. Open: hero end pose, scroll limit 9136, `Actors.explode` roles; the boss keeps -1 hit points after a death between its last hit and its death (P1) |
| G16 | Done, playtest of 2-2 to G15c | `actor.climber` (small and big spiders, the big one solid, P1), world 2 type files, playtest `stage-2-1.json`. Pictures `docs/pictures/2-1`, `2-2` |
| G17 | Done, playtests of 3-2, 3-3 to G15c | Types 29 to 37, 41 to 44 (`actor.launcher`, `chain`, `duel`), 16 type files; L12 wires the duel look, the kneel on the swing, the solid post (`ActorBehaviour.isSolid`). Playtest `stage-3-1.json` (P2, `scene.RouteSearch`). Pictures `docs/pictures/3-1` to `3-3` |
| P1, P2 | Done, partial | Playtests `stage-1-e.json` (boss beaten), `stage-2-1.json` (replayed), `stage-3-1.json`; search tools `PlaytestSearch` (waypoints, beam, boss mode) and `RouteSearch` (goals), docs/levels.md. Where the others stopped: G15c |
| L12, L13 | Done | L12: `fight.HeroLooks` gives the duelists the look of the hero, `SwingingPlatform.setKneeling`, a solid actor (`ActorBehaviour.isSolid`, the duel post), chunk `atck`. L13: the order of the checkpoints is the first touch of the playtest (owner), from `checkpoint-order/<stage>.json` of the converter (1-1, 2-1, 3-1), checked by `scene.CheckpointOrderTest`; add a stage with one file, docs/levels.md "Order of the checkpoints" |
| G14b | Done | `editor.ActorFrame` (the default frame of an actor type, `ActorFrameTest`), `editor.PlacementDrawing` draws it under each record through `LevelPen.sprite`; never mirrored (a record has no facing). Pictures before and after: docs/editor.md, "Objects drawn with their frame" |
| Engine | Pinned at `2b631cee` (G14b), with E1 to E11, the level tab requests of G14 (engine #1387 to #1390), the frame rate cap of the loop (engine #1391), the key and resources of the level given to a drawing (engine #1395) and the sprite frame of a level drawing (`LevelPen.sprite`, engine #1397, #1398) | Tile sides, steep slopes, cell marks, ropes and climb down (`HangSystem.descend`, E10), projectiles, level places, themes and fades, learnt tiling, debug drawing, frame comparison, level streaming and, in the editor window, the palette width fix, game drawings over the level view (`EditorRegistry.getLevelHooks().addDrawing`), play from the cursor (`getLevelHooks().setPlayFrom`) and the assistant of the brush (`LevelBrush.suggest`, `isSeen`, `getUnseen`, `accept`) are in the pinned engine, the hooks registered by the editor launcher (docs/editor.md, E4); the frame rate cap of the loop (`LoopConfig.maxFrameRate`) paces `--original` at 50 frames per second: read them in the lionengine skill. The hero does not use `HangSystem` yet (docs/game.md, "Hang of the engine"): a batch to plan |
