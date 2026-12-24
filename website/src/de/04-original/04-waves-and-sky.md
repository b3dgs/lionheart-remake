---
title: Wellen und Himmel, ein Frame von zweien
description: Was in jedem Frame wechselt und warum es wie mehr Farben und durchsichtiges Wasser aussieht.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Wellen und Himmel, ein Frame von zweien

## Was Sie sehen

Durchsichtiges Wasser mit Wellen. In manchen Leveln ein Himmel mit Farbtönen, die die Palette nicht haben
dürfte.

<img src="/shots/remake-1-1-side-by-side.png" alt="Wasser am unteren Rand des ersten Levels: links das Original, rechts das Remake">

## Wie die Maschine es gemacht hat

Der Bildschirm zeigt 50 Frames pro Sekunde. Zwei Varianten wechseln sich ab, jede ist also 25-mal pro Sekunde zu sehen,
und Ihr Auge vermischt sie.

| Element | Ein Frame | Der nächste Frame |
|---|---|---|
| Himmel | Erste Farbe jeder Zeile | Zweite Farbe jeder Zeile |
| Wellen | Wellen-Sprites gezeichnet; das zweite Playfield ist ab dem oberen Rand der Wellen abwärts aus | Keine Wellen-Sprites; das zweite Playfield ist wieder da |

Der Mittelwert zweier Farben ist eine Farbe, die die Maschine nicht selbst erzeugen kann. Der Mittelwert von „Welle“ und
„keine Welle“ wirkt durchsichtig.

Der Himmel wechselt in den Leveln 1_1, 3_1, 4_1, 5_1 und 8_1. Eine Taste des Spiels, I, schaltet den Wechsel in jedem
Level ein oder aus. Die Pause wird nur auf den Frames mit Wellen angenommen, ein pausiertes Bild zeigt sie also immer.

<img src="/shots/original-4-1.png" alt="Vierte Welt, eines der Level, deren Himmel zwischen zwei Farblisten wechselt">

## Unter der Oberfläche

An der Oberfläche verlässt der Copper die Farblisten. Farbe 0 wird zur Farbe des Wassers, und die anderen Farben werden
um einen Betrag je Kanal geändert: In gewöhnlichem Wasser sinkt Rot um 5, Blau um 1. In Welt 4 steigt Rot um 10, Grün
und Blau sinken um 6, und das zweite Playfield verschwindet.

Die Zeilen unter Wasser schwanken außerdem: Jede Gruppe von 8 Zeilen ist um 0 bis 6 Pixel nach rechts verschoben, und
die Werte wandern nach oben. Der Held wird als ein Block verschoben. In Welt 4 schwankt nichts.

## Die Zahlen

| Angabe | Wert |
|---|---|
| Höhe des Wellenbilds | 16 Zeilen |
| Wellenbilder | 7, gewechselt alle 4 Frames (8 in Welt 4) |
| Steigen und Fallen des Wassers | 2 bis 32 Pixel, je nach Welt |
| Periode des Steigens und Fallens | 256 Frames |

::: tip Im Remake
Standardmäßig wird alles gemittelt, was sich abwechselt: die Himmelsfarben, das Licht aus ihnen, die Wellen von Wasser
und Lava und das zweite Playfield darunter. So gibt es bei keiner Bildwiederholrate ein Flimmern. Die Option
„Originalspiel“ bringt den Wechsel auf einem Bildschirm mit 50 Hz oder einem Vielfachen davon zurück; bei einer anderen
Rate bleibt der Mittelwert. Die Taste I schaltet den Wechsel des Himmels weiterhin ein oder aus.
:::
