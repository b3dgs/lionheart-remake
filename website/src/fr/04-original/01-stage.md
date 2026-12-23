---
title: De quoi est fait un niveau
description: Les fichiers d'un niveau de l'original et ce que chacun contient.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# De quoi est fait un niveau

## Ce que vous voyez

Une grotte, un marais ou un château, avec du scrolling, des ennemis, un arrière-plan et de la musique.

<img src="/shots/original-2-1.png" alt="Le début d'un niveau de grotte : une rangée de rochers au-dessus d'une grotte sombre avec des toiles d'araignée">

## Comment la machine le faisait

Un script liste les niveaux, avec des flags pour chacun : un second arrière-plan, de l'eau, un ciel alterné, la
lune, une chevauchée, une image de chargement. Chaque niveau charge ensuite ses fichiers.

| Type de fichier | Contient |
|---|---|
| `.MAC` | En-tête : taille de la carte, 32 couleurs, nombre de bitplanes, quels objets sont utilisés |
| `.MAP`, `.HMA` | Les tiles et le sol, case par case. `.HMA` est la carte des difficultés les plus élevées |
| `.MOB` | Les images des tiles |
| `.NMY`, `.GEG`, `.HGE` | Les types d'ennemis et leurs animations, et l'endroit où chacun est placé |
| `.OBJ` | Les images des objets. Celles qui ne servent pas sont écartées après le chargement |
| `.PLF` | Les couches d'arrière-plan |
| `.SKY`, `.BCK`, `.FOR` | Les [listes de couleurs](./02-colours.md) |
| `.MUS` | La musique, qui contient aussi les [effets sonores](./05-sound-effects.md) |
| `.PIC` | L'image affichée pendant le chargement |

## Les chiffres

| Donnée | Valeur |
|---|---|
| Taille d'une tile | 16 x 16 pixels |
| Octets par case d'une carte | 3 (tile et flags sur deux, sol sur un) |
| Plus grandes largeurs de carte | 898 tiles (niveau 4_1), 760 (6_1) |
| Bitplanes des tiles | 3, 4 ou 6, selon le monde |
| Formes du sol | Plat, ou pentes de 30, 45 et 60 degrés, avec des murs et un plafond |

Le monde 2 utilise 6 bitplanes : ses 32 couleurs suivantes sont les 32 premières, à la moitié de leur luminosité.
