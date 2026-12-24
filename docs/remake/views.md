# The larger views: what 320 x 240 and the wide view change

Status: inventory of every effect of the two changes of requirement V1 (the base view of 320 x 240 instead of the 280 x 208 of the
original, and the wide view, 240 lines and 320 to 426 columns, V2), on the drawing and on the play. Each point has its state: DONE
(decided and working, with the class and the test that prove it; a default that the owner has not confirmed is DONE and listed in
[To be defined](#to-be-defined-by-the-owner)), IN PROGRESS, DECIDED BUT NOT VERIFIED, or OPEN (a bug or no decision), with a fix
proposed that keeps the view of the original identical.

## Scope

Covered: the frame of each scene in the three views, the picture of a stage and what it shows beyond the picture of the original,
the camera, the actors created, removed and heard by the view, the rules tied to the screen of the original, and whether the
simulation depends on the view. The views themselves are [decision 0003](../decisions/0003-views-and-borders.md) and the rows
"Small rules", "Layers of a larger view" and "Playtests and the size of the view" of [game.md](../game.md). The camera of the
original is camera-display.md, "Camera, horizontal" and "Camera, vertical"; its windows of the objects objects.md, "Windows".

Package: `view` (`ViewMode`, `ViewSize`, `PlayerView`, `StageCamera`, `StagePicture`, `Copper`), with `actor` (`ActorSpawn`,
`shooter.Shot`, the objects of `scroller`), `scene` and `panel`.

## Constants and tables

| Constant | Value | Use |
|---|---|---|
| `PlayerView.ORIGINAL_WIDTH`, `ORIGINAL_HEIGHT` | 280, 208 | The picture of the original |
| `PlayerView.HERO_X`, `HERO_Y` | 150, 152 | The anchor of requirement V3: the same proportion of a larger view |
| `StageCamera.MARGIN_TWO`, `MARGIN_ONE` | 24, 20 | First column of the map shown by the original, with two playfields or one |
| `StageCamera.TOP` | 16 | First line of the map shown by the original, below `screenY` |
| `StageCamera.RIGHT`, `BOTTOM` | 304, 224 | Right and lower limits of `screenX`, `screenY`: the original shows the map up to its last column (margin 24) or 4 columns before it (margin 20), and up to its last line |
| `ActorSpawn.CREATION`, `REMOVAL` | 16, 64 | Margins of the creation and of the removal around the view of each camera |

Columns and lines a larger view shows around the picture of the original, the hero at his anchor, from
`StageCamera.getShiftX/Y` (`floor(150 x width / 280) - 150`, `floor(heroCenter x 240 / 208) - heroCenter`, `heroCenter` 152):

| View | Left | Right | Above | Below |
|---|---|---|---|---|
| Original, 280 x 208 | 0 | 0 | 0 | 0 |
| Base, 320 x 240 | 21 | 19 | 23 | 9 |
| Wide, 384 x 240 (16:10) | 55 | 49 | 23 | 9 |
| Wide, 426 x 240 (16:9) | 78 | 68 | 23 | 9 |

## Rendering

| Point | What the larger views change | State | Where (class, test) | Fix proposed |
|---|---|---|---|---|
| Frame and scaling | The logical frame is 280 x 208, 320 x 240 or 240 lines as wide as the screen within 320 to 426, scaled by the engine `FIT`, black borders beyond | DONE | `view.ViewMode`, `ViewSize.SCALING`; `ViewModeTest` (`testWide`, `testDesktops`, `testPhones`, `testAnyWindow`), `GameTest` | |
| Original display (`--original`) | The play draws its 280 x 208 where the Amiga placed it in a frame of 320 x 240 | DONE | `view.OriginalScreen`; `OriginalDisplayTest` | |
| Panel | Hearts and crystals at the left, amulet, face and lives follow the right edge | DONE | `panel.PanelLayout.of`; `PanelTest.testThreeViews` | |
| Prompts, pause, speedrun clock, training hints | Placed by the width of the view | DONE | `PanelTest.testPrompts`, `PlayPauseTest`, `SpeedrunDrawingTest`, `TrainingTextsTest` (280, 320 and 426 wide) | |
| Launcher menu | A box of at most 620 x 448 in the doubled frame | DONE | `menu.LauncherLayout`; `LauncherPanelsTest`, `LauncherLayoutTest` | |
| Intro, extro, menus of the original in the base and wide views | The screen of 320 is centred, black at its sides in a wider frame | DONE | [cinematic-effects.md](cinematic-effects.md), "On the frame"; `ExtroSceneTest` | |
| Intro, extro, menus of the original, game over, continue in the original view | Every scene other than the play gets the frame of 320 x 240 of the original display (`MenuScenes.getSceneSize`, `OriginalScreen.FRAME`), the menus twice it (640 x 480), the play its 280 x 208: each scene asks for its frame when it starts (menus, cinematics) and the play before it draws (`PlayScene.resizeFrame`), so it gets its frame back after the continue shown over it; a screen smaller than 640 x 480 gives the menus 320 x 240 (`MenuFrame.ask`). [Decision](#decisions) | DONE | `scene.MenuScenes`, `scene.FrameSwitch`, `scene.PlayScene`, `scene.CinematicScene`, `menu.MenuFrame`; `OriginalViewFramesTest` (intro, main menu, game over, continue then the play, extro, a small screen), `LauncherFlowTest.testView` | |
| Loading pictures | The window of 320 x 240 is centred; in the original view the loading picture gets the frame of 320 x 240, whole with its story text (lines 190 to 240), and the play its 280 x 208 once the picture is left. [Decision](#decisions) | DONE | `panel.LoadingPicture`, `scene.PlayScene`; game.md, "Loading window"; `OriginalViewFramesTest.testContinueYes` | |
| Skies above the picture of the original | Anchored on their bottom (owner): the bottom of the map is drawn as in the original, the lines above show the colour behind; a list that ends on black repeats the colour before it in the taller views (owner) | DONE | `StagePicture.getBottomRow`, `theme.ThemeSky.colorWithoutEnd`, `Copper.computeSky`; `WideLayersTest.testBottomRow`, `ThemeSkyTest`, `StageViewsTest.testSkyAboveClouds` | |
| Layers across a wider view | They repeat by whole periods of their wrap, without the seam of a picture wider than 280 (the mountains of 4-1) | DONE | `StagePicture.getLayerRepeat`; `WideLayersTest.testLayerRepeat`, `testPicturesRepeatByWrap`, `testLavaMountains` | |
| Layers anchored on the top (stars of 4-1) | The anchor `top` is the first line of the view | DONE | `Copper.anchor`; `WideLayersTest.testLavaStarsOnHorizon` | |
| Layers at a side or the bottom of the map | They follow the view as shown, not the camera of the original | DONE | `StageCamera.getOriginX/Y`; `StageViewsTest.testViews` (the picture of the original found inside the larger view) | |
| Moon | Its middle stays 45 columns right of the middle of the view | DONE | `StagePicture.getLightX`; `StageLightTest` | |
| World 2 on lines 192 to 239 | The original draws 192 lines; the map fills the 240 | DONE | `StageViewsTest.testWorld2FullHeight` | |
| Ride of worlds 5 and 6: split playfields, ground, foreground | Drawn across the width and down to the last line | DONE | `StagePicture` ride layers; `StageParallaxTest` (`testSides`, `testBottom`, `testGround`), `RideLayersTest`, `WideStagesTest` (5-1, 5-e, 6-e) | |
| Ground strip of the first boss | The original stops it at line 209; it goes down to the last line | DONE | `WideStagesTest` (1-e); frame of 1-e at 426 x 240 drawn and read | |
| Map lower than the view (u-e, 208 lines) | The lines under the map | DONE | `UnderworldBossFramesTest` (the lines from 208) | |
| Water: line, waves, half background | Waves repeated over the drawn width, the line and the half background to the last line | DONE | `StagePicture.renderWaves`, `renderHalfBackground`; `WaterLevelTest`, `StagePictureTest` | |
| Wobble under the water | More than 24 groups of 8 lines when the view is taller than 192 lines | DONE | `view.WaterWobble`; `WaterWobbleTest`; game.md, "Water and line colours of the sprites" | |
| Actors at the edges of the view | Created 16 pixels outside the view of each size, removed 64 outside: no actor appears or vanishes inside any view | DONE | `actor.ActorSpawn`; `ActorSpawnTest.testCreationWindow`, `testRemovalWindows` | The price is the play that depends on the view: Gameplay, "Actors created and removed by the view" |
| Objects tied to the screen of the original (world 6) | They count from `screenX`, not from the view, so in the wide view some vanish or appear inside it: `AimingFlyer` removed 50 left of `screenX` (7 columns inside a view of 426, whose left is `screenX - 58`), `MagicFire` 32 left (26 inside), `CrossingFlyer` enters from `screenX - 64` (6 columns left of the view, its picture wider); `GrenadeThrower` stands again at `screenX + 304`, inside the view (right edge `screenX + 368`). Seen in the code, not drawn | OPEN | `actor.scroller.ScreenUnits`, `AimingFlyer`, `MagicFire`, `CrossingFlyer`, `thrower.GrenadeThrower` | Same rule as the fire balls of 7-1 below once it is chosen: the limits counted from the edges of the view drawn, or the play unchanged and the objects hidden past the edge of the picture of the original. Owner: yes (the first changes the play by the view). Small |
| Fire balls of the dragon in 7-1, the hero on the dragon | The balls vanish at `screenX + 280`, before the right edge of a wider view; the hurt hero does not blink on the dragon | IN PROGRESS | `actor.scroller.MountFireBall` (`RIGHT`) | Being fixed |
| Beam of the metal dragon (6-e) | Its picture of 288 starts at `screenX + 16` at most, so alone it would end 64 columns before the right edge of a view of 426 and start 74 inside its left: the original's beam crosses the whole picture. In a wider view the drawing repeats the middle of the picture (slices of 256 columns from its column 16, the pattern repeating every 16) left of it to the left edge of the view, and right of it to the right edge or to the head (2 columns left of it, `HeadBeam.getReach`); the view of the original gets no slice, its picture already covers it; the box stays the 288 x 11 of the picture | DONE | `view.WideBeam`, `actor.boss.weakpoint.HeadBeam`; `WideBeamTest` (280, 320, 384, 426 wide, a drawing with the sheet of the game), `MetalDragonTest.testBeamReach` (reach, box) | |
| Edges of the map beyond the picture of the original | See Gameplay, "Left, top and right clamp of the view" (the blank column of 1-3, 2-1, 7-2) | OPEN | | |
| Map narrower than the wide view: 7-2 (432) | 16 black columns at the left of the view of 426 (its first tile column is blank) | OPEN | `WideStagesTest` (7-2, 16) | Owner: yes, already asked (accept, fill the column, or a narrower view in this stage) |
| Touch controls | Placed in the frame of the view | DONE | `scene.PlayTouch.split`; `TouchControlsTest` | |
| Debug view | Drawn in the viewport of each view: the state of each hero below the panel, broken between words into lines that fit the view (one line of it was 40 columns too wide for 320 and cut at the right edge, and crossed the middle with two players), the hit points of the actors kept inside the view | DONE | `debug.DebugView`; `PlaySceneTest.testDebugInEachView` (original, base and wide views, one and two players) | |
| Screens of the original | Compared at 280 x 208, and the picture of the original found inside the base and wide views | DONE | `StageScreensTest`, `ScreenshotsTest`, `StageViewsTest.testViews` | |
| Flicker of the original and 25 pictures of the flight | Part of the option "Original game", no options of their own. [Decision](#decisions) | DONE | `view.PictureOptions`, `scene.PlayServices.pictureOptions`; `PictureOptionsTest`, `MenuScenesTest.testFlicker`, `FlickerCoverageTest` | |

## Gameplay

| Point | What the larger views change | State | Where (class, test) | Fix proposed |
|---|---|---|---|---|
| Camera of the logic | `screenX`, `screenY`, the dead zone, the vertical window, the forced scrolling, the flight and the limits are in the numbers of the original whatever the view; the view is placed from them | DONE | `view.StageCamera.step`; `StageCameraTest` (`testLimits`, `testDeadZone`, `testVertical`, `testForced`, `testFlightFree`, `testFlightVertical`) | |
| Anchor of the hero (V3) | 150 of 280 and the hero line of 208 become the same proportion of the view | DONE | `PlayerView.getAnchorX/Y`, `StageCamera.getShiftX/Y`, `place`; `PlayerViewTest.testProportions`, `StageCameraTest.testOrigin` | |
| Start of a stage | The same `screenX`, `screenY` in every view (measured on every stage); the view kept inside the map | DONE | `StageCamera.startAtHero`; frames of the start of every stage at 280, 320 and 426 drawn | |
| Left, top and right clamp of the view | The view is kept inside the map only: from column 0 and line 0. The original never shows the columns left of the margin (20 or 24) nor the 16 first lines, since `screenX` and `screenY` are never negative, and with one playfield not the last 4 columns. A larger view at the left of a map shows those columns: 21 in the base view, 20 or 24 in the wide one, so the hero leaves his anchor late; at the top the 16 first lines. Most first columns are blank tiles: 1-3 (the swamp; owner: "at least 16 px of blank view at the left of the map", confirmed by a frame at 426 x 240, the sky seen through the wall of the start), 2-1 (16 black columns at the start in the wide view), 7-2 (16 black columns in the base view too), 1-e, 5-e, 6-e, d-e. A bug of every stage | OPEN | `StageCamera.place` (`low` is 0 without a left limit, the top 0); frames of the left edge of every stage at 280, 320 and 426 | In `place`, the view starts at the column `margin` at the earliest (as with a left limit, `low = leftLimit + margin` with a limit of 0), at the line `TOP` at the earliest, and ends at the last column of the original at the latest (`mapWidth - RIGHT + margin + 280`); the original view is unchanged, since its left is `screenX + margin` and its top `screenY + 16`. A map too small for it keeps the clamp of today (7-2 in the wide view: 412 columns from its margin). Update `StageCameraTest`, `WideStagesTest` (7-2), `StageViewsTest`. Owner: no. Small |
| Boss arenas | A wider view starts at the left limit plus the margin, never left of the arena | DONE | `StageCamera.place`, `setLeftLimit`; `StageCameraTest.testLeftLimit` | |
| Earthquake | The view kept in the map, moved, kept again: a taller view at the bottom still shakes upwards | DONE | `StageCamera.place`; `StageCameraTest.testEarthquakeAtBottom` | |
| Forced scrolling (5-1, 6-1, 6-e, boss zones) | The hero is held between `screenX + 20` and `screenX + 230`: at the left edge of the picture of the original, but 74 to 78 columns inside a view of 426 (17 to 21 in the base view), and 142 columns before its right edge: an unseen wall inside the view | OPEN | `StageCamera.holdHero` (`FORCED_LEFT`, `FORCED_RIGHT`) | Keep the play (the wall of the original) and say so, or hold the hero by the edges of the view (the play then depends on the view). Owner: yes. Small |
| 7-1 in the wider views | The camera does not scroll in the first seconds | IN PROGRESS | `scene.PlayCameras`, `StageCamera` | Being fixed |
| What the player sees | 21 to 78 more columns behind, 19 to 68 ahead, 23 lines above, 9 below: the enemies are seen earlier | DONE | Requirement V3; table "Columns and lines" above | |
| Actors created and removed by the view | Creation 16 pixels and removal 64 around the view of each camera (`Simulation.getView`, the camera of the view drawn), and in the step before for a fast view: a wider view creates enemies earlier and keeps them longer, so they act earlier, shoot and fall in other steps. The play depends on the view, and on the ratio of the screen in the wide view (320 to 426). Replayed headless at 280 x 208, 320 x 240 and 426 x 240: the 27 playtests are recorded at 320 x 240; started from the beginning of their stage, 19 end otherwise in both other views (a game over or another place, 16 of them ending their stage at 320 x 240), 1 (7-1) in the original view only, 7 the same in the three views (1-e, 7-2, d-e, u-e, dusk, meet-1, training). Even the original view does not use the windows of the original (objects.md, "Windows": creation from `camX - 16` to `camX + 352`, 336 x 224 inner), but the view plus 16 | OPEN | `actor.ActorSpawn` (`touchesView`, `touchedBefore`, `isFar`); game.md, "Playtests and the size of the view" | (a) A fixed window of the logic in every view, wide enough for the widest view: the 426 x 240 at the anchor, given by `PlayCameras` to `ActorSpawn` and `Shot` instead of the cameras of the views: the same play everywhere, no actor appearing inside any view, the original view creating its actors earlier than today (out of its picture). (b) The window of the original picture whatever the view: the original view unchanged, but in the wide view the actors appear 16 and vanish 64 columns from the picture of the original, inside the view (68 to 78 columns). (c) Keep it, and record the playtests and the routes at the default view. Owner: yes. Medium for (a): the code is small, the 27 playtests and the routes are repaired again |
| Shots leaving the screen | Removed more than 64 pixels out of the view of each camera: a wider view keeps them longer | OPEN | `actor.shooter.Shot.isFar` | Follows the row above (the same window) |
| Sounds of the objects | An object is heard when its picture is in a view: a wider view hears more of them. No effect on the state | OPEN | `Actors.sound`, `ActorSpawn.updateVisible` | Follows the row above (the same window), or kept as it is: what is heard is what is seen. Owner: with the row above |
| Generators that create even in view | Wait for the inner window of the original (336 x 224 from `screenX`, `screenY`), not for the view | DONE | `actor.device.Generator`, `ActorSpawn.touchesWindow`; `ActorSpawnTest.testWindow` | |
| Rules tied to the screen of the original | `screenX` of the logic, the same in every view: the fire balls of the flight, the beam, the objects of world 6 | DONE | `actor.ActorGround.getScreenX`, `scroller.ScreenUnits`; `World6FlightTest`, `World7BossTest` | Their drawing: Rendering, rows of world 6, 7-1 and the beam |
| Checkpoints, exits, the switch to a boss | By the body of the hero and the camera of the logic, not by the view | DONE | `stage.StageProgress`, `scene.BossSwitch`; `CheckpointOrderTest`, `World1PlaytestTest` | |
| Wall of the passage | Closes once the hero is a view width past the seam, so that it is never seen closing: later in a wider view | DONE | `scene.PassageWall`; `PassageTest` | Follows the row "Actors created" if the owner wants one play in every view |
| Proof that a random level can be ended | Searched in the view of 320 x 240 | DONE | `reach.Reach.VIEW`; `ReachTest` | Follows the row "Actors created" |

## Decisions

- **Scenes other than the play in the original view** (owner, 2026-12-24): the intro, the extro, the menus of the original, the
  game over, the continue and the loading pictures use a frame of 320 x 240, as the original display did; only the play is
  280 x 208. The window changes its scale between the play and the other scenes (rows "Intro, extro, menus of the original, game
  over, continue in the original view" and "Loading pictures").
- **The option "Original game"** (owner, 2026-12-24): one row of the launcher menu, first of the display panel, and one boolean
  `originalGame` of `options.json` (no code for older option files). On, the remake is the original game in every aspect: it
  plays the view of the original (play of 280 x 208, the other scenes at 320 x 240), so every rule keyed on the original mode
  applies (the logic, the waits, the fades, the camera), plus the flicker of the original on a display of 50 Hz or a multiple of
  it (requirement V4, `scene.Launch.refreshRate`; else averaged) over every element that alternates in every world (the sky of
  two colours and its light, the waves of the water and of the lava in front of the scene, the second playfield off under them;
  the key I keeps starting and stopping the sky), the flight of 6_1 and 6_e at 25 pictures a second (V5) and no dynamic effect in
  the cinematics. Off, the view is Base or Wide: the view row lists only those two, and shows Original, disabled, "Set by
  Original game", while the option is on. The original display (`--original`) forces it on. The options "Original flicker"
  and "25 pictures of the flight" are gone. Tests: `LauncherModelTest.testOriginalGame`, `LauncherPanelsTest.testDisplay`,
  `OptionsFileTest.testOriginalGame`, `MenuScenesTest.testFlicker`, `MenuScenesTest.testOriginalDisplay`,
  `OptionsPictureTest`, `FlickerCoverageTest`, `LauncherFlowTest.testView`.
- **The original mode keeps every timing of the original** (owner, 2026-12-24): the view of the original, given by the option
  "Original game" (and the original display), is the original mode: nothing changes there but the frame of 320 x 240 of the other scenes (pictures and texts at
  their places, uncropped). The loading picture waits for the button and the intro shows its 168 black steps before the
  music (`MenuScenes.isOriginalMode`); in the base and wide views the loading picture goes on as soon as the stage is loaded
  and the intro starts at the step of its music (docs/game.md, "Loading window" and "Intro"). Tests:
  `StoryPlayTest.testLoadingWaitsInTheOriginalView` and `testLoadingLeavesWhenReady`, `OriginalViewFramesTest.testScenes`,
  `CinematicSceneTest.testStartsAtOnce`.

## To be defined by the owner

1. **One play in every view** (Gameplay, "Actors created and removed by the view", with the shots and the sounds): (a) a fixed
   window of the logic as wide as the widest view, (b) the window of the original picture, or (c) the view as today with the
   playtests recorded at the default view. Proposed: (a), the only one with the same play in every view and on every screen and no
   actor appearing inside a view; then the playtests are replayed in the three views.
2. **Forced scrolling in the wider views**: the wall of the original (20 to 230 from `screenX`) inside the view, or by the edges
   of the view. Proposed: the wall of the original, if 1 is (a).
3. **Objects tied to the screen of the original in world 6** and the fire balls of 7-1: limits by the edges of the view, or the
   play unchanged and the drawing cut. Proposed: as decided for 7-1, by the same rule.
4. **Scenes other than the play in the original view**: decided, see [Decisions](#decisions).
5. Already asked in [game.md](../game.md): the 16 black columns of 7-2 in the wide view, the panel in the wide views, the loading
   window, the wobble groups of a taller view, the safe area of the touch controls, the 32 lines under the picture of the original
   display.
