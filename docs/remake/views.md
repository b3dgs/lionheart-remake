# The larger views: what 320 x 240 and the wide view change

Status: inventory of every effect of the two changes of requirement V1 (the base view of 320 x 240 instead of the 280 x 208 of the
original, and the wide view, 240 lines and 320 to 426 columns, V2), on the drawing and on the play. Each point has its state: DONE
(decided and working, with the class and the test that prove it; a default that the owner has not confirmed is DONE and listed in
[To be defined](#to-be-defined-by-the-owner)), IN PROGRESS, DECIDED BUT NOT VERIFIED, or OPEN (a bug or no decision), with a fix
proposed that keeps the view of the original identical.

## Decisions

Owner, 2026-12-24. **Nothing breaks the original mode**: in the view of the original mode (280 x 208, `PlayerView.isOriginal`)
the play is the one before these decisions at every step: the actors created and removed, `Shot.isFar`, the sounds, the
objects of world 6, the fire balls, the forced scrolling, the camera and the waits of a restart. The 27 playtests replayed there
give the trace of the code before them (`scene.PlaytestViewsTest.testOriginalUnchanged`: a hash of the hero, his hit points and
the number of actors at each step, measured with commit 0102680 on the same playtests; those of
1-3, 3-2, 3-3, 5-1 and 5-e again since the boxes of the actors take the offsets of their frames and the shots end on the ground of
the ride, two rules of the original that hold in its mode too).

1. **One window of the logic** in the base and the wide views, the same for both, so that they play alike: 426 x 240
   (`StageCamera.WINDOW`), placed by `StageCamera.placeWindow` as the widest view would be, whatever the view drawn
   (`scene.PlayCameras`, `core.Simulation.getWindow`). The creation and the removal of the actors (`ActorSpawn`), `Shot.isFar`
   and the sounds follow it. The view of the original mode keeps its own view as its window.
2. **Forced scrolling** (5-1, 6-1, 6-e, boss zones): in the base and the wide views the hero is held by the edges of the view
   drawn (`StageCamera.holdHero`); the view of the original keeps the limits of the original, `screenX + 20` to `screenX + 230`.
   The play of the forced scrolling therefore depends on the larger view: its playtests (5-1, 5-e, 6-1, 6-e) are recorded in
   the base view.
3. **Objects tied to the screen of the original in world 6** (`AimingFlyer`, `MagicFire`, `CrossingFlyer`, `GrenadeThrower`)
   and the fire balls of the dragon follow the window of the logic in the base and the wide views (`ActorGround.setWindow`,
   `getScreenLeft`, `getScreenRight`, `getWindowRight`); `screenX` in the view of the original.
4. **Clamp of the view**: a view starts no earlier than the column of the margin and the line 16, and ends no later than the
   last column the original shows; a map too small for it keeps the clamp inside the map. The window of the logic is clamped
   alike. The view of the original is unchanged (its left is `screenX + margin`, its top `screenY + 16`).
5. **Map of 7-2 in the wide view**: its first tile column is blank, and stays black in the wide view, which cannot leave it out
   (a map of 432 columns): the original never shows it, and tiles repeated there look wrong (owner, 2026-12-26).
6. **Waits of a restart**: after a death and after the continue (YES) the 29 steps of wait and the 10 black steps of the
   original are kept in the view of the original mode only; the base and the wide views restart at once (`StagePlay.restart`,
   `StoryPlayTest.testWaits`, `testWaitsOriginal`; game.md, "Flow of a story").
7. **No view moves by itself** (owner, 2026-12-26), whatever its size, the zoom included (`SwitchViewsTest`).
   - At the switch to a boss part in its stage (1-e), a view that shows columns left of the arena stays where it is. Its limit then goes
     up to the arena with the camera of the logic, never faster (`StageCamera.setLeftLimit`); a restart puts it there at once.
   - The ride (5-1) starts at the left of its map: every view shows there at most the columns the map has left of the picture of the
     original (26 at the start), so it scrolls with the camera from the first step. The columns a wide view lacks, up to its 78, come with
     the ride, one every 100 columns or so, by a step of 2 columns in place of 3 (`StageCamera.setRide`).
   - The map of the airship (5-e) starts at the left of the screen of the original: a wider view goes on left of it, where the ride is
     drawn by its layers alone (`StageCamera.enter`). On the ride the window of the logic (1) moves only as much as needed to hold the
     view drawn, so the play of the base view is the one of its playtests.

## Scope

Covered: the frame of each scene in the three views, the picture of a stage and what it shows beyond the picture of the original,
the camera, the actors created, removed and heard by the view, the rules tied to the screen of the original, and whether the
simulation depends on the view. The views themselves are [decision 0003](../decisions/0003-views-and-borders.md) and the rows
"Small rules", "Layers of a larger view" and "Playtests and the size of the view" of [game.md](../game.md). The camera of the
original is camera-display.md, "Camera, horizontal" and "Camera, vertical"; its windows of the objects objects.md, "Windows".

Package: `view` (`ViewMode`, `ViewSize`, `PlayerView`, `StageCamera` with its `CameraLimits`, `StagePicture`, `Copper`), with
`actor` (`ActorSpawn`, `shooter.Shot`, the objects of `scroller`), `scene` and `panel`.

## Constants and tables

| Constant | Value | Use |
|---|---|---|
| `PlayerView.ORIGINAL_WIDTH`, `ORIGINAL_HEIGHT` | 280, 208 | The picture of the original |
| `PlayerView.HERO_X`, `HERO_Y` | 150, 152 | The anchor of requirement V3: the same proportion of a larger view |
| `StageCamera.MARGIN_TWO`, `MARGIN_ONE` | 24, 20 | First column of the map shown by the original, with two playfields or one |
| `StageCamera.TOP` | 16 | First line of the map shown by the original, below `screenY` |
| `StageCamera.RIGHT`, `BOTTOM` | 304, 224 | Right and lower limits of `screenX`, `screenY`: the original shows the map up to its last column (margin 24) or 4 columns before it (margin 20), and up to its last line |
| `ActorSpawn.CREATION`, `REMOVAL` | 16, 64 | Margins of the creation and of the removal around the window of each camera |
| `StageCamera.WINDOW` | 426 x 240 | The window of the logic of the base and the wide views (Decisions, 1) |

Columns and lines a larger view shows around the picture of the original, the hero at his anchor, from
`ViewShift.getX/Y` (`floor(150 x width / 280) - 150`, `floor(heroCenter x 240 / 208) - heroCenter`, `heroCenter` 152):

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
| Intro and extro in the wide view | The scenes whose pictures go on at the sides fill the frame, the picture of the original in its middle: the landscape, the gate and the corridor, the castle and the take-off (the whole picture of 400, so 13 black columns at each side of 426), the fortress (its sky of 320 mirrored at its edges), the plain. The pictures drawn for 320 keep black sides: the armour, the roar and its lightning, the story pages, the hall, the reunion, the credits. [Decision](#decisions) | DONE | `cinematic.CinematicOptions`, `cinematic.Shot.getMargin`; `WideCinematicTest` | |
| Menus of the original in the base and wide views | The screen of 320 is centred, black at its sides in a wider frame | DONE | `menu.MenuFrame` | |
| Intro, extro, menus of the original, game over, continue in the original view | Every scene other than the play gets the frame of 320 x 240 of the original display (`MenuScenes.getSceneSize`, `OriginalScreen.FRAME`), the menus twice it (640 x 480), the play its 280 x 208: each scene asks for its frame when it starts (menus, cinematics) and the play before it draws (`PlayScene.resizeFrame`), so it gets its frame back after the continue shown over it; a screen smaller than 640 x 480 gives the menus 320 x 240 (`MenuFrame.ask`). [Decision](#decisions) | DONE | `scene.MenuScenes`, `scene.FrameSwitch`, `scene.PlayScene`, `scene.CinematicScene`, `menu.MenuFrame`; `OriginalViewFramesTest` (intro, main menu, game over, continue then the play, extro, a small screen), `LauncherFlowTest.testView` | |
| Loading pictures | The window of 320 x 240 is centred; in the original view the loading picture gets the frame of 320 x 240, whole with its story text (lines 190 to 240), and the play its 280 x 208 once the picture is left. [Decision](#decisions) | DONE | `panel.LoadingPicture`, `scene.PlayScene`; game.md, "Loading window"; `OriginalViewFramesTest.testContinueYes` | |
| Skies above the picture of the original | Anchored on their bottom (owner): the bottom of the map is drawn as in the original, the lines above show the colour behind; a list that ends on black repeats the colour before it in the taller views (owner) | DONE | `LayerDrawing.getBottomRow`, `theme.ThemeSky.colorWithoutEnd`, `Copper.computeSky`; `WideLayersTest.testBottomRow`, `ThemeSkyTest`, `StageViewsTest.testSkyAboveClouds` | |
| Layers across a wider view | They repeat by whole periods of their wrap, without the seam of a picture wider than 280 (the mountains of 4-1) | DONE | `LayerDrawing.getLayerRepeat`; `WideLayersTest.testLayerRepeat`, `testPicturesRepeatByWrap`, `testLavaMountains` | |
| Layers anchored on the top (stars of 4-1) | The anchor `top` is the first line of the view | DONE | `Copper.anchor`; `WideLayersTest.testLavaStarsOnHorizon` | |
| Layers at a side or the bottom of the map | They follow the view as shown, not the camera of the original | DONE | `StageCamera.getOriginX/Y`; `StageViewsTest.testViews` (the picture of the original found inside the larger view) | |
| Moon | Its middle stays 45 columns right of the middle of the view | DONE | `LightDrawing.getLightX`; `StageLightTest` | |
| World 2 on lines 192 to 239 | The original draws 192 lines; the map fills the 240 | DONE | `StageViewsTest.testWorld2FullHeight` | |
| Ride of worlds 5 and 6: split playfields, ground, foreground | Drawn across the width and down to the last line | DONE | `StagePicture` ride layers; `StageParallaxTest` (`testSides`, `testBottom`, `testGround`), `RideLayersTest`, `WideStagesTest` (5-1, 5-e, 6-e) | |
| Ground strip of the first boss | The original stops it at line 209; it goes down to the last line | DONE | `WideStagesTest` (1-e); frame of 1-e at 426 x 240 drawn and read | |
| Map lower than the view (u-e, 208 lines) | The lines under the map | DONE | `UnderworldBossFramesTest` (the lines from 208) | |
| Water: line, waves, half background | Waves repeated over the drawn width, the line and the half background to the last line | DONE | `WaterSurface.renderWaves`, `WaterSurface.renderHalfBackground`; `WaterLevelTest`, `StagePictureTest` | |
| Wobble under the water | More than 24 groups of 8 lines when the view is taller than 192 lines | DONE | `view.WaterWobble`; `WaterWobbleTest`; game.md, "Water and line colours of the sprites" | |
| Actors at the edges of the view | Created 16 pixels outside the window of the logic, removed 64 outside: no actor appears or vanishes inside the base or the wide view; the view of the original keeps its own view as its window | DONE | `actor.ActorSpawn`, `core.Simulation.getWindow`; `ActorSpawnTest.testLogicWindow`, `PlaytestViewsTest.testLargerViews` (no record created or removed in the frame) | |
| Objects tied to the screen of the original (world 6) | `AimingFlyer`, `MagicFire`, `CrossingFlyer` and `GrenadeThrower` count from the edges of the window of the logic in the base and the wide views (Decisions, 3), from `screenX` in the view of the original | DONE | `actor.ActorGround.getScreenLeft/Right`, `scroller.ScreenUnits`, `CrossingFlyer`, `thrower.GrenadeThrower`; `FlightFlyersTest.testWindowEdges`, `GrenadeTest.testHits` | |
| Fire balls of the dragon in 7-1, the hero on the dragon | The balls live to the right edge of the window of the logic in the base and the wide views, to `screenX + 280` in the view of the original; the hurt hero blinks on the dragon | DONE | `actor.scroller.MountFireBall`; `World6ViewsTest.testFireBallsToEdge` | |
| Beam of the metal dragon (6-e) | Its picture of 288 starts at `screenX + 16` at most, so alone it would end 64 columns before the right edge of a view of 426 and start 74 inside its left: the original's beam crosses the whole picture. In a wider view the drawing repeats the middle of the picture (slices of 256 columns from its column 16, the pattern repeating every 16) left of it to the left edge of the view, and right of it to the right edge or to the head (2 columns left of it, `HeadBeam.getReach`); the view of the original gets no slice, its picture already covers it; the box stays the 288 x 11 of the picture | DONE | `view.WideBeam`, `actor.boss.weakpoint.HeadBeam`; `WideBeamTest` (280, 320, 384, 426 wide, a drawing with the sheet of the game), `MetalDragonTest.testBeamReach` (reach, box) | |
| Edges of the map beyond the picture of the original | See Gameplay, "Left, top and right clamp of the view" | DONE | | |
| Map narrower than the wide view: 7-2 (432) | Its blank first tile column stays black, 16 columns at the left end of the view (Decisions, 5) | DONE | `WideStagesTest` (7-2, 16 black columns) | |
| Touch controls | Placed in the frame of the view | DONE | `scene.PlayTouch.split`; `TouchControlsTest` | |
| Debug view | Drawn in the viewport of each view, after its camera was clamped: the texts broken between words to fit the view, the hit points and the names of the markers kept inside it, the window of the play as an inset of 80 x 56 ([debug-view.md](debug-view.md)) | DONE | `debug.DebugView`; `PlayDebugTest.testEachView`, `PlaySceneTest.testDebugInEachView` (original, base and wide views, one and two players) | |
| Screens of the original | Compared at 280 x 208, and the picture of the original found inside the base and wide views | DONE | `StageScreensTest`, `ScreenshotsTest`, `StageViewsTest.testViews` | |
| Flicker of the original and 25 pictures of the flight | Part of the option "Original game", no options of their own. [Decision](#decisions) | DONE | `view.PictureOptions`, `scene.PlayServices.pictureOptions`; `PictureOptionsTest`, `MenuScenesTest.testFlicker`, `FlickerCoverageTest` | |

## Gameplay

| Point | What the larger views change | State | Where (class, test) | Fix proposed |
|---|---|---|---|---|
| Camera of the logic | `screenX`, `screenY`, the dead zone, the vertical window, the forced scrolling, the flight and the limits are in the numbers of the original whatever the view; the view is placed from them | DONE | `view.StageCamera.step`; `StageCameraTest` (`testLimits`, `testDeadZone`, `testVertical`, `testForced`, `testFlightFree`, `testFlightVertical`) | |
| Anchor of the hero (V3) | 150 of 280 and the hero line of 208 become the same proportion of the view | DONE | `PlayerView.getAnchorX/Y`, `ViewShift.getX/Y`, `place`; `PlayerViewTest.testProportions`, `StageCameraTest.testOrigin` | |
| Start of a stage | The same `screenX`, `screenY` in every view (measured on every stage); the view kept inside the map | DONE | `StageCamera.startAtHero`; frames of the start of every stage at 280, 320 and 426 drawn | |
| Left, top and right clamp of the view | A larger view starts at the column of the margin and the line 16 at the earliest and ends at the last column of the original at the latest (Decisions, 4): the blank first columns of 1-3, 2-1, 1-e, 5-e, 6-e and d-e are no longer shown. A map too small keeps the clamp inside the map (7-2 in the wide view). The window of the logic is clamped alike; the view of the original is unchanged | DONE | `StageCamera.place`, `CameraLimits.getLow`, `getHigh`, `getTopLow`; `StageCameraTest.testClamp`, `testWindowHoldsTheViews`, `testWindowOfANarrowMap`, `StageClampTest` (1-3, 2-1) | |
| Boss arenas | A wider view starts at the left limit plus the margin at a start; at the switch it does not jump there, its limit follows the camera (Decisions, 7) | DONE | `StageCamera.place`, `setLeftLimit`, `CameraLimits.follow`; `StageCameraTest.testLeftLimit`, `SwitchViewsTest.testSwitch` | |
| Start of the ride and switch to the airship | Every view scrolls from the first step and goes on in the new map (Decisions, 7) | DONE | `StageCamera.setRide`, `enter`, `CameraLimits.follow`; `SwitchViewsTest.testRideStart`, `testSwitch` | |
| Earthquake | The view kept in the map, moved, kept again: a taller view at the bottom still shakes upwards | DONE | `StageCamera.place`; `StageCameraTest.testEarthquakeAtBottom` | |
| Forced scrolling (5-1, 6-1, 6-e, boss zones) | In the base and the wide views the hero is held by the edges of the view drawn; the view of the original keeps `screenX + 20` to `screenX + 230` (Decisions, 2). The play there depends on the larger view | DONE | `StageCamera.holdHero`; `StageCameraTest.testForcedByViewEdges`, `PlaytestViewsTest` (5-1, 5-e, 6-1, 6-e by view) | |
| 7-1 in the wider views | Every view scrolls from the start with the camera of the logic | DONE | `scene.PlayCameras`, `StageCamera`; `World6ViewsTest.testScrollFromStart` | |
| What the player sees | 21 to 78 more columns behind, 19 to 68 ahead, 23 lines above, 9 below: the enemies are seen earlier | DONE | Requirement V3; table "Columns and lines" above | |
| Actors created and removed by the view | By the window of the logic in the base and the wide views (Decisions, 1): they play alike at every step, the same hero, actors and window (`PlaytestViewsTest.testLargerViews`), but in the forced scrolling. The view of the original creates and removes by its own view plus 16 and 64, as before, not by the windows of the original (objects.md, "Windows": creation from `camX - 16` to `camX + 352`, 336 x 224 inner): see the open point below | DONE | `actor.ActorSpawn` (`touchesView`, `touchedBefore`), `core.Simulation.getWindow`; `PlaytestViewsTest`; game.md, "Playtests and the size of the view" | |
| Shots leaving the screen | Removed more than 64 pixels out of the window of the logic (the own view in the view of the original) | DONE | `actor.shooter.Shot.isFar`; `ShooterTest.testShotLeavesTheWindow` | |
| Sounds of the objects | An object is heard when its picture is in the window of the logic (the own view in the view of the original): no effect on the state | DONE | `Actors.sound`, `ActorSpawn.updateVisible` | |
| Generators that create even in view | Wait for the inner window of the original (336 x 224 from `screenX`, `screenY`), not for the view | DONE | `actor.device.Generator`, `ActorSpawn.touchesWindow`; `ActorSpawnTest.testWindow` | |
| Rules tied to the screen of the original | `screenX` of the logic, the same in every view: the beam; the objects of world 6 and the fire balls by the window in the larger views (Decisions, 3) | DONE | `actor.ActorGround.getScreenX`, `scroller.ScreenUnits`; `World6FlightTest`, `World7BossTest`, `World6ViewsTest` | Their drawing: Rendering, rows of world 6, 7-1 and the beam |
| Checkpoints, exits, the switch to a boss | By the body of the hero and the camera of the logic, not by the view | DONE | `stage.StageProgress`, `scene.BossSwitch`; `CheckpointOrderTest`, `World1PlaytestTest` | |
| Wall of the passage | Closes once the hero is the width of the window of the logic past the seam (the width of the view in the view of the original), so that it is never seen closing | DONE | `scene.PassageWall`; `PassageTest` | |
| Proof that a random level can be ended | Searched in the view of 320 x 240, so with the window of the logic of the base and the wide views | DONE | `reach.Reach.VIEW`; `ReachTest` | |

## Zoom

Owner, 2026-12-26: "zoom in and out with mousewheel (reasonable range)". The wheel changes the picture drawn only: the simulation,
the camera of the logic and its window are the same at every size (`PlayZoomTest.testLogic`). Class `scene.PlayZoom`.

**The zoom is the size of the frame.** The play is drawn in a view of more or fewer lines, at the proportion of its own size, that the
engine scales to the window. A pixel of the map is a whole number of pixels of the frame, the same for all, so the layers, the
colours of the lines, the water, the light, the darkness and the effects are drawn as without zoom, and nothing is resampled in
the frame. A viewport zoomed in a frame of its own size was not taken: a part of the columns is doubled and they crawl while the
view scrolls.

| Notch | Lines | Wide 16:9 | Base | What is seen |
|---|---|---|---|---|
| Out | 270 | 480 | 360 | 1.125 times more of the map |
| Own size | 240 | 426 | 320 | |
| In 1 | 216 | 384 | 288 | 1.1 times larger |
| In 2 | 180 | 320 | 240 | 1.3 times larger |
| In 3 | 160 | 284 | 214 | 1.5 times larger |

- **Range.** The lines divide 1080 or 2160: a full screen of these heights shows whole pixels. The farthest is held by the window of
  the logic (426 x 240): the actors are created 16 pixels around it, so a larger view would show them appear. The pictures of the
  actors outside the window come and go by their distance to it (`view.EdgeFade`: whole at 5 pixels, nothing at 13), so none pops
  in the 27 columns and 15 lines seen around it (`PlayZoomTest.testNoSuddenActor`).
- **The same part of the window at every size** (owner, 2026-12-27). While the play is zoomed the engine stretches the frame over the
  whole window (`FrameSwitch.follow`), and the frame has the black borders of the picture without zoom around the view, in pixels
  of the view (`PlayZoom.present`). With the scaling of the options the frame of 216 lines, in a window where a whole scale fits
  240, kept the scale and left black borders: the picture was smaller instead of nearer; and the proportion of a frame, rounded to
  pixels, moved the edges of a fitted picture. The borders are whole pixels of the frame, so an edge of the picture is at most half a
  pixel of the frame from its place without zoom, and where the picture without zoom has no border
  there is none at any size. The black over the picture is a quarter
  of its lines at most, enough from a scale of 2. The other scenes and a play at its own size have the scaling of the options.
  The first frame of another scene after a play zoomed is black, since the platform gives the scaling back between two frames.
  Tests: `PlayZoomTest.testWindow`, `testStretched`.
- **Never outside the map.** The wheel does not zoom out where the map or the arena of a boss has no room for the larger view, and
  a view zoomed out goes back to its own size at once when it enters one (`StageCamera.hasRoom`, `PlayZoomTest.testNoRoom`). A
  window smaller than the frame zoomed out refuses it too.
- **Zoomed in, the hero stays in sight**: the view follows him inside the view of its own size, with 40 columns at his sides,
  72 lines above his feet and 24 below them (`StageCamera.see`).
- **Moves.** One notch by detent. The picture slides to it by the time of the frames drawn, not by the steps of the play: a spring
  that never goes past its notch (rate 16 by second, a third of a second for a notch), by even numbers of lines, two at a time for a
  notch at 60 pictures by second. Turned again in a slide, it goes on from its present size and speed. The view between two steps is
  placed again at both ends of the step, so the camera keeps its move (`StageCamera.resize`). Tests: `PlayZoomTest.testSlide`,
  `testSlideInMove`.
- **Back to the own size**: the wheel, or a press of the wheel. The notch is kept in a pause, where the wheel works, after a death
  and from a stage to the next. It is not an option saved.
- **Not zoomed**: the view of the original mode, the original display and the views of two players, the menus and the cinematics.
- **The panel is not zoomed** (owner, 2026-12-28: "HUD must not be affected, only game scene"). The panel, the clock, the
  hints, the prompts and the texts of the debug view keep on the screen the size and the corners they have without zoom. While
  the play is zoomed the frame has up to 3 pixels for one of the picture on each axis, as many as the window has room for
  (`PlayZoom.getDensity`): the picture is drawn by whole pixels, and what is over it in a viewport of its own scale
  (`PlayerView.openFront`), 2 pixels of the frame for one at the nearest notch, so none of its pixels is lost. The colours by
  line of the frame and the wobble of the water are repeated as many times (`view.DenseTextures`, `WaterWobble.fill`).
  Tests: `PlayZoomTest.testDense`, `testPanel`. **It still follows the picture**, the frame having one pixel for one, in a
  window smaller than two frames, with a filter of the display, which reads the pixels of the frame, and with the touch
  controls, which are in the pixels of the frame as the fingers.
- The flight by the mouse of the cheat mode follows the pointer at every size.

## Decisions

- **Scenes other than the play in the original view** (owner, 2026-12-24): the intro, the extro, the menus of the original, the
  game over, the continue and the loading pictures use a frame of 320 x 240, as the original display did; only the play is
  280 x 208. The window changes its scale between the play and the other scenes (rows "Intro, extro, menus of the original, game
  over, continue in the original view" and "Loading pictures").
- **The cinematics in the wide view**, asked by the owner (2026-12-25), the ways below chosen by the remake: they cover the
  wide frame as far as their pictures go, nothing is stretched and the lines, the texts, the timing and the music do not
  change. The landscape (960 columns) has in every frame the place and the scroll of the original: one pixel every second
  step, never a value that depends on the width (owner: a scroll scaled by the width is not smooth, some steps last twice as
  long). In a wide frame up to 53 columns are missing before its first column until pass 542, and up to 17 after its last one
  for about a second, as the wall comes in. The first ones are other columns of the landscape, those before column 266, which
  end on the first 18 columns along the shape of the clouds (table `before` of `intro.json`), so that no join shows; the last
  ones, seen between the stones of the wall, are its last columns mirrored. The objects in front of it keep their places and
  their speed. The pictures of the cinematics are drawn at whole pixels and not interpolated between two steps, in every view:
  a display of 60 Hz shows a column of the landscape for 2 or 3 of its pictures, as with the view of the original. The view of the castle moves by the columns left, 0 in a frame of
  400 or more. The lines of the plain repeat by their period. The base view (320) and the view of the original draw the
  original. Tests: `WideCinematicTest`, `IntroEffectsTest.testRaysStartAndEndOutside`.
- **The option "Original game"** (owner, 2026-12-24): one row of the launcher menu, first of the display panel, and one boolean
  `originalGame` of `options.json` (no code for older option files). On, the remake is the original game in every aspect: it
  plays the view of the original (play of 280 x 208, the other scenes at 320 x 240), so every rule keyed on the original mode
  applies (the logic, the waits, the fades, the camera), plus the flicker of the original on a display of 50 Hz or a multiple of
  it (requirement V4, `scene.GameSetup.refreshRate`; else averaged) over every element that alternates in every world (the sky of
  two colours and its light, the waves of the water and of the lava in front of the scene, the second playfield off under them;
  the key I keeps starting and stopping the sky), the flight of 6_1 and 6_e at 25 pictures a second (V5) and no dynamic effect in
  the cinematics. Off, the view is Base or Wide: the view row lists only those two, and shows Original, disabled, "Set by
  Original game", while the option is on. The original display (`--original`) forces it on. The options "Original flicker"
  and "25 pictures of the flight" are gone. Tests: `LauncherModelTest.testOriginalGame`, `LauncherPanelsTest.testDisplay`,
  `LauncherPanelsTest.testDisplayOriginalGame`, `LauncherPanelsTest.testDisplayFixed`, `OptionsFileTest.testOriginalGame`, `MenuScenesTest.testFlicker`, `MenuScenesTest.testOriginalDisplay`,
  `OptionsPictureTest`, `FlickerCoverageTest`, `LauncherFlowTest.testView`.
- **The original mode keeps every timing of the original** (owner, 2026-12-24): the view of the original, given by the option
  "Original game" (and the original display), is the original mode: nothing changes there but the frame of 320 x 240 of the other scenes (pictures and texts at
  their places, uncropped). The intro shows its 168 black steps before the music (`MenuScenes.isOriginalMode`); in the base and
  wide views it starts at the step of its music (docs/game.md, "Intro"). The loading picture waits for the button in every
  view, as the original (docs/game.md, "Loading window"). Tests: `StoryPlayTest.testLoadingWaitsInTheOriginalView` and
  `testLoadingWaitsInTheBaseView`, `OriginalViewFramesTest.testScenes`,
  `CinematicSceneTest.testStartsAtOnce`.

## To be defined by the owner

1. **The view of the original mode and the windows of the original**: it creates and removes the actors by its own view plus
   16 and 64, not by the windows of objects.md ("Windows"), kept so that nothing of the original mode changes (Decisions).
   Proposed: kept.
2. **The cinematics in the wide view**: the sky of the fortress mirrored at its edges, the columns that go on at the ends of the landscape, and black
   sides kept for the pictures drawn for 320 columns. Proposed: kept.
3. **The zoom**: its range (270 to 160 lines), the press of the wheel for the own size, and the panel that follows the size of the
   frame. Proposed: kept.
4. Already asked in [game.md](../game.md): the panel in the wide views, the loading window, the wobble groups of a taller view,
   the 32 lines under the picture of the original display.
