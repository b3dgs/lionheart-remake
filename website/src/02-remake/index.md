---
title: How the remake works
description: The modules, one step of the logic, who owns what, the data files and the tests.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# How the remake works

This page is for you if you know Java and games, but not this code.

## The rules of the code

| Rule | Why it matters |
|---|---|
| One logic of 50 steps per second | All positions, speeds and timers live in the logic. The drawing only interpolates |
| No world, stage or enemy name in the code | A stage names its theme, its objects and its rules in data |
| No global hero | Inputs by player, one camera per view, one seeded random per world |
| Numbers of the specs are data or named constants | You can find where each one comes from |
| Converted files are never edited by hand | Change the converter, or write an override beside the file |

One tile is 16 pixels and 1 metre. The specs count in pixels with y downwards; the engine uses metres, y upwards and
seconds. One class, `core.Scale`, does every conversion.

## The modules

| Module | Holds | Shipped |
|---|---|---|
| `game` | All the logic, the drawing and the resources, free of platform | In both launchers |
| `desktop` | The desktop launcher: an OpenGL window, or AWT where OpenGL is not available, keyboard, mouse and gamepads | Yes |
| `android` | The Gradle build of `game` with its activity | Yes |
| `editor` | The editor of the data, with playtests | Never |
| `convert` | The converters from the original files to the resources | Never |

## One step

At each step the scene calls the simulation, which does this:

1. Read the inputs of each player, from the devices or from recorded frames in tests.
2. Keep the position of each camera.
3. Run the systems in order: hero, actors, movement, collision, contacts, fight, pickups, spawn, stage rules. Then apply
   the creations and removals.
4. Give the events of the step (sound, hit, pickup, end of stage) to the listeners, in posting order.
5. Move each camera.

The drawing runs at the rate of your screen. Each position is drawn between its value at the start and at the end of the
last step. The drawing changes nothing.

## Who owns what

| What | Rule |
|---|---|
| State of a play | One `Simulation` and its world. No static field that changes |
| Randomness | One seeded random per world |
| Inputs | Only actions, never keys |
| Cameras | One per view; the stage sets its bounds, the hero is its target |
| Events | Posted by systems, read by the sound, the panel and the stage |

## Data files

Every data file is strict JSON, with `format` and `version` first. Worlds, stages, themes, actor types, difficulties and
stories are files. Converters write the same bytes for the same input, so a check can tell you what differs.

## Decisions

| Number | Decision |
|---|---|
| 1 | Units and scale |
| 2 | Packages, so that many pieces of work can run without sharing a file |
| 3 | The three views and their borders |
| 4 | The step at 50 per second and the interpolation |
| 5 | The actor types split between the batches of work |
| 6 | Data formats |
| 7 | Options and saves in the user data folder |
| 8 | Converted files |
| 9 | The development build, with a gallery and a debug view |

## Tests

| Check | What it shows |
|---|---|
| Headless tests | Game rules, without a window |
| Playtests | Recorded input plays a stage to its exit and checks what happens on the way |
| Whole story tests | The story is walked in the four difficulties, and played with recorded routes in Normal and Hard |
| Screen test | The first scene, on an isolated display |
| Data checks | Names, sizes, provenance and schemas of the assets |
| Android check | Install, launch and tap on an emulator |

Run `mvn clean verify`, and `python3 -I scripts/check-assets.py` for the assets.
