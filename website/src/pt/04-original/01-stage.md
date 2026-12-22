---
title: De que é feita uma fase
description: Os ficheiros de uma fase do original e o que cada um contém.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# De que é feita uma fase

## O que vê

Uma caverna, um pântano ou um castelo que faz scroll, com inimigos, um fundo e música.

<img src="/shots/original-2-1.png" alt="O início de uma fase em caverna: uma fila de rochas sobre uma caverna escura com teias de aranha">

## Como a máquina o fazia

Um script enumera as fases, com indicadores para cada uma: um segundo fundo, água, céu alternado, lua, cavalgada, imagem
de carregamento. Cada fase carrega depois os seus ficheiros.

| Tipo de ficheiro | Contém |
|---|---|
| `.MAC` | Cabeçalho: tamanho do mapa, 32 cores, número de planos, que objetos são usados |
| `.MAP`, `.HMA` | Os tiles e o chão, célula a célula. `.HMA` é o mapa dos níveis de dificuldade mais altos |
| `.MOB` | As imagens dos tiles |
| `.NMY`, `.GEG`, `.HGE` | Os tipos de inimigos e as animações, e onde cada um é colocado |
| `.OBJ` | As imagens dos objetos. As não usadas são descartadas depois do carregamento |
| `.PLF` | As camadas de fundo |
| `.SKY`, `.BCK`, `.FOR` | As [listas de cores](./02-colours.md) |
| `.MUS` | A música, que também contém os [efeitos sonoros](./05-sound-effects.md) |
| `.PIC` | A imagem mostrada durante o carregamento |

## Os números

| Facto | Valor |
|---|---|
| Tamanho de um tile | 16 x 16 píxeis |
| Bytes por célula de um mapa | 3 (tile e indicadores em dois, chão em um) |
| Maiores larguras de mapa | 898 tiles (fase 4_1), 760 (6_1) |
| Planos dos tiles | 3, 4 ou 6, conforme o mundo |
| Formas do chão | Plano, ou declives de 30, 45 e 60 graus, com paredes e teto |

O mundo 2 usa 6 planos: as suas segundas 32 cores são as primeiras com metade do brilho.
