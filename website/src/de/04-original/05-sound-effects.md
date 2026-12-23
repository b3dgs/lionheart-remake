---
title: Soundeffekte als Instrumente
description: Die Effekte sind Instrumente der Musik des Levels, auf einer Stimme gespielt, mit Prioritäten.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Soundeffekte als Instrumente

## Was Sie hören

Die Musik setzt nie aus, wenn Sie springen, zuschlagen oder getroffen werden. Die Effekte klingen wie ein Teil derselben
Welt.

<img src="/shots/original-1-3.png" alt="Ein Level, dessen Musikmodul auch seine Soundeffekte enthält">

## Wie die Maschine es gemacht hat

Es gibt keine separate Sounddatei. Ein Effekt ist eine **Note, gespielt mit einem Instrument der Musik des Levels**.
Eine Tabelle gibt für jeden Effekt das Instrument, die Note, eine Sperrzeit und eine Priorität an. Der Effekt wird auf
der vierten Stimme des Chips gespielt.

| Regel | Was passiert |
|---|---|
| Priorität | Ein neuer Effekt ersetzt den laufenden, wenn seine Priorität gleich oder höher ist oder wenn die Sperrzeit vorbei ist |
| Die Musik | Sie startet eine Weile keine Noten auf dieser Stimme: die Sperrzeit geteilt durch 6, in Zeilen |
| Rückkehr | Die Musik nimmt sich die Stimme bei ihrer nächsten Note mit einem Instrument zurück |

Die ersten 14 Effekte sind allen Welten gemeinsam, aber ihr Instrument hat in der Musik jeder Welt eine andere Nummer.

| Priorität | Effekte |
|---|---|
| 5 | Held wird getroffen, Held stirbt, Katapult |
| 4 | Kleine Explosion |
| 3 | Kristallzähler |
| 2 | Tränke |
| 1 | Treffer und Sprünge der Gegner, einige Welteffekte |
| 0 | Der Rest |

## Die Zahlen

| Angabe | Wert |
|---|---|
| Zeilen der Effekttabelle | 74 |
| Takt der Musikuhr | 49,53 Ticks pro Sekunde, nicht 50 |
| Länge der Samples | 40 ms bis 1,57 s |
| Von Effekten belegte Stimmen | 1 |

Ein Effekt nutzt keine Samples: Er ist ein synthetisches Instrument, eine kurze gerundete Welle. Sie liefert Töne nahe 3100,
259 oder 518 Hz.

::: tip Im Remake
Die Musik besteht aus den Originalmodulen, abgespielt von ihrem eigenen Replay-Programm. Die Effekte behalten die
ursprünglichen Prioritäten.
:::
