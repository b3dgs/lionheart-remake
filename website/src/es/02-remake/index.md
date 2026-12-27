---
title: Cómo funciona el remake
description: Los módulos, un step de la lógica, quién posee qué, los archivos de datos y las pruebas.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Cómo funciona el remake

Esta página es para usted si conoce Java y los juegos, pero no este código.

## Las reglas del código

| Regla | Por qué importa |
|---|---|
| Una sola lógica de 50 steps por segundo | Todas las posiciones, velocidades y timers están en la lógica. El dibujo solo interpola |
| Ningún nombre de mundo, nivel o enemigo en el código | Un nivel nombra su tema, sus objetos y sus reglas en los datos |
| Ningún héroe global | Entradas por jugador, una cámara por vista, un generador aleatorio con seed por mundo |
| Los números de las specs son datos o constantes con nombre | Se puede saber de dónde viene cada uno |
| Los archivos convertidos nunca se editan a mano | Cambie el conversor, o escriba un override junto al archivo |

Un tile mide 16 píxeles y 1 metro. Las specs cuentan en píxeles, con el eje y hacia abajo; el motor usa metros, con el
eje y hacia arriba, y segundos. Una sola clase, `core.Scale`, hace todas las conversiones.

## Los módulos

| Módulo | Contiene | Distribuido |
|---|---|---|
| `game` | Toda la lógica, el dibujo y los recursos, independiente de la plataforma | En los dos launchers |
| `desktop` | El launcher de escritorio: una ventana OpenGL, o AWT donde OpenGL no está disponible, teclado, ratón y mandos | Sí |
| `android` | El build Gradle de `game` con su activity | Sí |
| `editor` | El editor de los datos, con playtests | Nunca |
| `convert` | Los conversores de los archivos originales a los recursos | Nunca |

## Un step

En cada step la escena llama a la simulación, que hace lo siguiente:

1. Lee las entradas de cada jugador, de los dispositivos o de frames grabados en las pruebas.
2. Guarda la posición de cada cámara.
3. Ejecuta los sistemas en orden: héroe, actores, movimiento, colisión, contactos, combate, pickups, spawn, reglas
   del nivel. Después aplica las creaciones y las eliminaciones.
4. Entrega los eventos del step (sonido, golpe, pickup, fin de nivel) a los listeners, en el orden en que se publicaron.
5. Mueve cada cámara.

El dibujo se ejecuta a la frecuencia de su pantalla. Cada posición se dibuja entre su valor al principio y al final del
último step. El dibujo no cambia nada.

## Quién posee qué

| Qué | Regla |
|---|---|
| Estado de una partida | Una `Simulation` y su mundo. Ningún campo estático que cambie |
| Aleatoriedad | Un generador aleatorio con seed por mundo |
| Entradas | Solo acciones, nunca teclas |
| Cámaras | Una por vista; el nivel fija sus límites, el héroe es su objetivo |
| Eventos | Los publican los sistemas y los leen el sonido, el panel y el nivel |

## Archivos de datos

Cada archivo de datos es JSON estricto, con `format` y `version` en primer lugar. Los mundos, niveles, temas, tipos de
actor, dificultades e historias son archivos. Los conversores escriben los mismos bytes para la misma entrada, de modo
que una comprobación puede decirle qué difiere.

## Decisiones

| Número | Decisión |
|---|---|
| 1 | Unidades y escala |
| 2 | Packages, para que muchos trabajos puedan avanzar sin compartir un archivo |
| 3 | Las tres vistas y sus bordes |
| 4 | El step a 50 por segundo y la interpolación |
| 5 | Los tipos de actor repartidos entre los lotes de trabajo |
| 6 | Formatos de datos |
| 7 | Opciones y partidas guardadas en la carpeta de datos de usuario |
| 8 | Archivos convertidos |
| 9 | El build de desarrollo, con una galería y una vista de debug |

## Pruebas

| Comprobación | Qué demuestra |
|---|---|
| Pruebas headless | Las reglas del juego, sin ventana |
| Playtests | Una entrada grabada juega un nivel hasta su salida y comprueba lo que ocurre por el camino |
| Pruebas de la historia completa | La historia se recorre en las cuatro dificultades y se juega con rutas grabadas en Normal y Difícil |
| Prueba de pantalla | La primera escena, en una pantalla aislada |
| Comprobaciones de datos | Nombres, tamaños, procedencia y esquemas de los assets |
| Comprobación de Android | Instalar, iniciar y tocar en un emulador |

Ejecute `mvn clean verify`, y `python3 -I scripts/check-assets.py` para los assets.
