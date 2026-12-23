---
title: Woraus ein Level besteht
description: Die Dateien eines Levels des Originals und was jede enthält.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# Woraus ein Level besteht

## Was Sie sehen

Eine Höhle, ein Sumpf oder eine Burg mit Scrolling, dazu Gegner, ein Hintergrund und Musik.

<img src="/shots/original-2-1.png" alt="Der Anfang eines Höhlenlevels: eine Reihe Felsen über einer dunklen Höhle mit Spinnennetzen">

## Wie die Maschine es gemacht hat

Ein Skript listet die Level auf, mit Flags für jedes: zweiter Hintergrund, Wasser, wechselnder Himmel, Mond, Ritt,
Ladebild. Jedes Level lädt dann seine Dateien.

| Dateityp | Enthält |
|---|---|
| `.MAC` | Header: Kartengröße, 32 Farben, Anzahl der Bitplanes, welche Objekte verwendet werden |
| `.MAP`, `.HMA` | Die Tiles und den Boden, Zelle für Zelle. `.HMA` ist die Karte der schwereren Stufen |
| `.MOB` | Die Tile-Bilder |
| `.NMY`, `.GEG`, `.HGE` | Gegnerarten und Animationen, und wo jeder platziert ist |
| `.OBJ` | Die Bilder der Objekte. Die unbenutzten werden nach dem Laden verworfen |
| `.PLF` | Die Hintergrundebenen |
| `.SKY`, `.BCK`, `.FOR` | Die [Farblisten](./02-colours.md) |
| `.MUS` | Die Musik, die auch die [Soundeffekte](./05-sound-effects.md) enthält |
| `.PIC` | Das Bild, das beim Laden gezeigt wird |

## Die Zahlen

| Angabe | Wert |
|---|---|
| Größe eines Tiles | 16 x 16 Pixel |
| Bytes je Zelle einer Karte | 3 (Tile und Flags in zweien, Boden in einem) |
| Größte Kartenbreiten | 898 Tiles (Level 4_1), 760 (6_1) |
| Bitplanes der Tiles | 3, 4 oder 6, je nach Welt |
| Bodenformen | Flach oder Schrägen von 30, 45 und 60 Grad, mit Wänden und Decke |

Welt 2 nutzt 6 Bitplanes: ihre zweiten 32 Farben sind die ersten 32 mit halber Helligkeit.
