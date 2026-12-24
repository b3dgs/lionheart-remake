---
title: Der 2.5D-Sumpf ohne ein Bild je Zeile
description: Ein perspektivischer Boden aus einem einzigen Bild, jede Zeile mit eigener Geschwindigkeit bewegt.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# Der 2.5D-Sumpf ohne ein Bild je Zeile

## Was Sie sehen

Unter den Bergen erstreckt sich ein Sumpf oder ein Lavasee in die Ferne. Wenn Sie laufen, bewegt sich der nahe Teil
schnell und der ferne kaum. Es sieht aus wie ein Boden in der Perspektive.

<img src="/shots/original-4-1.png" alt="Vierte Welt: ein perspektivischer Lavaboden unter roten Bergen">

## Wie die Maschine es gemacht hat

Es gibt ein flaches Bild des Sumpfes oder der Lava, 640 Pixel breit und 96 Zeilen hoch. Für die einzelnen Tiefenzeilen
wird kein eigenes Bild erzeugt. Der Effekt entsteht dadurch, dass **jede Zeile dieses Bildes um ihren eigenen Betrag**
gescrollt wird.

1. Aus der Kameraposition wird eine Distanz berechnet; sie beginnt nach 128 wieder von vorn.
2. Jede Zeile hat einen Faktor. Er reicht von 161 für die hinterste Zeile bis 541 für die vorderste, in Schritten von 4.
3. Die Distanz wird mit dem Faktor der Zeile multipliziert.
4. Der Copper setzt den Scroll dieser Zeile, bevor sie gezeichnet wird.

Das Ergebnis: Eine Zeile bewegt sich bei jedem Pixel der Kamerabewegung um ihren Faktor geteilt durch 512.

| Zeile | Faktor | Bewegte Pixel je Pixel der Karte |
|---|---|---|
| Hinterste (oben) | 161 | 0,31 |
| Vorderste (unten) | 541 | 1,06 |

Das Bild wiederholt sich in jeder Zeile alle „Faktor geteilt durch 2“ Pixel. Deshalb kann die Distanz ohne sichtbaren
Sprung wieder von vorn beginnen.

## Warum es funktioniert

Ihr Auge deutet verschiedene Geschwindigkeiten als verschiedene Tiefen. Die hinterste Zeile bewegt sich etwa ein Drittel
so schnell wie die vorderste. Das kostet einen Scrollwert je Zeile und keinen zusätzlichen Speicher für das Bild.

::: tip Im Remake
Ansichten mit 240 Zeilen brauchen mehr Sumpf, als das Original gezeichnet hat. Der perspektivische Boden wird mit
derselben Progression fortgesetzt. Mit der Option „Originalspiel“ behält die Ansicht die 208 Zeilen des Originals.
:::
