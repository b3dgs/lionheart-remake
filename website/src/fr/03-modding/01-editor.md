---
title: L'éditeur
description: Ce que vous apporte l'éditeur de bureau du jeu.
---

<!-- Sources: docs/editor.md -->

# L'éditeur

L'éditeur est l'éditeur de bureau de LionEngine avec l'extension du jeu. Compilez-le et lancez-le depuis la racine du
dépôt :

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Sans fenêtre, le même jar exécute des commandes : `validate`, `playtest`, `render`, `serve` et `help`.

| Partie | Ce qu'elle fait |
|---|---|
| Formats | Connaît tous les fichiers de données du jeu : monde, niveau, thème, type d'acteur, placement, et plus |
| Marques des cases | Peint `rope`, `climbing`, `damaging`, `deadly` et `destructible` |
| Vérifications d'un niveau | Signale un départ manquant, une sortie vers nulle part, des paires de tuiles jamais vues dans les cartes originales |
| Jouer | Joue seul n'importe quel fichier de niveau ; un script se termine quand le niveau se termine par sa sortie |
| Pinceau | Dessine le sol, avec un assistant qui apprend à partir des cartes |
| Outil ligne | Dessine une ligne de sol sous forme de ligne brisée, ses extrémités et son remplissage appris des cartes |
| Niveau dusk | Un court niveau dessiné au pinceau, avec un thème issu du générateur |

Retour à [Comment modder](./index.md).
