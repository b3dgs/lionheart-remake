---
title: Velocidade dupla no voo
description: No mundo 6, dois steps do jogo por cada imagem, 25 imagens por segundo.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Velocidade dupla no voo

## O que vê

No dragão, o jogo continua a parecer rápido. A imagem, no entanto, muda com menos frequência do que nos outros mundos.

<img src="/shots/remake-6-1-side-by-side.png" alt="O voo no dragão: o original à esquerda, o remake à direita">

## Como a máquina o fazia

No mundo 6, uma passagem do ciclo principal desenha uma imagem e espera por duas atualizações do ecrã. Nessa passagem, o
herói e os objetos são executados **duas vezes**.

| | Outros mundos | Mundo 6 |
|---|---|---|
| Atualizações do ecrã por imagem | 1 | 2 |
| Steps do herói e dos objetos por imagem | 1 | 2 |
| Steps por segundo | 50 | 50 |
| Imagens por segundo | 50 | 25 |
| Movimentos da câmara por segundo | 50 | 25 |

Assim, as velocidades e os timers não mudam: uma morte dura 38 frames ou 37 em vez de 75, ou seja, o mesmo tempo real.
A segunda execução do herói acontece com o scroll forçado desligado, para que ele não seja empurrado duas vezes.

Quando o ecrã está preto, a espera pela segunda atualização é ignorada.

<img src="/shots/original-6-1.png" alt="O céu no início do voo, com nuvens">

::: tip No remake
O voo é desenhado à frequência do seu ecrã. A opção "Jogo original" repõe a frequência antiga de 25 imagens por segundo.
:::
