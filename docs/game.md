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
| How the hero swims | TO BE DEFINED by the owner. Pictures and state present, linked to no action |
| Music of Underworld | Written: `original/music/underworld.mus`, used by batch G25 |
| Quality of the brush of the editor | Judged by the owner after batch G14 |
| Default view | Wide for now (`save.Options.DEFAULT_VIEW`, `scene.Game.VIEW`). TO BE DEFINED by the owner |
| View of the options at start | The launchers size the frame with `Game.VIEW` before the options are read: `Options.view` is kept but not applied. TO BE DEFINED by G21 |
| Differences of a hard level | A stage names them per difficulty (`StageDifficulty.differences`); their form is TO BE DEFINED by G02, the simplest being a JSON Patch of the level file |
| Volumes of the options | Music and effects from 0 to 1, full by default. TO BE DEFINED by the owner with G21 |
| Wide view on a screen narrower than 4:3 | Never narrower than 320, with borders above and below. TO BE DEFINED by the owner |
| Scaling of the picture | Fractional, uniform (`FIT`); whole multiples as an option later. TO BE DEFINED by the owner |
| Type 87 | Named `ThrownPlatform` from its use by boss 7, by inference. TO BE DEFINED when G20 reads its spec |
