---
layout: home
title: Le jeu
description: Lionheart, le jeu Amiga de 1993, et son remake.
hero:
  name: Lionheart Remake
  text: Le jeu Amiga de 1993, refait
  tagline: Un remake sur LionEngine 11, pour Windows, Linux et Android, avec une image aussi proche que possible de l'original.
  image:
    src: /shots/original-1-1.png
    alt: Le début du premier niveau, reconstruit à partir des données de l'original
  actions:
    - theme: brand
      text: Jouer dans le navigateur
      link: /fr/05-play/
    - theme: alt
      text: Téléchargements
      link: /fr/01-download/
    - theme: alt
      text: Comment fonctionne l'original
      link: /fr/04-original/
features:
  - title: Toute l'histoire
    details: 14 niveaux dans 8 mondes, cinq combats de boss, le niveau secret, les deux fins, l'intro et l'extro.
  - title: Trois vues
    details: Une vue de base en 320 x 240 ou large jusqu'à 426 x 240, et l'originale en 280 x 208 avec l'option « Jeu original ».
  - title: Ouvert aux changements
    details: Textes, images, sons, niveaux, thèmes et mondes sont de simples fichiers dans des dossiers, lus et vérifiés par l'éditeur du jeu.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## Ce qu'est Lionheart

Lionheart a été créé par Thalion Software et publié en 1993 sur Amiga. Voici ses auteurs, tels que le jeu les nomme à la
fin :

| Auteur | Rôle |
|---|---|
| Erwin Kloibhofer | Programmation générale |
| Michael Bittner | Programmation additionnelle, intro, extro, scroller 3D, idées |
| Henk Nieborg | Graphismes, animations, idées |
| Erik Simon | Concept, game design, quelques couleurs |
| Matthias Steinwachs | Composition, musique, effets sonores |
| Matthias Moerstedt | Patch de la routine sonore |
| Jurie Horneman | Écriture de l'histoire, idées |
| Dieter Rottermund | Illustration de couverture |

Tests et aide : Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha et
Reinhardt Franz.

## Ce qu'est le remake

Le remake est écrit par Byron 3D Games Studio sur [LionEngine](https://github.com/b3dgs/lionengine) 11, en Java 21,
sous la GNU General Public License 3. Il permet de jouer toute l'histoire, et le gameplay suit l'original. Le code se
trouve dans le [dépôt](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="Le menu du launcher du remake : mode de jeu, scénario, difficulté, démarrage, options">

| Difficulté | Ce que c'est |
|---|---|
| Débutant | Nouveau. Un cœur et un essai de plus qu'en Normale, des coups deux fois plus forts |
| Normale, Difficile, Lionhard | Comme l'original, avec leurs propres niveaux |

| Vue | Taille | Remarque |
|---|---|---|
| Originale | 280 x 208, sur un écran de 320 x 240 dans une fenêtre | Avec l'option « Jeu original » : le jeu comme sur Amiga |
| 4:3 | 320 x 240 | |
| Large | 240 de haut, jusqu'à 426 de large | Aussi large que votre écran, avec des bordures noires au-delà |

L'option « Jeu original » fait du remake le jeu original en tout : sa vue, ses règles et ses temps, le scintillement du
ciel et des vagues sur un écran à 50 Hz, le vol en 25 images par seconde, aucun effet dynamique dans les cinématiques et aucune ambiance dans les mondes. Sans
elle, vous choisissez 4:3 ou Large.

Vous pouvez jouer en six langues : anglais, français, allemand, espagnol, portugais et italien.

<img src="/shots/remake-1-1-side-by-side.png" alt="Le début du premier niveau : l'original à gauche, le remake à droite">

## Ce qui diffère, volontairement

| Changement | Dans le remake |
|---|---|
| Bugs de l'original | 13 sont corrigés, 4 sont conservés (les tiles cassées le restent après une mort, un coup reçu en garde déclenche une riposte, une plateforme flottante s'enfonce sans limite, le premier boss termine son attaque après avoir été tué) |
| Redémarrage | Au checkpoint le plus avancé, et non au dernier touché |
| Image du héros | Affichée aussitôt, sans le retard de deux steps |
| Scintillement | Aucun par défaut : tout ce qui alterne, les couleurs du ciel et les vagues de l'eau et de la lave, est affiché en moyenne. L'option « Jeu original » rétablit l'original sur un écran à 50 Hz |
| Explosions et débris | Les effets d'un Amiga rapide partout, et un arc de feu avec deux fois plus d'éléments |
| Extras | Un menu de launcher, l'option « Jeu original », une difficulté Débutant, un saut assisté, les modes Speedrun, Combat, Versus, Coopération et Réseau, des effets dynamiques dans les cinématiques et une ambiance des mondes |

::: tip Ce qui n'est pas encore fait
Certains textes de l'intro et des crédits sont uniquement en anglais.
:::
