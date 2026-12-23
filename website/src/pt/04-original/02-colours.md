---
title: Cores por linha
description: O céu, o gradiente do primeiro plano e a lua, uma mudança de cor por linha.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Cores por linha

## O que vê

Um céu que vai do roxo ao rosa. Paredes de pedra que mudam de tom à medida que sobe. Muito mais cores do que 8 ou 16
deveriam dar.

<img src="/shots/original-3-2.png" alt="Um castelo com uma porta em forma de caveira sob um céu que se esbate de amarelo para rosa">

## Como a máquina o fazia

O copper espera por cada linha do ecrã e depois escreve novas cores nos registos de cor. Três listas alimentam-no:

| Lista | Altera | Indexada por |
|---|---|---|
| `.SKY` | O registo de cor 0, atrás de tudo | A linha do fundo, ou a linha do ecrã mais uma parte da posição |
| `.FOR` | Cores 1 a 6 (tiles e objetos) | A linha do mapa |
| `.BCK` | Cores 9 a 15 (segundo playfield) | A linha do fundo |

O truque é que **uma entrada altera apenas uma cor**. Uma lista percorre as cores, uma por linha. Um registo mantém o
seu valor até que outra entrada o altere, por isso duas linhas vizinhas podem diferir apenas numa cor. Isso dá um
gradiente suave com muito pouco trabalho.

Como `.FOR` é indexada pela linha do mapa, o gradiente pertence ao local: acompanha a câmara por si só. Os tiles, os
inimigos e os objetos partilham estas cores, por isso um inimigo que salta muda de cor. O herói é feito de sprites de
hardware com outras cores, por isso nunca é afetado pelo gradiente.

## A lua vai buscar as cores ao céu

A lua é feita de dois sprites. Em cada linha, as suas três cores são lidas um pouco mais abaixo na lista do céu. Assim,
parece o céu com o gradiente deslocado para baixo: esbate-se no céu que a rodeia.

<img src="/shots/original-1-1.png" alt="A primeira fase: nuvens e montanhas sob um céu que se esbate de roxo para rosa">

## Os números

| Dado | Valor |
|---|---|
| Linhas do ecrã | 208 (192 no mundo 2) |
| Cor de um registo | 12 bits, 4 por canal |
| Entradas de `.BCK` | 352 (528 na cavalgada) |
| Entradas executadas antes da primeira linha | 32 de `.FOR` e 32 de `.BCK` |
| Fases sem nenhuma lista | Mundo 2: os seus tiles têm uma paleta fixa |

::: tip No remake
As mesmas listas são transformadas numa paleta por linha, nos ficheiros de tema de cada fase. Nas vistas mais altas, a
última cor é repetida.
:::
