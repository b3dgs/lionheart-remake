---
title: El pantano 2.5D sin una imagen por línea
description: Un suelo en perspectiva hecho con una sola imagen, con cada línea movida a su propia velocidad.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# El pantano 2.5D sin una imagen por línea

## Lo que se ve

Bajo las montañas, un pantano o un lago de lava se extiende hasta el horizonte. Al caminar, la parte cercana se mueve
rápido y la parte lejana apenas se mueve. Parece un suelo visto en perspectiva.

<img src="/shots/original-4-1.png" alt="Cuarto mundo: un suelo de lava visto en perspectiva bajo montañas rojas">

## Cómo lo hacía la máquina

Hay una sola imagen plana del pantano o de la lava, de 640 píxeles de ancho y 96 líneas de alto. No se crea una imagen
para cada línea de profundidad. El efecto se obtiene haciendo scroll de **cada línea de esa imagen con su propio
valor**.

1. Se toma una distancia a partir de la posición de la cámara, que vuelve a empezar después de 128.
2. Cada línea tiene un factor. Va de 161 en la línea más lejana a 541 en la más cercana, en pasos de 4.
3. La distancia se multiplica por el factor de la línea.
4. El copper fija el scroll de esa línea antes de que se dibuje.

El resultado: por cada píxel que se mueve la cámara, una línea se mueve en su factor dividido por 512.

| Línea | Factor | Píxeles movidos por píxel del mapa |
|---|---|---|
| Más lejana (arriba) | 161 | 0,31 |
| Más cercana (abajo) | 541 | 1,06 |

En cada línea, la imagen se repite cada «factor dividido por 2» píxeles, y por eso la distancia puede volver a empezar
sin un salto visible.

## Por qué funciona

El ojo interpreta las velocidades distintas como profundidades distintas. La línea más lejana se mueve aproximadamente a
un tercio de la velocidad de la más cercana. El coste es un valor de scroll por línea, sin memoria adicional para la
imagen.

::: tip En el remake
Las vistas de 240 líneas necesitan más pantano del que dibujaba el original. El suelo en perspectiva continúa con la
misma progresión. Con la opción «Juego original», la vista conserva las 208 líneas del original.
:::
