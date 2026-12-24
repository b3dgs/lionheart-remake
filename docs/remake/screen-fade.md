# The fade of the screen

## Scope

How the launcher menu, the menu screens of the original (title, options, continue, game over), the intro and the extro fade to
black and back. The original lowers or raises each colour component of its palettes by one level per step (menu.md, "Display and
palettes"; cinematics.md 4.8). The remake keeps the timing of those fades and draws them another way: the scene is drawn at its
colours and a black rectangle over the whole frame, drawn last, changes its opacity alone. Every element of a scene (pictures,
texts in high resolution, line colours, dynamic effects) fades with it, with no fade of its own. Owner's request: one black over
the screen instead of a fade per element.

Not covered: the fades of the loading pictures (`panel.LoadingFade`, hud-text.md "Loading pictures"), the changes of palette of
the cinematics that are not a fade of the whole screen (below), and the fades of the themes of a stage.

Package: `view` (`ScreenFade`), used by `menu` and `cinematic`, drawn by `scene.CinematicScene` for the cinematics.

## State

`view.ScreenFade`, one per scene of the menu, one per cinematic player.

| What | Start |
|---|---|
| State: black, up, shown, down | Black for a menu scene, shown for a cinematic |
| Opacity at the start of the running fade | 1 when black, 0 when shown |
| Levels of the running fade, fields of a level | 1, 1 |
| Fields since the start of the running fade | 0 |

## Constants and tables

| Constant | Value | Use |
|---|---|---|
| `ScreenFade.LEVELS` | 15 | Levels of a fade of the menus, one field each: the 15 levels of a component of 4 bits |
| `ScreenFade.LAYER` | `Integer.MAX_VALUE - 1` | Layer of the black: above every drawing of a scene, under the debug overlay |

Opacity of the black, level k of a fade of n levels, started from the opacity o:

| State | Opacity |
|---|---|
| Black | 1 |
| Shown | 0 |
| Up | o x (1 - k / n) |
| Down | o + (1 - o) x k / n |

The level is k = min(n, ceil(t / f)), t the fields since the start, f the fields of a level: the first level comes at the first
field after the start, the next one at the first field of each level. The fade ends at its last level: shown after a fade up, black
after a fade down.

Fades of the screen of the cinematics: member `screen` of a scene of `intro.json` and `extro.json` (`CinematicFile.Cover`):
`at` (frame of the first level), `fade` (`in` or `out`), `every` (frames of a level), `steps` (levels; 1 is a cut). The palette
that a fade in used to reach is set at once by a step of the palette of one step at the same frame (`fades`).

| Program | Scene | Fades of the screen (frame, way, frames x levels) |
|---|---|---|
| Intro | `equipment` | 3782 in 2 x 15 |
| Intro | `roar` | 4227 out 2 x 15, 4257 in 3 x 11 |
| Intro | `lightning` | 4506 out 3 x 11 |
| Intro | `castle` | 4897 in 3 x 13 |
| Intro | `flight` | 5649 out 3 x 13 |
| Intro | `story` | 5885 in 3 x 13, 10200 out 3 x 13 |
| Extro | `fortress` | 0 out 1 x 1 (black before the sky), 13 in 3 x 15, 990 out 3 x 15 |
| Extro | `plain` | 1194 in 4 x 16, 1694 out 4 x 16 |
| Extro | `story` | 2077 in 1 x 1, 4267 out 3 x 15 |
| Extro | `hall`, `hall-amulet` | 4312 in 3 x 15 |
| Extro | `amulet` | 6983 out 3 x 15, 7034 in 3 x 15, 8112 out 3 x 15, 8157 in 3 x 14 |

Kept as steps of the palette, since they are not a fade of the whole screen to or from black: the fade in of the landscape at 171
(the texts above the split are shown before it), the cut to black and the fifteen steps of light of the corridor, the fade of the
colours 0 to 15 at 3750 before the equipment, the changes of the lightning (`from`, the white flashes, toward `lightning-base` and
`roar`), the changes of the amulet toward `magic`, `flash` and `eyes`, and the colours the landscape script fades above the split.
The line colours of the fortress sky and of the plain are those of their tables at once (no `fade` table any more).

## Screens

The black is one entry: the white pixel of a `Shapes` of the scene, tinted black at the opacity and stretched over the logical
frame, from (0, 0) to its width and height, whatever the view (280 x 208, 320 x 240, up to 426 x 240) or the doubled frame of the
menus. Nothing is added at opacity 0. The same entry is drawn by every renderer: no texture of the size of the frame is made, so
nothing is made again when the frame changes (the Android renderer draws one textured quad, as for an image of the frame).

- Menu screens: `menu.MenuScreen.render` and `menu.LauncherScreen.render` draw the page at its colours, then the black. Nothing is
  drawn while the state is black.
- Cinematics: `scene.CinematicScene.render` draws the shot (`cinematic.CinematicDrawing`), then the black of
  `CinematicPlayer.getScreen()`, after the post filters of the dynamic effects.

## Each step

Menus (`menu.MenuScene.update`, `menu.LauncherScene.update`): the fade moves by one field before the page acts. A scene fades up at
its start and after a change of page, and down before a change of page and before it is left; nothing acts during a fade. A fade
down of a black screen is nothing: what follows runs at once.

Cinematics (`cinematic.CinematicPlayer.step`):

1. The fades of the palette of the scene, then its fades of the screen due at the frame: a fade in starts from black, a fade out
   from the opacity found.
2. The script steps.
3. The fade of the screen moves by one field.

After a press that skips: the fades of the scene stop. `skip.every` frames after the press, a fade down of `skip.steps` levels of
`skip.every` frames starts from the opacity found; the cinematic ends one frame after its last level. The colours, the texts and
the strength of the effects stay as they are under the black.

## Edge cases

- A fade down started in the middle of a fade up goes on from the opacity of that moment.
- A fade of the screen of 13 or 11 levels ends black or shown: the original, which lowers each component by one level per step,
  ends there too when no component of the palette is above the number of levels.
- The look in the middle of a fade differs from the original: the black darkens every colour by the same share, where the original
  lowers each component by one level, so its dim colours are black sooner and its bright ones keep their hue less. White goes
  through the same levels in both.

## Display between steps

Nothing is drawn between two steps: the opacity changes by fields, whatever the rate of the screen.

## Tests

Classes of `game/src/test/java/com/b3dgs/lionheart/`.

| Test | What it asserts |
|---|---|
| `view.ScreenFadeTest#testFadeUp`, `#testFadeDown` | Opacity at the start, at each field and at the end of a fade of the menus |
| `view.ScreenFadeTest#testLevelsOfFields`, `#testFromTheOpacityFound` | Levels of several fields, the middle, a cut; a fade from the opacity found |
| `view.ScreenFadeTest#testCoversTheFrame` | One black entry last over the frame of each view and of the doubled frame, the style of the shapes kept |
| `menu.MenuSceneTest#testBlackOverTheFrame`, `menu.LauncherSceneTest#testBlackOverTheFrame` | The black last over the frame of the menu, at a step of the fade up and of the fade down |
| `scene.CinematicSceneTest#testBlackOverTheFrame` | The black last over the frame of each view, at a step of the fade after a press |
| `cinematic.CinematicPlayerTest#testScreenFades`, `#testSkipFadesTexts` | Fades of the screen of the timeline at their frames; the fade after a press, the texts kept under it |
| `cinematic.IntroEffectsTest#testFadeAfterAPress` | The effects keep their strength under the black after a press |
| `cinematic.CinematicFramesTest`, `cinematic.ExtroFramesTest` | Frames against the original; in a fade of the screen the remake may be more lit, never darker |

## To be defined

- The look of the original in the middle of a fade (dim colours black sooner) is not reproduced: the engine has no blending that
  subtracts a colour. Choice taken: the black over the frame.
