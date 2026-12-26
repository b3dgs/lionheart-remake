# Desert at dawn, by day and at dusk

Frames of the start of `d-1` of [desert.md](../../remake/desert.md) in its three themes and the three views, normal levels,
written by the renderer of the desktop without a window by `scene.DesertStageTest#testFrames`, 30 steps after the start: the
hero landed at his entry, the sand of the ambience runs low over the ground. Each theme is put in a copy of the stage file, so
the pictures and the map are the same in the nine frames. The drawing of the original program is `original/desert/<theme>/preview.png`, next to each row.

| Theme | Original, 280 x 208 | Base, 320 x 240 | Wide, 426 x 240 | Drawing |
|---|---|---|---|---|
| Dawn, the theme of `d-1` | [d-1-dawn-original.png](d-1-dawn-original.png) | [d-1-dawn-base.png](d-1-dawn-base.png) | [d-1-dawn-wide.png](d-1-dawn-wide.png) | [preview.png](../../../original/desert/dawn/preview.png) |
| Day, the theme of `d-2` | [d-1-day-original.png](d-1-day-original.png) | [d-1-day-base.png](d-1-day-base.png) | [d-1-day-wide.png](d-1-day-wide.png) | [preview.png](../../../original/desert/day/preview.png) |
| Dusk, the theme of `d-e` | [d-1-dusk-original.png](d-1-dusk-original.png) | [d-1-dusk-base.png](d-1-dusk-base.png) | [d-1-dusk-wide.png](d-1-dusk-wide.png) | [preview.png](../../../original/desert/dusk/preview.png) |

The quicksand of the pit of `d-1` (columns 32 to 42), with its waves and its bubbles ([desert.md](../../remake/desert.md),
"Quicksand"), the hero placed over it and 30 steps later sinking, base view, theme `dawn`, by
`scene.DesertStageTest#testWavesAndBubbles`: [d-1-pit.png](d-1-pit.png).

To write them again (`-Dtest=DesertStageTest#testWavesAndBubbles` for the pit):

```
mvn -B -q -pl game -am test "-Dtest=DesertStageTest#testFrames" -Dsurefire.failIfNoSpecifiedTests=false -Dlionheart.frames=/tmp/frames
```
