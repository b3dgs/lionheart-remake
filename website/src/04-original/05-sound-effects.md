---
title: Sound effects as instruments
description: The effects are instruments of the music of the stage, played on one voice, with priorities.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Sound effects as instruments

## What you hear

The music never stops when you jump, strike or get hit. The effects sound as part of the same world.

<img src="/shots/original-1-3.png" alt="A stage whose music module also holds its sound effects">

## How the machine did it

There is no separate sound file. An effect is a **note played with an instrument of the music of the stage**. One table
gives, for each effect, the instrument, the note, a lock time and a priority. The effect is played on the fourth voice of
the chip.

| Rule | What happens |
|---|---|
| Priority | A new effect replaces the current one if its priority is the same or higher, or if the lock time is over |
| The music | It does not start its notes on that voice for a while: the lock time divided by 6, in rows |
| Coming back | The music takes the voice back at its next note with an instrument |

The first 14 effects are shared by all worlds, but their instrument has another number in the music of each world.

| Priority | Effects |
|---|---|
| 5 | Hero is hit, hero dies, catapult |
| 4 | Small explosion |
| 3 | Crystal counter |
| 2 | Potions |
| 1 | Enemy hits and jumps, some world effects |
| 0 | The rest |

## The numbers

| Fact | Value |
|---|---|
| Rows of the effect table | 74 |
| Rate of the music clock | 49.53 ticks per second, not 50 |
| Length of the samples | 40 ms to 1.57 s |
| Voices used by effects | 1 |

One effect has no sample: a synthetic instrument, a short rounded wave. It gives tones near 3,100, 259 or 518 Hz.

::: tip In the remake
The music is the original modules, played by their own replay program. Effects keep the original priorities.
:::
