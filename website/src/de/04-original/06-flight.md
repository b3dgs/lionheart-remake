---
title: Doppeltes Tempo im Flug
description: In Welt 6 zwei Steps des Spiels je Bild, 25 Bilder pro Sekunde.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Doppeltes Tempo im Flug

## Was Sie sehen

Auf dem Drachen fühlt sich das Spiel immer noch schnell an. Das Bild ändert sich jedoch seltener als in den anderen
Welten.

<img src="/shots/remake-6-1-side-by-side.png" alt="Der Flug auf dem Drachen: links das Original, rechts das Remake">

## Wie die Maschine es gemacht hat

In Welt 6 zeichnet ein Durchlauf der Hauptschleife ein Bild und wartet auf zwei Bildschirmaktualisierungen. In diesem
Durchlauf werden der Held und die Objekte **zweimal** ausgeführt.

| | Andere Welten | Welt 6 |
|---|---|---|
| Bildschirmaktualisierungen je Bild | 1 | 2 |
| Steps von Held und Objekten je Bild | 1 | 2 |
| Steps pro Sekunde | 50 | 50 |
| Bilder pro Sekunde | 50 | 25 |
| Kamerabewegungen pro Sekunde | 50 | 25 |

Geschwindigkeiten und Timer ändern sich also nicht: Ein Tod dauert 38 oder 37 Frames statt 75, bei gleicher Dauer. Die
zweite Ausführung des Helden geschieht bei abgeschaltetem Zwangs-Scrolling, er wird also nicht zweimal geschoben.

Wenn der Bildschirm schwarz ist, wird das Warten auf die zweite Aktualisierung übersprungen.

<img src="/shots/original-6-1.png" alt="Der Himmel am Anfang des Flugs, mit Wolken">

::: tip Im Remake
Der Flug wird mit der Bildwiederholrate Ihres Bildschirms gezeichnet. Die Option „Originalspiel“ bringt die alte Rate
von 25 Bildern pro Sekunde zurück.
:::
