---
title: Wie das Original funktioniert
description: Die Tricks, die Lionheart auf einem Amiga 500 möglich gemacht haben.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# Wie das Original funktioniert

Lionheart lief auf einem Amiga 500. Diese Seiten erzählen in einfachen Worten, wie es einige seiner Effekte erzeugt hat.
Sie wurden nach den Beschreibungen des Originals im Repository geschrieben, die die Zahlen nennen.

| Seite | Der Trick |
|---|---|
| [Woraus ein Level besteht](./01-stage.md) | Die Dateien hinter einem Level |
| [Farben je Zeile](./02-colours.md) | Mehr Farben, als die Palette fasst |
| [Der 2.5D-Sumpf](./03-marsh.md) | Tiefe ohne ein Bild je Zeile |
| [Wellen und Himmel](./04-waves-and-sky.md) | Ein Frame von zweien |
| [Soundeffekte](./05-sound-effects.md) | Effekte, gespielt als Noten der Musik |
| [Der Flug](./06-flight.md) | Zwei Steps je Bild |

## Verwendete Wörter

| Wort | Bedeutung |
|---|---|
| Frame | Ein Durchlauf der Hauptschleife, 1/50 Sekunde (1/25 im Flug) |
| Step | Eine Ausführung des Helden und der Objekte. Immer 1/50 Sekunde |
| Playfield | Eine Grafikebene, die die Chips des Amiga eigenständig zeichnen |
| Copper | Ein kleiner Koprozessor des Amiga, der Einstellungen ändert, während der Bildschirm gezeichnet wird |
| Bitplane | Ein Bit der Farbnummer eines Pixels. 3 Bitplanes ergeben 8 Farben |

::: tip Die Bilder
Die Bilder des Originals auf diesen Seiten sind aus den dekodierten Daten neu aufgebaut, am Anfang eines Levels, ohne
Sprites.
:::
