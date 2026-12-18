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
| How the hero swims | Owner, 2026-12-18: no swimming now; the swimming state and the free cells of the hero sheets (125 and up) are kept for a future feature. G06: no swimming state in `hero`, a placeholder only; water follows hero.md "4. Water and lava": the hero drowns when his feet are 64 pixels under the line (`Heroes.setWaterLine`), shallower water has no effect |
| Swimming pictures of the hero | None copied from `old`: its `hero/valdyn/Valdyn.png` and `.xml` have no swimming picture or animation (the only water variant is `raster/hero/valdyn`, the same poses as on land, drawn in the water). The sheets of `hero/` stop at the 125 pictures of the original, the cells after 124 are free. TO BE DEFINED by the owner: draw or choose the swimming pictures Owner, 2026-12-18: the old remake has no swimming either; kept as is for a future feature |
| Durations of the poses of the hero | Decided by G06: the moves choose the picture of each step as the original does (hero.md), with the numbers in `hero/moves.json` "pictures" (landing 10 steps, a running picture every 6 pixels, climbs of 56 and 51 steps, wobble 5 then 8 to 15 steps, ...); the view draws `Hero.getPicture()`. The frame durations of `hero/hero.json` are not used for the moves |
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
| Layers and loading pictures | Theme folders hold `loading.png` (the picture `<world>_x`, named in `rules.loading` of 1-1, 3-1, 4-1, 5-1, 6-1, 7-1; the original skips it in 4-1 when the amulet is owned: the stage loader decides) and the layers of `original/backgrounds` (`layers`, `ground` of the theme, format in `convert.theme.Layers`). Origins measured on `original/screens`: 8 pixels for layers, 7 for marsh and lava, 23 for the stars of 4-1. TO BE DEFINED by G09: the lines that lose their colours (copper.md), the exact origin rule, the ride layers (5-1, no screen of the original to test them: order of the treetops by speed, strip only in 5-e) |
| Tileset shared by stages with other palettes | `2-1` and `2-2` share one tileset but have their own palettes: a renderer maps each tile colour to its register by the palette of the tileset stage, then takes the colour of the stage (`ThemeScreen` does so). TO BE DEFINED by G09 |
| Assisted jump of the hero | G06: an option given to the hero (`Heroes.create`, `Hero.setAssistedJump`), off by default: a jump is still taken 5 steps (0.1 s, the windows of the engine's `Jumpable`) after walking off an edge, and a jump asked up to 5 steps before a landing is taken at the landing. TO BE DEFINED by the owner: the windows, and where the option is shown |
| Water and the hero | The lead's note says water slows the hero; hero.md says shallower water has no effect and 64 pixels drown him. G06 follows the spec. TO BE DEFINED by the owner if water must slow him |
| Hero on objects | G06: the jump from an object starts at the same height as from the ground (hero.md gives no offset), "Hang to stand on an object" (`climbOffset`) is not done, nor the ride (world 5) and the flight (world 6). TO BE DEFINED by the batches of those objects |
| Lava | Not done by G06: hero.md "4. Water and lava" names lava with the water; no stage line of lava is given to the hero yet. TO BE DEFINED by the batch of the stages with lava |
| Hang of the engine | The engine's `HangSystem` is not used by the hero: it has no climb down, and hero.md puts the hands, not the box, on the rope line. G06 moves the hero itself after the collision (`HeroContacts`). TO BE DEFINED: an engine change request if the climb is wanted there |
| Picture delay | G06: `HeroSystem.PICTURE_DELAY` = 0, the picture of a step is drawn in that step; `ORIGINAL_PICTURE_DELAY` = 2 reproduces the original (seen 2 steps later, a picture wanted for one step is never seen), for the comparisons with the traces. TO BE DEFINED by the owner if the delay of the original is wanted in play |
