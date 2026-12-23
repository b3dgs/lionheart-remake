---
title: Como funciona o original
description: Os truques que tornaram o Lionheart possível num Amiga 500.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# Como funciona o original

O Lionheart corria num Amiga 500. Estas páginas contam como fazia alguns dos seus efeitos, em palavras simples. Foram
escritas a partir das descrições do original que estão no repositório, as quais dão os números.

| Página | O truque |
|---|---|
| [De que é feita uma fase](./01-stage.md) | Os ficheiros por trás de uma fase |
| [Cores por linha](./02-colours.md) | Mais cores do que a paleta contém |
| [O pântano em 2.5D](./03-marsh.md) | Profundidade sem uma imagem por linha |
| [Ondas e céu](./04-waves-and-sky.md) | Uma frame em cada duas |
| [Efeitos sonoros](./05-sound-effects.md) | Efeitos tocados como notas da música |
| [O voo](./06-flight.md) | Dois steps por imagem |

## Palavras usadas

| Palavra | Significado |
|---|---|
| Frame | Uma passagem do ciclo principal, 1/50 de segundo (1/25 no voo) |
| Step | Uma execução do herói e dos objetos. Sempre 1/50 de segundo |
| Playfield | Uma camada de gráficos que os chips do Amiga desenham por si mesmos |
| Copper | Um pequeno coprocessador do Amiga que muda definições enquanto o ecrã é desenhado |
| Bitplane | Um bit do número de cor de um píxel. 3 bitplanes dão 8 cores |

::: tip As imagens
As imagens do original nestas páginas são reconstruídas a partir dos dados descodificados, no início de uma fase, sem
sprites.
:::
