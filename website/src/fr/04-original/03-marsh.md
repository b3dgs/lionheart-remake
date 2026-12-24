---
title: Le marais en 2,5D sans une image par ligne
description: Un sol en perspective fait d'une seule image, chaque ligne déplacée à sa propre vitesse.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# Le marais en 2,5D sans une image par ligne

## Ce que vous voyez

Sous les montagnes, un marais ou un lac de lave s'étend au loin. Quand vous marchez, la partie proche se déplace vite et
la partie lointaine bouge à peine. On dirait un sol vu en perspective.

<img src="/shots/original-4-1.png" alt="Quatrième monde : un sol de lave vu en perspective sous des montagnes rouges">

## Comment la machine le faisait

Il y a une image plate du marais ou de la lave, large de 640 pixels et haute de 96 lignes. Aucune image n'est faite pour
chaque ligne de profondeur. L'effet vient du scrolling : **chaque ligne de cette image défile d'une valeur qui lui est
propre**.

1. Une distance est calculée à partir de la position de la caméra, et elle revient à zéro après 128.
2. Chaque ligne a un facteur. Il va de 161 pour la ligne la plus lointaine à 541 pour la plus proche, par pas de 4.
3. La distance est multipliée par le facteur de la ligne.
4. Le copper règle le scroll de cette ligne avant qu'elle ne soit dessinée.

Le résultat : une ligne se déplace de son facteur divisé par 512, pour chaque pixel que parcourt la caméra.

| Ligne | Facteur | Pixels parcourus par pixel de la carte |
|---|---|---|
| La plus lointaine (haut) | 161 | 0,31 |
| La plus proche (bas) | 541 | 1,06 |

L'image se répète tous les « facteur divisé par 2 » pixels sur chaque ligne : c'est pourquoi la distance peut revenir à
zéro sans saut visible.

## Pourquoi cela fonctionne

Votre œil interprète des vitesses différentes comme des profondeurs différentes. La ligne la plus lointaine se déplace
environ trois fois moins vite que la plus proche. Le coût est une valeur de scroll par ligne, sans mémoire
supplémentaire pour l'image.

::: tip Dans le remake
Les vues de 240 lignes ont besoin de plus de marais que l'original n'en dessinait. Le sol en perspective continue avec
la même progression. Avec l'option « Jeu original », la vue garde les 208 lignes de l'original.
:::
