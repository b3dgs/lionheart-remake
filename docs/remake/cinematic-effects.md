# Dynamic effects of the cinematics

An option of the remake that adds moving light, dust, fog and wind to scenes of the intro and to the flight of the extro. The pictures, the texts, the
colours and the timing of the cinematic stay those of the original.

## Scope

Covered: requirement S8 ([requirements.md](../requirements.md)): the option, the nine effects, their places in the intro and the extro, their
arithmetic and their two versions. The cinematics themselves are in [cinematics.md](../reference/specs/cinematics.md):
"Landscape, texts, title, scroll", "Gate", "Corridor", "Hero enters, seen from the back", "Equipment", "Intro part 2 (x_4_int):
castle, dragon, take-off", "Extro part 2 (x_2_ext): flight over the plain". The wind of the extro is that of world 6
([themes.md](themes.md), "Other kinds").

No effect: every other scene of the intro and of the extro, and the original display (`--original`), whatever the option says.

Units: pixels, y downwards, steps of 1/50 second. "Frame" with a number is a frame of the recording, as the numbers of
`intro.json` and `extro.json`; the step of the cinematic is the frame plus the shift of its scene (`cinematic.Timeline`). Colours are from 0 to 1
per channel. "Lit pixels" are those already drawn when the effect runs. Angles of `intro.json` are in degrees, counter-clockwise
from the right; the waves of the formulas are in radians, with the clock in seconds.

| Effect | Scene | What it shows |
|---|---|---|
| `rim` | `landscape` | The lit border of the clouds glows: crests of light run along it, it breathes, it lights the pixels beside it |
| `rays` | `landscape` | The rays drawn in the landscape come alive: shafts brighten in turn, a light runs along them: the sun, the grey rays of the clouds, the glow at its right end |
| `fall` | `gate` | Dust falls from the lintel and the seam of the gate as it opens |
| `candle` | `corridor` | The flame dances and glows, the hall follows its flicker |
| `haze` | `corridor` | A low fog on the floor between the pillars, which passes under the camera |
| `dust` | `corridor` | Motes just over the floor between the pillars, which pass by the camera |
| `wind` | `flight` | Streaks of air behind the ride: light at the push of the legs, strong at the strong beat of the wings |
| `blown` | `flight` | Dust and earth raised from the ground by the same gusts, carried from the right to the left |
| `breeze` | `plain` of the extro | The breaths of wind of world 6, against the flight, behind the dragon and the hero |

## State

**The option.** `dynamicEffects` in `options.json`, a boolean, `true` by default (owner, 2026-12-26; `save.Options`,
`save.OptionsFile`), changed by the row "Dynamic effects" of the display panel of the launcher menu
([launcher.md](launcher.md)). It is the one of the ambience of the play too ([themes.md](themes.md)): off, none of them
anywhere. The effects of the cinematics, off by default before, are on by default with it. A file without it reads as
`true`. A file of the version 1 had a member for the cinematics, off by default, and one for the ambience, on by
default: the option is on if either was on, off only if both were off, and the next save writes the new member only.
`scene.PlayServices.dynamicEffects` gives it, `false` without saves and in the original game.
`scene.CinematicEffects.isShown` is true when there is a renderer and the choice is true; the choice of `scene.Startup`
is "not the original display, and the option". It is read once, when the scene of a cinematic is entered
(`scene.CinematicScene.enter`): a change shows at the next cinematic. The option `view` has no part in the choice.

**What is kept.** An effect keeps nothing from a step to the next. Its values are computed again for each shot, from the script
of the scene and the step.

| Where | What |
|---|---|
| `cinematic.SceneData`, `effects` | The numbers of the scene, by name of effect, read from `intro.json` and `extro.json` |
| `cinematic.CinematicPlayer`, `cinematic.ScriptContext`, `effects` | True when the shots receive effects |
| `cinematic.Shot`, step | The step of the cinematic, set each time the shot is asked |
| `cinematic.Effect` | One effect of a shot: filter, x, y, strength 0 to 1, values of its own parameters |
| `cinematic.GateScript`, `moved` | Frames since the gate moved, negative before |
| `cinematic.FlightScript`, `run` | Passes of the flight run, 0 before the first |
| `cinematic.LineColors`, colours | The colours of the lines of the plain as shown: their level is the strength of `breeze` |
| Renderer | One value per parameter of each filter, replaced at each shot |

**The clock.** `clock` = step of the cinematic / 50, in seconds. It counts from the start of the cinematic, not of the scene, and
goes on during the fade after a press. `fall` and `blown` do not use it: their time is
`age`, the frames since the gate moved, or the passes since the gust started, / 50.

## Constants and tables

The constants of the arithmetic are written twice: as numbers in the shader `cinematics/effects/<name>.frag` and as named
constants in the class `cinematic.effect.<Name>Cpu`. The names below are those of the class. The constants of
`cinematic.SceneEffects` are written once.

### Common

| Constant | Value | Meaning |
|---|---|---|
| `EffectFilter.FARTHEST`, `OPPOSITE` | 4096, -4096 | Limits of a place, in pixels. `clock` is 0 to 4096 seconds |
| `STRENGTH` | 0 to 1 | 0 leaves the picture unchanged |
| `CinematicDrawing.LAYER` | 70 | Layer of the pictures before the first effect |

Shared functions (`cinematic.effect.Shading`, and in each shader that needs them):

- `fract(v)` = v - floor(v). `clamp(v)` keeps v from 0 to 1. `mix(a, b, s)` = a + (b - a) x s.
- `hash(x, y)`, a fixed number from 0 to 1 for a place: a = fract(0.1031 x), b = fract(0.1031 y),
  s = a (b + 33.33) + b (a + 33.33) + a (a + 33.33), result = fract((a + s + b + s) (a + s)). The CPU rounds each operation to
  single precision, to give the numbers of the shader.
- `number(a, b)`, a fixed number from 0 to 1, the same to the last digit on every renderer: p(w(p(a) + w(b))) / 289, with
  w(v) = v modulo 289 and p(v) = w((34 v + 1) v), whole numbers that single precision holds. `hash` differs by some thousandths
  between two renderers, which would put a line of one pixel on the row beside. Only `breeze` uses it.
- `dither(x, y)`, the threshold of a pixel in an ordered dither of 4 x 4: b(floor(x / 2), floor(y / 2)) / 4 + b(x, y), with
  b(x, y) = fract(x / 2 + 0.75 y y). It is from 0 to 0.9375.
- `warm` = clamp(3 x (red - blue)): 1 for a pixel of the flame, 0 for a grey or blue one (`candle`; `rim` and `rays` have their own).
- `wave(p)` = 0.5 + 0.5 sin(p), from 0 to 1.
- `fade(a, from, to)` = s s (3 - 2 s), s = clamp((to - a) / max(to - from, 1)): 1 up to `from`, 0 from `to`.

### rim

`intro.json`, `effects.rim`: 217, 144, 68, the red, the green and the blue of the top colour of the border, from 0 to 255 (owner,
2026-12-27). The filter has them from 0 to 1 (`red`, `green`, `blue`).

The border is found by the colours of the picture. border(colour) = clamp(((r - b) / max(red - blue, 0.1) - 0.4) x 3), r and b those
of the pixel: 1 for the top colour, for the one over it, (232, 176, 102), and for the one under it, (186, 112, 68), 0.87 for
(171, 80, 68), 0.25 for (140, 48, 68), 0 for the dark end of the ramp and for every grey, blue and purple one. The sun, drawn
with the same ramp, glows with it.

For a pixel at (dx, dy) in the picture:

- phase = 0.055 dx - 0.04 dy + 1.2 sin(0.021 dx + 0.05 dy); crest = wave(phase - 3 clock): along a line of the picture the crests are 114 pixels
  apart and go to the right at 55 pixels per second, and they climb; breath = wave(0.012 dx + 1.3 clock);
- light = 0.75 crest^3 + 0.25 breath, from 0 to 1;
- the border: loss = strength x 0.35 x border x (1 - light), colour x (1 - 0.6 loss, 1 - loss, 1 - loss), so that it stays warm; then
  colour = mix(colour, (1, 0.88, 0.56), strength x 0.85 x border x light): it goes to the highest colour, never over it;
- beside it: halo = sum, over the pixels at less than sqrt(11) of it (3 pixels), of border x (1 - distance^2 / 11);
  glow = strength x 0.6 x clamp(0.09 halo) x (1 - border) x light; each channel under that of the top colour goes to it by `glow`.

| Constant | Value | Constant | Value |
|---|---|---|---|
| `LEAST`, `FLOOR`, `RAMP` | 0.1, 0.4, 3 | `CREST`, `BREATH` | 0.75, 0.25 |
| `PHASE_X`, `PHASE_Y`, `SPEED` | 0.055, 0.04, 3 | `DIM`, `KEEP_RED` | 0.35, 0.6 |
| `BEND_X`, `BEND_Y`, `BEND` | 0.021, 0.05, 1.2 | `GAIN`, `HIGH_RED`, `HIGH_GREEN`, `HIGH_BLUE` | 0.85, 1, 0.88, 0.56 |
| `BREATH_X`, `BREATH_SPEED` | 0.012, 1.3 | `REACH`, `END`, `HALO`, `GLOW` | 3, 11, 0.09, 0.6 |

### rays

`intro.json`, `effects.rays`, six numbers per light; eleven lights, the sun first:

| Number | Value | Meaning |
|---|---|---|
| 1, 2 | 167, 90 | x and y of the light in the picture `landscape`, pixels |
| 3 | 30 | Angle of the rays, degrees: up and to the right |
| 4 | 125 | `reach`: half the length of the lit oval, pixels |
| 5 | 62 | `spread`: half its width, pixels |
| 6 | 0 | Tone: 0 for a warm light, 100 for a pale one (`tone` 0 or 1) |

The other lights (x, y, angle, reach, spread, tone): nine pale ones, the grey rays that cross the clouds, 15 97 90 24 16,
185 90 -55 46 22, 232 38 -25 60 22, 348 102 -72 40 20, 395 82 -48 40 20, 410 22 -25 40 16, 520 106 -27 72 22, 614 28 -20 80 22,
772 98 -20 88 22, all of tone 100; and the warm glow at the right end, 910 104 90 26 24 0 (owner, 2026-12-22).

For a pixel at (dx, dy) from the light: u = (dx dirX + dy dirY) / reach, v = (dy dirX - dx dirY) / spread,
f = 1 - (u u + v v). A pixel with f <= 0 is unchanged. Else, with r, g and b the channels of the pixel:

- fall = strength x clamp(2 f): full in the middle half of the oval;
- warm = clamp(2.5 (r - b - 0.1)); pale = clamp(2.5 (g - 0.15)) x clamp(1 - 8 |r - g|) x clamp(1 - 8 (r - b)): a grey pixel is pale, the
  purple of the sky is not; lit = mix(warm, pale, tone);
- beam = wave(9 v - 1.5 clock + 1.4 sin(4 v + 0.7 clock)): two or three shafts across the oval, which brighten in turn;
  flow = wave(6 |u| - 3.8 clock + 1.7 sin(13 v + 0.9 clock)): a light that runs along them, away from the middle;
  shimmer = beam x (0.4 + 0.6 flow), from 0 to 1;
- seen = tone x (1 - warm) x clamp(4 max(r, g, b) - 0.4): a pale shaft shows on what it crosses, the sky too, but not on the black nor
  on the warm pixels;
- gain = fall x (lit x max(shimmer - 0.2, 0) + 0.22 x seen x beam x shimmer); colour = mix(colour, colour of the light, gain), so the
  light never goes over its colour: (1, 0.84, 0.46) for a warm one, (0.78, 0.8, 1) for a pale one;
- loss = fall x lit x max(0.2 - shimmer, 0), at most 0.2: colour x (1 - loss), the red of a warm light by 0.6 loss only.

| Constant | Value | Constant | Value |
|---|---|---|---|
| `WARM_FLOOR`, `WARM` | 0.1, 2.5 | `FLOW_WAVES`, `FLOW_SPEED` | 6, 3.8 |
| `PALE_FLOOR`, `PALE`, `GREY` | 0.15, 2.5, 8 | `SHIFT_WAVES`, `SHIFT_SPEED`, `SHIFT` | 13, 0.9, 1.7 |
| `EDGE` | 2 | `STILL`, `FLOW`, `DIM` | 0.4, 0.6, 0.2 |
| `BEAM_WAVES`, `BEAM_SPEED` | 9, 1.5 | `SEEN`, `SEEN_FLOOR`, `VEIL` | 4, 0.4, 0.22 |
| `SWAY_WAVES`, `SWAY_SPEED`, `SWAY` | 4, 0.7, 1.4 | `KEEP_RED` | 0.6 |
| `WARM_LIGHT` | 1, 0.84, 0.46 | `PALE_LIGHT` | 0.78, 0.8, 1 |

**How much it shows.** With the same picture under it (frames 306 to 615, before the scroll), 2.6 to 4.8 percent of the pixels of
the screen change by more than 24 of 255 in half a second, the border and the rays together, and the largest change of a channel is
113 to 119. The owner saw static rays in the first version (2026-12-27).

### fall

`intro.json`, `effects.fall`: 160, 12 (x and y of the middle of the lintel on the screen), 58 (`width`, half the width of the
lintel), 130 (`height` of the seam under it), 62 (frames the dust falls).

| Constant | Value | Meaning |
|---|---|---|
| `SceneEffects.FALL_FADE` | 15 | Last frames, over which the whole effect fades |
| `MOTES` | 72 | Motes, numbered i from 0; n1 to n4 = hash(i, 1) to hash(i, 4) |
| `DELAY` | 0.6 s | Longest delay: t = age - 0.6 n3. No mote while t <= 0 |
| `LINTEL` | 0.6 | A mote with n4 <= 0.6 leaves the lintel, the others the seam |
| `SEAM`, `SEAM_HEIGHT` | 6 px, 0.8 | Width of the seam, share of its height that motes leave |
| `SWAY_SPEED`, `TURN`, `SWAY` | 3 rad/s, 6.2832, 3 px/s | Sway aside, wider with the time |
| `SPEED`, `FASTER`, `GAIN` | 8 px/s, 26 px/s, 30 px/s2 | Fall: start speed 8 to 34, `GAIN` is half the acceleration |
| `LIFE`, `LONGER` | 1 s, 0.9 s | Life of a mote, 1 to 1.9 s |
| `FADE_IN` | 8 | Full light 0.125 s after its start |
| `LARGE` | 0.7 | A mote with n2 >= 0.7 is 2 pixels wide, the others 1 |
| `RED`, `GREEN`, `BLUE` | 0.3, 0.27, 0.2 | Light added by a full mote |

From the middle of the lintel, a mote is at x = (n1 - 0.5) x W + 3 t sin(3 t + 6.2832 n1), W = 2 x `width` for the lintel and 6
for the seam; y = Y + t (8 + 26 n2) + 30 t t, Y = 0 for the lintel and 0.8 n2 x `height` for the seam. Its light is
min(8 t, 1) x clamp(1 - t / (1 + 0.9 n4)). A pixel adds min(sum of the motes on it, 1) x strength x colour.

### candle

`intro.json`, `effects.candle`: 5 (number of the object in `tables.objects` of the corridor, from 0: the picture `corridor-1`),
12, 16 (x and y of the foot of the flame in that picture, 32 x 95 pixels), 16 (height of the flame in it).

| Constant | Value | Meaning |
|---|---|---|
| `SceneEffects.SMALLEST` | 0.5 px | Smallest `size` |
| `SceneEffects.REST` | 0.5 | Light at rest of `flicker` |
| `FLICKER_SHARES` | 0.25, 0.15, 0.1 | Shares of its three waves |
| `FLICKER_SPEEDS` | 11.3, 17.9, 29.3 rad/s | Their speeds |
| `FLICKER_PHASES` | 0, 1.3, 0.5 rad | Their phases |
| `BELOW`, `ABOVE`, `ASIDE` | -0.1, 1.7, 0.9 | Box of the flame moved, in heights of the flame, from its foot |
| `SWAY_WAVES`, `SWAY_SPEED`, `SWAY` | 4.5, 11 rad/s, 0.2 | Sway of the flame, nothing at the foot |
| `STRETCH` | 0.2 | Share of its height the flame gains or loses |
| `PULSE`, `PULSE_WARM` | 0.05, 0.2 | Light every pixel, and a warm one besides, gains or loses |
| `GLOW_RADIUS`, `GLOW_BREATH` | 6, 0.12 | Radius of the glow in heights of the flame, and its change |
| `GLOW`, `GLOW_PULSE`, `GLOW_LEVELS` | 0.5, 0.15, 12 | Glow at rest, its change, levels of its dither |
| Colour of the glow | 1, 0.6, 0.2 | Red has no constant; `GLOW_GREEN`, `GLOW_BLUE` |

1. flicker = 0.5 + 0.25 sin(11.3 c) + 0.15 sin(17.9 c + 1.3) + 0.1 sin(29.3 c + 0.5), c the clock: from 0 to 1.
   pulse = 2 flicker - 1.
2. Flame: a pixel at (X, h) from the foot, in heights of the flame, h upwards, inside the box, shows the pixel at
   (X - 0.2 l sin(4.5 l - 11 clock), l / (1 + 0.2 pulse) + min(h, 0)), l = max(h, 0). This move does not depend on the strength.
3. Light: colour x (1 + strength x pulse x (0.05 + 0.2 warm)), on the whole screen of the cinematic, at any distance.
4. Glow, around half a height above the foot: near = max(0, 1 - distance / (6 size (1 + 0.12 pulse))),
   g = strength x (0.5 + 0.15 pulse) x near^3, level = floor(12 g + dither) / 12, added in the colour of the glow.

### haze

`intro.json`, `effects.haze`, in units of the world of the corridor: 180, `ground`, the height of the camera over the floor;
304, `side`, how far the pillars are from the middle of the hall (the x of the objects of the corridor, on both sides); 460,
`wall`, where the dark at the sides is whole (owner: past the pillars the fog and the dust must darken away, else the hall
looks too large for the place of its pillars).

| Constant | Value | Meaning |
|---|---|---|
| `SceneEffects.HALL_LIGHT` | 130 px | Shortest reach of the light of the hall (haze and dust) |
| `SceneEffects.LIGHT` | 9 | Reach of the light in heights of the flame. With the data of the corridor it never passes 130 |
| `BLOCK_WIDTH`, `BLOCK_HEIGHT` | 4, 2 px | Block of one density |
| `SHEETS`, `LIFT` | 2, 0.3 | Sheets of fog; the second is at 0.3 of the height of the camera |
| `CLOUD` | 0.45 | Size of a cloud, in distances of the screen (256 units) |
| `SHIFT_X`, `SHIFT_Z` | 19.7, 7.9 | Shift of the clouds of the second sheet, in clouds |
| `DRIFT` | 0.09 clouds/s | Drift aside |
| `SWAY_SPEED`, `SWAY` | 0.23 rad/s, 0.25 clouds | Sway in depth |
| `CLEAR` | 0.42 | Density under which the air is clear |
| `HIDDEN`, `RISE` | 5, 26 lines | No fog in the 5 lines under the vanishing point, full fog from 31 lines under it |
| `THICK`, `DARK` | 0.2, 0.5 | Light of the thickest fog; share of it away from the light |
| `HIDE` | 2.5 | The fog ends on a pixel with a channel of 0.4 or more |
| `LEVELS` | 48 | Levels of the dither |
| `RED`, `GREEN`, `BLUE` | 0.7, 0.6, 0.44 | Colour of the fog |

For the middle (dx, dy) of a block, from the vanishing point, only where dy > 0:

1. For each sheet i (0, 1): far = ground (1 - 0.3 i) / dy; x = dx far / screen / 0.45 + 19.7 i + 0.09 clock;
   z = (far + travel) / 0.45 + 7.9 i + 0.25 sin(0.23 clock + i). Add max(cloud(x, z) - 0.42, 0). `cloud` blends the `hash` of the
   four corners of the cell of (x, z), each share s smoothed as s s (3 - 2 s).
2. haze = the sum x clamp((dy - 5) / 26) x fade(|dx| ground / dy, side, wall): |dx| ground / dy is the place of the floor seen
   there, from the middle of the hall, so the edge of the fog follows the line of the pillars to the vanishing point.
3. near = clamp(1 - distance to the light / lightReach); light = strength x haze x 0.2 x (0.5 + 0.5 near).
4. For each pixel of the block: dark = clamp(1 - 2.5 x its highest channel), level = floor(48 x light x dark + dither) / 48, and
   level x (0.7, 0.6, 0.44) is added.

### dust

`intro.json`, `effects.dust`: 180, `ground`, 304, `side`, 460, `wall`, as for the haze.

| Constant | Value | Meaning |
|---|---|---|
| `SHEETS` | 6 | Sheets of motes across the view, numbered i from 0 |
| `FAR`, `RANGE` | 7, 5.4 | A sheet comes from 7 to 1.6 distances of the screen, then starts again |
| `CELL` | 30 | Size of a cell, units of the world; at most one mote per cell |
| `BAND` | 80 | Motes float from 0 to 80 units over the floor |
| `SHIFT` | 7.3 | Shift of the cells of a sheet |
| `DRIFT`, `DRIFT_SPEED`, `DRIFT_PHASE` | 0.15 cells, 0.31 rad/s, 1.7 rad | Drift aside |
| `FIRST`, `SECOND`, `SECOND_SHEET`, `THIRD`, `THIRD_SHEET`, `THIRD_ROW` | 31, 57, 13, 11, 5, 91 | Places of the numbers of a cell |
| `EMPTY` | 0.62 | Share of the cells without a mote |
| `MARGIN`, `ROOM` | 0.2, 0.6 | A mote is from 0.2 to 0.8 of its cell |
| `GROWTH` | 0.75 px | Half size: 0.5 far away to 1.25 at the nearest |
| `FADE_IN`, `FADE_OUT` | 5, 4 | Full light from 1/5 to 3/4 of the way of a sheet |
| `TWINKLE`, `TWINKLE_SPEED`, `TURN` | 0.6, 1.5 rad/s, 6.2832 | Twinkle: light 0.2 to 1 around 0.6, speed 1.5 to 3.5 |
| `DARK` | 0.5 | Share of the light away from the flame |
| `RED`, `GREEN`, `BLUE` | 0.21, 0.18, 0.12 | Light added by a full mote |

1. For each sheet: come = fract((travel + 0.9 i) / 5.4), distance = 7 - 5.4 come, slide = 7.3 i + 0.15 sin(0.31 clock + 1.7 i).
2. The cell of a pixel is the floor of (dx distance / 30 + slide, dy distance / 30), as (cx, cy). Its numbers are
   n1 = hash(cx + 31 i, cy), n2 = hash(cx + 57, cy + 13 i), n3 = hash(cx + 11 + 5 i, cy + 91).
3. The mote is at (0.2 + 0.6 n1, 0.2 + 0.6 n2) in the cell. It is drawn if n3 >= 0.62 and its height over the floor,
   ground - 30 (cy + 0.2 + 0.6 n2), is from 0 to 80, on the pixels at most 0.5 + 0.75 come from it on each axis.
4. Its light is min(5 come, 1) x min(4 (1 - come), 1) x (0.6 + 0.4 sin(clock (1.5 + 2 n1) + 6.2832 n2)).
5. A pixel adds strength x sum of the motes x fade(|dx| ground / max(dy, 1), side, wall) x (0.5 + 0.5 near) x
   (0.21, 0.18, 0.12), `near` as for the haze: a mote that comes nearer keeps its share.

### wind and gusts

`intro.json`, `effects.wind`: 70, 96 (start of the wind in the picture `ride`), 195 (angle, degrees: to the left and a little
down), 28 (half the angle of the fan, degrees), 150 (`reach`, pixels). `effects.gusts`, by three:

| Gust | First pass | Passes | Strength |
|---|---|---|---|
| 1 | 22 | 36 | 40 % |
| 2 | 76 | 58 | 100 % |

The rows of the flight give the places: the first wing beat, passes 20 to 30, only accompanies the push of the legs, and the ride
leaves the ground at pass 30; the wings go down for good from pass 75 to 90, while the ride goes up the fastest. So the first gust
is light and the second one the strongest of the scene (owner, 2026-12-26).

Strength of a gust at q = passes since its first / its passes, for 0 <= q < 1: min(1, q / 0.15) x (1 - q) x its percent
(`SceneEffects.RISE` 0.15, `FULL` 100). The highest gust counts. The shape peaks at 0.85, not at 1: the most is 0.33 in gust 1
(its pass 6) and 0.84 in gust 2 (its pass 9).

| Constant | Value | Meaning |
|---|---|---|
| `STREAKS` | 24 | Streaks, numbered i from 0; n1 to n3 = hash(i, 1) to hash(i, 3) |
| `SPEED`, `FASTER` | 1.4, 1.8 | Runs per second: 1.4 to 3.2 |
| `START`, `RUN` | 0.22, 0.78 | The head goes from 0.22 to 1 reach |
| `LENGTH`, `LONGER`, `STRETCH` | 0.16, 0.3, 0.4 | Length, in reaches: (0.16 + 0.3 n2) (0.4 + run) |
| `WIDTH` | 0.55 | Width of the start of the streaks, in reaches |
| `CURL` | 0.45 | Curve: at most 0.225 reach aside at the end of the way |
| `THICK` | 0.7 px | Half the thickness |
| `AIR` | 0.8 | Most of the colour of the air a pixel takes |
| `RED`, `GREEN`, `BLUE` | 0.86, 0.9, 0.96 | Colour of the air |

A streak goes in the direction of the wind turned by (n1 - 0.5) x 2 fan. run = fract(clock (1.4 + 1.8 n2) + n3),
head = (0.22 + 0.78 run) reach. For a pixel at `way` along that direction and `side` across it: along = (head - way) / length, and
the pixel is on the streak if along is from 0 to 1 and side differs from (n3 - 0.5) 0.55 reach + (n1 - 0.5) 0.45 way way / reach
by at most 0.7. Its light is (1 - along) sin(pi run). The pixel is mixed with the colour of the air by
min(sum of the streaks, 1) x strength x 0.8.

### blown

`intro.json`, `effects.blown`, four numbers per gust, in the order of `gusts`:

| Gust | x, y | Half width | Passes |
|---|---|---|---|
| 1 | 205, 132 | 40 | 54 |
| 2 | 245, 132 | 55 | 80 |

x is the middle of the ground the grains leave and y its far edge, in the picture `castle`: the ground stays in place, it does not
follow the ride. The last grain is gone after the passes given (`lasts`, in seconds); the wind of the gust ends before. `amount` is
the percent of the gust: grain i of n is raised if i + 0.5 < `amount` x n.

| Constant | Value | Meaning |
|---|---|---|
| `CLOUDS`, `CLOUD` | 14, 200 | Small clouds, numbered from 200 |
| `MOTES` | 110 | Motes and crumbs, numbered from 0. n1 to n7 = hash(i, 1) to hash(i, 7) |
| `RAISED` | 0.3 | A grain leaves the ground after 0.3 n3 `lasts` |
| `SHORTEST`, `LONGER` | 0.35, 0.25 | Its life: (0.35 + 0.25 n4) `lasts` |
| `FARTHEST`, `NEAREST`, `LIGHTEST` | 110 px, 0.3, 0.4 | Its way to the left: 110 (0.4 + 0.6 `amount`) (0.3 + 0.7 n2) |
| `GROUND` | 18 px | Depth of the ground on the screen |
| `CLOUD_LIFT`, `CLOUD_SIZE`, `CLOUD_GROWTH`, `FLAT` | 26, 5, 15 px, 1.8 | Rise of a cloud, its radius at first and what it gains, how flat it is |
| `CLOUD_IN`, `CLOUD_COVER` | 6, 0.6 | Fade in of a cloud, share of its colour a pixel takes |
| `LIFT`, `LOWEST` | 48 px, 0.25 | Rise of a mote: 48 (0.25 + 0.75 n6) |
| `EARTH`, `ARC` | 0.3, 2.4 | A grain with n7 < 0.3 is a crumb of earth, which falls back |
| `FADE_IN`, `FADE_OUT`, `COVER` | 8, 2.5, 0.85 | Fades of a mote, share of its colour a pixel takes |
| `CLOUD_COLOR`, `DUST_COLOR`, `EARTH_COLOR` | (0.6, 0.47, 0.34), (0.76, 0.62, 0.45), (0.4, 0.28, 0.18) | The browns of the ground of `castle`, lighter for what is in the air |

With t the share of its life lived, 0 < t < 1, way = t (2 - t): fast, then slower. x = (n1 - 0.5) x 2 `width` - its way to the left x way.
From y = 18 n5: a cloud is at y - 26 n6 way, a mote at y - its rise x way, a crumb at y - its rise x 2.4 t (1 - t).

1. A cloud has the radius 5 + 15 way, 1.8 times less on y. Its density is clamp(1 - distance / radius) x min(6 t, 1) x (1 - t t). A pixel
   whose density is over `dither` is mixed with its colour by strength x 0.6.
2. A mote is one pixel, a crumb two pixels wide. The pixel is mixed with its colour by min(8 t, 1) x min(2.5 (1 - t), 1) x strength x 0.85.

### breeze

`extro.json`, `effects.breeze`: 3 (lines in 100 square meters), 112 (`wind`, pixels per second), 50 (`flight`, pixels per second, the
mean speed of the lines of the plain). The first two are the `density` and the `wind` of world 6, 0.03 and 7 m/s.

The numbers are those of `view.ambience.WindDrawing`, written with a fixed formula instead of its random source, since an effect keeps
nothing between steps. `lines` = 3 x width x height / 100, in meters, rounded up: 9 in a frame of 320, 12 in one of 426.

| Constant | Value | Meaning |
|---|---|---|
| `MOST`, `NUMBERS` | 24, 11 | Most lines; line i has the numbers 11 i to 11 i + 10, m(k) = number(11 i + k, `count`) |
| `TURN`, `PAUSE` | 2.8, 0.4 s | A line comes back every 2.8 + 0.4 number(11 i, 1) seconds; `count` = floor(clock / turn + number(11 i, 2)) |
| `LIFE` | 1.4 s | It lives 1.4 + 1.4 m(1), somewhere in its turn: m(2) of the time left before it comes |
| `BREATH`, `STRENGTHS` | 7.5 s, 71 | The strength of the wind goes from number(71, n) to number(71, n + 1), smoothly, in 7.5 s |
| `FEWEST` | 0.6 | A line comes if m(3) < 0.6 + 0.4 force, the strength at the start of its turn: as many as in world 6 |
| `LOW`, `FASTER` | 0.3, 1.4 | Its speed: 112 (0.3 + 1.4 force) (1 + 0.5 m(4)) + 50 |
| `SHORT`, `LONGER`, `PIECE` | 60, 90, 4 px | Its length, 60 + 90 m(5), by pieces of 4 pixels |
| `WAVE_SHORT`, `WAVE_LONGER`, `WAVE_HIGHEST` | 110, 150, 7 px | Its wave: 110 + 150 m(7) long, 7 m(8) high |
| `RED` | 0.8667 | Colour of the air, `dff`: red, green 1, blue 1 |

At the middle of its life the middle of a line is at m(6) x width; its row is m(9) x height. The wave belongs to the air, which goes to
the left by `flight`: row + 7 m(8) sin((column + 50 clock) x 6.2832 / length of the wave), rounded. The line is 1 pixel high, of the
opacity 0.5 (1 - 0.5 m(10)) x sin(pi x its age / its life) x sin(pi x place of the piece from an end to the other) x strength.

## Placement

An effect changes what the shot holds before it. What comes after it is drawn over the result, unchanged.

| Scene | Order in the shot | Frames |
|---|---|---|
| `landscape` | Picture `landscape`, **rim**, **rays**, page or title, objects | 171 (first step of light) to 1253 |
| `gate` | Halves of the gate, **fall** | 2533 to 2594, the last of the scene |
| `corridor` | The twelve objects, **candle**, **haze**, **dust** | From 2712 |
| `back` | The corridor and its three effects, then the hero | To the start of `equipment` |
| `equipment` | The same, until the picture `dressing` covers the screen | To 3777: the hall is black from 3778 |
| `flight` | Picture `castle`, **blown**, **wind**, picture `ride` | Dust 5367 to 5420 and 5421 to 5500, wind 5368 to 5402 and 5422 to 5478 |
| `plain` (extro) | Lines of the plain, **breeze**, `dragon`, `hero` | While the lines of the plain are lit, 1196 to 1733 |

**Border of the clouds.** x = - the column of the picture at the left of the screen, y = 0: the crests go with the picture. It is before the
rays, which change the colours it is found by.

**Rays.** For each light, x = its x - column of the picture at the left of the screen of the original, y = its y. The column is 0 before pass 438
of the landscape, then (pass - 438 + 2) / 2, whole: a light moves by one pixel every two steps, with its picture. Every light
with x + reach > 0 and x - reach < 320 is shown, in the order of the data, each with its own filter (`lionheart:rays`, `-2` to
`-8`) and one layer above the one before, the first one above `rim`: a light starts and ends out of the screen, never inside it (owner, 2026-12-25). At most
eight reach the screen at once. dirX = cos angle, dirY = -sin angle. Test: `IntroEffectsTest.testRaysStartAndEndOutside`.

**Fall.** `age` = frames since frame 2533, / 50. The strength is the level of the screen x min(1, (62 - frames) / 15).

**The hall.** The candle is asked with its picture as projected. With (px, py, pw, ph) the picture on the screen:
x = px + 12 pw / 32, y = py + 16 ph / 95, size = max(0.5, 16 ph / 95). The size goes from 1.2 at the first frame to 14.3 at the
last pass. px, py, pw and ph are whole, so the place moves by small jumps, as the picture does.

The haze and the dust are placed at the vanishing point of the corridor, x 160, y 72, with the distance of the screen 256:

- `travel` = camera / 256, camera = 640 + 32 (pass - 1): from 2.75 at pass 3 to 26.125 at pass 190;
- `side` = 304, `wall` = 460: on the last line of the screen (72 under y 72) the fog and the motes start to darken at 121 pixels
  from the middle and end at 184, so they leave the corners of a frame of 320 and never reach the sides of a frame of 426;
- `ground` = 180: the floor is 180 x 256 / d lines under y 72 at the distance d, as the feet of the objects;
- `screen` = 256 (haze only);
- `lightX`, `lightY` = the foot of the flame minus (160, 72); 0, 0 when the candle is not drawn;
- `lightReach` = max(130, 9 x size): 130 at every pass with the present data.

After the last pass the camera stops: fog and motes no longer come nearer, they only drift and twinkle.

**Wind.** x = left of the ride on the screen + 70, y = top of the ride + 96: the wind follows the ride. pass = frame - 5345. Once
the flight has ended (its rows are read) there is no wind.

**Dust of the gusts.** x = its x - the column of the castle at the left of the screen (80 in a frame of 320, 40 in one of 426, `CastleScript.addCastle`), y = its y. When a gust starts, its dust
replaces that of the gust before, all gone by then.

**Breaths of wind.** x = minus the columns shown at each side of the screen, y = 0, over the width of the screen with these columns
and its 234 lines.

**On the frame.** The screen of the cinematic is 320 wide, centred: left = (width of the frame - 320) / 2. Its first line is
(height - 240) / 2 + top of the part - 48: 28 for the first part (144 lines), 8 for the second (208 lines) in a frame of 240
lines. The place of an effect is given to the renderer with these two added, and the effect runs inside that screen and the columns
at its sides that the scene fills in a wider frame (`Shot.getMargin`, [views.md](views.md), "Decisions"), 53 at most: there the
rays reach the screen from -53 to 373 instead of 0 to 320; the landscape has the column of the original in every frame. The
frame of the cinematics is the frame of the play, or 320 x 240 in the original view, whose play is 280 x 208 (owner
2026-12-24, [views.md](views.md), "Decisions"): the screen of 320 x 240 is then whole.

## Each step

At each step, `CinematicPlayer.step`:

1. The step advances by one. The scenes due start.
2. The fades of the scene change the colours, then the script of the scene steps: pass of the landscape, of the corridor (with
   its steps of light) or of the flight, frames of the gate.

At each frame drawn, `CinematicPlayer.getShot`, then `CinematicDrawing.render`:

3. The shot is emptied and receives the step and the colours. The scripts under the scene draw, then the script of the scene.
4. Each script adds its pictures and asks `SceneEffects` for its effects. Nothing is added without the option, without the numbers
   of the effect, or when the level is 0.
5. The level of the screen: sum of the components of its colours / sum of those of the palette of the first picture of the scene,
   over the colours of that palette (16 for the landscape, the gate and the corridor, 32 for the flight), at most 1; 0 if the
   palette is black. It is the strength of the border of the clouds, the rays, the candle, the haze, the dust and the dust of the gusts, and a factor of those
   of the fall and the wind. The strength of the breaths of wind is the same level of the colours of the lines of the plain
   (`LineColors.getLevel`), which fade apart from the 32 colours of the screen.
6. `Shot.add` keeps one effect of a kind: one added again replaces the first. A picture that covers the screen removes the effects
   before it.
7. The items are drawn in order from layer 70. An effect with some strength gives its values to the renderer, each kept in the
   range of its parameter, and is asked after the current layer; the next items go one layer above.

## The two versions

Each effect is a post filter of the engine (`cinematic.effect.EffectFilter`, a `CustomFilter`), named `lionheart:rim`, `lionheart:rays` (and `lionheart:rays-2` to `-8`, the same
shader and CPU version with their own values, for eight lights in a frame), `lionheart:fall`, `lionheart:candle`, `lionheart:haze`, `lionheart:dust`, `lionheart:wind`, `lionheart:blown`, `lionheart:breeze`. `CommandBuffer.effect` runs it after a
layer, on the frame drawn so far, at the logical size, before the scaling to the window. `Startup` registers the sixteen on the
renderer at every start, with or without the option.

| | On the GPU | On the CPU |
|---|---|---|
| Used by | A renderer with shaders: `GlRenderBackend`, Android and desktop | A renderer without: `AwtRenderBackend`, desktop without OpenGL or with `--awt` |
| Version | `cinematics/effects/<name>.frag` | `cinematic.effect.<Name>Cpu`, on packed pixels |
| Work | Every pixel tests every mote or streak | Each mote or streak is tested on the pixels around it only |
| Precision | Single, or that of the device | Double, but `hash`, in single precision |

The renderer takes the version it can run; the game does not choose. The parameters are the same: `originX`, `originY`, `clock`,
`strength`, then those of the effect in the order of its class. The shaders have no `#version` and no precision line, which the
renderer adds.

**Tolerance.** `desktop.EffectsParityTest` compares both on a frame of 160 x 120, 24 cases. A pixel is far when a channel differs
by more than 2 of 255 (`TOLERANCE`); up to 9 pixels of the 19200 may be far (`OUTLIERS`), for the edges of motes and streaks. The
cases of the haze and the dust leave `side` and `wall` at their largest: they do not cover the sides of the hall. The
test needs a display with OpenGL: `xvfb-run -a mvn -B -pl desktop -am verify -DshaderTest=true`. The builds skip it.

**Shader files.** `GameActivity` gives `GlRenderBackend` the resources of the game (`Game.createPlayerResources`), and `Desktop` gives them to the launcher of the engine (`LaunchOptions.withShaders`), where the renderer reads
the shaders by their path.

## Events

| Event | Effect |
|---|---|
| Start of a scene | The effects follow its script. In the hall they come with the fifteen steps of light of the corridor, frames 2712 to 2768 |
| Scene drawn over another (`back`, `equipment`) | The effects of the scene under it stay, under the new pictures |
| Scene not drawn over (`zoom` after `gate`) | The effects of the scene before end at once |
| Fade | The level falls or rises with the colours, by up to 16 levels per component |
| Picture over the whole screen | Opaque, all its colours, from x <= 0 to 320 and over every line: it ends the effects under it |
| Press that skips | The script stops: scroll, camera, pass of the flight and `age` keep their last value. The clock goes on, so rays, flame, fog and streaks still move while the level goes to 0. The motes of the gate stay in the air and fade there |
| End of the cinematic | The shot is empty |

## Edge cases

- **Option off.** No item is added and no renderer is given to the drawing: one layer, no effect stage, the commands of a drawing
  without the option.
- **`--original`.** The choice is false whatever `options.json` says. The effects are registered all the same.
- **Renderer without the effects.** `CinematicDrawing` asks `isSupported`: an unsupported effect is left out and takes no layer.
- **Scene without numbers.** No effect. `candle` needs exactly 4 numbers, `fall` and `wind` exactly 5: with another count they
  are left out, without an error, as `haze`, `dust` and `breeze` with another count than 3. `rim` needs exactly 3. `rays` is read by 6, `gusts` by 3 and `blown` by 4,
  a rest is ignored; a gust without numbers in `blown` raises no dust.
- **Candle not drawn.** The haze and the dust are lit from the vanishing point, over 130 pixels. The present corridor always draws
  it.
- **Candle and pillars.** The candle is applied after all objects, so a nearer picture would not hide its glow. With the present
  data no picture is drawn over the foot of the flame at the passes checked (3 to 33, every twentieth, 189 and 190).
- **Width of the frame.** The rays of a light are the same in any frame, at the place of the light in it. The blocks and the
  dither of the haze, and the dither of the glow, are aligned on the frame, not on the screen of the cinematic. In a frame of 426
  the screen starts at x 53, so their patterns differ from those of a frame of 320.
- **Wrong count of values.** `cinematic.Effect` refuses values that are not those of its filter (`IllegalArgumentException`).
- **Another size of result.** The CPU version put in the output chain only copies the frame, each pixel from the nearest one.
- **Memory.** The CPU version keeps one number per pixel for `rim`, `fall`, `dust` and `wind`, and allocates again only when the size of
  the frame changes.
- **Cost on the CPU.** `docs/game.md` gives, per frame of 426 x 240: candle 1.6 ms, haze 2.2, dust 0.7, wind 0.3, fall
  less; `rim`, `rays` (0.5 before their second version), `blown` and `breeze` are not measured. No test checks them. The cost on a GPU is not established.

## Display between steps

Nothing is interpolated. The shot shows the last step, and the clock is that step: an effect changes 50 times per second at most,
as the pictures of the cinematic. Several frames drawn in the same step show the same pixels.

## Tests

| Test | What it asserts |
|---|---|
| `cinematic.IntroEffectsTest#testNoneWithoutTheOption` | No shot of the intro holds an effect without the option |
| `#testSamePictures` | With it, the same pictures, texts, colours, frames and end |
| `#testRim` | Values, order over the landscape and under the rays, scroll, strength in the fade, none at the gate |
| `#testRays` | Place, values, order over the landscape, scroll, none at frame 1400 |
| `#testRaysStartAndEndOutside` | No light starts or ends inside the screen while the landscape scrolls; eight at most |
| `#testFall` | None before the gate moves, place, `age`, fade over 15 frames, none in the zoom |
| `#testCandleHazeAndDust` | Places and values from the projection of the corridor, order, over every object |
| `#testHallUnderTheNextScenes` | The hero over the effects, the fade, the end under `dressing` |
| `#testWind` | Strengths of both gusts, place on the ride, behind it, none between and after |
| `#testBlown` | Dust of both gusts: place in the castle, amount, duration, behind the wind and the ride, none after |
| `#testFadeAfterAPress` | After a press the strength never rises and falls to nothing |
| `#testFlicker` | From 0 to 1 over 10000 steps, the same at the same step |
| `#testShot` | One effect of a kind, the picture that covers, the count of values |
| `cinematic.ExtroEffectsTest#testNoneWithoutTheOption`, `#testSamePictures` | No effect in the extro without the option; with it the same pictures, colours and frames, effects in the plain only |
| `#testBreeze` | Screen, count of lines and speeds in a frame of 320 and of 426, before the dragon and the hero |
| `#testFades`, `#testFadeAfterAPress` | The wind comes and goes with the colours of the plain |
| `cinematic.EffectsDrawingTest#testEffectAfterItsLayer`, `#testSeveralEffects` | Layers 70 to 76, the part of the frame, the values given to the renderer |
| `#testWideFrame`, `#testPixels` | Centred in a frame of 426 without margin; the effects change pixels inside the screen only, the same in both widths |
| `#testLightMoves` | In half a second, more than 1 percent of the pixels of the landscape change by more than 24 of 255 |
| `#testNoEffectDrawn` | One layer and no stage without a renderer of the effects |
| `cinematic.effect.EffectFilterTest#testSidesOfTheHall` | The fog and the motes whole between the pillars, none at the walls, never more than in an open hall |
| `cinematic.effect.EffectFilterTest` | The sixteen filters, the parameters declared by each shader, registration, no change at strength 0, what each effect may reach, nothing kept between frames, other size |
| `desktop.EffectsParityTest#testShadersAndCpuVersions` | Shader and CPU version alike; run by hand |
| `scene.CinematicSceneTest#testEffects` | The choice read at the entry, the renderer needed, none without saves |
| `scene.GameTest#testCinematicEffects` | From `options.json` to the renderer; none once off, in the original game nor on the original display |
| `save.OptionsFileTest#testDynamicEffects`, `#testFirstVersionEffects` | On by default, written and read again; the old members of a file of the version 1, each combination |

Not tested: the haze and the glow in a frame wider than 320, the shaders inside a part of
the frame (the comparison uses the whole one), the effects on an Android device.

## To be defined

| Point | Choice taken meanwhile |
|---|---|
| Strengths, speeds and colours | Constants, written in each shader and in its CPU class |
| Other effects in the extro | None but the wind of the plain |
| Dust of the gusts: its amount and its colours | Small clouds by a dither, motes and crumbs; browns taken from the ground of `castle` |
| Speed of the flight for the breaths of wind | 50 pixels per second, the mean of the lines of the plain |
| Strength of the wind over the plain | One value every 7.5 s, the mean time of world 6, instead of a random time of 4 to 11 s |
| Smoother motion between steps | 50 changes per second, as the pictures |
| Renderer on the GPU without high precision in its fragment shaders | Not handled: the fog, the dust and the wind would be placed differently |
| "Dusk while walking in the cave", asked by the owner | Read as the fog and the dust on the floor, to show the movement |
| Pictures of the effects for the review | `docs/pictures/intro/effects.png`, `docs/pictures/intro/effects-landscape.png`, `docs/pictures/extro/effects-plain.png` |
