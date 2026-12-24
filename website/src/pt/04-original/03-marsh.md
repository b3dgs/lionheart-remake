---
title: O pântano em 2.5D sem uma imagem por linha
description: Um chão em perspetiva feito de uma só imagem, com cada linha movida à sua própria velocidade.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# O pântano em 2.5D sem uma imagem por linha

## O que vê

Sob as montanhas, um pântano ou um lago de lava estende-se até ao horizonte. Quando caminha, a parte próxima move-se
depressa e a parte distante quase não se move. Parece um chão visto em perspetiva.

<img src="/shots/original-4-1.png" alt="Quarto mundo: um chão de lava visto em perspetiva sob montanhas vermelhas">

## Como a máquina o fazia

Há uma imagem plana do pântano ou da lava, com 640 píxeis de largura e 96 linhas de altura. Não é feita nenhuma imagem
para cada linha de profundidade. O efeito resulta de fazer scroll de **cada linha dessa imagem com o seu próprio
valor**.

1. Obtém-se uma distância a partir da posição da câmara, que volta a zero depois de 128.
2. Cada linha tem um fator. Vai de 161 na linha mais distante a 541 na mais próxima, em passos de 4.
3. A distância é multiplicada pelo fator da linha.
4. O copper define o scroll dessa linha antes de ela ser desenhada.

O resultado: por cada píxel que a câmara se move, uma linha move-se o seu fator dividido por 512.

| Linha | Fator | Píxeis movidos por píxel do mapa |
|---|---|---|
| Mais distante (topo) | 161 | 0,31 |
| Mais próxima (fundo) | 541 | 1,06 |

Em cada linha, a imagem repete-se a cada "fator dividido por 2" píxeis, e é por isso que a distância pode voltar a zero
sem um salto visível.

## Porque funciona

Os seus olhos interpretam velocidades diferentes como profundidades diferentes. A linha mais distante move-se a cerca de
um terço da velocidade da mais próxima. O custo é um valor de scroll por linha, e nenhuma memória extra para a imagem.

::: tip No remake
As vistas de 240 linhas precisam de mais pântano do que o original desenhava. O chão em perspetiva continua com a mesma
progressão. Com a opção "Jogo original", a vista mantém as 208 linhas do original.
:::
