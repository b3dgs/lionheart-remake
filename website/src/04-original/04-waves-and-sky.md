---
title: Waves and sky, one frame out of two
description: What alternates each frame, and why it looks like more colours and see-through water.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Waves and sky, one frame out of two

## What you see

Water you can see through, with waves. In some stages, a sky with shades that the palette should not have.

<img src="/shots/remake-1-1-side-by-side.png" alt="Water at the bottom of the first stage: the original on the left, the remake on the right">

## How the machine did it

The screen shows 50 frames per second. Two things take turns, so each is seen 25 times per second, and your eye blends
them.

| Thing | One frame | The next frame |
|---|---|---|
| Sky | First colour of each line | Second colour of each line |
| Waves | Wave sprites drawn; the second playfield is off from the top of the waves down | No wave sprites; the second playfield is back |

The mean of two colours is a colour that the machine cannot set by itself. The mean of "wave" and "no wave" looks
transparent.

The sky alternates in stages 1_1, 3_1, 4_1, 5_1 and 8_1. A key of the game, I, turns the alternation on or off in any
stage. The pause is only accepted on the frames with waves, so a paused picture always shows them.

<img src="/shots/original-4-1.png" alt="Fourth world, one of the stages whose sky alternates two colour lists">

## Under the surface

At the surface, the copper leaves the colour lists. Colour 0 becomes the colour of the water, and the other colours are
changed by an amount per channel: in ordinary water, red goes down by 5, blue by 1. In world 4 red goes up by 10, green
and blue down by 6, and the second playfield disappears.

The lines under water also wobble: each group of 8 lines is shifted to the right by 0 to 6 pixels, and the values travel
upward. The hero is shifted as one block. World 4 has no wobble.

## The numbers

| Fact | Value |
|---|---|
| Height of the waves picture | 16 lines |
| Wave pictures | 7, changed every 4 frames (8 in world 4) |
| Rise and fall of the water | 2 to 32 pixels, by world |
| Period of the rise and fall | 256 frames |

::: tip In the remake
By default, everything that takes turns is averaged: the sky colours, the light made of them, the waves of the water and
of the lava, and the second playfield under them. So there is no flicker at any screen rate. The option "Original game"
brings the alternation back on a screen of 50 Hz or a multiple of it; at another rate it stays averaged. The key I still
turns the alternation of the sky on or off.
:::
