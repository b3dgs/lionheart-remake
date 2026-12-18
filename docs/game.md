# Lionheart remake: game design

A modern remake of Lionheart (Thalion, 1993) on LionEngine 11, with the same gameplay and picture as close as possible. Nothing has to be bit-perfect.

| Question | Document |
|---|---|
| What the owner wants | [requirements.md](requirements.md). It wins over everything else |
| What the original does, with every number | [reference/](reference/README.md). Read its README before any spec |
| Pictures, levels, music of the original | [original/](../original/README.md) |
| What to do now | [batches/](batches/README.md) |
| How the code is organised | [architecture.md](architecture.md), and the reasons in [decisions/](decisions/0001-units-and-scale.md) |

## Rules of the code

1. One logic of 50 steps per second. All positions, speeds and timers live in the logic, the drawing only interpolates.
2. No name of a world, a stage or an enemy of one world in the code. A stage names its theme, its objects and its rules in data.
3. No global hero: inputs by player, one camera per view, one seeded random per world.
4. A number of the specs goes to data or to a named constant of the class that uses it, with the spec and its section in the Javadoc.
5. The converters read `original/` and write the resources of the game. A converted file is never edited by hand: change the converter, or write an
   override file next to it.
6. What the engine lacks goes to the engine first, by an issue with its template "Engine change request". No workaround hidden in the game.
7. The old game, branch `old`, is never a reference for the code. Only the files listed in [reference/README.md](reference/README.md) are taken from it.

## Units

The specs count in pixels, y downwards, and in steps of 1/50 second. The engine uses meters, y upwards, and seconds.
One tile is 16 pixels and 1 meter. Every conversion goes through `core.Scale`: pixels and meters, y downwards and upwards, steps and
seconds, speeds and accelerations.

## Open points

| Point | State |
|---|---|
| How the hero swims | Owner, 2026-12-18: no swimming now; the swimming state and the free cells of the hero sheets (125 and up) are kept for a future feature |
| Swimming pictures of the hero | None copied from `old`: its `hero/valdyn/Valdyn.png` and `.xml` have no swimming picture or animation (the only water variant is `raster/hero/valdyn`, the same poses as on land, drawn in the water). The sheets of `hero/` stop at the 125 pictures of the original, the cells after 124 are free. TO BE DEFINED by the owner: draw or choose the swimming pictures Owner, 2026-12-18: the old remake has no swimming either; kept as is for a future feature |
| Durations of the poses of the hero | `hero/hero.json` plays each pose (run, climb, hang, ...) at 4 steps (0.08 s) a picture, a placeholder; the strokes have the exact steps of the original. TO BE DEFINED by the hero batch from the specs of the movements |
| Texts not in the strings | The credits and personal messages of the ending (`texts.tsv`, x_3.EXT) and the INFO page of the options (x_x.OPT) are English only in the original and not in the strings files yet; so are the training, speedrun and battle menus of `old`. TO BE DEFINED by the owner: keep, translate or drop them |
| Translations of the strings | Texts of `old` are used for fr, es, de, pt, it; the ones written for this repository (menu.info, menu.game-over, world.1 to world.8, hud.ok-to in it, the "CREDITS" label, and the wording of five story texts shortened to fit 320 pixels) are machine translations to review by the owner. TO BE DEFINED by the owner: review Owner, 2026-12-18: reviewed by the owner later |
| Body under the sword trail | The files of the original hold the body and its trail drawn together: where the trail covers the body, the body pixel is not recoverable and stays transparent in `hero/hero.png` (a hole only visible when the trail is not drawn, the stages marked with a star in `hero/strokes.json`). TO BE DEFINED: decode the body again without the trail if the hole is seen |
| Music of Underworld | Written: `original/music/underworld.mus`, used by batch G25. `underworld.mus` has a table of 32 bytes, the decoder wants 40: the converter inserts the 8 bytes and increases the offsets (`SoundConverter.module`); a module already of 40 bytes is copied. TO BE DEFINED by G25: write the header of 40 bytes in the score compiler, then drop the repair |
| Quality of the brush of the editor | Judged by the owner after batch G14 |
| View of the options at start | The launchers size the frame with `Game.VIEW` before the options are read: `Options.view` is kept but not applied. TO BE DEFINED by G21 |
| Differences of a hard level | Decided by G02: a JSON Patch (RFC 6902) in a file of the format `lionheart.differences` 1, one list of operations for `level.json` and one for `placement.json`; see [levels.md](levels.md) |
| Objects of a level | `placement.json` holds them until the actor batches register the object kinds for the editor (`setLevelObjects`), then they move into the layer `objects` of the level file. TO BE DEFINED by G08 |
| 60 degree slopes | The converter keeps one steep slope of the engine for the two ramps of the original cell; the owner looks at it when the stage is played ([levels.md](levels.md)). The owner looks at them (2026-12-18) |
| Type 87 | Named `ThrownPlatform` from its use by boss 7, by inference. TO BE DEFINED when G20 reads its spec |
| Synthetic effects | The effects made by synthesis (`fx7`, effect 0 of each module, effects 3 and 4 of `1_e` and `6_e`) have no sample: `sounds.json` marks them `synthetic` with a length of 0. The game plays no sound for them until a sound is chosen. TO BE DEFINED by G10 |
| Samples of `6_e` | `original/sounds` has no folder `6_e`: its effects and its module are the same as `1_e`, so the converter reads the samples of `1_e`. TO BE DEFINED: none, kept as a note |
| Sprites of the actors | One sheet per class and picture set of a world (`worlds/world-N/sprites/<class>.png` and `.json`, `-2`, `-3` for more sets). Cell = pictures that the animations show, top left corner as pivot; offsets of the frames, hit boxes and sizes of `original/objects.tsv` are not in the sheets, the actor batches read them. Animation parts: `0,-n` with 1 < n < part is `<name>` once then `<name>-loop`; a loop back before its part loops from there without the markers; `0,n` is ping-pong. TO BE DEFINED by G08 and the actor batches if this is not enough |
| Objects without animation | Objects that no animation shows (`1_x` 30 and 59, `3_x` 15, `4_x` 5 and 21, `6_e` 1 and 33, `6_x` 1, `7_e` 10, `7_x` 2, `8_x` 26) and the five actors with no picture (`3_x` 16, `4_x` 22 and 23 of type 6, `6_x` 6 of type 89, `6_x` 7 of type 25) have no sheet. TO BE DEFINED by the batch of the type that draws them from code |
| Palette of the sprites | The pictures of `original/objects` carry the colours of another stage; the sheets take those of the first stage that uses the set (`stages.tsv`), 64 colours with the second half at half the light for world 2, and the other stages of the set (`2-2`, `5-e`) as templates of the sheet. Sets: `1_x` 1-1 to 1-3, `1_e` 1-e, `7_e` 7-2, `6_e` 6-e, by inference from the stages' enemy lists. TO BE DEFINED if a stage shows wrong colours |
| Layers and loading pictures | Theme folders hold `loading.png` (the picture `<world>_x`, named in `rules.loading` of 1-1, 3-1, 4-1, 5-1, 6-1, 7-1; the original skips it in 4-1 when the amulet is owned: the stage loader decides) and the layers of `original/backgrounds` (`layers`, `ground` of the theme, format in `convert.theme.Layers`). Origins measured on `original/screens`: 8 pixels for layers, 7 for marsh and lava, 23 for the stars of 4-1. Decided by G09 (`view.Copper`): a layer of the second playfield raises its request 2 lines before its first line, the ground and each band of clouds 1 line before; the hero line (51, 17 in worlds 2 and 6) moves to `k + 2` for the highest request `k` of its window (line - 1 to line + 4) unless a request is on line + 5; an entry of `.FOR` or `.BCK` on a requested line reaches its register one cycle later (the number of registers the list changed up to that line). The 12 screens match within 0.03 %. The origin is that of the theme (`scroll.origin`, `bands[].origin`). TO BE DEFINED: the ride layers (5-1, no screen of the original to test them: order of the treetops by speed, strip only in 5-e); `view.StagePicture` draws their pictures but not the mount sprites |
| Tileset shared by stages with other palettes | `2-1` and `2-2` share one tileset but have their own palettes: a renderer maps each tile colour to its register by the palette of the tileset stage, then takes the colour of the stage (`ThemeScreen` does so). Decided by G09: `view.PictureSetup.getTileRegisters` reads the palette of the theme of the same name as the tileset (`worlds/<w>/theme/<tileset>.json`), maps each tile pixel to the lowest register of that colour, makes register 0 transparent, and the line palette of the stage gives the colours |
| Colours of the layers in the theme files | `layers.list[].colors`, `ground.colors` (the colours of the indexes 1 and up of each picture) and `written` (lines before its first line where a layer writes its colours: mountains 0, far mountains of 4-1 2, marsh and lava 0) are read by `theme.ThemeParts` but not yet written by the converter: the tests of the view read the palettes of the PNG files. TO BE DEFINED by the lead: the converter writes them |
| Sky members of the theme files | `sky.interlace` (flag `INTERLACE`: 1-1, 3-1, 4-1, 5-1, 8-1) and `sky.divisor` (4 by default, 2 in world 6) are read with those defaults; the converter does not write them yet. TO BE DEFINED by the lead |
| Water and light in the theme files | `water` (line, shift, climb, color, fade, surface, steps, wobble, cover, margin) and `light` (image, x, line, colors with source and offset) are read and drawn (`view.WaterLevel`, `view.StagePicture`), tested on `game/src/test/resources/view/theme.json`; no converted theme has them yet, and no screen of the original shows them. The wobble of the lines under the surface is not drawn. TO BE DEFINED |
| Hero line and camera rules of world 6 and of the bosses | `heroLine` is given to `view.PictureSetup` (17 in worlds 2 and 6 and the boss of 4-1, else 51) by the caller; the stage rules do not hold it yet. The camera of world 6 (`x 85 / 100`, `dracheOffset`) and of the bosses is not in `view.StageCamera`. TO BE DEFINED |
| Earthquake and the camera of the logic | The original adds the earthquake offset to the camera and keeps it (camera-display.md, "The earthquake leaves a trace"); `view.StageCamera` adds it to the view only, by the contract of G09. TO BE DEFINED whether the trace is wanted |
| Mean of the alternating effects | Without the option "original flicker" the sky shows the `mean` colour of the theme and the waves and the second playfield under them are drawn at half opacity; the engine blends in stored values, not in linear light as camera-display.md asks. TO BE DEFINED: options `flicker` and `groundContinued` in `save.Options` (now `view.PictureOptions`), and the choice of the output filter (`view.Filters`) |
