# What a theme file holds

The members of a theme file that the original has no use for: tints by group, a filled sky, a layer that moves on y, a ground
given by three numbers, the period of the wave of the water, a sun, an ambience (leaves, fog, rain, dust, sand, drops, wind,
wisps, fireflies, embers, snow); and the slide from a theme to another one. With them, one member of the original that no format has:
the red pulse of 7_2. Each one is optional, and a file without it draws the same pixels as before.

## Scope

Covered: requirements T1 ([requirements.md](../requirements.md), "6 Themes", table "Part of a theme") and S10 (the ambience of the
worlds). The members that hold the
display of the original (sky, lists, layers, ground, water, light) are in [copper.md](../reference/formats/copper.md) and in the
Javadoc of the classes of `theme`. The generator that writes a theme is in [editor.md](../editor.md), "The themes".

The themes of the worlds of the original, of the desert and of Underworld have an `ambience` ("Ambience of the worlds") and none of
the other members, but for 7-2 its `pulse`. The themes of `worlds/custom/theme/` use
`ground.keys` and `colorDepth`; `day` and `cold` have the sun, `cold` the snow.

Units: pixels, y downwards, steps of 1/50 second, but for the ambience: meters (16 pixels) and seconds. A colour is `rgb` or
`rrggbb`. A speed in the file is a part of the camera: 1 with the tiles, 0 fixed on the screen.

## State

Nothing is kept in a save. The only option is `dynamicEffects` of `options.json` (`save.Options`, `true` by default), one for the
ambience and the effects of the cinematics: the row "Dynamic effects" of the display panel of the launcher menu
([launcher.md](launcher.md)). With `false`, and always in the original game, no ambience is
created (`view.PictureOptions.ambience`). A theme is read once, when its stage is loaded (`theme.ThemeFile`, then
`theme.ThemeParts`). A member with a wrong type, out of its bounds or unknown in a new object is refused: the stage is not
loaded, the message has the file, the line and the member.

The pulse has no state: its colour comes from the steps of the play, whatever the options, the original game too.

The ambience is the only thing that moves by itself: it is in the drawing (`view.ambience.AmbienceDrawing`), not in the play. The
play never reads it nor its random source. A slide between two themes is there too (`view.ThemeSlide`): one count of steps.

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
| `ambience` | `kind` `snow`, `embers`, `dust`, `sand`, `leaves`, `fog`, `rain`, `drops`, `wisps`, `fireflies` or `wind`; `density` 0.002 to 4, things per square meter, for `dust` and `sand` the grains just over their floor in each of two depths, where the puff is the thickest, for `leaves` the mean number in the air of a view with trees, for `rain` the number in the strongest one, for `drops` the places that drip at once, for `wisps` those that live at once where all is open air, for `fireflies` those that shine at once in a view with a ground, for `embers` those in the air, as if all of them were in the 10 m over the lava, for `fog` the opacity of its thickest part; `registers`, 1 to 8 registers of the palette of the tiles, 1 to 63 each, from the darkest tone to the lightest; `wind` -10 to 10 m/s, positive to the right; `gusts` 0 to 1, the part of the wind and of the strength that comes and goes | None; `wind` 0; `gusts` 0 | `ThemeAmbience` |
| `pulse` | `register` 1 to 63, of the tiles and of the objects; `pace` 0.001 to 256, places by step; `length` 1 to 4096 places; `stops`, each `from` its first place, the first one 0, and `color` | None | `ThemePulse` |

```json
{
  "colorDepth": 4,
  "sky": {"fill": true, "stops": [{"line": 0, "first": "05c"}, {"line": 160, "first": "bef"}]},
  "tints": {"groups": {"background": {"color": "138", "amount": 0.4}, "enemies": {"color": "a22"}}},
  "ambience": {"kind": "snow", "density": 0.25, "registers": [2, 1], "wind": -0.6}
}
```

**Limits of the Amiga.** A colour written in the file is shown as it is written. `colorDepth` rounds the colours the game
computes, those of a filled sky and of a tint, to 4 bits: the 4,096 colours. An entry of the sky is one line of the picture, so
its colour changes once per line. The check of the generator (`editor.theme.AmigaLimits`) counts a filled sky or a tint without
`"colorDepth": 4` as out of the limits.

**Ambience of the worlds.** Written by the converter (`convert.theme.Ambience`), the same for each theme of a world, so for the
three hours of the desert too (`convert.desert.ThemeFiles`) and for
the six themes of Underworld (`convert.underworld.ThemeFiles`). The two stages of world 7 have each its own.

| World | `kind` | `density` | `registers` | `wind` | `gusts` |
|---|---|---|---|---|---|
| 1, the swamp | `leaves` | 0.0063 | 7, 6, 4, 3, 2, 1 | 0.8 | 0.5 |
| 2, the spider cave | `fog` | 0.44 | 2 | 0 | 0.3 |
| 3, the ancient town | `rain` | 0.6 | 2, 1 | -4 | 0.6 |
| 4, the lava | `dust` | 1.5 | 6, 2, 1 | 1.6 | 0.5 |
| 5, the forest (5-1) | `fireflies` | 0.011 | 2 | 0 | 0 |
| 5, the airship (5-e), and 6, the dragonfly | `wind` | 0.033 | 1 | -7.7 | 0.7 |
| 7, the citadel (7-1) | `drops` | 0.0088 | 5, 4, 2, 1 | 0 | 0 |
| 7, the hall of Norka (7-2) | `embers` | 0.2 | 8, 14, 1 | 0 | 0 |
| 8, the secret stage | `wisps` | 0.00825 | 12, 2, 1 | 0 | 0 |
| Desert | `sand` | 4 | 4, 2, 1 | -4 | 0.5 |
| Underworld | `drops` | 0.015 | 5, 28, 30, 22 | 0 | 0 |

**Gusts.** `view.ambience.Swell` goes from a random strength to another one, each in 4 to 11 seconds, slow at both ends. With the
strength `s` and the gusts `g`, the wind is `wind x (1 - g + 2 g s)` and the strength of the ambience `1 - g + g s`: a
grain or a line of wind that comes is shown by it, the fog is as thick as it,
and so are the puffs of the dust and of the sand. The rain takes the wind only; its strength is the
one of its showers ("Rain"). The embers take both: more leave the lava in a gust. The drops, the wisps and the fireflies take neither.

**Snow.** Squares in two depths, half of the density each, the far ones in the darkest register, the near ones in the
lightest (`FallField`). They go straight, at their speed and with the wind, down to the water. The speed is on y, positive upwards.

| Kind | Far: side, speed, part of the wind, opacity | Near: side, speed, part of the wind, opacity |
|---|---|---|
| `snow` | 1 px, -1.2 m/s, 0.6, 0.8 | 2 px, -2.0 m/s, 1, 1 |

**Other kinds**, each at the depth 0.6 (behind the tiles) and 1 (before the tiles, over the actors and the heroes), the wind in the same part:

| Kind | Behind the tiles | Before the tiles | What it does |
|---|---|---|---|
| `leaves` | The small one, falls 0.28 to 0.45 px by step | The three, 0.45 to 0.72 px by step | Swings by 9 to 14 px on each side in 2.2 to 3.8 s, tilts with its swing (9 pictures), falls slower at the ends. Opaque |
| `rain` | None | All the drops, the splashes and the lightnings | See "Rain" |
| `fog` | None | Banks of three clouds of 224 x 80 px on the ground | See "Fog" |
| `dust`, `sand` | Half of the grains; the lines of wind of `sand` | The other grains, low clouds | See "Dust and sand" |
| `drops` | None | All the drops and their splashes | See "Drops" |
| `wisps` | None | All of them, a glow and a heart | See "Wisps" |
| `fireflies` | Four of ten, at the depth 1 too | The others | See "Fireflies" |
| `embers` | None | All of them | See "Embers" |
| `wind` | Half of the lines, at random, at the depth 1 too | The others, under every actor, shot and hero: 60 to 150 px, 1 px high, opacity 0.5 at most | A line lives 1.4 to 2.8 s, follows a wave of 7 px at most, its ends fade; up to 1.5 s before it comes back elsewhere |

**Colours of the ambience.** The Amiga draws the tiles and the objects with the same palette, and its copper changes the registers of
that palette on each line of the screen ([copper.md](../reference/formats/copper.md), "Colours"). An ambience is drawn the same way:
its pictures hold registers, never colours, and go through the line palette of the tiles of the view. A pixel of the register 2 has
the colour of a pixel of a tile of the register 2 on the same line, at any height of the camera, under the water, in the tint of the
group `foreground`, in a slide to another theme (the mixed colours, for the ambience of both themes) and with any `colorDepth`.

`registers` lists them from the darkest tone to the lightest. The tones of a drawing are spread over the list
(`ThemeAmbience.getRegister(tone, tones)`); a drawing of one tone has the last one. The registers of a world are in its theme,
`tints.palette`, counted from 0; 0 is the sky and is refused; those of the tiles are 1 to 7 with two playfields, 1 to 15 with one,
1 to 31 in Underworld, where the tiles and the actors have one palette.

To draw an effect, give `view.ambience.TilePictures` what makes its pictures (one is made in the step that gives it), then add them
to the frame; it sets the index map and the line palette, the effect sets the place, the opacity and the layer, never a tint:

```java
pictures = new TilePictures(setup.textures(), List.of(() -> TilePicture.dots(theme.getRegister(0, 1))));
pictures.add(commands, air, 0, 0, 0, 1, 1).position(x, y).scale(4.0F, 1.0F).alpha(opacity).layer(layer);
```

| Picture | For | Example |
|---|---|---|
| `TilePicture.solid(width, height, registers)` | Small pictures drawn as a tile: a register by pixel, 0 for a hole; pictures of a movement side by side in one sheet | `LeafPictures`, `DropPictures` |
| `TilePicture.shaded(width, height, register, opacities)` | One register, an opacity by pixel: a fog, a cloud, a drop that fades | `FogDrawing`, `RainPictures` |
| `new TilePicture(width, height, registers, opacities)` | Both by pixel | `BoltPictures`, `WispPictures`, `FireflyPictures` |
| `TilePicture.dots(registers)` | One pixel by register, stretched by `scale`: lines, grains | `WindDrawing`, `ParticleDrawing`, `DustDrawing`, `EmberDrawing` |

With an opacity under 1 the colour of the tile is blended over what is behind. On the desktop without OpenGL, a view full of fog
costs about 1.2 ms more by layer of pixels than without fog at 426 x 240: count the pixels. The banks of the fog cost 0.4 ms on
average, a downpour 0.15 ms, the dust and the sand 0.4 ms, the wisps 0.05 ms, the drops of a ceiling nothing that can be
measured; their places take 5 ms at the load of `u-1`.

**Leaves.** `LeafPictures` holds three drawings of leaves in the style of the trees of the tiles (a broad leaf of the bushes, a
leaflet of a palm, a small leaf), 5 to 11 pixels long, by tilt: light on the side of the sky, a dark rib, a black stem, a dark edge
below. Six tones: the registers 7, 6, 4, 3, 2, 1 of the swamp.

A leaf comes from a tree, at a random time, never from the sky. `Foliage` finds the places once, when the stage is loaded, in the
tiles and in their picture. The trees and the ground have the same registers, so the shape tells them apart. A place is 4 lines
under the top of something drawn:

- with 16 lines of sky over it, 6 lines drawn from its top and a ground 32 lines or more under it, none in between;
- wide: in the 24 columns on each side, 30 of the 49 have such a top within 24 lines of it.

So the crowns of the palms, the bushes and the heads of the climbing plants give leaves; the ground, what hangs under it, the
trunks, the stems, the ropes and their posts, the stumps and the spikes do not. It takes 10 to 60 ms by stage.

A leaf comes from a place of the view, or 32 px above it or beside it on the side of the wind. It appears in 0.4 s over the
foliage; the small ones are behind the tiles, so they come out from behind their tree, and those of a wide bush are seldom seen.
As many come as keep `density` leaves by square meter in the air of a view with trees on average, at rest as in a run: by step,
1.315 x `density` x (area of the air that goes through the view, square meters) x (strength of the gust). They fall from the crowns,
not from the top of the view, so each one is seen for a shorter time than a leaf that crosses the view: 1.315 makes up for it. With
less than 48 places, about half a palm, there are fewer in proportion; without any tree, none comes. The waits are random
(exponential, 4 times the mean at most), so there are seconds without any leaf. At the top of a gust (strength over 0.85), 0 to 2
others come with one, within 30 px of its place on each side and above. A crown (96 px on each side of a place, 48 px over and under
it) gives 4 leaves of a depth in 10 s at most, so no row falls from it. A leaf ends out of the view, on a ground, where it lies 1 to 3 s and goes in the last 0.6 s, or in the water, where it falls at 0.4 of its speed and fades in 14 lines. 16 leaves by
depth at most. A stage starts without leaf.

| Stage | Leaves by minute in the wide view, camera at rest, at five places |
|---|---|
| 1-1 | 23.7, 22.5, 23.7, 22.7, 22.9; none in the sky at its start |
| 1-2 | 23.3, 23.2, 23.9, 21.8, 23.6 |
| 1-3 | 17.5, 24.2, 22.7, 17.7, 23.2 |
| 1-e | None: its tiles draw the boss only |
| Training | 22.5 and 17.4 at its two palms, none at three other places |
| Random level, seed 1 | None, 17.7, 17.4, 18, 17.1 |

At the fifteen places of 1-1, 1-2 and 1-3 there are 2.4 at once on average, from 1.6 to 3.2 by place, and none for 15 % of the time,
from 8 to 28 % by place. In ten hours at each place, 12 at most came from one crown in 10 s, both depths together, and 8 at most at twelve
of the places.

**Fog.** Banks here and there on the ground, clear air between them (`FogField`). `density` is the opacity of a cloud where it is the
thickest; the colour is the light tone of the stones of the cave, the register 2. A cloud (`FogBanks`, three pictures) is the
thickest 12 px over the ground, thin 50 px over it, clear at its edges, and has no small detail: two pixels side by side differ by
4 % of its opacity at most.

- A bank comes at a random time on a random ground (the top of a tile, not under the water) of a random column, in the view and up
  to 224 px on each side and 72 px above and under it. One is there for 420 px of width where the camera arrives, less
  where there is no ground; 1.35 new ones come for one that goes. None comes at less than 360 px from a cloud at about the same height (128 px).
- Its three clouds are within 70 px of its middle. Each one comes in 4 to 7 s, stays 3 to 14 s and goes in 4 to 7 s. All drift the
  same way, each at its own speed, 2.75 to 8.25 px by second, and with the wind. None goes up nor down.
- Where the camera arrives, the banks came before, so they are met whole. A stage starts with a
  bank around the view, if the column chosen has a ground.
- 24 clouds at most. A third of the time a view of 2-1 with a ground has no fog, else about half of its width has some, low.

A cloud is drawn at a whole pixel, as the tiles. Since it is soft, its move by a pixel changes a pixel of the screen by 3 of 255 at
most, by 1 or none in nine steps of ten: no jerk is seen. Its opacity goes between two steps as its place.

The actors and the hero stand in the fog. It is low, so it covers his legs and hardly his head, at 0.44 where it is the thickest: he is
read in it ([fog-hero.png](../pictures/ambience/fog-hero.png), 2-1).

**Dust and sand.** `DustDrawing`: one effect, on two floors.

| | `dust` | `sand` |
|---|---|---|
| Floor, from which the height is counted | The surface of the water of the stage, the lava in 4-1; without water, the ground | The ground, up and down its slopes; the water where a column has no ground |
| Grains behind the tiles: width, mean height, part of the wind, opacity | 1 px, 76.8 px, 0.6, 0.8 | 2 px, 20 px, 0.6, 0.8 |
| Grains before the tiles | 1 px, 57.6 px, 1, 1 | 3 px, 14 px, 1, 1 |
| Low clouds, half as large as those of the fog, one for 90 px: size, opacity, part of the wind | 112 x 40 px, 1, 0.5 | The same |
| Lowest line | The floor | 8 px under the edge of the ground, before its dark stones |
| Lines of wind ("`wind`" above), behind the tiles | None | 0.05 by square meter |

- **Height.** Just over the floor there are `density` grains by square meter in each depth, 0.37 times as many at the mean height,
  0.14 times at twice that height, and so on (exponential), none over six times. The height is the one in the level, wherever
  the camera is. In 4-1, on average in time and for both depths: 1.14 grains by square meter in the 32 lines over the lava, 0.74 from 32
  lines, 0.26 from 100 lines, at the height of the platforms, 0.06 from 200 lines, 0.015 from 300 lines, near the top of the stage.
- **Puffs** (`Puffs`). The air is cut in parts of 112 px, each going from a random value to another one in 3 to 9 s; joined
  smoothly they give the part of the dust that is there at a column, 0 in clear air, the strength of the gust in a puff. They go
  with half of the wind, the grains go through them. A grain is seen where there is more dust than its own random rank, a cloud as
  much as there is dust; both come and go in half a second or more.
- **Tones.** Three, dark, middle and light: half of the grains are dark, to be seen before the sky and the lava, half are light, to be
  seen before the stones; the clouds have the middle one. In 4-1: the shade of the stones, and the orange and the yellow of the
  light of the lava on them. In the desert: a shade and two lights of its sand, so each hour has its own colours.
- **On the ground.** A grain goes up and down with the ground, 6 px by step at most. Where the ground ends or a wall starts, it goes away
  in half a second and comes elsewhere, over one of the grounds of a column, from 72 px above the view to 72 px under it. A cloud is drawn
  by columns of 8 px, each on its own ground, 0.6 times as strong by column after the end of the ground.

**Rain.** All of it is before the tiles, over the actors and the heroes, wherever the view is in the level (`RainField`). A drop falls to the first
ground, slope or water under it and ends there in a splash. Another drop starts 12 to 72 px under that ground, before the
stones, and comes in 24 px; so it rains as much under a floating rock or a bridge as over it. No drop falls in the water.
The drops and the flakes of the snow are particles of the engine (`FallField`, over its `Precipitation`): as many by square meter wherever
the camera goes. The drops have several sizes: the largest fall 20 % faster and the smallest 20 % slower than the middle one, and the
larger the drop that lands, the more often its splash is a wide one. The wind carries all of them as much.

| | Drizzle | Downpour |
|---|---|---|
| Strength of the shower | 0.12 | 1 |
| Part of `density` that falls | 0.12 | 1 |
| Length of a drop | 4 or 6 px | 14 px |
| Speed, each drop 20 % more or less | 5.5 px by step | 9 px by step |
| Opacity of the head, the tail fades to 0.15 of it | 0.48 | 0.7 |
| Splash, 12 steps in 4 pictures | Most are 9 px wide, 3 high | Most are 11 px wide, 5 high |

Between both, each value goes with the strength. The drops lean with the wind.

`Showers` makes the weather from its own random source, so it is the same in every view:

- Dry times of 12 to 40 s, showers of 30 to 80 s; the first shower comes 1 to 12 s after the start of a stage.
- A shower comes in 5 to 10 s and goes in 5 to 10 s. In it the strength goes from a random value to another one, each in 5 to 14 s.
- Four showers of ten are storms.

**Lightnings** (`Lightning`). In a storm, while the strength is 0.55 or more, one falls every 4 to 14 s, about one a
minute in the whole. The bolt is a jagged line of pieces of 16 lines (`BoltPictures`), from over the view, through the open
sky, to the first ground, slope or water. The ground is 72 px or more under the top of the view; plants and stones may cover the
last 40 px. The core is 1 px of the lightest register, the gleam on both sides of the one before. One or two thin branches of 2 to 5
pieces end in the sky. Eight columns are tried; where no sky is open down to a ground, as in a hall, no lightning falls. It is seen
20 steps, weaker once in between, and three splashes are at its foot. Its thunder starts with it; the rain
is heard as strong as it is drawn ([sound.md](sound.md), "The rain").

Its light (`ThemeScenery.flash`) is in the colours by line, as a change of the palette: each colour goes to the lightest register of
the ambience on its line, by 0.4 of the way for the sky, the layers and the ground, by 0.2 under the water, for the tiles and for the actors. It is there at
once and goes away in 16 steps. For the eyes of the player there is one flash by lightning, so one in any second, never more
than 0.4 of the way, so never white. The hero, the moon and the waves keep their colours.

**Drops.** Water that falls now and then from the ceilings of Underworld and of the citadel, 7-1 (`DropField`). `density` is the number of places that drip at once by
square meter of the view: 0.015 gives 6 in the wide view, half of them with a drop at a time on average, none at some times. The citadel
has 0.0088, 4 places: counted over an hour, 1.3 drops at once at its foot and 2.4 under its upper floors, four at most, none for
20 and 2.5 % of the time.

*Where.* `Ceilings` finds the places once, when the stage is loaded, in the tiles and in their picture. In each column:

- Under a solid tile, or a ground of one tile, with a free way of 48 px at least to a ground or to the bottom of the level. What is
  between two solid tiles is stone, not air.
- The stones are often drawn lower than their solid edge, 14 px in `u-2`. So the place is under the lowest light pixel (light 102 of
  255 or more, over the one of the walls behind) in the 24 px under the edge, with 12 dark px under it and beside it: the tip of a stone.
  Without a light pixel there, and without a tip in 16 px on each side, it is the edge itself.
- A wall of bricks is no ceiling. With 20 light pixels or more in the 32 lines under a tip and 8 columns on each side of it, the tip is
  a joint or a shade of a light wall, as in the tower of 7-1, and gives no place. The most under a tip of Underworld is 17.
- Where nothing solid is over the ground, as at the start of `u-1`: under the tips (light 60, 24 dark px) of what hangs from the top of
  the level, the plants and the stalactites, down to 0.6 of the way to the ground. Only where something is drawn in the 3 highest
  tiles of the column: nothing hangs from the open sky over the tower of 7-1.

*When.* Each leak takes a random place in the view, 24 px beside it or 72 px over it, 32 px at least over the water and over the
bottom of the view. Six of ten give one drop, the others 3 to 9 in the same place, 0.4 to 2.6 s from a splash to the next drop. Then the leak
rests 0.8 to 4.4 s and goes elsewhere. The first ones come 0 to 4.4 s after the start of the stage.

| Size, random by drop | Part of the drops | Widest, falling | Swells | Largest speed | Splash |
|---|---|---|---|---|---|
| 0, a point | 0.3 | 1 x 3 px | 0.6 to 1 s | 4.5 px by step | 5 x 2 px, 2 dots |
| 1 | 0.3 | 2 x 4 px | 1.1 to 1.8 s | 5.1 | 11 x 4 px, 2 dots |
| 2 | 0.25 | 3 x 7 px | 1.6 to 2.6 s | 5.7 | 16 x 6 px, 4 dots |
| 3, heavy | 0.15 | 5 x 10 px | 2.1 to 3.4 s | 6.3 | 17 x 10 px, a crown of 7 dots |

- A drop swells from a point, a heavy one hangs by a neck at the end; it falls from there 0.09 px by step faster at each step, and is
  drawn longer from 2.25 px by step. It does not follow the wind.
- Its splash is heard now and then ([sound.md](sound.md), "Sounds of the ambience").
- It ends on the first ground, slope or water, in a splash of 16 steps in 8 pictures; one on the water goes up and down with it. None is
  under the surface: where the tide comes to a place, its drop goes away.
- Tones, all opaque (`DropPictures`): the blue of the water of the tiles, two lights that come through it, a gleam on the left. In
  Underworld the two lights are registers of the actors, in the same palette: the tiles have no pale blue. In the citadel all four are
  those of its bricks, from their shade to their gleam.
- The water of the citadel that rises takes the places one after the other, and lifts the rings that are on it.

**Wisps.** Small lights that wander in the dark garden of the secret stage (`WispField`). `density` is the number that live at once
by square meter where all is open air: 0.00825 gives 3.3 in the wide view. Counted over an hour at five places of 8-1: 1.5 (beside the
castle, where half of the view is wall) to 3.5 at once on average, none for 1 to 16 % of the time, seven or more for less than 3 %.

*Where.* A wisp comes at a random place of the view, up to 160 px beside it and 48 px over or under it, so a camera that goes there
meets it whole. The place is in the open air, 56 px at least from another wisp, and 80 px at most from something drawn or from the water:
none in the high sky, where it would look like a star. Where a place is refused, another one is tried 0.5 to 2 s later.

- The open air: 14 px at least over the water, in no ground, in a tile without any pixel or in one of the eight around it. So a wisp
  passes before a trunk, a vine or a plant, never deep before a stone or a wall. The halls of the castle are walls, without wisps.
- The whole way is chosen at the birth, looked at each 3 steps: straight on by 0.22 px by step at most on x and 0.1 on y, from side to side
  by 7 to 20 px on each axis in 5 to 10 s. Always less than a pixel by step. Six ways are tried from a place.
- A water that rises takes a wisp up. After a cut, one that has a wall on its way there goes out, one that is under the water is lost.

*When.* A life of 6 to 15 s: it comes in 2 s and goes out in 2.5 s, both slow at their ends. Then it rests 2 to 12 s. The first
ones come in the first 12 s of the stage. The light goes up and down in 2 to 4 s, the glow to 0.55 of its opacity, the
heart to 0.75: it breathes, it never blinks.

*Pictures* (`WispPictures`), two sizes and two tones, each as often:

| Part | Register in 8-1 | Radius, small and large | Opacity in its middle |
|---|---|---|---|
| Glow | 12, the green of the plants, or 2, the pale blue of the roots | 13 and 17 px | 0.4 |
| Flame, in the glow, 1.5 times as long upwards | The same | 7.5 and 10 px | 0.98 |
| Heart, over both, as long upwards | 1, the light on both | 2.4 and 3.1 px | 0.98 |

All of them go softly to nothing at their edge, so the tone is seen around the heart.

**Fireflies.** A few small warm lights that blink over the ground of the forest (`FireflyField`). The numbers of 5-e below are those of its map, which
has the wind instead since 2026-12-28 (owner: the ship flies and moves).
`density` is the number that shine at once by square meter of a view with a ground: 0.011 gives 4.4 in the wide view, less where a part
of it has no place for them. Counted over an hour, those of an opacity over 0.3: 3.5 at once on average at two places of 5-1, 3.8 with the
camera of the ride, 3.4 and 2.0 at two places of 5-e; 11 at most, none for 0.6 to 9 % of the time.

*Where.* `Floors` finds the grounds once, when the stage is loaded: the top of each solid tile, and in a column without one in its 6
lowest tiles the ground of the ride, 80 px over the bottom of the level, which has no tile. A firefly is 16 px at least over a ground,
14 px over the water, and 144 px higher at most, fewer upwards. It wanders on a slow curve in 12 px around its place, by 8 px by
second at most on each axis, and stays at its place in the level. Four of ten are behind the tiles.

*When.* A life of 6 to 20 s: dark for 1 to 4 s, then a light of 0.4 to 1.2 s, and again. The light comes in 8 steps and goes in 12, by its
opacity. A life starts and ends in the dark. No two start to shine within 48 px: the second one waits, so there is never a swarm nor a
row. One that the camera leaves 80 px behind comes back ahead of it, out of the view, at any time of its life: the
ride of 3 px by step meets as many as a camera that does not move, and none starts nor stops at an edge. After a cut, one that is in a
ground there goes out in 12 steps and comes back elsewhere.

*Pictures* (`FireflyPictures`), one register, two sizes, each as often: a heart of one pixel or of 2 x 2, opacity 0.95, in a round glow of
4 or 5.5 px, opacity 0.59 in its middle, softer to nothing. The register 2 is the warm sand light of the stones and of the ropes. At the
passage to the airship they go out with the picture of the forest: the map of the boss part takes the ambience of its own theme
(`PictureSetup.withColours`), as its colours.

**Embers.** Sparks that the lava throws in the hall of Norka (`EmberField`). `density` is the number in the air by square meter, as if all of
them were in the 10 m over the lava: 0.2. Counted over an hour in the wide view, with the pixels that they change in the picture:

| Middle of the lava | Embers at once, on average and at most | None | Pixels changed, on average and at most |
|---|---|---|---|
| In the view, 40 px over its bottom | 46, 111 | Never | 792, 2,116 |
| Under the view | None, 5 s at most after it left the view | Always | 0 |

*Where.* An ember leaves the surface of the lava only while its middle is in the view: once the lava went down and is no more seen, those in
the air cool and none comes (owner, 2026-12-28). It leaves the surface, the middle of its waves, at a random column of the view and 32 px beside it. None leaves
from inside a ground, so none while the lava crosses the floor of the hall, nor in the blank edge of the map. They pass before
the front of the floor and of the columns, and behind the hero, the boss, the shots and the posts: none covers a pixel of them. Around the
hero, in a box of 40 x 56 px, they change 3 pixels on average and 253 at most in an hour of the playtest of 7-2, when a burst rises behind
him. A stage without water throws them from its grounds.

*When.* At random times, six of ten alone, the others by 3 to 8 from 10 px of the lava in half a second.

- A life of 2 to 5 s, straight up by 22 to 66 px by second, from side to side by 2 to 5 px in 1.2 to 2.6 s: fewer and fewer upwards, a few
  up to the vault.
- The surface that goes up takes those that it meets with it, one that goes down leaves them: none is ever drawn under it, nor its
  glow nor its tail. After a cut, those that are under it are lost.

*Look* (`EmberPictures`), all of it in the register of the tone of the ember:

| Part | Pixels | Opacity | Goes out, part of the life |
|---|---|---|---|
| Heart | 2 x 2 for eight of ten, 1 for the others; 1 for all from 0.88 | 1, after 4 steps | 0.8 to 1 |
| Tail, where it was before | 3 under the heart, the first one as wide | 0.6, 0.4, 0.2 | 0.6 to 0.75 |
| Glow, not around the small ones | A cell of 6 x 6, round | 0.35 in its middle to 0, comes 2 to 8 px over the lava | 0.45 to 0.6 |

- The glow and the tail flicker by a third in 9 to 24 steps, the heart does not.
- It cools in three tones: the lightest, 1, for the first 0.18 of the life, then the orange, 14, then the dark one, 8, from 0.75. So it ends as
  a dark point that fades. The register 11, the red of the walls that pulses, is not one of them.

**Red pulse of 7-2.** The original has it ([camera-display.md](../reference/specs/camera-display.md), "Red pulse of 7_2"), so every display and
every option shows it. Written by the converter (`convert.theme.Pulse`): `register` 11, `pace` 1.25, `length` 128.

| Place `floor(steps x 1.25) mod 128` | 0-71 | 72-79 | 80-87 | 88-103 | 104-111 | 112-119 | 120-127 |
|---|---|---|---|---|---|---|---|
| Colour | `100` | `200` | `300` | `400` | `300` | `200` | `100` |

- The steps are those of the play (`Actors.getSteps`), 0 when the stage is loaded: 102.4 for a pulse, 512 for five. They stand still in the
  pause and in a wait, a guest of a network game shows those of the host. A death does not set them back.
- A level holds until the next one, between two steps too: nothing is blended.
- It takes the place of the colour of the palette, over the surface of the water only. Under it the colours are those of the palette changed
  by its `fade`: the `300` of the palette is seen there alone, as `c00`. It is also the colour by which the pixels of the tiles are found.
- What changes a colour after it takes the one of the step: the list of the `gradation` (which has the last word on a register it
  writes), the tints, the slide, the ambience. The embers do not have the register 11.
- The objects have it through the same line palette. Those of the last fight are drawn in the colours that the boss writes, `300` then `400`
  for this register: the original writes the pulse over it at each frame, so these pixels alone keep the line palette
  (`view.ActorSheets.getPulseMap`). Three sheets have some: the figure of the throne (24 of its 50 pictures, 42 to 498 pixels
  each, not the demon), the shot of the lander (11 to 101) and the thrown platform (19 to 32).

**The sun.** `worlds/custom/theme/sun.png`, 40 x 40 pixels, three colours from its edge to its middle (`fc7`, `fe9`, `fff`) mixed by
a pattern of 4 x 4 pixels, drawn by `editor.theme.SunPicture`. As the moon, it takes its colours from the sky of the theme: a
colour of the picture is replaced by the sky some entries lower. The generator places it at x 200, line 10, its three colours
36, 50 and 64 entries lower.

## Placement

From back to front: sky, light, layers, ground, the far ambience, tiles, actors, hero, waves, foreground of the ride, the near ambience
(`StagePicture.LAYER_AMBIENCE`), the masks of the guard columns, the hole of the mask of a change of scene, panel, debug view. The near ambience of every
kind but the wind is over the actors, the shots and the heroes (owner, 2026-12-27: "dynamic effects must be over actors, including hero, especially
fog"); only what is behind the tiles is behind them. The breaths of the wind are behind every object, each one at random behind the tiles or
before them (owner, 2026-12-28). It is thin, small or faint enough for the hero to be read through it. It is drawn
after the wobble of the water, which moves what is under the surface and not the ambience before it. The three
views have the same members; the density is by square meter, so a larger view holds more particles.

**In the world.** `view.ambience.Air` follows the camera: what is at the depth of the tiles moves with them, what is behind by
0.6 of the way. Drops and grains live in a box of the largest view and 32 px around it, the zoom of the wheel included: one that
leaves the box comes back by its other side, elsewhere on it; a drop that ended starts again under its ground, by its opacity; a
bank of fog comes by its opacity; a grain or a cloud of dust that leaves the largest view and 80 px beside it comes back by the
other side, over a floor there; a leaf comes by its opacity over a tree and is lost 80 px out of the view; a drop of a ceiling comes in
the view as a point; a wisp comes and goes by its opacity, and is lost 256 px beside the view; a firefly comes dark or 50 px beside the view; an ember leaves the lava at an opacity of 0. So none comes nor goes in the
view. A move of more than 48 px in a step is a cut (restart, map of a boss part, seam of two stages): the air goes on as if the
camera had not moved. Two stages, or the two maps of a stage, with the same `ambience` have one ambience, which goes on.

A stage without ambience names a theme without the member; there is no member for it in the stage file.

**Tints.** A colour goes to `color` by `amount` of the way, each component rounded.

| Group | What takes it |
|---|---|
| `background` | Sky, light, layers, ground, water |
| `foreground` | Tiles |
| `enemies` | Every actor: enemies, platforms, pickups, shots, bosses |
| None | Hero, his mount, ambience, panel |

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

`StagePicture.step` moves the ambience once, after the camera, in the rectangle that the view shows at the end of the step:

1. The air follows the view; the surface is the middle of the waves; without water, none.
2. The gusts give the wind and the strength of the step.
3. In the first steps, one piece a step is given to the renderer (two for a picture, its texture and its index map);
   nothing is seen before the last one. No step nor picture creates anything later.
4. What moves goes on by 1/50 second. What leaves its box comes back by the other side; leaves come from the trees, embers from the lava. The first of these
   steps fills the view, but with leaves and embers.
5. Snow under the surface is hidden; a drop that meets the ground or the water ends in a splash; a lightning falls.
   A drop whose ceiling is not there any more, after a cut or in another map, goes away; a wisp goes out before a wall, a firefly in a ground.

The pulse moves nothing here: `PlayDrawing.render` gives the steps of the play to the picture, `view.Copper` takes the colour of the step
before it runs the list of the tiles.

In a picture, the light of a lightning is mixed in the colours of the lines after the slide of the themes, before they are given to
the renderer.

The source is a `RandomSource` of the drawing with the seed `AmbienceDrawing.SEED`: the same stage and the same camera give the same
ambience.

The wave of the water follows `period` in `actor.WaterLine`: at the step `n` its line is the one of the entry `n x 512 / period` of the
sine table of the original. The pictures of the waves and the wobble under the surface keep the steps of the original.

### Slide between two themes

Requirement T4. Two cases, the same slide of 100 steps (`SlideSteps.STEPS`, 2 seconds):

- After a passage without interruption, from the theme of the stage left to that of the next one ([passage.md](passage.md)).
- In a part of a stage: the member `themeChange` of the stage file (`stage.ThemeChange`).

| Member of `themeChange` | Values | Default |
|---|---|---|
| `theme` | The key of a theme file | Required |
| `from` | First column of the part, cells from the left of the level, 0 or more | Required |
| `to` | Column where the part ends, excluded, more than `from` | The end of the level |

```json
{"themeChange": {"theme": "worlds/custom/theme/dawn.json", "from": 40}}
```

`StagePicture.step` moves the count by one towards the theme of the place of the hero of the view, so a hero who turns back slides
back from where the colours are. A restart puts the colours of its place at once. The stage `dusk` slides to the dawn at 40 cells.
The play reads none of it: a playtest is the same with and without the member.

With the part `p` of the other theme, 0 to 1:

| What | Rule |
|---|---|
| Sky, gradation, tiles, objects, waves, colours under the surface, tints | The colours of each line are computed for both themes, then mixed by `p`, each component rounded |
| Layers and ground | The same pictures at the same places: their colours by line are mixed, one drawing. Else both are drawn, one at the opacity `p`, the other at `1 - p` |
| Light | As the layers, by itself: the moon of 1-1, `dawn` and `dusk` is one picture; with the sun of `day` and `cold` both are drawn |
| Ambience | The same in both themes: one, which goes on whole after a passage. Else each theme has its own, its opacity by its part, over the tiles of the stage played. All of it in the mixed colours of the tiles |
| Water | Line, waves, bubbles, wobble and the colours of a hero under it are those of the stage played, at once |
| Pixels of the tiles and of the actors that no list of colours changes | Those of the stage played |

Two pictures are the same when their pixels are, computed once at the load. The mix is in 8 bits per component, whatever
`colorDepth`. A boss part that replaces the map has the colours of its own theme only. Everything is made at the load; a step and a
picture create nothing.

**Why not `ThemeFade` of the engine.** Its themes come only from a `lionengine.theme` file, which cannot hold two alternating skies nor
the lists by line that the layers and the water change; and a fade has 64 steps at most, not 100. So the game mixes its own lines.

## Edge cases

- A group with `amount` 0 is as a group that is not named.
- `sky.fill` with one stop: one colour, nothing to mix. The entries before the first stop have its colours, after the last one too.
- The mean of the two colours of a filled entry is the one of what is shown, never rounded: no line of the screen has it, it is
  what the eye sees of both.
- `speeds` with a `scroll` that does not go to the right, or a ground of less than two lines, is refused.
- A boss part that takes the colours of another theme (`PictureSetup.withColours`) keeps the tints and the ambience of its stage.
- A stop of a `pulse` that the length never reaches, or that is not after the one before, is refused.
- A boss part that takes the colours of another theme takes its pulse with them.
- The colours that take no line of the tiles, those of no register and those of a boss, are tinted apart: at the loading
  (`view.SheetTint`), and with each change of the colours of the boss (`view.BossPalette`).

## Display between steps

What the ambience moves is drawn between its two last places, as the actors, and moves with the camera of the picture. The rest has no movement of its own.

## Tests

| Test | What it asserts |
|---|---|
| `ThemeFileTest`, `ThemeGroupsTest`, `ThemeSkyTest`, `ThemePartsTest`, `ThemeWaterTest`, `ThemeAmbienceTest` | Each member read, its default, its refusals; the filled sky; the list of the marsh |
| `ThemePulseTest` | Each of the 128 places of the pulse of 7-2, the counter of 1.25, five pulses in 512 steps, the length of each level; the reading, the refusals; no other theme of the game has one |
| `PulsePictureTest` | The pulse with a tint, the depth of its colours, a slide and a list |
| `scene.TilePulseTest` | 7-2 in two pulses while the lava rises, with the dynamic effects, without them and in the original game: each register of each line over and under the lava; the figure of the throne in both sets of colours; the pause; both machines of a network game |
| `scene.World7BossFramesTest` | The start of 7-2 against the picture of the emulator, the red included |
| `GroupTintsTest` | Each group alone takes its tint, the rest keeps its pixels |
| `WaterLineTest.testPeriod` | The wave at another period |
| `ThemeMembersTest` | The layer moved on y, the filled sky in the picture |
| `AmbienceDrawingTest` | The lines of the wind behind the tiles and before them, never over the actors. The density, the water, the same ambience from the same seed, no jump at a cut, the layers, the line palette of the tiles and the registers of each kind, the pictures of the leaves, the gusts |
| `LeafFieldTest` | The foliage of 1-1, 1-2 and 1-3: each place on a pixel drawn, the sky over it, a ground far under it; in 1-1 the palms, a bush and a climbing plant, not the rope, the stumps, the trunk nor the ground; none in 1-e. In five views of each stage, an hour each: every leaf comes on a place of foliage, by its opacity, at most four of a depth from a crown in 10 s, their number by minute; 2.4 at once on average, none for 15 % of the time. None in the sky; random times, few at once, none at times, none that comes or goes at once while the camera runs and zooms; no jump at a cut; the gusts; their end on the ground and in the water |
| `FogFieldTest` | The fog in 2-1: the place and the opacity of each cloud go on from step to step and between two steps by far less than a pixel, the camera still or not; no jump at a cut; never half of the view covered, no fog at times, fog and clear air at the same place; on a ground; met now and then in a walk; the same from the same seed; soft pictures |
| `RainTest` | The rain in 3-1: at six places of the level no drop goes through a ground, each one that meets it or the water ends in a splash there, as many drops over the grounds as under them; the speed of a drop and its splash are those of its size; everything before the tiles; dry times and showers in their bounds, without a jump, the same from the same seed; a bolt is one line to a ground; its light at once, short, under its limit, never two in a second, few in an hour |
| `DustFieldTest` | The dust in 4-1: grains by square meter at five heights over the lava, the same at two heights of the camera, inside bounds; their number in five minutes, between bounds, a side of the view at times without what the other has; the puffs from none to whole without a jump. The sand in d-1, the camera still or running: near a ground, with the wind, no jump of the place nor of the opacity |
| `DropFieldTest` | In the six stages of Underworld: each place under a solid tile or a pixel drawn, no stone in the 48 px under it, some in every part of the stage. In five views of `u-1`, `u-2` and `u-e`, the tide moving and the camera jumping: each drop under a place, its swelling inside its time, faster at each step, its splash of its size on a ground or on the water, none under it. Few at once, none at times, many places, some that drip again; none left over another map; the pictures larger by size. In 7-1: its places under the floors and the beams, hardly any in the bricks, none under the open sky; its water that rises, no drop under it, the rings on it |
| `WispFieldTest` | In five views of 8-1, an hour each: the number at once, none at times; each life and each pulse inside its bounds, the place by less than a pixel from step to step, the opacity by little; in the open air and over the water that goes up and down; both tones and both sizes. A camera that runs: no wisp comes nor goes in the view; one that jumps before a wall: they go out; a water that rises takes them up. The pictures: soft, a glow around the heart |
| `FireflyFieldTest` | The grounds of 5-1 and of 5-e, the ground of the ride being the one of the play. In five views, an hour each: the number at once, none at times, seldom many; each life, each light and each dark inside its bounds, the place by less than a pixel from step to step, the opacity by little; over the grounds, apart from each other. A camera of 3, -3 and 12 px by step: as many are met, none comes nor goes in the view while it shines. The passage from 5-1 to 5-e; a water that rises; the same from the same seed; the pictures |
| `EmberFieldTest` | The lava that leaves the view: no ember more, then none. In three views of 7-2, an hour each, the lava at several heights: the number at once, hardly ever none, the bursts, each life inside its bounds, up by the speeds allowed, the opacities by little, cooler and cooler; the glow goes out first, then the tail, then a dark point; fewer and fewer upwards. No heart, glow nor tail under the lava that rises and falls faster than them, none born in the floor of the hall nor over the edge of the map; those lost at a cut; the grounds of a stage without water; the pictures; the same from the same seed |
| `StageAmbienceTest` | The picture of a stage of each world: something light, each pixel in the colour of a tile on its line, or in a blend of two of them, at several heights of the camera and under the water; the line palette in a slide; the light of a lightning in the colours of the tiles, nothing of it left after the storm; the grains, the clouds and the lines of wind of the desert in its three hours; the same picture as without it in the original game; the ambience of each world over actors and a hero that cover the whole picture |
| Tool `view.AmbiencePictures` | None: it writes the pictures of a stage with its ambience at a place of the hero and at given steps, in the theme of another hour if one is named, for the eye |
| `scene.OptionsPictureTest.testAmbience` | The option on, off, and in the original game |
| `StagePictureTest`, `StageScreensTest` | The stages of the original, without the ambience, unchanged |
| `SlideStepsTest`, `scene.ThemeSlideTest` | The steps of a slide, back from its middle, ended at once; its pictures at a seam; the part of a stage, in, back and after a restart; the slide of `dusk` on the route of its playtest |
| `StageFileTest.testThemeChange` | The member `themeChange`, its default, its refusals |
| `ThemeMakerTest`, `SunPictureTest` | The four themes and the sun are the bytes that the tools write |

## To be defined

| Point | Choice taken |
|---|---|
| Tint of the enemies | Every actor takes it, platforms and pickups too |
| Dawn and dusk | They keep the moon of 1-1 |
| Snow | The values of the table above, seen on 1-1; no stage uses `cold` yet |
| Foliage of the swamp | Told by its shape, not by a list of tiles: wide, the sky over it, a ground far under it. So the parts of a bush over no ground, or lower than 32 lines, give no leaf |
| Number of the leaves | 2.4 at once on average in a view with trees, 5 % more than when they came from the sky (owner); so about 22 come by minute, a third more than then |
| Leaf on the ground | It lies 1 to 3 s, then goes away by its opacity, which the Amiga has not |
| Fog after a cut | It stays at its place in the view until it goes, so for some seconds a bank may be over no ground |
| Rain in a hall | It rains before the halls of 3-3 and the towers too, as everywhere: no tile says that a place is closed, and a dry part would look like a rain behind the tiles |
| Thunder | With each lightning, the kettledrum of the music of the town at a low note, louder than an explosion ([sound.md](sound.md), "Sounds of the ambience") |
| Sound of the rain | A bed of noise with near drops in it, that swells with the strength of the shower ([sound.md](sound.md), "The rain") |
| Fireflies | A kind of its own, not wisps: they blink, live over a ground, and are met in a ride. The number, the times, the sizes, the part behind the tiles and the register 2 are chosen by eye: 1 reads as a star, 7 as a berry |
| Fireflies over a map without a ground (5-e, which has the wind now) | Its lowest columns have no ground, so the one of the ride is taken there |
| Embers | The kind `embers`, a plain particle that no stage used, is replaced. They are larger, brighter and twice as many since the owner found them hard to see (2026-12-26): "make embers more visible in Norka hall". The glow, the tail, the bursts, the speeds and the times of the tones are chosen by eye; the light tone is short, since longer it reads as snow before the pale stones |
| Embers before the floor | "None in a ground" is taken as none born in one: from the low lava they pass before the front of the floor |
| Embers of a custom theme | The generator takes the registers nearest to their colours, so those of a theme made from the swamp are pale, not red |
| Drops of the citadel | 4 places at most, fewer than Underworld; the tones are those of the bricks, not the green of the water, which is hardly seen on the moss. Three places of 3,397 are still on a brick |
| Tips of the stones | Found in the picture of the tiles, not written in a file: a few are on a trunk or on a large stone just under its solid edge |
| Drops at the start of `u-1` | From the plants and the stalactites drawn there: this part has no solid ceiling |
| Sound of a drop | With the splashes in the view, short, soft and sparse, by the size of the drop; the smallest are silent ([sound.md](sound.md), "Sounds of the ambience") |
| Wisps in the halls of the castle | None: no tile says that a hall is not a wall, so only the sky is open air |
| Hero in a lightning | He keeps his colours, as for every change of the palette of the tiles |
| Line from which the dust of 4-1 is counted | The surface of the lava, not the ground of the platforms: over the hill of its start there is almost none |
| Wind of the desert | To the left, against the way of the stages, as in world 6; its lines are behind the tiles, so none is over the dark ground |
| Sand in a pit | It runs over the quicksand too |
| Leaves of the custom themes | None of them has leaves; the generator gives the nearest registers to the tones of the swamp |
| Ambience of the worlds | The values of the tables above, chosen by eye. The training and the random levels have the theme of 1-1, so its leaves where they have trees; the custom themes made from it have none |
| Colours of a slide | Mixed in 8 bits per component, so between two themes of `colorDepth` 4 colours are shown that the Amiga does not have |
| Pictures that differ | Cross fade by opacity: half way both are half seen, the sky through them |
| Water in a slide | That of the stage played, at once. Every theme of the custom stages has the same line |
| Stage that uses `themeChange` | `dusk`, to the dawn, from 40 of its 80 cells |
| Speeds of a ground of the remake | No theme uses `speeds`: a picture has to be drawn for them |
