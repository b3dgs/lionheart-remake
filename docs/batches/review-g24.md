# G24: integrated review

Review of the whole game by the lead, batch G24 of [game-5-screens.md](game-5-screens.md), 2026-12-22: read on main a439121, then
fixed and tested with the launcher menu (#414) and the dynamic effects of the intro (#413) merged. The fixes are the batches R1 to
R9 of [run-integrated-review.md](run-integrated-review.md). A gap that is not fixed there is a batch of
[game-6-more.md](game-6-more.md) or a decision of the owner: the table "What is done with each gap" says which.

A row is **done** when its rule is in the code and a test (or a check of the data) asserts it, **partial** when a part is missing or
nothing tests it, **missing** when nothing exists. The proof is a test or a place of the code, read by the review at a439121: a
sentence of [game.md](../game.md) is never a proof. `M/` is `game/src/main/java/com/b3dgs/lionheart/`, `T/` is
`game/src/test/java/com/b3dgs/lionheart/`, `R/` is `game/src/main/resources/`. The tables give the state BEFORE the fixes of this
run; the last column of "What is done with each gap" gives the state after.

## Story

Before this run each stage had its recorded route, played alone in its normal level, and the flow of a story was tested on 1-1
only. Two test classes now go through the whole story with the real scenes (the launcher menu, the introduction, the main menu, the
loading pictures, the play, the boss parts, the question of the continue, the extro), with saves in memory
([levels.md](../levels.md), "The whole story").

| What | Proof | Result |
|---|---|---|
| From the menu to the play | `scene.WholeStoryTest#testFromLauncher`: the launcher menu by its keys with a difficulty chosen, the introduction skipped, the main menu, Start game, 1-1; the quit back to the launcher menu | Passes |
| Order of the stages, four difficulties | `WholeStoryTest#testWalk`, in beginner, normal, hard and lionhard: 1-1, 2-1, 1-2, 2-2, 1-3 with its boss part 1-e, 3-1, 3-2, 3-3, 4-1, 5-1 with 5-e, 6-1 with 6-e, 7-1, 7-2, then the extro. Each stage is left by its exit, read from the level played, or by its boss really beaten (struck at each step) | Passes: the same 13 stages in the same order in the four |
| Difficulties | Same test: hearts, tries and continues of the difficulty file, a stroke of 20, 10, 10 and 5 hit points; beginner and normal play the normal levels; hard and lionhard play the hard tiles and objects of 1-1 to 4-1 and 7-1 (5-1, 6-1, 7-2 and the boss parts have one version) | Passes since R1: before, hard and lionhard played the normal 1-2, 1-3, 3-3, 4-1, 7-1 and 8-1 |
| Loading pictures | Same test: one at 1-1, 3-1, 4-1, 5-1, 6-1 and 7-1, none elsewhere | Passes |
| After a victory | Same test: the happy pose, the hero protected | Passes since R2 |
| Secret stage, amulet | `WholeStoryTest#testSecretWay`: the secret exit of 4-1, 8-1, the amulet and its jingle, the return to 4-1 at its entry `amulet` without a loading picture | Passes |
| Both endings | The walk ends in the extro without the amulet, the secret way in the extro with it | Passes |
| Saves | Written after each stage with the stock (same tests); a game started from the save alone is on the same stage with the same stock at 2-2, at 4-1 with the amulet, and in the boss part of 5-1 | Passes. But no screen of the game reads a save: "For the owner" |
| Game over | `WholeStoryTest#testGameOver`: YES keeps the stage (R6), NO gives the game over, the main menu, then 1-1; `#testStartGameForgetsSave` | Passes |
| The story played, normal | `scene.WholeStoryRoutesTest`: the recorded routes of the 13 stages and of 1-e, 5-e and 6-e chained through the story with the keys, the stock carried from stage to stage and never set, without a death, to the victory of 7-2; `#testSecretRoute` plays 8-1 and the return | Passes. The inputs of a route start at the first simulated step of its stage; a boss part is played from the save at its boss point, since the hero is not at the place of the recorded route when the map switches |
| The story played, hard | No route of a hard level exists | Batch G33 |

Found by these tests: in the flight of 6-1 the progress counted a checkpoint only when the body of the hero met its area, while
the object counts it by his column at any height: 8 of the 15 checkpoints never counted on the route, so a death restarted too far
back and a save in the boss part was one checkpoint early (fixed by R8, row "Small rules of the review" of [game.md](../game.md)).

## Requirements, sections 1 to 6 and 8

### 1 Rules for everything

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| G1 | partial | Actors are named by behaviour and tested: `T/actor/catalog/ActorCatalogTest#testNamesByBehaviour`. The rest is not (list below) | World numbers, stage ids and place names in shared code. No check forbids them outside the actor types |
| G2 | done | Branch `main`; no text of the sample found by grep in java, xml, kts, json; `origin/old` exists | Tag `v1.3.0` is not in this clone: unsure if it is on the remote. No automatic check (process rule) |
| G3 | done | Engine pinned in `scripts/engine.env`; requests cited in docs/game.md (#1382 to #1406) | Process rule, no test possible. Not checked: whether some game code should have gone to the engine |
| G4 | done | 50 steps: `M/scene/Startup.java:75` (`Scale.RATE`). Drawn between steps at 60 and 144: `T/scene/EmptyWorldAcceptanceTest#testSixty`, `#testHundredFortyFour`. The original flicker, half rate and view are display options (`M/save/OptionsFile.java:70-75`) | - |
| G5 | done | `T/core/SimulationTest#testSeededRandom`, `#testInputsByPlayer`, `#testRecordedInputs`; `T/scene/StagePlayTest#testTwoHeroes` (own stock, camera, panel, restart); `T/actor/ActorSpawnTest#testTwoViews`; no `Math.random`, no static hero | Limits: actors read the scroll of camera 0 only (`M/scene/PlayCameras.java:194,198`); by docs/game.md the metal dragon fight reads the first hero only |
| G6 | partial | `.github/workflows/build.yml:233-273` (APK in each build, lint and emulator in the long one), `:275-322` (Windows, Linux, Android packages); touch: `T/input/TouchControlsTest` (4 tests) | "Playable" on Android is not proven: `scripts/check-android.py` checks only the first scene at launch and resume, no touch is sent |
| G7 | partial | All content is files under `R/`; a stage outside the numbering exists as data (`R/worlds/custom/levels/dusk`, `R/playtests/stage-dusk.json`) | The game reads the class path only (`M/scene/Game.java:187-190`), so a player or author must rebuild the jar or APK. A new world number also needs code (`M/sound/Tracks.java`, `M/view/ActorSprites.java:102`) |
| G8 | partial | `M/debug/DebugView.java:42-` : state of each hero, hit points of the actors; `T/scene/PlaySceneTest` (lines 123, 146: drawn in development only) | Missing: layers, tile collision, boxes, start, checkpoints, exits, the views of `lionengine-debug` (not a dependency), and a key to toggle. `M/debug/package-info.java` claims them |

G1, 10 worst examples:

1. `M/scene/PlayCheats.java:55-68`: the 14 stage ids "1-1" to "8-1".
2. `M/sound/Tracks.java:45-53`: `WORLD_SWAMP`, `WORLD_VOLCANO`, `WORLD_FLYING_CITADEL`, `WORLD_LAST_BOSS`, `WORLD_SECRET`.
3. `M/sound/Tracks.java:26-30,86`: "1-e", "6-e", "7-2", compared with the stage.
4. `M/sound/Tracks.java:107-116`: `switch (world)` for the jingle of the defeat.
5. `M/view/ActorSprites.java:100-112`: world number read from the path "worlds/world-", table of 8 flash registers.
6. `M/scene/PlayDrawing.java:66,442`: `NO_BLINK_WORLD = 6`.
7. `M/scene/BossSwitch.java:188,275,520,841`: `volcano`, `startVolcano()`.
8. `M/scene/BossPoints.java:90`: `hasVolcanoPoint`.
9. `M/actor/device/Checkpoint.java:51`: `VOLCANO = 5555`.
10. `M/save/OptionsFile.java:75`: "25 pictures in 6_1 and 6_e" in the text of the option.

### 2 Accepted when

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| Hero | done | `T/hero/HeroJumpTest#testHeights` (1 pixel), `#testLengths`; `T/hero/MovesTablesTest#testSpeeds`, `#testAccelerations`, `#testJump`; reach: `T/fight/StrokesTest#testZones` | - |
| Enemies, bosses | partial | A test class per family under `T/actor/*`; a playtest for each normal stage (`R/playtests/`, `World*PlaytestTest`) | No playtest plays a hard level. The comparison with the videos is by hand: some numbers cite recordings, no full proof. Boss 7 hit timing still open in docs/game.md |
| Picture | partial | `T/view/StageScreensTest#testScreens`: 12 stage starts against `original/screens`, no tolerance, 0.5 % of the pixels at most | 5-1, 7-2, 1-e, 5-e, 6-e have no reference screen; world 2 compared on lines 20 to 191 only; the `*FramesTest` classes check no black frame, not the original colours |
| Intro, extro | done | `T/cinematic/ExtroScenesTest#testMusicPoints`, `#testSongs` (tick 5105); `T/cinematic/TimelineTest#testMusicPoints`, `#testScenesOnRecording` (intro) | - |
| Music, sounds | unsure | Track and effect choices tested (`T/sound/*`, `T/scene/PlayMusicTest`) | By definition, the ear of the owner |

### 3 Game

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| P1 | partial | Data `R/difficulties/*.json`; `T/stage/StoryRunTest#testDifficulties`, `#testNewGame`, `#testContinue`; strength: `T/fight/StrokePlayTest#testLionhard`; continue: `T/scene/MenuContinueTest` | **Hard and Lionhard play the normal level in 6 stages** (next table): `differences` are never applied |
| P2 | done | `T/scene/StoryPlayTest#testStoryStageEnd`; `T/scene/MenuScenesTest#testStartGameForgetsSave`; `T/scene/MenuContinueTest#testYes` | - |
| P3 | done | `T/scene/StoryPlayTest#testCheckpoints`; `M/stage/StageProgress.java`; order: `T/scene/CheckpointOrderTest` | The checkpoints of the hard levels keep the order x then y (docs/game.md; not checked by a test) |
| P4 | partial | `T/hero/HeroStateTest#testAssistedJump`; off by default `T/save/OptionsFileTest#testDefaults`; read by `M/scene/PlayStage.java:62` | No row in the menu (`M/menu/MenuPages.java`): only an edit of `options.json` sets it. Waits for the owner's "new menu type" |
| P5 | partial | `T/hero/HeroJumpTest#testJumpButton`, `#testJumpWithUp`; Joystick row `M/menu/MenuPages.java:117,154`; bindings in `options.json` | No screen to assign the keys (same wait) |
| P6 | done | `M/hero/HeroSystem.java:42-44` (0, original 2); `T/hero/HeroStateTest#testPictureDelay` | - |
| P7 | partial | No swimming action; deep water drowns: `T/hero/HeroStateTest#testWater` | "Pictures and state present": neither exists in code or `R/hero`. The owner said "no swimming now" (docs/game.md): change the row rather than the code |
| P8 | done | `T/actor/ActorSpawnTest#testCreationWindow`, `#testNoLimit` (100), `#testTwoViews` | - |
| P9 | partial | Fire arc: `T/actor/eruption/EruptionTest#testFireArc` (3 gives 6 balls, half pause); explosions: `T/actor/effect/EffectTest#testBigExplosion`; debris: `T/actor/device/DeviceTest#testBreakable` | **Sparks of the laser**: `M/actor/gunner/Laser.java:33` says they are not made; `LaserDust` is written and tested but nothing creates it; `dustEnemy` (`R/worlds/world-5/sprites/laser-type.json:17`) is read by nobody |
| P10 | done | `BroodTest`, `SegmentedBossTest`, `MetalDragonTest`, `PhasedBossTest` (`T/actor/boss/`); `T/scene/PlayDrawingTest#testBossColours`; `T/scene/World5AirshipTest`, `T/actor/gunner/GunnerTest#testHelmsman` | By docs/game.md: flash colours of the lantern of 6-e not drawn, palette 6 of boss 7 left out |
| P11 | partial | Objects: `M/scene/BossSwitch.java:1013` `protect()`; `T/scene/BossSwitchTest#testVictory`, `T/scene/World7BossTest#testVictory` | Ground, lava and drowning still hurt or kill after the victory: `M/fight/FightRules.java:275-292`, `M/hero/HeroSystem.java:371` have no guard. Real case: falling in the lava of 4-1 |
| P12 | done | `R/worlds/world-1/sprites/brood-boss-type.json:66-67` (both on); `T/actor/boss/brood/BroodTest#testDeathAtEndOfAttack`, `#testDeathAtOnce`, `#testColours` | - |
| P13 | partial | `M/scene/PlayCheats.java`; `T/scene/PlayCheatsTest` (15 tests: switch, stages, pose, sound, flight, quake, music, single step, lives kept) | Key I (switches the alternating sky, always on in the table "Keys") has no action. Left out on purpose: Space flashes, keypad Enter, Del, X |

P1, what each difficulty plays. The only chooser is `StageFile.getLevel` / `getPlacement` (`M/stage/StageFile.java:383-405`), called by
`StageLevel` (`M/scene/StageLevel.java:113-116,151-153`), `PlayLoading:99` and `BossSwitch:642`: it reads `difficulty.level()`, never `differences()`.
`differences` is parsed by `StageFile.readDifficulty` (:354) and used in main only by `StageDifficulty.isSameLevel` (:38). No JSON Patch reader exists in `game`.

| Stage | Hard version | Applied | Lost today (from hard.json) |
|---|---|---|---|
| 1-1, 2-1, 2-2, 3-1, 3-2 | level of its own `hard/level.json`, `hard/placement.json` | Yes (`StoryPlayTest#testHard` for 1-1) | - |
| 1-2 | differences | **No** | 352 cells, checkpoints, 3 exit values, 204 objects instead of 234 |
| 1-3 | differences | **No** | 523 cells, 2 marks, checkpoints, 241 objects instead of 277 |
| 3-3 | differences | **No** | 22 cells, checkpoints, 1 exit name, 133 objects instead of 156 |
| 4-1 | differences | **No** | 226 cells, 2 marks, checkpoints, 805 values of the 197 objects |
| 7-1 | differences | **No** | 45 cells, 1 exit value, 5 values of objects |
| 8-1 | differences | **No** | 3 cells, checkpoints, 210 objects instead of 216 |
| 1-e, 5-1, 5-e, 6-1, 6-e, 7-2 | same as normal | Right | Checked: 5_1 and 6_1 have equal hard map and objects; the others have one version by the specs |

Beginner and Normal play the normal levels. Hearts, tries, continues and strength are applied in all four.
Misleading tests: `World1StagesTest#testStagesPlay` "hard" plays the normal 1-2 and 1-3; `#testHardDifferences` only checks that the file is well formed.

#### Bugs of the original

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| B1 Fixed | done | `M/stage/StageProgress.java:267`; `T/scene/StoryPlayTest#testExit` | - |
| B2 Fixed | partial | Covered against objects by P11 | Same hole as P11. A hero already dying when the boss falls loses the life, then wins after the restart (read in `BossSwitch.restart` :915 and `end` :955); on the last life, game over. No test |
| B3 Fixed | done | `M/scene/StagePlay.java:496`; `T/scene/World5AirshipTest#testRestart` | - |
| B4 Fixed | done | `T/scene/World5StageTest#testContinue` | - |
| B5 Fixed | done | Hard level of 2-2 has a start: `T/scene/HeroPlaceTest#testStart` ("world-2/levels/2-2, hard") | - |
| B6 Fixed | done | `T/actor/pickup/PickupTest#testCrystals` | - |
| B7 Fixed | done | `T/actor/pickup/PickupTest#testOthers` | - |
| B8 Kept | done | `T/actor/device/DeviceTest#testBreakable` (tile still broken after the restart) | - |
| B9 Fixed | partial | `M/actor/Actor.java:567` refuses a stroke without `HITABLE`, cleared in the flash by `M/actor/scroller/FlashHits.java` | No test: `FlightFlyersTest#testRuleC` strikes only after the flash |
| B10 Kept | done | `T/fight/DamageTest#testStrikeBack` | - |
| B11 Fixed | done | `T/hero/HeroStateTest#testDamaging` (4 pixels) | - |
| B12 Fixed | partial | `M/hero/HeroContacts.java:556-560` clears `ledge` when he lets go; also `M/hero/Hero.java:452,476` | No test lets go of a ledge and lands on 45 degrees |
| B13 Fixed | partial | `M/hero/HeroSystem.java:329` (trigger while dying, so not carried) and `:411` (speed 0 once frozen) | No test of a death on a moving platform |
| B14 Kept | done | `T/actor/ground/GroundTest#testSinkingPlatform` ("no limit") | - |
| B15 Fixed | done | `T/actor/shooter/ShooterTest#testNest` | - |
| B16 Kept | done | See P12 | - |
| B17 Fixed | done | Statue: `T/actor/boss/phased/PhasedBossTest#testStatue`; victory: `T/scene/World6DragonTest#testVictoryOnDragon` | - |

"Modes after the story" is a later plan (Left open / step 10), not audited.

### 4 Picture

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| V1 | done | `ViewModeTest#testFixed`, `#testWide` (`T/view`); `StageViewsTest#testViews` (12 stages); `M/view/ViewMode.java`; saved `view` read by `Game.frame(w,h,options)` (`M/scene/Game.java:157`), called by `Desktop.java:77` and `GameActivity.java:68` | No menu changes `view`; `Game.frame` with options has no test. The requirement does not ask for a choice in the menu |
| V2 | done | `ViewModeTest#testWide` (426 x 240 at 16:9 and wider), `#testDesktops`, `#testPhones`, `#testAnyWindow` (borders) | `StageViewsTest` does not draw 5-1, 7-2 (the map of 432) nor the boss parts in the wide view |
| V3 | done | `PlayerViewTest#testProportions` (150/280, feet same share of height), `#testOriginal` | - |
| V4 | partial | Mean by default: `EffectsTest#testAlternation`, `StagePicture.java:486,500,1079`. Option: `options.json` -> `PlayServices.java:219` -> `PlayStage.java:64` -> `StagePicture`: chain complete to the drawing | 1) no menu row; 2) the 50 Hz condition has no effect: `MenuScenes.java:167` computes `Features.flicker` from the frame rate cap of the launch (`UNCAPPED` = 0 in normal play, so `0 % 50 == 0` is always true; never the rate of the display) and no code reads it, so a true value in the file is applied at any rate; 3) no test of the chain from the options, nor of the waves at half opacity |
| V5 | partial | `PictureOptionsTest#testHalfRate`; `PlayServices.java:219` -> `PlayStage.java:64` -> `PlayDrawing.java:498` | No menu row (only by editing `options.json`); no test from `Options` to the drawing |
| V6 | done | Hero: `PlaySceneTest#testRelease` (steps, never in world 6), `World6FlightTest#testHitJump` (never on the dragon). Enemies: `Actor.java:269` (step count), `ActorSprites.java:509`, `ActorSpritesTest#testFlashSlots`, `#testFlashColour` | No test asserts the odd/even rule of `Actor.isFlashShown` itself |
| V7 | partial | `FiltersTest#testOffered`, `#testRequest` (none by default); option `filter` read by `Game.display(options)` (`Game.java:94`), used by desktop and Android. World 2: `R/worlds/world-2/theme/2-*.json` have no `gradation`, `StageScreensTest#testScreens` | No menu row, so filters are not "offered". `Game.display(options)` has no test and passes `any -> true`; the support of the renderer reaches `MenuModel.Features.supported`, which no code reads |
| V8 | done | `StagePictureTest#testHeroWobble`, `#testWobble`; `WaterWobbleTest#testGroups` | - |
| V9 | done | `OriginalDisplayTest#testPlayTwoPlayfields`, `#testPlayOnePlayfield`, `#testLoadingWhole`; `DesktopTest#testDisplayOriginal`; `GameTest#testStartOriginal` | - |

#### What 240 lines ask for

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| Marsh and lava | done | `ThemeGround.java:102` (`period` continued by the last difference), `ThemePartsTest#testGround`; `StagePicture.java:833-841` (`groundContinued`, true by default) | Below line 96 only the speed goes on: the last row of the picture is repeated (`Math.min(n, height - 1)`). No picture test of these lines |
| Clouds | partial | `StagePicture.java:797-815`: bands stacked up from the horizon, nothing drawn above the last one, so the sky shows | No test: `StageViewsTest` only compares the 280 x 208 picture inside the larger view |
| Colour lists | done | `ThemeSky.java:101` (`stop` keeps the last), `ThemePartsTest#testSky` (entry 500 = last stop); lists by map line keep their last colour | Tested on the sky and on the data, not on a frame of 240 lines |
| World 2 | partial | No code cuts the map at 192 lines (`StagePicture.render` draws tiles on `view.getHeight()`); the panel is drawn over it (`PlayDrawing.java:507`) | No test that lines 192 to 239 of 2-1 and 2-2 show the map (`World2FramesTest` only bounds the black share) |

### 5 Screens and sound

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| S1 | partial | Panel at the borders: `PanelTest#testThreeViews`, `PanelPictureTest` (4 tests against the original) | Option `swordLevel`: a member of `save.Options`, read and written by `OptionsFile`, but **no code reads it**: `M/panel` draws no sword level, `OptionsBuilder` has no setter, no menu row |
| S2 | partial | Original screens: `MenuPagesTest#testTitle`, `#testOptionsRows`, `#testContinuePage`, `MenuSceneTest`, `LoadingPictureTest`, `StageFramesTest#testLoading` | "New pages in the same style" do not exist: `MenuPages` has only title, options (difficulty, joystick, sound test, done), continue, game over. The INFO page of the original is not there either |
| S3 | done | `TimelineTest#testMusicPoints`, `#testPlayedOnMusic`; `ExtroScenesTest#testMusicPoints`, `#testCredits` (1 line per 4 steps), `#testSkip`; `CinematicSceneTest#testSkip`; `ExtroSceneTest#testHeldThenPressed` | As in the original a press is not tested in some scenes of the intro (`CinematicPlayerTest#testPressNotTested`) |
| S4 | done | `StringsTest#testSameKeysAndPlaceholders`, `#testFontHasEveryCharacter`, `#testTextsFitTheirPlace`; `MenuStringsTest#testTextsFitTheirPlace`; 6 files in `R/strings` | The option `language` is written, but not changed by any menu. Credits and intro story stay in English |
| S5 | done | `SoundConverterTest#testModulesDecoded` (13 modules decoded with `replay.bin`, not silent), `TracksTest#testPlayedFromTheGameFiles`; `M/sound/AudioSetup.java` (`SonicArrangerDecoder`) | No SC68 file: the fallback is not needed, the modules are decoded. Without natives the game has no music (`createDecoder` returns null) |
| S6 | partial | Priorities: `SoundArbiterTest`, `EffectServiceTest`. Music and effects on separate voices: `AudioMusic`, `AudioEffects` (no test plays both at once) | 1) no overlap: `AudioEffects.java` stops the running effect, and `AudioEffectsTest#testFullGainAnywhere` asserts "one voice"; 2) no softer stereo: nothing sets it, effects are centred; 3) unused effects not played. The spec lists 12 with a sample that are "never" asked (9, 10, 20, 23, 24, 32, 33, 42, 44, 47, 54, 57); none is asked in the code. Which three is unsure: no document of the repository names them |
| S7 | partial | No picture, crystals and lives, checkpoints: `MenuContinueTest#testYes`, `StoryPlayTest#testStoryContinue`. `StagePlay.continueGame` (`M/scene/StagePlay.java:525`) keeps the stage | With menus (the shipped game) `PlayScene.answerContinue` -> `MenuScenes.toPlay` (`MenuScenes.java:312`) makes a new `PlayScene` that loads again: enemies, pickups, checkpoints, water, boss hit points are lost. `testYes` asserts one load. Only the path without menus keeps the state |

### 6 Themes

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| T1 | partial | `ThemeFileTest#testParts`, `ThemePartsTest`; `M/theme/ThemeFile.java`: one file per theme | `ambience` is accepted but no code reads it; `tints` holds only the 32 registers |
| T2 | partial | Original stages: `ThemeConverterTest#testThemes`, `ThemeScreensTest#testScreens`, `StageScreensTest#testScreens`. Dusk: `R/worlds/custom/theme/dusk.json`, `DuskStageTest#testTheme` | Day, dawn and cold do not exist |
| T3 | partial (later batch) | `editor/.../DuskTheme.java` runs the engine `ThemeGenerator` with 4 bits (4,096 colours); `DuskStageTest#testTheme`, `#testColors`; the colours of the file can be edited | Every choice is a constant of the dusk: no input of hour, warm or cold, contrast; no screen or command of the editor; no check of "one colour change per line" |
| T4 | missing (later batch) | No fade between themes in `M/`; the engine has `ThemeFade` (format `lionengine.theme`, not the one of the game) | All |
| T5 | partial (later batch) | Data: `StoryFileTest` (`cut`, `fade`, `seamless` read). `seamless` is used for the boss parts only (`BossLinks.java:78`, `BossLinksTest`, `BossSwitchTest`) | `cut` and `fade` are read by no code: every normal link loads the next stage in the same way. No next stage loaded before |

#### Part of a theme

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| Sky | partial | `ThemeSky.java`, `ThemePartsTest#testSky`, `CopperTest#testSky` | A stop keeps its colour to the next one: the lines between are not interpolated by the game. Only the generator writes many stops (one per 8 lines) |
| Gradation | done | `ThemeList.java`, `ThemePartsTest#testLists`, `CopperTest#testForeground` | By step at the given lines, as the original |
| Tint by group | missing | `ThemeParts.palette` reads one palette of 32 registers | No separate tint of background, foreground, enemies |
| Layers | partial | `ThemePartsTest#testLayers`, `CopperTest#testSpans`, `EffectsTest#testCounters`, `StageParallaxTest#testSides`, `RideLayersTest` | No free speed on y for a layer: `ThemeScroll` is horizontal, the vertical place comes from the anchor and its horizon |
| 2.5D ground | done | `ThemeGround.java`, `ThemePartsTest#testGround`, `StageParallaxTest#testGround` | Set by a list of one period per line, not by "far speed, near speed, stretch" |
| Water or lava | partial | `ThemeWater.java`, `ThemePartsTest#testWaterAndLight`, `WaterLevelTest`, `WaterWobbleTest`, `StagePictureTest#testWater` | Level, colours, wave height (`shift`) and ripple on or off are set; the period of the wave is fixed in the code (`steps` is only the time of each wave picture) |
| Light source | done | `ThemeLight.java`, `StageLightTest#testPlace`, `StagePictureTest#testLight`: picture, place, colours from the sky | Only the moon exists as a picture |
| Ambience | missing | `ThemeFile.java:95`: member accepted, no reader outside `ThemeFileTest` | Particles and music. The music is in the rules of `stage.json` |

### 8 Worlds

| Id | Status | Proof (test or code, with path) | What is missing |
|---|---|---|---|
| W1 | done | `WorldFileTest`, `StageFileTest`; `EditorTest#testPlaytestDusk` plays a stage of the folder `custom`, no code names it in `game` | Three rules still depend on a world number in the code: `PlayDrawing.java:66` (no blink in 6), `ActorSprites.getFlashRegister` (register of the flash), `PlayCheats.STAGES` (list of the cheat). A world above 8 takes the defaults |
| W2 | partial | A story is `stories/<name>/story.json`: `StoryFileTest`, `StoryRunTest#testStory`; `options.story` -> `StorySaves.java:139` -> the play; saves by story: `SavesTest` | Only `stories/lionheart` exists; `MenuModel.STORIES` is a constant of one name and no menu row chooses a story |
| W3 | missing (planned G25) | Music only: `original/music/underworld.mus`, `R/music/underworld.sa` in `music.json`, header repaired by `SoundConverter` (`SoundConverterTest#testModuleHeader`, `#testModulesDecoded`), listed in the gallery | World folder, stages, actors, story. `Tracks` has no case for this music |
| W4 | missing (planned G26) | Reference data only: `docs/reference/formats/cave3-colors.tsv`, `cave3-sprites.tsv`, `cave3-map.tsv` | No converter reads them; no level, theme or stage |
| Pictures and sounds used | done (today) | `original/provenance.json` lists `replay.bin` from the old remake; `R/strings/provenance.json` the translations; accents are drawn (`convert/.../Accents.java`), no SC68 file. Check: `scripts/check-assets.py` (every asset has an entry) | The list is spread over two files: the translations are not in `original/provenance.json`. `docs/reference/README.md` still lists swimming pictures and letters with accents that were not taken |

#### Options, end to end

| Option | In `save.Options` and `options.json` | Read by | Changes | Menu | Chain stops at |
|---|---|---|---|---|---|
| `view` | yes | `Game.frame` | size of the frame at start | no | menu |
| `originalFlicker` | yes | `PlayServices.pictureOptions` | sky and waves one step out of two | no | menu; no 50 Hz condition |
| `originalHalfRate` | yes | `PlayServices.pictureOptions` | part of the step drawn in 6-1 and 6-e | no | menu |
| `filter` | yes | `Game.display(options)` | filters asked to the platform, at start | no | menu |
| `wholeScaling` | yes | `Game.display(options)` | whole multiples, at start | no | menu |
| `swordLevel` | yes | **nobody** | nothing | no | the file |
| `language` | yes | start of the game (texts) | texts | no | menu |
| `musicVolume`, `effectsVolume` | yes | `Startup.java:96` | volumes | no | menu |
| `story` | yes | `StorySaves`, `MenuModel` | story played | no | menu; one story only |

docs/game.md ("New menu type", owner 2026-12-20) records that these options wait for a new kind of menu, to be defined by the owner. The missing menu rows are therefore a known open decision, not an oversight.

### What is done with each gap

State after this run. "Owner" is a decision listed in "For the owner"; a batch number is a batch of [game-6-more.md](game-6-more.md).

| Row | Gap on a439121 | After this run |
|---|---|---|
| G1, W1 | Eight rules chosen by the number of the world | Done (R5): members of the theme, stage and story files |
| G5 | Eight places written for one player | G29 |
| G6 | The emulator check sends no touch: "playable" on Android is not checked | Done (R8): the check taps a row of the launcher menu, which must take the cursor |
| G7 | The game reads its packaged resources only: a file cannot be replaced without a build | Owner, then G36 |
| G8 | The debug view shows the state of the hero and the hit points only | G31 |
| Enemies, bosses | No route plays a hard level; every aim was 24 pixels too high | Aim done (R4). Hard levels loaded and played 200 steps (R1), walked in the story (R7); their routes: G33 |
| Picture | No reference screen for 5-1, 7-2 and the boss parts | For the reference repository |
| P1 | Hard and lionhard played the normal level of six stages | Done (R1) |
| P3 | The checkpoints of the hard levels keep the order x then y | G33 |
| P4, P5 | No screen for the assisted jump and the keys | Done by the launcher menu (#414): rows of its controls and keys panels. Left: the keys of a second player, the buttons of a gamepad |
| P7 | The row asked for a swimming state and pictures that do not exist | Row rewritten as the owner decided on 2026-12-18 |
| P9 | The sparks of the laser never made | Done (R2) |
| P10 | The flash of the scenery by the lantern of 6-e, the palette 6 of boss 7 | G36 |
| P11, B2 | Ground, lava and water hurt and killed after a victory | Done (R2) |
| P13 | The key I (alternating sky) has no action | Done (R8): the action `SKY`, active without the cheat mode as game-loop.md has it |
| B9, B12, B13 | Fixed without a test | Done (R2): a test each |
| V2 | The wide view never drawn for 5-1, 7-2 and the boss parts | Done (R8): `view.WideStagesTest`. 7-2 shows 16 black columns at its left: owner |
| V4 | No row; the 50 Hz condition read the frame rate cap, always true | Row done by the launcher menu. Condition: done (R8), by the refresh rate of the display |
| V5, V7 | No row for the 25 pictures and the filters | Done by the launcher menu (display panel) |
| Clouds, world 2 on 240 lines | Drawn, not tested | Done (R8): `StageViewsTest#testSkyAboveClouds`, `#testWorld2FullHeight` |
| S1 | The option `swordLevel` is read by nothing | Owner (its look), then G35 |
| S2 | No new page | Done by the launcher menu (#414). Left: the info page of the options of the original |
| S6 | One centred voice: no overlap, no softer stereo, the unused effects not played | Owner, then G35 |
| S7 | A continue loaded the stage again | Done (R6). Open: the used checkpoints (owner) |
| P2 | (found by R6) Nothing resumes a saved story once the game was left | Owner |
| T1 to T4 | `ambience` read by nothing, tints by group, three themes, the generator inputs, the fade | G32 |
| T5 | `cut` and `fade` of a link read by nothing | G30 |
| W2 | One story, no row to choose | Done by the launcher menu: `stories/stories.json`, the story set row |
| W3, W4 | Planned | G25, G26 |

## Code

Read on a439121 by four passes (rules of [game.md](../game.md) and [architecture.md](../architecture.md), dead code, numbers,
long files, doubles), with SonarCloud for the measures: 56,996 lines of code, 0 open issue, coverage 93.0 %, 1.1 % of duplicated
lines (1,231 lines in 37 blocks), no TODO or FIXME.

### Faults found by reading the code

| Finding | Where | Done |
|---|---|---|
| Hard and lionhard played the normal level and objects of 1-2, 1-3, 3-3, 4-1, 7-1 and 8-1: nothing read their `hard.json` | `stage.StageFile`, `scene.StageLevel` | R1 |
| Every actor that aims at the hero aimed 24 pixels too high: `heroY` returned the middle of his box, the specs mean his feet. Hidden by the test fixture, whose hero had no size | 10 of the 14 `Units`, `boss.weakpoint.WeakPoint`, `NeckHead` | R4 |
| After a victory the ground, the lava and the water still hurt and killed (P11, B2); a hero dying when the boss fell lost a life | `fight.FightRules`, `hero.HeroSystem`, `scene.BossSwitch` | R2 |
| In the last step of a death, an enemy touching the hero took a second life | `fight.FightRules` | R2 |
| The sparks of the laser were never made (P9): `LaserDust` written and tested, created by nothing | `actor.gunner.Laser` | R2 |
| `Math.sin` cut to an integer in the state of a play: the result may differ between a desktop JVM and Android | `chain`, `scroller`, `part.PassivePart`, `boss.brood.BroodTrunk` | R3: `core.Sine` on `StrictMath` (no entry differed on the JVM of the build) |
| The hit points of boss 1 are forgotten when the hero dies between its last hit and its death (a negative count reads as "none kept") | `actor.boss.BossPart.keep`, `BroodBoss` | R8: a boss beaten is kept at 0 |
| The flash of the scenery when the lantern of the metal dragon is hit is computed and never drawn | `boss.weakpoint.DragonFight.isFlashColors` | G36 |
| The option `swordLevel` is saved and read by nothing (S1) | `save.Options` | Owner: its look |

### Rules of the code

| Rule | State on a439121 | Done |
|---|---|---|
| 1, 4: one logic of 50 steps, the drawing only interpolates | Kept. One place in the gallery eased a camera per picture (`gallery.LevelView`) | R9: the camera moves in the update |
| 2: no name of a world or a stage in the code | 8 places decide by the number of the world: the register of the hit flash (`view.ActorSprites`), no blink in world 6 (`scene.PlayDrawing`), the jingle of a boss defeat, the music of boss 4 and of the amulet (`sound.Tracks`, `scene.BossSwitch`), the 14 stages of the cheat keys (`scene.PlayCheats`), the music guessed from the name of a theme file (`scene.PlaySetup`), the names of the volcano for a fight in place | R5: members of the theme, stage and story files |
| 3: no global hero, inputs by player, one camera per view, seeded random | Kept: no static field that changes, no `java.util.Random`, no clock in a play, no raw key in a rule. With one player (`Game.PLAYERS`) eight places would be wrong with two: one `Flight` and one `DragonFight` for all, the dragon follows the nearest hero and not its rider, the story keeps the stock of the first player and gives it to all | G29 (co-op): the rule of several players is the owner's |
| 5: converted files never edited | Kept: `convert all --check` reports 0 difference on 1,083 files | - |
| 6: what the engine lacks goes to the engine | Kept; the launcher menu reported lionengine#1408 | - |
| 7: the old game is never a reference | Kept | - |
| Packages ([architecture.md](../architecture.md)) | 35 imports broke the table: 18 through four classes of state kept in behaviour packages, the others through calls the table did not name | R3: `WaterLine`, `ShotField`, `LevelHeight`, `HeroLook`, `ShotParams` in `actor`, the table says what is called. Left: `fight.Fights` names four actor types |
| Private places of the source of the original in the code | Javadoc comments cite ranges of line numbers or `lion.s`, which [reference/README.md](../reference/README.md) forbids | R9: 105 places removed, the spec and its section kept. Left: 20 lines in the files of #413 and #414 (G36) |

### Doubles, dead code, long files

| Finding | Done |
|---|---|
| 14 classes `Units`, 2,602 lines of the same helpers | R3: `actor.ActorUnits`; the main sources lose 1,800 lines |
| The table of the sine written four times | R3: `core.Sine` |
| Planned factories of the actors, while every behaviour is written | R3 |
| 68 members that nothing references, 20 comments that describe the plan of the first batches | R9: 44 methods, 7 constants and 5 fields removed, the comments of 9 files rewritten. Left: 17 members and 2 comments in the files of #413 and #414 (`menu`, `save`, `cinematic`, `scene.Game`) |
| The generator of the original twice (`BossRandom`, `ProgramRandom`), the 12 bit colour to 8 bits five times, three readers of a table and seven writers of a provenance in the converters | R9 for the converters (`convert.Tables`, `convert.Provenance`, the converted files unchanged). The generator and the colours touch the files of #413: G36 |
| 27 main sources over 600 lines; the longest: `view.StagePicture` 1,203, `boss.phased.PhasedBoss` 1,125, `scene.BossSwitch` 1,027. The splits that cost least: `HuntingClimber` (head and ball), `FightRules` (hits taken, strokes), `BossSwitch` (cage, victory, creation), `StagePicture` (ground, layers) | G36. The names of the 12 splits are in that batch |
| 1,482 numeric constants: 109 name their origin, 1,151 rely on the Javadoc of their class, 191 have a file name only, 31 nothing (most in the cinematic scripts) | G36; rule 4 of game.md now says that the class may carry the origin |
| The 20 playtests are shipped in the packages; the game never reads them | Kept: the editor and the tests read them from the resources of the game |

## The two features that joined: launcher menu, dynamic effects

Both were written by their own sessions while this review ran (on main since 2026-12-22): the dynamic effects of the intro
(requirement S8, pull request #413) and the launcher menu (S9, #414, which contains #413). This run is merged on top of #414, so
what it reviewed and tested is the game with both. Each has its spec, written from its code and kept apart from the specs of the
original: [remake/launcher.md](../remake/launcher.md) and [remake/cinematic-effects.md](../remake/cinematic-effects.md).

### Launcher menu

Read at 6099811; nine remarks were sent to its session, which fixed seven the same night (c970b0c): the system cursor hidden over
the menu, the quit that did not write the options, the hints of the rows that are not enabled, a saved story set or difficulty
that no longer exists, the wait for a key that no tap could end, the tune of the sound test that played on, the extro of a stage
mode that left for the main menu. Left:

| Remark | Where | Done |
|---|---|---|
| The row "Original flicker" is always offered: the condition reads the frame rate cap of the launch, 0 on both launchers, never the rate of the display (V4) | `scene.MenuScenes` | Done (R8): the refresh rate of the display, 50 Hz or a multiple of it |
| The back key of Android is bound to no action: it closes the game from any panel | `input.Actions.createDefaultBindings` | Done (R8): bound to the back action |
| In a speedrun the pauses count in the time | `scene.PlayScene` | Open point of #414 |
| A key of the cheat mode or F12 can be given to an action; the key then does both | `menu.LauncherPage` | Owner |
| No row for the keys of a second player, the buttons of a gamepad, `swordLevel`; no clock on the screen and no best time in a speedrun; the custom story set shows the intro and the extro of the original | | Open points of #414 |

### Dynamic effects of the cinematics

Read at 46e45ef. None of these is a fault of the play; they are for the owner and the session of #413, which waits for a look at
the strength of the effects.

| Remark | Where |
|---|---|
| `LIGHT` = 9 never acts: the flame is 14.3 pixels at most, so 9 times its size stays under `HALL_LIGHT` = 130 at every pass; the test repeats the same `max` | `cinematic.SceneEffects.addHall` |
| A gust never reaches its percent: the shape peaks at 0.84 for the gust of 100 % and at 0.51 for the one of 60 % | `SceneEffects.gust` |
| The blocks of the fog and the dither of the fog and of the glow are aligned on the frame, not on the screen of 320 of the cinematic: in a frame of 426 the patterns differ from those of a frame of 320; only the rays are tested in both widths | `effect.HazeCpu`, `CandleCpu` and their shaders |
| After a press the script stops and the clock goes on: the dust of the gate hangs still in the air while it fades, rays, flame, fog and streaks keep moving | `CinematicPlayer.step` |
| The sway of the flame does not depend on the strength: it is not "as strong as the screen is lit", only its light and its glow are | `effect.CandleCpu` |
| A wrong count of numbers of an effect, or a misspelt name, is ignored without an error | `SceneEffects`, `CinematicFile` |
| The six shaders are registered at every start, also with the option off and on the original display: a shader refused by a renderer would concern every player | `scene.Startup` |
| The two versions are said to be within 2 units per channel: the test also allows 9 pixels of 19,200 beyond, runs by hand only, and never in a part of the frame as the game does | `desktop.EffectsParityTest` |

## Release candidate

| Point | State |
|---|---|
| Packages | Made by the long build: `LionheartRemake-Windows` and `LionheartRemake-Linux` (the application with its own Java runtime, about 62 MB each), `LionheartRemake-Android` (debug APK and unsigned release bundle, 10 MB). Present on the long builds of main and of #413 and #414; this pull request changes `game/pom.xml` and `android/build.gradle.kts` (the module `lionengine-edit`), so its build is the long one too |
| Notes | [release-notes.md](../release-notes.md): what is in the candidate, the packages, the controls, what differs from the original on purpose, the known gaps |
| `provenance.json` | Complete: `scripts/check-assets.py --require-editor` finds every asset in a provenance file (1,331 files, 0 problem); `convert all --check` finds the 1,085 converted files equal to their converters. What comes from the old remake is listed: `original/provenance.json` (`replay.bin`) and `strings/provenance.json` (the translations) |
| Names of the authors of the original | In the game: the intro names Thalion and five authors, the credits of both endings name them all (`cinematics/extro/credits.json`, the 198 lines of the original). In the README: section "Credits", added by this run |
| README | Said that the first scene was a black screen: corrected. Credits added |
| Version | 2.0.0-SNAPSHOT in the poms and the Android build; a release sets the version and its tag: the decision of the owner |
| Display check | Desktop under Xvfb, 1280 x 800: the launcher menu, its display panel (the row "Original flicker" not enabled on a display that is not at 50 Hz), Start game, the introduction skipped by a press, the main menu, the loading picture of 1-1 and the play, in the wide view and on the original display (`--original`: a window of 640 x 480, the view and the dynamic effects not enabled, the play in 280 x 208 at its place) |
| Android | `./android/gradlew -p android assembleDebug lintDebug` and `scripts/check-apk.py` pass (APK of 9.5 MB). On the emulator (API 26, software) `scripts/check-android.py` passes once the dialog "System UI isn't responding" of the emulator is closed: the launcher menu at launch and after a resume (2340 x 1080), and the tap on the difficulty row, which takes the cursor |
| Not in the candidate | A gamepad on the desktop (G34): the launcher reads the keyboard and the mouse only. The owner decides whether the candidate waits for it |

## For the owner

Decisions that the review could not take. Each has the choice taken meanwhile. Owner, 2026-12-22: the choice taken meanwhile
stands for each row; a proposal named in a row is not built by that.

| Decision | Choice taken meanwhile |
|---|---|
| **A saved story is resumed by nothing.** Start game forgets the save (P2, 2026-12-21) and, since S7 is done, a continue keeps the stage alive and reads no save. The progress is written at each stage and checkpoint and read by no screen | Nothing added. Proposal: a row "Continue" on the first panel of the launcher menu, shown when the story set and the difficulty chosen have a save |
| **Used checkpoints after a continue** (S7): the original keeps them used and searches the start again | The restart is the start of the stage and every checkpoint counts again |
| **A hero already dying when the boss falls** (B2) | He gets his life back, restarts, and the victory goes on |
| **Sound** (S6): overlap of the effects, softer stereo, "the three unused effects" (the specs list twelve with a sample that are never asked; no document names the three) | One centred voice, as the original (docs/game.md, "Sounds of the remake") |
| **Sword level in the panel** (S1): the option is saved, its look is not defined | Not drawn |
| **Files replaced without a build** (G7): the game reads its packaged resources only | Nothing. Proposal: a data folder beside the application, read first |
| **Gamepad on the desktop**: not wired; does the release candidate wait for it (G34)? | Not in this run: it cannot be tried without a pad |
| **Several players** (G5, G29): the stock of the story, the game over and the restart of all, one flight and one dragon fight for all | One player (`Game.PLAYERS`) |
| **The same play at each start**: every play starts from the same seed | Kept: the recorded routes need it |
| **Wide view of 7-2**: 16 black columns at its left, since the first tile column of its map of 432 pixels is blank (V2) | Shown as it is, and tested so |
| **Lantern of 6-e**: in the route found again, three of its four hits are struck from the dragon | Kept; to compare with the recording of 6_e |
| **The effects and the launcher** (#413, #414): the strength of the fog and the dust, the look of the menu, the texts of five languages | Theirs to show; this run only reviewed and specified them |
| **Merges**: #413, then #414, then this pull request, which contained both | #413 and #414 merged on main on 2026-12-22 on the ask of the owner; main was then merged here without a change of this tree, and this pull request holds the review and what followed |

## For the reference repository

| Point | Question or correction |
|---|---|
| hero.md, "State", `heroY` | Say once, for every spec that aims at the hero, that `heroY` is the line of his feet (of his hands when he hangs): the remake had read it as the middle of his body in ten families of objects |
| Reference screens | `original/screens` has no first screen for 5-1, 7-2, 1-e, 5-e and 6-e: the picture of these stages is compared with no reference |
| objects-castle-flight.md, "101 Laterne" | Can the lantern be hit from the saddle of the dragon, or only from the deck? The route of 6-e strikes it from both |
| bosses.md, boss 1 | Between its last hit and its death at the end of its attack, what does a death of the hero do to its hit points? The remake keeps them at 0 |
| game-loop.md, "Game over and continue" | After a YES the start is searched again while the used revive points stay used: confirm that the hero then restarts at the start of the stage with the passed points gone |
| docs/reference/README.md, "What is taken from the old remake" | The swimming pictures and the letters with accents are listed and were not taken (the old remake has no swimming picture; the accents are drawn by the converter) |
| docs/reference/README.md, "What is taken from the old remake" (G25) | The list lacks `sprite/pic7.png`, the picture shown before the first stage of the Underworld, and the other files of the old remake now copied to `original/underworld/` (57 files, listed in `original/provenance.json`) |
| audio.md | Which three of the twelve effects with a sample that are never asked does requirement S6 mean |
