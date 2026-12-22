---
title: Colores por línea
description: El cielo, la gradación del primer plano y la luna, un cambio de color por línea.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Colores por línea

## Lo que se ve

Un cielo que va del violeta al rosa. Muros de piedra que cambian de tono a medida que se sube. Muchos más colores de los
que deberían dar 8 o 16.

<img src="/shots/original-3-2.png" alt="Un castillo con una puerta en forma de calavera bajo un cielo que pasa del amarillo al rosa">

## Cómo lo hacía la máquina

El copper espera cada línea de la pantalla y después escribe nuevos colores en los registros de color. Tres listas lo
alimentan:

| Lista | Cambia | Indexada por |
|---|---|---|
| `.SKY` | El registro de color 0, detrás de todo | La línea del fondo, o la línea de la pantalla más una parte de la posición |
| `.FOR` | Los colores 1 a 6 (baldosas y objetos) | La línea del mapa |
| `.BCK` | Los colores 9 a 15 (segundo playfield) | La línea del fondo |

El truco es que **una entrada cambia un solo color**. Una lista recorre los colores uno tras otro, uno por línea. Un
registro conserva su valor hasta que otra entrada lo cambia, así que dos líneas vecinas solo pueden diferir en un color.
Eso da una gradación suave con muy poco trabajo.

Como `.FOR` está indexada por la línea del mapa, la gradación pertenece al lugar: sigue a la cámara por sí sola. Las
baldosas, los enemigos y los objetos comparten estos colores, así que un enemigo que salta cambia de color. El héroe está
hecho de sprites de hardware con otros colores, así que nunca recibe la gradación.

## La luna toma sus colores del cielo

La luna está formada por dos sprites. En cada línea, sus tres colores se leen un poco más abajo en la lista del cielo. Así
parece el cielo con su gradación desplazada hacia abajo: se funde con el cielo que la rodea.

<img src="/shots/original-1-1.png" alt="El primer nivel: nubes y montañas bajo un cielo que pasa del violeta al rosa">

## Las cifras

| Dato | Valor |
|---|---|
| Líneas de la pantalla | 208 (192 en el mundo 2) |
| Color de un registro | 12 bits, 4 por canal |
| Entradas de `.BCK` | 352 (528 en la cabalgata) |
| Entradas ejecutadas antes de la primera línea | 32 de `.FOR` y 32 de `.BCK` |
| Niveles sin ninguna lista | Mundo 2: sus baldosas tienen una paleta fija |

::: tip En el remake
Las mismas listas se convierten en una paleta por línea, en los archivos de tema de cada nivel. En las vistas más altas se
repite el último color.
:::
