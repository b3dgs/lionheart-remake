---
title: Doble velocidad en el vuelo
description: En el mundo 6, dos steps del juego por cada imagen, 25 imágenes por segundo.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Doble velocidad en el vuelo

## Lo que se ve

Sobre el dragón, el juego sigue pareciendo rápido. La imagen, sin embargo, cambia con menos frecuencia que en los demás
mundos.

<img src="/shots/remake-6-1-side-by-side.png" alt="El vuelo en el dragón: el original a la izquierda, el remake a la derecha">

## Cómo lo hacía la máquina

En el mundo 6, una vuelta del bucle principal dibuja una imagen y espera dos refrescos de pantalla. En esa vuelta, el
héroe y los objetos se ejecutan **dos veces**.

| | Otros mundos | Mundo 6 |
|---|---|---|
| Refrescos de pantalla por imagen | 1 | 2 |
| Steps del héroe y los objetos por imagen | 1 | 2 |
| Steps por segundo | 50 | 50 |
| Imágenes por segundo | 50 | 25 |
| Movimientos de cámara por segundo | 50 | 25 |

Así, las velocidades y los timers no cambian: una muerte dura 38 o 37 frames en lugar de 75, es decir, el mismo tiempo
real. La segunda ejecución del héroe se hace con el scroll forzado desactivado, para que no se le empuje dos veces.

Cuando la pantalla está en negro, se omite la espera del segundo refresco.

<img src="/shots/original-6-1.png" alt="El cielo al comienzo del vuelo, con nubes">

::: tip En el remake
El vuelo se dibuja a la frecuencia de su pantalla. La opción «Juego original» recupera la frecuencia antigua de 25
imágenes por segundo.
:::
