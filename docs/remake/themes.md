# What a theme file holds

The members of a theme file that the original has no use for: tints by group, a filled sky, a layer that moves on y, a ground
given by three numbers, the period of the wave of the water, a sun, particles. Each one is optional, and a file without it
draws the same pixels as before.

## Scope

Covered: requirement T1 ([requirements.md](../requirements.md), "6 Themes", table "Part of a theme"). The members that hold the
display of the original (sky, lists, layers, ground, water, light) are in [copper.md](../reference/formats/copper.md) and in the
Javadoc of the classes of `theme`. The generator that writes a theme is in [editor.md](../editor.md), "The themes".

The themes of the original, of the desert and of Underworld use none of these members. The themes of `worlds/custom/theme/` use
`ground.keys` and `colorDepth`; `day` and `cold` have the sun, `cold` the snow.

Units: pixels, y downwards, steps of 1/50 second, but for the particles: meters (16 pixels) and seconds. A colour is `rgb` or
`rrggbb`. A speed in the file is a part of the camera: 1 with the tiles, 0 fixed on the screen.

## State

Nothing is kept in a save nor in the options. A theme is read once, when its stage is loaded (`theme.ThemeFile`, then
`theme.ThemeParts`). A member with a wrong type, out of its bounds or unknown in a new object is refused: the stage is not
loaded, the message has the file, the line and the member.

The particles are the only thing that moves by itself: they are in the drawing (`view.AmbienceDrawing`), not in the play. The
play never reads them nor their random source.

## Constants and tables

| Member | Values | Default | Class |
|---|---|---|---|
| `colorDepth` | 4 or 8 bits per component of the colours that the game computes | 8 | `ThemeFile` |
| `tints.groups.background`, `.foreground`, `.enemies` | `color`; `amount` 0 to 1 | No tint; `amount` 0.5 | `ThemeGroups`, `ThemeTint` |
| `sky.fill` | `true`: the entries between two stops are mixed; 4,096 entries at most (`MAX_FILL`) | `false` | `ThemeSky` |
| `layers.list[].rise` | `num` from -`den` to `den`, `den` 1 to 1024 | 0 | `ThemeRise` |
| `ground.keys` | The colours by which the picture is read, as `keys` of a layer; needs `colors` | `colors` | `ThemeGround` |
| `ground.speeds` | `far` and `near` 0.01 to 8, `stretch` 0.1 to 10; in place of `periods`, never both | `stretch` 1 | `ThemeSpeeds` |
| `water.period` | Steps of a whole wave, 16 to 4096; refused beside a `tide`, which has no wave | 256 | `ThemeWater` |
| `light.image` | Any picture of the resources: `panel/moon.png`, `worlds/custom/theme/sun.png` | None | `ThemeLight` |
| `ambience` | `kind` `snow`, `embers` or `dust`; `density` 0.002 to 1 particle per square meter; `color`; `wind` -10 to 10 m/s, positive to the right | None; `wind` 0 | `ThemeAmbience` |

```json
{
  "colorDepth": 4,
  "sky": {"fill": true, "stops": [{"line": 0, "first": "05c"}, {"line": 160, "first": "bef"}]},
  "tints": {"groups": {"background": {"color": "138", "amount": 0.4}, "enemies": {"color": "a22"}}},
  "ambience": {"kind": "snow", "density": 0.25, "color": "fff", "wind": -0.6}
}
```

**Limits of the Amiga.** A colour written in the file is shown as it is written. `colorDepth` rounds the colours the game
computes, those of a filled sky and of a tint, to 4 bits: the 4,096 colours. An entry of the sky is one line of the picture, so
its colour changes once per line. The check of the generator (`editor.theme.AmigaLimits`) counts a filled sky or a tint without
`"colorDepth": 4` as out of the limits.

**Kinds of particles.** Squares in two depths, half of the density each. A particle reaches its speed in less than a second
(`DRAG` 3 per second). The speed is on y, positive upwards.

| Kind | Far: side, speed, part of the wind, opacity | Near: side, speed, part of the wind, opacity | Stops on the water |
|---|---|---|---|
| `snow` | 1 px, -1.2 m/s, 0.6, 0.8 | 2 px, -2.0 m/s, 1, 1 | Yes |
| `embers` | 1 px, 0.8 m/s, 0.6, 0.7 | 2 px, 1.5 m/s, 1, 1 | No |
| `dust` | 1 px, -0.05 m/s, 0.6, 0.4 | 1 px, -0.15 m/s, 1, 0.8 | Yes |

**The sun.** `worlds/custom/theme/sun.png`, 40 x 40 pixels, three colours from its edge to its middle (`fc7`, `fe9`, `fff`) mixed by
a pattern of 4 x 4 pixels, drawn by `editor.theme.SunPicture`. As the moon, it takes its colours from the sky of the theme: a
colour of the picture is replaced by the sky some entries lower. The generator places it at x 200, line 10, its three colours
36, 50 and 64 entries lower.

## Placement

From back to front: sky, light, layers, ground, tiles, actors, hero, waves, particles (`StagePicture.LAYER_AMBIENCE`), the hole of
the mask of a change of scene, panel. The three views have the same members; the density is by square meter, so a larger view
holds more particles.

**Tints.** A colour goes to `color` by `amount` of the way, each component rounded.

| Group | What takes it |
|---|---|
| `background` | Sky, light, layers, ground, water |
| `foreground` | Tiles |
| `enemies` | Every actor: enemies, platforms, pickups, shots, bosses |
| None | Hero, his mount, particles, panel |

The tint is the last change: after the lists of colours by line and after the colours under the water.

**Speed of a layer on y.** At the lowest camera the layer is at the line of its `place`. With the camera `c` pixels higher it is
`c x num / den` lines lower, rounded down, added to the movement of its anchor. A layer that starts at the top of the screen and
ends at an anchor keeps its first line, its end moves.

**Ground.** The line `n` of `lines` follows the part `far + (near - far) x (n / (lines - 1)) ^ stretch` of the camera. With `stretch`
1 the speeds go evenly from the horizon to the front; more, the far lines stay slow longer. The period of the line is its
speed x `divisor` / the speed of `scroll`, rounded.

| List | Lines | Periods | `speeds` that give it |
|---|---|---|---|
| Marsh of 1-1, 1-2, 1-3, lava of 4-1 | 96 | 161, 165 ... 541, 4 more per line | `far` 0.3145 (161 / 512), `near` 1.0566 (541 / 512), `stretch` 1 |
| Sand of the desert | 128 | 161, 165 ... 669, 4 more per line | `far` 0.3145, `near` 1.3066 (669 / 512), `stretch` 1 |

The list computed for the marsh is the one of the original on its 96 lines, without any difference (`ThemePartsTest.testSpeeds`). A
line repeats after half its period: the picture of the marsh has its seams at the periods of the original, so other speeds show
seams until a picture is drawn for them.

## Each step

`StagePicture.step` moves the particles once, after the camera, in the rectangle that the view shows at the end of the step:

1. The surface is the middle of the waves; without water, none.
2. The particles move by 1/50 second, those that leave the view come back by its other side. The first step fills the view.
3. Snow and dust under the surface are removed.

The source is a `RandomSource` of the drawing with the seed `AmbienceDrawing.SEED`: the same stage and the same camera give the same
particles. Nothing is created by a step or a picture.

The wave of the water follows `period` in `actor.WaterLine`: at the step `n` its line is the one of the entry `n x 512 / period` of the
sine table of the original. The pictures of the waves and the wobble under the surface keep the steps of the original.

## Edge cases

- A group with `amount` 0 is as a group that is not named.
- `sky.fill` with one stop: one colour, nothing to mix. The entries before the first stop have its colours, after the last one too.
- The mean of the two colours of a filled entry is the one of what is shown, never rounded: no line of the screen has it, it is
  what the eye sees of both.
- `speeds` with a `scroll` that does not go to the right, or a ground of less than two lines, is refused.
- A boss part that takes the colours of another theme (`PictureSetup.withColours`) keeps the tints and the particles of its stage.
- A picture baked in its own colours, as a boss, is tinted by a change of its colours at loading (`view.SheetTint`).

## Display between steps

The particles are drawn between their two last places, as the actors. The rest has no movement of its own.

## Tests

| Test | What it asserts |
|---|---|
| `ThemeFileTest`, `ThemeGroupsTest`, `ThemeSkyTest`, `ThemePartsTest`, `ThemeWaterTest`, `ThemeAmbienceTest` | Each member read, its default, its refusals; the filled sky; the list of the marsh |
| `GroupTintsTest` | Each group alone takes its tint, the rest keeps its pixels |
| `WaterLineTest.testPeriod` | The wave at another period |
| `ThemeMembersTest` | The layer moved on y, the filled sky in the picture |
| `AmbienceDrawingTest` | The density of each kind, the water, the same particles from the same seed, the picture |
| `StagePictureTest`, `StageScreensTest` | The stages of the original, without any of these members, unchanged |
| `ThemeMakerTest`, `SunPictureTest` | The four themes and the sun are the bytes that the tools write |

## To be defined

| Point | Choice taken |
|---|---|
| Tint of the enemies | Every actor takes it, platforms and pickups too |
| Dawn and dusk | They keep the moon of 1-1 |
| Snow, embers, dust | The values of the table above, seen on 1-1; no stage uses `cold` yet |
| Speeds of a ground of the remake | No theme uses `speeds`: a picture has to be drawn for them |
