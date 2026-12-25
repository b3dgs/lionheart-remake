---
title: Comment modder
description: Les fichiers d'un niveau et les étapes pour en créer un.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# Comment modder

Un niveau est un simple dossier de fichiers de données. Le jeu le lit et l'éditeur le vérifie. Pas de code :
placez vos fichiers dans un dossier `data` à côté du jeu, avec les chemins qu'ils ont sous `game/src/main/resources/`, et
lancez-le. Un fichier y remplace celui du jeu, un nouveau fichier s'y ajoute. Sur Android, le dossier est
`Android/data/com.b3dgs.lionheart/files/data`.

Le dossier `worlds/custom/levels/dusk/` sous `game/src/main/resources/` est un exemple complet. Prenez-le comme point de
départ.

## Les fichiers d'un niveau

| Fichier | Format | Contient |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Thème, niveau, difficultés, acteurs, règles (musique, ligne du héros) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | La couche de tiles `ground` et la couche d'objets `objects` : départ, checkpoints, sorties |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | Les objets du niveau (facultatif) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Ciel, couleurs des tiles par ligne, couches, sol, eau, et les images à côté |
| `playtests/<name>.json` | `lionengine.playtest` | Des entrées enregistrées du départ à la sortie, avec ce qui est attendu |
| `provenance.json` | `game.provenance` | Auteur, source, licence et outils de chaque fichier du dossier |

Un niveau nomme son tileset par une clé : un nouveau niveau peut donc utiliser les tiles d'un monde original. Les
couleurs viennent alors de votre thème. La collision vient de la tile : vous ne la dessinez jamais à la main. Les
marques (`rope`, `climbing`, `damaging`, `deadly`, `destructible`) sont peintes sur une case là où elle doit différer.

## Les étapes

1. Copiez le dossier du niveau dusk, renommez-le et changez les clés de `stage.json`.
2. Ouvrez `level.json` dans l'[éditeur](./01-editor.md). Dessinez le sol avec le pinceau, ou posez des blocs découpés
   dans les cartes originales. Corrigez les cases rouges à la main. Placez le départ, les checkpoints et la sortie.
3. Créez le thème : copiez-en un de l'original et lancez le générateur dessus, puis changez les couleurs que vous
   voulez.
4. Écrivez un playtest qui termine le niveau, et lancez-le.
5. Vérifiez les données et les assets.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

Un niveau joué seul recommence à sa fin. Pour l'ajouter au jeu, il faut qu'une histoire le nomme dans
`stories/<story>/story.json`.
