# Stage 7-2 against the original

In the first picture the original is on the left (`original/screenshots/stage13_start.png`, cropped to the view of 280 x 208), the
remake on the right, drawn by `World7BossFramesTest` with `-Dlionheart.frames` in the view of the original, both doubled. The other
pictures show the remake alone. The red behind the trees pulses, so its level is the one of the step drawn.

| Picture | What |
|---|---|
| [start-side-by-side.png](start-side-by-side.png) | The start: the figure asleep on the throne under the stone statue, the first post low on the left, the hero on the floor; the red at its rest |
| [pulse.png](pulse.png) | The same view at the four levels of the red, 1 to 4 from left to right (`TilePulseTest#testLevels`) |
| [fight.png](fight.png) | The remake alone, from left to right: the lava risen 116 pixels while the flyer lives, the figure awake in the throne; the statue object hit by its own shot (flash of 19 steps); the demon with its parts after the change of shape |
| [wide.png](wide.png) | The wide view (426 x 240, map 432 wide, drawn by `WideStagesTest`): the first tile column of the map, blank, stays black as in the original |

The floor, the throne, the statue, the trees and the red behind them have the same shapes and colours, but for the post, which rises. The
sparks over the lava are the ambience of the remake.
