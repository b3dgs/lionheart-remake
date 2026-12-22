# Run: G24, integrated review

Mode: sequential up to C5 (owner, 2026-12-22: "stay sequential"), each batch in its own worktree started from the run branch with
the batch before it merged; parallel from C6 (owner, 2026-12-22: "you can do parallel now"), three blocks at most at once.
Branch: `claude/modest-maxwell-cr37tb`. Source: batch G24 of [game-5-screens.md](game-5-screens.md), done by the lead on main
a439121, then on main with the launcher menu and the dynamic effects of the intro merged. The findings, row by row, are in
[review-g24.md](review-g24.md); each block below fixes the findings it names.

Orchestrator: when every batch passes its checks, merge their commits on the branch, apply the changes they ask of the lead (common
packages, `docs/game.md`, `docs/requirements.md`, `docs/architecture.md`), run `mvn -B verify`, `python3 -I scripts/check-sonar.py`
and fix what it reports, then push it and open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and: you work in your own worktree on your own
branch, given by the lead; commit there, never push. `docs/game.md`, `docs/requirements.md` and `docs/batches/` belong to the lead:
report the exact change you want there. The declared files are the area of the batch; a small change outside of it that a fix needs
is allowed, kept minimal and named in the report. Each fix starts by finding the cause: the spec of the original (grep
`docs/reference/INDEX.tsv`, then read the lines), the data and the code; a fix of data that a converter writes goes to the converter
or to an override file (docs/decisions/0008-converted-files.md). Each fixed rule gets a headless regression test. A place of the
private source of the original (a range of line numbers such as `28312-28316`, `lion.s:1006`, an offset of a program) is never
copied into the code or the documents: cite the spec file and its section. An engine defect: stop that item and report the engine
class, the defect, a reproducer and the fix you propose.

## R1: the hard levels made of differences are played
Model: Opus. Effort: high (a data reader used at each load of a stage, both launchers). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossPoints.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/test/java/com/b3dgs/lionheart/scene/HardLevelsTest.java`, `game/src/test/resources/data/**`, `game/pom.xml`, `android/build.gradle.kts`, `editor/src/main/java/com/b3dgs/lionheart/editor/Editor.java`, `editor/src/main/java/com/b3dgs/lionheart/editor/LevelStage.java`, `editor/src/main/java/com/b3dgs/lionheart/editor/PlacementDrawing.java`, `editor/src/test/java/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`, `docs/levels.md`, `docs/architecture.md`

- Requirement P1 and E5. The difficulties hard and lionhard play `levels: hard`. Five stages have a hard level of their own, played.
  Six stages (1-2, 1-3, 3-3, 4-1, 7-1, 8-1) have a hard level made of differences (`hard.json`, format `lionheart.differences`, a
  JSON Patch on `level.json` and on `placement.json`): the stage files name it, nothing reads it, so hard and lionhard played the
  normal level and objects there (1-2: 352 cells and 30 objects lost).
- A reader of the format in `stage`, applied with the JSON Patch of the engine (`lionengine-edit`); `scene.StageLevel` plays the
  level and the placement of the difficulty, also for the map of a boss part; the editor validates the six files.
- Tests: the reader; each of the six hard levels against its differences; a play of each in `hard`; in `convert`, the differences
  applied to the normal document give back the hard document of the converter.

Owns across systems: the objects of a hard level created by `actor.ActorSpawn`; the boss points (5555, 7777) of a hard level.

Acceptance: `HardLevelsTest` passes; `check-assets.py --require-editor` no longer skips `lionheart.differences`; the 17 playtests
unchanged.

## R2: no hurt and no death after a victory, sparks of the laser, three fixed bugs tested
Model: Opus. Effort: high (the fight, the moves of the hero and the boss switch meet). Depends on: R1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossVictory.java`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World4StagesTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World7BossTest.java`, `game/src/main/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/test/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/main/resources/worlds/world-5/sprites/laser-type.json`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`

- P11 and B2: "From the victory over a boss the hero cannot be hurt or die." `BossSwitch.protect()` only clears `Actor.DAMAGING`
  of the objects. After the victory (and after the amulet, which uses the same protection) the damaging and deadly ground, the lava
  (`fight.FightRules.ground`, `kill`, `isInLava`) and the drowning (`hero.HeroSystem.step`, the test of `DROWN_DEPTH`) still hurt
  and kill: a hero who falls in the lava of 4-1 after boss 4 loses a heart, one who falls in the water dies. Give the heroes one
  protection that the fight and the moves read, set by the victory and the amulet, cleared at the load of the next stage. A hero
  already dying when the boss falls: taken as the simplest, he restarts without a life lost and the victory goes on (report it, the
  lead writes it as TO BE DEFINED). Tests: after the victory of 4-1 a hero placed in the lava and one placed under the water line
  lose nothing; a hero dying at the victory keeps his lives; before the victory the same places hurt and kill as today.
- P9: "Effects of the fast Amiga everywhere: more explosions, debris and sparks". The sparks of the laser are never made:
  `actor.gunner.LaserDust` (type 74) is written and tested, nothing creates it, and `dustEnemy` of
  `worlds/world-5/sprites/laser-type.json` is read by nobody (`actor.gunner.Laser` says they are not made, as on the 68000). Read
  objects-castle-flight.md (grep "dust" in `docs/reference/INDEX.tsv`, then the lines of the laser) and create them as the fast
  Amiga does, with the randomness of the world; a test in `GunnerTest`.
- Three bugs of the original are fixed in the code without a test: B9 (with sword 4, a fire ball of the dragon heals a flashing
  enemy: a stroke during the flash, `actor.scroller.FlashHits`), B12 (after some drops from an edge he slides on a 45 degree slope
  and cannot run: `hero.HeroContacts`, the ledge let go), B13 (a dying hero drifts with the platform: `hero.HeroSystem`). One
  headless test each, with the numbers of hero.md and hero-fight.md.

Owns across systems: hero and ground after a victory; hero and water after a victory; laser and its sparks.

Acceptance: the new tests pass; the playtests of 4-1, 5-e, 6-e and 7-2 still end with their victory, unchanged or searched again
(docs/levels.md) if the sparks take random numbers earlier than before (say which).

## R3: one `ActorUnits` for the 14 `Units`, the shared state of the actors in `actor`
Model: Sonnet. Effort: medium (a move without any change of result, proven by the recorded routes). Depends on: R2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/**`, `game/src/test/java/com/b3dgs/lionheart/actor/**`, `game/src/main/java/com/b3dgs/lionheart/core/**`, `game/src/test/java/com/b3dgs/lionheart/core/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `docs/architecture.md`

- Doubles: 14 package-private classes `Units` (one per `actor.<behaviour>` package, 2,602 lines) hold the same helpers. One public
  `actor.ActorUnits` takes the shared ones (`x`, `y`, `heroX`, `heroY`, `right`, `down`, `getKind`, `sound`, `launch`, `create`,
  `distance`, `aim`, the constants); the form that looks for the nearest hero of an object gets its own names (`lookX`, `lookY`), since
  today `heroX(Actors, long)` takes a hero in nine packages and an object in four. What is specific stays in its package under a
  name that says it (chain, scroller, boss.phased, stream). **No result changes**: `heroY` keeps returning what it returns today
  (R4 changes it, in one place).
- One sine table (`StrictMath`, as `actor.ground.WaterLine` has) in place of the four written with `Math.sin` or `StrictMath`
  (`chain.Units`, `scroller.Units`, `part.PassivePart`, `boss.brood.BroodTrunk`): the result must not depend on the machine.
- Package table of docs/architecture.md: `WaterLine` (`actor.ground`), `ShotField` (`actor.shooter`), `LevelHeight` (`actor.flyer`),
  `HeroLook` (`actor.duel`) are state of the play read by many packages: they move to `actor`. The flag and the parameters of a
  shot that five packages read from `actor.shooter.Shot` move to `actor` too.
- The planned factories (`ActorFactory.planned`, `isAvailable`, `getName`, `getQualifiedName`) go: every behaviour is written.
- `Placed.at` with flags replaces the 16 copies of `new Placed(NO_RECORD, NO_TYPE, ...)`.

Acceptance: `mvn -B -q verify` passes with every playtest unchanged; no file named `Units.java` holds a helper another one has.

## R4: the actors aim at the feet of the hero
Model: Opus. Effort: high (the aim of 17 actors changes, the recorded routes may change). Depends on: R3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/**`, `game/src/test/java/com/b3dgs/lionheart/actor/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/resources/playtests/**`, `docs/levels.md`

- `heroY` of the specs is the line of the feet of the hero (hero.md, "State": "On the ground, `heroY` is the first line of the
  ground"). The position of the hero of the remake is the middle of his box, 24 pixels above his feet (`hero.Heroes.create`), and
  `heroY` of ten `Units` returned that middle while their Javadoc said "the line of his feet": every aim and test made from it was
  24 pixels too high (wall cannon, shots, timed and jumping shooters, charger, grenades, mine, fire spitter, tongue riser, dropping
  climber, area guard, straight flyer, magic caster, also `boss.weakpoint.WeakPoint` and `NeckHead`). `boss.phased` and
  `boss.brood` already took the feet, after the same fault was found on the flutterer (G15c).
- `ActorUnits.heroY` and `lookY` return the feet. The test fixture of the actors gives the hero his size, so the tests tell the
  feet from the middle. Each caller is read against its spec once (the constant it adds is the one of the spec).
- The routes that the aim changes are searched again (docs/levels.md, "Finding a playtest").

Acceptance: a test per caller family with a hero of 48 pixels; every playtest ends its stage.

## R5: the rules of one world leave the code
Model: Opus. Effort: high (converters, stage and theme readers, the boss switch and the drawing meet). Depends on: R4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/main/java/com/b3dgs/lionheart/sound/Tracks.java`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/view/ActorSprites.java`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossPoints.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossVictory.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayCheats.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayMusic.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlaySetup.java`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/actor/device/Checkpoint.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/**`, `game/src/main/resources/worlds/**`, `game/src/main/resources/stories/**`, `game/src/main/resources/gallery/**`, `game/src/test/resources/data/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/**`, `docs/levels.md`, `docs/architecture.md`

- Rule 2 of docs/game.md and requirement G1, W1: "No name of a world, a stage or an enemy of one world in the code. A stage names
  its theme, its objects and its rules in data." Eight places still decide by the number of the world:
  the register of the hit flash, read from the path of the tileset (`view.ActorSprites`); no blink of a hurt hero in world 6
  (`scene.PlayDrawing`, `NO_BLINK_WORLD`); the jingle of a boss defeat, the music of boss 4 and the song of the amulet
  (`sound.Tracks`, `scene.BossSwitch`); the 14 stages of the cheat keys (`scene.PlayCheats`); the music guessed from the name of
  the theme file (`scene.PlaySetup`, `Tracks.stage`); the names of the volcano for a boss fight in place (`Checkpoint.VOLCANO`,
  `hasVolcanoPoint`, `startVolcano`).
- Each becomes a member of the theme, of the rules of the stage or of the story, written by its converter (a converted file is
  never edited by hand), with the default of today for a stage that does not name it; a custom world gets every rule by its data.

Owns across systems: music of a boss fight and of its defeat; flash and blink of the drawing by stage.

Acceptance: `grep -rn "world ==\|WORLD_\|NO_BLINK_WORLD\|getFlashRegister" game/src/main/java` finds no rule by world number;
`convert all --check` reports 0 differences; the playtests unchanged; the frames compared by the tests unchanged.

Between R5 and R6 the lead merged the launcher menu and the dynamic effects of the intro (`claude/busy-ride-mbz21o`, pull request
#414, which contains #413), on the advice of its session: R6 to R9 are written on top of them, and this run merges after them.

## R6: a continue keeps the stage
Model: Opus. Effort: high (two scenes, the switch of the frame size, the saves). Depends on: R5.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/FrameSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/menu/MenuScene.java`, `game/src/test/java/com/b3dgs/lionheart/scene/MenuContinueTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/StoryPlayTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/ContinueKeepsStageTest.java`

- Requirement S7: "A continue restarts the stage at once, without loading picture and without load: the stage keeps its state
  (killed enemies, pickups, used checkpoints, water line, hit points of the boss), crystals 0, lives 2, the music from its start."
  With the menus (the game as shipped) a YES creates a new play scene that loads the stage again; only the path without menus
  keeps it (`StagePlay.continueGame`). The play scene stays alive while the menu asks, and a YES goes back to it.

Owns across systems: the stage across the question of the continue; the music of the stage after a continue.

Acceptance: a test kills an enemy, takes a pickup and passes a checkpoint, loses the last life, answers YES in the menu scene and
finds the enemy dead, the pickup gone, the checkpoint used, crystals 0, lives 2, one load counted.

## R7: the whole story, from the menu to both endings, in the four difficulties
Model: Opus. Effort: high (every scene of the flow in one test). Depends on: R6.
Files you may edit: `game/src/test/java/com/b3dgs/lionheart/scene/WholeStory*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/StoryWalk.java`, `docs/levels.md`

- No test goes from the menu to the extro: each stage has its playtest, alone, in normal. One test walks the story in beginner,
  normal, hard and lionhard through the real scenes: Start game, the loading pictures, each stage left by its exit or by the
  defeat of its boss, the order of the stages, the secret stage and the return with the amulet, both endings, the save after each
  stage and the resume from it.
- A second test chains the recorded routes of the normal levels through the story.

Acceptance: the tests pass; the order of the stages played is the one of game-loop.md, "Order of the stages".

## R8: small rules found by the review, tests of the options and of the taller views
Model: Opus. Effort: high (seven small items across the stage progress, the menus, the cheat mode, a boss and the views). Depends on: R7.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/stage/StageProgress.java`, `game/src/test/java/com/b3dgs/lionheart/**`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayServices.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayCheats.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Game.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Launch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LauncherStart.java`, `game/src/main/java/com/b3dgs/lionheart/menu/MenuModel.java`, `game/src/main/java/com/b3dgs/lionheart/menu/LauncherModel.java`, `game/src/main/java/com/b3dgs/lionheart/input/Actions.java`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/main/resources/strings/**`, `desktop/src/**`, `android/src/main/java/**`, `scripts/check-android.py`, `scripts/test_check_android.py`

- Checkpoints of a flight stage (found by R7): the progress counts a checkpoint by the column of the hero at any height, as the
  object does (objects-common.md, "Type 12: revive point").
- V4: the option "original flicker" is "only offered at 50 Hz or a multiple of it"; the condition read the frame rate cap of the
  launch, never the rate of the display.
- The back key of Android bound to the back action; the key I of the alternating sky (P13).
- The hit points of boss 1 kept at 0 when the hero dies between its last hit and its death.
- Tests: an option followed to its effect (`PlayServices.pictureOptions`, `Game.display`, `Game.frame`); "What 240 lines ask for"
  (the sky above the clouds, the map of world 2 on the lines 192 to 239); the wide view of 5-1, 7-2 and the boss parts.
- G6: the emulator check taps a row of the first scene.

Acceptance: for each item the test that fails without the change is named; every playtest unchanged.

## R9: what the code no longer needs
Model: Sonnet. Effort: medium (removals and comments, no change of result). Depends on: R8.
Files you may edit: `game/src/main/java/**`, `game/src/test/java/**`, `convert/src/main/java/**`, `convert/src/test/java/**`, `editor/src/main/java/**`, `editor/src/test/java/**`, `desktop/src/**`

- The members nobody references, the comments that describe the plan of the first batches, the places of the private source of
  the original copied into Javadoc (ranges of line numbers), the generator of the original written twice, the conversion of a
  colour of 12 bits written five times, three readers of a table and seven writers of a provenance in the converters, the camera
  of the gallery eased per picture.

Acceptance: `mvn -B -q verify` passes with every playtest and every compared frame unchanged.

## Final pass

- [x] Every batch reported; each gap is routed to a batch of [game-6-more.md](game-6-more.md) (G31 to G36) or to the owner
      ([review-g24.md](review-g24.md), "What is done with each gap", "For the owner").
- [x] `mvn -B verify`, `python3 -I scripts/check-docs.py`, `check-assets.py --require-editor`, `convert all --check`, the Android
      build with lint, the display check and the emulator check.
- [x] `python3 -I scripts/check-sonar.py` before the first push.
- [x] One pull request against `main`, with a report per batch. It contains #413 and #414 and merges after them; no session
      merges: the owner does.

## After the review: the next batches of game-6-more.md

Same session and branch, sequential (owner, 2026-12-22). G25 waited for the answers of the owner to the questions of
[remake/underworld.md](../remake/underworld.md), G29 for those of [remake/modes.md](../remake/modes.md): the owner took every
default on 2026-12-22 (blocks C7 to C9). Each block below is merged on the branch only when its checks pass.

## C1: third spider cave (G26, first half)
Model: Opus. Effort: high (a new converter, a theme made by a colour shift, a story set; game-6-more.md routes G26 to Sonnet, the colour shift of the drawing is rendering work). Depends on: R9.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/cave/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/Convert.java`, `convert/src/main/resources/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cave/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/scene/Cave3*.java`, `game/src/main/resources/worlds/world-2/levels/2-3/**`, `game/src/main/resources/worlds/world-2/theme/**`, `game/src/main/resources/stories/**`, `game/src/main/resources/gallery/**`, `game/src/main/resources/strings/**`, `game/src/main/resources/playtests/stage-2-3.json`, `game/src/test/resources/data/**`, `original/provenance.json`, `docs/levels.md`, `docs/remake/third-cave.md`

- Requirement W4 and docs/reference/README.md, "Third spider cave": the level from `cave3-map.tsv` (tiles of 2_2), the places of its
  objects from `stage/story/veteran/stage2.xml` of `old`, the theme a colour shift of world 2 (`cave3-colors.tsv`,
  `cave3-sprites.tsv`): one picture of the tiles and of each object, never a second one.
- A story set of its own (W2), listed in the launcher menu.

Acceptance: no new picture in the resources; each colour of the shift found in the drawn frame; the stage loads, its objects are
created, a playtest or a walk ends it; `convert all --check` without difference.

## C2: website (G27)
Model: Sonnet. Effort: medium (pages written from the documents of the repository, the site generator of the engine's website). Depends on: C1.
Files you may edit: `website/**`, `.github/workflows/website.yml`, `scripts/check-website.py`, `scripts/test_check_website.py`, `.gitignore`, `README.md` (its paragraph on the optional workflows)

- Batch G27 of [game-6-more.md](game-6-more.md): as the site of LionEngine v11. Pages: the game, downloads of the last release, how the
  remake works, how to mod (from docs/modding.md), how the original works (colours by line, 2.5D marsh without a picture per line,
  waves one frame out of two, sound effects as instruments, double speed of the flight), from the specs and formats, with pictures
  of `original/screens/`. No line of the original source, no address. Publication on request of the owner.

Acceptance: the site builds; a check finds no place of the private source and no address in its pages; `check-docs.py` passes.

## C3: training (G28)
Model: Opus. Effort: high (a mode of the launcher menu, a level, texts drawn over the play: three packages meet; game-6-more.md routes G28 to Sonnet). Depends on: C2.
Files you may edit: `game/src/main/resources/worlds/training/**`, `game/src/main/resources/stories/**`, `game/src/main/resources/strings/**`, `game/src/main/resources/playtests/stage-training.json`, `game/src/main/java/com/b3dgs/lionheart/menu/GameMode.java`, `game/src/main/java/com/b3dgs/lionheart/menu/LauncherModel.java`, `game/src/main/java/com/b3dgs/lionheart/menu/LauncherPanels.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LauncherFlow.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Training*.java`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/panel/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `game/src/test/resources/data/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/Editor.java`, `docs/remake/training.md`, `docs/remake/launcher.md`, `docs/remake/README.md`, `docs/levels.md`

- Batch G28 of [game-6-more.md](game-6-more.md): a level that teaches each move, with texts in six languages and the buttons the
  player chose. Ends with a fight. The mode "Training" of the launcher menu, listed and not played today, plays it.

Acceptance: the mode starts from the launcher menu and comes back to it; each move of hero.md has its place and its text in the
level; a playtest or a walk ends it by the fight; the texts fit their place in the six languages.

## G30 in three blocks

The questions of G30 are in [remake/transition-and-random-levels.md](../remake/transition-and-random-levels.md), each with a default.
No answer of the owner yet: the blocks below take the defaults, and the page says what is built. C4 depends on no answer.

## C4: the tool "can this place be reached" (G30, first step)
Model: Opus. Effort: high (a search with the real hero in the main code, called by the editor and, next, by the random levels). Depends on: C3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/reach/**`, `game/src/test/java/com/b3dgs/lionheart/reach/**`, `game/src/test/java/com/b3dgs/lionheart/scene/PlaytestSearch.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlaytestSearchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/RouteSearch.java`, `game/src/test/java/com/b3dgs/lionheart/scene/RouteSearchTest.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/test/resources/data/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/**`, `editor/src/test/java/**`, `docs/editor.md`, `docs/levels.md`, `docs/architecture.md`

- Requirements E4 and E7: "E7 and the checks of E4 share one tool, "can this place be reached", so it is written once". Today the
  search with the real hero is written twice, in test classes (`scene.PlaytestSearch`, `scene.RouteSearch`): the editor and the
  game cannot call it, and `editor.StageChecks` has no check of a route.
- The tool, in a package of the main code of `game`: a stage, a place where the hero stands at rest, a place to reach standing, a
  budget of steps. It gives the route (the actions held at each step, which the real hero replays to the place) or, when it finds
  none, the farthest place it reached. Headless, seeded, the same input gives the same route. A search proves a route, never its
  absence: the answer is "no route found within the budget", not "cannot be reached".
- The two test tools keep what is theirs (bosses, pickups, goals placed by hand, the JSON of a playtest) and call the shared core,
  if the routes they find for a seed stay the same; else the report says what stays double and why.
- The check of the editor on it: for a stage, each checkpoint and the exit, reached with its number of steps or no route found
  with the farthest place. Asked by hand, since it takes time, and without freezing the window.
- Measured on this machine and written in docs/levels.md: the time of the check for `dusk`, `training` and 1-1, the time of one
  copy of a run, the time of a replayed step.

Acceptance: a place that a jump reaches is reached and the route replays to it; a place behind a wall higher than the highest
jump (`HeroJumpTest`) gets no route; the check of the editor names the checkpoint of a test stage that no route reaches; the 17
playtests unchanged.

## C5: random levels (G30, second step)
Model: Opus. Effort: high (a level made at each start from blocks, proven with the real hero, a mode of the launcher menu: data, three packages and the editor meet). Depends on: C4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/random/**`, `game/src/test/java/com/b3dgs/lionheart/random/**`, `game/src/main/resources/worlds/random/**`, `game/src/main/resources/stories/random/**`, `game/src/main/resources/strings/**`, `game/src/test/resources/data/random/**`, `game/src/test/resources/routes/**`, `game/src/main/java/com/b3dgs/lionheart/menu/GameMode.java`, `game/src/main/java/com/b3dgs/lionheart/menu/Launcher*.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LauncherFlow.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LauncherStart.java`, `game/src/main/java/com/b3dgs/lionheart/save/Options*.java`, `game/src/main/java/com/b3dgs/lionheart/Game.java`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/scene/Launcher*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Random*.java`, `game/src/test/java/com/b3dgs/lionheart/GameTest.java`, `editor/src/main/java/com/b3dgs/lionheart/editor/RandomBlocks*.java`, `editor/src/main/java/com/b3dgs/lionheart/editor/Editor.java`, `editor/src/test/java/com/b3dgs/lionheart/editor/RandomBlocks*.java`, `docs/remake/random-levels.md`, `docs/remake/launcher.md`, `docs/remake/README.md`, `docs/levels.md`, `docs/editor.md`, `docs/architecture.md`, `docs/pictures/random/**`

- Requirement E7 and batch G30: "Random levels: blocks with known entries and exits, joined, then checked with the real jumps of
  the hero by the same tool as the checks of the editor. 1,000 seeds, all can be finished. Time of each in the report."
- Defaults taken of [remake/transition-and-random-levels.md](../remake/transition-and-random-levels.md), "Random levels": a mode
  "Random" of the launcher menu with its own stage, as the training (1, 10); the level is built in the game at each start (2);
  blocks of the swamp only, 20 to 30, cut from the maps of 1-1, 1-2 and 1-3, which share one tileset (3, 4); 10 to 14 blocks, one
  checkpoint every 4 blocks (5); tiles and pickups, no enemy (6); the seed is a row of the menu, shown before and after a level,
  one more after a level is ended (7); the seed of the play itself unchanged (8); one level (11).
- The blocks: a blocks file of the game, written by a tool of the editor module from a short table (source stage, rectangle,
  entry and exit), never by hand; each block has an entry and an exit on flat ground of known height. A picture of every block
  for the owner.
- The joiner, in `game`: a seed and a number of blocks give the level, its start, its checkpoints, its pickups and its exit; the
  same seed gives the same level on every machine; it is served to the game as resources in memory, so that the play, the
  restart at a checkpoint and the end are those of any stage. No name of a world or of a stage in the code (rule 2): the folder
  of the blocks and the stage file that the level completes are data.
- The proof: `reach.Reach` finds once the route of each block, from standing at rest on its entry to standing at rest on its
  exit, kept as a file; the route of a level is those of its blocks joined; the real hero replays it for 1,000 seeds, without a
  life lost, to the exit. The time of each seed (build and replay) in a table of the report; in the build, every seed if the test
  stays under 30 seconds, else a sample and a `main` for the thousand.

Acceptance: the mode starts from the launcher menu, plays a level and comes back to the menu; seeds 0 to 999 are all ended by
the replay of their joined route; two builds of a seed are equal byte for byte; no pair of tiles at a seam that the maps of the
swamp never show (`editor.StageChecks`), or the pairs left are listed; the playtests unchanged.

## C6: a passage without interruption (G30, third step)
Model: Opus. Effort: high (the load of a stage spread over the steps of a play and the change of stage inside one play: scene, stage, theme, actors and sound meet). Depends on: C4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlaySetup.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayLoading.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LoadSteps.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayMusic.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Passage*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Passage*.java`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/theme/ThemeFile.java`, `game/src/main/java/com/b3dgs/lionheart/theme/ThemeLayers.java`, `game/src/main/java/com/b3dgs/lionheart/theme/ThemeParts.java`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/main/resources/worlds/custom/**`, `game/src/main/resources/stories/custom/story.json`, `game/src/main/resources/playtests/stage-meet-1.json`, `game/src/test/resources/data/passage/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/MeetStages.java`, `editor/src/main/java/com/b3dgs/lionheart/editor/StageChecks.java`, `editor/src/test/java/com/b3dgs/lionheart/editor/MeetStages*.java`, `editor/src/test/java/com/b3dgs/lionheart/editor/StageChecks*.java`, `docs/remake/passage.md`, `docs/pictures/passage/**`

- Requirement T5 and batch G30: "Transition: two new stages that meet, the next one loaded during the play (T5). No step over the
  budget." Today a link `seamless` is read for the three boss parts only (`stage.BossLinks`, `scene.BossSwitch`), which load their
  map in one step; the end of any other stage closes the play and loads the next one in one step.
- Defaults taken of [remake/transition-and-random-levels.md](../remake/transition-and-random-levels.md), "Transition": two new
  short stages of the custom story set on the tiles of the swamp, the second in the dusk theme (1, 6); the links of the original
  story unchanged, `cut` and `fade` not built (2 to 5); the colours change at once (7); the load starts at the last checkpoint of
  the first stage (8); a hero faster than the load waits on the last picture, and the log says so (9); the save is written at the
  crossing, as a next stage without checkpoint (10); a death after the seam restarts at the entry of the second stage (11); no way
  back (12); the music goes on if both stages name the same song (13); one player (14); the link rules (15). Budget: 20 ms a step
  on the desktop, the step of 1/50 s.
- The preload of a whole stage: level, tilesets, theme pictures, actor sheets, placement and music, read and decoded off the step,
  then given to the renderer in pieces, one a step at most. With `LevelPreload` of the engine where it covers.
- The change in the same play, in one step: the hero (his place from the seam, speed, pose, hit points, stock), the camera, the
  random and the time are kept; the actors, the theme, the water, the rules and the music are those of the next stage; what the
  first stage held is released in pieces.
- The two stages, written by a tool of the editor module: their edges are the same cells over the width of the widest view, and
  a check of the editor says where two linked stages differ.

Acceptance: a recorded route crosses the seam; the tiles drawn in the step before and in the step after the change are the same
pixels where both stages overlap; the place of the hero from the seam, his speed and his pose are equal on both sides; the
longest step of the passage is measured and under 20 ms on this machine; a death after the seam restarts in the second stage;
the tests of the whole story and the playtests unchanged.

## Blocks in parallel

From C6 on, three blocks at most run at once, each in its own worktree started from the run branch. Files that several blocks
need belong to one block or to the lead: the six strings files, `docs/levels.md`, `docs/editor.md`, `docs/architecture.md`,
`docs/remake/README.md`, `docs/remake/launcher.md`, `editor/.../Editor.java`. A block that needs lines there adds them in its
worktree, as few as it can, and names them in its report; the lead joins them. C6 and C7 run beside C5; C8 follows C7; C9 follows
C5 and C6.

## C7: Underworld, the world, its tide and its swimmers (G25, first half)
Model: Opus. Effort: high (a converter of the files of the old remake, a world folder, a tide in the shared water code, new actors: `convert`, `actor` and `theme` meet). Depends on: C4.
Files you may edit: `original/underworld/**`, `original/provenance.json`, `convert/src/main/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/Convert.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/Converters.java`, `convert/src/main/resources/**`, `game/src/main/resources/worlds/underworld/**`, `game/src/main/resources/stories/underworld/**`, `game/src/main/resources/stories/stories.json`, `game/src/main/resources/playtests/stage-u-1.json`, `game/src/main/resources/playtests/stage-u-2.json`, `game/src/main/java/com/b3dgs/lionheart/actor/WaterLine.java`, `game/src/main/java/com/b3dgs/lionheart/theme/ThemeWater.java`, `game/src/main/java/com/b3dgs/lionheart/actor/swimmer/**`, `game/src/main/java/com/b3dgs/lionheart/actor/catalog/**`, `game/src/test/java/com/b3dgs/lionheart/actor/swimmer/**`, `game/src/test/java/com/b3dgs/lionheart/actor/catalog/**`, `game/src/test/java/com/b3dgs/lionheart/actor/WaterLine*.java`, `game/src/test/java/com/b3dgs/lionheart/theme/ThemeWater*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Underworld*.java`, `game/src/test/resources/data/underworld/**`, `docs/remake/underworld.md`, `docs/pictures/underworld/**`

- Requirement W3 and batch G25 of [game-6-more.md](game-6-more.md): "Proof that a world is a folder: no change of the code of the
  other worlds." The world as [remake/underworld.md](../remake/underworld.md) describes it, with the default of each of its 13
  questions (owner, 2026-12-22), by its "Plan for the batch", points 1 to 8 without the boss.
- The files of the old remake are copied to `original/underworld/` with their provenance; a converter `underworld` writes the
  tileset, the three levels, the stage files, the placements, the sheets of the actors and the themes with their water; the
  music is `music/underworld.sa`, already converted.
- The tide: optional members of the water of a theme (depth, speed, raise and its limit), off for every other world.
- The actors of stages 1 and 2: sea urchin, turtle, fish, the three floaters, the pickups and effects, with type numbers after
  101 and their own registry in the catalog.
- The story set `underworld`, second in the list of the launcher menu: its stages 1 and 2, then the return to the menu. The
  third stage is converted and loads with its map, its theme and its tide; it joins the story with its boss in C8.

Acceptance: `convert all --check` without difference; the files of `world-1` to `world-8` and of the story `lionheart` keep the
same bytes, the 17 playtests and the tests of the whole story unchanged; stages `u-1` and `u-2` load, their objects are created,
a playtest or a walk ends each; the tide and each actor have their headless tests with the numbers of the description.

## C8: Underworld, the boss (G25, second half)
Model: Opus. Effort: high (a boss in phases, its bubbles and its turtles, the end of the story set). Depends on: C7.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/boss/deep/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/deep/**`, `game/src/main/java/com/b3dgs/lionheart/actor/catalog/**`, `game/src/test/java/com/b3dgs/lionheart/actor/catalog/**`, `game/src/main/resources/worlds/underworld/**`, `game/src/main/resources/playtests/stage-u-e.json`, `game/src/test/java/com/b3dgs/lionheart/scene/UnderworldBoss*.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/underworld/**`, `docs/remake/underworld.md`, `docs/pictures/underworld/**`

- The boss of [remake/underworld.md](../remake/underworld.md), "Boss": the eye, the bubbles (4 then 6), its turtles (three alive
  at most), 200 hit points kept after a death of the hero, the rules of the other bosses at its death (the hero safe from the
  victory, his pose, then the end), the music of 1-e then its jingle, the tide stopped at the end.
- The story set ends after the boss with a return to the menu, without an ending.

Acceptance: each phase of the boss, its bubbles and its death have their headless tests; a playtest or a walk ends the stage by
the victory; the whole story set is walked from the launcher menu to the return to the menu; the files of the other worlds keep
the same bytes.

## C9: speedrun (G29, first mode)
Model: Opus. Effort: high (a clock drawn over the play, best times saved, a mode of the launcher menu already listed: `menu`, `scene`, `panel` and `save` meet). Depends on: C5, C6.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LauncherFlow.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Speedrun*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Speedrun*.java`, `game/src/main/java/com/b3dgs/lionheart/panel/**`, `game/src/test/java/com/b3dgs/lionheart/panel/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/main/resources/strings/**`, `docs/remake/speedrun.md`, `docs/remake/modes.md`, `docs/remake/launcher.md`, `docs/remake/README.md`

- Batch G29 of [game-6-more.md](game-6-more.md), first mode, with the defaults 9 to 12 of [remake/modes.md](../remake/modes.md)
  (owner, 2026-12-22): the stages of the story; after a death the hero is back at the checkpoint and the time runs; a clock on
  the screen, the best time kept by stage and difficulty, the pauses out of the time; one player.
- The mode Speedrun of the launcher menu exists and plays a stage alone (`GameMode.SPEEDRUN`): the clock, the times and these
  rules are what is missing. The owner plays it before the next mode.

Acceptance: the mode starts from the launcher menu, shows the clock during the play and the time at the end, keeps the best time
of a stage and a difficulty in the saves and shows it in the menu; a pause does not count; texts in six languages.

## The website published and in the six languages of the game (G27, second step)

Owner, 2026-12-22: "build website and update README to point to it", "add all game language to the website". Blocks W1 to W6
run in parallel, beside the blocks C5 to C7; none of them changes a file of the game.

## W1: the website published by its workflow, the README points to it
Model: Sonnet. Effort: medium (a workflow modelled on the one of the engine's site, a check script, a link). Depends on: C4.
Files you may edit: `.github/workflows/website.yml`, `.github/workflows/merge-agent-pr.yml`, `scripts/check-website.py`, `scripts/test_check_website.py`, `website/.vitepress/config.mts`, `website/.vitepress/sidebar.mts`, `website/.vitepress/theme/**`, `website/tests/**`, `website/package.json`, `website/package-lock.json`, `website/AGENTS.md`, `README.md`, `AGENTS.md`, `docs/release-notes.md`

- The site is built and checked on a pull request that changes it, and built and deployed to GitHub Pages on main: on a push
  that changes it, by hand, and when `merge-agent-pr.yml` merged a pull request that changes it (a merge made with the token of
  a workflow starts no push workflow). As `website.yml` and `merge-agent-pr.yml` of the engine do; actions pinned to commits.
- The base of the site follows the address GitHub Pages gives it (a project address or a custom domain).
- A language is a folder `src/<lang>/` with its `locales/<lang>.json`: the configuration lists the languages from the folders,
  and `check-website.py` refuses a translation that lacks a page, a picture or a link of the English page, or keeps another
  `Sources` comment.
- The README names the site and links to it, first thing after its title; the paragraph "Optional workflows" says what the
  workflow does now.

Acceptance: `check-website.py` and its tests pass; the site builds with a translation folder and its smoke test opens a page
of it; the workflow file is valid YAML with the jobs `build` and `deploy`; `check-docs.py` passes.

## W2: the website in French
Model: Sonnet. Effort: medium (a translation of 13 pages, 5,000 words, with the words of the game). Depends on: C4.
Files you may edit: `website/src/fr/**`, `website/.vitepress/locales/fr.json`

- The 13 pages of `website/src/` in French, under `website/src/fr/` with the same paths, and the labels of the interface. The
  names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/fr.json`.

Acceptance: every page of the English site has its translation with the same pictures, links and `Sources` comment; nothing
of a code span, a path or a command is translated.

## W3: the website in German
Model: Sonnet. Effort: medium (a translation of 13 pages, 5,000 words, with the words of the game). Depends on: C4.
Files you may edit: `website/src/de/**`, `website/.vitepress/locales/de.json`

- The 13 pages of `website/src/` in German, under `website/src/de/` with the same paths, and the labels of the interface. The
  names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/de.json`.

Acceptance: every page of the English site has its translation with the same pictures, links and `Sources` comment; nothing
of a code span, a path or a command is translated.

## W4: the website in Spanish
Model: Sonnet. Effort: medium (a translation of 13 pages, 5,000 words, with the words of the game). Depends on: C4.
Files you may edit: `website/src/es/**`, `website/.vitepress/locales/es.json`

- The 13 pages of `website/src/` in Spanish, under `website/src/es/` with the same paths, and the labels of the interface. The
  names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/es.json`.

Acceptance: every page of the English site has its translation with the same pictures, links and `Sources` comment; nothing
of a code span, a path or a command is translated.

## W5: the website in Italian
Model: Sonnet. Effort: medium (a translation of 13 pages, 5,000 words, with the words of the game). Depends on: C4.
Files you may edit: `website/src/it/**`, `website/.vitepress/locales/it.json`

- The 13 pages of `website/src/` in Italian, under `website/src/it/` with the same paths, and the labels of the interface. The
  names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/it.json`.

Acceptance: every page of the English site has its translation with the same pictures, links and `Sources` comment; nothing
of a code span, a path or a command is translated.

## W6: the website in Portuguese
Model: Sonnet. Effort: medium (a translation of 13 pages, 5,000 words, with the words of the game). Depends on: C4.
Files you may edit: `website/src/pt/**`, `website/.vitepress/locales/pt.json`

- The 13 pages of `website/src/` in Portuguese, under `website/src/pt/` with the same paths, and the labels of the interface. The
  names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/pt.json`.

Acceptance: every page of the English site has its translation with the same pictures, links and `Sources` comment; nothing
of a code span, a path or a command is translated.

## P1: a presentation of the remake, in English and in French
Model: Opus. Effort: high (a talk of 25 to 30 minutes: what to tell and in which order is the work). Depends on: W1.
Files you may edit: `presentation/**`, `.github/workflows/presentation.yml`, `.github/workflows/merge-agent-pr.yml`, `.gitignore`

- Owner, 2026-12-22: "add a presentation (as made for LionEngine v11), in english and french only. The goal is to explain how
  the remake were done, including a brief original game "how it has been made". For about 25-30min speaking."
- As the folder `presentation/` of the engine: Marp decks in Markdown, one file per language, the French one a translation of
  the English one slide for slide, the speaker notes in comments with the time at which each slide begins, a theme, an export
  script and a workflow that exports the decks to PDF and HTML as an artifact.
- The content comes from the documents of the repository; the part on the original follows the rules of the website pages on
  the original (no place of its private source).

Acceptance: the export script writes a PDF and an HTML file for both decks; no slide overflows its frame (looked at as
pictures); the notes add up to 25 to 30 minutes; both decks have the same number of slides; `check-docs.py` passes.

