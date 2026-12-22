---
title: De qué está hecho un nivel
description: Los archivos de un nivel del original y lo que contiene cada uno.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# De qué está hecho un nivel

## Lo que se ve

Una cueva, un pantano o un castillo que se desplaza, con enemigos, un fondo y música.

<img src="/shots/original-2-1.png" alt="El comienzo de un nivel de cueva: una fila de rocas sobre una cueva oscura con telarañas">

## Cómo lo hacía la máquina

Un guion enumera los niveles, con indicadores para cada uno: un segundo fondo, agua, cielo alterno, luna, cabalgata, imagen
de carga. Después, cada nivel carga sus archivos.

| Tipo de archivo | Contiene |
|---|---|
| `.MAC` | Cabecera: tamaño del mapa, 32 colores, número de planos, qué objetos se usan |
| `.MAP`, `.HMA` | Las baldosas y el suelo, celda por celda. `.HMA` es el mapa de las dificultades más altas |
| `.MOB` | Las imágenes de las baldosas |
| `.NMY`, `.GEG`, `.HGE` | Tipos y animaciones de los enemigos, y dónde se coloca cada uno |
| `.OBJ` | Las imágenes de los objetos. Las no usadas se descartan tras la carga |
| `.PLF` | Las capas de fondo |
| `.SKY`, `.BCK`, `.FOR` | Las [listas de colores](./02-colours.md) |
| `.MUS` | La música, que también contiene los [efectos de sonido](./05-sound-effects.md) |
| `.PIC` | La imagen que se muestra durante la carga |

## Las cifras

| Dato | Valor |
|---|---|
| Tamaño de una baldosa | 16 x 16 píxeles |
| Bytes por celda de un mapa | 3 (baldosa e indicadores en dos, suelo en uno) |
| Mayores anchuras de mapa | 898 baldosas (nivel 4_1), 760 (6_1) |
| Planos de las baldosas | 3, 4 o 6, según el mundo |
| Formas del suelo | Plano, o pendientes de 30, 45 y 60 grados, con paredes y techo |

El mundo 2 usa 6 planos: sus segundos 32 colores son los primeros a la mitad del brillo.
