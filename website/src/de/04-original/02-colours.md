---
title: Farben je Zeile
description: Der Himmel, der Farbverlauf des Vordergrunds und der Mond, ein Farbwechsel je Zeile.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Farben je Zeile

## Was Sie sehen

Ein Himmel, der von Violett zu Rosa verläuft. Steinmauern, die beim Hinaufklettern ihren Farbton ändern. Weit mehr
Farben, als 8 oder 16 hergeben sollten.

<img src="/shots/original-3-2.png" alt="Eine Burg mit einem Totenkopf-Tor unter einem Himmel, der von Gelb in Rosa übergeht">

## Wie die Maschine es gemacht hat

Der Copper wartet auf jede Bildschirmzeile und schreibt dann neue Farben in die Farbregister. Drei Listen speisen ihn:

| Liste | Ändert | Indiziert über |
|---|---|---|
| `.SKY` | Farbregister 0, hinter allem | Die Zeile des Hintergrunds oder die Zeile des Bildschirms plus einen Teil der Position |
| `.FOR` | Farben 1 bis 6 (Tiles und Objekte) | Die Zeile der Karte |
| `.BCK` | Farben 9 bis 15 (zweites Playfield) | Die Zeile des Hintergrunds |

Der Trick ist, dass **ein Eintrag nur eine Farbe ändert**. Eine Liste geht die Farben reihum durch, eine je Zeile. Ein
Register behält seinen Wert, bis ein anderer Eintrag ihn ändert, so können sich zwei benachbarte Zeilen nur in einer
Farbe unterscheiden. Das ergibt mit sehr wenig Aufwand einen weichen Farbverlauf.

Weil `.FOR` über die Zeile der Karte indiziert ist, gehört der Farbverlauf zum Ort: Er folgt der Kamera von selbst.
Tiles, Gegner und Objekte teilen sich diese Farben, ein springender Gegner ändert also seine Farbe. Der Held besteht aus
Hardware-Sprites mit anderen Farben, er wird deshalb nie vom Verlauf erfasst.

## Der Mond nimmt seine Farben vom Himmel

Der Mond besteht aus zwei Sprites. In jeder Zeile werden seine drei Farben ein Stück weiter unten in der Himmelsliste
gelesen. So sieht er aus wie der Himmel mit nach unten verschobenem Verlauf: Er geht in den Himmel ringsum über.

<img src="/shots/original-1-1.png" alt="Das erste Level: Wolken und Berge unter einem Himmel, der von Violett in Rosa übergeht">

## Die Zahlen

| Angabe | Wert |
|---|---|
| Zeilen der Anzeige | 208 (192 in Welt 2) |
| Farbe eines Registers | 12 Bit, 4 je Kanal |
| Einträge von `.BCK` | 352 (528 im Ritt) |
| Vor der ersten Zeile ausgeführte Einträge | 32 von `.FOR` und 32 von `.BCK` |
| Level ohne jede Liste | Welt 2: ihre Tiles haben eine feste Palette |

::: tip Im Remake
Dieselben Listen werden in eine Palette je Zeile umgewandelt, in den Theme-Dateien jedes Levels. In den höheren
Ansichten wird die letzte Farbe wiederholt.
:::
