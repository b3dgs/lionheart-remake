---
title: Efectos de sonido como instrumentos
description: Los efectos son instrumentos de la música del nivel, tocados en una sola voz, con prioridades.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Efectos de sonido como instrumentos

## Lo que se oye

La música nunca se detiene cuando se salta, se golpea o se recibe un golpe. Los efectos suenan como parte del mismo
mundo.

<img src="/shots/original-1-3.png" alt="Un nivel cuyo módulo de música contiene también sus efectos de sonido">

## Cómo lo hacía la máquina

No hay un archivo de sonido aparte. Un efecto es una **nota tocada con un instrumento de la música del nivel**. Una
tabla da, para cada efecto, el instrumento, la nota, un tiempo de bloqueo y una prioridad. El efecto se toca en la
cuarta voz del chip.

| Regla | Qué ocurre |
|---|---|
| Prioridad | Un efecto nuevo sustituye al actual si su prioridad es igual o superior, o si ha pasado el tiempo de bloqueo |
| La música | Durante un rato no empieza sus notas en esa voz: el tiempo de bloqueo dividido por 6, en filas |
| Regreso | La música recupera la voz en su siguiente nota con un instrumento |

Los primeros 14 efectos son comunes a todos los mundos, pero su instrumento tiene otro número en la música de cada
mundo.

| Prioridad | Efectos |
|---|---|
| 5 | El héroe recibe un golpe, el héroe muere, catapulta |
| 4 | Explosión pequeña |
| 3 | Contador de cristales |
| 2 | Pociones |
| 1 | Golpes y saltos de los enemigos, algunos efectos de mundo |
| 0 | El resto |

## Las cifras

| Dato | Valor |
|---|---|
| Filas de la tabla de efectos | 74 |
| Frecuencia del reloj de la música | 49,53 ticks por segundo, no 50 |
| Duración de los samples | De 40 ms a 1,57 s |
| Voces usadas por los efectos | 1 |

Un efecto no tiene sample: es un instrumento sintético, una onda corta y redondeada. Produce tonos cercanos a 3100, 259
o 518 Hz.

::: tip En el remake
La música es la de los módulos originales, reproducida por su propio programa de reproducción. Los efectos conservan las
prioridades originales.
:::
