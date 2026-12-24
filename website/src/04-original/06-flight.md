---
title: Double speed in the flight
description: In world 6, two steps of the game for each picture, 25 pictures per second.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Double speed in the flight

## What you see

On the dragon, the game still feels quick. The picture, however, changes less often than in the other worlds.

<img src="/shots/remake-6-1-side-by-side.png" alt="The flight on the dragon: the original on the left, the remake on the right">

## How the machine did it

In world 6, one pass of the main loop draws one picture and waits for two screen refreshes. In that pass, the hero and
the objects run **twice**.

| | Other worlds | World 6 |
|---|---|---|
| Screen refreshes per picture | 1 | 2 |
| Steps of hero and objects per picture | 1 | 2 |
| Steps per second | 50 | 50 |
| Pictures per second | 50 | 25 |
| Camera moves per second | 50 | 25 |

So speeds and timers do not change: a death lasts 38 frames or 37 instead of 75, with the same duration. The second run
of the hero happens with the forced scrolling switched off, so he is not pushed twice.

When the screen is black, the wait for the second refresh is skipped.

<img src="/shots/original-6-1.png" alt="The sky at the start of the flight, with clouds">

::: tip In the remake
The flight is drawn at the rate of your screen. The option "Original game" brings the old rate of 25 pictures per second
back.
:::
