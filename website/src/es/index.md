---
layout: home
title: El juego
description: Lionheart, el juego de Amiga de 1993, y su remake.
hero:
  name: Lionheart Remake
  text: El juego de Amiga de 1993, hecho de nuevo
  tagline: Un remake sobre LionEngine 11, para Windows, Linux y Android, con una imagen lo más fiel posible al original.
  image:
    src: /shots/original-1-1.png
    alt: El comienzo del primer nivel, reconstruido a partir de los datos del original
  actions:
    - theme: brand
      text: Descargas
      link: /es/01-download/
    - theme: alt
      text: Cómo funciona el original
      link: /es/04-original/
features:
  - title: La historia completa
    details: 14 niveles en 8 mundos, cinco combates contra jefes, el nivel secreto, los dos finales, la introducción y el epílogo.
  - title: Tres vistas
    details: Una vista base de 320 x 240 o una ancha de hasta 426 x 240, y la original de 280 x 208 con la opción «Juego original».
  - title: Abierto a cambios
    details: Textos, imágenes, sonidos, niveles, temas y mundos son archivos simples en carpetas, que el editor del juego lee y comprueba.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## Qué es Lionheart

Lionheart fue creado por Thalion Software y publicado en 1993 para Amiga. Sus autores, tal como el juego los nombra en
su final:

| Autor | Función |
|---|---|
| Erwin Kloibhofer | Programación general |
| Michael Bittner | Programación adicional, introducción, epílogo, scroller 3D, ideas |
| Henk Nieborg | Gráficos, animaciones, ideas |
| Erik Simon | Concepto, game design, algunos colores |
| Matthias Steinwachs | Composición, música, efectos de sonido |
| Matthias Moerstedt | Patch de la rutina de sonido |
| Jurie Horneman | Guion, ideas |
| Dieter Rottermund | Ilustración de la portada |

Pruebas y ayuda: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha y
Reinhardt Franz.

## Qué es el remake

El remake está escrito por Byron 3D Games Studio sobre [LionEngine](https://github.com/b3dgs/lionengine) 11, en Java 21,
bajo la GNU General Public License 3. Permite jugar la historia completa, y la jugabilidad sigue al original. El código
está en el [repositorio](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="El menú del launcher del remake: modo de juego, escenario, dificultad, inicio, opciones">

| Dificultad | Qué es |
|---|---|
| Fácil | Nueva. Un corazón más y un intento más que en Normal, golpes el doble de fuertes |
| Normal, Difícil, Lionhard | Como el original, con sus propios niveles |

| Vista | Tamaño | Nota |
|---|---|---|
| Original | 280 x 208, sobre una pantalla de 320 x 240 en una ventana | Con la opción «Juego original»: el juego como en Amiga |
| 4:3 | 320 x 240 | |
| Ancha | 240 de alto, hasta 426 de ancho | Tan ancha como su pantalla, con bordes negros a partir de ahí |

La opción «Juego original» convierte el remake en el juego original en todo: su vista, sus reglas y sus tiempos, el
parpadeo del cielo y de las olas en una pantalla de 50 Hz, el vuelo a 25 imágenes por segundo ningún efecto dinámico
en las cinemáticas y ningún ambiente en los mundos. Sin ella, usted elige 4:3 o Ancha.

Puede jugar en seis idiomas: inglés, francés, alemán, español, portugués e italiano.

<img src="/shots/remake-1-1-side-by-side.png" alt="El comienzo del primer nivel: el original a la izquierda, el remake a la derecha">

## Qué cambia, a propósito

| Cambio | En el remake |
|---|---|
| Bugs del original | 13 se corrigen, 4 se mantienen (los tiles rotos siguen rotos tras una muerte, recibir un golpe en guardia provoca un contraataque, una plataforma flotante se hunde sin límite, el primer jefe termina su ataque después de morir) |
| Reinicio | En el checkpoint más avanzado, no en el último tocado |
| Imagen del héroe | Se muestra de inmediato, sin el retraso de dos steps |
| Parpadeo | Ninguno por defecto: se muestra la media de todo lo que alterna, los colores del cielo y las olas del agua y de la lava. La opción «Juego original» recupera el original en una pantalla de 50 Hz |
| Explosiones y escombros | Los efectos de un Amiga rápido en todas partes, y un arco de fuego con el doble de elementos |
| Extras | Un menú de launcher, la opción «Juego original», una dificultad Fácil, un salto asistido, un modo Speedrun efectos dinámicos en las cinemáticas y un ambiente de los mundos |

::: tip Lo que aún no está hecho
No hay mando en la versión de escritorio, una historia guardada no se puede reanudar después de salir del juego, y
algunos textos de la introducción y de los créditos solo están en inglés.
:::
