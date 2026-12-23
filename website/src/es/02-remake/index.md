---
title: Cómo funciona el remake
description: Los módulos, un paso de la lógica, quién posee qué, los archivos de datos y las pruebas.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Cómo funciona el remake

Esta página es para usted si conoce Java y los juegos, pero no este código.

## Las reglas del código

| Regla | Por qué importa |
|---|---|
| Una sola lógica de 50 pasos por segundo | Todas las posiciones, velocidades y temporizadores viven en la lógica. El dibujo solo interpola |
| Ningún nombre de mundo, nivel o enemigo en el código | Un nivel nombra su tema, sus objetos y sus reglas en los datos |
| Ningún héroe global | Entradas por jugador, una cámara por vista, un generador aleatorio con semilla por mundo |
| Los números de las especificaciones son datos o constantes con nombre | Se puede encontrar de dónde viene cada uno |
| Los archivos convertidos nunca se editan a mano | Cambie el conversor, o escriba una sobrescritura junto al archivo |

Una baldosa mide 16 píxeles y 1 metro. Las especificaciones cuentan en píxeles con y hacia abajo; el motor usa metros, y
hacia arriba y segundos. Una sola clase, `core.Scale`, hace todas las conversiones.

## Los módulos

| Módulo | Contiene | Distribuido |
|---|---|---|
| `game` | Toda la lógica, el dibujo y los recursos, independiente de la plataforma | En los dos lanzadores |
| `desktop` | El lanzador AWT: ventana, teclado y ratón | Sí |
| `android` | La compilación Gradle de `game` con su actividad | Sí |
| `editor` | El editor de los datos, con pruebas de juego | Nunca |
| `convert` | Los conversores de los archivos originales a los recursos | Nunca |

## Un paso

En cada paso la escena llama a la simulación, que hace lo siguiente:

1. Lee las entradas de cada jugador, de los dispositivos o de fotogramas grabados en las pruebas.
2. Guarda la posición de cada cámara.
3. Ejecuta los sistemas en orden: héroe, actores, movimiento, colisión, contactos, combate, recogidas, aparición, reglas
   del nivel. Después aplica las creaciones y las eliminaciones.
4. Entrega los eventos del paso (sonido, golpe, recogida, fin de nivel) a los oyentes, en el orden en que se publicaron.
5. Mueve cada cámara.

El dibujo se ejecuta a la frecuencia de su pantalla. Cada posición se dibuja entre su valor al principio y al final del
último paso. El dibujo no cambia nada.

## Quién posee qué

| Qué | Regla |
|---|---|
| Estado de una partida | Una `Simulation` y su mundo. Ningún campo estático que cambie |
| Aleatoriedad | Un generador aleatorio con semilla por mundo |
| Entradas | Solo acciones, nunca teclas |
| Cámaras | Una por vista; el nivel fija sus límites, el héroe es su objetivo |
| Eventos | Los publican los sistemas y los leen el sonido, el panel y el nivel |

## Archivos de datos

Cada archivo de datos es JSON estricto, con `format` y `version` en primer lugar. Los mundos, niveles, temas, tipos de
actor, dificultades e historias son archivos. Los conversores escriben los mismos bytes para la misma entrada, de modo que
una comprobación puede decirle qué difiere.

## Decisiones

| Número | Decisión |
|---|---|
| 1 | Unidades y escala |
| 2 | Paquetes, para que muchos trabajos puedan avanzar sin compartir un archivo |
| 3 | Las tres vistas y sus bordes |
| 4 | El paso a 50 por segundo y la interpolación |
| 5 | Los tipos de actor repartidos entre los lotes de trabajo |
| 6 | Formatos de datos |
| 7 | Opciones y partidas guardadas en la carpeta de datos de usuario |
| 8 | Archivos convertidos |
| 9 | La versión de desarrollo, con una galería y una vista de depuración |

## Pruebas

| Comprobación | Qué demuestra |
|---|---|
| Pruebas sin ventana | Las reglas del juego, sin ventana |
| Pruebas de juego | Una entrada grabada juega un nivel hasta su salida y comprueba lo que ocurre por el camino |
| Pruebas de la historia completa | La historia se recorre en las cuatro dificultades y se juega con rutas grabadas en Normal |
| Prueba de pantalla | La primera escena, en una pantalla aislada |
| Comprobaciones de datos | Nombres, tamaños, procedencia y esquemas de los recursos |
| Comprobación de Android | Instalar, iniciar y tocar en un emulador |

Ejecute `mvn clean verify`, y `python3 -I scripts/check-assets.py` para los recursos.
