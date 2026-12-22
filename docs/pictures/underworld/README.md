# Underworld at low and high tide

Frames of the stages of [underworld.md](../../remake/underworld.md), 320 x 240, normal levels, written by the renderer of the desktop
without a window by `scene.UnderworldStageTest#testFrames` (batch G25, 2026-12-22). The hero is held at the place, the steps are
those since the start of the stage.

| Stage | High tide | Low tide |
|---|---|---|
| `u-1`, the corridor, hero at 36, 26.5 | [u-1-high.png](u-1-high.png), 60 steps: the fish and the turtle at the surface | [u-1-low.png](u-1-low.png), 785 steps |
| `u-1`, the valley, hero at 127, 16.5 | [u-1-valley-high.png](u-1-valley-high.png), 80 steps: he drowns there | [u-1-valley-low.png](u-1-valley-low.png), 785 steps |
| `u-1`, the cave under the valley, hero at 118, 4.5 | | [u-1-cave-low.png](u-1-cave-low.png), 785 steps |
| `u-2`, the logs, hero at 32, 10 | [u-2-high.png](u-2-high.png), 50 steps | [u-2-low.png](u-2-low.png), 242 steps |
| `u-2`, the last ledge under the exit | | [u-2-exit.png](u-2-exit.png), 242 steps |
| `u-e`, the arena, hero at 27.5, 7 | [u-e-high.png](u-e-high.png), 1047 steps | [u-e-low.png](u-e-low.png), 524 steps |

The boss, by `scene.UnderworldBossFramesTest` (block C8):

| Picture | What it shows |
|---|---|
| [u-e-boss.png](u-e-boss.png), 606 steps | The first attack: the eye out of its pit, a bubble that turns around its start, one that leaves to the hero |
| [u-e-turtles.png](u-e-turtles.png), 1250 steps | The boss hidden at high tide, two of its three turtles |

To write them again:

```
mvn -B -q -pl game -am test "-Dtest=UnderworldStageTest#testFrames,UnderworldBossFramesTest" -Dsurefire.failIfNoSpecifiedTests=false -Dlionheart.frames=/tmp/frames
```
