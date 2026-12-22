---
title: Colours by line
description: The sky, the gradation of the foreground and the moon, one colour change per line.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Colours by line

## What you see

A sky that runs from purple to pink. Stone walls that change tone as you climb. Far more colours than 8 or 16 should
give.

<img src="/shots/original-3-2.png" alt="A castle with a skull doorway under a sky that fades from yellow to pink">

## How the machine did it

The copper waits for each line of the screen, then writes new colours into the colour registers. Three lists feed it:

| List | Changes | Indexed by |
|---|---|---|
| `.SKY` | Colour register 0, behind everything | The line of the background, or the line of the screen plus a part of the position |
| `.FOR` | Colours 1 to 6 (tiles and objects) | The line of the map |
| `.BCK` | Colours 9 to 15 (second playfield) | The line of the background |

The trick is that **one entry changes one colour only**. A list cycles through the colours, one per line. A register keeps
its value until another entry changes it, so two neighbouring lines can differ by one colour only. That gives a smooth
gradation for very little work.

Because `.FOR` is indexed by the line of the map, the gradation belongs to the place: it follows the camera by itself.
Tiles, enemies and objects share these colours, so an enemy that jumps changes colour. The hero is made of hardware
sprites with other colours, so he is never graded.

## The moon takes its colours from the sky

The moon is made of two sprites. At each line, its three colours are read a little further down the sky list. So it looks
like the sky with its gradation shifted down: it fades into the sky around it.

<img src="/shots/original-1-1.png" alt="The first stage: clouds and mountains under a sky that fades from purple to pink">

## The numbers

| Fact | Value |
|---|---|
| Lines of the display | 208 (192 in world 2) |
| Colour of a register | 12 bits, 4 per channel |
| Entries of `.BCK` | 352 (528 in the ride) |
| Entries run before the first line | 32 of `.FOR` and 32 of `.BCK` |
| Stages with no list at all | World 2: its tiles have a fixed palette |

::: tip In the remake
The same lists are turned into one palette per line, in the theme files of each stage. For the taller views the last
colour is repeated.
:::
