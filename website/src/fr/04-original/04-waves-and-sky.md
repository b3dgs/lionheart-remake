---
title: Vagues et ciel, une frame sur deux
description: Ce qui alterne à chaque frame, et pourquoi cela ressemble à plus de couleurs et à une eau transparente.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Vagues et ciel, une frame sur deux

## Ce que vous voyez

Une eau transparente, avec des vagues. Dans certains niveaux, un ciel avec des nuances que la
palette ne devrait pas avoir.

<img src="/shots/remake-1-1-side-by-side.png" alt="L'eau au bas du premier niveau : l'original à gauche, le remake à droite">

## Comment la machine le faisait

L'écran affiche 50 frames par seconde. Deux choses se relaient, chacune est donc vue 25 fois par seconde, et votre œil
les mélange.

| Élément | Une frame | La frame suivante |
|---|---|---|
| Ciel | Première couleur de chaque ligne | Seconde couleur de chaque ligne |
| Vagues | Sprites de vagues dessinés ; le second playfield est désactivé à partir du haut des vagues | Pas de sprites de vagues ; le second playfield revient |

La moyenne de deux couleurs est une couleur que la machine ne peut pas produire elle-même. La moyenne de « vague » et
« pas de vague » paraît transparente.

Le ciel alterne dans les niveaux 1_1, 3_1, 4_1, 5_1 et 8_1. Une touche du jeu, I, active ou désactive l'alternance dans
n'importe quel niveau. La pause n'est acceptée que sur les frames avec des vagues, une image en pause les montre donc
toujours.

<img src="/shots/original-4-1.png" alt="Quatrième monde, l'un des niveaux dont le ciel alterne entre deux listes de couleurs">

## Sous la surface

À la surface, le copper quitte les listes de couleurs. La couleur 0 devient la couleur de l'eau, et les autres couleurs
sont modifiées d'une quantité par canal : dans l'eau ordinaire, le rouge baisse de 5, le bleu de 1. Dans le monde 4, le
rouge monte de 10, le vert et le bleu baissent de 6, et le second playfield disparaît.

Les lignes sous l'eau ondulent aussi : chaque groupe de 8 lignes est décalé vers la droite de 0 à 6 pixels, et les
valeurs remontent. Le héros est décalé en un seul bloc. Le monde 4 n'a pas d'ondulation.

## Les chiffres

| Donnée | Valeur |
|---|---|
| Hauteur de l'image des vagues | 16 lignes |
| Images de vagues | 7, changées toutes les 4 frames (8 dans le monde 4) |
| Montée et descente de l'eau | 2 à 32 pixels, selon le monde |
| Période de la montée et de la descente | 256 frames |

::: tip Dans le remake
Par défaut, le jeu affiche la moyenne de tout ce qui alterne : les couleurs du ciel, la lumière faite de celles-ci, les
vagues de l'eau et de la lave, et le second playfield sous elles. Il n'y a donc aucun scintillement quelle que soit la
fréquence de l'écran. L'option « Jeu original » rétablit l'alternance sur un écran à 50 Hz ou un multiple ; à une autre
fréquence, la moyenne reste. La touche I active ou arrête toujours l'alternance du ciel.
:::
