---
title: The 2.5D marsh without a picture per line
description: A perspective floor made from one picture, each line moved at its own speed.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# The 2.5D marsh without a picture per line

## What you see

Under the mountains, a marsh or a lake of lava stretches into the distance. When you walk, the near part moves fast and
the far part barely moves. It looks like a floor seen in perspective.

<img src="/shots/original-4-1.png" alt="Fourth world: a lava floor seen in perspective under red mountains">

## How the machine did it

There is one flat picture of the marsh or the lava, 640 pixels wide and 96 lines high. No picture is made for each line of
depth. The effect comes from scrolling **each line of that picture by its own amount**.

1. A distance is taken from the camera position, and it wraps after 128.
2. Each line has a factor. It goes from 161 for the farthest line to 541 for the nearest, by steps of 4.
3. The distance is multiplied by the factor of the line.
4. The copper sets the scroll of that line before it is drawn.

The result: a line moves by its factor divided by 512, for each pixel the camera moves.

| Line | Factor | Pixels moved per pixel of the map |
|---|---|---|
| Farthest (top) | 161 | 0.31 |
| Nearest (bottom) | 541 | 1.06 |

The picture repeats every factor divided by 2 pixels on each line, which is why the distance can wrap without a visible
jump.

## Why it works

Your eye reads different speeds as different depths. The farther line moves about a third as fast as the nearest one. The
cost is one scroll value per line, and no extra memory for the picture.

::: tip In the remake
Views of 240 lines need more marsh than the original drew. The perspective floor continues with the same progression.
With the option "Original game" the view keeps the 208 lines of the original.
:::
