# Lionheart remake: game design

A modern remake of Lionheart (Thalion, 1993) on LionEngine 11, with the same gameplay and picture as close as possible. Nothing has to be bit-perfect.

| Question | Document |
|---|---|
| What the owner wants | [requirements.md](requirements.md). It wins over everything else |
| What the original does, with every number | [reference/](reference/README.md). Read its README before any spec |
| Pictures, levels, music of the original | [original/](../original/README.md) |
| What to do now | [batches/](batches/README.md) |
| How the code is organised | `architecture.md`, written by batch G01 |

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
One tile is 16 pixels. Batch G01 sets the scale once, in one class, and every conversion goes through it.

## Open points

| Point | State |
|---|---|
| How the hero swims | TO BE DEFINED by the owner. Pictures and state present, linked to no action |
| Music of Underworld | Written: `original/music/underworld.mus`, used by batch G25 |
| Quality of the brush of the editor | Judged by the owner after batch G14 |
