---
title: Olas y cielo, un frame de cada dos
description: Qué se alterna en cada frame, y por qué parece haber más colores y agua transparente.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Olas y cielo, un frame de cada dos

## Lo que se ve

Agua transparente, con olas. En algunos niveles, un cielo con matices que la paleta no debería tener.

<img src="/shots/remake-1-1-side-by-side.png" alt="Agua en la parte inferior del primer nivel: el original a la izquierda, el remake a la derecha">

## Cómo lo hacía la máquina

La pantalla muestra 50 frames por segundo. Dos cosas se turnan, de modo que cada una se ve 25 veces por segundo, y el
ojo las mezcla.

| Elemento | Un frame | El frame siguiente |
|---|---|---|
| Cielo | Primer color de cada línea | Segundo color de cada línea |
| Olas | Se dibujan los sprites de las olas; el segundo playfield está desactivado desde la parte alta de las olas hacia abajo | Sin sprites de olas; el segundo playfield vuelve |

La media de dos colores es un color que la máquina no puede producir por sí sola. La media de «ola» y «sin ola» parece
transparente.

El cielo se alterna en los niveles 1_1, 3_1, 4_1, 5_1 y 8_1. Una tecla del juego, I, activa o desactiva la alternancia
en cualquier nivel. La pausa solo se acepta en los frames con olas, así que una imagen en pausa siempre las muestra.

<img src="/shots/original-4-1.png" alt="Cuarto mundo, uno de los niveles cuyo cielo alterna dos listas de colores">

## Bajo la superficie

En la superficie, el copper abandona las listas de colores. El color 0 pasa a ser el color del agua, y los demás colores
se modifican en una cantidad por canal: en el agua normal, el rojo baja en 5 y el azul en 1. En el mundo 4 el rojo sube
en 10, el verde y el azul bajan en 6, y el segundo playfield desaparece.

Las líneas bajo el agua también ondulan: cada grupo de 8 líneas se desplaza a la derecha de 0 a 6 píxeles, y los valores
viajan hacia arriba. El héroe se desplaza en un solo bloque. El mundo 4 no tiene ondulación.

## Las cifras

| Dato | Valor |
|---|---|
| Altura de la imagen de las olas | 16 líneas |
| Imágenes de olas | 7, cambiadas cada 4 frames (8 en el mundo 4) |
| Subida y bajada del agua | De 2 a 32 píxeles, según el mundo |
| Periodo de la subida y bajada | 256 frames |

::: tip En el remake
Por defecto, se muestra la media de todo lo que alterna: los colores del cielo, la luz hecha de ellos, las olas del agua
y de la lava, y el segundo playfield bajo ellas. Así que no hay parpadeo con ninguna frecuencia de pantalla. La opción
«Juego original» recupera la alternancia en una pantalla de 50 Hz o un múltiplo; con otra frecuencia se mantiene la
media. La tecla I sigue activando o deteniendo la alternancia del cielo.
:::
