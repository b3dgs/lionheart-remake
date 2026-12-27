---
title: Wie das Remake funktioniert
description: Die Module, ein Step der Logik, wem was gehört, die Datendateien und die Tests.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Wie das Remake funktioniert

Diese Seite ist für Sie, wenn Sie Java und Spiele kennen, aber diesen Code nicht.

## Die Regeln des Codes

| Regel | Warum sie wichtig ist |
|---|---|
| Eine einzige Logik mit 50 Steps pro Sekunde | Alle Positionen, Geschwindigkeiten und Timer liegen in der Logik. Das Zeichnen interpoliert nur |
| Kein Name einer Welt, eines Levels oder eines Gegners im Code | Ein Level benennt sein Theme, seine Objekte und seine Regeln in Daten |
| Kein globaler Held | Eingaben je Spieler, eine Kamera je Ansicht, ein Zufallsgenerator mit Seed je Welt |
| Zahlen der Specs sind Daten oder benannte Konstanten | So lässt sich nachvollziehen, woher jede stammt |
| Konvertierte Dateien werden nie von Hand bearbeitet | Ändern Sie den Konverter oder schreiben Sie ein Override neben die Datei |

Ein Tile misst 16 Pixel und 1 Meter. Die Specs rechnen in Pixeln mit y nach unten; die Engine verwendet Meter,
y nach oben und Sekunden. Eine Klasse, `core.Scale`, macht jede Umrechnung.

## Die Module

| Modul | Enthält | Ausgeliefert |
|---|---|---|
| `game` | Die ganze Logik, das Zeichnen und die Ressourcen, plattformunabhängig | In beiden Launchern |
| `desktop` | Der Desktop-Launcher: ein OpenGL-Fenster, oder AWT, wo OpenGL nicht verfügbar ist, Tastatur, Maus und Gamepads | Ja |
| `android` | Der Gradle-Build von `game` mit seiner Activity | Ja |
| `editor` | Der Editor der Daten, mit Playtests | Nie |
| `convert` | Die Konverter von den Originaldateien zu den Ressourcen | Nie |

## Ein Step

Bei jedem Step ruft die Szene die Simulation auf, die Folgendes tut:

1. Die Eingaben jedes Spielers lesen, von den Geräten oder aus aufgezeichneten Frames in Tests.
2. Die Position jeder Kamera speichern.
3. Die Systeme in dieser Reihenfolge ausführen: Held, Akteure, Bewegung, Kollision, Kontakte, Kampf, Pickups, Spawn,
   Levelregeln. Danach die Erzeugungen und Entfernungen anwenden.
4. Die Ereignisse des Steps (Sound, Treffer, Pickup, Levelende) an die Listener weitergeben, in der Reihenfolge, in der
   sie gemeldet wurden.
5. Jede Kamera bewegen.

Das Zeichnen läuft mit der Bildwiederholrate Ihres Bildschirms. Jede Position wird zwischen ihrem Wert am Anfang und am
Ende des letzten Steps gezeichnet. Das Zeichnen ändert nichts.

## Wem was gehört

| Was | Regel |
|---|---|
| Zustand einer Partie | Eine `Simulation` und ihre Welt. Kein statisches Feld, das sich ändert |
| Zufall | Ein Zufallsgenerator mit Seed je Welt |
| Eingaben | Nur Aktionen, nie Tasten |
| Kameras | Eine je Ansicht; das Level setzt ihre Grenzen, der Held ist ihr Ziel |
| Ereignisse | Von Systemen gemeldet, von Sound, Anzeigeleiste und Level gelesen |

## Datendateien

Jede Datendatei ist striktes JSON, mit `format` und `version` zuerst. Welten, Level, Themes, Akteurtypen,
Schwierigkeitsstufen und Geschichten sind Dateien. Konverter schreiben für dieselbe Eingabe dieselben Bytes, so kann
eine Prüfung Ihnen sagen, was abweicht.

## Entscheidungen

| Nummer | Entscheidung |
|---|---|
| 1 | Einheiten und Maßstab |
| 2 | Packages, damit viele Arbeiten laufen können, ohne sich eine Datei zu teilen |
| 3 | Die drei Ansichten und ihre Ränder |
| 4 | Der Step mit 50 pro Sekunde und die Interpolation |
| 5 | Die auf die Arbeitspakete aufgeteilten Akteurtypen |
| 6 | Datenformate |
| 7 | Optionen und Speicherstände im Benutzerdatenordner |
| 8 | Konvertierte Dateien |
| 9 | Der Entwicklungsbuild, mit einer Galerie und einer Debug-Ansicht |

## Tests

| Prüfung | Was sie zeigt |
|---|---|
| Headless-Tests | Spielregeln, ohne Fenster |
| Playtests | Aufgezeichnete Eingaben spielen ein Level bis zum Ausgang und prüfen, was unterwegs passiert |
| Tests der ganzen Geschichte | Die Geschichte wird in den vier Stufen durchlaufen und auf Normal und Schwer mit aufgezeichneten Routen gespielt |
| Bildschirmtest | Die erste Szene, auf einem isolierten Display |
| Datenprüfungen | Namen, Größen, Herkunft und Schemas der Assets |
| Android-Prüfung | Installieren, Starten und Antippen auf einem Emulator |

Führen Sie `mvn clean verify` aus und für die Assets `python3 -I scripts/check-assets.py`.
