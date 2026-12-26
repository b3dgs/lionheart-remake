---
layout: home
title: Das Spiel
description: Lionheart, das Amiga-Spiel von 1993, und sein Remake.
hero:
  name: Lionheart Remake
  text: Das Amiga-Spiel von 1993, neu gemacht
  tagline: Ein Remake auf LionEngine 11, für Windows, Linux und Android, mit einem Bild so nah am Original wie möglich.
  image:
    src: /shots/original-1-1.png
    alt: Der Anfang des ersten Levels, neu aufgebaut aus den Daten des Originals
  actions:
    - theme: brand
      text: Downloads
      link: /de/01-download/
    - theme: alt
      text: Wie das Original funktioniert
      link: /de/04-original/
features:
  - title: Die ganze Geschichte
    details: 14 Level in 8 Welten, fünf Bosskämpfe, das geheime Level, beide Enden, Intro und Outro.
  - title: Drei Ansichten
    details: Eine 4:3-Ansicht mit 320 x 240 oder eine breite bis 426 x 240, und das Original mit 280 x 208 mit der Option „Originalspiel“.
  - title: Offen für Änderungen
    details: Texte, Bilder, Sounds, Level, Themes und Welten sind einfache Dateien in Ordnern, gelesen und geprüft vom Editor des Spiels.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## Was Lionheart ist

Lionheart wurde von Thalion Software entwickelt und 1993 für den Amiga veröffentlicht. Seine Urheber, so wie das Spiel
sie am Ende nennt:

| Urheber | Beitrag |
|---|---|
| Erwin Kloibhofer | Hauptprogrammierung |
| Michael Bittner | Zusätzliche Programmierung, Intro, Outro, 3D-Scroller, Ideen |
| Henk Nieborg | Grafik, Animationen, Ideen |
| Erik Simon | Konzept, Game Design, einige Farben |
| Matthias Steinwachs | Komposition, Musik, Soundeffekte |
| Matthias Moerstedt | Patch der Soundroutine |
| Jurie Horneman | Geschichte, Ideen |
| Dieter Rottermund | Coverillustration |

Tests und Hilfe: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha und
Reinhardt Franz.

## Was das Remake ist

Das Remake wird von Byron 3D Games Studio auf [LionEngine](https://github.com/b3dgs/lionengine) 11 geschrieben, in Java
21, unter der GNU General Public License 3. Sie können die ganze Geschichte spielen, und das Gameplay folgt dem
Original. Der Code liegt im [Repository](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="Das Launcher-Menü des Remakes: Spielmodus, Szenario, Stufe, Start, Optionen">

| Stufe | Was sie ist |
|---|---|
| Anfaenger | Neu. Ein Herz und ein Versuch mehr als auf Normal, Schläge doppelt so stark |
| Normal, Schwer, Lionhard | Wie im Original, mit ihren eigenen Leveln |

| Ansicht | Größe | Hinweis |
|---|---|---|
| Original | 280 x 208, auf einem Bildschirm von 320 x 240 im Fenster | Mit der Option „Originalspiel“: das Spiel wie auf dem Amiga |
| 4:3 | 320 x 240 | |
| Breit | 240 hoch, bis 426 breit | So breit wie Ihr Bildschirm, darüber hinaus schwarze Ränder |

Die Option „Originalspiel“ macht das Remake in allem zum Originalspiel: seine Ansicht, seine Regeln und Zeiten, das
Flimmern von Himmel und Wellen auf einem Bildschirm mit 50 Hz, der Flug mit 25 Bildern pro Sekunde keine dynamischen
Effekte in den Zwischensequenzen und keine Atmosphäre in den Welten. Ohne sie wählen Sie 4:3 oder Breit.

Sie können in sechs Sprachen spielen: Englisch, Französisch, Deutsch, Spanisch, Portugiesisch und Italienisch.

<img src="/shots/remake-1-1-side-by-side.png" alt="Der Anfang des ersten Levels: links das Original, rechts das Remake">

## Was bewusst anders ist

| Änderung | Im Remake |
|---|---|
| Bugs des Originals | 13 sind behoben, 4 bleiben (zerbrochene Tiles bleiben nach einem Tod zerbrochen, ein Treffer in der Deckung löst einen Gegenschlag aus, eine schwimmende Plattform sinkt unbegrenzt, der erste Boss beendet seinen Angriff, nachdem er getötet wurde) |
| Neustart | Am Checkpoint, der am weitesten vorn liegt, nicht am zuletzt berührten |
| Bild des Helden | Sofort angezeigt, ohne die Verzögerung von zwei Steps |
| Flimmern | Standardmäßig keines: alles, was sich abwechselt, die Himmelsfarben und die Wellen von Wasser und Lava, wird gemittelt. Die Option „Originalspiel“ bringt das Original auf einem Bildschirm mit 50 Hz zurück |
| Explosionen und Trümmer | Überall die Effekte eines schnellen Amiga und ein Feuerbogen mit doppelt so vielen Teilen |
| Extras | Ein Launcher-Menü, die Option „Originalspiel“, eine Stufe für Anfänger, eine Sprunghilfe, die Modi Speedrun, Kampf, Versus, Koop und Netzwerk, dynamische Effekte in den Zwischensequenzen und eine Atmosphäre der Welten |

::: tip Was noch nicht fertig ist
Eine gespeicherte Geschichte lässt sich nach dem Verlassen des Spiels nicht fortsetzen,
und einige Texte des Intros und der Credits gibt es nur auf Englisch.
:::
