---
title: How the original works
description: The tricks that made Lionheart possible on an Amiga 500.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# How the original works

Lionheart ran on an Amiga 500. These pages tell how it did some of its effects, in plain words. They were written from
the descriptions of the original in the repository, which give the numbers.

| Page | The trick |
|---|---|
| [What a stage is made of](./01-stage.md) | The files behind one stage |
| [Colours by line](./02-colours.md) | More colours than the palette holds |
| [The 2.5D marsh](./03-marsh.md) | Depth without a picture per line |
| [Waves and sky](./04-waves-and-sky.md) | One frame out of two |
| [Sound effects](./05-sound-effects.md) | Effects as notes of the music |
| [The flight](./06-flight.md) | Two steps per picture |

## Words used

| Word | Meaning |
|---|---|
| Frame | One pass of the main loop, 1/50 second (1/25 in the flight) |
| Step | One run of the hero and of the objects. Always 1/50 second |
| Playfield | A layer of graphics that the Amiga chips draw on their own |
| Copper | A small co-processor of the Amiga that changes settings while the screen is drawn |
| Plane | One bit of the colour number of a pixel. 3 planes give 8 colours |

::: tip The pictures
The pictures of the original on these pages are rebuilt from the decoded data, at the start of a stage, without sprites.
:::
