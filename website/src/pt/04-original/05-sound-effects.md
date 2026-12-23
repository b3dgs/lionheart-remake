---
title: Efeitos sonoros como instrumentos
description: Os efeitos são instrumentos da música da fase, tocados numa voz, com prioridades.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Efeitos sonoros como instrumentos

## O que ouve

A música nunca para quando salta, golpeia ou é atingido. Os efeitos soam como parte do mesmo mundo.

<img src="/shots/original-1-3.png" alt="Uma fase cujo módulo de música também contém os seus efeitos sonoros">

## Como a máquina o fazia

Não há um ficheiro de som separado. Um efeito é uma **nota tocada com um instrumento da música da fase**. Uma tabela dá,
para cada efeito, o instrumento, a nota, um tempo de bloqueio e uma prioridade. O efeito é tocado na quarta voz do chip.

| Regra | O que acontece |
|---|---|
| Prioridade | Um novo efeito substitui o atual se a sua prioridade for igual ou superior, ou se o tempo de bloqueio tiver terminado |
| A música | Não começa as suas notas nessa voz durante algum tempo: o tempo de bloqueio dividido por 6, em linhas |
| Regresso | A música retoma a voz na sua próxima nota com um instrumento |

Os primeiros 14 efeitos são partilhados por todos os mundos, mas o seu instrumento tem um número diferente na música de
cada mundo.

| Prioridade | Efeitos |
|---|---|
| 5 | O herói é atingido, o herói morre, catapulta |
| 4 | Pequena explosão |
| 3 | Contador de cristais |
| 2 | Poções |
| 1 | Golpes e saltos dos inimigos, alguns efeitos dos mundos |
| 0 | Os restantes |

## Os números

| Dado | Valor |
|---|---|
| Linhas da tabela de efeitos | 74 |
| Frequência do relógio da música | 49,53 ticks por segundo, não 50 |
| Duração dos samples | 40 ms a 1,57 s |
| Vozes usadas pelos efeitos | 1 |

Um efeito não tem sample: é um instrumento sintético, uma onda curta e arredondada. Dá tons perto de 3100, 259 ou 518
Hz.

::: tip No remake
A música é a dos módulos originais, tocada pelo seu próprio programa de reprodução. Os efeitos mantêm as prioridades
originais.
:::
