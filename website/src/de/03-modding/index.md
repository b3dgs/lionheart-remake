---
title: Modding
description: Die Dateien eines Levels und die Schritte, um eines zu bauen.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# Modding

Ein Level ist ein einfacher Ordner mit Datendateien. Das Spiel liest ihn und der Editor prüft ihn. Kein Code:
Legen Sie Ihre Dateien in einen Ordner `data` neben dem Spiel, mit den Pfaden, die sie unter `game/src/main/resources/` haben,
und starten Sie es. Eine Datei dort ersetzt die des Spiels, eine neue Datei kommt hinzu. Auf Android ist der Ordner
`Android/data/com.b3dgs.lionheart/files/data`.

Der Ordner `worlds/custom/levels/dusk/` unter `game/src/main/resources/` ist ein vollständiges Beispiel. Beginnen Sie
damit.

## Die Dateien eines Levels

| Datei | Format | Enthält |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Theme, Level, Stufen, Akteure, Regeln (Musik, Linie des Helden) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | Die Tile-Ebene `ground` und die Objekt-Ebene `objects`: Start, Checkpoints, Ausgänge |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | Die Objekte des Levels (optional) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Himmel, Farben der Tiles je Zeile, Ebenen, Boden, Wasser und die Bilder daneben |
| `playtests/<name>.json` | `lionengine.playtest` | Aufgezeichnete Eingaben vom Start bis zum Ausgang, mit dem, was erwartet wird |
| `provenance.json` | `game.provenance` | Autor, Quelle, Lizenz und Werkzeuge jeder Datei des Ordners |

Ein Level benennt sein Tileset per Schlüssel, so kann ein neues Level die Tiles einer Originalwelt verwenden. Die Farben
kommen dann aus Ihrem Theme. Die Kollision kommt aus dem Tile: Sie zeichnen sie nie von Hand. Markierungen (`rope`,
`climbing`, `damaging`, `deadly`, `destructible`) werden über eine Zelle gemalt, wo diese abweichen soll.

## Die Schritte

1. Kopieren Sie den Ordner des Dusk-Levels, benennen Sie ihn um und ändern Sie die Schlüssel in `stage.json`.
2. Öffnen Sie `level.json` im [Editor](./01-editor.md). Zeichnen Sie den Boden mit dem Pinsel oder setzen Sie Blöcke
   ein, die aus den Originalkarten ausgeschnitten sind. Korrigieren Sie die roten Zellen von Hand. Platzieren Sie den
   Start, die Checkpoints und den Ausgang.
3. Erstellen Sie das Theme: Kopieren Sie eines des Originals und lassen Sie den Generator darauf laufen, dann ändern Sie
   die Farben, die Sie möchten.
4. Schreiben Sie einen Playtest, der das Level beendet, und führen Sie ihn aus.
5. Prüfen Sie die Daten und die Assets.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

Ein einzeln gespieltes Level beginnt an seinem Ende von vorn. Um es ins Spiel zu bringen, muss eine Geschichte es
nennen, in `stories/<story>/story.json`.
