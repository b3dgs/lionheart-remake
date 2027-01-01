# Debug view

What a start with the debug view (`--debug`, or a development build) draws over the play to show its state: eight families, each with its
switch; and a key that plays it faster. A normal start has none of it.

## Scope

Covered: requirement G8 ([requirements.md](../requirements.md)): the families, their switches, what each one draws and where.
Elsewhere: how the debug view is asked and how a development build starts ([decision 0009](../decisions/0009-development-build.md)), the three views and the window
of the play ([views.md](views.md)), the boxes, marks and markers themselves (the specs of the original and [levels.md](../levels.md)).

Units: pixels of the view, y downwards; steps of the play of 1/50 second.

Decided (owner, 2026-12-25): the window of the logic and its limits are an inset map reduced 8 times in a corner of each view, since the
window is as large as the widest view and its edges are never inside a smaller one; the statistics of the engine are a family, off at the
start.

The rule of the eight families: **draw only**. They read the play between two steps. They never step, seed, create or move anything, so
a play with every family shown is the play of a normal build (`PlayDebugTest.testPlayUnchanged`).

## State

| What | Where | Default |
|---|---|---|
| Families shown over the play | `debug.DebugSwitches`, held by `scene.PlayDebug` for one play | None (owner, 2026-12-27) |
| Statistics shown | `debug.DebugSwitches` of `debug.DebugStatistics`, held by `scene.FrameRender` for the whole run | Off |

A program started with it has the cheat mode of the original in every mode, those which have none for a player too (requirement P13,
`scene.CheatRule`); over the network, when both programs were ([network.md](network.md), "Input").

Nothing is saved: a new play starts with the defaults. The texts are for the developer, in English, and are not in the strings files.

## Constants and tables

| Family (`debug.DebugFamily`) | Key | Action | Drawn by |
|---|---|---|---|
| `STATE` | H | `debug-state` | `StateDrawing` |
| `HIT_POINTS` | E | `debug-hit-points` | `HitPointsDrawing` |
| `LAYERS` | L | `debug-layers` | `LayersDrawing` |
| `TILES` | T | `debug-tiles` | `TilesDrawing`, with `TileCollisionDrawing` of the engine over the shapes given to the collision |
| `BOXES` | B | `debug-boxes` | `BoxesDrawing`, with `CollisionBoxes` of the engine |
| `MARKERS` | K | `debug-markers` | `MarkersDrawing`, with `LevelMarkersDrawing` of the engine |
| `WINDOW` | W | `debug-window` | `WindowDrawing` |
| `STATISTICS` | F | `debug-statistics` | `DebugStatistics`, with `DebugOverlay` of the engine |

| Constant | Value | Meaning |
|---|---|---|
| `DebugView.LAYER` | 70 | Over the panel (50) and the touch controls |
| `DebugView.TOP`, `LEFT` | 24, 4 | First text, under the panel |
| `HitPointsDrawing.ABOVE` | 8 | Lines above the actor |
| `WindowDrawing.REDUCTION` | 8 | Pixels of the map by pixel of the inset |
| `WindowDrawing.WIDTH`, `HEIGHT` | 80, 56 | The inset: 426 x 240 and 64 around, reduced, with a margin |
| `WindowDrawing.POINT` | 2 | Size of the point of a hero or an actor |

| Colour | What |
|---|---|
| `0xFFFFFF60` | State of the heroes |
| `0xFFFF6060` | Hit points |
| `0xFFFFB060`, `0xFF80C0FF`, `0xFF60FFC0` | Layers: counts and first playfield; second playfield and ground; water |
| `0xFFFF3030`, `0xFF00FFFF`, `0xFFFFA000` | Tiles: solid sides; floors with a slope; platforms of one way |
| `0xFF00FF00`, `0xFFFFFF00`, `0xFFFF60FF` | Boxes: solid; trigger; body of a hero |
| `0xFF40FFFF`, `0xFF6080FF`, `0xFFFF40FF` | Markers: start and entries; checkpoints; exits |
| `0xFFFFFFFF`, `0xFFFFFF40`, `0xFF40FF40`, `0xFFFF4040` | Inset: view drawn; window; creation; removal |
| `0xFFFF60FF`, `0xFFFFA040` | Inset: hero; actor alive |

The marks of a cell (`core.Marks`) are written on two letters, in the order of their bits: `RO`, `CL`, `DA`, `DE`, `BR`, `FL`, `S1`, `S2`,
`SL`, `HA`, `WL`, `WR`.

The font is `panel/fonts/font-panel.fnt`. It has capitals only: `DebugFont` gives each small letter the picture of its capital, in memory,
for the texts of the engine. No picture was made for the view.

## Placement

Everything but the statistics is drawn in the viewport of the view of each player, after its camera was clamped, on the whole pixels of the
picture (`DebugCamera`), in 280 x 208, 320 x 240 and up to 426 x 240, with one or two players.

- **State**: a line by hero from line 24 down, in each view, broken between words to fit its width.
- **Hit points**: above each actor that can be hit, kept inside the view.
- **Layers**: under the state, the number of commands drawn in each layer of the frame (`SKY`, `LIGHT`, `BACK`, `TILES`, `OBJECTS`,
  `HERO`, `WAVES`, `FRONT`). Then a line across the view where each layer of the theme starts, with its rank, its name, its playfield and
  its column or its number of bands; the first line of the ground and that of the water. The label is under its line at the right, left of the
  inset when it is shown; it moves down when it would cover the one before, and is left out when there is no room.
- **Tiles**: what the collision sees, not what the map holds: the floors and walls kept from the original, without the cells whose
  ground was removed.
- **Boxes**: the boxes of the collision of the engine, and the body of each hero (`actor.HeroBody`, what the actors touch and what reaches the places
  of the level), which is another rectangle. The body is not drawn while nothing can touch the hero.
- **Markers**: the areas and the points of the level, with their names moved inside the view; an exit tells the level it leads to.
- **Window**: the inset at the bottom right of each view, centred on the window of its player. An actor farther than the inset is not drawn.
- **Statistics**: at the bottom left of the frame, once for all the views and over every scene: frames and steps by second, time of a frame,
  commands, draw calls, memory, and the times of the last frames as bars.

## Input

The keys are those of the table, read from the first player at the press, during a pause too. They are actions of `input.Actions` with a
default binding, and act with the debug view only. Without a keyboard, on Android:

```sh
adb shell input keyevent KEYCODE_T   # H, E, L, T, B, K, W or F
```

## Fast forward

The tabulation key held (action `debug-fast-forward`, `input.Actions.DEBUG_FAST_FORWARD`) plays 20 times faster
(`scene.FastForward.SPEED`), to reach a place far in a stage or to look for a defect that comes with time: the flight of 6-1, 22095 steps to
the metal dragon, takes 22 seconds in place of 7 minutes 22. With the cheat mode and its free flight (left control key), nothing hurts the
hero on the way; the flight must be ended, by the same key, when the sky is empty before the dragon: a hero in free flight does not set the
fight off and leaves the screen, at any speed.

- The steps are those of the play at its pace, in the same order, none skipped. The frames there is no time for are not drawn: a machine
  that cannot hold the speed runs the steps as fast as it can and draws about ten frames a second (`GameLoop.setFastForward` of the engine).
- The first step that reads the key released goes on at the pace of the play. A release acts within a tenth of a second.
- It works in the play, its loading pictures and its pause included, and in the cinematics. The menus and the gallery stay at their pace, and so
  does every network game, whose machines follow the same time.
- The music stays at its pace, since it follows the sound device; the effects of the steps played are all asked at once.

## Each step

1. `scene.PlayDebug.step` reads the actions and switches the families pressed.
2. The play steps, unchanged.

At each frame, after the picture, the panel and the touch controls: the families of the map (tiles, boxes, markers, lines of the layers,
inset), then the hit points, then the texts at the top left. The statistics come last, over the scene.

## Events

- The map changes in the same play (part of a boss, passage): the tiles and the markers are those of the new level at its first frame.
- The stage is left: the view is closed with its font and its shapes.

## Edge cases

- The commands counted by the layers are those drawn before the debug view, which has its own layer and is not counted.
- With two players, a hero or an actor seen by both is drawn in both views, each at its own place.
- A stage without water, ground or layers in its theme has no line for them.
- Every family at once in the narrowest view (two players in 280 x 208) fits, but the texts cover the picture: switch some off.

## Display between steps

The tiles, the markers and the lines of the layers follow the camera at the part of the step drawn, the boxes the objects too. The inset is
at the end of the last step, what the creation of the actors read.

## Tests

| Test | Rules |
|---|---|
| `scene.FastForwardTest` | The steps by frame with the key held and released; nothing without the debug view nor in another scene |
| `scene.NetworkGameTest.testSilence` | No fast forward on the machine of the host nor of the guest |
| `scene.PlayDebugTest` | Switch of each family; what each one draws and where; every view with one and two players; the map changed; the play unchanged |
| `scene.PlaySceneTest.testDebugInEachView` | The text of the families shown, in each view |
| `debug.DebugStatisticsTest` | Switch and place of the statistics |
| `debug.DebugFontTest` | Small letters of the font |

## To be defined

- **Limits of the inset.** The removal drawn is the usual one, 64 pixels. The limits of 176 and 640 pixels of some types
  (`ActorSpawn.REMOVAL_SMALL`, `REMOVAL_LARGE`) are not drawn, nor the window of 336 x 224 of the original that some generators wait
  for (`ActorSpawn.touchesWindow`).
