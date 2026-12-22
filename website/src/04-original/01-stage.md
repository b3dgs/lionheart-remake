---
title: What a stage is made of
description: The files of a stage of the original and what each one holds.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# What a stage is made of

## What you see

A cave, a swamp or a castle that scrolls, with enemies, a background and music.

<img src="/shots/original-2-1.png" alt="The start of a cave stage: a row of rocks over a dark cave with spider webs">

## How the machine did it

A script lists the stages, with flags for each: a second background, water, alternating sky, moon, ride, loading
picture. Each stage then loads its files.

| File type | Holds |
|---|---|
| `.MAC` | Header: map size, 32 colours, number of planes, which objects are used |
| `.MAP`, `.HMA` | The tiles and the ground, cell by cell. `.HMA` is the map of the harder difficulties |
| `.MOB` | The tile pictures |
| `.NMY`, `.GEG`, `.HGE` | Enemy kinds and animations, and where each one is placed |
| `.OBJ` | The pictures of the objects. The unused ones are dropped after loading |
| `.PLF` | The background layers |
| `.SKY`, `.BCK`, `.FOR` | The [lists of colours](./02-colours.md) |
| `.MUS` | The music, which also holds the [sound effects](./05-sound-effects.md) |
| `.PIC` | The picture shown while loading |

## The numbers

| Fact | Value |
|---|---|
| Size of a tile | 16 x 16 pixels |
| Bytes per cell of a map | 3 (tile and flags in two, ground in one) |
| Largest map widths | 898 tiles (stage 4_1), 760 (6_1) |
| Planes of the tiles | 3, 4 or 6, by world |
| Ground shapes | Flat, or slopes of 30, 45 and 60 degrees, with walls and ceiling |

World 2 uses 6 planes: its second 32 colours are the first ones at half brightness.
