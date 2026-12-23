---
title: Cómo funciona el original
description: Los trucos que hicieron posible Lionheart en un Amiga 500.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# Cómo funciona el original

Lionheart funcionaba en un Amiga 500. Estas páginas cuentan cómo conseguía algunos de sus efectos, con palabras
sencillas. Se escribieron a partir de las descripciones del original que hay en el repositorio, que dan las cifras.

| Página | El truco |
|---|---|
| [De qué está hecho un nivel](./01-stage.md) | Los archivos que hay detrás de un nivel |
| [Colores por línea](./02-colours.md) | Más colores de los que caben en la paleta |
| [El pantano 2.5D](./03-marsh.md) | Profundidad sin una imagen por línea |
| [Olas y cielo](./04-waves-and-sky.md) | Un frame de cada dos |
| [Efectos de sonido](./05-sound-effects.md) | Efectos tocados como notas de la música |
| [El vuelo](./06-flight.md) | Dos steps por imagen |

## Palabras usadas

| Palabra | Significado |
|---|---|
| Frame | Una vuelta del bucle principal, 1/50 de segundo (1/25 en el vuelo) |
| Step | Una ejecución del héroe y de los objetos. Siempre 1/50 de segundo |
| Playfield | Una capa de gráficos que los chips del Amiga dibujan por sí solos |
| Copper | Un pequeño coprocesador del Amiga que cambia ajustes mientras se dibuja la pantalla |
| Bitplane | Un bit del número de color de un píxel. 3 bitplanes dan 8 colores |

::: tip Las imágenes
Las imágenes del original en estas páginas se reconstruyen a partir de los datos decodificados, al comienzo de un nivel,
sin sprites.
:::
