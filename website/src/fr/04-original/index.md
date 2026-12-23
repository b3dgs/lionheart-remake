---
title: Comment fonctionne l'original
description: Les astuces qui ont rendu Lionheart possible sur un Amiga 500.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# Comment fonctionne l'original

Lionheart tournait sur un Amiga 500. Ces pages expliquent, avec des mots simples, comment il réalisait certains de ses
effets. Elles ont été écrites à partir des descriptions de l'original présentes dans le dépôt, qui donnent les chiffres.

| Page | L'astuce |
|---|---|
| [De quoi est fait un niveau](./01-stage.md) | Les fichiers derrière un niveau |
| [Des couleurs par ligne](./02-colours.md) | Plus de couleurs que n'en contient la palette |
| [Le marais en 2,5D](./03-marsh.md) | De la profondeur sans une image par ligne |
| [Vagues et ciel](./04-waves-and-sky.md) | Une frame sur deux |
| [Effets sonores](./05-sound-effects.md) | Des effets joués comme des notes de la musique |
| [Le vol](./06-flight.md) | Deux steps par image |

## Vocabulaire

| Mot | Sens |
|---|---|
| Frame | Un passage de la boucle principale, 1/50 de seconde (1/25 pendant le vol) |
| Step | Une exécution du héros et des objets. Toujours 1/50 de seconde |
| Playfield | Une couche graphique que les puces de l'Amiga dessinent de façon autonome |
| Copper | Un petit coprocesseur de l'Amiga qui change des réglages pendant que l'écran est dessiné |
| Bitplane | Un bit du numéro de couleur d'un pixel. 3 bitplanes donnent 8 couleurs |

::: tip Les images
Les images de l'original sur ces pages sont reconstruites à partir des données décodées, au début d'un niveau, sans
sprites.
:::
