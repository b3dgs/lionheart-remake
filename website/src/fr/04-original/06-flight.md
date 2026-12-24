---
title: Double vitesse pendant le vol
description: Dans le monde 6, deux steps du jeu pour chaque image, 25 images par seconde.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Double vitesse pendant le vol

## Ce que vous voyez

Sur le dragon, le jeu reste nerveux. L'image, en revanche, change moins souvent que dans les autres mondes.

<img src="/shots/remake-6-1-side-by-side.png" alt="Le vol sur le dragon : l'original à gauche, le remake à droite">

## Comment la machine le faisait

Dans le monde 6, un passage de la boucle principale dessine une image et attend deux rafraîchissements de l'écran.
Pendant ce passage, le héros et les objets sont exécutés **deux fois**.

| | Autres mondes | Monde 6 |
|---|---|---|
| Rafraîchissements de l'écran par image | 1 | 2 |
| Steps du héros et des objets par image | 1 | 2 |
| Steps par seconde | 50 | 50 |
| Images par seconde | 50 | 25 |
| Mouvements de caméra par seconde | 50 | 25 |

Les vitesses et les timers ne changent donc pas : une mort dure 38 ou 37 frames au lieu de 75, soit la même durée
réelle. La seconde exécution du héros se fait avec le scrolling forcé désactivé, il n'est donc pas poussé deux fois.

Quand l'écran est noir, l'attente du second rafraîchissement est sautée.

<img src="/shots/original-6-1.png" alt="Le ciel au début du vol, avec des nuages">

::: tip Dans le remake
Le vol est dessiné à la fréquence de votre écran. L'option « Jeu original » rétablit l'ancienne fréquence de 25 images
par seconde.
:::
