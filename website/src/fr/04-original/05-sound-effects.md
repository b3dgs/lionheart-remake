---
title: Les effets sonores comme instruments
description: Les effets sont des instruments de la musique du niveau, joués sur une voix, avec des priorités.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Les effets sonores comme instruments

## Ce que vous entendez

La musique ne s'arrête jamais quand vous sautez, frappez ou êtes touché. Les effets sonnent comme s'ils faisaient partie
du même monde.

<img src="/shots/original-1-3.png" alt="Un niveau dont le module musical contient aussi ses effets sonores">

## Comment la machine le faisait

Il n'y a pas de fichier de sons séparé. Un effet est une **note jouée avec un instrument de la musique du niveau**. Une
table donne, pour chaque effet, l'instrument, la note, une durée de verrouillage et une priorité. L'effet est joué sur
la quatrième voix de la puce.

| Règle | Ce qui se passe |
|---|---|
| Priorité | Un nouvel effet remplace celui en cours si sa priorité est égale ou supérieure, ou si la durée de verrouillage est écoulée |
| La musique | Elle ne lance pas ses notes sur cette voix pendant un moment : la durée de verrouillage divisée par 6, en lignes |
| Le retour | La musique reprend la voix à sa prochaine note avec un instrument |

Les 14 premiers effets sont communs à tous les mondes, mais leur instrument porte un autre numéro dans la musique de
chaque monde.

| Priorité | Effets |
|---|---|
| 5 | Le héros est touché, le héros meurt, catapulte |
| 4 | Petite explosion |
| 3 | Compteur de cristaux |
| 2 | Potions |
| 1 | Coups et sauts des ennemis, certains effets des mondes |
| 0 | Le reste |

## Les chiffres

| Donnée | Valeur |
|---|---|
| Lignes de la table des effets | 74 |
| Fréquence de l'horloge de la musique | 49,53 ticks par seconde, et non 50 |
| Durée des samples | 40 ms à 1,57 s |
| Voix utilisées par les effets | 1 |

Un effet n'a pas de sample : c'est un instrument synthétique, une courte onde arrondie. Il donne des sons proches de
3 100, 259 ou 518 Hz.

::: tip Dans le remake
La musique est celle des modules originaux, jouée par leur propre programme de lecture. Les effets gardent les priorités
originales.
:::
