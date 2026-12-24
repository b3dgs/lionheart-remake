---
title: Ondas e céu, uma frame em cada duas
description: O que alterna a cada frame, e porque parece haver mais cores e água transparente.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Ondas e céu, uma frame em cada duas

## O que vê

Água transparente, com ondas. Em algumas fases, um céu com tons que a paleta não deveria ter.

<img src="/shots/remake-1-1-side-by-side.png" alt="Água no fundo da primeira fase: o original à esquerda, o remake à direita">

## Como a máquina o fazia

O ecrã mostra 50 frames por segundo. Duas coisas revezam-se, por isso cada uma é vista 25 vezes por segundo, e os seus
olhos misturam-nas.

| Elemento | Uma frame | A frame seguinte |
|---|---|---|
| Céu | Primeira cor de cada linha | Segunda cor de cada linha |
| Ondas | Sprites de ondas desenhados; o segundo playfield está desligado do topo das ondas para baixo | Sem sprites de ondas; o segundo playfield está de volta |

A média de duas cores é uma cor que a máquina não consegue produzir por si só. A média de "onda" e "sem onda" parece
transparente.

O céu alterna nas fases 1_1, 3_1, 4_1, 5_1 e 8_1. Uma tecla do jogo, I, liga ou desliga a alternância em qualquer fase.
A pausa só é aceite nas frames com ondas, por isso uma imagem em pausa mostra-as sempre.

<img src="/shots/original-4-1.png" alt="Quarto mundo, uma das fases cujo céu alterna duas listas de cores">

## Debaixo da superfície

Na superfície, o copper abandona as listas de cores. A cor 0 torna-se a cor da água, e as outras cores são alteradas
numa quantidade por canal: em água normal, o vermelho desce 5, o azul 1. No mundo 4, o vermelho sobe 10, o verde e o
azul descem 6, e o segundo playfield desaparece.

As linhas debaixo de água também ondulam: cada grupo de 8 linhas é deslocado para a direita entre 0 e 6 píxeis, e os
valores viajam para cima. O herói é deslocado como um só bloco. O mundo 4 não tem ondulação.

## Os números

| Dado | Valor |
|---|---|
| Altura da imagem das ondas | 16 linhas |
| Imagens de ondas | 7, mudadas a cada 4 frames (8 no mundo 4) |
| Subida e descida da água | 2 a 32 píxeis, conforme o mundo |
| Período da subida e descida | 256 frames |

::: tip No remake
Por predefinição, mostra-se a média de tudo o que alterna: as cores do céu, a luz feita delas, as ondas da água e da
lava, e o segundo playfield por baixo delas. Por isso não há cintilação em nenhuma frequência de ecrã. A opção "Jogo
original" repõe a alternância num ecrã de 50 Hz ou de um múltiplo; noutra frequência fica a média. A tecla I continua a
ligar ou parar a alternância do céu.
:::
