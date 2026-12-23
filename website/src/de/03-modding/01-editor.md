---
title: Der Editor
description: Was Ihnen der Desktop-Editor des Spiels bietet.
---

<!-- Sources: docs/editor.md -->

# Der Editor

Der Editor ist der Desktop-Editor von LionEngine mit der Erweiterung des Spiels. Bauen und starten Sie ihn im
Wurzelverzeichnis des Repositorys:

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Ohne Fenster führt dasselbe jar Befehle aus: `validate`, `playtest`, `render`, `serve` und `help`.

| Teil | Was er tut |
|---|---|
| Formate | Kennt jede Datendatei des Spiels: Welt, Level, Theme, Akteurtyp, Platzierung und mehr |
| Markierungen der Zellen | Malt `rope`, `climbing`, `damaging`, `deadly` und `destructible` |
| Prüfungen eines Levels | Meldet einen fehlenden Start, einen Ausgang ins Nirgendwo, Tile-Paare, die nie in den Originalkarten vorkommen |
| Spielen | Spielt jede Level-Datei einzeln; ein Skript endet, wenn das Level durch seinen Ausgang endet |
| Pinsel | Zeichnet Boden, mit einem Assistenten, der aus den Karten lernt |
| Linienwerkzeug | Zeichnet eine Bodenlinie als Polylinie, mit Enden und Füllung, die aus den Karten gelernt sind |
| Dusk-Level | Ein kurzes, mit dem Pinsel gezeichnetes Level, mit einem Theme aus dem Generator |

Zurück zu [Modding](./index.md).
