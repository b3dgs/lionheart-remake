---
title: Comment fonctionne le remake
description: Les modules, un step de la logique, qui possède quoi, les fichiers de données et les tests.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Comment fonctionne le remake

Cette page est pour vous si vous connaissez Java et les jeux, mais pas ce code.

## Les règles du code

| Règle | Pourquoi c'est important |
|---|---|
| Une seule logique à 50 steps par seconde | Toutes les positions, vitesses et timers se trouvent dans la logique. Le dessin ne fait qu'interpoler |
| Aucun nom de monde, de niveau ou d'ennemi dans le code | Un niveau nomme son thème, ses objets et ses règles dans des données |
| Pas de héros global | Des entrées par joueur, une caméra par vue, un générateur aléatoire avec seed par monde |
| Les nombres des specs sont des données ou des constantes nommées | Vous pouvez retrouver d'où vient chacun |
| Les fichiers convertis ne sont jamais modifiés à la main | Changez le convertisseur, ou écrivez un override à côté du fichier |

Une tile fait 16 pixels et 1 mètre. Les specs comptent en pixels avec y vers le bas ; le moteur utilise des
mètres, y vers le haut, et des secondes. Une seule classe, `core.Scale`, fait toutes les conversions.

## Les modules

| Module | Contient | Livré |
|---|---|---|
| `game` | Toute la logique, le dessin et les ressources, indépendants de la plateforme | Dans les deux launchers |
| `desktop` | Le launcher de bureau : une fenêtre OpenGL, ou AWT là où OpenGL n'est pas disponible, clavier, souris et manettes | Oui |
| `android` | Le build Gradle de `game` avec son activity | Oui |
| `editor` | L'éditeur des données, avec les playtests | Jamais |
| `convert` | Les convertisseurs des fichiers originaux vers les ressources | Jamais |

## Un step

À chaque step, la scène appelle la simulation, qui fait ceci :

1. Lire les entrées de chaque joueur, depuis les périphériques ou depuis des frames enregistrées dans les tests.
2. Mémoriser la position de chaque caméra.
3. Exécuter les systèmes dans l'ordre : héros, acteurs, mouvement, collision, contacts, combat, pickups, spawn, règles
   du niveau. Puis appliquer les créations et les suppressions.
4. Transmettre les événements du step (son, coup, pickup, fin de niveau) aux listeners, dans l'ordre d'envoi.
5. Déplacer chaque caméra.

Le dessin tourne à la fréquence de votre écran. Chaque position est dessinée entre sa valeur au début et à la fin du
dernier step. Le dessin ne change rien.

## Qui possède quoi

| Quoi | Règle |
|---|---|
| État d'une partie | Une `Simulation` et son monde. Aucun champ statique qui change |
| Hasard | Un générateur aléatoire avec seed par monde |
| Entrées | Uniquement des actions, jamais des touches |
| Caméras | Une par vue ; le niveau fixe ses limites, le héros est sa cible |
| Événements | Envoyés par les systèmes, lus par le son, le panneau et le niveau |

## Fichiers de données

Chaque fichier de données est du JSON strict, avec `format` et `version` en premier. Les mondes, niveaux, thèmes, types
d'acteurs, difficultés et histoires sont des fichiers. Les convertisseurs écrivent les mêmes octets pour la même entrée,
de sorte qu'une vérification peut vous dire ce qui diffère.

## Décisions

| Numéro | Décision |
|---|---|
| 1 | Unités et échelle |
| 2 | Les packages, pour que de nombreux travaux puissent avancer sans partager un fichier |
| 3 | Les trois vues et leurs bordures |
| 4 | Le step à 50 par seconde et l'interpolation |
| 5 | Les types d'acteurs répartis entre les lots de travail |
| 6 | Formats des données |
| 7 | Options et sauvegardes dans le dossier de données utilisateur |
| 8 | Fichiers convertis |
| 9 | Le build de développement, avec une galerie et une vue de debug |

## Tests

| Vérification | Ce qu'elle montre |
|---|---|
| Tests headless | Les règles du jeu, sans fenêtre |
| Playtests | Des entrées enregistrées jouent un niveau jusqu'à sa sortie et vérifient ce qui se passe en chemin |
| Tests de l'histoire entière | L'histoire est parcourue dans les quatre difficultés, et jouée avec des parcours enregistrés en Normale et en Difficile |
| Test d'écran | La première scène, sur un affichage isolé |
| Vérifications des données | Noms, tailles, provenance et schémas des assets |
| Vérification Android | Installation, lancement et appui sur un émulateur |

Lancez `mvn clean verify`, et `python3 -I scripts/check-assets.py` pour les assets.
