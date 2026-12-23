---
title: Des couleurs par ligne
description: Le ciel, le dégradé du premier plan et la lune, un changement de couleur par ligne.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Des couleurs par ligne

## Ce que vous voyez

Un ciel qui va du violet au rose. Des murs de pierre qui changent de ton quand vous montez. Bien plus de couleurs que
8 ou 16 ne devraient en donner.

<img src="/shots/original-3-2.png" alt="Un château avec une porte en forme de crâne sous un ciel qui passe du jaune au rose">

## Comment la machine le faisait

Le copper attend chaque ligne de l'écran, puis écrit de nouvelles couleurs dans les registres de couleur. Trois listes
l'alimentent :

| Liste | Change | Indexée par |
|---|---|---|
| `.SKY` | Le registre de couleur 0, derrière tout | La ligne de l'arrière-plan, ou la ligne de l'écran plus une part de la position |
| `.FOR` | Les couleurs 1 à 6 (tiles et objets) | La ligne de la carte |
| `.BCK` | Les couleurs 9 à 15 (second playfield) | La ligne de l'arrière-plan |

L'astuce est qu'**une entrée ne change qu'une seule couleur**. Une liste parcourt les couleurs, une par ligne. Un
registre garde sa valeur jusqu'à ce qu'une autre entrée la change, si bien que deux lignes voisines ne peuvent différer
que d'une couleur. Cela donne un dégradé fluide pour très peu de travail.

Comme `.FOR` est indexée par la ligne de la carte, le dégradé appartient au lieu : il suit la caméra tout seul. Les
tiles, les ennemis et les objets partagent ces couleurs, donc un ennemi qui saute change de couleur. Le héros est fait
de sprites hardware avec d'autres couleurs, le dégradé ne le touche donc jamais.

## La lune tire ses couleurs du ciel

La lune est faite de deux sprites. À chaque ligne, ses trois couleurs sont lues un peu plus bas dans la liste du ciel.
Elle ressemble donc au ciel avec son dégradé décalé vers le bas : elle se fond dans le ciel qui l'entoure.

<img src="/shots/original-1-1.png" alt="Le premier niveau : des nuages et des montagnes sous un ciel qui passe du violet au rose">

## Les chiffres

| Donnée | Valeur |
|---|---|
| Lignes de l'affichage | 208 (192 dans le monde 2) |
| Couleur d'un registre | 12 bits, 4 par canal |
| Entrées de `.BCK` | 352 (528 dans la chevauchée) |
| Entrées exécutées avant la première ligne | 32 de `.FOR` et 32 de `.BCK` |
| Niveaux sans aucune liste | Monde 2 : ses tiles ont une palette fixe |

::: tip Dans le remake
Les mêmes listes sont converties en une palette par ligne, dans les fichiers de thème de chaque niveau. Pour les vues
plus hautes, la dernière couleur est répétée.
:::
